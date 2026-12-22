@echo off
cd /d "%~dp0"
echo Starting Helix Web App (connected to Supabase: https://qgclpcrjcwzdircjubev.supabase.co) ...
start "Helix Web Server" /D "%~dp0web" cmd /k "py -m http.server 8000"
timeout /t 2 /nobreak >nul
start "" "http://localhost:8000"
echo.
echo Web App: http://localhost:8000
echo Supabase Project: https://qgclpcrjcwzdircjubev.supabase.co
echo SQL Setup Script: supabase\schema.sql
echo Note: Optional legacy Flask/SQLite backend remains in backend\app.py
