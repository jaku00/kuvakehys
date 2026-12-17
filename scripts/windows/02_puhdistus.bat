@echo off
setlocal EnableDelayedExpansion
cd /d %~dp0
set ADB=%~dp0platform-tools\adb.exe
set LOG=%~dp0logs\02_puhdistus.txt
echo === %date% %time% === > "%LOG%"
%ADB% wait-for-device
echo --- tilit >> "%LOG%"
%ADB% shell dumpsys account > "%~dp0logs\02_accounts.txt" 2>&1
echo Poistetaan sovelluksia, kestaa pari minuuttia...
for /f "usebackq delims=" %%P in ("%~dp0poistettavat.txt") do (
  set "R="
  for /f "delims=" %%O in ('%ADB% shell pm uninstall -k --user 0 %%P 2^>^&1') do set "R=%%O"
  echo %%P : !R! >> "%LOG%"
  echo %%P : !R!
)
echo --- asetukset >> "%LOG%"
%ADB% shell settings put global window_animation_scale 0 >> "%LOG%" 2>&1
%ADB% shell settings put global transition_animation_scale 0 >> "%LOG%" 2>&1
%ADB% shell settings put global animator_duration_scale 1 >> "%LOG%" 2>&1
%ADB% shell settings put global wifi_sleep_policy 2 >> "%LOG%" 2>&1
%ADB% shell settings put secure screensaver_enabled 0 >> "%LOG%" 2>&1
%ADB% shell settings put secure screensaver_activate_on_sleep 0 >> "%LOG%" 2>&1
%ADB% shell settings put secure screensaver_activate_on_dock 0 >> "%LOG%" 2>&1
%ADB% shell settings put global package_verifier_enable 0 >> "%LOG%" 2>&1
%ADB% shell settings put system screen_brightness_mode 1 >> "%LOG%" 2>&1
echo --- jaljella olevat >> "%LOG%"
%ADB% shell pm list packages -e >> "%LOG%" 2>&1
echo Kaynnistetaan tabletti uudelleen...
%ADB% reboot
%ADB% wait-for-device
echo uudelleenkaynnistys OK >> "%LOG%"
echo VALMIS >> "%LOG%"
echo.
echo Valmis! Kerro Claudelle miten tabletti kaynnistyi.
pause
