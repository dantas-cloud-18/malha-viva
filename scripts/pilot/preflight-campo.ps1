# Preflight do teste de campo (02/12): consolida num relatorio, SOMENTE LEITURA, tudo o que precisa estar de pe.
# Nao reinicia nada, nao grava no Gist, nao altera banco nem container. Nao imprime segredo.
#   powershell -ExecutionPolicy Bypass -File .\scripts\pilot\preflight-campo.ps1 [-OutFile relatorio.txt]
# Cada item sai como OK, FALHA ou AVISO. Codigo de saida 0 = sem nenhuma FALHA; 1 = ha FALHA.
param(
    # ID do Gist fora do repositorio publico: -GistId ou $env:MALHAVIVA_GIST_ID
    [string]$GistId = $env:MALHAVIVA_GIST_ID,
    [string]$Backend = 'oracle-backend-1',
    [string]$Db = 'oracle-db-1',
    [string]$Tunnel = 'oracle-tunnel-1',
    # imagem do backend com o codigo da S-017 (da1558d) implantada na S-026
    [string]$ImagemEsperada = 'sha256:19d2485122ea12917814dd34b2caca7ae6576256bb4ee7541e2af7501ef051f4',
    [int]$FlywayEsperado = 14,
    [int]$TtlEsperadoHoras = 168,
    [int]$MinLivreGB = 10,
    [int]$PortaLan = 8081,
    [string]$OutFile = ''
)
$ErrorActionPreference = 'Continue'
$rows = New-Object System.Collections.ArrayList
function Add-Item([string]$Nome, [string]$Estado, [string]$Detalhe) {
    [void]$rows.Add([pscustomobject]@{ Item = $Nome; Estado = $Estado; Detalhe = $Detalhe })
}
function Invoke-Native([scriptblock]$Block) { try { & $Block 2>&1 } catch { $null } }

$inicio = (Get-Date)
$urlRegex = 'https://[a-z0-9-]+\.trycloudflare\.com'

# 1) PC ligado e sem suspensao agendada
try {
    $up = (Get-Date) - (Get-CimInstance Win32_OperatingSystem).LastBootUpTime
    $plano = Invoke-Native { powercfg /query SCHEME_CURRENT SUB_SLEEP STANDBYIDLE }
    $hex = @([regex]::Matches(($plano -join "`n"), '0x[0-9a-fA-F]{8}') | ForEach-Object { [Convert]::ToInt64($_.Value, 16) })
    if ($hex.Count -ge 2) {
        $ac = $hex[$hex.Count - 2]
        if ($ac -eq 0) { Add-Item 'PC sem suspensao agendada (na tomada)' 'OK' "suspensao automatica na tomada: nunca; ligado ha $([math]::Floor($up.TotalHours)) h" }
        else { Add-Item 'PC sem suspensao agendada (na tomada)' 'FALHA' "o PC suspende apos $([math]::Round($ac / 60)) min na tomada" }
    } else { Add-Item 'PC sem suspensao agendada (na tomada)' 'AVISO' 'nao consegui ler o plano de energia (powercfg)' }
    $hib = Invoke-Native { powercfg /query SCHEME_CURRENT SUB_SLEEP HIBERNATEIDLE }
    $hh = @([regex]::Matches(($hib -join "`n"), '0x[0-9a-fA-F]{8}') | ForEach-Object { [Convert]::ToInt64($_.Value, 16) })
    if ($hh.Count -ge 2 -and $hh[$hh.Count - 2] -ne 0) { Add-Item 'PC sem hibernacao agendada (na tomada)' 'FALHA' "hiberna apos $([math]::Round($hh[$hh.Count - 2] / 60)) min" }
    elseif ($hh.Count -ge 2) { Add-Item 'PC sem hibernacao agendada (na tomada)' 'OK' 'hibernacao automatica: nunca' }
} catch { Add-Item 'PC sem suspensao agendada (na tomada)' 'AVISO' "erro ao ler: $($_.Exception.Message)" }

# 2) Docker Desktop de pe
$dockerOk = $false
cmd /c 'docker info >nul 2>&1'
if ($LASTEXITCODE -eq 0) { $dockerOk = $true; Add-Item 'Docker Desktop de pe' 'OK' 'docker info respondeu' }
else { Add-Item 'Docker Desktop de pe' 'FALHA' 'o daemon do Docker nao respondeu' }

# 3) containers do oracle saudaveis (so leitura; nada reiniciado)
$tunelUrlLog = $null
if ($dockerOk) {
    foreach ($c in @($Db, $Backend, $Tunnel)) {
        # chamada nativa direta (sem cmd): no cmd o "|" do formato viraria um pipe
        $j = & docker inspect $c --format '{{.State.Status}}|{{if .State.Health}}{{.State.Health.Status}}{{else}}semhealthcheck{{end}}|{{.RestartCount}}|{{.State.StartedAt}}' 2>$null
        $p = "$j" -split '\|'
        if ($p.Count -lt 4) { Add-Item "Container $c" 'FALHA' 'nao encontrado'; continue }
        $saudavel = ($p[0] -eq 'running') -and ($p[1] -in 'healthy', 'semhealthcheck')
        $estado = if ($saudavel) { 'OK' } else { 'FALHA' }
        Add-Item "Container $c" $estado "status=$($p[0]) saude=$($p[1]) reinicios=$($p[2]) iniciado=$($p[3])"
    }
    $logT = (cmd /c "docker logs $Tunnel 2>&1")
    $m = [regex]::Matches(($logT -join "`n"), $urlRegex)
    if ($m.Count -gt 0) { $tunelUrlLog = $m[$m.Count - 1].Value }
}

