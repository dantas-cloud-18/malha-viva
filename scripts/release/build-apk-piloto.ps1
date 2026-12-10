<#
.SYNOPSIS
  Gera o APK de piloto assinado (release, -Pmalhaviva.pilot=true) e o copia para a pasta privada de APKs.
.DESCRIPTION
  Reaproveita o mecanismo do android/app/build.gradle.kts: segredo do piloto e convite entram pelo ambiente
  (MALHAVIVA_PILOT_SECRET / MALHAVIVA_INVITE_CODE, so no processo, nunca em arquivo do repo) e a assinatura usa
  MALHAVIVA_KEYSTORE_PATH/_PASSWORD/_ALIAS/_KEY_PASSWORD, do ambiente ou de ~/.gradle/gradle.properties.
  Nao instala em aparelho e nao publica. Saida: nome do arquivo, versionCode e SHA-256.
.PARAMETER Sufixo       Obrigatorio. Ex.: fixE -> malhaviva-<versionName>-fixE.apk
.PARAMETER VersionName  Padrao: versionName do APK mais recente, sem sufixo (0.1.11-fixD -> 0.1.11).
.PARAMETER VersionCode  Padrao: versionCode do APK mais recente + 1. Precisa ser MAIOR que o mais recente.
.PARAMETER Checks       Roda ktlintCheck, detekt e testDebugUnitTest dos -Modulos antes do build.
.PARAMETER DryRun       Valida tudo (segredos, assinatura, versionCode, ferramentas) sem gerar APK.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^[A-Za-z0-9._-]+$')][string]$Sufixo,
    [string]$VersionName,
    [int]$VersionCode,
    [string]$ApiBaseUrl,
    [string]$ConfigUrl,
    [string[]]$Modulos = @(':app'),
    [string]$PastaSaida = 'G:\Meu Drive\PROJETOS\MalhaViva-APK-privado',
    [string]$PastaSegredos = (Join-Path $env:USERPROFILE 'malhaviva-secrets'),
    [switch]$Checks,
    [switch]$DryRun
)
$ErrorActionPreference = 'Stop'
$raiz = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path

function Falhar($msg) { throw "[build-apk-piloto] $msg" }

