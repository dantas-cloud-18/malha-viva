<#
.SYNOPSIS
  Backup diario completo (S-025b): dump, validacao, lista de contas vivas, criptografia (age), copia externa (rclone), alerta.

.DESCRIPTION
  Passos: backup-postgres.ps1 -> confere SHA-256 e pg_restore --list -> exporta os account_id vivos (para reaplicar
  exclusoes) -> age (chave PUBLICA) -> rclone copyto -> apaga os arquivos em claro -> grava logs\last-success.json e
  logs\offsite-hashes.log. Qualquer falha gera alerta por e-mail (e em logs\alerts.log) e exit 1.
  Nada em claro fica no disco depois de um envio bem-sucedido; se o envio falhar, o dump em claro fica para nova tentativa.
  -CheckOnly: so confere se o ultimo sucesso tem menos de MaxAgeHours (tarefa separada, ex. 09:00).

  Configuracao: variaveis de ambiente OU arquivo .ps1 FORA do repositorio (-Config ou MV_BACKUP_CONFIG) que define $env:*:
    MV_PG_CONTAINER, MV_DB_USER, MV_DB_NAME(opc), PGPASSWORD(se preciso), MV_BACKUP_DIR(opc)
    MV_AGE_RECIPIENT (chave PUBLICA age1...), MV_RCLONE_DEST (ex. gdrive:malhaviva-backups)
    MV_ALERT_TO, MV_SMTP_HOST, MV_SMTP_PORT, MV_SMTP_USER, MV_SMTP_PASSWORD, MV_SMTP_FROM
  A chave PRIVADA do age NAO fica neste PC (gerenciador de senhas + pendrive).
