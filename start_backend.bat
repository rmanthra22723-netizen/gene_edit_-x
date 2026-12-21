@echo off
cd /d "%~dp0"
echo Starting Helix common backend on http://localhost:8000 ...
py app.py
pause
