<#
.SYNOPSIS
  Teste de restauracao do backup (D-034, S-025): restaura o dump num Postgres DESCARTAVEL e confere as contagens.

.DESCRIPTION
  Sobe um container proprio e temporario (nome mv-restore-test-<id>, sem porta publicada), restaura o dump e
  compara, tabela a tabela, com o banco de origem: telemetry_points*, telemetry_nonces e train_events (D-040)
  devem ter 0 linhas; as
  demais devem ter exatamente as mesmas contagens, e o conjunto de tabelas deve ser o mesmo. Sai com codigo 1 se
  divergir. O container descartavel e sempre removido ao final. Nunca altera o banco de origem (so SELECT).

  Segredos so por ambiente: PGPASSWORD (origem). A senha do banco descartavel e gerada na hora e nao e exibida.

.PARAMETER Dump             Arquivo .dump (padrao: o mais recente em OutDir).
.PARAMETER SourceContainer  Container do banco de origem (ou MV_PG_CONTAINER).
.PARAMETER Database         Banco de origem (ou MV_DB_NAME; padrao malhaviva).
.PARAMETER User             Usuario de origem (ou MV_DB_USER).
.PARAMETER Image            Imagem do Postgres/PostGIS do banco descartavel (ou MV_PG_IMAGE).
#>
[CmdletBinding()]
param(
    [string]$Dump,
    [string]$SourceContainer = $env:MV_PG_CONTAINER,
    [string]$Database = $(if ($env:MV_DB_NAME) { $env:MV_DB_NAME } else { 'malhaviva' }),
    [string]$User = $env:MV_DB_USER,
    [string]$OutDir = $(if ($env:MV_BACKUP_DIR) { $env:MV_BACKUP_DIR } else { Join-Path $HOME 'malhaviva-backups' }),
    [string]$Image = $(if ($env:MV_PG_IMAGE) { $env:MV_PG_IMAGE } else { 'postgis/postgis:17-3.5' })
)

# Continue (nao Stop): no PowerShell 5.1 o stderr de programas nativos (logs do Postgres) viraria erro fatal.
# Cada chamada nativa tem seu proprio teste de $LASTEXITCODE com throw.
$ErrorActionPreference = 'Continue'
if (-not $SourceContainer) { throw 'Informe -SourceContainer ou MV_PG_CONTAINER.' }
if (-not $User) { throw 'Informe -User ou MV_DB_USER.' }
if (-not $Dump) {
    $latest = Get-ChildItem -Path $OutDir -Filter 'malhaviva-*.dump' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $latest) { throw "Nenhum dump em $OutDir." }
    $Dump = $latest.FullName
}
if (-not (Test-Path $Dump)) { throw "Dump inexistente: $Dump" }

$countSql = "SELECT tablename || '|' || (xpath('/row/c/text()', query_to_xml(format('select count(*) as c from %I.%I', schemaname, tablename), false, true, '')))[1]::text FROM pg_tables WHERE schemaname = 'public' ORDER BY 1"

function Get-Counts([string]$container, [string]$db, [string]$dbUser) {
    $lines = & docker exec -e PGPASSWORD $container psql --username=$dbUser --dbname=$db --no-psqlrc -At -c $countSql
    if ($LASTEXITCODE -ne 0) { throw "Contagem falhou em $container" }
    $map = [ordered]@{}
    foreach ($l in $lines) { if ($l) { $p = $l -split '\|'; $map[$p[0]] = [int64]$p[1] } }
    return $map
}

$id = [guid]::NewGuid().ToString('N').Substring(0, 8)
$temp = "mv-restore-test-$id"
$tempPass = [guid]::NewGuid().ToString('N')
$fail = New-Object System.Collections.Generic.List[string]

try {
    & docker run -d --name $temp -e "POSTGRES_PASSWORD=$tempPass" -e POSTGRES_DB=restore_test $Image | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel subir o banco descartavel.' }

    $ready = $false
    for ($i = 0; $i -lt 90 -and -not $ready; $i++) {
        # a imagem sobe um servidor temporario para o init e reinicia: so vale o segundo "ready to accept connections"
        $n = @((cmd /c "docker logs $temp 2>&1") | Select-String 'ready to accept connections').Count
        if ($n -ge 2) { $ready = $true } else { Start-Sleep -Seconds 1 }
    }
    if (-not $ready) { throw 'Banco descartavel nao ficou pronto em 60 s.' }

    # banco novo a partir de template0: o banco inicial da imagem ja traz as extensoes do PostGIS (schema tiger etc.)
    & docker exec $temp psql --username=postgres --dbname=postgres --no-psqlrc -q -c 'CREATE DATABASE restore_target TEMPLATE template0'
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel criar o banco de restauracao.' }
    & docker cp $Dump "${temp}:/tmp/restore.dump"
    if ($LASTEXITCODE -ne 0) { throw 'docker cp do dump falhou.' }
    & docker exec $temp pg_restore --username=postgres --dbname=restore_target --no-owner --no-privileges --exit-on-error /tmp/restore.dump
    if ($LASTEXITCODE -ne 0) { throw 'pg_restore falhou.' }

    $src = Get-Counts $SourceContainer $Database $User
    $dst = Get-Counts $temp 'restore_target' 'postgres'

    foreach ($t in $src.Keys) {
        if (-not $dst.Contains($t)) { $fail.Add("tabela ausente na restauracao: $t"); continue }
        $excluded = ($t -like 'telemetry_points*') -or ($t -eq 'telemetry_nonces') -or ($t -eq 'train_events')
        if ($excluded) {
            if ($dst[$t] -ne 0) { $fail.Add("$t deveria ter 0 linhas, tem $($dst[$t])") }
        }
        elseif ($dst[$t] -ne $src[$t]) { $fail.Add("$t diverge: origem $($src[$t]), restaurado $($dst[$t])") }
    }
    foreach ($t in $dst.Keys) { if (-not $src.Contains($t)) { $fail.Add("tabela extra na restauracao: $t") } }

    $srcExcluded = ($src.Keys | Where-Object { $_ -like 'telemetry_points*' -or $_ -eq 'telemetry_nonces' -or $_ -eq 'train_events' } | ForEach-Object { $src[$_] } | Measure-Object -Sum).Sum
    if (-not $srcExcluded) { Write-Warning 'A origem tem 0 linhas de telemetria: o teste nao prova a exclusao (inconclusivo nesse ponto).' }

    $report = foreach ($t in $src.Keys) {
        [pscustomobject]@{ Tabela = $t; Origem = $src[$t]; Restaurado = $(if ($dst.Contains($t)) { $dst[$t] } else { 'AUSENTE' }) }
    }
    $report | Where-Object { $_.Origem -gt 0 -or $_.Restaurado -ne 0 } | Format-Table -AutoSize | Out-String | Write-Output
}
finally {
    & docker rm -f -v $temp 2>$null | Out-Null
}

if ($fail.Count -gt 0) {
    $fail | ForEach-Object { Write-Error $_ -ErrorAction Continue }
    exit 1
}
Write-Output 'RESTAURACAO OK: telemetria excluida (0 linhas) e demais tabelas iguais a origem.'
exit 0
