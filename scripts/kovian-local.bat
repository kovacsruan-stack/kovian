@echo off
setlocal
if "%KOVIAN_WORKSPACE_ROOT%"=="" set "KOVIAN_WORKSPACE_ROOT=D:\GitHub"
node "%~dp0kovian-local.mjs" %*
exit /b %ERRORLEVEL%
