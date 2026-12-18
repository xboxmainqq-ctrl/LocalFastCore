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
for /f "tokens=3" %%V in ('java -version 2^>^&1 ^| findstr /i "version"') do set "JAVA_VERSION=%%~V"
for /f "tokens=1 delims=." %%M in ("!JAVA_VERSION!") do set "JAVA_MAJOR=%%M"
if not defined JAVA_MAJOR (
  echo NEXORA could not determine the Java version. Install Java 21 or newer.
  exit /b 1
)
if !JAVA_MAJOR! LSS 21 (
  echo NEXORA requires Java 21 or newer; detected Java !JAVA_MAJOR!.
  exit /b 1
)
java %JAVA_OPTS% -jar server.jar %*
