# Crosscheck Perubahan Integrasi MasakAja

- **Tanggal:** 29 November 2026
- **Metode:** pembacaan ulang seluruh file yang berubah, uji endpoint via curl, uji CRUD admin via sesi + CSRF, uji lifecycle file gambar/avatar, uji idempotensi seeder, pembacaan log, serta build & unit test Android.
- **Kesimpulan:** seluruh alur utama lolos. Audit menemukan **2 bug nyata** dan **1 gap requirement**; semuanya sudah diperbaiki dan diverifikasi ulang.

---

## 1. Cakupan Pemeriksaan

| Area | Yang diperiksa |
|---|---|
| Skema & model | migrasi, cast JSON, fillable, relasi, accessor, route model binding |
| API | auth, validasi, filter, pagination, favorit, profil, avatar, error JSON |
| Admin | login/logout, middleware, nama route, CRUD, proteksi admin, upload gambar, CSS |
| File | gambar produk, avatar, penghapusan file lama, URL gambar |
| Seeder | jumlah data, idempotensi, duplikasi, gambar unik |
| Keamanan | `is_admin` tidak bisa diinjeksi, route admin terlindungi, 401/403/422 |
| Android | kompilasi, unit test, alur state, 401 redirect, sesi token |
| Dokumentasi | kesesuaian README/AGENTS/status dengan kondisi nyata |

---

## 2. Temuan dan Perbaikan

### F1 — Gambar seed dipakai bersama → menghapus satu resep merusak resep lain (High)

**Masalah:** seeder awal memakai satu file gambar per kategori (`products/traditional.png`) untuk beberapa resep. `RecipeController@destroy` menghapus `image_path`, sehingga menghapus satu resep ikut menghapus gambar resep lain di kategori yang sama.

**Perbaikan:**
- Seeder sekarang membuat **satu file unik per resep**: `products/{slug-nama}-{hash}.{ext}`.
- `update()` menyimpan gambar baru lebih dulu, update DB, lalu menghapus file lama.
- `destroy()` menghapus baris DB lebih dulu, baru file.

**Verifikasi:** 14 resep → 14 file unik. Uji resep scratch: file 14 → 15 (create) → 15 (update, file lama terhapus) → 14 (delete), dan gambar resep lain tetap ada.

### F2 — `avatar_path` tidak tersimpan (High)

**Masalah:** `updateMe` mengisi `$data['avatar_path']`, tetapi `avatar_path` tidak ada di `$fillable`, sehingga `User::update()` membuangnya secara diam-diam. File terunggah tetapi `avatar_url` tetap `null`.

**Perbaikan:** tambahkan `avatar_path` ke `$fillable` (bukan `is_admin`). Diuji lewat API dan sekarang `avatar_url` terisi, file lama terhapus saat ganti avatar.

### F3 — Token kedaluwarsa tidak mengarahkan ke login (Medium)

**Masalah:** 401 sudah menghapus sesi, tetapi pengguna tetap berada di layar yang error sampai aplikasi dibuka ulang.

**Perbaikan:** tambah `AuthEvents.unauthorized` (SharedFlow). `apiCall()` memicu event pada 401; `MainActivity` mendengarkan dan membuka `LoginActivity` dengan clear-task. Splash tetap memvalidasi token lewat `/me`.

### F4 — `.env.example` masih SQLite (Low)

**Perbaikan:** diselaraskan ke MySQL (`DB_CONNECTION=mysql`, host/port/database/user), karena mesin ini tidak punya `pdo_sqlite`.

### F5 — Bug lama panel admin (High, sudah diperbaiki sebelumnya)

Nama route resource sebelumnya `recipes.index`, sedangkan view memanggil `admin.recipes.index` → dashboard 500. Sudah diperbaiki dengan grup `->name('admin.')`; crosscheck mengonfirmasi semua nama route `admin.*` terdaftar dan seluruh halaman admin 200.

