$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    & .\mvnw.cmd test
    if ($LASTEXITCODE -ne 0) { throw 'Maven build failed' }
    & .\tools\setup-tokenizer.ps1
} finally { Pop-Location }
