@echo off
cd /d "%~dp0"
if not exist node_modules (
  echo Installiere Abhaengigkeiten ...
  call npm install || (echo npm install fehlgeschlagen & pause & exit /b 1)
)
call npm start
