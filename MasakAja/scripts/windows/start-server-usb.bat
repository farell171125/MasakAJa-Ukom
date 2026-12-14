@echo off
setlocal
set "ADB=adb"

where adb >nul 2>nul
if not errorlevel 1 goto :adb_ok

if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" (
    set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
    goto :adb_ok
)

echo [ERROR] adb tidak ditemukan.
echo Pasang Android SDK Platform-Tools, lalu tambahkan folder platform-tools ke PATH.
echo Biasanya ada di: %LOCALAPPDATA%\Android\Sdk\platform-tools
pause
exit /b 1

:adb_ok
echo == 1. Memeriksa HP ==
"%ADB%" devices
echo.
echo == 2. Menghubungkan HP ke server ==
"%ADB%" reverse tcp:8000 tcp:8000
if errorlevel 1 (
    echo.
    echo [ERROR] Gagal menghubungkan HP.
    echo Pastikan USB debugging aktif dan HP sudah menekan "Izinkan".
    pause
    exit /b 1
)
echo OK: HP bisa mengakses server di 127.0.0.1:8000
echo.
echo == 3. Menjalankan server ==
call "%~dp0serve.bat"
