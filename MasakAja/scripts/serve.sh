#!/usr/bin/env bash
#
# Menjalankan server MasakAja dengan batas upload yang memadai.
#   bash scripts/serve.sh
#
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "${ROOT_DIR}/MasakAja_backend/masakaja-web"

echo "Server: http://127.0.0.1:8000"
echo "Admin : http://127.0.0.1:8000/admin/login"
echo "Batas upload: 8 MB (post_max_size 12 MB)"
echo "Tekan Ctrl+C untuk berhenti."
echo

export PHP_INI_SCAN_DIR=":${ROOT_DIR}/scripts/php-conf"

exec php artisan serve --host=0.0.0.0 --port=8000
