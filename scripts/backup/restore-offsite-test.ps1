<#
.SYNOPSIS
  Teste de restauracao a partir da COPIA EXTERNA (S-025b).

.DESCRIPTION
  -Mode Hash (padrao, semanal, sem chave): baixa o .dump.age mais recente do destino e compara o SHA-256 com o gravado
    no envio (logs\offsite-hashes.log). Prova que a copia externa esta integra; nao prova que da para decifrar.
  -Mode Full (manual, mensal, EXIGE a chave privada): baixa dump e manifesto, decifra numa pasta temporaria, roda
    restore-test.ps1 (banco descartavel, confere o manifesto) e apaga a pasta temporaria. Passe -Identity com o arquivo
    da chave privada (tire do gerenciador de senhas/pendrive, apague depois). A chave nunca fica neste PC por padrao.
  Falha = alerta por e-mail e exit 1.
#>
[CmdletBinding()]
param(
    [ValidateSet('Hash', 'Full')][string]$Mode = 'Hash',
    [string]$Identity,
    [string]$Config = $env:MV_BACKUP_CONFIG
)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot '_comum.ps1')
$tmp = $null
try {
    if ($Config) { if (-not (Test-Path $Config)) { throw 'Arquivo de configuracao inexistente.' }; . $Config }
    if (-not $env:MV_RCLONE_DEST) { throw 'Variavel obrigatoria ausente: MV_RCLONE_DEST' }
    $dest = $env:MV_RCLONE_DEST.TrimEnd('/')
    $outDir = Get-BkOutDir
    $latest = @(& rclone lsf $dest --include 'malhaviva-*.dump.age' | Sort-Object) | Select-Object -Last 1
    if ($LASTEXITCODE -ne 0 -or -not $latest) { throw 'Nenhum dump cifrado encontrado no destino.' }
    $latest = ([string]$latest).Trim()
    $tmp = Join-Path ([IO.Path]::GetTempPath()) ('mv-offsite-' + [guid]::NewGuid().ToString('N').Substring(0, 8))
    New-Item -ItemType Directory -Path $tmp | Out-Null

    Invoke-Native rclone copyto "$dest/$latest" (Join-Path $tmp $latest)
    $got = (Get-FileHash -Algorithm SHA256 (Join-Path $tmp $latest)).Hash.ToLower()
    $hashLog = Join-Path (Join-Path $outDir 'logs') 'offsite-hashes.log'
    $line = @(Get-Content $hashLog -ErrorAction SilentlyContinue | Where-Object { $_ -like "$latest|*" }) | Select-Object -Last 1
    if (-not $line) { throw "Sem hash registrado no envio para $latest." }
    if (($line -split '\|')[1] -ne $got) { throw "Copia externa corrompida: SHA-256 de $latest difere do registrado." }

    if ($Mode -eq 'Full') {
        if (-not $Identity -or -not (Test-Path $Identity)) { throw '-Mode Full exige -Identity (arquivo da chave privada age).' }
        if (-not (Get-Command age -ErrorAction SilentlyContinue)) { throw 'age nao encontrado no PATH.' }
        $stem = $latest -replace '\.dump\.age$', ''
        Invoke-Native rclone copyto "$dest/$stem.manifest.age" (Join-Path $tmp "$stem.manifest.age")
        Invoke-Native age -d -i $Identity -o (Join-Path $tmp "$stem.dump") (Join-Path $tmp "$stem.dump.age")
        Invoke-Native age -d -i $Identity -o (Join-Path $tmp "$stem.manifest") (Join-Path $tmp "$stem.manifest.age")
        & (Join-Path $PSScriptRoot 'restore-test.ps1') -Dump (Join-Path $tmp "$stem.dump")
        if ($LASTEXITCODE -ne 0) { throw 'restore-test.ps1 falhou.' }
    }
    Write-BkLog "teste de restauracao externa ($Mode) OK: $latest"
    exit 0
}
catch {
    [void](Send-BkAlert "FALHA no teste de restauracao externa ($Mode)" $_.Exception.Message)
    exit 1
}
finally {
    if ($tmp -and (Test-Path $tmp)) { Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue }
}
