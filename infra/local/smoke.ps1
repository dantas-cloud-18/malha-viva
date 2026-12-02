# Executado em 2026-12-02 pela sessao dos itens 3 e 4 da S-025: 7 de 7 passos (apos a correcao de "${What}:" para o PowerShell 5.1).
# Teste de fumaca da API (S-025): health, cadastro, login, refresh (sem e com X-Auth-Reason: restore), token invalido
# e reuso. Roda em qualquer PC com PowerShell 5.1+, contra qualquer URL (127.0.0.1 ou o IP da LAN).
# Uso:  .\smoke.ps1 -BaseUrl http://127.0.0.1:8081
# Cria UMA conta de teste (@s025_xxxxxxxx) com senha aleatoria que nao e impressa. Nao grava nada fora do servidor.
param([Parameter(Mandatory)][string]$BaseUrl)
$ErrorActionPreference = 'Stop'
$base = $BaseUrl.TrimEnd('/') + '/v1'
$results = New-Object System.Collections.ArrayList

function Invoke-Api([string]$Method, [string]$Path, $Body = $null, [hashtable]$Headers = @{}) {
    $p = @{ Uri = "$base$Path"; Method = $Method; UseBasicParsing = $true; Headers = $Headers; TimeoutSec = 30 }
    if ($null -ne $Body) { $p.Body = ($Body | ConvertTo-Json -Compress); $p.ContentType = 'application/json' }
    $status = 0; $text = ''
    try {
        $r = Invoke-WebRequest @p
        $status = [int]$r.StatusCode; $text = $r.Content
    } catch {
        $resp = $_.Exception.Response
        if (-not $resp) { throw }
        $status = [int]$resp.StatusCode
        if ($_.ErrorDetails -and $_.ErrorDetails.Message) { $text = $_.ErrorDetails.Message }
        else { try { $text = (New-Object IO.StreamReader($resp.GetResponseStream())).ReadToEnd() } catch { $text = '' } }
    }
    $json = $null
    if ($text) { try { $json = $text | ConvertFrom-Json } catch { } }
    [pscustomobject]@{ Status = $status; Json = $json; Text = $text }
}

function Step([string]$Name, [scriptblock]$Body) {
    try {
        $detail = & $Body
        [void]$results.Add([pscustomobject]@{ Passo = $Name; Resultado = 'OK'; Detalhe = "$detail" })
    } catch {
        [void]$results.Add([pscustomobject]@{ Passo = $Name; Resultado = 'FALHA'; Detalhe = $_.Exception.Message })
    }
}

function Expect([int]$Got, [int]$Want, [string]$What) { if ($Got -ne $Want) { throw "${What}: esperado HTTP $Want, veio $Got" } }

$chars = [char[]]'abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789'
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
function New-Rand([int]$n) { $b = New-Object byte[] $n; $rng.GetBytes($b); -join ($b | ForEach-Object { $chars[$_ % $chars.Length] }) }
$handle = '@s025_' + (New-Rand 8)
$password = (New-Rand 24)
$state = @{}

Step 'GET /v1/health' {
    $r = Invoke-Api GET '/health'
    Expect $r.Status 200 'health'
    if ($r.Json.status -ne 'ok') { throw "status=$($r.Json.status)" }
    "200 status=ok"
}
Step 'Cadastro' {
    $r = Invoke-Api POST '/auth/accounts' @{ handle = $handle; password = $password; birth_date = '1990-01-01' }
    Expect $r.Status 201 'cadastro'
    "201 conta $handle"
}
Step 'Login' {
    $body = @{ handle = $handle; password = $password; device_label = 'smoke S-025' }
    $r = Invoke-Api POST '/auth/token' $body
    if ($r.Status -eq 403 -and $r.Text -match 'captcha') { $body.captcha_token = 'dev-captcha'; $r = Invoke-Api POST '/auth/token' $body }
    Expect $r.Status 200 'login'
    $state.refresh = $r.Json.refresh_token; $state.access = $r.Json.access_token
    '200 com par de tokens'
}
Step 'Refresh sem cabecalho (REFRESH OK)' {
    $r = Invoke-Api POST '/auth/refresh' @{ refresh_token = $state.refresh }
    Expect $r.Status 200 'refresh'
    $state.old = $state.refresh; $state.refresh = $r.Json.refresh_token
    '200, refresh rotacionado'
}
Step 'Refresh com X-Auth-Reason: restore (RESTORE OK)' {
    $r = Invoke-Api POST '/auth/refresh' @{ refresh_token = $state.refresh } @{ 'X-Auth-Reason' = 'restore' }
    Expect $r.Status 200 'restore'
    $state.refresh = $r.Json.refresh_token
    '200, refresh rotacionado'
}
Step 'Refresh com token desconhecido (UNKNOWN)' {
    $r = Invoke-Api POST '/auth/refresh' @{ refresh_token = 'token-desconhecido-s025' }
    Expect $r.Status 401 'token desconhecido'
    '401'
}
Step 'Reuso de refresh ja trocado (REUSE, revoga a familia)' {
    $r = Invoke-Api POST '/auth/refresh' @{ refresh_token = $state.old }
    Expect $r.Status 401 'reuso'
    $r2 = Invoke-Api POST '/auth/refresh' @{ refresh_token = $state.refresh }
    Expect $r2.Status 401 'familia revogada'
    '401 no reuso e 401 no token mais novo (familia inteira revogada)'
}

$results | Format-Table -AutoSize -Wrap
$failed = @($results | Where-Object { $_.Resultado -ne 'OK' }).Count
Write-Host "Conta de teste: $handle (senha aleatoria nao exibida)"
if ($failed) { Write-Host "$failed passo(s) com FALHA." -ForegroundColor Red; exit 1 } else { Write-Host 'Todos os passos OK.' -ForegroundColor Green }