### F6 — 405 saat uji manual update user (bukan bug aplikasi)

Percobaan `POST /admin/users/1` tanpa `_method=PUT` menghasilkan 405 karena route resource hanya PUT/PATCH. Form asli mengirim `_method=PUT`; setelah diuji dengan metode yang benar, update berhasil dan proteksi admin bekerja.

### F7 — Cakupan test kurang (Medium)

Ditambahkan:
- Backend: larangan `is_admin` saat register, update profil, email duplikat, penggantian avatar, CRUD admin (resep, kategori, proteksi akun/admin terakhir, slug unik).
- Android: unit test mapper DTO → domain (3 test).

Hasil: backend **38 passed (135 assertions)**; Android unit test **4 passed**.

### F8 — Detail exception pada 404 API (Low)

Dengan `APP_DEBUG=true`, respons 404 menyertakan detail exception. Ini perilaku Laravel, bukan bug integrasi. Untuk produksi set `APP_DEBUG=false`. Dicatat di batasan.

---

## 3. Hasil Uji per Area

### 3.1 API publik & auth

| Uji | Hasil |
|---|---|
| `GET /me` tanpa/invalid token | 401 JSON |
| Register dengan `is_admin=true` | user tetap `is_admin=false` |
| Login salah | 422 JSON + `errors.email` |
| `per_page=100` | 422 JSON |
| `sort=popular` | urut menurun (`320,210,180,153,140`) |
| `page=2&per_page=5` | 5 item, `current_page=2`, `total=14` |
| Kategori slug tidak dikenal | `data=[]` |
| Filter `category=1` (numerik) | 4 resep, kategori `traditional` |
| Favorit tanpa token | 401 |
| Favorit resep tidak ada | 404 JSON |
| Favorit dua kali | tetap satu baris |
| `is_favorite` dengan token | true; guest false |
| `view_count` dua kali GET | +1 per request |
| Update email duplikat | 422 |
| Ganti avatar | file lama terhapus, file baru ada |
| Gambar statis `/storage/...` | 200 `image/png` |
| `GET /up` | 200 |
| `GET /` | 302 ke `/admin/login` |

### 3.2 Admin

| Uji | Hasil |
|---|---|
| Guest ke dashboard | 302 ke `admin.login` |
| Non-admin ke dashboard | 403 |
| Login admin | 302 dashboard |
| Dashboard/recipes/categories/users | 200 |
| Login saat sudah login | 302 dashboard |
| Admin menurunkan status admin sendiri | ditolak, tetap admin |
| Admin menghapus akun sendiri | ditolak |
| Hapus kategori berisi resep | ditolak, kategori tetap ada |
| Hapus kategori kosong | berhasil |
| Slug otomatis + duplikat nama | validasi menolak duplikat, slug `kategori-uji` |
| Create resep (bahan/langkah per baris) | tersimpan sebagai array JSON |
| Update resep tanpa gambar | `image_path` lama dipertahankan |
| Update gambar resep | file lama terhapus, file baru ada |
| Logout POST | sesi berakhir, dashboard kembali ke login |

### 3.3 Database & seeder

| Uji | Hasil |
|---|---|
| `migrate:fresh --seed` | sukses |
| Jumlah data | 4 kategori, 14 resep, 2 user |
| Resep unggulan | 5 |
| File produk | 14 (unik per resep) |
| `db:seed` diulang | tetap 4/14/2, tidak ada nama duplikat |
| Log error sejak implementasi | tidak ada error baru |

### 3.4 Android

| Uji | Hasil |
|---|---|
| `assembleDebug` (JDK 17) | BUILD SUCCESSFUL |
| `test` | BUILD SUCCESSFUL, 4 unit test |
| DTO → domain | teruji (difficulty, fallback kategori, list kosong) |
| 401 global redirect | kode terpasang (`AuthEvents` + `MainActivity`) |
| Splash validasi token | kode terpasang (`/me`) |
| Runtime E2E | **belum** — tidak ada emulator/AVD |

