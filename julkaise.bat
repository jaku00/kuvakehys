@echo off
setlocal EnableDelayedExpansion
chcp 65001 >nul
cd /d %~dp0
where git >nul 2>&1 || (echo Git puuttuu. Asenna: winget install --id Git.Git -e & pause & exit /b 1)

echo.
echo === Kuvakehys: tallenna ja julkaise GitHubiin ===
echo.
rem Tekijatiedot tahan repoon, jos niita ei ole asetettu
git config user.name >nul 2>&1 || (set /p GN=Nimesi gitiin: & git config user.name "!GN!")
git config user.email >nul 2>&1 || (set /p GE=Sahkoposti gitiin, esim. kayttaja@users.noreply.github.com: & git config user.email "!GE!")
git pull --rebase --autostash -q
echo Muutokset:
git status --short
git status --porcelain > "%TEMP%\kk_status.txt"
for %%A in ("%TEMP%\kk_status.txt") do set SIZE=%%~zA
if "!SIZE!"=="0" (
  echo   ^(ei muutoksia^)
  echo.
  pause
  exit /b 0
)

rem Varmistus: avainta tai henkilokohtaisia asetuksia ei saa julkaista
git status --porcelain --ignored=no | findstr /i "keystore local.properties .jks" >nul
if not errorlevel 1 (
  echo.
  echo VAROITUS: muutoksissa on allekirjoitusavain tai local.properties. Keskeytetaan.
  pause
  exit /b 1
)

echo.
set /p MSG=Kuvaus muutoksesta (Enter = "Paivitys"): 
if "!MSG!"=="" set MSG=Paivitys
git add -A
git commit -q -m "!MSG!"
if errorlevel 1 (echo Commit epaonnistui. & pause & exit /b 1)
git push -q
if errorlevel 1 (echo Push epaonnistui. & pause & exit /b 1)
echo.
for /f %%H in ('git rev-parse --short HEAD') do echo Julkaistu: %%H  "!MSG!"
for /f "delims=" %%U in ('git remote get-url origin') do echo %%U
echo.
pause
