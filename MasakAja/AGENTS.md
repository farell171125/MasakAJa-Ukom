# AGENTS.md

## What this repo is

Two apps that are now **connected through a JSON API**:

- `MasakAja_backend/masakaja-web` — Laravel 12: admin panel Blade di `/admin` dan REST API di `/api/v1` (MySQL + Sanctum).
- `MasakAja_frontend` — Android Kotlin (XML/ViewBinding) yang memakai Retrofit untuk membaca/menulis data ke API.

Kontrak API: `MasakAja_backend/masakaja-web/routes/api.php`; dokumentasi kontrak: `docs/API.md`. Rangkuman hasil integrasi: `docs/planning/INTEGRATION_STATUS.md`. Audit silang perubahan: `docs/planning/INTEGRATION_CROSSCHECK.md`.

## Source control traps

- The repo root and `MasakAja_frontend` are **not** git repositories.
- `MasakAja_backend/masakaja-web` is a detached-HEAD clone of `laravel/laravel` with the app code uncommitted. Never run `git clean`, `git reset --hard`, or `git checkout` there.
- Ignore `.kilo/`: it is a stale, prunable worktree containing a duplicate Laravel skeleton and its own `AGENTS.md`/`CLAUDE.md`.
- `.env` berisi kredensial lokal; jangan pernah mencetak isinya mentah.

## Backend — `MasakAja_backend/masakaja-web`

Run all commands from that directory.

### Requirements on this machine

- PHP 8.3 dengan ekstensi `pdo_mysql` (sudah aktif). `pdo_sqlite` **tidak** terpasang.
- MySQL 8 berjalan di `127.0.0.1:3306`, database `masakaja`, user `masakaja`.
- `APP_KEY` sudah terisi di `.env`.

### Setup / reset

```bash
composer install
php artisan key:generate          # hanya jika APP_KEY kosong
php artisan migrate:fresh --seed  # 4 kategori, 14 resep, admin + demo user
php artisan storage:link          # wajib untuk gambar produk & avatar
```

### Dev server

```bash
# dari root repo; memakai batas upload 8 MB / post 12 MB
bash scripts/serve.sh
```

Jika ingin menjalankan langsung dari folder backend:

```bash
PHP_INI_SCAN_DIR=":$(pwd)/../../scripts/php-conf" php artisan serve --host=0.0.0.0 --port=8000
```

Admin: `http://127.0.0.1:8000/admin/login`
API: `http://127.0.0.1:8000/api/v1`

Upload gambar resep/avatar maksimal **5 MB**. `scripts/serve.sh` menaikkan batas PHP menjadi 8 MB; `php artisan serve` polos tetap memakai batas default 2 MB, sehingga gambar >2 MB akan gagal.

Akun demo:

| Peran | Email | Password |
|---|---|---|
| Admin | `admin@masakaja.com` | `admin123` |
| User app | `demo@masakaja.com` | `demo123` |

### Tests

```bash
php artisan test
```

`phpunit.xml` **tidak** memakai SQLite lagi. Test memakai koneksi MySQL dari `.env` dengan `DatabaseTransactions`, jadi:

- database harus sudah dimigrasi sebelum test;
- setiap test di-rollback;
- jangan menambahkan `RefreshDatabase` tanpa memikirkan data dev.

Format: `php vendor/bin/pint`.

### Arsitektur backend

- `routes/web.php` — admin. Grup memakai `->name('admin.')`, sehingga route resource bernama `admin.recipes.*`, `admin.categories.*`, `admin.users.*`. Login/logout admin di luar middleware `auth`/`admin`; logout adalah POST.
- `routes/api.php` — `/api/v1` (auth Sanctum, konten publik, favorit).
- `app/Http/Controllers/Api/V1/*` — Auth, Recipe, Category, Favorite.
- `app/Http/Resources/*` — bentuk JSON (`UserResource`, `RecipeResource`, `CategoryResource`).
- `app/Http/Middleware/EnsureUserIsAdmin.php` — alias `admin`.
- `bootstrap/app.php` — `shouldRenderJsonWhen` untuk `api/*`; alias middleware `admin`.
- `AppServiceProvider` — redirect unauthenticated web ke `admin.login`.
- `app/Models/User.php` — `HasApiTokens`, `is_admin`, `avatar_url` accessor.
- `app/Models/Recipe.php` — cast JSON `ingredients`/`steps`, `image_url` accessor (`asset('storage/...')`).
- Admin CSS: `public/css/app.css` (tanpa build Vite). View admin memakai komponen `resources/views/components/admin/*`; interaksi ada di `public/js/admin.js`. Setelah mengubah Blade, jalankan `php artisan view:clear`.