---

## 4. Regresi yang Dicek Ulang Setelah Perbaikan

1. `php artisan test` → 38 passed (135 assertions).
2. `php vendor/bin/pint` → 60 file bersih.
3. `migrate:fresh --seed` + `db:seed` ulang → data stabil.
4. Seluruh endpoint curl di atas dijalankan ulang setelah perubahan seeder/controller.
5. Android `assembleDebug` dan `test` dijalankan ulang setelah penambahan `AuthEvents`.

---

## 5. Risiko / Batasan yang Tersisa

1. **E2E runtime Android belum dijalankan** karena mesin tidak memiliki AVD/emulator.
2. Token disimpan di EncryptedSharedPreferences (fallback ke SharedPreferences bila perangkat tidak mendukung).
3. UI Android baru memuat halaman pertama (20 item); pagination API sudah siap.
4. `view_count` naik pada setiap GET detail, belum di-throttle.
5. Test backend memakai database dev dengan transaksi; database test terpisah butuh grant MySQL.
6. `db:seed` bersifat idempoten berdasarkan nama, tetapi akan mengembalikan perubahan manual pada data seed ke nilai awal.
7. `APP_DEBUG=true` menampilkan detail exception pada 404 API.
8. Perangkat fisik memerlukan penambahan IP LAN ke `network_security_config.xml` dan `API_BASE_URL`.

---

## 6. Bukti Perintah

```text
php artisan test
Tests: 38 passed (135 assertions)

php vendor/bin/pint
PASS 60 files

JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 bash gradlew assembleDebug
BUILD SUCCESSFUL

JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 bash gradlew test
BUILD SUCCESSFUL
MappersTest: 3 test lulus
```

Verifikasi manual utama:

- `migrate:fresh --seed` → 4/14/2, 14 file produk unik.
- Scratch recipe create → update image → delete → jumlah file 14 → 15 → 15 → 14.
- Admin self-demote/self-delete/kategori berisi resep → ditolak.
- `GET /api/v1/recipes/1` → `image_url` memakai host request dan file 200.

---

## 7. Gap Analysis Fitur (setelah perbaikan)

### Sudah terimplementasi

| Fitur | Status |
|---|---|
| Register, login, logout, token persisten | ✅ |
| Validasi 401/404/422/429 + pesan UI | ✅ |
| 401 otomatis kembali ke login | ✅ |
| Home: unggulan, kategori, populer | ✅ |
| Pencarian resep | ✅ |
| Filter kategori (ID/slug) + judul kategori | ✅ |
| Pagination API + **load more** di Android | ✅ |
| Detail resep (gambar, waktu, porsi, kesulitan, bahan, langkah) | ✅ |
| Placeholder gambar jika kosong | ✅ |
| Favorit tambah/hapus/daftar + persisten di server | ✅ |
| Profil: lihat, edit nama/email, ganti avatar, logout | ✅ |
| Splash memvalidasi token | ✅ |
| Token disimpan terenkripsi (dengan fallback) | ✅ |
| Admin: login nyata, middleware admin, logout POST | ✅ |
| Admin: CRUD resep + gambar + unggulan + pencarian | ✅ |
| Admin: CRUD kategori + slug + proteksi hapus | ✅ |
| Admin: user list, edit, hapus, pencarian, proteksi admin terakhir | ✅ |
| Dashboard statistik nyata | ✅ |
| Upload gambar/avatars + penghapusan file lama | ✅ |
| Dokumentasi API (`docs/API.md`) | ✅ |
| CI test memakai MySQL service | ✅ |
| Panduan USB + skrip server/install | ✅ |

### Sengaja di luar scope (sesuai plan §16)

