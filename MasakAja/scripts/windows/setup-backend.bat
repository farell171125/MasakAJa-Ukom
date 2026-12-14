@echo off
setlocal
set "ROOT=%~dp0..\.."
cd /d "%ROOT%\MasakAja_backend\masakaja-web"

if not exist .env (
    copy .env.example .env >nul
    echo File .env dibuat.
    echo Isi DB_DATABASE=masakaja, DB_USERNAME=root, DB_PASSWORD sesuai MySQL Anda.
    notepad .env
    pause
)

call composer install
if errorlevel 1 goto :error

php artisan key:generate

echo.
echo PERINGATAN: perintah berikut akan menghapus data lama dan membuat data contoh baru.
pause

php artisan migrate:fresh --seed
if errorlevel 1 goto :error

php artisan storage:link

echo.
echo Setup backend selesai.
echo Jalankan: scripts\windows\start-server-usb.bat
pause
exit /b 0

:error
echo.
echo [ERROR] Setup gagal. Periksa pesan di atas.
pause
exit /b 1
