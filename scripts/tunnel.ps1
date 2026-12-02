# Tunel Cloudflare rapido para o backend local + publicacao da URL num Gist publico (descoberta dinamica do app).
# Uso:  $env:GH_TOKEN = '<token com escopo gist>'; .\scripts\tunnel.ps1 -GistId <id-do-gist>
# O token vem so da variavel GH_TOKEN (nunca grave em arquivo nem no git). Ctrl+C encerra e remove o container.
# Se o tunel cair (ou /v1/health falhar 3x seguidas), reinicia e republica a nova URL, em loop.
# Usa o cloudflared do PATH se existir; senao, a imagem Docker cloudflare/cloudflared.
param(
    [Parameter(Mandatory)][string]$GistId,
    [string]$File = 'config.json',
    [int]$Port = 8080,
    [string]$Image = 'cloudflare/cloudflared:2025.11.1',
    [int]$CheckSeconds = 15
)
$ErrorActionPreference = 'Stop'
if (-not $env:GH_TOKEN) { throw 'Defina GH_TOKEN (token com escopo gist) antes de rodar.' }

$name = 'mv-tunnel'
$urlRegex = 'https://[a-z0-9-]+\.trycloudflare\.com'
$local = Get-Command cloudflared -ErrorAction SilentlyContinue

# Chamadas nativas via cmd: no PowerShell 5.1 o stderr do docker vira erro terminante com ErrorActionPreference=Stop.
function Invoke-Docker([string]$cmdline) { cmd /c "docker $cmdline 2>&1" }

function Stop-Tunnel {
    Invoke-Docker "rm -f $name" | Out-Null
    if ($script:proc -and -not $script:proc.HasExited) { $script:proc.Kill() }
    $script:proc = $null
}

function Start-Tunnel {
    Stop-Tunnel
    if ($local) {
        $script:log = Join-Path $env:TEMP 'mv-tunnel.log'
        Remove-Item $script:log, "$script:log.err" -ErrorAction SilentlyContinue
        $script:proc = Start-Process $local.Source -ArgumentList 'tunnel', '--no-autoupdate', '--url', "http://localhost:$Port" `
            -RedirectStandardOutput $script:log -RedirectStandardError "$script:log.err" -WindowStyle Hidden -PassThru
    } else {
        Invoke-Docker "run -d --name $name $Image tunnel --no-autoupdate --url http://host.docker.internal:$Port" | Out-Null
    }
}

function Test-TunnelAlive {
    if ($local) { return ($script:proc -and -not $script:proc.HasExited) }
    return ((Invoke-Docker "inspect -f {{.State.Running}} $name") -eq 'true')
}

function Read-TunnelLog {
    if ($local) { (Get-Content $script:log, "$script:log.err" -ErrorAction SilentlyContinue) -join "`n" }
    else { (Invoke-Docker "logs $name") -join "`n" }
}

function Get-TunnelUrl {
    for ($i = 0; $i -lt 40; $i++) {
        $m = [regex]::Match((Read-TunnelLog), $urlRegex)
        if ($m.Success) { return $m.Value }
        if (-not (Test-TunnelAlive)) { return $null }
        Start-Sleep 1
    }
    return $null
}

function Test-Health([string]$url, [int]$tries = 1) {
    for ($i = 0; $i -lt $tries; $i++) {
        try {
            if ((Invoke-WebRequest "$url/v1/health" -UseBasicParsing -TimeoutSec 8).StatusCode -eq 200) { return $true }
        } catch { }
        if ($i -lt $tries - 1) { Start-Sleep 3 }
    }
    return $false
}

function Publish-Url([string]$url) {
    $iso = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
    $content = (@{ baseUrl = $url; updatedAt = $iso } | ConvertTo-Json -Compress)
    $body = @{ files = @{ $File = @{ content = $content } } } | ConvertTo-Json -Depth 5 -Compress
    $headers = @{ Authorization = "Bearer $env:GH_TOKEN"; 'X-GitHub-Api-Version' = '2022-11-28'; 'User-Agent' = 'tunnel-script' }
    $r = Invoke-RestMethod -Method Patch -Uri "https://api.github.com/gists/$GistId" -Headers $headers `
        -ContentType 'application/json' -Body ([Text.Encoding]::UTF8.GetBytes($body))
    $raw = $r.files.$File.raw_url -replace '/raw/[0-9a-f]{40}/', '/raw/'
    Write-Host "[$iso] Gist atualizado: $content"
    Write-Host "  CONFIG_URL (sempre a versao mais recente): $raw"
}

try {
    while ($true) {
        Start-Tunnel
        $url = Get-TunnelUrl
        if (-not $url) { Write-Warning 'Tunel nao informou URL; reiniciando em 5 s.'; Stop-Tunnel; Start-Sleep 5; continue }
        if (-not (Test-Health $url 10)) { Write-Warning "GET $url/v1/health nao deu 200 (servidor local no ar na porta $Port?); reiniciando em 5 s."; Stop-Tunnel; Start-Sleep 5; continue }
        Write-Host "Tunel no ar e saudavel: $url"
        try { Publish-Url $url } catch { Write-Warning "Falha ao publicar no Gist: $($_.Exception.Message)"; Stop-Tunnel; Start-Sleep 5; continue }
        $fails = 0
        while ((Test-TunnelAlive) -and $fails -lt 3) {
            Start-Sleep $CheckSeconds
            if (Test-Health $url) { $fails = 0 } else { $fails++ }
        }
        Write-Warning 'Tunel caiu ou ficou sem resposta; reiniciando.'
    }
} finally {
    Stop-Tunnel
}