- Lupa password (butuh konfigurasi email).
- Halaman settings.
- Admin membuat user baru (user mendaftar dari aplikasi).
- Offline cache / pull-to-refresh.
- Throttle `view_count`.
- Database test terpisah (butuh grant MySQL tambahan).

### Gap yang masih tersisa

1. **E2E runtime Android belum dijalankan** karena tidak ada emulator/HP tersambung di mesin ini. Build, unit test, dan seluruh endpoint sudah terverifikasi.
2. Tombol **"Lihat Semua"** pada Unggulan/Populer membuka seluruh resep, bukan subset unggulan/populer. Tidak diminta oleh plan.
3. Saat **load more**, belum ada indikator khusus di bagian bawah daftar (data tetap termuat).
4. `view_count` bertambah pada setiap GET detail, belum dibatasi per pengguna.
5. Debug API menampilkan detail exception pada 404 (`APP_DEBUG=true`).

Tidak ada fitur wajib dari plan yang belum terimplementasi.

---

## 8. Audit Khusus Panel Admin

Pengujian dilakukan lewat HTTP (cookie + CSRF) terhadap server lokal, bukan hanya membaca kode.

### Autentikasi & sesi

| Uji | Hasil |
|---|---|
| Guest membuka dashboard | 302 ke `/admin/login` |
| Halaman login | 200, form + CSRF tampil |
| Password salah | 302 ke login, pesan “Email atau password salah.” |
| User non-admin login | 302 ke login, pesan “Akun ini bukan admin.” |
| Admin login | 302 ke dashboard |
| Login page saat sudah login | 302 ke dashboard |
| Logout tanpa CSRF | 419 |
| GET logout | 405 (logout hanya POST) |
| Rate limit login | 429 setelah percobaan berulang; reset cache memulihkan |
| Session regenerate | Setelah login, sesi baru dipakai (CSRF tetap valid) |

### Resep (admin)

| Uji | Hasil |
|---|---|
| Daftar resep | 200, 14 baris + pagination |
| Pencarian nama | 200, “Nasi” menemukan Nasi Goreng, bukan Rendang |
| Pencarian kategori | 200, menemukan resep lewat nama kategori |
| Pagination + query pencarian | “Halaman 1 dari 2”, link page 2 membawa `search=...` |
| Form tambah | 200, field waktu/porsi/kesulitan/unggulan/bahan/langkah tampil |
| Tambah + upload gambar | 302, data tersimpan, gambar ada |
| Edit menampilkan nilai | 200, nama/deskripsi/gambar benar |
| Update tanpa gambar | 302, `image_path` lama dipertahankan |
| Update dengan gambar baru | 302, file lama terhapus, file baru ada |
| Field wajib kosong | 302 + error, tidak ada baris baru |
| `difficulty` tidak valid | 302 + error, tidak ada baris baru |
| Kategori tidak ada | 302 + error, tidak ada baris baru |
| Bahan/langkah hanya baris kosong | 302 + error, tidak ada baris baru |
| Upload file bukan gambar | 302 + error, tidak ada baris baru |
| `cooking_time=0` | 302 + error, nilai lama tidak berubah |
| Hapus resep | 302, baris hilang, gambar hilang, favorit ikut terhapus |
| Hapus ID tidak ada | 404 |
| GET `/admin/recipes/{id}` (show dihapus) | 405 |

### Kategori

| Uji | Hasil |
|---|---|
| Daftar kategori | 200, slug + jumlah resep tampil |
| Tambah dengan slug kosong | 302, slug otomatis (`kategori-uji-slug`) |
| Nama duplikat | 302 + error, tidak ada baris baru |
| Slug duplikat eksplisit | 302 + error “slug has already been taken” |
| Edit menampilkan nilai | 200, nama + slug benar |
| Update nama + slug | 302, data berubah |
| Hapus kategori kosong | 302, baris hilang |
| Hapus kategori berisi resep | 302 + error, kategori tetap ada |
| Hapus ID tidak ada | 404 |
| Pagination | 200, “Halaman 2 dari 2” |

