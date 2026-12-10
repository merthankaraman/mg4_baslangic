@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
if not exist "%JAVA_HOME%\bin\java.exe" echo JBR bulunamadi, mevcut JAVA_HOME kullanilacak.

set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not exist "%ADB%" set "ADB=adb"

echo.
echo === MG4 Baslangic: car build ===
call gradlew.bat assembleCarDebug
if errorlevel 1 goto :fail

set "APK=app\build\outputs\apk\car\debug\app-car-debug.apk"
if not exist "%APK%" goto :noapk

echo.
echo === ADB device check ===
"%ADB%" devices

set "SERIAL="
set "EMULATOR="
for /f "skip=1 tokens=1,2" %%a in ('"%ADB%" devices') do (
    if "%%b"=="device" (
        set "CUR=%%a"
        if "!CUR:~0,9!"=="emulator-" (
            set "EMULATOR=!CUR!"
        ) else (
            if not defined SERIAL set "SERIAL=!CUR!"
        )
    )
)

if not defined SERIAL (
    echo.
    echo HATA: Arac bulunamadi.
    if defined EMULATOR echo Sadece emulator bagli: !EMULATOR!
    echo Bu script ARAC icindir. AVD testi icin test_avd.bat kullan.
    echo MG4 USB ile bagli mi? "adb devices" ciktisinda "device" gorunmeli.
    goto :fail
)
echo Arac: !SERIAL!

echo.
echo === Install (platform signed, android.uid.system) ===
"%ADB%" -s "!SERIAL!" install -r "%APK%"
if errorlevel 1 (
    echo Signature/UID mismatch. Old package is being removed...
    "%ADB%" -s "!SERIAL!" uninstall com.mg4.baslangic
    "%ADB%" -s "!SERIAL!" install "%APK%"
    if errorlevel 1 goto :fail
)

echo.
echo === Permissions ===
"%ADB%" -s "!SERIAL!" shell appops set com.mg4.baslangic SYSTEM_ALERT_WINDOW allow >nul 2>&1
"%ADB%" -s "!SERIAL!" shell pm grant com.mg4.baslangic android.permission.POST_NOTIFICATIONS >nul 2>&1

echo.
echo === Start ===
"%ADB%" -s "!SERIAL!" shell am start -n com.mg4.baslangic/.MainActivity

echo.
echo Tamamlandi. Varsayilan launcher degistirilmedi.
goto :eof

:noapk
echo APK bulunamadi: %APK%
goto :fail

:fail
echo.
echo ISLEM BASARISIZ.
exit /b 1
