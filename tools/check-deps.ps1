. "$PSScriptRoot\common.ps1"
# java -version writes to stderr; a host that turns native stderr into errors
# (PowerShell 7.4+ default) must never abort this dependency check for that.
if (Test-Path variable:PSNativeCommandUseErrorActionPreference) { $PSNativeCommandUseErrorActionPreference = $false }
$d = Get-Dependencies
$java = Get-JavaTool 'java'
$javac = Get-JavaTool 'javac'
& $java -version
Assert-Exit 'Java version'
& $javac -version
Assert-Exit 'Compiler version'
$items = @($d.Jars) + @(Get-ChildItem -LiteralPath $d.Fx -File | Where-Object { $_.Extension -in '.jar','.dll' } | ForEach-Object FullName) + @("$($d.Clips)\CLIPSJNI.dll")
$items | ForEach-Object { Get-FileHash -Algorithm SHA256 -LiteralPath $_ } | Format-Table -AutoSize
Write-Host 'Dependency files present. Native compatibility still requires test.ps1.'
