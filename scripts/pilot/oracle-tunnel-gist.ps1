# Republica no Gist a URL do tunel do piloto (oracle-tunnel-1), que MUDA a cada reinicio (tunel rapido da Cloudflare).
# Mesma ideia do scripts/tunnel.ps1, mas para o container do oracle, que ele nao vigia.
#   .\oracle-tunnel-gist.ps1 -DryRun      confere a credencial e o tunel; le a URL atual, valida o health e mostra o que
#                                         publicaria (nao grava nada, nao reinicia nada)
#   .\oracle-tunnel-gist.ps1              publica a URL atual no Gist (use para apontar o Gist ao oracle)
#   .\oracle-tunnel-gist.ps1 -Restart -ConfirmRestart REINICIAR-ORACLE-TUNNEL
#                                         REINICIA o oracle-tunnel-1 (a URL muda), espera a nova URL, valida o health e
#                                         republica, imprimindo a linha do tempo (T0 = raw do Gist estavel com a URL nova)
# ORDEM DE SEGURANCA (parecer da TEMIS): a credencial do Gist e VALIDADA ANTES de qualquer reinicio. Se ela faltar ou
# for invalida, o script aborta sem tocar no tunel. O -DryRun faz a mesma checagem.
# Credencial: GH_TOKEN (so gist, D-029; tem prioridade). Sem ele, o login do gh so com -AceitarTokenAmplo (risco aceito
# pelo Luciano, D-041), registrando o uso em %USERPROFILE%\malhaviva-backups\gist-publish.log. Nunca imprime o token.
# So o oracle-tunnel-1 e tocado, e so com -Restart. O oracle-backend e o oracle-db nao sao tocados.
param(
    # ID do Gist fora do repositorio publico: -GistId ou $env:MALHAVIVA_GIST_ID (malhaviva-tunnel.env)
    [string]$GistId = $env:MALHAVIVA_GIST_ID,
    [string]$File = 'config.json',
    [string]$Tunnel = 'oracle-tunnel-1',
    [switch]$Restart,
    [string]$ConfirmRestart = '',
    [switch]$DryRun,
    [switch]$AceitarTokenAmplo,
    [int]$WaitSeconds = 120
)
$ErrorActionPreference = 'Continue'
$urlRegex = 'https://[a-z0-9-]+\.trycloudflare\.com'
$t = [ordered]@{}
function Mark([string]$name) { $t[$name] = [DateTimeOffset]::UtcNow; Write-Host ("{0:HH:mm:ss.fff}Z  {1}" -f $t[$name], $name) }

if (-not $GistId) { throw 'Defina -GistId ou $env:MALHAVIVA_GIST_ID (o ID nao fica mais no repositorio).' }
if ($Restart -and $DryRun) { throw '-Restart e -DryRun juntos nao fazem sentido.' }
if ($Restart -and $ConfirmRestart -ne 'REINICIAR-ORACLE-TUNNEL') { throw "-Restart exige -ConfirmRestart REINICIAR-ORACLE-TUNNEL (a URL publica vai mudar)." }

docker inspect $Tunnel *> $null
if ($LASTEXITCODE) { throw "Container '$Tunnel' nao encontrado." }

