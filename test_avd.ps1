$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

$jbr = 'C:\Program Files\Android\Android Studio\jbr'
if (Test-Path (Join-Path $jbr 'bin\java.exe')) {
    $env:JAVA_HOME = $jbr
}

$adb = Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
if (-not (Test-Path $adb)) { $adb = 'adb' }

$emulator = Join-Path $env:LOCALAPPDATA 'Android\Sdk\emulator\emulator.exe'
$avdName = 'MG4'
$package = 'com.mg4.baslangic.sim'
$activity = 'com.mg4.baslangic.sim/com.mg4.baslangic.MainActivity'

function Get-EmulatorSerial {
    $lines = & $adb devices 2>$null
    foreach ($line in $lines) {
        if ($line -match '^(emulator-\d+)\s+device\s*$') {
            return $matches[1]
        }
    }
    return $null
}

Write-Host ''
Write-Host '=== MG4 Baslangic: sim build (AVD test) ===' -ForegroundColor Cyan
& .\gradlew.bat assembleSimDebug
if ($LASTEXITCODE -ne 0) { throw 'Gradle build basarisiz.' }

$apk = Join-Path $root 'app\build\outputs\apk\sim\debug\app-sim-debug.apk'
if (-not (Test-Path $apk)) { throw "APK bulunamadi: $apk" }

Write-Host ''
Write-Host '=== AVD kontrol ===' -ForegroundColor Cyan
$serial = Get-EmulatorSerial

if (-not $serial) {
    if (-not (Test-Path $emulator)) {
        throw "emulator.exe bulunamadi: $emulator"
    }
    $avds = & $emulator -list-avds
    $hasAvd = $false
    foreach ($name in $avds) {
        if ($name.Trim() -eq $avdName) { $hasAvd = $true }
    }
    if (-not $hasAvd) {
        throw " '$avdName' AVD bulunamadi. Android Studio > Device Manager'dan olustur."
    }

    Write-Host "AVD calismiyor, '$avdName' baslatiliyor..." -ForegroundColor Yellow
    Start-Process -FilePath $emulator -ArgumentList @(
        '-avd', $avdName, '-no-boot-anim', '-gpu', 'swiftshader_indirect'
    ) | Out-Null

    $deadline = (Get-Date).AddMinutes(3)
    $booted = $false
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Seconds 2
        $serial = Get-EmulatorSerial
        if ($serial) {
            $boot = (& $adb -s $serial shell getprop sys.boot_completed 2>$null)
            if ($boot -and $boot.Trim() -eq '1') {
                $booted = $true
                break
            }
        }
    }
    if (-not $serial -or -not $booted) {
        throw 'AVD zamaninda acilmadi. Android Studio > Device Manager ile elle baslat.'
    }
    Write-Host "AVD hazir: $serial" -ForegroundColor Green
} else {
    Write-Host "Calisan emulator: $serial" -ForegroundColor Green
}

Write-Host ''
Write-Host '=== Install sim package ===' -ForegroundColor Cyan
& $adb -s $serial install -r $apk
if ($LASTEXITCODE -ne 0) {
    Write-Host 'Eski sim paketi kaldiriliyor...' -ForegroundColor Yellow
    & $adb -s $serial uninstall $package | Out-Null
    & $adb -s $serial install $apk
    if ($LASTEXITCODE -ne 0) { throw 'APK kurulamadi.' }
}

& cmd /c "`"$adb`" -s $serial shell appops set $package SYSTEM_ALERT_WINDOW allow >nul 2>&1"
& cmd /c "`"$adb`" -s $serial shell pm grant $package android.permission.POST_NOTIFICATIONS >nul 2>&1"

Write-Host ''
Write-Host '=== Start ===' -ForegroundColor Cyan
& $adb -s $serial shell am force-stop $package | Out-Null
& $adb -s $serial shell am start-activity --windowingMode 1 -n $activity | Out-Null

Write-Host ''
Write-Host 'AVD testi hazir.' -ForegroundColor Green
Write-Host 'Not: sim paketinde sistem UID yok; sol alt kaydirma (geri) AVD de calismaz.'
Write-Host 'Cekmece, ayarlar, tus dinleme ve broadcast test edilebilir.'
Write-Host ''
Write-Host 'Ornek tus testi:' -ForegroundColor Cyan
Write-Host "  adb -s $serial shell am broadcast -a com.saic.keyevent.hardkey.report --ei android.intent.extra.hardkey.keycode 286 --ez android.intent.extra.hardkey.down true --ez android.intent.extra.hardkey.longpress true"
