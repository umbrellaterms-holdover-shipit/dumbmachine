[CmdletBinding()]
param(
    [string]$OutputPath = (Join-Path (Split-Path $PSScriptRoot -Parent) 'project-export.zip')
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
Get-Command git -ErrorAction Stop | Out-Null
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem

$destination = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($OutputPath)
if ([System.IO.Path]::GetExtension($destination) -ne '.zip') {
    throw 'OutputPath must have a .zip extension.'
}

# An empty index makes Git apply ignore rules to every file, even if the
# project has tracked files that now match .gitignore. No project .git is needed.
$temporaryRepository = Join-Path ([System.IO.Path]::GetTempPath()) ('zip-project-' + [guid]::NewGuid().ToString('N'))
$files = @()
try {
    & git init --quiet -- $temporaryRepository
    if ($LASTEXITCODE -ne 0) { throw 'Could not initialize the temporary Git index.' }

    $listing = (& git --git-dir="$temporaryRepository/.git" --work-tree="$projectRoot" ls-files --others --exclude-standard -z) -join "`n"
    if ($LASTEXITCODE -ne 0) { throw 'Could not list project files with Git.' }

    $files = @(foreach ($relativePath in $listing.Split([char]0)) {
        if (-not $relativePath -or $relativePath -match '(^|/)\.git(/|$)') { continue }
        $fullPath = [System.IO.Path]::GetFullPath((Join-Path $projectRoot $relativePath))
        if ($fullPath.Equals($destination, [System.StringComparison]::OrdinalIgnoreCase)) { continue }
        $item = Get-Item -LiteralPath $fullPath -Force
        if ($item.Attributes -band [System.IO.FileAttributes]::ReparsePoint) {
            Write-Warning "Skipping symbolic link: $relativePath"
            continue
        }
        if (-not $item.PSIsContainer) {
            [pscustomobject]@{ FullPath = $fullPath; EntryName = $relativePath }
        }
    })

    if ($files.Count -eq 0) { throw 'No non-ignored files found.' }
    [System.IO.Directory]::CreateDirectory([System.IO.Path]::GetDirectoryName($destination)) | Out-Null
    $stream = [System.IO.File]::Open($destination, [System.IO.FileMode]::Create)
    try {
        $archive = [System.IO.Compression.ZipArchive]::new($stream, [System.IO.Compression.ZipArchiveMode]::Create)
        try {
            foreach ($file in $files) {
                [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                    $archive, $file.FullPath, $file.EntryName, [System.IO.Compression.CompressionLevel]::Optimal
                ) | Out-Null
            }
        }
        finally { if ($null -ne $archive) { $archive.Dispose() } }
    }
    finally { $stream.Dispose() }
}
finally {
    # Only remove the unique temporary directory created by this invocation.
    $temporaryRoot = [System.IO.Path]::GetFullPath([System.IO.Path]::GetTempPath()).TrimEnd('\', '/') + [System.IO.Path]::DirectorySeparatorChar
    $resolvedTemporary = [System.IO.Path]::GetFullPath($temporaryRepository)
    if ($resolvedTemporary.StartsWith($temporaryRoot, [System.StringComparison]::OrdinalIgnoreCase) -and
        (Test-Path -LiteralPath $resolvedTemporary)) {
        Remove-Item -LiteralPath $resolvedTemporary -Recurse -Force
    }
}

Write-Output "Zipped $($files.Count) files to $destination"
