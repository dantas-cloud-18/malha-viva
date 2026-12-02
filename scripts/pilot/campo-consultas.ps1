# Consultas SOMENTE LEITURA do teste de campo (roteiro do Heimdall, 02/12): linha de base (G7), consultas da janela (3.2)
# e extracao do log de telemetria com os intervalos entre envios aceitos (3.3). Nao altera nada.
# O resultado nunca tem coordenadas nem IP: so contagens, horarios e o token_ref (8 hex, nao reversivel).
#   .\campo-consultas.ps1 -Modo baseline -OutDir ..\..\docs\testes\evidencias-2026-12-02
#   .\campo-consultas.ps1 -Modo janela   -Ini 2026-12-02T12:00:00Z -Fim 2026-12-02T15:00:00Z -OutDir ...
#   .\campo-consultas.ps1 -Modo log      -Ini 2026-12-02T12:00:00Z -Fim 2026-12-02T15:00:00Z -OutDir ...
# -Ini/-Fim: ISO 8601 em UTC (BRT = UTC - 3 h).
param(
    [ValidateSet('baseline', 'janela', 'log')][string]$Modo = 'baseline',
    [string]$Ini = '',
    [string]$Fim = '',
    [string]$DbContainer = 'oracle-db-1',
    [string]$BackendContainer = 'oracle-backend-1',
    [string]$OutDir = ''
)
$ErrorActionPreference = 'Continue'

function ConvertTo-UtcIso([string]$text, [string]$name) {
    $dto = [DateTimeOffset]::MinValue
    if (-not [DateTimeOffset]::TryParse($text, [Globalization.CultureInfo]::InvariantCulture, [Globalization.DateTimeStyles]::AssumeUniversal, [ref]$dto)) {
        throw "$name invalido: use ISO 8601 em UTC, ex.: 2026-12-02T12:00:00Z"
    }
    $dto.ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
}
if ($Modo -ne 'baseline') {
    if (-not $Ini -or -not $Fim) { throw "-Modo $Modo exige -Ini e -Fim." }
    $iniIso = ConvertTo-UtcIso $Ini 'Ini'
    $fimIso = ConvertTo-UtcIso $Fim 'Fim'
    if ([DateTimeOffset]::Parse($fimIso) -le [DateTimeOffset]::Parse($iniIso)) { throw 'Fim precisa ser depois de Ini.' }
}

$report = New-Object System.Collections.ArrayList
function Out-Report([string]$line) { Write-Host $line; [void]$report.Add($line) }

function Invoke-Sql([string]$sql) {
    $out = $sql | docker exec -i $DbContainer sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -A -F, ' 2>&1
    if ($LASTEXITCODE) { throw "psql falhou: $out" }
    $out
}

