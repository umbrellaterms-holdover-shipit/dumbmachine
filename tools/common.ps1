$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
function Get-JavaTool([string]$Name) {
    if ($env:JAVA_HOME) {
        $p = Join-Path $env:JAVA_HOME "bin\$Name.exe"
        if (!(Test-Path -LiteralPath $p)) { throw "JAVA_HOME does not contain $Name.exe: $p" }
        return $p
    }
    $cmd = Get-Command "$Name.exe" -ErrorAction SilentlyContinue
    if (!$cmd) { throw "Install JDK 27 x64 and set JAVA_HOME or PATH." }
    return $cmd.Source
}
function Get-Dependencies {
    $fx = Join-Path $Root 'lib\javafx'
    $clips = Join-Path $Root 'lib\clips'
    $sqlite = Join-Path $Root 'lib\sqlite'
    foreach ($f in @("$fx\javafx.base.jar", "$fx\javafx.graphics.jar", "$fx\javafx.controls.jar", "$clips\CLIPSJNI.jar", "$clips\CLIPSJNI.dll")) {
        if (!(Test-Path -LiteralPath $f -PathType Leaf)) { throw "Missing dependency: $f. See lib/README.md." }
    }
    if (!(Test-Path -LiteralPath "$fx\glass.dll") -and !(Test-Path -LiteralPath "$fx\bin\glass.dll")) { throw "Missing JavaFX glass.dll in $fx or its bin directory." }
    $jdbc = @(Get-ChildItem -LiteralPath $sqlite -Filter 'sqlite-jdbc-*.jar' -File | Where-Object { $_.Name -notmatch 'without-natives|sources|javadoc' })
    if ($jdbc.Count -ne 1) { throw "Place exactly one standard sqlite-jdbc-*.jar in $sqlite." }
    $extra = @(Get-ChildItem -LiteralPath $sqlite -Filter '*.jar' -File | Where-Object { $_.Name -ne $jdbc[0].Name })
    $jars = @("$clips\CLIPSJNI.jar", $jdbc[0].FullName) + @($extra | ForEach-Object FullName)
    return @{ Fx=$fx; Clips=$clips; NativePath=("$fx;$fx\bin;$clips"); Jars=$jars; Classpath=($jars -join ';') }
}
function Assert-Exit([string]$Step) {
    if ($LASTEXITCODE -ne 0) { throw "$Step failed (exit $LASTEXITCODE)." }
}
