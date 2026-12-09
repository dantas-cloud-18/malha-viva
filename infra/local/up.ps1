# Sobe a pilha local do teste tecnico (S-025) so com docker compose. Idempotente: reaproveita os segredos e o volume.
# Uso:  .\up.ps1 [-Port 8081] [-Lan]
#   padrao     escuta so em 127.0.0.1 (o literal de integridade de teste vale)
#   -Lan       abre para a rede local (2o computador/celular); ai o app precisa do segredo do piloto
#              ($env:MALHAVIVA_PILOT_SECRET definido antes de rodar), porque o literal de teste e recusado fora do 127.0.0.1
#   -Loopback  mantido por compatibilidade (ja e o padrao)
# Os segredos ficam em .runtime\stack.env (ignorado pelo git). Nada aqui apaga dados; para parar: .\down.ps1
param(
    [int]$Port = 8081,
    [switch]$Lan,
    [switch]$Loopback
)
if ($Loopback) { $Lan = $false }
$ErrorActionPreference = 'Continue'
$compose = Join-Path $PSScriptRoot 'docker-compose.yml'
$runtime = Join-Path $PSScriptRoot '.runtime'
$envFile = Join-Path $runtime 'stack.env'

docker info *> $null
if ($LASTEXITCODE) { throw 'Docker nao esta ativo: abra o Docker Desktop e rode de novo.' }

function New-Hex { $b = New-Object byte[] 24; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); ($b | ForEach-Object { '{0:x2}' -f $_ }) -join '' }
function New-B64 { $b = New-Object byte[] 32; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b) }

if (-not (Test-Path $envFile)) {
    New-Item -ItemType Directory -Force $runtime | Out-Null
    $lines = @(
        "DB_PASSWORD=$(New-Hex)",
        "MALHAVIVA_PEPPER=$(New-B64)",
        "MALHAVIVA_JWT_SECRET=$(New-B64)",
        "MALHAVIVA_OTP_KEY=$(New-B64)"
    )
    [IO.File]::WriteAllLines($envFile, $lines)
    Write-Host "Segredos gerados em $envFile (nao commitar; ja esta no .gitignore)."
}

$env:BACKEND_PORT = "$Port"
$env:BACKEND_BIND = if ($Lan) { '0.0.0.0' } else { '127.0.0.1' }

docker compose -f $compose --env-file $envFile up -d --build --wait
if ($LASTEXITCODE) { throw "docker compose up falhou (codigo $LASTEXITCODE). Veja: docker compose -f $compose --env-file $envFile logs" }

docker compose -f $compose --env-file $envFile ps
Write-Host ''
Write-Host "Saude local:  http://127.0.0.1:$Port/v1/health"
if ($Lan) {
    Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue |
        Where-Object { $_.IPAddress -notlike '169.254.*' -and $_.IPAddress -ne '127.0.0.1' -and $_.InterfaceAlias -notmatch 'vEthernet|WSL|Loopback' } |
        ForEach-Object { Write-Host "URL na LAN:   http://$($_.IPAddress):$Port   ($($_.InterfaceAlias))" }
    Write-Host ''
    Write-Host 'Firewall (PowerShell como administrador, uma vez):'
    Write-Host "  New-NetFirewallRule -DisplayName 'Malha Viva S-025 $Port' -Direction Inbound -Protocol TCP -LocalPort $Port -Action Allow -RemoteAddress LocalSubnet -Profile Any"
}
