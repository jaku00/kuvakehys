@echo off
setlocal
cd /d %~dp0
set ADB=%~dp0platform-tools\adb.exe
set LOG=%~dp0logs\04_paivitys.txt
set PKG=fi.zukovits.kuvakehys
echo === %date% %time% === > "%LOG%"
%ADB% wait-for-device
%ADB% install -r "%~dp0Kuvakehys.apk" >> "%LOG%" 2>&1
%ADB% shell pm grant %PKG% android.permission.CAMERA >> "%LOG%" 2>&1
%ADB% shell pm grant %PKG% android.permission.READ_EXTERNAL_STORAGE >> "%LOG%" 2>&1
%ADB% logcat -c
%ADB% shell am start -n %PKG%/.SlideshowActivity >> "%LOG%" 2>&1
echo --- wifi >> "%LOG%"
%ADB% shell dumpsys wifi | findstr /i /c:"mNetworkInfo" /c:"Wi-Fi is" >> "%LOG%" 2>&1
echo Odotetaan 30 s...
timeout /t 30 /nobreak >nul
echo --- loki >> "%LOG%"
%ADB% logcat -d -s Kuvakehys:* AndroidRuntime:E >> "%LOG%" 2>&1
%ADB% shell screencap -p /sdcard/naytto.png
%ADB% pull /sdcard/naytto.png "%~dp0logs\naytto.png"
echo VALMIS >> "%LOG%"
echo.
echo Valmis! Kerro Claudelle.
pause
