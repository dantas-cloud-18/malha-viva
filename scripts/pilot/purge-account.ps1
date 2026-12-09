# Exclusao da CONTA DE TESTE por SQL, sem precisar da senha (S-027, decisao do coordenador por delegacao do Luciano).
# Rodar so DEPOIS do teste de campo e do aviso do Heimdall, junto com purge-window.ps1 (que apaga as linhas por janela).
# Apaga a linha de `accounts` e, por cascata (FK ON DELETE CASCADE), dispositivos, refresh tokens, consentimentos e
# historico de consentimento, OTPs, trocas de contato, TOTP, codigos de backup e consentimento parental; e apaga em
# `session_audit` as linhas dos dispositivos dessa conta.
# NAO apaga: `access_logs` (guarda legal de 6 meses, Marco Civil art. 15; tem IP, por isso o script so conta e informa).
#
# Padrao = ENSAIO (so conta). Para apagar:
#   .\purge-account.ps1 -Handle @conta_teste -CreatedAfter 2026-12-01T00:00:00Z -Execute -ConfirmHandle @conta_teste
# Protecoes: -CreatedAfter e obrigatorio (recusa conta mais antiga: protege contas de testes anteriores); recusa conta com
# papel diferente de 'user'; -Execute exige -ConfirmHandle igual ao handle; SEM dump previo por padrao (o termo promete
# apagar; use -WithDump so se precisar, e apague o dump em ate 24 h, registrando); uma transacao unica; log so com
# contagens e o handle mascarado (nunca o handle inteiro, senha ou token).
# E o PLANO B: o caminho normal e o <TESTADOR> excluir a conta no app (Conta/Privacidade > Excluir conta).
param(
    [Parameter(Mandatory)][string]$Handle,
    [Parameter(Mandatory)][string]$CreatedAfter,
    [string]$Container = 'oracle-db-1',
    [string]$LogDir = (Join-Path $env:USERPROFILE 'malhaviva-backups\purge-logs'),
    [switch]$Execute,
    [string]$ConfirmHandle = '',
    [switch]$WithDump
)
$ErrorActionPreference = 'Continue'

if ($Handle -notmatch '^@[a-zA-Z0-9_]{3,20}$') { throw 'Handle invalido (esperado @ mais 3 a 20 letras, numeros ou _).' }
$dto = [DateTimeOffset]::MinValue
if (-not [DateTimeOffset]::TryParse($CreatedAfter, [Globalization.CultureInfo]::InvariantCulture, [Globalization.DateTimeStyles]::AssumeUniversal, [ref]$dto)) {
    throw 'CreatedAfter invalido: use ISO 8601 em UTC, ex.: 2026-12-01T00:00:00Z'
}
$afterIso = $dto.ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
docker inspect $Container *> $null
if ($LASTEXITCODE) { throw "Container '$Container' nao encontrado." }

function Invoke-Sql([string]$sql) {
    $out = $sql | docker exec -i $Container sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -1 -At -F, ' 2>&1
    if ($LASTEXITCODE) { throw "psql falhou: $out" }
    $out
}

$sha = [BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash([Text.Encoding]::UTF8.GetBytes($Handle.ToLowerInvariant()))).Replace('-', '').Substring(0, 8).ToLowerInvariant()
$masked = '{0}***(len {1}, ref {2})' -f $Handle.Substring(0, 3), $Handle.Length, $sha

New-Item -ItemType Directory -Force $LogDir | Out-Null
$stamp = (Get-Date).ToUniversalTime().ToString('yyyyMMdd-HHmmss')
$logFile = Join-Path $LogDir "purge-account-$stamp.log"
function Write-Log([string]$line) {
    $l = "$((Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')) $line"
    Write-Host $l
    Add-Content -Path $logFile -Value $l
}
$mode = if ($Execute) { 'EXECUCAO' } else { 'ENSAIO' }
Write-Log "inicio modo=$mode operador=$env:USERNAME container=$Container conta=$masked criada_apos=$afterIso"

# 1) localizar a conta e aplicar as protecoes
$row = @(Invoke-Sql "SELECT account_id, role, status, to_char(created_at AT TIME ZONE 'UTC','YYYY-MM-DD""T""HH24:MI:SS""Z""') FROM accounts WHERE lower(handle) = lower('$Handle');")
if ($row.Count -eq 0) { Write-Log 'ABORTADO: conta nao encontrada.'; throw 'Conta nao encontrada.' }
if ($row.Count -gt 1) { Write-Log 'ABORTADO: mais de uma conta casou (inesperado).'; throw 'Mais de uma conta casou.' }
$f = $row[0] -split ','
$accountId = $f[0]; $role = $f[1]; $status = $f[2]; $createdIso = $f[3]
if ($accountId -notmatch '^[0-9a-f-]{36}$') { throw 'account_id inesperado.' }
Write-Log "conta encontrada: papel=$role status=$status criada_em=$createdIso"
if ($role -ne 'user') { Write-Log "ABORTADO: papel '$role' diferente de 'user'."; throw 'Papel diferente de user.' }
if ([DateTimeOffset]::Parse($createdIso) -lt [DateTimeOffset]::Parse($afterIso)) {
    Write-Log "ABORTADO: a conta foi criada antes de $afterIso (protecao contra conta de testes anteriores)."
    throw 'Conta criada antes de CreatedAfter.'
}