### User

| Uji | Hasil |
|---|---|
| Daftar user | 200, baris + pagination |
| Pencarian | 200, “demo” hanya menemukan demo |
| Edit menampilkan nilai | 200, nama + email benar |
| Update nama | 302, data berubah |
| Email duplikat | 302 + error, email lama tidak berubah |
| Email tidak valid | 302 + error, email lama tidak berubah |
| Ganti password | 302, login API dengan password baru berhasil |
| Admin menurunkan dirinya | 302 + error, tetap admin |
| Admin menghapus dirinya | 302 + error, akun tetap ada |
| Promosi user menjadi admin | 302, `is_admin=true` |
| Demosi kembali | 302, `is_admin=false` |
| Hapus user sementara | 302, user hilang, favorit ikut hilang |
| Edit ID tidak ada | 404 |
| GET `/admin/users/{id}` (show dihapus) | 405 |
| Pagination | 200, “Halaman 2 dari 2” |

### Dashboard & aset

| Uji | Hasil |
|---|---|
| Angka dashboard | 14 resep, 4 kategori, 1 user non-admin, 0 favorit — sama dengan DB |
| Tabel resep terbaru/terpopuler | tampil |
| `public/css/app.css` | 200 `text/css` |
| Gambar resep di admin | 200 `image/png` |
| Log error setelah pengujian | tidak ada error baru |

### Catatan temuan

- **Diperbaiki:** login non-admin sebelumnya memakai `back()` setelah `session()->invalidate()`, sehingga redirect jatuh ke `/`. Sekarang eksplisit ke `route('admin.login')`.
- **Bukan bug:** setelah percobaan tambah kategori gagal, halaman edit yang dibuka lewat curl sempat menampilkan `old()` dari request gagal. Ini perilaku normal Laravel; di browser, redirect kembali ke form yang sama akan menghabiskan `old()`.
- **Perilaku benar:** slug duplikat eksplisit ditolak validasi; suffix otomatis hanya dipakai untuk slug yang dihasilkan sistem.
- **Perilaku benar:** GET pada resource `show` yang dihapus menghasilkan 405, bukan 500.

### Perbaikan upload gambar (lanjutan)

| Uji | Hasil sebelum perbaikan |
|---|---|
| Gambar 1,5 MB | 302, resep tersimpan |
| Gambar 2,5 MB | 302 balik ke form, pesan generik “The image failed to upload” |
| Gambar 9 MB | 413 tanpa pesan detail |

Penyebab: PHP CLI memakai `upload_max_filesize=2M`, sehingga file >2 MB ditolak PHP sebelum validasi Laravel berjalan; pesan `uploaded` milik Laravel bersifat generik.

Perbaikan:

- `scripts/php-conf/99-upload.ini` menaikkan `upload_max_filesize=8M` dan `post_max_size=12M`.
- `scripts/serve.sh` dan `scripts/start-server-usb.sh` mengekspor `PHP_INI_SCAN_DIR`, karena flag `php -d` tidak diwariskan ke proses server anak `php artisan serve`.
- Validasi gambar admin dan avatar API dinaikkan menjadi maksimal **5 MB** dengan pesan khusus.
- Jika PHP tetap menolak file, controller menampilkan pesan asli dari `UploadedFile::getErrorMessage()` beserta batas server saat ini.
- Form admin menolak file >5 MB di browser sebelum dikirim, plus petunjuk format dan ukuran.

| Uji setelah perbaikan | Hasil |
|---|---|
| Gambar 4,5 MB lewat `scripts/serve.sh` | 302, resep tersimpan |
| Gambar 6 MB | 302 + “Ukuran gambar maksimal 5 MB”, tidak tersimpan |
| Test `test_recipe_image_over_five_mb_is_rejected` | lulus |
| Total test | **39 passed (138 assertions)** |
