<#
.SYNOPSIS
  Monitor de health do teste de campo (Heimdall). SOMENTE LEITURA: nao altera nada.
  A cada 10 s consulta GET {baseUrl}/v1/health pela URL publica; a cada 30 s le o Gist (raw) com cache-buster.
  Marca no CSV o T0 do C1: 'gist_novo_primeira' (1a leitura com URL diferente da inicial) e
  'gist_novo_estavel_3' (3 leituras seguidas com a URL nova). Mede o caminho PC -> internet -> tunel, nao o 4G.
.PARAMETER Out   Arquivo CSV de saida (fora do repositorio ou em docs/testes/evidencias-*; sem IP, sem coordenadas).
.PARAMETER GistRaw  URL raw do config.json do Gist.
#>
param(
    [Parameter(Mandatory)][string]$Out,
    [string]$GistRaw = 'https://gist.githubusercontent.com/dantas-cloud-18/b204155adf4433c663783be8396100d0/raw/config.json'
)
$base = ''; $inicial = ''; $novo = 0; $marca = ''
'utc;health;ms;baseUrl;gist_updatedAt;marca' | Out-File $Out -Encoding utf8
$i = 0
while ($true) {
    $ts = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ'); $marca = ''; $upd = ''
    if ($i % 3 -eq 0) {
        try {
            # o raw pode vir com BOM UTF-8 (visto em 04/12): retira antes de ler o JSON
            $c = ((Invoke-WebRequest -UseBasicParsing "$GistRaw`?t=$([DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds())" -TimeoutSec 8).Content).TrimStart([char]0xFEFF) | ConvertFrom-Json
            $upd = $c.updatedAt
            # so aceita https://*.trycloudflare.com; qualquer outro host e ignorado (Gist e publico)
            if ($c.baseUrl -notmatch '^https://[a-z0-9-]+\.trycloudflare\.com$') { throw 'baseUrl fora do padrao' }
            if (-not $inicial) { $inicial = $c.baseUrl }
            if ($c.baseUrl -ne $inicial) {
                if ($novo -eq 0) { $marca = 'gist_novo_primeira' }
                $novo++
                if ($novo -eq 3) { $marca = 'gist_novo_estavel_3' }
            } else { $novo = 0 }
            $base = $c.baseUrl
        } catch { $upd = 'gist-erro' }
    }
    $i++
    $ms = ''
    try { $sw = [Diagnostics.Stopwatch]::StartNew(); $h = (Invoke-WebRequest -UseBasicParsing "$base/v1/health" -TimeoutSec 8).StatusCode; $ms = $sw.ElapsedMilliseconds } catch { $h = 'ERR' }
    "$ts;$h;$ms;$base;$upd;$marca" | Out-File $Out -Append -Encoding utf8
    Start-Sleep -Seconds 10
}
