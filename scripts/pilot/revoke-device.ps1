# Revoga SO o dispositivo novo do teste de campo (D-046): a conta do piloto de 25/11 fica e ninguem exclui conta.
# Faz o mesmo que o app faz ao revogar um dispositivo (revokeFamilyRows): marca revoked_at no dispositivo e nos refresh
# tokens da familia dele (device_id = family_id). NAO apaga linha nenhuma; a retencao apaga o revogado depois (30 dias).
# Efeito: o celular desse dispositivo perde a sessao (o proximo refresh falha e o app volta ao login).
#
# Padrao = ENSAIO (so lista). O dispositivo e escolhido pela data de criacao (-CreatedAfter, UTC) e DEVE haver exatamente
# um nao revogado. Para revogar: repetir com -Execute e -ConfirmDevicePrefix <os 8 primeiros caracteres mostrados no ensaio>.
#   .\revoke-device.ps1 -CreatedAfter 2026-12-02T10:00:00Z
#   .\revoke-device.ps1 -CreatedAfter 2026-12-02T10:00:00Z -Execute -ConfirmDevicePrefix <8 caracteres>
# Ordem do expurgo: exportar (campo-consultas.ps1) -> este script -> purge-window.ps1 com -To depois da revogacao.
# O log (so contagens, horarios e o prefixo de 8 caracteres do device_id) fica fora do repositorio.
param(
    [Parameter(Mandatory)][string]$CreatedAfter,
    [string]$Container = 'oracle-db-1',
    [string]$LogDir = (Join-Path $env:USERPROFILE 'malhaviva-backups\purge-logs'),
    [switch]$Execute,
    [string]$ConfirmDevicePrefix = ''
)
$ErrorActionPreference = 'Continue'

$dto = [DateTimeOffset]::MinValue
if (-not [DateTimeOffset]::TryParse($CreatedAfter, [Globalization.CultureInfo]::InvariantCulture, [Globalization.DateTimeStyles]::AssumeUniversal, [ref]$dto)) {
    throw 'CreatedAfter invalido: use ISO 8601 em UTC, ex.: 2026-12-02T10:00:00Z'
}
$afterIso = $dto.ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
docker inspect $Container *> $null
if ($LASTEXITCODE) { throw "Container '$Container' nao encontrado." }

function Invoke-Sql([string]$sql) {
    $out = $sql | docker exec -i $Container sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -1 -At -F, ' 2>&1
    if ($LASTEXITCODE) { throw "psql falhou: $out" }
    $out
}

New-Item -ItemType Directory -Force $LogDir | Out-Null
$stamp = (Get-Date).ToUniversalTime().ToString('yyyyMMdd-HHmmss')
$logFile = Join-Path $LogDir "revoke-device-$stamp.log"
function Write-Log([string]$line) {
    $l = "$((Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')) $line"
    Write-Host $l
    Add-Content -Path $logFile -Value $l
}
$mode = if ($Execute) { 'EXECUCAO' } else { 'ENSAIO' }
Write-Log "inicio modo=$mode operador=$env:USERNAME container=$Container dispositivos_criados_apos=$afterIso"