$stamp = (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ')
Out-Report "# campo-consultas modo=$Modo gerado em $stamp (UTC) container-db=$DbContainer"

switch ($Modo) {
    'baseline' {
        Out-Report '## Linha de base (G7): so contagens'
        $sql = @"
SELECT 'flyway_ultima_versao' AS item, max(version::int)::text AS valor FROM flyway_schema_history WHERE success
UNION ALL SELECT 'flyway_falhas', count(*)::text FROM flyway_schema_history WHERE NOT success
UNION ALL SELECT 'session_audit_existe', (to_regclass('session_audit') IS NOT NULL)::text
UNION ALL SELECT 'accounts_total', count(*)::text FROM accounts
UNION ALL SELECT 'accounts_status_' || status, count(*)::text FROM accounts GROUP BY status
UNION ALL SELECT 'devices_total', count(*)::text FROM devices
UNION ALL SELECT 'devices_revogados', count(*)::text FROM devices WHERE revoked_at IS NOT NULL
UNION ALL SELECT 'consents', count(*)::text FROM consents
UNION ALL SELECT 'consent_events', count(*)::text FROM consent_events
UNION ALL SELECT 'refresh_tokens', count(*)::text FROM refresh_tokens
UNION ALL SELECT 'session_audit', count(*)::text FROM session_audit
UNION ALL SELECT 'train_events', count(*)::text FROM train_events
UNION ALL SELECT 'telemetry_points', count(*)::text FROM telemetry_points
UNION ALL SELECT 'telemetry_nonces', count(*)::text FROM telemetry_nonces
UNION ALL SELECT 'access_logs', count(*)::text FROM access_logs
ORDER BY 1;
"@
        Invoke-Sql $sql | ForEach-Object { Out-Report $_ }
    }
    'janela' {
        Out-Report "## Janela $iniIso .. $fimIso (UTC); horas abaixo em America/Sao_Paulo"
        $q = [ordered]@{
            '(a) train_events da janela' = "SELECT to_char(occurred_at AT TIME ZONE 'America/Sao_Paulo','HH24:MI:SS') AS hora, direction, event_type, station_id, left(train_id::text,8) AS trem, consensus_devices AS k, confidence FROM train_events WHERE occurred_at >= '$iniIso' AND occurred_at < '$fimIso' ORDER BY occurred_at;"
            '(b1) consents' = "SELECT purpose, policy_version, granted_at, revoked_at FROM consents ORDER BY granted_at;"
            '(b2) consent_events' = "SELECT purpose, action, policy_version, occurred_at FROM consent_events ORDER BY occurred_at;"
            '(c) refresh_tokens (sem hash)' = "SELECT issued_at, replaced_at, revoked_at, mfa FROM refresh_tokens ORDER BY issued_at;"
            '(d) session_audit da janela (sem IP nem token)' = "SELECT occurred_at, event, result, (device_id IS NOT NULL) AS tem_device FROM session_audit WHERE occurred_at >= '$iniIso' AND occurred_at < '$fimIso' ORDER BY occurred_at;"
            '(d2) session_audit: contagem por evento e resultado' = "SELECT event, result, count(*) FROM session_audit WHERE occurred_at >= '$iniIso' AND occurred_at < '$fimIso' GROUP BY 1,2 ORDER BY 1,2;"
            '(e) devices' = "SELECT label, created_at, last_used_at, revoked_at FROM devices ORDER BY created_at;"
            '(f) colunas de session_audit (nao pode ter IP nem token)' = "SELECT column_name FROM information_schema.columns WHERE table_name = 'session_audit' ORDER BY ordinal_position;"
        }
        foreach ($k in $q.Keys) { Out-Report "### $k"; Invoke-Sql $q[$k] | ForEach-Object { Out-Report $_ } }
    }
    'log' {
        Out-Report "## Log br.malhaviva.telemetry.access de $BackendContainer, $iniIso .. $fimIso (UTC)"
        $raw = docker logs $BackendContainer --since $iniIso --until $fimIso 2>&1 | Where-Object { $_ -match 'telemetry\.access' }
        $rows = @(foreach ($l in $raw) {
            if ($l -match 'ts=(\S+) endpoint="([^"]+)" status=(\d+) latency_ms=(\d+) token_ref=(\S+) reason="([^"]*)"') {
                [pscustomobject]@{
                    Ts = [DateTimeOffset]::Parse($Matches[1], [Globalization.CultureInfo]::InvariantCulture)
                    Endpoint = $Matches[2]; Status = [int]$Matches[3]; Latency = [int]$Matches[4]; Ref = $Matches[5]; Reason = $Matches[6]
                }
            }
        })
        Out-Report "linhas de acesso na janela: $($rows.Count)"
        $rows | Group-Object Endpoint, Status | ForEach-Object { Out-Report "  $($_.Name): $($_.Count)" }
        $reasons = $rows | Where-Object { $_.Reason } | Group-Object Reason
        foreach ($r in $reasons) { Out-Report "  motivo '$($r.Name)': $($r.Count)" }
        $ok = @($rows | Where-Object { $_.Endpoint -like '*batches' -and $_.Status -ge 200 -and $_.Status -lt 300 } | Sort-Object Ts)
        Out-Report "envios aceitos (POST batches 2xx): $($ok.Count)"
        if ($ok.Count -ge 1) {
            # Intervalos SO dentro do mesmo token_ref (mesmo token efemero = mesma viagem/sessao de envio).
            # A passagem de um token para outro NAO e lacuna: aparece a parte, como "troca de token".
            $det = New-Object System.Collections.ArrayList
            $tokens = @($ok | Group-Object Ref | ForEach-Object { [pscustomobject]@{ Ref = $_.Name; N = $_.Count; Ini = ($_.Group | Sort-Object Ts | Select-Object -First 1).Ts; Fim = ($_.Group | Sort-Object Ts | Select-Object -Last 1).Ts } } | Sort-Object Ini)
            foreach ($g in ($ok | Group-Object Ref)) {
                $s = @($g.Group | Sort-Object Ts)
                for ($i = 1; $i -lt $s.Count; $i++) {
                    [void]$det.Add([pscustomobject]@{ Ts = $s[$i].Ts; Gap = [math]::Round(($s[$i].Ts - $s[$i - 1].Ts).TotalSeconds, 1); Ref = $g.Name })
                }
            }
            $det = @($det | Sort-Object Ts)
            Out-Report '### tokens (token_ref: envios aceitos, primeiro e ultimo, hora BRT)'
            foreach ($tk in $tokens) {
                Out-Report ("{0}|{1}|{2}|{3}" -f $tk.Ref, $tk.N, $tk.Ini.ToOffset([TimeSpan]::FromHours(-3)).ToString('HH:mm:ss'), $tk.Fim.ToOffset([TimeSpan]::FromHours(-3)).ToString('HH:mm:ss'))
            }
            for ($i = 1; $i -lt $tokens.Count; $i++) {
                $troca = [math]::Round(($tokens[$i].Ini - $tokens[$i - 1].Fim).TotalSeconds, 1)
                Out-Report "troca de token $($tokens[$i - 1].Ref) -> $($tokens[$i].Ref): $troca s entre o ultimo envio de um e o primeiro do outro (NAO conta como lacuna)"
            }
            if ($det.Count -ge 1) {
                $gaps = @($det | ForEach-Object { $_.Gap })
                $leve = @($gaps | Where-Object { $_ -gt 10 -and $_ -le 30 }).Count
                $relev = @($gaps | Where-Object { $_ -gt 30 }).Count
                Out-Report "intervalos dentro do mesmo token (s): n=$($gaps.Count) min=$(($gaps | Measure-Object -Minimum).Minimum) max=$(($gaps | Measure-Object -Maximum).Maximum) media=$([math]::Round(($gaps | Measure-Object -Average).Average,1))"
                Out-Report "lacunas leves (10 a 30 s): $leve ; relevantes (>30 s): $relev"
                Out-Report '### intervalos (dados brutos: hora BRT do envio, intervalo em s desde o anterior do mesmo token, token_ref)'
                foreach ($d in $det) {
                    Out-Report ("{0}|{1}|{2}" -f $d.Ts.ToOffset([TimeSpan]::FromHours(-3)).ToString('HH:mm:ss'), $d.Gap, $d.Ref)
                }
            }
        }
        # privacidade (C6): o log nao pode ter coordenada, token nem cabecalho
        $coord = @($raw | Where-Object { $_ -match '-\d{1,3}\.\d{4,}' }).Count
        $secrets = @($raw | Where-Object { $_ -match 'Bearer|X-Signature|signing_key|integrity_token|refresh_token|password' }).Count
        Out-Report "verificacao de privacidade: linhas com padrao de coordenada=$coord ; com token/cabecalho/senha=$secrets (esperado 0 e 0)"
    }
}

if ($OutDir) {
    New-Item -ItemType Directory -Force $OutDir | Out-Null
    # caminho absoluto: [IO.File] usa o diretorio do processo, nao o do PowerShell (um -OutDir relativo caia em C:\)
    $outAbs = (Resolve-Path $OutDir).Path
    $file = Join-Path $outAbs ("$Modo-" + (Get-Date).ToUniversalTime().ToString('yyyyMMdd-HHmmss') + '.txt')
    [IO.File]::WriteAllLines($file, [string[]]$report)
    Write-Host "Salvo em: $file"
}
