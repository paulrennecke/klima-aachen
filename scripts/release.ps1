<#
.SYNOPSIS
    Bumps versionCode & versionName, commits, tags, and pushes to trigger the automated GitHub Release.
.EXAMPLE
    .\scripts\release.ps1 1.1.0-beta.2
    .\scripts\release.ps1 1.1.0
#>
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [ValidatePattern('^\d+\.\d+\.\d+(-[0-9A-Za-z.-]+)?$')]
    [string]$Version
)

$ErrorActionPreference = "Stop"

$repoRoot = Split-Path -Parent $PSScriptRoot
Push-Location $repoRoot
try {
    $status = git status --porcelain
    if ($status) {
        Write-Error "Arbeitsverzeichnis ist nicht sauber. Bitte erst alle Aenderungen committen oder stashen."
    }

    $tag = "v$Version"
    $existingTag = git tag -l $tag
    if ($existingTag) {
        Write-Error "Tag '$tag' existiert bereits."
    }

    $gradleFile = Join-Path $repoRoot "app\build.gradle.kts"
    $content = Get-Content -Path $gradleFile -Raw

    if ($content -notmatch 'versionCode\s*=\s*(\d+)') {
        Write-Error "Konnte versionCode in app/build.gradle.kts nicht finden."
    }
    $currentCode = [int]$Matches[1]
    $nextCode = $currentCode + 1

    $updated = $content -replace 'versionCode\s*=\s*\d+', "versionCode = $nextCode"
    $updated = $updated -replace 'versionName\s*=\s*"[^"]+"', "versionName = `"$Version`""

    [System.IO.File]::WriteAllText($gradleFile, $updated, [System.Text.UTF8Encoding]::new($false))

    $releaseType = if ($Version.Contains('-')) { "Pre-Release" } else { "Release" }
    Write-Host "Setze Version auf $Version (versionCode $currentCode -> $nextCode) [$releaseType]..." -ForegroundColor Cyan

    git add app/build.gradle.kts
    git commit -m "Release $tag (versionCode $nextCode)"
    git tag -a $tag -m "Klima Aachen $tag"
    git push origin main $tag

    Write-Host ""
    Write-Host "Fertig! Tag '$tag' wurde gepusht." -ForegroundColor Green
    Write-Host "GitHub Actions baut jetzt automatisch die signierte APK und veroeffentlicht das ${releaseType}:"
    Write-Host "  https://github.com/paulrennecke/klima-aachen/actions" -ForegroundColor Yellow
} finally {
    Pop-Location
}
