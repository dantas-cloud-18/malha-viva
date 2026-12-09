# Funcoes comuns do backup diario (S-025b). Uso: . (Join-Path $PSScriptRoot '_comum.ps1')
# Segredos (senha SMTP, chave age) so por ambiente ou arquivo FORA do repositorio; nunca vao ao log nem ao e-mail.

function Get-BkOutDir {
    if ($env:MV_BACKUP_DIR) { $env:MV_BACKUP_DIR } else { Join-Path $HOME 'malhaviva-backups' }
}

function Write-BkLog([string]$Line) {
    $dir = Join-Path (Get-BkOutDir) 'logs'
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    $l = '{0} {1}' -f (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ'), $Line
    Write-Host $l
    Add-Content -Path (Join-Path $dir 'backup.log') -Value $l
}

# Registra o alerta em logs\alerts.log (sempre) e tenta e-mail (MV_ALERT_TO, MV_SMTP_HOST, MV_SMTP_PORT, MV_SMTP_USER,
# MV_SMTP_PASSWORD, MV_SMTP_FROM). Retorna $true se o e-mail saiu. Nunca coloca excecao completa, senha ou caminho de chave.
function Send-BkAlert([string]$Subject, [string]$Body) {
    $Subject = "[Malha Viva backup] $Subject"
    if ($Body.Length -gt 300) { $Body = $Body.Substring(0, 300) }
    Write-BkLog "ALERTA: $Subject"
    Add-Content -Path (Join-Path (Join-Path (Get-BkOutDir) 'logs') 'alerts.log') -Value ("{0} {1} | {2}" -f (Get-Date).ToUniversalTime().ToString('yyyy-MM-ddTHH:mm:ssZ'), $Subject, $Body)
    if (-not ($env:MV_SMTP_HOST -and $env:MV_ALERT_TO)) { Write-BkLog 'e-mail NAO configurado (MV_SMTP_HOST, MV_ALERT_TO): alerta so no log'; return $false }
    try {
        $port = 587
        if ($env:MV_SMTP_PORT) { $port = [int]$env:MV_SMTP_PORT }
        $from = $env:MV_ALERT_TO
        if ($env:MV_SMTP_FROM) { $from = $env:MV_SMTP_FROM }
        $client = New-Object Net.Mail.SmtpClient($env:MV_SMTP_HOST, $port)
        $client.EnableSsl = $true
        $client.Timeout = 30000
        if ($env:MV_SMTP_USER) { $client.Credentials = New-Object Net.NetworkCredential($env:MV_SMTP_USER, $env:MV_SMTP_PASSWORD) }
        $client.Send((New-Object Net.Mail.MailMessage($from, $env:MV_ALERT_TO, $Subject, $Body)))
        $true
    }
    catch {
        Write-BkLog ("falha ao enviar e-mail ({0})" -f $_.Exception.GetType().Name)
        $false
    }
}

function Invoke-Native {
    # chama programa externo e falha se o codigo de saida for diferente de 0
    $exe = $args[0]; $rest = @($args | Select-Object -Skip 1)
    & $exe @rest
    if ($LASTEXITCODE -ne 0) { throw "$exe falhou (codigo $LASTEXITCODE)" }
}

# Retencao diaria + semanal. Recebe nomes de arquivo (malhaviva-yyyyMMdd-HHmmss.*) e devolve os STEMS a apagar.
# Mantem: todos dos ultimos KeepDays dias; e o mais recente de cada semana (seg-dom) das ultimas KeepWeeks semanas.
# Nomes fora do padrao nunca sao apagados. O stem mais recente nunca e apagado.
function Get-BkStemsToDelete([string[]]$Names, [datetime]$Now, [int]$KeepDays = 14, [int]$KeepWeeks = 8) {
    $stems = @{}
    foreach ($n in $Names) {
        if ($n -match '^(malhaviva-(\d{8})-(\d{6}))\.') {
            $stems[$Matches[1]] = [datetime]::ParseExact("$($Matches[2])$($Matches[3])", 'yyyyMMddHHmmss', $null)
        }
    }
    if ($stems.Count -eq 0) { return @() }
    $keep = @{}
    $newest = ($stems.GetEnumerator() | Sort-Object Value -Descending | Select-Object -First 1).Key
    $keep[$newest] = $true
    $limitDay = $Now.AddDays(-$KeepDays)
    $thisMonday = $Now.Date.AddDays(-(([int]$Now.DayOfWeek + 6) % 7))
    $limitWeek = $thisMonday.AddDays(-7 * ($KeepWeeks - 1))
    $weeks = @{}
    foreach ($e in ($stems.GetEnumerator() | Sort-Object Value -Descending)) {
        if ($e.Value -ge $limitDay) { $keep[$e.Key] = $true }
        $monday = $e.Value.Date.AddDays(-(([int]$e.Value.DayOfWeek + 6) % 7))
        if ($monday -ge $limitWeek -and -not $weeks.ContainsKey($monday)) { $weeks[$monday] = $e.Key; $keep[$e.Key] = $true }
    }
    @($stems.Keys | Where-Object { -not $keep.ContainsKey($_) } | Sort-Object)
}