# 4) URL atual lida do Gist (e conferida com a do tunel)
$urlGist = $null
try {
    $raw = (Invoke-WebRequest "https://gist.githubusercontent.com/dantas-cloud-18/$GistId/raw/config.json?t=$([DateTimeOffset]::UtcNow.ToUnixTimeMilliseconds())" -UseBasicParsing -TimeoutSec 20).Content
    $cfg = $raw | ConvertFrom-Json
    $urlGist = $cfg.baseUrl
    Add-Item 'URL atual lida do Gist' 'OK' "baseUrl=$urlGist (atualizado em $($cfg.updatedAt))"
} catch { Add-Item 'URL atual lida do Gist' 'FALHA' "nao consegui ler o Gist: $($_.Exception.Message)" }
if ($urlGist -and $tunelUrlLog) {
    if ($urlGist -eq $tunelUrlLog) { Add-Item 'Gist = URL do oracle-tunnel-1' 'OK' 'o Gist aponta para a URL que o tunel do oracle usa agora' }
    else { Add-Item 'Gist = URL do oracle-tunnel-1' 'FALHA' "Gist=$urlGist, tunel=$tunelUrlLog (o Gist esta desatualizado: republicar)" }
} elseif ($dockerOk) { Add-Item 'Gist = URL do oracle-tunnel-1' 'AVISO' 'nao deu para comparar (sem URL no log do tunel ou Gist ilegivel)' }

# 5) health 200 pela URL do Gist e pelo IP da LAN
if ($urlGist) {
    try { $r = Invoke-WebRequest "$urlGist/v1/health" -UseBasicParsing -TimeoutSec 20; if ($r.StatusCode -eq 200) { Add-Item 'GET /v1/health pela URL do Gist' 'OK' '200' } else { Add-Item 'GET /v1/health pela URL do Gist' 'FALHA' "HTTP $($r.StatusCode)" } }
    catch { $sc = if ($_.Exception.Response) { [int]$_.Exception.Response.StatusCode } else { 'sem resposta' }; Add-Item 'GET /v1/health pela URL do Gist' 'FALHA' "resultado: $sc" }
}
$lan = @(Get-NetIPAddress -AddressFamily IPv4 -ErrorAction SilentlyContinue | Where-Object { $_.IPAddress -notlike '169.254.*' -and $_.IPAddress -ne '127.0.0.1' -and $_.InterfaceAlias -notmatch 'vEthernet|WSL|Loopback' } | Select-Object -First 1 -ExpandProperty IPAddress)
if ($lan.Count -gt 0) {
    try { $r = Invoke-WebRequest "http://$($lan[0]):$PortaLan/v1/health" -UseBasicParsing -TimeoutSec 8; Add-Item "GET /v1/health no IP da LAN ($($lan[0]):$PortaLan, pilha local)" 'OK' "$($r.StatusCode); so prova que a pilha local escuta fora do loopback, nao o firewall nem outro aparelho" }
    catch { Add-Item "GET /v1/health no IP da LAN ($($lan[0]):$PortaLan, pilha local)" 'AVISO' 'a pilha local S-025 nao respondeu (o oracle-backend nao publica porta na LAN: so o tunel o alcanca)' }
} else { Add-Item 'GET /v1/health no IP da LAN' 'AVISO' 'nao achei IP de LAN do PC' }

# 6) imagem do backend, versao do Flyway, TTL
if ($dockerOk) {
    $img = & docker inspect $Backend --format '{{.Image}}' 2>$null
    if ("$img" -eq $ImagemEsperada) { Add-Item 'Imagem do backend = a esperada (S-017)' 'OK' "$img" }
    else { Add-Item 'Imagem do backend = a esperada (S-017)' 'FALHA' "em execucao=$img esperada=$ImagemEsperada" }

    $sql = "SELECT max(version::int) || '|' || (to_regclass('session_audit') IS NOT NULL) FROM flyway_schema_history WHERE success;"
    $out = $sql | docker exec -i $Db sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -At' 2>&1
    $q = ("$out" -split "`n")[0] -split '\|'
    if ($q.Count -ge 2 -and [int]$q[0] -eq $FlywayEsperado -and $q[1] -eq 'true') { Add-Item "Banco na V$FlywayEsperado com session_audit" 'OK' "Flyway $($q[0]), session_audit existe (consulta so de leitura)" }
    else { Add-Item "Banco na V$FlywayEsperado com session_audit" 'FALHA' "resposta: $out" }

    # so a variavel de TTL e lida; as demais (segredos) nunca sao impressas
    $ttl = @(& docker inspect $Backend --format '{{range .Config.Env}}{{println .}}{{end}}' 2>$null) | Where-Object { $_ -like 'MALHAVIVA_POSITION_TTL_HOURS=*' }
    $ttlVal = if ($ttl) { ("$ttl" -split '=')[1].Trim() } else { $null }
    if ($ttlVal -eq "$TtlEsperadoHoras") { Add-Item "TTL da telemetria bruta = $TtlEsperadoHoras h" 'OK' "MALHAVIVA_POSITION_TTL_HOURS=$ttlVal" }
    else { Add-Item "TTL da telemetria bruta = $TtlEsperadoHoras h" 'FALHA' "valor no container: $(if ($ttlVal) { $ttlVal } else { 'ausente (padrao do codigo: 24 h)' })" }
}

