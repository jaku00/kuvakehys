@echo off
setlocal
cd /d %~dp0
set ADB=%~dp0platform-tools\adb.exe
set LOG=%~dp0logs\03_asennus.txt
set PKG=fi.zukovits.kuvakehys
echo === %date% %time% === > "%LOG%"
%ADB% wait-for-device
echo Asennetaan Kuvakehys...
%ADB% install -r "%~dp0Kuvakehys.apk" >> "%LOG%" 2>&1
%ADB% shell pm grant %PKG% android.permission.CAMERA >> "%LOG%" 2>&1
%ADB% shell pm grant %PKG% android.permission.READ_EXTERNAL_STORAGE >> "%LOG%" 2>&1
%ADB% shell dumpsys deviceidle whitelist +%PKG% >> "%LOG%" 2>&1
echo --- device owner >> "%LOG%"
%ADB% shell dpm set-device-owner %PKG%/.AdminReceiver >> "%LOG%" 2>&1
echo --- asetukset >> "%LOG%"
%ADB% shell settings put system screen_off_timeout 60000 >> "%LOG%" 2>&1
%ADB% shell settings put global stay_on_while_plugged_in 0 >> "%LOG%" 2>&1
%ADB% shell mkdir -p /sdcard/Kuvakehys >> "%LOG%" 2>&1
%ADB% shell am start -n %PKG%/.SlideshowActivity >> "%LOG%" 2>&1
timeout /t 8 /nobreak >nul
echo --- tila >> "%LOG%"
%ADB% shell dumpsys activity services %PKG% >> "%LOG%" 2>&1
%ADB% shell dumpsys media.camera | findstr /i "client" >> "%LOG%" 2>&1
%ADB% logcat -d -s Kuvakehys:* AndroidRuntime:E >> "%LOG%" 2>&1
echo VALMIS >> "%LOG%"
echo.
echo Valmis! Kerro Claudelle.
pause
