param(
    [ValidateSet("none", "patch", "minor", "major")]
    [string]$Bump = "patch",
    [string]$Notes = "",
    [switch]$SkipPush
)

$ErrorActionPreference = "Stop"
$Repo = "samadeli4th-oss/S2FA"
$RootDir = Split-Path -Parent $PSScriptRoot
Push-Location $RootDir

try {
    $versionFile = Join-Path $RootDir "version.properties"
    if (-not (Test-Path $versionFile)) {
        throw "version.properties not found at $versionFile"
    }

    $props = @{}
    foreach ($line in Get-Content $versionFile) {
        if ($line -match '^\s*([^#=]+?)\s*=\s*(.+?)\s*$') {
            $props[$matches[1]] = $matches[2]
        }
    }

    $versionName = $props["VERSION_NAME"]
    $versionCode = [int]$props["VERSION_CODE"]
    if (-not ($versionName -match '^(\d+)\.(\d+)\.(\d+)$')) {
        throw "Invalid VERSION_NAME '$versionName' (expected major.minor.patch)"
    }
    $major = [int]$matches[1]
    $minor = [int]$matches[2]
    $patch = [int]$matches[3]

    if ($Bump -ne "none") {
        switch ($Bump) {
            "major" { $major++; $minor = 0; $patch = 0 }
            "minor" { $minor++; $patch = 0 }
            "patch" { $patch++ }
        }
        $versionName = "$major.$minor.$patch"
        $versionCode++

        $newContent = "VERSION_NAME=$versionName`nVERSION_CODE=$versionCode`n"
        [System.IO.File]::WriteAllText($versionFile, $newContent, [System.Text.UTF8Encoding]::new($false))
        Write-Host "Bumped version to v$versionName (versionCode=$versionCode)"
    } else {
        Write-Host "Using current version v$versionName (versionCode=$versionCode)"
    }

    $tag = "v$versionName"

    # Guard against overwriting an existing release so old versions are always preserved
    $existingLocalTag = git tag -l $tag
    if ($existingLocalTag) {
        throw "Tag '$tag' already exists locally. Use -Bump patch|minor|major to publish a new version."
    }
    $ErrorActionPreference = "Continue"
    gh release view $tag --repo $Repo *> $null
    $releaseExists = ($LASTEXITCODE -eq 0)
    $ErrorActionPreference = "Stop"
    if ($releaseExists) {
        throw "GitHub Release '$tag' already exists. Use -Bump patch|minor|major to keep old versions and publish a new one."
    }

    # Run unit tests and build both debug APKs
    Write-Host "Running tests and building Android + Wear OS APKs for $tag..."
    & .\gradlew.bat :shared:testDebugUnitTest :mobile:assembleDebug :wear:assembleDebug --no-daemon
    if ($LASTEXITCODE -ne 0) {
        throw "Gradle test/build failed with exit code $LASTEXITCODE"
    }

    $mobileApk = Join-Path $RootDir "mobile\build\outputs\apk\debug\mobile-debug.apk"
    $wearApk = Join-Path $RootDir "wear\build\outputs\apk\debug\wear-debug.apk"
    if (-not (Test-Path $mobileApk) -or -not (Test-Path $wearApk)) {
        throw "Expected APKs not found after build."
    }

    # Verify neither APK requests any internet or network permission
    $sdkRoot = $env:ANDROID_HOME
    if (-not $sdkRoot -and (Test-Path (Join-Path $RootDir "local.properties"))) {
        $sdkLine = Get-Content (Join-Path $RootDir "local.properties") | Where-Object { $_ -match '^sdk\.dir=' } | Select-Object -First 1
        if ($sdkLine) {
            $sdkRoot = ($sdkLine -replace '^sdk\.dir=', '').Replace('\:', ':').Replace('\\', '\').Trim()
        }
    }
    if (-not $sdkRoot) {
        $sdkRoot = Join-Path $env:LOCALAPPDATA "Android\Sdk"
    }
    $aapt2 = Get-ChildItem (Join-Path $sdkRoot "build-tools") -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending |
        ForEach-Object { Join-Path $_.FullName "aapt2.exe" } |
        Where-Object { Test-Path $_ } |
        Select-Object -First 1
    if (-not $aapt2) {
        throw "aapt2.exe not found under $sdkRoot\build-tools"
    }

    foreach ($apk in @($mobileApk, $wearApk)) {
        $perms = & $aapt2 dump permissions $apk
        if ($LASTEXITCODE -ne 0) {
            throw "Failed to inspect permissions for $apk"
        }
        $banned = $perms | Where-Object { $_ -match 'android\.permission\.(INTERNET|ACCESS_NETWORK_STATE|ACCESS_WIFI_STATE|POST_NOTIFICATIONS)' }
        if ($banned) {
            throw "Banned network/notification permission detected in ${apk}: $($banned -join '; ')"
        }
    }
    Write-Host "Verified zero internet/network/notification permissions in both APKs."

    $assetDir = Join-Path $RootDir "build\release-assets"
    New-Item -ItemType Directory -Force -Path $assetDir | Out-Null
    $mobileAsset = Join-Path $assetDir "s2fa-mobile.apk"
    $wearAsset = Join-Path $assetDir "s2fa-wear.apk"
    Copy-Item $mobileApk $mobileAsset -Force
    Copy-Item $wearApk $wearAsset -Force

    # Commit bumped version.properties if changed and push main
    $dirtyVersion = git status --porcelain -- "version.properties"
    if ($dirtyVersion) {
        git add "version.properties"
        git commit -m "Release $tag"
    }

    if (-not $SkipPush) {
        git push origin main
        if ($LASTEXITCODE -ne 0) {
            throw "git push origin main failed"
        }
    }

    $releaseNotes = if ([string]::IsNullOrWhiteSpace($Notes)) {
        "S2FA $tag (versionCode $versionCode) for Android and Wear OS."
    } else {
        $Notes
    }

    Write-Host "Publishing GitHub Release $tag..."
    gh release create $tag $mobileAsset $wearAsset `
        --repo $Repo `
        --target main `
        --title "S2FA $tag" `
        --notes $releaseNotes
    if ($LASTEXITCODE -ne 0) {
        throw "gh release create failed"
    }

    Write-Host "Published $tag to https://github.com/$Repo/releases/tag/$tag"
}
finally {
    Pop-Location
}