# 2) contagens
$deps = 'devices', 'refresh_tokens', 'consents', 'consent_events', 'otp_codes', 'contact_changes', 'totp_secrets', 'totp_backup_codes', 'parental_consents'
function Get-Counts {
    $r = [ordered]@{}
    foreach ($t in $deps) { $r[$t] = [int64](Invoke-Sql "SELECT count(*) FROM $t WHERE account_id = '$accountId';") }
    $r['session_audit (dos dispositivos da conta)'] = [int64](Invoke-Sql "SELECT count(*) FROM session_audit WHERE device_id IN (SELECT device_id FROM devices WHERE account_id = '$accountId');")
    $r
}
$before = Get-Counts
foreach ($k in $before.Keys) { Write-Log "antes   $k = $($before[$k])" }
$accessLogs = [int64](Invoke-Sql "SELECT count(*) FROM access_logs WHERE account_id = '$accountId';")
Write-Log "informativo: access_logs desta conta = $accessLogs (NAO apagados: guarda legal de 6 meses)"
$totalAccounts = [int64](Invoke-Sql 'SELECT count(*) FROM accounts;')

if (-not $Execute) {
    Write-Log 'ENSAIO: nada foi apagado. Para apagar, repita com -Execute e -ConfirmHandle <o mesmo handle>.'
    Write-Host "Log: $logFile"
    return
}
if ($ConfirmHandle -ne $Handle) { Write-Log 'ABORTADO: -ConfirmHandle deve ser igual ao handle.'; throw 'Confirmacao do handle ausente ou diferente.' }

# 3) dump previo (fora do repositorio)
if ($WithDump) {
    $dumpName = "pre-purge-account-$stamp.dump"
    docker exec $Container sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f /tmp/pre-purge-account.dump' 2>&1 | Out-Null
    if ($LASTEXITCODE) { Write-Log 'ABORTADO: pg_dump falhou, nada foi apagado.'; throw 'pg_dump falhou.' }
    docker cp "${Container}:/tmp/pre-purge-account.dump" (Join-Path $LogDir $dumpName) 2>&1 | Out-Null
    $cp = $LASTEXITCODE
    docker exec $Container rm -f /tmp/pre-purge-account.dump 2>&1 | Out-Null
    if ($cp) { Write-Log 'ABORTADO: docker cp falhou, nada foi apagado.'; throw 'docker cp falhou.' }
    $hash = (Get-FileHash (Join-Path $LogDir $dumpName) -Algorithm SHA256).Hash
    $deadline = (Get-Date).ToUniversalTime().AddHours(24).ToString('yyyy-MM-ddTHH:mm:ssZ')
    Write-Log "dump previo $dumpName sha256=$hash (fora do repositorio; contem a conta; nunca commitar). PRAZO: apagar o arquivo ate $deadline e registrar"
} else {
    Write-Log 'sem dump previo (padrao): a conta apagada nao fica guardada em backup deste script'
}

# 4) exclusao numa transacao unica (psql -1): session_audit dos dispositivos e a conta (cascata nas demais)
$sql = @"
WITH d AS (DELETE FROM session_audit WHERE device_id IN (SELECT device_id FROM devices WHERE account_id = '$accountId') RETURNING 1) SELECT 'session_audit|' || count(*) FROM d;
WITH d AS (DELETE FROM accounts WHERE account_id = '$accountId' AND role = 'user' RETURNING 1) SELECT 'accounts|' || count(*) FROM d;
"@
$deleted = Invoke-Sql $sql
foreach ($line in $deleted) { Write-Log "apagado $($line -replace '\|', ' = ')" }

# 5) conferir
$after = Get-Counts
foreach ($k in $after.Keys) { Write-Log "depois  $k = $($after[$k])" }
$still = [int64](Invoke-Sql "SELECT count(*) FROM accounts WHERE account_id = '$accountId';")
$totalAfter = [int64](Invoke-Sql 'SELECT count(*) FROM accounts;')
Write-Log "contas no banco: antes=$totalAccounts depois=$totalAfter (esperado: menos 1)"
$left = @($after.Keys | Where-Object { $after[$_] -ne 0 })
if ($still -ne 0 -or $left.Count -gt 0 -or $totalAfter -ne ($totalAccounts - 1)) {
    Write-Log "ATENCAO: conferencia falhou (conta restante=$still; tabelas com linhas=$($left -join '; '))."
    Write-Host "Log: $logFile"
    exit 1
}
Write-Log 'fim OK: conta e dependentes removidos; nenhuma outra conta foi apagada.'
Write-Host "Log: $logFile"
