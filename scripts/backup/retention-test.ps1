<#
.SYNOPSIS
  Teste sintetico da retencao (14 diarios + 8 semanais). Nao toca em Docker, Drive nem arquivos reais.
#>
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot '_comum.ps1')
$now = [datetime]'2026-12-09 03:30:00'
$names = foreach ($i in 0..99) { 'malhaviva-{0}-033000.dump.age' -f $now.AddDays(-$i).ToString('yyyyMMdd') }
$names += 'outro-arquivo.txt'
$del = Get-BkStemsToDelete $names $now 14 8
$delSet = @{}; $del | ForEach-Object { $delSet[$_] = $true }
$kept = @($names | Where-Object { $_ -match '^(malhaviva-\d{8}-\d{6})' -and -not $delSet.ContainsKey($Matches[1]) })
$daily = @($kept | Where-Object { $_ -match '-(\d{8})-' -and [datetime]::ParseExact($Matches[1], 'yyyyMMdd', $null) -ge $now.AddDays(-14) }).Count
Write-Host "mantidos=$($kept.Count) diarios=$daily apagar=$($del.Count)"
if ($daily -ne 14) { throw "esperava 14 diarios, achei $daily" }
if ($delSet.ContainsKey('malhaviva-20261209-033000')) { throw 'apagou o mais recente' }
# semanais: 8 semanas (inclui a atual) => no maximo 8 + 14 mantidos, minimo 14 + 6
if ($kept.Count -lt 20 -or $kept.Count -gt 22) { throw "total mantido fora do esperado: $($kept.Count)" }
# so um arquivo de fora do padrao nunca e apagado; lista vazia nao apaga nada
if ((Get-BkStemsToDelete @('x.txt') $now).Count -ne 0) { throw 'apagou nome fora do padrao' }
Write-Host 'retencao OK'