#>
[CmdletBinding()]
param(
    [switch]$CheckOnly,
    [int]$MaxAgeHours = 26,
    [int]$KeepDays = 14,
    [int]$KeepWeeks = 8,
    [switch]$NoHeartbeat,
    [string]$Config = $env:MV_BACKUP_CONFIG
)
$ErrorActionPreference = 'Stop'
# Destino em pasta do Google Drive para computador: sem pre-alocacao o rclone grava arquivo com zeros ate o bloco (hash errado).
$env:RCLONE_LOCAL_NO_PREALLOCATE = 'true'
. (Join-Path $PSScriptRoot '_comum.ps1')
$outDir = $null
try {
    if ($Config) {
        if (-not (Test-Path $Config)) { throw 'Arquivo de configuracao inexistente.' }
        . $Config
    }
    $outDir = Get-BkOutDir
    $logs = Join-Path $outDir 'logs'
    New-Item -ItemType Directory -Force -Path $logs | Out-Null
    $okFile = Join-Path $logs 'last-success.json'

    if ($CheckOnly) {
        $age = $null
        if (Test-Path $okFile) {
            $last = [DateTimeOffset]::Parse((Get-Content $okFile -Raw | ConvertFrom-Json).finished_utc)
            $age = ((Get-Date).ToUniversalTime() - $last.UtcDateTime).TotalHours
        }
        if ($null -eq $age) { throw 'Nunca houve backup bem-sucedido (last-success.json ausente).' }
        if ($age -gt $MaxAgeHours) { throw ("Ultimo backup bem-sucedido ha {0:N1} h (limite {1} h)." -f $age, $MaxAgeHours) }
        Write-BkLog ("verificacao OK: ultimo sucesso ha {0:N1} h" -f $age)
        exit 0
    }

    foreach ($v in 'MV_PG_CONTAINER', 'MV_DB_USER', 'MV_AGE_RECIPIENT', 'MV_RCLONE_DEST') {
        if (-not [Environment]::GetEnvironmentVariable($v)) { throw "Variavel obrigatoria ausente: $v" }
    }
    if ($env:MV_AGE_RECIPIENT -notmatch '^age1[0-9a-z]{50,}$') { throw 'MV_AGE_RECIPIENT deve ser uma chave PUBLICA age (age1...).' }
    foreach ($t in 'docker', 'age', 'rclone') {
        if (-not (Get-Command $t -ErrorAction SilentlyContinue)) { throw "Programa nao encontrado no PATH: $t" }
    }
    $container = $env:MV_PG_CONTAINER; $user = $env:MV_DB_USER
    $db = 'malhaviva'
    if ($env:MV_DB_NAME) { $db = $env:MV_DB_NAME }
    $started = (Get-Date).ToUniversalTime()
    Write-BkLog 'inicio backup diario'

    # 1) dump + manifesto (backup-postgres.ps1 ja apaga dumps em claro > KeepDays)
    $dump = @(& (Join-Path $PSScriptRoot 'backup-postgres.ps1') -Container $container -User $user -Database $db -OutDir $outDir -KeepDays $KeepDays) | Select-Object -Last 1
    $dump = [string]$dump
    if (-not (Test-Path $dump)) { throw 'backup-postgres.ps1 nao devolveu um dump valido.' }
    $stem = [IO.Path]::GetFileNameWithoutExtension($dump)
    $manifest = Join-Path $outDir "$stem.manifest"
    $vivas = Join-Path $outDir "$stem.vivas"
    $plain = @($dump, $manifest, $vivas)

    # 2) validacao: SHA-256 do manifesto e estrutura do arquivo (pg_restore --list)
    $want = ((Get-Content $manifest | Where-Object { $_ -like 'sha256|*' } | Select-Object -First 1) -split '\|')[1]
    $have = (Get-FileHash -Algorithm SHA256 $dump).Hash.ToLower()
    if (-not $want -or $want -ne $have) { throw 'SHA-256 do dump difere do manifesto.' }
    $remote = "/tmp/mv-check-$stem.dump"
    try {
        Invoke-Native docker cp $dump "${container}:$remote"
        & docker exec $container pg_restore --list $remote *> $null
        if ($LASTEXITCODE -ne 0) { throw 'pg_restore --list recusou o dump.' }
    }
    finally { & docker exec $container rm -f $remote *> $null }

    # 3) contas vivas (so UUIDs) para reaplicar exclusoes depois de restaurar um dump antigo
    $ids = @(& docker exec -e PGPASSWORD $container psql --username=$user --dbname=$db --no-psqlrc -qAt -c "SELECT account_id FROM accounts WHERE status <> 'deleted' ORDER BY 1")
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel listar as contas vivas.' }
    if ($ids.Count -eq 0) { throw 'Lista de contas vivas vazia (inesperado): recusado para nao apagar tudo numa restauracao.' }
    Set-Content -Path $vivas -Value $ids -Encoding ascii

    # 4) criptografia + 5) copia externa
    $dest = $env:MV_RCLONE_DEST.TrimEnd('/')
    $hashes = Join-Path $logs 'offsite-hashes.log'
    foreach ($f in $plain) {
        $enc = "$f.age"
        Invoke-Native age -r $env:MV_AGE_RECIPIENT -o $enc $f
        if ((Get-Item $enc).Length -eq 0) { throw 'Arquivo cifrado vazio.' }
        $name = [IO.Path]::GetFileName($enc)
        Invoke-Native rclone copyto $enc "$dest/$name"
        $listed = @(& rclone lsf "$dest/$name")
        if ($LASTEXITCODE -ne 0 -or $listed.Count -ne 1) { throw "Arquivo nao encontrado no destino apos envio: $name" }
        $h = (Get-FileHash -Algorithm SHA256 $enc).Hash.ToLower()
        Add-Content -Path $hashes -Value "$name|$h"
    }
    # retencao no destino: KeepDays diarios + KeepWeeks semanais (so apaga stems fora das duas regras)
    $remoteNames = @(& rclone lsf $dest --include 'malhaviva-*.age')
    if ($LASTEXITCODE -ne 0) { throw 'rclone lsf falhou ao listar o destino para a retencao.' }
    $nowLocal = Get-Date
    $delStems = @(Get-BkStemsToDelete $remoteNames $nowLocal $KeepDays $KeepWeeks)
    foreach ($n in $remoteNames) { if ($n -match '^(malhaviva-\d{8}-\d{6})\.' -and $delStems -contains $Matches[1]) { Invoke-Native rclone deletefile "$dest/$n" } }

    # 6) sem arquivo em claro depois do envio; .age local segue a retencao
    $plain | ForEach-Object { Remove-Item -Force -ErrorAction SilentlyContinue $_ }
    $localAge = @(Get-ChildItem -Path $outDir -Filter 'malhaviva-*.age')
    $localDel = @(Get-BkStemsToDelete @($localAge.Name) $nowLocal $KeepDays $KeepWeeks)
    $localAge | Where-Object { $_.Name -match '^(malhaviva-\d{8}-\d{6})\.' -and $localDel -contains $Matches[1] } | Remove-Item -Force

    # 7) dumps pre-expurgo fora da retencao: so ALERTA (apagar e decisao do Luciano)
    $pp = Join-Path $outDir 'purge-logs'
    if (Test-Path $pp) {
        $old = @(Get-ChildItem -Path $pp -Filter 'pre-purge*.dump' | Where-Object { $_.LastWriteTime -lt (Get-Date).AddHours(-24) })
        if ($old.Count -gt 0) { [void](Send-BkAlert 'dump pre-expurgo vencido' ("{0} arquivo(s) pre-purge*.dump com mais de 24 h em purge-logs. Apagar e registrar (RETENCAO.md)." -f $old.Count)) }
    }

    $bytes = (Get-ChildItem -Path $outDir -Filter "$stem*.age" | Measure-Object Length -Sum).Sum
    $fin = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
    (@{ finished_utc = $fin; stem = $stem; encrypted_bytes = $bytes } | ConvertTo-Json) | Set-Content -Path $okFile -Encoding ascii
    Write-BkLog "sucesso: $stem ($bytes bytes cifrados, enviado a $($dest.Split(':')[0]):)"
    if (-not $NoHeartbeat) { [void](Send-BkAlert 'OK' "Backup $stem concluido e enviado (cifrado).") }
    exit 0
}
catch {
    $msg = $_.Exception.Message
    if ($null -eq $outDir) { $outDir = Get-BkOutDir }
    [void](Send-BkAlert 'FALHA' $msg)
    exit 1
}
