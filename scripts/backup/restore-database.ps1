<#
.SYNOPSIS
  Restaura um dump do Malha Viva num banco novo criado de template0 e confere com o manifesto (S-025).

.DESCRIPTION
  O banco que o compose cria ja traz o PostGIS (schema tiger), e o pg_restore direto nele falha. Este script cria um
  banco novo a partir de template0, restaura, confere e so entao o renomeia para o nome pedido. Se o nome ja existe,
  recusa; com -Replace -ConfirmDatabase <nome> o banco existente e RENOMEADO para <nome>_antes_<data> (nunca apagado).
  Pare o backend antes: renomear exige zero conexoes. Passo a passo: docs/backup-restauracao.md.

  Segredos so por ambiente: PGPASSWORD (repassado ao container sem aparecer na linha de comando).

.PARAMETER Dump            Arquivo .dump (o .manifest de mesmo nome deve estar ao lado).
.PARAMETER Container       Container do Postgres de destino.
.PARAMETER User            Superusuario do destino (o mesmo POSTGRES_USER do backend).
.PARAMETER TargetDatabase  Nome final do banco restaurado.
.PARAMETER Replace         Permite substituir um banco existente (exige -ConfirmDatabase).
.PARAMETER ConfirmDatabase Repita o nome do banco para confirmar a substituicao.
.PARAMETER NoManifest      Restaura sem conferencia (dumps pre-purge ou anteriores ao manifesto).
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory)][string]$Dump,
    [Parameter(Mandatory)][string]$Container,
    [Parameter(Mandatory)][string]$User,
    [Parameter(Mandatory)][string]$TargetDatabase,
    [switch]$Replace,
    [string]$ConfirmDatabase,
    [switch]$NoManifest
)

# Continue (nao Stop): no PowerShell 5.1 o stderr de programas nativos viraria erro fatal. Cada chamada testa $LASTEXITCODE.
$ErrorActionPreference = 'Continue'
if ($TargetDatabase -cnotmatch '^[a-z][a-z0-9_]{0,39}$' -or $TargetDatabase -in 'postgres', 'template0', 'template1') {
    throw "Nome de banco invalido: $TargetDatabase"
}
if (-not (Test-Path $Dump)) { throw "Dump inexistente: $Dump" }
$Dump = (Resolve-Path $Dump).Path

$expected = $null
if (-not $NoManifest) {
    $manifest = [IO.Path]::ChangeExtension($Dump, '.manifest')
    if (-not (Test-Path $manifest)) { throw "Manifesto ausente: $manifest (use -NoManifest so se souber que o dump nao tem)." }
    $lines = @(Get-Content $manifest | Where-Object { $_ })
    $hash = (Get-FileHash -Algorithm SHA256 $Dump).Hash.ToLower()
    if ($lines[0] -ne "sha256|$hash") { throw 'SHA-256 do dump nao confere com o manifesto: arquivo corrompido ou trocado.' }
    $expected = @($lines | Select-Object -Skip 1)
    if (-not ($expected -match '^accounts\|')) { throw 'Manifesto incompleto (sem a tabela accounts).' }
}

function Invoke-Sql([string]$db, [string]$sql) {
    $out = & docker exec -e PGPASSWORD $Container psql --username=$User --dbname=$db --no-psqlrc -v ON_ERROR_STOP=1 -qAt -c $sql
    if ($LASTEXITCODE -ne 0) { throw "SQL falhou em ${db}: $sql" }
    return $out
}

$exists = [bool](Invoke-Sql 'postgres' "SELECT 1 FROM pg_database WHERE datname = '$TargetDatabase'")
if ($exists -and -not ($Replace -and $ConfirmDatabase -ceq $TargetDatabase)) {
    throw "O banco $TargetDatabase ja existe. Para substituir (o atual e renomeado, nao apagado): -Replace -ConfirmDatabase $TargetDatabase"
}

$stamp = Get-Date -Format 'yyyyMMddHHmmss'
$staging = "${TargetDatabase}_novo_$stamp"
$old = "${TargetDatabase}_antes_$stamp"
$work = "/tmp/mv-restore-$stamp"
$created = $false
$done = $false

try {
    & docker exec $Container mkdir -p $work
    if ($LASTEXITCODE -ne 0) { throw "Container indisponivel: $Container" }
    & docker cp $Dump "${Container}:$work/db.dump"
    if ($LASTEXITCODE -ne 0) { throw 'docker cp do dump falhou.' }
    & docker cp (Join-Path $PSScriptRoot 'counts.sql') "${Container}:$work/counts.sql"
    if ($LASTEXITCODE -ne 0) { throw 'docker cp do counts.sql falhou.' }

    Invoke-Sql 'postgres' "CREATE DATABASE $staging TEMPLATE template0" | Out-Null
    $created = $true
    & docker exec -e PGPASSWORD $Container pg_restore --username=$User --dbname=$staging --no-owner --no-privileges --exit-on-error "$work/db.dump"
    if ($LASTEXITCODE -ne 0) { throw 'pg_restore falhou.' }

    if ($expected) {
        $got = @(& docker exec -e PGPASSWORD $Container psql --username=$User --dbname=$staging --no-psqlrc -v ON_ERROR_STOP=1 -qAt -f "$work/counts.sql" | Where-Object { $_ })
        if ($LASTEXITCODE -ne 0) { throw 'Contagem falhou no banco restaurado.' }
        $diff = Compare-Object -ReferenceObject $expected -DifferenceObject $got
        if ($diff) {
            $text = ($diff | ForEach-Object { "$(if ($_.SideIndicator -eq '<=') { 'manifesto' } else { 'restaurado' }) $($_.InputObject)" }) -join '; '
            throw "Restauracao diverge do manifesto: $text"
        }
        $excluded = "SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND (tablename LIKE 'telemetry\_points%' OR tablename IN ('telemetry_nonces', 'train_events')) AND (xpath('/row/c/text()', query_to_xml(format('select count(*) as c from %I.%I', schemaname, tablename), false, true, '')))[1]::text <> '0'"
        $dirty = @(Invoke-Sql $staging $excluded)
        if ($dirty) { throw "Tabelas que deveriam estar vazias tem dados: $($dirty -join ', ')" }
        Write-Output "Conferido com o manifesto: $($expected.Count) itens iguais; telemetria com 0 linhas."
    }
    else { Write-Warning 'Sem manifesto: restauracao NAO conferida.' }

    if ($exists) { Invoke-Sql 'postgres' "ALTER DATABASE $TargetDatabase RENAME TO $old" | Out-Null }
    try { Invoke-Sql 'postgres' "ALTER DATABASE $staging RENAME TO $TargetDatabase" | Out-Null }
    catch {
        if ($exists) { Invoke-Sql 'postgres' "ALTER DATABASE $old RENAME TO $TargetDatabase" | Out-Null }
        throw
    }
    $done = $true
}
finally {
    # so apaga o banco temporario criado por ESTA execucao, quando ela falha
    if ($created -and -not $done) { & docker exec -e PGPASSWORD $Container psql --username=$User --dbname=postgres --no-psqlrc -qc "DROP DATABASE IF EXISTS $staging" | Out-Null }
    & docker exec $Container rm -rf $work | Out-Null
}

Write-Output "Restaurado em $TargetDatabase."
if ($exists) { Write-Output "Banco anterior preservado como $old." }
