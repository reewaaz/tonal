#requires -Version 5.1
<#
.SYNOPSIS
  Build, verify and publish a Tonal release to GitHub Releases.

.DESCRIPTION
  Reads versionName from app/build.gradle.kts, runs unit tests, Android Lint and a signed release
  build (unless -SkipBuild is passed), then creates or updates the matching GitHub Release with the
  APK attached as tonal-<version>.apk. The release body comes from release-notes/v<version>.md and
  gets the APK checksum appended automatically. Requires the GitHub CLI (`gh`) to be authenticated
  for the target repository and a release keystore (keystore.properties or TONAL_KEYSTORE* env vars).

.EXAMPLE
  pwsh ./scripts/release.ps1
  pwsh ./scripts/release.ps1 -SkipBuild -SkipTests
#>
param(
    [switch]$SkipBuild,
    [switch]$SkipTests,
    [string]$Repo = "reewaaz/tonal"
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$buildFile = Get-Content "app/build.gradle.kts" -Raw
if ($buildFile -notmatch 'versionName\s*=\s*"([^"]+)"') { throw "Could not read versionName from app/build.gradle.kts." }
$version = $Matches[1]
if ($buildFile -notmatch 'versionCode\s*=\s*(\d+)') { throw "Could not read versionCode from app/build.gradle.kts." }
$versionCode = $Matches[1]
$tag = "v$version"
$assetName = "tonal-$version.apk"
Write-Host "Tonal $version (versionCode $versionCode) -> $Repo $tag"

if (-not $SkipBuild) {
    $gradle = if ($env:OS -eq "Windows_NT") { ".\gradlew.bat" } else { "./gradlew" }
    $tasks = @(":app:assembleRelease")
    if (-not $SkipTests) { $tasks = @(":app:testDebugUnitTest", ":app:lintDebug") + $tasks }
    Write-Host "Running $gradle $($tasks -join ' ')"
    & $gradle @tasks
    if ($LASTEXITCODE -ne 0) { throw "Gradle build failed." }
}

$apk = Join-Path $root "app/build/outputs/apk/release/app-release.apk"
if (-not (Test-Path $apk)) { throw "Release APK not found at $apk. Run without -SkipBuild first." }
$hasKey = (Test-Path (Join-Path $root "keystore.properties")) -or [bool]$env:TONAL_KEYSTORE
if (-not $hasKey) {
    throw "No release keystore configured. Create keystore.properties or set TONAL_KEYSTORE* environment variables first so updates stay installable over existing versions."
}

$stage = Join-Path ([IO.Path]::GetTempPath()) "tonal-release-$version"
New-Item -ItemType Directory -Force -Path $stage | Out-Null
$stagedApk = Join-Path $stage $assetName
Copy-Item $apk $stagedApk -Force
$sha = (Get-FileHash $stagedApk -Algorithm SHA256).Hash.ToLowerInvariant()
$size = (Get-Item $stagedApk).Length
$commit = (git rev-parse --short HEAD 2>$null)
if (-not $commit) { $commit = "local" }

$notesFile = Join-Path $root "release-notes/$tag.md"
$body = if (Test-Path $notesFile) { Get-Content $notesFile -Raw } else { "Tonal $version`n`nBuilt from commit $commit." }
# Re-publishing the same version replaces the auto-generated footer instead of duplicating it.
$body = [regex]::Replace($body, "(?s)\r?\n---\r?\nAPK:.*$", "")
$footer = @"

---
APK: ``$assetName``
Size: $size bytes
SHA-256: ``$sha``
Built from commit $commit.
"@
$bodyFile = Join-Path $stage "release-body.md"
[IO.File]::WriteAllText($bodyFile, ($body.TrimEnd() + "`n" + $footer.TrimStart()), (New-Object Text.UTF8Encoding($false)))

# Windows PowerShell 5.1 turns native stderr into terminating errors when ErrorActionPreference is
# Stop, and `gh release view` prints "release not found" to stderr for a brand-new tag.
$previousPreference = $ErrorActionPreference
$ErrorActionPreference = "Continue"
gh release view $tag --repo $Repo *> $null
$releaseExists = ($LASTEXITCODE -eq 0)
$ErrorActionPreference = $previousPreference

if ($releaseExists) {
    Write-Host "Release $tag exists; replacing APK and notes."
    gh release upload $tag $stagedApk --repo $Repo --clobber
    if ($LASTEXITCODE -ne 0) { throw "gh release upload failed." }
    gh release edit $tag --repo $Repo --notes-file $bodyFile --latest
    if ($LASTEXITCODE -ne 0) { throw "gh release edit failed." }
} else {
    gh release create $tag $stagedApk --repo $Repo --title "Tonal $version" --notes-file $bodyFile --latest
    if ($LASTEXITCODE -ne 0) { throw "gh release create failed." }
}

Write-Host ""
Write-Host "Published $tag : https://github.com/$Repo/releases/tag/$tag"
Write-Host "APK     : $assetName ($size bytes)"
Write-Host "SHA-256 : $sha"
