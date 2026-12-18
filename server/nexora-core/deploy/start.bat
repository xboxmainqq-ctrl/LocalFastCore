@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"
if not exist server.jar (
  echo NEXORA: server.jar is missing. Upload the packaged server.jar beside this script.
  exit /b 1
)
if exist server.jar.sha256 (
  set "EXPECTED_SHA="
  for /f "tokens=1" %%H in (server.jar.sha256) do set "EXPECTED_SHA=%%H"
  powershell -NoProfile -Command "$actual=(Get-FileHash -Algorithm SHA256 'server.jar').Hash.ToLower(); if ($actual -ne '!EXPECTED_SHA!') { exit 1 }"
  if errorlevel 1 (
    echo NEXORA: server.jar checksum verification failed.
    exit /b 1
  )
)
java -version 2>&1 | findstr /R /C:"version \"1[7-9]\"" /C:"version \"2[1-9]\"" >nul
if errorlevel 1 (
  echo NEXORA requires Java 21 or newer. Install a 64-bit Java 21 runtime and add it to PATH.
  exit /b 1
)
java %JAVA_OPTS% -jar server.jar %*
