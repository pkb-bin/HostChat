$ErrorActionPreference = 'Stop'

# Set these paths for your machine (or define JAVA_HOME/ANDROID_HOME/GRADLE_HOME in environment).
if (-not $env:JAVA_HOME) { $env:JAVA_HOME = 'C:\path\to\jdk-17' }
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = 'C:\path\to\android-sdk' }
if (-not $env:ANDROID_SDK_ROOT) { $env:ANDROID_SDK_ROOT = $env:ANDROID_HOME }

$gradle = if ($env:GRADLE_HOME) { Join-Path $env:GRADLE_HOME 'bin\gradle.bat' } else { 'gradle' }
$adb = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
$env:PATH = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:PATH"

Set-Location $PSScriptRoot

& $gradle :app:assembleDebug

if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'
$devices = & $adb devices
if ($devices -match "\tdevice") {
    & $adb install -r $apk
}