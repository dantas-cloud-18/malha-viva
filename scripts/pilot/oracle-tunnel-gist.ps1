# Republica no Gist a URL do tunel do piloto (oracle-tunnel-1), que MUDA a cada reinicio (tunel rapido da Cloudflare).
# Mesma ideia do scripts/tunnel.ps1, mas para o container do oracle, que ele nao vigia.
#   .\oracle-tunnel-gist.ps1 -DryRun      le a URL atual, valida o health e mostra o que publicaria (nao grava nada)
#   .\oracle-tunnel-gist.ps1              publica a URL atual no Gist (use para apontar o Gist ao oracle)
#   .\oracle-tunnel-gist.ps1 -Restart -ConfirmRestart REINICIAR-ORACLE-TUNNEL
#                                          REINICIA o oracle-tunnel-1 (a URL muda), espera a nova URL, valida o health e
#                                          republica, imprimindo a linha do tempo (T0 = health 200 + Gist com a URL nova)
# Credencial do Gist: variavel GH_TOKEN com um token SO de gist (D-029). O login do gh so com -UseGhLogin (excecao).
# Nunca imprime o token.
# So o oracle-tunnel-1 e tocado, e so com -Restart. O oracle-backend e o oracle-db nao sao tocados.
param(
    [string]$GistId = 'b204155adf4433c663783be8396100d0',
    [string]$File = 'config.json',
    [string]$Tunnel = 'oracle-tunnel-1',
    [switch]$Restart,
    [string]$ConfirmRestart = '',
    [switch]$DryRun,
    [switch]$UseGhLogin,
    [int]$WaitSeconds = 120
)
$ErrorActionPreference = 'Continue'
$urlRegex = 'https://[a-z0-9-]+\.trycloudflare\.com'
$t = [ordered]@{}
function Mark([string]$name) { $t[$name] = [DateTimeOffset]::UtcNow; Write-Host ("{0:HH:mm:ss.fff}Z  {1}" -f $t[$name], $name) }

docker inspect $Tunnel *> $null
if ($LASTEXITCODE) { throw "Container '$Tunnel' nao encontrado." }

$since = [DateTimeOffset]::UtcNow.AddSeconds(-1).ToString('yyyy-MM-ddTHH:mm:ssZ')
if ($Restart) {
    if ($ConfirmRestart -ne 'REINICIAR-ORACLE-TUNNEL') { throw "-Restart exige -ConfirmRestart REINICIAR-ORACLE-TUNNEL (a URL publica vai mudar)." }
    if ($DryRun) { throw '-Restart e -DryRun juntos nao fazem sentido.' }
    Mark 'reinicio_do_tunel_solicitado'
    $since = [DateTimeOffset]::UtcNow.AddSeconds(-1).ToString('yyyy-MM-ddTHH:mm:ssZ')
    docker restart $Tunnel 2>&1 | Out-Null
    if ($LASTEXITCODE) { throw 'docker restart falhou.' }
    Mark 'container_reiniciado'
}

# 1) URL: no reinicio, so vale a que aparece depois dele; sem reinicio, a mais recente do log
$url = $null
$deadline = [DateTimeOffset]::UtcNow.AddSeconds($WaitSeconds)
while ([DateTimeOffset]::UtcNow -lt $deadline) {
    $logText = if ($Restart) { docker logs $Tunnel --since $since 2>&1 } else { docker logs $Tunnel 2>&1 }
    $m = [regex]::Matches(($logText -join "`n"), $urlRegex)
    if ($m.Count -gt 0) { $url = $m[$m.Count - 1].Value; break }
    Start-Sleep -Milliseconds 700
}
if (-not $url) { throw "Nao apareceu URL do tunel em $WaitSeconds s." }
Mark "url_encontrada ($url)"

# 2) health pela URL publica
$healthy = $false
for ($i = 0; $i -lt 30 -and -not $healthy; $i++) {
    try { if ((Invoke-WebRequest "$url/v1/health" -UseBasicParsing -TimeoutSec 8).StatusCode -eq 200) { $healthy = $true } } catch { }
    if (-not $healthy) { Start-Sleep -Seconds 2 }
}
if (-not $healthy) { throw "GET $url/v1/health nao deu 200: o Gist NAO foi atualizado." }
Mark 'health_200_pela_url_publica'

$iso = [DateTimeOffset]::UtcNow.ToString('yyyy-MM-ddTHH:mm:ssZ')
$content = (@{ baseUrl = $url; updatedAt = $iso } | ConvertTo-Json -Compress)
if ($DryRun) {
    Write-Host "DRY-RUN: publicaria no Gist $GistId ($File): $content"
    return
}

# 3) publica e confere o raw
# D-029 (b): o token do Gist deve ter SO o escopo `gist`. O login do gh costuma ter escopos maiores (gist, read:org,
# repo, workflow), entao NAO e usado por padrao: defina GH_TOKEN com um token so de gist. -UseGhLogin existe so como
# excecao consciente e precisa de aceite por escrito do Luciano.
$token = $env:GH_TOKEN
if (-not $token -and $UseGhLogin) {
    Write-Warning 'Usando o token do login do gh (escopos maiores que `gist`): excecao a D-029 (b).'
    $token = (gh auth token 2>$null)
}
if (-not $token) { throw 'Sem credencial so-gist para o Gist: defina GH_TOKEN (token com apenas o escopo gist, criado pelo Luciano).' }
$body = @{ files = @{ $File = @{ content = $content } } } | ConvertTo-Json -Depth 5 -Compress
$headers = @{ Authorization = "Bearer $token"; 'X-GitHub-Api-Version' = '2022-11-28'; 'User-Agent' = 'oracle-tunnel-gist' }
$r = Invoke-RestMethod -Method Patch -Uri "https://api.github.com/gists/$GistId" -Headers $headers -ContentType 'application/json' -Body ([Text.Encoding]::UTF8.GetBytes($body))
Mark 'gist_publicado'
$rawUrl = ($r.files.$File.raw_url -replace '/raw/[0-9a-f]{40}/', '/raw/')
# O raw e eventualmente consistente: em 02/12 a primeira leitura ja trouxe a URL nova, mas outras leituras seguintes
# ainda traziam a antiga por cerca de 25 s. Por isso o T0 so vale depois de 3 leituras seguidas com a URL nova.
$streak = 0; $first = $false
$stableDeadline = [DateTimeOffset]::UtcNow.AddSeconds(120)
while ($streak -lt 3 -and [DateTimeOffset]::UtcNow -lt $stableDeadline) {
    $hit = $false
    try {
        $got = (Invoke-WebRequest "${rawUrl}?t=$([DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds())&n=$([guid]::NewGuid().ToString('N'))" -UseBasicParsing -TimeoutSec 8).Content
        if ($got -match [regex]::Escape($url)) { $hit = $true }
    } catch { }
    if ($hit) { if (-not $first) { $first = $true; Mark 'gist_raw_primeira_leitura_com_url_nova' }; $streak++ } else { $streak = 0 }
    if ($streak -lt 3) { Start-Sleep -Seconds 2 }
}
if ($streak -lt 3) { throw 'O raw do Gist nao ficou estavel com a URL nova em 120 s.' }
Mark 'gist_raw_estavel_3_leituras_seguidas  (= T0 conservador do C1)'

$first = $t.Values | Select-Object -First 1
Write-Host ''
Write-Host "CONFIG_URL: $rawUrl"
Write-Host "Conteudo publicado: $content"
Write-Host ("Tempo total ate o Gist ter a URL nova: {0:N1} s (desde a primeira marca)" -f (($t.Values | Select-Object -Last 1) - $first).TotalSeconds)
