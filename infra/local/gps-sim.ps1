# ATENCAO: escrito em 2026-12-02 e AINDA NAO EXECUTADO (a execucao dos itens 3 e 4 da S-025 ficou com outra sessao).
# GPS simulado (S-025): percorre o traçado do Ramal Santa Cruz (da API) e envia lotes assinados para
# POST /v1/telemetry/tokens e /v1/telemetry/batches, como o app faz. Nenhum dado real: posicoes sinteticas.
# Uso:  .\gps-sim.ps1 -BaseUrl http://127.0.0.1:8081 [-Batches 6] [-SamplesPerBatch 5] [-SpeedMps 14]
# Requer o servidor com MALHAVIVA_DEV_INTEGRITY=true (a pilha local ja sobe assim).
param(
    [Parameter(Mandatory)][string]$BaseUrl,
    [int]$Batches = 6,
    [int]$SamplesPerBatch = 5,
    [double]$SpeedMps = 14
)
$ErrorActionPreference = 'Stop'
$base = $BaseUrl.TrimEnd('/') + '/v1'

function ConvertTo-B64Url([byte[]]$bytes) { [Convert]::ToBase64String($bytes).TrimEnd('=').Replace('+', '-').Replace('/', '_') }
function ConvertFrom-B64Url([string]$s) {
    $t = $s.Replace('-', '+').Replace('_', '/')
    switch ($t.Length % 4) { 2 { $t += '==' } 3 { $t += '=' } }
    [Convert]::FromBase64String($t)
}
function Get-Sha256Hex([byte[]]$bytes) { ([Security.Cryptography.SHA256]::Create().ComputeHash($bytes) | ForEach-Object { '{0:x2}' -f $_ }) -join '' }

function Send-Json([string]$Path, [string]$Json, [hashtable]$Headers = @{}) {
    $bytes = [Text.Encoding]::UTF8.GetBytes($Json)
    try {
        $r = Invoke-WebRequest -Uri "$base$Path" -Method Post -Body $bytes -ContentType 'application/json' -Headers $Headers -UseBasicParsing -TimeoutSec 30
        [pscustomobject]@{ Status = [int]$r.StatusCode; Text = $r.Content }
    } catch {
        $resp = $_.Exception.Response
        if (-not $resp) { throw }
        $text = if ($_.ErrorDetails -and $_.ErrorDetails.Message) { $_.ErrorDetails.Message } else { '' }
        [pscustomobject]@{ Status = [int]$resp.StatusCode; Text = $text }
    }
}

# 1) tracado: segmentos em ordem, cada um um LineString [lon, lat]
$net = Invoke-RestMethod -Uri "$base/network/corridors/RAMAL_SANTA_CRUZ" -TimeoutSec 30
$line = New-Object System.Collections.ArrayList
foreach ($seg in $net.segments) { foreach ($c in $seg.line.coordinates) { [void]$line.Add(@([double]$c[0], [double]$c[1])) } }
if ($line.Count -lt 2) { throw 'Tracado vazio: a malha (V11) nao foi aplicada?' }
$K = 111320.0
function Get-Dist($a, $b) { [math]::Sqrt([math]::Pow(($a[0] - $b[0]) * $K * [math]::Cos($a[1] * [math]::PI / 180), 2) + [math]::Pow(($a[1] - $b[1]) * $K, 2)) }
$cum = New-Object System.Collections.ArrayList; [void]$cum.Add(0.0)
for ($i = 1; $i -lt $line.Count; $i++) { [void]$cum.Add($cum[$i - 1] + (Get-Dist $line[$i - 1] $line[$i])) }
function Get-PointAt([double]$s) {
    $s = [math]::Max(0.0, [math]::Min($cum[$cum.Count - 1], $s))
    $i = 1; while ($i -lt $cum.Count - 1 -and $cum[$i] -lt $s) { $i++ }
    $t = ($s - $cum[$i - 1]) / [math]::Max(1e-6, $cum[$i] - $cum[$i - 1])
    @(($line[$i - 1][0] + ($line[$i][0] - $line[$i - 1][0]) * $t), ($line[$i - 1][1] + ($line[$i][1] - $line[$i - 1][1]) * $t))
}
$start = $cum[$cum.Count - 1] * 0.5   # comeca no meio do ramal, rumo a Santa Cruz (km crescente)

