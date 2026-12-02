<#
.SYNOPSIS
  Sobe o backend de piloto no PC (Postgres + backend + tunel Cloudflare rapido) e imprime a URL para o app.
.DESCRIPTION
  Idempotente: pode rodar de novo; reaproveita containers e a URL do tunel se ja existirem.
  Use -NovoTunel para forcar uma URL nova (a antiga deixa de valer; digite a nova no app).
  O tunel roda como container (cloudflare/cloudflared, ver infra\oracle\docker-compose.tunnel.yml);
  nao precisa instalar cloudflared no Windows.
  A URL e gravada em %USERPROFILE%\malha-viva-campo\url-servidor.txt (fora do repositorio).
#>
param([switch]$NovoTunel)
. "$PSScriptRoot\_comum.ps1"

try {
    Write-Host '== Malha Viva: iniciar piloto de campo ==' -ForegroundColor Cyan
    Exigir-Docker
    Exigir-Env
    New-Item -ItemType Directory -Force $script:CampoDir | Out-Null

    Write-Host '[1/4] Subindo banco e backend (o primeiro build pode levar alguns minutos)...'
    Dc up -d --build db backend
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao subir db/backend. Veja: cd infra\oracle; docker compose logs backend' }

    Write-Host '[2/4] Esperando o backend responder em /v1/health...'
    $ok = $false
    for ($i = 0; $i -lt 60; $i++) {
        if (Saude-Local) { $ok = $true; break }
        Start-Sleep -Seconds 3
    }
    if (-not $ok) { throw 'Backend nao ficou saudavel em 3 min. Rode: cd infra\oracle; docker compose logs --tail 80 backend' }
    Write-Host '      backend OK' -ForegroundColor Green

    Write-Host '[3/4] Tunel Cloudflare...'
    if ($NovoTunel) { Dc rm -sf tunnel | Out-Null }
    Dc up -d tunnel
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao subir o tunel (imagem cloudflare/cloudflared). Verifique a internet e rode de novo.' }
    $url = $null
    for ($i = 0; $i -lt 30 -and -not $url; $i++) {
        $url = Url-DoTunel
        if (-not $url) { Start-Sleep -Seconds 2 }
    }
    if (-not $url) { throw 'Nao achei a URL trycloudflare.com nos logs. Rode: cd infra\oracle; docker compose -f docker-compose.yml -f docker-compose.tunnel.yml logs tunnel' }

    Write-Host '[4/4] Testando a URL por fora (DNS de tunel novo pode demorar ate ~1 min)...'
    $ext = $false
    for ($i = 0; $i -lt 20; $i++) {
        $r = Http-Get "$url/v1/health"
        if ($r.Codigo -eq 200) { $ext = $true; break }
        Start-Sleep -Seconds 3
    }
    if (-not $ext) { Write-Warning 'URL ainda nao responde. Espere 1 min e rode .\scripts\campo\verificar.ps1.' }

    $anterior = Ler-UrlSalva
    Set-Content -Path $script:UrlFile -Value $url -Encoding ascii
    try { Set-Clipboard -Value $url } catch { }

    Write-Host ''
    Write-Host '=============================================================' -ForegroundColor Green
    Write-Host '  DIGITE NO APP (menu Servidor):' -ForegroundColor Green
    Write-Host "  $url" -ForegroundColor Yellow
    Write-Host '=============================================================' -ForegroundColor Green
    if ($anterior -and $anterior -ne $url) { Write-Host "  (a URL mudou; a anterior era $anterior)" -ForegroundColor DarkYellow }
    Write-Host "  Salva em: $script:UrlFile (copiada para a area de transferencia)"

    # QR opcional: so se o modulo python 'qrcode' existir (nada e enviado para a internet)
    try {
        $py = Get-Command python -ErrorAction Stop
        & $py.Source -c "import qrcode,sys; q=qrcode.QRCode(border=1); q.add_data(sys.argv[1]); q.print_ascii(invert=True)" $url 2>$null
    } catch { }

    Write-Host ''
    Write-Host 'Proximo passo: .\scripts\campo\verificar.ps1. Nao deixe o PC dormir nem feche o Docker Desktop.'
    Write-Host 'Se o tunel reiniciar, a URL muda: rode este script de novo e redigite no app.'
} catch {
    Write-Host "ERRO: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
