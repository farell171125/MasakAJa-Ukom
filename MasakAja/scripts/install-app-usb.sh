#!/usr/bin/env bash
#
# Membangun dan memasang aplikasi MasakAja ke HP yang tersambung lewat USB.
# Jalankan dari folder mana pun:
#   bash scripts/install-app-usb.sh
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
    exit 1
fi

echo "== 1. Memeriksa HP yang tersambung =="
"${ADB_PATH}" devices

if ! "${ADB_PATH}" devices | awk 'NR > 1 && $2 == "device" { found = 1 } END { exit !found }'; then
    echo
    echo "❌ Belum ada HP yang siap dipakai."
    echo "   Aktifkan USB debugging dan izinkan komputer ini di HP."
    exit 1
fi

echo
echo "== 2. Membangun aplikasi untuk HP (USB) =="
cd "${ROOT_DIR}/MasakAja_frontend"

# Mesin ini punya JDK 17 lengkap; JDK 21 hanya JRE.
if [ -z "${JAVA_HOME:-}" ] && [ -d "/usr/lib/jvm/java-17-openjdk-amd64" ]; then
    export JAVA_HOME="/usr/lib/jvm/java-17-openjdk-amd64"
fi

bash gradlew installDebug -PAPI_BASE_URL=http://127.0.0.1:8000/api/v1/

echo
echo "✅ Aplikasi sudah terpasang di HP."
echo "   Buka aplikasi 'MasakAja', lalu login dengan:"
echo "   Email    : demo@masakaja.com"
echo "   Password : demo123"
