$ErrorActionPreference = "Stop"

$env:JAVA_HOME = "$env:USERPROFILE\android-toolchain\jdk\jdk-17.0.2"
$env:ANDROID_HOME = "$env:USERPROFILE\android-toolchain\sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$gradle = "$env:USERPROFILE\android-toolchain\gradle\gradle-8.11.1\bin\gradle.bat"

& $gradle --no-daemon assembleDebug --console=plain
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$apk = Join-Path $PSScriptRoot "app\build\outputs\apk\debug\app-debug.apk"
$out = Join-Path $PSScriptRoot "FlipClock-debug.apk"
Copy-Item $apk $out -Force
Write-Host "APK: $out"
