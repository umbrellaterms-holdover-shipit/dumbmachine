$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    & .\mvnw.cmd clean compile
    if ($LASTEXITCODE -ne 0) { throw 'Maven build failed' }
} finally { Pop-Location }
