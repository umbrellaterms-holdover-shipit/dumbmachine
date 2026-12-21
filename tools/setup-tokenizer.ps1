$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$asset = Join-Path $root 'data/v4/assets/tokenizer.json'
$sha = '8414cab924d8b9b33013f0d221c5862f365ee9be39c5c2bfae8a5a9e970478a6'
$url = 'https://huggingface.co/openai-community/gpt2/resolve/607a30d783dfa663caf39e06633721c8d4cfcd7e/tokenizer.json'
if ((Test-Path $asset) -and ((Get-FileHash $asset -Algorithm SHA256).Hash -eq $sha)) { Write-Host "Tokenizer ready: $asset"; return }
New-Item -ItemType Directory -Force (Split-Path -Parent $asset) | Out-Null
$tmp = "$asset.download"
try {
    Invoke-WebRequest -Uri $url -OutFile $tmp -UseBasicParsing
    if ((Get-FileHash $tmp -Algorithm SHA256).Hash -ne $sha) { throw 'Tokenizer SHA-256 mismatch' }
    Move-Item -Force $tmp $asset
} finally { if (Test-Path $tmp) { Remove-Item $tmp } }
Write-Host "Tokenizer ready: $asset"
