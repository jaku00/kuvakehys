@echo off
setlocal
cd /d %~dp0
set ADB=%~dp0platform-tools\adb.exe
set LOG=%~dp0logs\06_testi.txt
set PKG=fi.zukovits.kuvakehys
echo === %date% %time% === > "%LOG%"
%ADB% wait-for-device
echo Asennetaan uusi versio...
%ADB% install -r "%~dp0Kuvakehys.apk" >> "%LOG%" 2>&1
%ADB% shell pm grant %PKG% android.permission.CAMERA >> "%LOG%" 2>&1
%ADB% shell pm grant %PKG% android.permission.READ_EXTERNAL_STORAGE >> "%LOG%" 2>&1
%ADB% logcat -c
%ADB% shell input keyevent KEYCODE_WAKEUP
%ADB% shell am start -n %PKG%/.SlideshowActivity >> "%LOG%" 2>&1
echo Odotetaan 60 s, etta metatiedot ja saa ehtivat latautua...
timeout /t 60 /nobreak >nul
%ADB% shell screencap -p /sdcard/t1.png
%ADB% shell am start -n %PKG%/.SettingsActivity >> "%LOG%" 2>&1
timeout /t 4 /nobreak >nul
%ADB% shell screencap -p /sdcard/t2.png
%ADB% shell input tap 300 456
timeout /t 2 /nobreak >nul
%ADB% shell screencap -p /sdcard/t3.png
%ADB% shell input tap 300 558
timeout /t 3 /nobreak >nul
%ADB% shell screencap -p /sdcard/t4.png
%ADB% shell input tap 300 762
timeout /t 2 /nobreak >nul
%ADB% shell screencap -p /sdcard/t5.png
%ADB% shell am start -n %PKG%/.SlideshowActivity >> "%LOG%" 2>&1
for %%N in (1 2 3 4 5) do %ADB% pull /sdcard/t%%N.png "%~dp0logs\t%%N.png" >> "%LOG%" 2>&1
echo --- loki >> "%LOG%"
%ADB% logcat -d -s Kuvakehys:* AndroidRuntime:E >> "%LOG%" 2>&1
echo VALMIS >> "%LOG%"
echo.
echo Valmis! Kerro Claudelle.
pause
