@echo off
cd /d %~dp0
set ADB=%~dp0platform-tools\adb.exe
%ADB% shell screencap -p /sdcard/naytto.png
%ADB% pull /sdcard/naytto.png "%~dp0logs\naytto.png"
%ADB% logcat -d -s Kuvakehys:* AndroidRuntime:E > "%~dp0logs\05_loki.txt" 2>&1
echo Valmis!
pause
