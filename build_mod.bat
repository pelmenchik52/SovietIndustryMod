@echo off
title Soviet Industry Mod Build

echo ========================================================
echo       BUILDING MOD: Soviet Industry (Forge 1.7.10)
echo ========================================================
echo.

where java >nul 2>nul
if %errorlevel% neq 0 goto NoJava

echo [OK] Java detected:
java -version
echo.

if not exist "gradle\wrapper\gradle-wrapper.jar" goto NoWrapper

echo [0/2] Checking Mojang caches and downloads...
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0PreDownload.ps1"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0Generate32x32Textures.ps1"
echo.

echo [1/2] Setting up Forge workspace...
call gradlew.bat setupDecompWorkspace
if %errorlevel% neq 0 goto BuildFail

echo.
echo [2/2] Building JAR with 3D Models...
call gradlew.bat build
if %errorlevel% neq 0 goto BuildFail

echo.
echo ========================================================
echo [SUCCESS] Mod build complete!
echo Output jar:
dir /b build\libs\SovietIndustry*.jar
echo.

:: Автоматичне копіювання в папку mods
set "JAR="
for /f "delims=" %%F in ('dir /b /o:d "build\libs\SovietIndustry-*.jar"') do set "JAR=%%F"
if not defined JAR (
    echo [ERROR] No jar found in build\libs
    goto Done
)
echo Using: %JAR%

if exist "%appdata%\.tlauncher\legacy\Minecraft\game\mods" (
    del /q "%appdata%\.tlauncher\legacy\Minecraft\game\mods\SovietIndustry*.jar" >nul 2>nul
    copy /y "build\libs\%JAR%" "%appdata%\.tlauncher\legacy\Minecraft\game\mods\" >nul
    echo [OK] Updated mod in: .tlauncher\...\mods\
)
if exist "%appdata%\.minecraft\mods" (
    del /q "%appdata%\.minecraft\mods\SovietIndustry*.jar" >nul 2>nul
    copy /y "build\libs\%JAR%" "%appdata%\.minecraft\mods\" >nul
    echo [OK] Updated mod in: .minecraft\mods\
)

:Done
echo ========================================================
pause
exit /b 0