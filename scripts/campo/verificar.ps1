<#
.SYNOPSIS
  Checagens pre-campo do piloto. Imprime PASSOU/FALHOU por item; sai com codigo 1 se algo falhar.
.PARAMETER ToleranciaRelogioS
  Diferenca maxima aceita entre o relogio do PC e a hora da Cloudflare (padrao 10 s).
#>
param([int]$ToleranciaRelogioS = 10)
. "$PSScriptRoot\_comum.ps1"

$script:falhas = 0
function Item([string]$Nome, [bool]$Ok, [string]$Detalhe = '') {
    if ($Ok) { Write-Host ("[PASSOU]  {0}  {1}" -f $Nome, $Detalhe) -ForegroundColor Green }
    else { Write-Host ("[FALHOU]  {0}  {1}" -f $Nome, $Detalhe) -ForegroundColor Red; $script:falhas++ }
}

Write-Host '== Malha Viva: verificacao pre-campo ==' -ForegroundColor Cyan
$dockerOk = $false
try { Exigir-Docker; $dockerOk = $true } catch { }
Item 'Docker rodando' $dockerOk $(if (-not $dockerOk) { 'abra o Docker Desktop' } else { '' })

$url = Ler-UrlSalva
$backendOk = $false; $dbOk = $false
if ($dockerOk) {
    $backendOk = Saude-Local
    $dbOk = ($null -ne (Psql 'SELECT 1'))
}
Item 'Backend /v1/health (local)' $backendOk $(if (-not $backendOk) { 'rode .\scripts\campo\iniciar.ps1' } else { '' })
Item 'Banco responde' $dbOk

if ($dockerOk) {
    $img = (Dc images backend --format '{{.ID}} criada {{.CreatedSince}}' 2>$null | Out-String).Trim()
    $sha = (& git -C $script:Raiz rev-parse --short HEAD 2>$null)
    Item 'Versao do backend' ([bool]$img) "imagem: $img | repo HEAD: $sha"
    if ($img -match 'month|year|week') { Write-Host '          aviso: imagem antiga; rode iniciar.ps1 para reconstruir' -ForegroundColor DarkYellow }
}

# Tunel visto de fora (a requisicao sai do PC e volta pela Cloudflare)
$tunelOk = $false; $dataHdr = $null
if ($url) {
    $r = Http-Get "$url/v1/health"
    $tunelOk = ($r.Codigo -eq 200)
    $dataHdr = $r.Data
}
Item 'Tunel responde pela URL publica' $tunelOk $(if ($url) { $url } else { 'sem URL salva: rode iniciar.ps1' })
if ($url -and $dockerOk) {
    $atual = Url-DoTunel
    Item 'URL salva = URL do tunel atual' ($atual -eq $url) $(if ($atual -ne $url) { "atual: $atual" } else { '' })
}

# Relogio: diferenca para o cabecalho Date da Cloudflare
$relOk = $false; $det = 'sem referencia (sem internet)'
if (-not $dataHdr) { $dataHdr = (Http-Get 'https://www.cloudflare.com/cdn-cgi/trace').Data }
if ($dataHdr) {
    $ref = [datetimeoffset]::Parse($dataHdr)
    $dif = [math]::Abs(([datetimeoffset]::UtcNow - $ref).TotalSeconds)
    $relOk = ($dif -le $ToleranciaRelogioS)
    $det = ('diferenca {0:N1} s (tolerancia {1} s)' -f $dif, $ToleranciaRelogioS)
}
Item 'Hora do PC correta' $relOk "$det; se falhar: w32tm /resync (como administrador)"

# Migracoes Flyway e rede semeada
if ($dbOk) {
    $esperadas = (Get-ChildItem (Join-Path $script:Raiz 'backend\src\main\resources\db\migration') -Filter 'V*__*.sql').Count
    $feitas = Psql 'SELECT count(*) FROM flyway_schema_history WHERE success'
    $falhou = Psql 'SELECT count(*) FROM flyway_schema_history WHERE NOT success'
    Item 'Migracoes Flyway' ($feitas -eq "$esperadas" -and $falhou -eq '0') "aplicadas=$feitas esperadas=$esperadas com_erro=$falhou"
    $est = Psql "SELECT count(*) FROM stations WHERE corridor_id='$($script:Corredor)'"
    Item 'Corredor semeado com 23 estacoes' ($est -eq '23') "estacoes=$est"
} else {
    Item 'Migracoes Flyway' $false 'banco indisponivel'
    Item 'Corredor semeado com 23 estacoes' $false 'banco indisponivel'
}

# Ingestao aberta para o piloto: o servidor so emite token para o literal de teste com MALHAVIVA_DEV_INTEGRITY=true
$ingOk = $false; $detIng = ''
if ($url) {
    try {
        $body = '{"platform":"android","integrity_token":"' + $script:TokenTeste + '"}'
        $resp = Invoke-WebRequest -Uri "$url/v1/telemetry/tokens" -Method Post -Body $body -ContentType 'application/json' -UseBasicParsing -TimeoutSec 10
        $ingOk = ($resp.StatusCode -eq 201)
    } catch {
        $c = 0
        if ($_.Exception.Response) { $c = [int]$_.Exception.Response.StatusCode }
        if ($c -eq 401) { $detIng = 'HTTP 401: MALHAVIVA_DEV_INTEGRITY nao esta true em infra\oracle\.env (ingestao fechada)' }
        elseif ($c -eq 429) { $detIng = 'HTTP 429: limite por IP; espere 1 min e rode de novo' }
        else { $detIng = "HTTP $c" }
    }
} else { $detIng = 'sem URL' }
Item 'Ingestao aberta (token de teste aceito)' $ingOk $detIng

Write-Host ''
if ($script:falhas -eq 0) { Write-Host 'TUDO PASSOU. Pode ir a campo.' -ForegroundColor Green; exit 0 }
Write-Host "$($script:falhas) item(ns) FALHOU/FALHARAM. Corrija antes de sair (veja docs\planos\CAMPO-RUNBOOK.md)." -ForegroundColor Red
exit 1
