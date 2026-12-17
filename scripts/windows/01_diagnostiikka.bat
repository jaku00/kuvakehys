@echo off
setlocal
cd /d %~dp0
set ADB=adb
if exist "%~dp0platform-tools\adb.exe" set ADB="%~dp0platform-tools\adb.exe"
set LOG=%~dp0logs\01_diag.txt
echo === %date% %time% === > "%LOG%"
where adb >> "%LOG%" 2>&1
%ADB% version >> "%LOG%" 2>&1
if errorlevel 1 (
  echo ADB EI LOYDY. >> "%LOG%"
  echo ADB:ta ei loytynyt. Kerro Claudelle.
  pause
  exit /b 1
)
%ADB% start-server >> "%LOG%" 2>&1
echo Hyvaksy tabletin naytolla "Salli USB-virheenkorjaus" jos kysytaan...
%ADB% wait-for-device
echo --- devices >> "%LOG%"
%ADB% devices -l >> "%LOG%" 2>&1
echo --- props >> "%LOG%"
%ADB% shell getprop ro.product.model >> "%LOG%" 2>&1
%ADB% shell getprop ro.build.version.release >> "%LOG%" 2>&1
%ADB% shell getprop ro.build.version.sdk >> "%LOG%" 2>&1
%ADB% shell getprop ro.build.display.id >> "%LOG%" 2>&1
%ADB% shell getprop ro.product.cpu.abi >> "%LOG%" 2>&1
%ADB% shell id >> "%LOG%" 2>&1
%ADB% shell which su >> "%LOG%" 2>&1
echo --- storage >> "%LOG%"
%ADB% shell df >> "%LOG%" 2>&1
%ADB% shell cat /proc/meminfo >> "%LOG%" 2>&1
echo --- accounts / users >> "%LOG%"
%ADB% shell pm list users >> "%LOG%" 2>&1
%ADB% shell dumpsys account ^| grep -i "Account {" >> "%LOG%" 2>&1
echo --- packages enabled >> "%LOG%"
%ADB% shell pm list packages -e >> "%LOG%" 2>&1
echo --- packages disabled >> "%LOG%"
%ADB% shell pm list packages -d >> "%LOG%" 2>&1
echo --- packages system >> "%LOG%"
%ADB% shell pm list packages -s >> "%LOG%" 2>&1
echo --- camera >> "%LOG%"
%ADB% shell dumpsys media.camera ^| head -n 60 >> "%LOG%" 2>&1
echo --- battery >> "%LOG%"
%ADB% shell dumpsys battery >> "%LOG%" 2>&1
echo --- pm help >> "%LOG%"
%ADB% shell pm 2>> "%LOG%" >> "%LOG%"
echo VALMIS >> "%LOG%"
echo.
echo Valmis! Kerro Claudelle.
pause
