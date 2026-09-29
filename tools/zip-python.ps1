[CmdletBinding()]
param(
    [string]$OutputPath = (Join-Path (Split-Path $PSScriptRoot -Parent) 'python-code.zip')
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

$excludedDirectories = @(
    '.git', '.venv', 'venv', 'env', 'node_modules', '__pycache__',
    'dist', 'build', '.pytest_cache', '.pytest-tmp', '.venv-test-tmp',
    '.mypy_cache', '.ruff_cache', '.tox', '.nox'
)

# Walk the project without descending into dependencies or generated directories.
function Get-PythonSource {
    param([string]$Directory)

    foreach ($item in Get-ChildItem -LiteralPath $Directory -Force) {
        if ($item.Attributes -band [System.IO.FileAttributes]::ReparsePoint) {
            continue
        }
        if ($item.PSIsContainer) {
            if ($item.Name -in $excludedDirectories) {
                continue
            }
            if (Test-Path -LiteralPath (Join-Path $item.FullName 'pyvenv.cfg')) {
                continue
            }
            Get-PythonSource -Directory $item.FullName
        }
        elseif ($item.Extension -eq '.py') {
            $item
        }
    }
}

$files = @(Get-PythonSource -Directory $projectRoot)
if ($files.Count -eq 0) {
    throw 'No Python source files found.'
}

$destination = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputPath)
if ([System.IO.Path]::GetExtension($destination) -ne '.zip') {
    throw 'OutputPath must have a .zip extension.'
}
[System.IO.Directory]::CreateDirectory([System.IO.Path]::GetDirectoryName($destination)) | Out-Null
$stream = [System.IO.File]::Open($destination, [System.IO.FileMode]::Create)
try {
    $archive = [System.IO.Compression.ZipArchive]::new($stream, [System.IO.Compression.ZipArchiveMode]::Create)
    try {
        foreach ($file in $files) {
            $entryName = $file.FullName.Substring($projectRoot.Length).TrimStart('\', '/').Replace('\', '/')
            [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $archive, $file.FullName, $entryName, [System.IO.Compression.CompressionLevel]::Optimal
            ) | Out-Null
        }
    }
    finally {
        $archive.Dispose()
    }
}
finally {
    $stream.Dispose()
}

Write-Output "Zipped $($files.Count) Python files to $destination"
