# Funcoes comuns dos scripts de campo (uso: . "$PSScriptRoot\_comum.ps1"). Nao execute direto.
# Continue: no PowerShell 5.1, stderr de executavel nativo (docker) virtualiza erro com 'Stop'. Falhas via $LASTEXITCODE/throw.
$ErrorActionPreference = 'Continue'
$script:Raiz     = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$script:InfraDir = Join-Path $script:Raiz 'infra\oracle'
$script:CampoDir = Join-Path $env:USERPROFILE 'malha-viva-campo'   # fora do repositorio
$script:UrlFile  = Join-Path $script:CampoDir 'url-servidor.txt'
$script:Corredor = 'RAMAL_SANTA_CRUZ'
$script:DbUser   = 'malhaviva'
$script:DbName   = 'malhaviva'
$script:TokenTeste = 'dev-integrity'  # aceito so com MALHAVIVA_DEV_INTEGRITY=true no servidor

function Dc {
    # docker compose do piloto (db + backend + tunel) a partir de infra\oracle
    Push-Location $script:InfraDir
    try { & docker compose -f docker-compose.yml -f docker-compose.tunnel.yml @args } finally { Pop-Location }
}

function Exigir-Docker {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        throw 'Docker nao encontrado. Instale o Docker Desktop (https://www.docker.com/products/docker-desktop) e abra-o.'
    }
    & docker info *> $null
    if ($LASTEXITCODE -ne 0) {
        throw 'Docker instalado mas nao esta rodando. Abra o Docker Desktop, espere o icone ficar verde e rode de novo.'
    }
}

function Exigir-Env {
    if (-not (Test-Path (Join-Path $script:InfraDir '.env'))) {
        throw 'Falta infra\oracle\.env. Copie infra\oracle\.env.example para infra\oracle\.env, preencha os segredos e deixe MALHAVIVA_DEV_CAPTCHA=true e MALHAVIVA_DEV_INTEGRITY=true (piloto).'
    }
}

function Ler-UrlSalva {
    if (Test-Path $script:UrlFile) { return (Get-Content $script:UrlFile -Raw).Trim() }
    return $null
}

function Url-DoTunel {
    # ultima URL trycloudflare nos logs do container do tunel; $null se nao houver
    $log = (Dc logs tunnel --no-color 2>&1 | Out-String)
    $m = [regex]::Matches($log, 'https://[a-z0-9-]+\.trycloudflare\.com')
    if ($m.Count -gt 0) { return $m[$m.Count - 1].Value }
    return $null
}

function Http-Get([string]$Url, [int]$TimeoutS = 10) {
    # devolve Codigo, Corpo, Data (cabecalho Date); Codigo 0 se a conexao falhar
    try {
        $r = Invoke-WebRequest -Uri $Url -UseBasicParsing -TimeoutSec $TimeoutS
        return [pscustomobject]@{ Codigo = [int]$r.StatusCode; Corpo = $r.Content; Data = $r.Headers['Date'] }
    } catch {
        $resp = $_.Exception.Response
        if ($resp) { return [pscustomobject]@{ Codigo = [int]$resp.StatusCode; Corpo = ''; Data = $null } }
        return [pscustomobject]@{ Codigo = 0; Corpo = ''; Data = $null }
    }
}

function Saude-Local {
    # health por dentro do container (o backend nao publica porta no host)
    $out = (Dc exec -T backend curl -fsS http://127.0.0.1:8080/v1/health 2>$null | Out-String)
    return ($LASTEXITCODE -eq 0 -and $out -match '"ok"')
}

function Psql([string]$Sql) {
    # saida crua, sem cabecalho; $null se falhar
    $out = Dc exec -T db psql -U $script:DbUser -d $script:DbName -At -c $Sql 2>$null
    if ($LASTEXITCODE -ne 0) { return $null }
    return (($out | Out-String).Trim())
}