# --- ferramentas do Android SDK (build-tools mais novo) ---
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } elseif ($env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$bt = Get-ChildItem (Join-Path $sdk 'build-tools') -Directory -ErrorAction SilentlyContinue | Sort-Object { [version]($_.Name -replace '[^\d.].*$') } | Select-Object -Last 1
if (-not $bt) { Falhar "build-tools do Android SDK nao encontrado em $sdk" }
$aapt2 = Join-Path $bt.FullName 'aapt2.exe'
$apksigner = Join-Path $bt.FullName 'apksigner.bat'
foreach ($t in $aapt2, $apksigner) { if (-not (Test-Path $t)) { Falhar "ferramenta ausente: $t" } }

function Ler-Badging($apk) {
    $l = (& $aapt2 dump badging $apk 2>$null | Select-Object -First 1)
    if ($l -notmatch "versionCode='(\d+)' versionName='([^']*)'") { Falhar "nao consegui ler versao de $(Split-Path $apk -Leaf)" }
    [pscustomobject]@{ Code = [int]$Matches[1]; Name = $Matches[2] }
}
function Ler-CertSha($apk) {
    $o = & $apksigner verify --print-certs $apk 2>$null
    ($o | Where-Object { $_ -match 'certificate SHA-256 digest: ([0-9a-f]+)' } | Select-Object -First 1) -replace '.*digest: ', ''
}

# --- APK mais recente na pasta privada (maior versionCode) ---
if (-not (Test-Path $PastaSaida)) { Falhar "pasta de saida inexistente: $PastaSaida" }
$antigos = Get-ChildItem $PastaSaida -Filter 'malhaviva-*.apk' | ForEach-Object { [pscustomobject]@{ F = $_; V = Ler-Badging $_.FullName } }
$ultimo = $antigos | Sort-Object { $_.V.Code } | Select-Object -Last 1
if (-not $ultimo) { Falhar 'nenhum APK anterior na pasta de saida (precisa de um para comparar versionCode e certificado)' }
if (-not $VersionName) { $VersionName = ($ultimo.V.Name -replace '-.*$', '') }
if (-not $VersionCode) { $VersionCode = $ultimo.V.Code + 1 }
if ($VersionCode -le $ultimo.V.Code) {
    Falhar "versionCode $VersionCode nao e maior que o do APK mais recente ($($ultimo.V.Code), $($ultimo.F.Name)). O Android recusa atualizar com codigo igual ou menor."
}
$saida = Join-Path $PastaSaida "malhaviva-$VersionName-$Sufixo.apk"
if (Test-Path $saida) { Falhar "ja existe: $(Split-Path $saida -Leaf) (nao sobrescrevo)" }

# --- segredos: lidos em memoria, nunca impressos nem gravados ---
function Ler-Segredo($arq, $min) {
    $p = Join-Path $PastaSegredos $arq
    if (-not (Test-Path $p)) { Falhar "arquivo de segredo ausente: $arq (em PastaSegredos)" }
    $v = (Get-Content $p -Raw).Trim()
    if ($v.Length -lt $min) { Falhar "$arq curto demais (minimo $min caracteres)" }
    if ($v -notmatch '^[A-Za-z0-9._~+/=-]+$') { Falhar "$arq tem caracteres fora de letras, numeros e -_.~+/=" }
    $v
}
$pilot = Ler-Segredo 'pilot-secret.txt' 32
$convite = Ler-Segredo 'invite-code.txt' 1

# --- assinatura: as 4 variaveis, do ambiente ou do ~/.gradle/gradle.properties ---
$gp = Join-Path $env:USERPROFILE '.gradle\gradle.properties'
$gpTexto = if (Test-Path $gp) { Get-Content $gp -Raw } else { '' }
$faltam = 'MALHAVIVA_KEYSTORE_PATH', 'MALHAVIVA_KEYSTORE_PASSWORD', 'MALHAVIVA_KEY_ALIAS', 'MALHAVIVA_KEY_PASSWORD' | Where-Object {
    -not [Environment]::GetEnvironmentVariable($_) -and $gpTexto -notmatch "(?m)^\s*$_\s*=\s*\S"
}
if ($faltam) { Falhar "assinatura incompleta, faltam (nomes): $($faltam -join ', '). Defina no ambiente ou em ~/.gradle/gradle.properties, fora do repo." }

# --- URLs OBRIGATORIAS: parametro, variavel ou arquivo em PastaSegredos (api-base-url.txt / config-url.txt) ---
# sem elas o APK sai apontando para o placeholder do gradle e fica sem conexao (10/12)
function Ler-Url($valor, $nome, $envNome, $arq) {
    $v = $valor
    if (-not $v) { $v = [Environment]::GetEnvironmentVariable($envNome) }
    $p = Join-Path $PastaSegredos $arq
    if (-not $v -and (Test-Path $p)) { $v = "$(Get-Content $p -Raw)".Trim() }
    if (-not $v) { Falhar "falta $nome (use o parametro, a variavel $envNome ou o arquivo $arq em PastaSegredos)" }
    if ($v -notmatch '^https://') { Falhar "$nome precisa ser https://" }
    if ($v -match '\.example(/|:|$)') { Falhar "$nome ainda e o endereco de exemplo" }
    $v
}
$ApiBaseUrl = Ler-Url $ApiBaseUrl '-ApiBaseUrl' 'MALHAVIVA_API_BASE_URL' 'api-base-url.txt'
$ConfigUrl = Ler-Url $ConfigUrl '-ConfigUrl' 'MALHAVIVA_CONFIG_URL' 'config-url.txt'

if ($DryRun) {
    Write-Output "DRYRUN ok: validacoes passaram, nenhum APK gerado"
    Write-Output "arquivo (planejado): $(Split-Path $saida -Leaf)"
    Write-Output "versionCode (planejado): $VersionCode (anterior: $($ultimo.V.Code))"
    return
}

# --- gradle: env so no processo; restaurado ao final ---
$salvo = @{}
$vars = @{ MALHAVIVA_PILOT_SECRET = $pilot; MALHAVIVA_INVITE_CODE = $convite }
# worktrees nao tem local.properties: garante o SDK para o gradle (so no processo)
if (-not $env:ANDROID_HOME -and -not (Test-Path (Join-Path $raiz 'android\local.properties'))) { $vars['ANDROID_HOME'] = $sdk }
foreach ($k in $vars.Keys) { $salvo[$k] = [Environment]::GetEnvironmentVariable($k); [Environment]::SetEnvironmentVariable($k, $vars[$k]) }
function Rodar-Gradle([string[]]$g) {
    Push-Location (Join-Path $raiz 'android')
    $eap = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try {
        $out = & .\gradlew.bat @g 2>&1 | ForEach-Object { "$_" }
        if ($LASTEXITCODE -ne 0) { Write-Warning ($out | Select-Object -Last 30 | Out-String); Falhar "gradle falhou: $($g -join ' ')" }
    } finally { $ErrorActionPreference = $eap; Pop-Location }
}
try {
    if ($Checks) {
        $tarefas = $Modulos | ForEach-Object { "${_}:ktlintCheck"; "${_}:detekt"; "${_}:testDebugUnitTest" }
        Rodar-Gradle $tarefas
    }
    $args2 = @(':app:assembleRelease', '-Pmalhaviva.pilot=true', "-Pmalhaviva.versionName=$VersionName", "-Pmalhaviva.versionCode=$VersionCode")
    $args2 += "-Pmalhaviva.apiBaseUrl=$ApiBaseUrl"
    $args2 += "-Pmalhaviva.configUrl=$ConfigUrl"
    Rodar-Gradle $args2
} finally {
    foreach ($k in $salvo.Keys) { [Environment]::SetEnvironmentVariable($k, $salvo[$k]) }
}

# --- verificacao do resultado ---
$apk = Join-Path $raiz 'android\app\build\outputs\apk\release\app-release.apk'
if (-not (Test-Path $apk)) { Falhar 'app-release.apk nao foi gerado (assinatura completa?)' }
$info = Ler-Badging $apk
if ($info.Code -ne $VersionCode) { Falhar "versionCode do APK ($($info.Code)) difere do pedido ($VersionCode)" }
& $apksigner verify $apk 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) { Falhar 'apksigner verify reprovou o APK' }
if ((Ler-CertSha $apk) -ne (Ler-CertSha $ultimo.F.FullName)) { Falhar "certificado difere do APK anterior ($($ultimo.F.Name)); nao copiei" }
Copy-Item $apk $saida
$hash = (Get-FileHash $saida -Algorithm SHA256).Hash.ToLower()
Write-Output "arquivo: $(Split-Path $saida -Leaf)"
Write-Output "versionCode: $VersionCode"
Write-Output "sha256: $hash"
