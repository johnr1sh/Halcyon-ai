@echo off
setlocal
set VERSION=9.6.0
set SHA256=bbaeb2fef8710818cf0e261201dab964c572f92b942812df0c3620d62a529a01
set DIST=gradle-%VERSION%-bin
set BASE=%USERPROFILE%\.gradle\wrapper\dists\%DIST%\halcyon
set GRADLE=%BASE%\gradle-%VERSION%\bin\gradle.bat
if not exist "%GRADLE%" (
  if not exist "%BASE%" mkdir "%BASE%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ErrorActionPreference='Stop'; $archive='%BASE%\%DIST%.zip'; Invoke-WebRequest 'https://services.gradle.org/distributions/%DIST%.zip' -OutFile $archive; $actual=(Get-FileHash -Algorithm SHA256 $archive).Hash.ToLower(); if ($actual -ne '%SHA256%') { Remove-Item $archive -Force; throw 'Gradle distribution checksum mismatch.' }; Expand-Archive -Force $archive '%BASE%'; Remove-Item $archive -Force"
  if errorlevel 1 exit /b 1
)
call "%GRADLE%" %*
