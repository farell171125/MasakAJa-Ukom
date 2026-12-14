# MasakAja

Aplikasi resep masakan: panel admin Laravel + REST API, dan aplikasi Android yang terhubung ke API tersebut.

## Struktur

| Folder | Isi |
|---|---|
| `MasakAja_backend/masakaja-web` | Laravel 12: admin `/admin` + API `/api/v1` (MySQL, Sanctum) |
| `MasakAja_frontend` | Android Kotlin (XML/ViewBinding, Retrofit, Glide) |
| `docs/planning` | Rencana integrasi, review, dan status implementasi |

## Quick start

### 1. Backend

Prasyarat: PHP 8.3 + `pdo_mysql`, Composer, MySQL 8.

```bash
cd MasakAja_backend/masakaja-web

composer install
# isi DB_CONNECTION=mysql, DB_DATABASE, DB_USERNAME, DB_PASSWORD di .env
php artisan key:generate
php artisan migrate:fresh --seed
php artisan storage:link

# jalankan server dari root repo (batas upload 8 MB)
cd ../..
bash scripts/serve.sh
```

- Admin: <http://127.0.0.1:8000/admin/login>
- API: <http://127.0.0.1:8000/api/v1>

| Peran | Email | Password |
|---|---|---|
| Admin | `admin@masakaja.com` | `admin123` |
| User app | `demo@masakaja.com` | `demo123` |

### 2. Android

Prasyarat: JDK 17 (JDK 21 di mesin ini hanya JRE), Android SDK.

```bash
cd MasakAja_frontend
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 bash gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

Emulator memakai `http://10.0.2.2:8000/api/v1/` (default). Untuk perangkat fisik, ubah `API_BASE_URL` dan tambahkan IP LAN ke `app/src/main/res/xml/network_security_config.xml`.

## API singkat

| Method | Endpoint | Keterangan |
|---|---|---|
| POST | `/api/v1/register` | Daftar + token |
| POST | `/api/v1/login` | Login + token |
| GET | `/api/v1/categories` | Kategori + jumlah resep |
| GET | `/api/v1/recipes` | List, filter `category`, `search`, `sort`, `per_page`, `page` |
| GET | `/api/v1/recipes/featured` | Resep unggulan |
| GET | `/api/v1/recipes/popular` | Resep populer |
| GET | `/api/v1/recipes/{id}` | Detail (+ `view_count`) |
| GET/POST/DELETE | `/api/v1/favorites` | Favorit user (auth) |
| GET/PUT/POST | `/api/v1/me` | Profil (auth, avatar via multipart) |
| POST | `/api/v1/logout` | Cabut token |

## Dokumentasi

- `docs/PANDUAN_MENJALANKAN_USB.md` — panduan Windows untuk menjalankan di HP lewat USB (bahasa sederhana)
- `docs/API.md` — dokumentasi kontrak API v1
- `AGENTS.md` — panduan teknis repo
- `docs/planning/INTEGRATION_PLAN.md` — rencana integrasi
- `docs/planning/INTEGRATION_PLAN_REVIEW.md` — review rencana
- `docs/planning/INTEGRATION_STATUS.md` — status implementasi & verifikasi
- `docs/planning/INTEGRATION_CROSSCHECK.md` — audit silang perubahan
- `docs/planning/ADMIN_UIUX_PLAN.md` — rencana, crosscheck, dan hasil eksekusi UI/UX admin
