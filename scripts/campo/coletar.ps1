<#
.SYNOPSIS
  Pos-teste: exporta train_events e resumo da telemetria do dia para CSV (fora do repo) e roda a calibracao.
.PARAMETER Data
  Dia local (America/Sao_Paulo), AAAA-MM-DD. Padrao: hoje.
.PARAMETER Feriados
  Arquivo opcional com datas AAAA-MM-DD (uma por linha), repassado ao calibrar.py.
#>
param(
    [string]$Data = (Get-Date -Format 'yyyy-MM-dd'),
    [string]$Feriados
)
. "$PSScriptRoot\_comum.ps1"

function Exportar([string]$Pasta, [string]$Consulta, [string]$Arquivo) {
    # \copy no psql do container: o CSV sai por stdout, sem arquivo temporario
    $out = Dc exec -T db psql -U $script:DbUser -d $script:DbName -c "\copy ($Consulta) TO STDOUT CSV HEADER"
    if ($LASTEXITCODE -ne 0) { throw "Falha ao exportar $Arquivo" }
    $out | Set-Content -Path (Join-Path $Pasta $Arquivo) -Encoding utf8
}

try {
    if ($Data -notmatch '^\d{4}-\d{2}-\d{2}$') { throw 'Data invalida; use AAAA-MM-DD.' }
    Exigir-Docker
    if ($null -eq (Psql 'SELECT 1')) { throw 'Banco inacessivel. Rode .\scripts\campo\iniciar.ps1 (nao apaga dados).' }
    $py = Get-Command python -ErrorAction SilentlyContinue
    if (-not $py) { throw 'Python 3 nao encontrado no PATH (necessario para a calibracao).' }

    $pasta = Join-Path $script:CampoDir $Data
    New-Item -ItemType Directory -Force $pasta | Out-Null
    # janela do dia em horario do Rio, convertida pelo proprio Postgres
    $ini = "('$Data'::timestamp AT TIME ZONE 'America/Sao_Paulo')"
    $fim = "(('$Data'::timestamp + interval '1 day') AT TIME ZONE 'America/Sao_Paulo')"
    $c = $script:Corredor

    Write-Host "== Coleta de campo $Data -> $pasta ==" -ForegroundColor Cyan
    # Sem identidade de pessoa: train_events so tem train_id inferido; telemetria sai so agregada (sem anon_epoch_id)
    Exportar $pasta "SELECT train_id, corridor_id, direction, event_type, station_id, occurred_at, consensus_devices, confidence FROM train_events WHERE corridor_id = '$c' AND occurred_at >= $ini AND occurred_at < $fim ORDER BY occurred_at" 'eventos.csv'
    Exportar $pasta "SELECT station_id, name, seq_order, km FROM stations WHERE corridor_id = '$c' ORDER BY seq_order" 'estacoes.csv'
    Exportar $pasta "SELECT count(*) AS pontos, count(DISTINCT anon_epoch_id) AS ids_efemeros, min(recorded_at) AS primeiro, max(recorded_at) AS ultimo, round(avg(accuracy_m)::numeric,1) AS precisao_media_m FROM telemetry_points WHERE corridor_id = '$c' AND recorded_at >= $ini AND recorded_at < $fim" 'telemetria-resumo.csv'

    $nEv = @(Get-Content (Join-Path $pasta 'eventos.csv')).Count - 1
    Write-Host "train_events do dia: $nEv"
    Write-Host ('Telemetria (pontos, ids, primeiro, ultimo, precisao): ' + (Get-Content (Join-Path $pasta 'telemetria-resumo.csv') | Select-Object -Last 1))
    Write-Host '(telemetry_points expira em ~24 h pela retencao: colete no mesmo dia.)' -ForegroundColor DarkYellow

    if ($nEv -lt 1) {
        Write-Warning 'Sem eventos de estacao; calibracao pulada. Veja "0 eventos" no CAMPO-RUNBOOK.md.'
    } else {
        $a = @((Join-Path $script:Raiz 'tools\calibracao\calibrar.py'), (Join-Path $pasta 'eventos.csv'),
               '--estacoes', (Join-Path $pasta 'estacoes.csv'), '--saida', (Join-Path $pasta 'calibracao'))
        if ($Feriados) { $a += @('--feriados', $Feriados) }
        & $py.Source @a
        if ($LASTEXITCODE -ne 0) { throw 'calibrar.py falhou.' }
        Write-Host ''
        Write-Host "Gerados: $pasta\calibracao\segment_times.json e relatorio.md" -ForegroundColor Green
        Write-Host 'Para usar: MALHAVIVA_SEGMENT_TIMES (veja o runbook).'
    }
} catch {
    Write-Host "ERRO: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
