#!/usr/bin/env bash
#
# Menjalankan server MasakAja dan menghubungkannya ke HP lewat kabel USB.
# Jalankan dari folder mana pun:
#   bash scripts/start-server-usb.sh
#
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

find_adb() {
    if [ -n "${ADB:-}" ] && [ -x "${ADB}" ]; then
        echo "${ADB}"
        return 0
    fi
    if command -v adb >/dev/null 2>&1; then
        command -v adb
        return 0
    fi
    if [ -n "${ANDROID_HOME:-}" ] && [ -x "${ANDROID_HOME}/platform-tools/adb" ]; then
        echo "${ANDROID_HOME}/platform-tools/adb"
        return 0
    fi
    if [ -x "${HOME}/Android/platform-tools/adb" ]; then
        echo "${HOME}/Android/platform-tools/adb"
        return 0
    fi
    if [ -x "${HOME}/Android/Sdk/platform-tools/adb" ]; then
        echo "${HOME}/Android/Sdk/platform-tools/adb"
        return 0
    fi
    if [ -x "${HOME}/Library/Android/sdk/platform-tools/adb" ]; then
        echo "${HOME}/Library/Android/sdk/platform-tools/adb"
        return 0
    fi
    return 1
}

if ! ADB_PATH="$(find_adb)"; then
    echo "❌ 'adb' tidak ditemukan."
    echo "   Pasang Android Platform Tools, atau jalankan dengan:"
    echo "   ADB=/path/ke/adb bash scripts/start-server-usb.sh"
    exit 1
fi

echo "== 1. Memeriksa HP yang tersambung =="
"${ADB_PATH}" devices

if ! "${ADB_PATH}" devices | awk 'NR > 1 && $2 == "device" { found = 1 } END { exit !found }'; then
    echo
    echo "❌ Belum ada HP yang siap dipakai."
    echo "   Pastikan:"
    echo "   - kabel USB sudah tersambung,"
    echo "   - 'USB debugging' aktif di HP,"
    echo "   - izin 'Allow USB debugging' sudah ditekan (centang Always allow)."
    exit 1
fi

echo
echo "== 2. Menghubungkan HP ke server lewat USB =="
"${ADB_PATH}" reverse tcp:8000 tcp:8000
echo "✅ HP sekarang bisa mengakses server di alamat 127.0.0.1:8000"

echo
echo "== 3. Menjalankan server =="
echo "   Biarkan terminal ini tetap terbuka selama memakai aplikasi."
echo "   Tekan Ctrl+C untuk menghentikan server."
echo

cd "${ROOT_DIR}/MasakAja_backend/masakaja-web"
export PHP_INI_SCAN_DIR=":${ROOT_DIR}/scripts/php-conf"
php artisan serve --host=0.0.0.0 --port=8000
