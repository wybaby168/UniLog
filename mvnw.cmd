@echo off
where mvn >nul 2>nul
if errorlevel 1 (
  echo Maven was not found on PATH.
  echo Install Maven 3.8.6+ from the company artifact repository or use the supplied CI toolchain.
  exit /b 127
)
mvn %*
