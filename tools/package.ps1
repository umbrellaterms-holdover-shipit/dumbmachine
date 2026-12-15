. "$PSScriptRoot\common.ps1"
& "$PSScriptRoot\test.ps1"
$d = Get-Dependencies
$dest = Join-Path $Root 'dist\Dumbmachine'
if (Test-Path -LiteralPath $dest) { Remove-Item -LiteralPath $dest -Recurse -Force }
New-Item -ItemType Directory -Path "$dest\lib","$dest\out","$dest\data" -Force | Out-Null
Copy-Item -LiteralPath "$Root\out\classes" -Destination "$dest\out" -Recurse
foreach ($folder in @('javafx','clips','sqlite')) {
    New-Item -ItemType Directory -Path "$dest\lib\$folder" -Force | Out-Null
    Get-ChildItem -LiteralPath "$Root\lib\$folder" -File | Where-Object { $_.Extension -in '.jar','.dll','.txt','.md' } | Copy-Item -Destination "$dest\lib\$folder"
}
if (Test-Path -LiteralPath "$Root\lib\javafx\bin") { Copy-Item -LiteralPath "$Root\lib\javafx\bin" -Destination "$dest\lib\javafx" -Recurse }
Copy-Item -LiteralPath "$Root\README.md" -Destination $dest
@'
@echo off
cd /d "%~dp0"
if defined JAVA_HOME (
  "%JAVA_HOME%\bin\java.exe" --module-path "lib\javafx" --add-modules javafx.controls --enable-native-access=javafx.graphics,ALL-UNNAMED "-Djava.library.path=%CD%\lib\javafx;%CD%\lib\javafx\bin;%CD%\lib\clips" -cp "out\classes;lib\clips\*;lib\sqlite\*" dumbmachine.app.Launcher
) else (
  java --module-path "lib\javafx" --add-modules javafx.controls --enable-native-access=javafx.graphics,ALL-UNNAMED "-Djava.library.path=%CD%\lib\javafx;%CD%\lib\javafx\bin;%CD%\lib\clips" -cp "out\classes;lib\clips\*;lib\sqlite\*" dumbmachine.app.Launcher
)
if errorlevel 1 pause
'@ | Set-Content -LiteralPath "$dest\Dumbmachine.cmd" -Encoding Ascii
Write-Host "Packaged $dest (requires installed Java 27)."
