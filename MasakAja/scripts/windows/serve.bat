@echo off
setlocal
set "ROOT=%~dp0..\.."
set "BACKEND=%ROOT%\MasakAja_backend\masakaja-web"

if not exist "%BACKEND%\public\index.php" (
    echo [ERROR] Folder backend tidak ditemukan:
    echo %BACKEND%
    pause
    exit /b 1
)

cd /d "%BACKEND%\public"

echo.
echo  Server : http://127.0.0.1:8000
echo  Admin  : http://127.0.0.1:8000/admin/login
echo  Upload : maksimal 8 MB
echo  Tekan Ctrl+C untuk berhenti.
echo.

php -d upload_max_filesize=8M -d post_max_size=12M -S 0.0.0.0:8000 "..\vendor\laravel\framework\src\Illuminate\Foundation\resources\server.php"

if errorlevel 1 pause
