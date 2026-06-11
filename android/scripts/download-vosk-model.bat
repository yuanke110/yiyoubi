@echo off
REM Download Vosk Chinese small model for Yiyoubi App
REM Model URL: https://alphacephei.com/vosk/models/vosk-model-small-cn-0.22.zip

set MODEL_URL=https://alphacephei.com/vosk/models/vosk-model-small-cn-0.22.zip
set MODEL_ZIP=vosk-model-small-cn-0.22.zip
set ASSETS_DIR=%~dp0..\app\src\main\assets
set MODEL_DIR=%ASSETS_DIR%\vosk-model-small-cn-0.22

echo Downloading Vosk Chinese model (42MB)...
echo URL: %MODEL_URL%

if not exist "%ASSETS_DIR%" mkdir "%ASSETS_DIR%"

curl -L -o "%TEMP%\%MODEL_ZIP%" "%MODEL_URL%"
if %ERRORLEVEL% neq 0 (
    echo Download failed. Please manually download from:
    echo %MODEL_URL%
    echo and extract to: %MODEL_DIR%
    pause
    exit /b 1
)

echo Extracting model...
if exist "%MODEL_DIR%" rmdir /s /q "%MODEL_DIR%"

REM Use PowerShell to extract
powershell -Command "& { Add-Type -AssemblyName System.IO.Compression.FileSystem; [System.IO.Compression.ZipFile]::ExtractToDirectory('%TEMP%\%MODEL_ZIP%', '%ASSETS_DIR%') }"

if %ERRORLEVEL% equ 0 (
    echo Model downloaded and extracted to: %MODEL_DIR%
    del "%TEMP%\%MODEL_ZIP%"
) else (
    echo Extraction failed. Please manually extract %TEMP%\%MODEL_ZIP% to %ASSETS_DIR%
)

echo Done!