# 7) espaco em disco
$free = [math]::Round((Get-PSDrive C).Free / 1GB, 1)
if ($free -ge $MinLivreGB) { Add-Item 'Espaco livre em C:' 'OK' "$free GB livres (minimo $MinLivreGB GB)" }
else { Add-Item 'Espaco livre em C:' 'FALHA' "$free GB livres, abaixo de $MinLivreGB GB" }

# 8) tunnel.ps1 e mv-tunnel parados
$ps = @(Get-CimInstance Win32_Process -Filter "Name='powershell.exe'" -ErrorAction SilentlyContinue | Where-Object { $_.CommandLine -like '*scripts\tunnel.ps1*' -or $_.CommandLine -like '*scripts/tunnel.ps1*' })
if ($ps.Count -eq 0) { Add-Item 'tunnel.ps1 parado' 'OK' 'nenhum processo tunnel.ps1' } else { Add-Item 'tunnel.ps1 parado' 'FALHA' "rodando (PID $($ps[0].ProcessId)); ele pode sobrescrever o Gist" }
if ($dockerOk) {
    $mv = & docker ps --filter 'name=^mv-tunnel$' --format '{{.Names}}' 2>$null
    if (-not "$mv".Trim()) { Add-Item 'Container mv-tunnel parado' 'OK' 'nao esta rodando' } else { Add-Item 'Container mv-tunnel parado' 'FALHA' 'esta rodando (expoe o servidor antigo da 8080)' }
}

# 9) extras do roteiro: relogio do PC (G8) e credencial para republicar o Gist (C1)
$tz = (Get-TimeZone).Id
$w32 = Invoke-Native { w32tm /query /status }
$fonte = (($w32 | Select-String -Pattern 'Source|Fonte') | Select-Object -First 1)
if ($tz -eq 'E. South America Standard Time') { Add-Item 'Relogio do PC em BRT' 'OK' "fuso $tz; $(if ($fonte) { ($fonte.Line.Trim()) } else { 'sem dado de sincronizacao (w32tm)' })" }
else { Add-Item 'Relogio do PC em BRT' 'FALHA' "fuso do PC: $tz (o roteiro mede em BRT)" }
if ($env:GH_TOKEN) { Add-Item 'Credencial para republicar o Gist (C1)' 'OK' 'GH_TOKEN definido neste terminal (tem prioridade; escopo a cargo do Luciano)' }
else {
    cmd /c 'gh auth status >nul 2>&1'
    if ($LASTEXITCODE -eq 0) { Add-Item 'Credencial para republicar o Gist (C1)' 'AVISO' 'sem GH_TOKEN; ha login do gh: o reinicio do tunel usa -AceitarTokenAmplo (D-041, risco aceito)' }
    else { Add-Item 'Credencial para republicar o Gist (C1)' 'FALHA' 'sem GH_TOKEN e sem login do gh: nao da para republicar o Gist' }
}

# relatorio
$linhas = New-Object System.Collections.ArrayList
[void]$linhas.Add("PREFLIGHT DO CAMPO  $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') (hora do PC)  somente leitura, nada foi alterado")
[void]$linhas.Add('')
foreach ($r in $rows) { [void]$linhas.Add(("{0,-6} {1}  |  {2}" -f $r.Estado, $r.Item, $r.Detalhe)) }
$falhas = @($rows | Where-Object { $_.Estado -eq 'FALHA' }).Count
$avisos = @($rows | Where-Object { $_.Estado -eq 'AVISO' }).Count
[void]$linhas.Add('')
$resumo = if ($falhas -eq 0) { "RESULTADO: PRONTO (0 falhas, $avisos aviso(s))" } else { "RESULTADO: NAO PRONTO ($falhas falha(s), $avisos aviso(s))" }
[void]$linhas.Add($resumo)
$linhas | ForEach-Object { Write-Host $_ }
if ($OutFile) { [IO.File]::WriteAllLines($OutFile, [string[]]$linhas); Write-Host "Salvo em: $OutFile" }
if ($falhas -gt 0) { exit 1 } else { exit 0 }
