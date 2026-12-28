@echo off
setlocal

set "BASH_EXE=C:\Program Files\Git\bin\bash.exe"

if not exist "%BASH_EXE%" (
    echo ERROR: Git Bash is required.
    echo Install Git for Windows.
    exit /b 1
)

"%BASH_EXE%" "%~dp0cloudbp.sh" %*
exit /b %ERRORLEVEL%