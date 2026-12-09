@echo off
setlocal
cd /d "%~dp0.."
node scripts\kovi-local.mjs %*
if errorlevel 1 exit /b %errorlevel%