# 2) token anonimo (integridade de desenvolvimento)
$tok = Send-Json '/telemetry/tokens' '{"platform":"android","integrity_token":"dev-integrity"}'
if ($tok.Status -ne 201) { throw "token de telemetria: HTTP $($tok.Status) (servidor sem MALHAVIVA_DEV_INTEGRITY=true?)" }
$issued = $tok.Text | ConvertFrom-Json
$key = ConvertFrom-B64Url $issued.signing_key
Write-Host "Token anonimo emitido (HTTP 201); valor e chave nao sao exibidos."

# 3) lotes assinados: HMAC-SHA256(key, "<ts>\n<nonce>\n<sha256hex(corpo)>"), base64url sem padding
$seq = 0; $s = $start; $summary = @()
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
for ($b = 0; $b -lt $Batches; $b++) {
    $samples = @()
    for ($k = 0; $k -lt $SamplesPerBatch; $k++) {
        $seq++
        $p = Get-PointAt $s; $p2 = Get-PointAt ($s + 20)
        $bearing = ([math]::Atan2(($p2[0] - $p[0]) * [math]::Cos($p[1] * [math]::PI / 180), ($p2[1] - $p[1])) * 180 / [math]::PI + 360) % 360
        $ts = [DateTimeOffset]::UtcNow.AddSeconds(-2 * ($SamplesPerBatch - 1 - $k)).ToString('yyyy-MM-ddTHH:mm:ss.fffZ')
        $samples += [ordered]@{
            seq = $seq; ts = $ts; lat = [math]::Round($p[1], 6); lon = [math]::Round($p[0], 6)
            accuracy_m = 5.0; speed_mps = $SpeedMps; bearing_deg = [math]::Round($bearing, 1); motion_state = 'MOVING'
        }
        $s += $SpeedMps * 2
    }
    $json = ([ordered]@{ anon_epoch_id = $issued.anon_epoch_id; corridor = 'RAMAL_SANTA_CRUZ'; samples = $samples } | ConvertTo-Json -Compress -Depth 5)
    $bytes = [Text.Encoding]::UTF8.GetBytes($json)
    $tsMs = [DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds()
    $nb = New-Object byte[] 12; $rng.GetBytes($nb); $nonce = ConvertTo-B64Url $nb
    $hmac = New-Object Security.Cryptography.HMACSHA256 (, $key)
    $sig = ConvertTo-B64Url ($hmac.ComputeHash([Text.Encoding]::UTF8.GetBytes("$tsMs`n$nonce`n$(Get-Sha256Hex $bytes)")))
    $headers = @{ Authorization = "Bearer $($issued.token)"; 'X-Timestamp' = "$tsMs"; 'X-Nonce' = $nonce; 'X-Signature' = $sig }
    $r = Send-Json '/telemetry/batches' $json $headers
    $res = if ($r.Text) { try { $r.Text | ConvertFrom-Json } catch { $null } } else { $null }
    $line1 = "lote $($b + 1)/$Batches -> HTTP $($r.Status)"
    if ($r.Status -eq 202 -and $res) { $line1 += " aceitas=$($res.accepted) rejeitadas=$(($res.rejected.PSObject.Properties | ForEach-Object { "$($_.Name):$($_.Value)" }) -join ',')" }
    Write-Host $line1
    $summary += [pscustomobject]@{ Status = $r.Status }
    Start-Sleep -Milliseconds 1200
}
$ok = @($summary | Where-Object { $_.Status -eq 202 }).Count
Write-Host "Lotes aceitos (202): $ok de $Batches"
if ($ok -ne $Batches) { exit 1 }
