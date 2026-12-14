# Status Implementasi Integrasi MasakAja

- **Tanggal:** 29 November 2026
- **Lingkup:** backend Laravel + API v1 + panel admin + Android
- **Database:** MySQL 8 (`masakaja`), user `masakaja`
- **Status:** backend selesai & teruji; Android selesai secara kode dan **build sukses**; E2E runtime belum dijalankan karena tidak ada emulator/AVD di mesin ini.

---

## 1. Yang sudah dikerjakan

### 1.1 Database & model

- `users`: `is_admin`, `avatar_path`; `User` memakai `HasApiTokens`.
- `categories`: `slug` unik.
- `recipes`: `cooking_time`, `servings`, `difficulty`, JSON `ingredients`/`steps`, `image_path`, `is_featured`, `view_count`; cast & accessor `image_url`.
- `favorites`: unik `(user_id, recipe_id)`, cascade delete.
- `personal_access_tokens` (Sanctum).
- Factory `CategoryFactory`, `RecipeFactory`.
- Seeder: 4 kategori, 14 resep, 5 unggulan, admin + demo user, gambar produk unik per resep (disalin dari aset Android ke `storage/app/public/products`).
- Migrasi memakai strategi **rewrite + migrate:fresh** karena database hanya berisi data seed (0 resep sebelum integrasi).

### 1.2 API `/api/v1`

Dokumentasi kontrak lengkap: `docs/API.md`.

- `POST /register`, `POST /login` (rate limit 10/menit).
- `GET /categories`.
- `GET /recipes` — filter `category` (ID atau slug), `search`, `sort=latest|popular`, `per_page` (maks 50), `page`.
- `GET /recipes/featured`, `GET /recipes/popular`, `GET /recipes/{id}` (`whereNumber`, menaikkan `view_count`).
- `POST /logout`, `GET /me`, `PUT|POST /me` (update profil + avatar multipart via `_method=PUT`).
- `GET /favorites`, `POST /favorites/{id}` (idempoten), `DELETE /favorites/{id}`.
- `is_favorite` dihitung untuk token yang valid; guest mendapat `false`.
- Error `/api/*` selalu JSON (`shouldRenderJsonWhen`), termasuk 401/404/422.

### 1.3 Panel admin

- Login nyata (`Auth::attempt` + `is_admin`), session regenerate, logout POST.
- Middleware `EnsureUserIsAdmin` (alias `admin`).
- Nama route diperbaiki menjadi `admin.*` (sebelumnya panel 500 karena `route('admin.recipes.index')` tidak terdaftar).
- Resource `show` dihapus untuk recipes/categories/users (method-nya memang tidak ada).
- CRUD resep: waktu, porsi, difficulty, unggulan, bahan/langkah per baris, gambar.
- CRUD kategori dengan slug otomatis + larangan hapus jika masih dipakai.
- CRUD user dari database: pencarian, edit, hapus, proteksi admin terakhir/akun sendiri.
- Dashboard memakai hitungan nyata + daftar resep terbaru/terpopuler.
- CSS admin dilayani dari `public/css/app.css` (tanpa build Vite).
- `/` redirect ke `/admin/login`.

### 1.4 Android

- Izin `INTERNET`, `networkSecurityConfig` untuk `10.0.2.2`/`localhost`.
- `buildConfigField` `API_BASE_URL` (default emulator).
- Retrofit + Gson + OkHttp logging + coroutines.
- `AuthInterceptor` mengirim `Accept: application/json` dan `Authorization: Bearer`.
- `SessionManager` menyimpan token/nama/email/avatar di EncryptedSharedPreferences (fallback ke SharedPreferences).
- DTO, mapper, repository `suspend`, `ApiResult`.
- ViewModel + `UiState` untuk Home, Recipe List, Detail, Favorite, Profile, Auth.
- Glide memuat `image_url`/`avatar_url`; placeholder jika null.
- Kategori dari API, ikon dipetakan dari `slug`; judul daftar memakai nama kategori.
- Daftar resep mendukung **load more** (halaman berikutnya saat digulir ke bawah).
- Loading/error/retry di Home, List, Detail, Favorite, Profile.
- Logout memanggil API + menghapus token; 401 menghapus sesi dan mengarahkan ke login lewat event global (`AuthEvents`) di `MainActivity`.
- Splash memvalidasi token lewat `/me`.
- Edit profil (nama/email) dan ganti avatar lewat pemilih gambar.
- Perbaikan environment: `local.properties` Linux, `gradlew` executable.

---

## 2. Bukti verifikasi

### Backend

```text
php artisan test
Tests: 38 passed (135 assertions)
```

Mencakup: register/login/me/logout, validasi 422, larangan `is_admin` dari register, update profil, penggantian avatar, daftar/detail resep, filter kategori, pencarian, unggulan, kenaikan view_count, favorit idempoten, 401, akses admin (guest, non-admin, admin, nama route), serta CRUD admin (resep, kategori, proteksi admin terakhir/akun sendiri, slug unik).

Verifikasi curl:

- `GET /api/v1/categories` → 4 kategori + `recipes_count`.
- `GET /api/v1/recipes?per_page=2` → data + meta pagination, `image_url` memakai host request.
- `POST /api/v1/login` → token.
- `GET /api/v1/me` tanpa token → 401 JSON.
- Login salah → 422 JSON `errors.email`.
- Favorit: tambah dua kali tetap satu baris; list & hapus benar.
- `GET /api/v1/recipes/1` dua kali → `view_count` 151 → 152.
- Upload avatar multipart → file tersimpan dan `avatar_url` terisi.
- Admin: login `admin@masakaja.com` → 302 dashboard; dashboard/recipes/categories/users → 200; non-admin ditolak; hapus kategori berisi resep ditolak.
- Admin create resep via POST → bahan/langkah terpecah menjadi array JSON.

### Android

```text
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 bash gradlew assembleDebug
BUILD SUCCESSFUL

JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 bash gradlew test
BUILD SUCCESSFUL
```

APK: `MasakAja_frontend/app/build/outputs/apk/debug/app-debug.apk` (21 MB).

Catatan: JDK 21 di mesin ini hanya JRE (tanpa `javac`), sehingga build wajib memakai JDK 17.

---

## 3. Cara menjalankan

### Backend

```bash
cd MasakAja_backend/masakaja-web
php artisan migrate:fresh --seed
php artisan storage:link

# dari root repo, agar batas upload 8 MB
cd ../..
bash scripts/serve.sh
```

### Android

1. Jalankan emulator (atau sambungkan perangkat).
2. Build/install:
   ```bash
   cd MasakAja_frontend
   JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 bash gradlew installDebug
   ```
3. Login dengan `demo@masakaja.com` / `demo123` atau daftar akun baru.

Untuk perangkat fisik, panduan lengkap ada di `docs/PANDUAN_MENJALANKAN_USB.md` (USB) atau ubah `API_BASE_URL` ke `http://<IP-LAN>:8000/api/v1/` dan tambahkan IP tersebut ke `network_security_config.xml` (Wi-Fi).

---

## 4. Status UI/UX Panel Admin

Migrasi UI admin ke komponen/CSS baru selesai pada 29 November 2026. Regresi dari refactor setengah jalan (login/tabel/tombol/form tanpa gaya) sudah dihapus.

| Area | Status |
|---|---|
| Login | Kartu auth, per-field error, toggle password, autocomplete |
| Dashboard | Kartu statistik berlink, quick action, tabel dalam kartu, empty state |
| Daftar resep | Filter kategori/kesulitan/unggulan/sort/per-page, chip, badge, thumbnail, dialog hapus, pagination |
| Form resep | 6 section, repeater bahan/langkah, preview gambar, batas upload dinamis, sticky bar, guard |
| Kategori | Search, link jumlah resep, proteksi hapus, dialog, pagination |
| Form kategori | Slug otomatis, warning perubahan slug |
| User | Search, badge status, tanggal relatif, dialog hapus, pagination |
| Form user | Self-demote dinonaktifkan, toggle password, autocomplete |
| Responsif | 375px tanpa scroll horizontal; tabel memakai `.table-wrap` |
| Aksesibilitas | Satu `h1`, label pencarian, `scope="col"`, `aria-current`, fokus terlihat, dialog dengan fokus awal Batal |

Verifikasi: `php artisan test` **42 passed (149 assertions)**, `pint` lulus, seluruh halaman admin **200**, audit geometri 375px tanpa overflow.

Sisa opsional: toast stack, halaman error admin, skeleton, thumbnail generation, dark mode. Detail di `docs/planning/ADMIN_UIUX_PLAN.md` §18.

---

## 5. Batasan yang masih ada

1. **Belum ada emulator/AVD**, jadi checklist E2E runtime (§14 plan) belum dijalankan. Yang sudah diverifikasi: kompilasi, unit test, dan seluruh endpoint via curl.
2. Token disimpan di EncryptedSharedPreferences; fallback ke SharedPreferences hanya bila perangkat tidak mendukung.
3. Pagination API + **load more** di daftar resep sudah berjalan; belum ada indikator footer khusus saat memuat halaman berikutnya.
4. `view_count` bertambah pada setiap GET detail; belum di-throttle.
5. Lupa password dan halaman settings tetap di luar scope.
6. Test backend memakai database dev dengan transaksi; idealnya ada database `masakaja_test` terpisah (butuh grant tambahan dari admin MySQL).
7. Menjalankan ulang `db:seed` akan mengembalikan data resep/user seed ke nilai awal (memakai `updateOrCreate`).
8. Dengan `APP_DEBUG=true`, respons 404 API menyertakan detail exception. Set `APP_DEBUG=false` untuk produksi.

Rincian audit dan perbaikan ada di `docs/planning/INTEGRATION_CROSSCHECK.md`.

---

## 6. Langkah berikutnya yang disarankan

1. Jalankan emulator dan eksekusi checklist E2E §14.
2. Tambahkan UI "load more" untuk pagination.
3. Tambahkan `masakaja_test` + grant, lalu ubah base test ke database itu.
4. Tambahkan indikator footer saat load more dan tombol "Lihat Semua" yang benar-benar memfilter unggulan/populer.
5. Tambahkan throttle `view_count` per pengguna/IP.