# candidatos: criados depois de CreatedAfter (revogados ou nao), sem imprimir label nem id inteiro
$rows = @(Invoke-Sql "SELECT left(device_id::text, 8), to_char(created_at AT TIME ZONE 'UTC','YYYY-MM-DD""T""HH24:MI:SS""Z""'), to_char(last_used_at AT TIME ZONE 'UTC','YYYY-MM-DD""T""HH24:MI:SS""Z""'), (revoked_at IS NOT NULL), (SELECT count(*) FROM refresh_tokens r WHERE r.family_id = d.device_id AND r.revoked_at IS NULL) FROM devices d WHERE created_at >= '$afterIso' ORDER BY created_at;")
$cand = @($rows | Where-Object { $_ } | ForEach-Object { $f = $_ -split ','; [pscustomobject]@{ Prefix = $f[0]; Criado = $f[1]; Usado = $f[2]; Revogado = ($f[3] -eq 't'); TokensAbertos = [int]$f[4] } })
foreach ($c in $cand) { Write-Log "candidato: prefixo=$($c.Prefix) criado=$($c.Criado) ultimo_uso=$($c.Usado) revogado=$($c.Revogado) refresh_tokens_abertos=$($c.TokensAbertos)" }
$ativos = @($cand | Where-Object { -not $_.Revogado })
$totalAtivosAntes = [int64](Invoke-Sql 'SELECT count(*) FROM devices WHERE revoked_at IS NULL;')
Write-Log "dispositivos ativos no banco (todos): $totalAtivosAntes"
if ($ativos.Count -ne 1) {
    Write-Log "ABORTADO: esperado exatamente 1 dispositivo ativo criado apos $afterIso, achei $($ativos.Count). Ajuste -CreatedAfter."
    throw "Esperado 1 dispositivo ativo, achei $($ativos.Count)."
}
$alvo = $ativos[0]
Write-Log "alvo: prefixo=$($alvo.Prefix) criado=$($alvo.Criado)"

if (-not $Execute) {
    Write-Log "ENSAIO: nada foi alterado. Para revogar, repita com -Execute -ConfirmDevicePrefix $($alvo.Prefix)"
    Write-Host "Log: $logFile"
    return
}
if ($ConfirmDevicePrefix -ne $alvo.Prefix) { Write-Log "ABORTADO: -ConfirmDevicePrefix deve ser '$($alvo.Prefix)'."; throw 'Confirmacao do dispositivo ausente ou diferente.' }

# revogacao numa transacao unica (psql -1), igual ao revokeFamilyRows do app; so o dispositivo alvo
$sql = @"
WITH d AS (SELECT device_id FROM devices WHERE left(device_id::text, 8) = '$($alvo.Prefix)' AND created_at >= '$afterIso' AND revoked_at IS NULL),
     t AS (UPDATE refresh_tokens SET revoked_at = now() WHERE family_id IN (SELECT device_id FROM d) AND revoked_at IS NULL RETURNING 1),
     v AS (UPDATE devices SET revoked_at = now() WHERE device_id IN (SELECT device_id FROM d) AND revoked_at IS NULL RETURNING 1)
SELECT 'refresh_tokens_revogados|' || (SELECT count(*) FROM t) || E'\n' || 'dispositivos_revogados|' || (SELECT count(*) FROM v);
"@
$res = Invoke-Sql $sql
foreach ($line in @($res)) { foreach ($p in ("$line" -split "`n")) { if ($p) { Write-Log ("revogado " + ($p -replace '\|', ' = ')) } } }

$ativosDepois = [int64](Invoke-Sql 'SELECT count(*) FROM devices WHERE revoked_at IS NULL;')
$alvoRev = [int64](Invoke-Sql "SELECT count(*) FROM devices WHERE left(device_id::text, 8) = '$($alvo.Prefix)' AND revoked_at IS NOT NULL;")
$tokensAbertos = [int64](Invoke-Sql "SELECT count(*) FROM refresh_tokens WHERE family_id IN (SELECT device_id FROM devices WHERE left(device_id::text, 8) = '$($alvo.Prefix)') AND revoked_at IS NULL;")
Write-Log "depois: alvo revogado=$alvoRev ; refresh_tokens abertos do alvo=$tokensAbertos ; dispositivos ativos no banco antes=$totalAtivosAntes depois=$ativosDepois (esperado: menos 1)"
if ($alvoRev -ne 1 -or $tokensAbertos -ne 0 -or $ativosDepois -ne ($totalAtivosAntes - 1)) {
    Write-Log 'ATENCAO: conferencia falhou.'
    Write-Host "Log: $logFile"
    exit 1
}
Write-Log 'fim OK: so o dispositivo alvo foi revogado; nenhuma conta nem linha foi apagada.'
Write-Host "Log: $logFile"
