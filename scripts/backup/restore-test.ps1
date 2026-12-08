<#
.SYNOPSIS
  Teste de restauracao do backup (D-034, S-025): restaura o dump num Postgres DESCARTAVEL e confere com o manifesto.

.DESCRIPTION
  Sobe um container proprio e temporario (nome mv-restore-test-<id>, sem porta publicada) e roda restore-database.ps1
  nele. A conferencia usa o .manifest gravado no backup (SHA-256, contagens, extensoes) e exige 0 linhas em
  telemetry_points*, telemetry_nonces e train_events (D-040). Nao acessa o banco de origem, entao dados criados depois
  do dump nao geram erro. Sai com codigo 1 se algo falhar. O container descartavel e sempre removido ao final.

.PARAMETER Dump    Arquivo .dump (padrao: o mais recente em OutDir).
.PARAMETER OutDir  Pasta dos backups (ou MV_BACKUP_DIR; padrao ~/malhaviva-backups).
.PARAMETER Image   Imagem do Postgres/PostGIS do banco descartavel (ou MV_PG_IMAGE).
#>
[CmdletBinding()]
param(
    [string]$Dump,
    [string]$OutDir = $(if ($env:MV_BACKUP_DIR) { $env:MV_BACKUP_DIR } else { Join-Path $HOME 'malhaviva-backups' }),
    [string]$Image = $(if ($env:MV_PG_IMAGE) { $env:MV_PG_IMAGE } else { 'postgis/postgis:17-3.5' })
)

# Continue (nao Stop): no PowerShell 5.1 o stderr de programas nativos (logs do Postgres) viraria erro fatal.
# Cada chamada nativa tem seu proprio teste de $LASTEXITCODE com throw.
$ErrorActionPreference = 'Continue'
if (-not $Dump) {
    $latest = Get-ChildItem -Path $OutDir -Filter 'malhaviva-*.dump' | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $latest) { throw "Nenhum dump em $OutDir." }
    $Dump = $latest.FullName
}
if (-not (Test-Path $Dump)) { throw "Dump inexistente: $Dump" }

$id = [guid]::NewGuid().ToString('N').Substring(0, 8)
$temp = "mv-restore-test-$id"
$tempPass = [guid]::NewGuid().ToString('N')
$passed = $false

try {
    & docker run -d --name $temp -e "POSTGRES_PASSWORD=$tempPass" $Image | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel subir o banco descartavel.' }

    $ready = $false
    for ($i = 0; $i -lt 90 -and -not $ready; $i++) {
        # a imagem sobe um servidor temporario para o init e reinicia: so vale o segundo "ready to accept connections"
        $n = @((cmd /c "docker logs $temp 2>&1") | Select-String 'ready to accept connections').Count
        if ($n -ge 2) { $ready = $true } else { Start-Sleep -Seconds 1 }
    }
    if (-not $ready) { throw 'Banco descartavel nao ficou pronto em 90 s.' }

    $previous = $env:PGPASSWORD
    $env:PGPASSWORD = $tempPass
    try {
        & (Join-Path $PSScriptRoot 'restore-database.ps1') -Dump $Dump -Container $temp -User postgres -TargetDatabase restore_test
        $passed = $true
    }
    finally { $env:PGPASSWORD = $previous }
}
catch {
    Write-Error $_ -ErrorAction Continue
}
finally {
    & docker rm -f -v $temp 2>$null | Out-Null
}

if (-not $passed) { exit 1 }
Write-Output 'RESTAURACAO OK.'
exit 0
