# Exclusao manual por janela de tempo, com log (S-027, D-028 beta interno). Rodar LOGO DEPOIS do teste de campo.
# Apaga, dentro de [From, To) (UTC): telemetry_points (recorded_at), train_events (occurred_at) e session_audit (occurred_at).
# NAO apaga: access_logs (Marco Civil art. 15: minimo de 6 meses), contas, dispositivos nem refresh tokens (conta: o titular
# usa "excluir conta" no app / DELETE /v1/me), telemetry_nonces (expiram sozinhos).
#
# Padrao = ENSAIO (so conta, nao apaga). Para apagar de verdade:
#   .\purge-window.ps1 -From 2026-12-02T09:00:00Z -To 2026-12-02T13:00:00Z -Execute -ConfirmWindow "2026-12-02T09:00:00Z..2026-12-02T13:00:00Z"
# Por padrao NAO faz dump previo: o termo promete apagar, e um pg_dump do banco inteiro (hashes, access_logs com IP)
# guardaria o que acabou de ser apagado. Exporte antes o que o relatorio precisa (campo-consultas.ps1) e so entao
# execute. Se mesmo assim quiser a rede de seguranca, use -WithDump: o dump fica fora do repositorio e o log registra o
# prazo de 24 h para apaga-lo (apague e registre).
# O log tem so horario, operador, janela, contagens e (se houver) o hash do dump: nunca o conteudo das linhas.
param(
    [Parameter(Mandatory)][string]$From,
    [Parameter(Mandatory)][string]$To,
    [string]$Container = 'oracle-db-1',
    [string]$LogDir = (Join-Path $env:USERPROFILE 'malhaviva-backups\purge-logs'),
    [switch]$Execute,
    [string]$ConfirmWindow = '',
    [switch]$WithDump,
    [switch]$AllowLongWindow
)
$ErrorActionPreference = 'Continue'

function ConvertTo-UtcIso([string]$text, [string]$name) {
    $dto = [DateTimeOffset]::MinValue
    if (-not [DateTimeOffset]::TryParse($text, [Globalization.CultureInfo]::InvariantCulture, [Globalization.DateTimeStyles]::AssumeUniversal, [ref]$dto)) {
        throw "$name invalido: use ISO 8601 em UTC, ex.: 2026-12-02T09:00:00Z"
    }
    $dto.ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
}
$fromIso = ConvertTo-UtcIso $From 'From'
$toIso = ConvertTo-UtcIso $To 'To'
$span = [DateTimeOffset]::Parse($toIso) - [DateTimeOffset]::Parse($fromIso)
if ($span.TotalSeconds -le 0) { throw 'To precisa ser depois de From.' }
if ($span.TotalHours -gt 48 -and -not $AllowLongWindow) { throw "Janela de $([math]::Round($span.TotalHours,1)) h: acima de 48 h exige -AllowLongWindow." }
$window = "$fromIso..$toIso"

docker inspect $Container *> $null
if ($LASTEXITCODE) { throw "Container '$Container' nao encontrado." }

function Invoke-Sql([string]$sql) {
    $out = $sql | docker exec -i $Container sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -1 -At' 2>&1
    if ($LASTEXITCODE) { throw "psql falhou: $out" }
    $out
}

$where = @{
    telemetry_points = "recorded_at >= '$fromIso' AND recorded_at < '$toIso'"
    train_events     = "occurred_at >= '$fromIso' AND occurred_at < '$toIso'"
    session_audit    = "occurred_at >= '$fromIso' AND occurred_at < '$toIso'"
}
$tables = 'telemetry_points', 'train_events', 'session_audit'

function Get-Counts {
    $r = @{}
    foreach ($t in $tables) { $r[$t] = [int64](Invoke-Sql "SELECT count(*) FROM $t WHERE $($where[$t]);") }
    $r
}

New-Item -ItemType Directory -Force $LogDir | Out-Null
$stamp = (Get-Date).ToUniversalTime().ToString('yyyyMMdd-HHmmss')
$logFile = Join-Path $LogDir "purge-$stamp.log"
function Write-Log([string]$line) {
    $l = "$((Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')) $line"
    Write-Host $l
    Add-Content -Path $logFile -Value $l
}

$mode = if ($Execute) { 'EXECUCAO' } else { 'ENSAIO' }
Write-Log "inicio modo=$mode operador=$env:USERNAME container=$Container janela=$window"
$before = Get-Counts
foreach ($t in $tables) { Write-Log "antes   $t = $($before[$t])" }

if (-not $Execute) {
    Write-Log 'ENSAIO: nada foi apagado. Para apagar, repita com -Execute e -ConfirmWindow "<From>..<To>" (a janela acima).'
    Write-Host "Log: $logFile"
    return
}

if ($ConfirmWindow -ne $window) { Write-Log "ABORTADO: -ConfirmWindow deve ser exatamente '$window'."; throw 'Confirmacao da janela ausente ou diferente.' }

if ($WithDump) {
    $dumpName = "pre-purge-$stamp.dump"
    docker exec $Container sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f /tmp/pre-purge.dump' 2>&1 | Out-Null
    if ($LASTEXITCODE) { Write-Log 'ABORTADO: pg_dump falhou, nada foi apagado.'; throw 'pg_dump falhou.' }
    docker cp "${Container}:/tmp/pre-purge.dump" (Join-Path $LogDir $dumpName) 2>&1 | Out-Null
    $cp = $LASTEXITCODE
    docker exec $Container rm -f /tmp/pre-purge.dump 2>&1 | Out-Null
    if ($cp) { Write-Log 'ABORTADO: docker cp falhou, nada foi apagado.'; throw 'docker cp falhou.' }
    $hash = (Get-FileHash (Join-Path $LogDir $dumpName) -Algorithm SHA256).Hash
    $deadline = (Get-Date).ToUniversalTime().AddHours(24).ToString('yyyy-MM-ddTHH:mm:ssZ')
    Write-Log "dump previo $dumpName sha256=$hash (fora do repositorio; nunca commitar). PRAZO: apagar o arquivo ate $deadline e registrar"
} else {
    Write-Log 'sem dump previo (padrao): o que for apagado nao fica guardado em backup deste script'
}

# uma unica transacao (psql -1): ou apaga tudo da janela, ou nada
$sql = ($tables | ForEach-Object {
    "WITH d AS (DELETE FROM $_ WHERE $($where[$_]) RETURNING 1) SELECT '$_|' || count(*) FROM d;"
}) -join "`n"
$deleted = Invoke-Sql $sql
foreach ($line in $deleted) { Write-Log "apagado $($line -replace '\|', ' = ')" }

$after = Get-Counts
foreach ($t in $tables) { Write-Log "depois  $t = $($after[$t])" }
$left = ($tables | Where-Object { $after[$_] -ne 0 })
if ($left) { Write-Log "ATENCAO: ainda ha linhas na janela em: $($left -join ', ')"; Write-Host "Log: $logFile"; exit 1 }
Write-Log 'fim OK: janela sem linhas nas 3 tabelas.'
Write-Host "Log: $logFile"
