param([Parameter(Mandatory=$true)][string]$Class)
. "$PSScriptRoot\common.ps1"
& "$PSScriptRoot\build.ps1"
$d = Get-Dependencies
$java = Get-JavaTool 'java'
$javac = Get-JavaTool 'javac'
$out = Join-Path $Root 'out\test'
New-Item -ItemType Directory -Path $out -Force | Out-Null
$cp = "$Root\out\classes;$($d.Classpath)"
$src = Join-Path $Root ("src\test\java\" + ($Class -replace '\.', '\') + ".java")
if (!(Test-Path -LiteralPath $src)) { throw "Test source not found: $src" }
$classpath = "$Root\out\classes;$([string]$d.Classpath)"
& cmd /c "`"$javac`" --release 17 -encoding UTF-8 -Xlint:none -classpath `"$classpath`" -d `"$out`" `"$src`" 2>&1"
Assert-Exit 'Test compilation'
Push-Location $Root
try {
    & $java --enable-native-access=ALL-UNNAMED "-Djava.library.path=$($d.NativePath)" -classpath "$out;$cp" $Class
    Write-Output ("EXIT=" + $LASTEXITCODE)
} finally { Pop-Location }