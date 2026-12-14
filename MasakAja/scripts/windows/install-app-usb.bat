@echo off
setlocal
set "ROOT=%~dp0..\.."
cd /d "%ROOT%\MasakAja_frontend"

if not exist gradlew.bat (
    echo [ERROR] gradlew.bat tidak ditemukan.
    echo Pastikan folder project lengkap.
    pause
    exit /b 1
)

echo Memasang aplikasi ke HP...
echo.

call gradlew.bat installDebug -PAPI_BASE_URL=http://127.0.0.1:8000/api/v1/

if errorlevel 1 (
    echo.
    echo [ERROR] Pemasangan gagal.
    echo - Pastikan JAVA_HOME menunjuk ke JDK 17.
    echo - Pastikan HP terdeteksi dengan perintah: adb devices
    pause
    exit /b 1
)

echo.
echo Aplikasi sudah terpasang di HP.
pause
