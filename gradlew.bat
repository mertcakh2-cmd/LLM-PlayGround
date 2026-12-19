
@echo off
setlocal

set "GRADLE_VERSION=8.13"
set "GRADLE_HOME=%USERPROFILE%\.gradle\manual-gradle-%GRADLE_VERSION%"
set "GRADLE_BIN=%GRADLE_HOME%\gradle-%GRADLE_VERSION%\bin\gradle.bat"
set "GRADLE_ZIP=%TEMP%\gradle-%GRADLE_VERSION%-bin.zip"

where java >nul 2>nul
if errorlevel 1 (
    echo ERROR: Java is not installed.
    exit /b 1
)

if not exist "%GRADLE_BIN%" (
    echo Downloading Gradle %GRADLE_VERSION%...

    if not exist "%GRADLE_HOME%" mkdir "%GRADLE_HOME%"

    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
      "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%GRADLE_ZIP%'"

    if errorlevel 1 exit /b 1

    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
      "Expand-Archive -Path '%GRADLE_ZIP%' -DestinationPath '%GRADLE_HOME%' -Force"

    if errorlevel 1 exit /b 1

    del "%GRADLE_ZIP%"
)

call "%GRADLE_BIN%" %*
exit /b %ERRORLEVEL%
