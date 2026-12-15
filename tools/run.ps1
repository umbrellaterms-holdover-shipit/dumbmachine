. "$PSScriptRoot\common.ps1"
& "$PSScriptRoot\build.ps1"
$d = Get-Dependencies
$java = Get-JavaTool 'java'
$cp = "$Root\out\classes;$($d.Classpath)"
Push-Location $Root
try {
    & $java --module-path $d.Fx --add-modules javafx.controls --enable-native-access=javafx.graphics,ALL-UNNAMED "-Djava.library.path=$($d.NativePath)" -classpath $cp dumbmachine.app.Launcher
    Assert-Exit 'Application'
} finally { Pop-Location }
