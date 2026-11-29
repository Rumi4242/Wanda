@echo off
chcp 65001 >nul
title Crimson Hex bauen
cd /d "%~dp0"
echo ============================================
echo   Crimson Hex wird gebaut ...
echo   (beim ersten Mal dauert das ein paar Minuten)
echo ============================================
where java >nul 2>nul
if errorlevel 1 (
  echo.
  echo Java wurde nicht gefunden. Bitte Java 21 installieren: https://adoptium.net
  pause
  exit /b 1
)
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo Fehler beim Bauen. Den roten Text oben bitte als Issue auf GitHub melden.
  pause
  exit /b 1
)
copy /y "build\libs\crimson-hex-1.0.0.jar" "%~dp0crimson-hex-1.0.0.jar" >nul
echo.
echo Fertig! Die Mod liegt jetzt hier im Ordner: crimson-hex-1.0.0.jar
echo Kopier sie zusammen mit der Fabric API in deinen mods-Ordner.
explorer /select,"%~dp0crimson-hex-1.0.0.jar"
pause
