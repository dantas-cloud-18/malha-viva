<#
.SYNOPSIS
  Backup diario do Postgres do Malha Viva SEM a telemetria bruta (D-034, S-025).

.DESCRIPTION
  Roda pg_dump dentro do container do banco e copia para a maquina o .dump e o .manifest (SHA-256, contagens por
  tabela e extensoes, no mesmo snapshot do dump). Mantem o esquema de todas as
  tabelas, mas exclui os DADOS de telemetry_points (e das particoes por hora telemetry_points_YYYYMMDDHH), de
  telemetry_nonces e de train_events (dado derivado de posicao por pessoa, D-040), compativel com o TTL de 7 dias
  do beta (D-028, D-038). O curinga e necessario: a tabela e particionada e cada particao e uma tabela propria.
  Nenhum nome de tabela futuro deve comecar com telemetry_points.

  Segredos so por ambiente: PGPASSWORD (repassado ao container sem aparecer na linha de comando).

.PARAMETER Container  Container do Postgres (ou MV_PG_CONTAINER).
.PARAMETER Database   Banco (ou MV_DB_NAME; padrao malhaviva).
.PARAMETER User       Usuario (ou MV_DB_USER).
.PARAMETER OutDir     Pasta de destino, FORA do repositorio (ou MV_BACKUP_DIR; padrao ~/malhaviva-backups).
.PARAMETER KeepDays   Dumps mais antigos que isso sao apagados (padrao 14).
#>
[CmdletBinding()]
param(
    [string]$Container = $env:MV_PG_CONTAINER,
    [string]$Database = $(if ($env:MV_DB_NAME) { $env:MV_DB_NAME } else { 'malhaviva' }),
    [string]$User = $env:MV_DB_USER,
    [string]$OutDir = $(if ($env:MV_BACKUP_DIR) { $env:MV_BACKUP_DIR } else { Join-Path $HOME 'malhaviva-backups' }),
    [int]$KeepDays = 14
)

$ErrorActionPreference = 'Stop'
if (-not $Container) { throw 'Informe -Container ou MV_PG_CONTAINER.' }
if (-not $User) { throw 'Informe -User ou MV_DB_USER.' }

function Invoke-Docker {
    & docker @args
    if ($LASTEXITCODE -ne 0) { throw "docker $($args -join ' ') falhou (codigo $LASTEXITCODE)" }
}

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$remote = "/tmp/mv-backup-$stamp"
$local = Join-Path $OutDir "malhaviva-$stamp.dump"
$manifest = Join-Path $OutDir "malhaviva-$stamp.manifest"
$ok = $false

try {
    Invoke-Docker exec $Container mkdir -p $remote
    foreach ($f in 'dump.sql', 'counts.sql') { Invoke-Docker cp (Join-Path $PSScriptRoot $f) "${Container}:$remote/$f" }
    Invoke-Docker exec -e PGPASSWORD -e "MV_USER=$User" -e "MV_DB=$Database" -e "MV_DIR=$remote" $Container `
        psql --username=$User --dbname=$Database --no-psqlrc -qAt -f "$remote/dump.sql"
    Invoke-Docker cp "${Container}:$remote/db.dump" $local
    Invoke-Docker cp "${Container}:$remote/db.manifest" $manifest
    if (-not (Test-Path $local) -or (Get-Item $local).Length -eq 0) { throw "Dump vazio ou ausente: $local" }
    $hash = (Get-FileHash -Algorithm SHA256 $local).Hash.ToLower()
    Set-Content -Path $manifest -Encoding ascii -Value (@("sha256|$hash") + @(Get-Content $manifest))
    $ok = $true
}
finally {
    if (-not $ok) { Remove-Item -Force -ErrorAction SilentlyContinue $local, $manifest }
    & docker exec $Container rm -rf $remote 2>$null | Out-Null
}

Get-ChildItem -Path $OutDir -Filter 'malhaviva-*' |
    Where-Object { $_.Extension -in '.dump', '.manifest' } |
    Where-Object { $_.LastWriteTime -lt (Get-Date).AddDays(-$KeepDays) } |
    Remove-Item -Force

Write-Output $local
