@echo off
REM Rebuilds the tripdb database from scratch (Windows + XAMPP).
REM Usage: double-click, or run  database\reset.bat  from the repo root.
REM If your root account has a password, add -p after -u root below.
cd /d "%~dp0"
set MYSQL=C:\xampp\mysql\bin\mysql.exe
if not exist "%MYSQL%" set MYSQL=mysql

for %%f in (schema.sql seed.sql security.sql) do (
  echo Running %%f ...
  "%MYSQL%" -u root < %%f || (echo FAILED on %%f & pause & exit /b 1)
)
echo Done: tripdb rebuilt with sample data and security setup.
pause