### Catatan admin & API

- `/` redirect ke `/admin/login`.
- `users` tidak bisa mengubah `is_admin` lewat API; hanya admin panel.
- `view_count` bertambah setiap `GET /api/v1/recipes/{id}`.
- `PUT/POST /api/v1/me` mendukung upload avatar (`_method=PUT` untuk multipart).
- Gambar memakai `asset('storage/...')`, jangan `Storage::url()` karena `APP_URL=http://localhost`.

## Frontend — `MasakAja_frontend`

Run all commands from that directory.

### Build / test

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 bash gradlew assembleDebug
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 bash gradlew test
```

- JDK 21 di mesin ini hanya JRE (tidak ada `javac`), jadi **wajib** memakai JDK 17 untuk Gradle.
- `local.properties` sudah diarahkan ke `sdk.dir=/home/marcille/Android`.
- `gradlew` sudah executable; bisa juga `bash gradlew`.
- Tidak ada emulator/AVD terpasang; build & unit test lulus, tetapi E2E runtime belum dijalankan di mesin ini.

### Arsitektur Android

- `data/network/ApiService.kt` — endpoint Retrofit.
- `data/network/ApiClient.kt` — base URL dari `BuildConfig.API_BASE_URL`, OkHttp + logging.
- `data/network/AuthInterceptor.kt` — header `Accept: application/json` + `Authorization: Bearer`.
- `data/local/SessionManager.kt` — token & user di EncryptedSharedPreferences (fallback ke SharedPreferences bila perangkat tidak mendukung).
- `data/dto/*`, `data/mapper/*` — DTO API → model domain.
- `data/RecipeRepository.kt`, `data/UserRepository.kt` — fungsi `suspend` + `ApiResult`.
- `ui/*ViewModel.kt` — `UiState` (Loading/Success/Error/Empty) dan `viewModelScope`.
- UI tetap XML + ViewBinding; Compose tidak dipakai untuk layar baru.
- Glide memuat `imageUrl`/`avatarUrl` dari server.

### Base URL & jaringan

- Emulator: `http://10.0.2.2:8000/api/v1/` (default `BuildConfig.API_BASE_URL`).
- HP lewat USB: Linux `bash scripts/start-server-usb.sh` lalu `bash scripts/install-app-usb.sh`; Windows `scripts\windows\start-server-usb.bat` lalu `scripts\windows\install-app-usb.bat`. Skrip pemasangan membangun aplikasi dengan `-PAPI_BASE_URL=http://127.0.0.1:8000/api/v1/` dan `adb reverse tcp:8000 tcp:8000` menghubungkan HP ke server.
- Perangkat fisik via Wi-Fi: ubah `API_BASE_URL` ke IP LAN dan tambahkan IP itu ke `app/src/main/res/xml/network_security_config.xml`.
- Backend harus dijalankan dengan host `0.0.0.0` agar emulator/perangkat bisa mengakses.
- Panduan ramah pengguna: `docs/PANDUAN_MENJALANKAN_USB.md`.

## Verifikasi cepat

```bash
curl -s -H 'Accept: application/json' http://127.0.0.1:8000/api/v1/categories
curl -s -H 'Accept: application/json' http://127.0.0.1:8000/api/v1/recipes?per_page=2
curl -s -H 'Accept: application/json' -H 'Content-Type: application/json' \
  -d '{"email":"demo@masakaja.com","password":"demo123"}' \
  http://127.0.0.1:8000/api/v1/login
```

## Known limitations (demo)

- Lupa password dan halaman settings masih di luar scope.
- Token disimpan di EncryptedSharedPreferences (fallback ke SharedPreferences bila perlu), memakai `androidx.security:security-crypto:1.1.0-alpha06`.
- Load more daftar resep sudah berjalan; belum ada indikator footer khusus.
- `view_count` naik pada setiap GET detail.
- Belum ada emulator sehingga checklist E2E runtime belum dieksekusi di mesin ini.
