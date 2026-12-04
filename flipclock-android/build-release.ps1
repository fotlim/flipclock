$ErrorActionPreference = "Stop"

$env:JAVA_HOME = "$env:USERPROFILE\android-toolchain\jdk\jdk-17.0.2"
$env:ANDROID_HOME = "$env:USERPROFILE\android-toolchain\sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$gradle = "$env:USERPROFILE\android-toolchain\gradle\gradle-8.11.1\bin\gradle.bat"
$apksigner = Join-Path $env:ANDROID_HOME "build-tools\36.1.0\apksigner.bat"
$keystore = Join-Path $env:USERPROFILE ".android\debug.keystore"

& $gradle --no-daemon assembleRelease --console=plain
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$unsigned = Join-Path $PSScriptRoot "app\build\outputs\apk\release\app-release-unsigned.apk"
$out = Join-Path $PSScriptRoot "FlipClock-0.1.0-release.apk"

& $apksigner sign `
  --ks $keystore `
  --ks-pass pass:android `
  --key-pass pass:android `
  --out $out `
  $unsigned
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "APK: $out"