# 0) CREDENCIAL: resolver e validar ANTES de qualquer reinicio (so leitura: GET /gists/{id} e GET /user)
$ghLog = Join-Path $env:USERPROFILE 'malhaviva-backups\gist-publish.log'
$token = $env:GH_TOKEN
$fonte = ''
if ($token) {
    $fonte = 'GH_TOKEN'
} elseif ($AceitarTokenAmplo) {
    cmd /c 'gh auth status >nul 2>&1'
    if ($LASTEXITCODE -ne 0) { throw 'gh auth status: sem login do gh. Nada foi reiniciado.' }
    $token = (gh auth token 2>$null)
    $fonte = 'login do gh (-AceitarTokenAmplo, D-041)'
}
if (-not $token) { throw 'Sem credencial para o Gist: defina GH_TOKEN (so gist, tem prioridade) ou use -AceitarTokenAmplo (D-041, login do gh). Nada foi reiniciado.' }
$apiHeaders = @{ Authorization = "Bearer $token"; 'X-GitHub-Api-Version' = '2022-11-28'; 'User-Agent' = 'oracle-tunnel-gist' }
try {
    $gist = Invoke-RestMethod -Uri "https://api.github.com/gists/$GistId" -Headers $apiHeaders -TimeoutSec 20
    $me = Invoke-RestMethod -Uri 'https://api.github.com/user' -Headers $apiHeaders -TimeoutSec 20
} catch {
    $sc = if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 'sem resposta' }
    throw "Credencial do Gist invalida ou sem acesso (HTTP $sc). Nada foi reiniciado."
}
if ($me.login -ne $gist.owner.login) { throw "A credencial e do usuario '$($me.login)', mas o Gist e de '$($gist.owner.login)'. Nada foi reiniciado." }
if (-not $gist.files.PSObject.Properties[$File]) { throw "O Gist nao tem o arquivo '$File'. Nada foi reiniciado." }
Write-Host "Credencial do Gist validada ($fonte): usuario dono do Gist, arquivo '$File' presente."
if ($fonte -like 'login do gh*' -and -not $DryRun) {
    $msg = "$((Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')) RISCO ACEITO (D-041): publicacao no Gist $GistId com o token do login do gh (escopos amplos: gist, read:org, repo, workflow); operador=$env:USERNAME"
    Write-Warning $msg
    New-Item -ItemType Directory -Force (Split-Path $ghLog) | Out-Null
    Add-Content -Path $ghLog -Value $msg
}

$since = [DateTimeOffset]::UtcNow.AddSeconds(-1).ToString('yyyy-MM-ddTHH:mm:ssZ')
if ($Restart) {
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
if (-not $url) { throw "Nao apareceu URL do tunel em $WaitSeconds s. SE O TUNEL FOI REINICIADO, o Gist esta com a URL velha: rode .\oracle-tunnel-gist.ps1 -AceitarTokenAmplo para republicar." }
Mark "url_encontrada ($url)"

# 2) health pela URL publica
$healthy = $false
for ($i = 0; $i -lt 30 -and -not $healthy; $i++) {
    try { if ((Invoke-WebRequest "$url/v1/health" -UseBasicParsing -TimeoutSec 8).StatusCode -eq 200) { $healthy = $true } } catch { }
    if (-not $healthy) { Start-Sleep -Seconds 2 }
}
if (-not $healthy) { throw "GET $url/v1/health nao deu 200: o Gist NAO foi atualizado. Se o tunel foi reiniciado, republique quando o health voltar: .\oracle-tunnel-gist.ps1 -AceitarTokenAmplo" }
Mark 'health_200_pela_url_publica'

$iso = [DateTimeOffset]::UtcNow.ToString('yyyy-MM-ddTHH:mm:ssZ')
$content = (@{ baseUrl = $url; updatedAt = $iso } | ConvertTo-Json -Compress)
if ($DryRun) {
    Write-Host "DRY-RUN: credencial validada; publicaria no Gist $GistId ($File): $content"
    return
}

# 3) publica e confere o raw
try {
    $body = @{ files = @{ $File = @{ content = $content } } } | ConvertTo-Json -Depth 5 -Compress
    $r = Invoke-RestMethod -Method Patch -Uri "https://api.github.com/gists/$GistId" -Headers $apiHeaders -ContentType 'application/json' -Body ([Text.Encoding]::UTF8.GetBytes($body))
} catch {
    throw "Falha ao publicar no Gist ($($_.Exception.Message)). O GIST PODE ESTAR COM A URL VELHA: tente de novo com .\oracle-tunnel-gist.ps1 -AceitarTokenAmplo"
}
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

$firstMark = $t.Values | Select-Object -First 1
Write-Host ''
Write-Host "CONFIG_URL: $rawUrl"
Write-Host "Conteudo publicado: $content"
Write-Host ("Tempo total ate o Gist ter a URL nova: {0:N1} s (desde a primeira marca)" -f (($t.Values | Select-Object -Last 1) - $firstMark).TotalSeconds)
