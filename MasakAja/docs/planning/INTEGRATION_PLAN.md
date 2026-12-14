# Rencana Integrasi Backend–Frontend MasakAja

- **Tanggal:** 29 November 2026
- **Lingkup:** `MasakAja_backend/masakaja-web` dan `MasakAja_frontend`
- **Status:** Dieksekusi 29 November 2026 — hasil verifikasi di `docs/planning/INTEGRATION_STATUS.md`
- **Lokasi dokumen:** `docs/planning/INTEGRATION_PLAN.md`
- **Sumber kebenaran:** pembacaan kode, konfigurasi, route, migration, dan pemeriksaan perintah langsung

---

## 1. Ringkasan Eksekutif

Backend saat ini adalah **panel admin Laravel**, bukan backend API untuk aplikasi Android. Aplikasi Android saat ini adalah **demo mandiri** dengan seluruh resep, user, kategori, dan favorit disimpan di memori.

Integrasi yang benar bukan sekadar mengganti base URL. Diperlukan:

1. Penyesuaian skema database agar cocok dengan model Android.
2. Pembuatan API JSON berversi + autentikasi token.
3. Penyelesaian panel admin agar menjadi sumber data nyata.
4. Penggantian seluruh data dummy Android dengan repository berbasis jaringan.
5. Penanganan gambar, token, loading/error state, dan pengujian end-to-end.

Target akhir: **backend menjadi satu-satunya sumber data**, admin mengelola konten, dan Android membaca/menulis lewat API.

---

## 2. Metode Crosscheck

### 2.1 Sumber yang diperiksa

**Backend**
- `composer.json`, `package.json`, `vite.config.js`, `phpunit.xml`, `.env`, `.env.example`
- `bootstrap/app.php`, `routes/web.php`, `routes/console.php`
- `app/Http/Controllers/*`, `app/Models/*`, `app/Providers/AppServiceProvider.php`
- `database/migrations/*`, `database/seeders/DatabaseSeeder.php`, `database/factories/UserFactory.php`
- `resources/views/**/*.blade.php`, `resources/css/app.css`
- `config/auth.php`, `config/filesystems.php`
- `tests/**/*`, `.github/workflows/*`
- `public/*`, `storage/*`

**Android**
- `app/build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`, `local.properties`
- `AndroidManifest.xml`, `res/xml/*`, `res/navigation/nav_graph.xml`, `res/layout/*`, `res/values/strings.xml`
- Seluruh `app/src/main/java/com/example/masakaja/**/*.kt`

**Repo**
- `AGENTS.md`, struktur root, status git/worktree, keberadaan folder docs.

### 2.2 Perintah yang dijalankan

| Perintah | Hasil |
|---|---|
| `php artisan route:list --except-vendor` | 26 route, semuanya web/admin; tidak ada route API |
| `composer show laravel/sanctum` | `Package "laravel/sanctum" not found` |
| `php -m \| grep -iE "pdo\|sqlite"` | Hanya `PDO` dan `pdo_pgsql`; `pdo_sqlite` tidak ada |
| `php artisan test` | Gagal `MissingAppKeyException` karena `APP_KEY` kosong |
| `find public -maxdepth 2 -type f` | Hanya `favicon.ico`, `.htaccess`, `index.php`, `robots.txt` |
| `ls -ld public/storage` | Tidak ada |
| `ls routes` | Hanya `console.php` dan `web.php` |
| `grep -rn "android.permission" AndroidManifest.xml` | Tidak ada izin apa pun |
| `grep -rn "buildConfig\|API_BASE_URL\|retrofit\|okhttp"` | Tidak ada |
| `ls /home/marcille/.opencode/plan` | Sudah ada plan lain; dokumen ini dibuat sebagai file terpisah |

### 2.3 Fakta terverifikasi

| # | Fakta | Bukti |
|---|---|---|
| 1 | Backend hanya punya route web/admin | `routes/web.php:13-22`, `bootstrap/app.php:8-12` |
| 2 | Tidak ada API route maupun Sanctum | `routes/` hanya `console.php`, `web.php`; `composer.json` |
| 3 | Auth admin dummy | `AdminController.php:21-25` |
| 4 | Hanya dashboard yang mengecek session | `AdminController.php:30-34` |
| 5 | User admin hardcoded | `UserController.php:9-13` |
| 6 | Statistik dashboard hardcoded | `AdminController.php:37-41` |
| 7 | Seeder hanya kategori + test user | `DatabaseSeeder.php:19-26` |
| 8 | Waktu masak berupa string | migration `2026_10_02_000002...:16`; `RecipeController.php:68` |
| 9 | Tidak ada servings/difficulty/featured/favorit | migration `2026_10_02_000002...:11-21` |
| 10 | Bahan/langkah berupa text | migration `2026_10_02_000002...:17-18` |
| 11 | Gambar disimpan sebagai path | `RecipeController.php:26`, `Recipe.php:13` |
| 12 | Route resource `show` tidak punya method | `routes/web.php:19-21` vs controller |
| 13 | Admin CSS merujuk file yang tidak ada | `layouts/admin.blade.php:7`, `admin/login.blade.php:7`; `public/` |
| 14 | Vite hanya dipakai welcome page | `welcome.blade.php:15` |
| 15 | Android memakai 14 resep hardcoded | `RecipeRepository.kt:12-448` |
| 16 | Android memakai user hardcoded | `UserRepository.kt:13-46` |
| 17 | Gambar Android berupa drawable | `Recipe.kt:10`; adapter/detail |
| 18 | Kategori Android berupa enum ID tetap | `Recipe.kt:32-37` |
| 19 | Android tidak punya layer jaringan | `app/build.gradle.kts`, `AndroidManifest.xml` |
| 20 | Android tidak punya izin INTERNET | `AndroidManifest.xml:1-45` |
| 21 | Android belum punya `buildConfig`/base URL | `app/build.gradle.kts:39-42` |
| 22 | SDK path menunjuk Windows | `local.properties` |
| 23 | `gradlew` tidak executable | permission `-rw-rw-r--` |
| 24 | `APP_KEY` kosong | `.env` |
| 25 | `pdo_sqlite` tidak tersedia | `php -m` |
| 26 | Test hanya placeholder | `tests/Feature/ExampleTest.php`, `tests/Unit/ExampleTest.php` |
| 27 | Profil Android masih TODO | `ProfileFragment.kt:45-58` |
| 28 | Lupa password masih toast | `LoginActivity.kt:42-44` |

---

## 3. Kondisi Backend Saat Ini

### 3.1 Yang sudah ada

- Laravel 12 + PHP 8.2+.
- Database SQLite (`database/database.sqlite`).
- Model `Category`, `Recipe`, `User`.
- CRUD admin untuk resep dan kategori.
- Upload gambar resep ke disk `public` (`products/`).
- Relasi kategori–resep dan validasi dasar.
- Admin layout, sidebar, navbar, form resep/kategori, halaman user, dashboard.
- CI test Laravel default.

### 3.2 Yang belum ada / bermasalah

- Tidak ada API JSON; Android tidak bisa mengambil data.
- Tidak ada Sanctum/token auth.
- Auth admin dummy; route resep/kategori/user tidak dilindungi.
- Dashboard dan user list bukan data nyata.
- `RecipeController` tidak punya `show`, padahal route resource membuatnya.
- `UserController` hanya `index`; create/store/edit/update/destroy kosong.
- Seeder belum mengisi resep.
- `time` string, bukan menit integer.
- Tidak ada `servings`, `difficulty`, `is_featured`, `view_count`, favorit.
- `ingredients`/`steps` text, bukan array.
- `public/storage` belum dibuat; gambar tidak bisa diakses lewat URL.
- `public/css/app.css` tidak ada, tetapi layout admin merujuk file itu.
- `APP_KEY` kosong; session/database login gagal.
- `pdo_sqlite` tidak terpasang; migration/query gagal.
- Test hanya contoh; belum menguji API/CRUD.
- README masih README Laravel default.

---

## 4. Kondisi Android Saat Ini

### 4.1 Yang sudah ada

- Kotlin + XML layout + ViewBinding.
- Navigation Component + bottom navigation.
- Activity: `SplashActivity`, `LoginActivity`, `RegisterActivity`, `MainActivity`.
- Fragment: `HomeFragment`, `RecipeListFragment`, `RecipeDetailFragment`, `FavoriteFragment`, `ProfileFragment`.
- Adapter: `RecipeAdapter`, `FeaturedRecipeAdapter`, `CategoryAdapter`.
- Glide sudah menjadi dependency.
- Model: `Recipe`, `User`, `Category`, `Difficulty`.
- Repository: `RecipeRepository`, `UserRepository` (in-memory).
- Layout empty state untuk daftar resep dan favorit.
- Loading indicator di login/register/splash.

### 4.2 Yang belum ada / bermasalah

- Tidak ada izin `INTERNET`.
- Tidak ada Retrofit/OkHttp/coroutines/network layer.
- Tidak ada token/session persistence.
- Tidak ada `buildConfig`/base URL.
- Semua data hilang saat proses aplikasi mati.
- Gambar memakai drawable lokal, bukan URL server.
- Kategori memakai enum dengan ID tetap; backend memakai tabel.
- `getPopularRecipes()` acak, bukan data populer nyata.
- `getFeaturedRecipes()` mengambil 5 pertama, bukan flag unggulan.
- Login/register memakai data hardcoded; password disimpan di model.
- `SplashActivity` mengecek login in-memory.
- Profil: edit/settings masih TODO; avatar belum dari server.
- Tidak ada ViewModel/state loading/error/retry untuk jaringan.
- `local.properties` menunjuk SDK Windows; `gradlew` tidak executable.
- Test hanya placeholder.

---

## 5. Matriks Gap

| Fitur | Backend | Android | Gap | Aksi |
|---|---|---|---|---|
| Daftar resep | CRUD admin, tanpa JSON | 14 resep hardcoded | Tidak ada API list | Buat `GET /recipes` |
| Detail resep | `show` belum ada | repo lokal | Tidak ada API detail | Buat `GET /recipes/{id}` + `show` admin |
| Waktu masak | `time` string | `cookingTime` int | Tipe beda | Migrasi ke `cooking_time` int |
| Porsi | tidak ada | `servings` | Kolom hilang | Tambah `servings` |
| Kesulitan | tidak ada | enum | Kolom hilang | Tambah `difficulty` |
| Bahan/langkah | text | `List<String>` | Format beda | Simpan JSON array |
| Gambar | `image_path` | `imageResId` | Path vs drawable | `image_url` + Glide |
| Kategori | tabel nama bebas | enum ID tetap | Sumber beda | Tambah `slug` + API kategori |
| Unggulan | tidak ada | 5 pertama | Tidak ada kurasi | `is_featured` |
| Populer | tidak ada | acak | Tidak ada metrik | `view_count` |
| Favorit | tidak ada | in-memory | Tidak persisten | Tabel + endpoint favorit |
| Login/register | admin dummy | in-memory | Tidak ada API auth | Sanctum + endpoint auth |
| Profil | user dummy | in-memory | Tidak ada API profil | `/me` + update |
| Pencarian | tidak ada | filter lokal | Tidak ada query API | `search` query |
| Pagination | tidak ada | semua data | Tidak ada pagination | `paginate()` |
| Loading/error | tidak ada | minim | UI belum siap jaringan | State + retry |
| Test | placeholder | placeholder | Tidak ada coverage | Feature/unit test |

---

## 6. Arsitektur Target

```text
┌──────────────────────────┐
│ Android (Kotlin)         │
│ Retrofit + Bearer token  │
└────────────┬─────────────┘
             │ JSON /api/v1
             ▼
┌──────────────────────────┐
│ Laravel API              │
│ Sanctum + API Resources  │
└────────────┬─────────────┘
             │ Eloquent
             ▼
┌──────────────────────────┐
│ SQLite / MySQL           │
│ users, categories,       │
│ recipes, favorites       │
└────────────▲─────────────┘
             │ session + is_admin
┌────────────┴─────────────┐
│ Admin Blade /admin       │
│ CRUD konten              │
└──────────────────────────┘

Gambar: storage/app/public/products -> public/storage -> URL
```

Prinsip:

1. **Single source of truth:** database backend.
2. **API berversi:** `/api/v1` agar perubahan berikutnya tidak memutus Android.
3. **Auth terpisah:** Sanctum untuk Android, session untuk admin.
4. **Gambar publik:** disk `public` + symlink `storage`.
5. **Kontrak JSON stabil:** Android tidak bergantung pada struktur internal DB.

---

## 7. Desain Database

### 7.1 `users`

| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | bigint PK | |
| `name` | string | |
| `email` | string unique | |
| `password` | string | hash Laravel |
| `is_admin` | boolean default false | untuk admin panel |
| `avatar_path` | string nullable | foto profil opsional |
| `email_verified_at` | timestamp nullable | tidak wajib untuk demo |
| `remember_token` | string nullable | |
| `timestamps` | | |

Perubahan:
- Tambah `is_admin`, `avatar_path`.
- `User` memakai `HasApiTokens` (Sanctum).
- Jangan masukkan `is_admin` ke `$fillable` API register; set server-side.

### 7.2 `categories`

| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | bigint PK | |
| `name` | string unique | |
| `slug` | string unique | `traditional`, `fast-food`, `drinks`, `dessert` |
| `timestamps` | | |

Catatan:
- Android memetakan ikon berdasarkan `slug`, bukan ID.
- Admin boleh mengganti nama, tetapi `slug` sebaiknya stabil.

### 7.3 `recipes`

| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | bigint PK | |
| `category_id` | FK categories | restrict on delete |
| `name` | string | |
| `description` | text nullable | |
| `cooking_time` | unsignedSmallInteger | menit |
| `servings` | unsignedTinyInteger | default 1 |
| `difficulty` | string/enum | `easy`, `medium`, `hard` |
| `ingredients` | json | array string |
| `steps` | json | array string |
| `image_path` | string nullable | path disk public |
| `is_featured` | boolean default false | untuk “Resep Unggulan” |
| `view_count` | unsignedInteger default 0 | untuk “Resep Populer” |
| `timestamps` | | |

Index yang disarankan:
- `category_id`
- `is_featured`
- `view_count`
- kombinasi `(is_featured, created_at)`

Migrasi data:
- `time` lama: ambil digit pertama, isi `cooking_time`; jika kosong, default 0.
- `ingredients`/`steps` lama: pecah per baris menjadi array JSON.
- Hapus/rename `time` setelah backfill.

### 7.4 `favorites`

| Kolom | Tipe | Catatan |
|---|---|---|
| `id` | bigint PK | |
| `user_id` | FK users | cascade on delete |
| `recipe_id` | FK recipes | cascade on delete |
| `timestamps` | | |

Constraint: `unique(user_id, recipe_id)`.

### 7.5 `personal_access_tokens`

Tabel standar Sanctum untuk token Android.

### 7.6 Keputusan format bahan/langkah

**Rekomendasi: JSON array.**

Alasan:
- Android memakai `List<String>`.
- Tidak ambigu terhadap koma/titik.
- Validasi dan transformasi lebih jelas.

Alternatif minimal: tetap `text`, API memecah per baris. Namun JSON lebih rapi untuk jangka panjang.

---

## 8. Desain API

Base URL: `/api/v1`

### 8.1 Endpoint publik

| Method | Endpoint | Fungsi |
|---|---|---|
| POST | `/register` | Daftar user, kembalikan token + user |
| POST | `/login` | Login, kembalikan token + user |
| GET | `/categories` | Daftar kategori + jumlah resep |
| GET | `/recipes` | List resep, filter/pagination |
| GET | `/recipes/featured` | Resep unggulan |
| GET | `/recipes/popular` | Resep populer |
| GET | `/recipes/{id}` | Detail resep + increment `view_count` |

Query `GET /recipes`:
- `category` — slug kategori
- `search` — cari nama/deskripsi
- `sort` — `latest` (default) atau `popular`
- `per_page` — default 20, maksimal 50
- `page` — halaman

### 8.2 Endpoint terproteksi Sanctum

| Method | Endpoint | Fungsi |
|---|---|---|
| POST | `/logout` | Cabut token aktif |
| GET | `/me` | Profil user saat ini |
| PUT | `/me` | Update nama/email/avatar |
| GET | `/favorites` | Daftar favorit user |
| POST | `/favorites/{recipe}` | Tambah favorit |
| DELETE | `/favorites/{recipe}` | Hapus favorit |

### 8.3 Kontrak response

Envelope sukses:

```json
{
  "data": { },
  "meta": { }
}
```

Envelope list:

```json
{
  "data": [],
  "meta": {
    "current_page": 1,
    "per_page": 20,
    "total": 14,
    "last_page": 1
  }
}
```

Contoh resep:

```json
{
  "data": {
    "id": 1,
    "name": "Nasi Goreng",
    "description": "Nasi goreng khas Indonesia...",
    "image_url": "http://10.0.2.2:8000/storage/products/nasi-goreng.jpg",
    "cooking_time": 20,
    "servings": 2,
    "difficulty": "easy",
    "difficulty_label": "Mudah",
    "category": {
      "id": 1,
      "name": "Makanan Tradisional",
      "slug": "traditional"
    },
    "ingredients": ["2 piring nasi", "2 butir telur"],
    "steps": ["Panaskan minyak", "Tumis bumbu"],
    "is_favorite": false,
    "is_featured": true,
    "view_count": 12
  }
}
```

Contoh auth:

```json
{
  "data": {
    "user": {
      "id": 3,
      "name": "Demo User",
      "email": "demo@masakaja.com",
      "avatar_url": null
    },
    "token": "1|xxxxxxxxxxxxxxxx"
  }
}
```

### 8.4 Format error

| Status | Kasus |
|---|---|
| 401 | Token tidak ada/kadaluarsa |
| 403 | Akses admin ditolak |
| 404 | Resep/kategori tidak ditemukan |
| 422 | Validasi gagal |
| 429 | Rate limit login |
| 500 | Kesalahan server |

422 mengikuti format Laravel:

```json
{
  "message": "The given data was invalid.",
  "errors": {
    "email": ["Email sudah terdaftar."]
  }
}
```

### 8.5 Aturan validasi

**Register**
- `name`: required, string, 3–100
- `email`: required, email, unique
- `password`: required, min 6, confirmed
- `device_name`: nullable string

**Login**
- `email`: required, email
- `password`: required
- `device_name`: nullable string

**Update profil**
- `name`: sometimes, string, 3–100
- `email`: sometimes, email, unique kecuali diri sendiri
- `avatar`: sometimes, image, max 2 MB

**Resep (admin)**
- `name`: required, max 255
- `category_id`: required, exists
- `description`: nullable, string
- `cooking_time`: required, integer, min 1
- `servings`: required, integer, min 1
- `difficulty`: required, in easy/medium/hard
- `ingredients`: required array, min 1, tiap item string
- `steps`: required array, min 1, tiap item string
- `image`: nullable, image, mimes jpeg/png/webp, max 2 MB
- `is_featured`: boolean

### 8.6 Gambar

- Simpan di disk `public`, folder `products/`.
- URL memakai `asset('storage/'.$path)` agar mengikuti host request.
- Android memuat URL dengan Glide.
- Jika `image_path` null, Android memakai placeholder.
- Wajib `php artisan storage:link`.

---

## 9. Auth dan Keamanan

### 9.1 Android

- Gunakan **Laravel Sanctum personal access token**.
- Login/register mengembalikan token; Android menyimpan token, bukan password.
- Setiap request terproteksi mengirim `Authorization: Bearer <token>`.
- Logout memanggil endpoint dan menghapus token lokal.
- Token disimpan di `EncryptedSharedPreferences`.
- Tangani 401: hapus token, arahkan ke login.

### 9.2 Admin

- Ganti auth dummy dengan `Auth::attempt`.
- Cek `is_admin` sebelum mengizinkan akses.
- Buat middleware `EnsureUserIsAdmin`.
- Lindungi group `/admin` dengan `auth` + `admin`.
- Pindahkan login ke luar group middleware.
- Logout sebaiknya POST + CSRF, bukan GET.
- Seed akun admin; jangan gunakan password produksi.

### 9.3 Aturan tambahan

- Jangan pernah mengembalikan `password` di API Resource.
- Jangan izinkan `is_admin` diisi dari endpoint register/update profil.
- Batasi percobaan login/register dengan rate limit.
- Validasi MIME dan ukuran gambar.
- Favorit hanya boleh diubah oleh pemilik token.
- Hapus favorit otomatis saat resep/user dihapus (`cascadeOnDelete`).
- Untuk produksi, gunakan HTTPS; HTTP hanya untuk development lokal.

---

## 10. Rencana Panel Admin

### 10.1 Auth

- `AdminController@authenticate`: `Auth::attempt` + cek `is_admin`.
- `AdminController@logout`: POST, `Auth::logout`, invalidate session.
- `navbar.blade.php`: ganti `session('admin_name')` dengan `auth()->user()->name`.
- `routes/web.php`: pisahkan login dari group `auth` + `admin`.

### 10.2 Resep

- Form tambah/edit: `cooking_time` (number), `servings` (number), `difficulty` (select), `is_featured` (checkbox).
- Textarea bahan/langkah: satu item per baris; controller mengubah ke array JSON.
- Tampilkan gambar via `asset('storage/...')`.
- Tambah `show` atau ubah route resource menjadi `except('show')`.
- Validasi baru sesuai §8.5.

### 10.3 Kategori

- Form tambah/edit: `name` + `slug`.
- Slug auto-generate dari nama jika kosong; pastikan unik.
- Tampilkan jumlah resep.
- Larang hapus kategori yang masih punya resep (sudah ada; pertahankan).

### 10.4 User

- Ganti array dummy dengan query `User::query()`.
- Tampilkan nama, email, status admin, tanggal daftar.
- Tambah pagination/search.
- Edit/update/destroy dengan perlindungan:
  - tidak bisa menghapus diri sendiri,
  - tidak bisa menurunkan admin terakhir,
  - password opsional saat edit.

### 10.5 Dashboard

- `total_recipes = Recipe::count()`
- `total_categories = Category::count()`
- `total_users = User::where('is_admin', false)->count()`
- `total_favorites = Favorite::count()`
- Opsional: 5 resep terbaru, 5 resep terpopuler.

### 10.6 CSS

Masalah: layout admin memuat `asset('css/app.css')`, tetapi file itu tidak ada; Vite hanya dipakai `welcome.blade.php`.

Rekomendasi:
1. Pindahkan style admin dari `resources/css/app.css` ke `resources/css/admin.css`.
2. Tambahkan `resources/css/admin.css` ke input `vite.config.js`.
3. Ganti `<link>` di layout admin/login menjadi `@vite('resources/css/admin.css')`.
4. Jalankan `npm install` dan `npm run build` (atau `npm run dev`).

---

## 11. Rencana Android

### 11.1 Konfigurasi build

- Tambah `<uses-permission android:name="android.permission.INTERNET" />`.
- Tambah network security config untuk HTTP lokal:
  - domain `10.0.2.2`
  - domain IP LAN untuk perangkat fisik
- Aktifkan `buildFeatures.buildConfig = true`.
- Tambah `buildConfigField`:
  - debug: `http://10.0.2.2:8000/api/v1/`
  - release: URL produksi
- Tambah dependency:
  - Retrofit
  - OkHttp logging interceptor
  - converter Gson/Moshi
  - kotlinx-coroutines-android
  - lifecycle-viewmodel-ktx (sudah ada)
  - androidx.security:security-crypto (opsional, untuk token)
- Perbaiki `local.properties` (hapus path Windows atau isi SDK Linux).
- `chmod +x gradlew` atau jalankan `bash gradlew`.

### 11.2 Model dan DTO

Model domain Android yang disarankan:

```kotlin
data class Recipe(
    val id: Int,
    val name: String,
    val description: String,
    val imageUrl: String?,
    val cookingTime: Int,
    val servings: Int,
    val difficulty: Difficulty,
    val category: Category,
    val ingredients: List<String>,
    val steps: List<String>,
    val isFavorite: Boolean,
    val isFeatured: Boolean,
    val viewCount: Int
)

data class Category(
    val id: Int,
    val name: String,
    val slug: String
)

data class User(
    val id: Int,
    val name: String,
    val email: String,
    val avatarUrl: String?
)
```

Catatan:
- Hapus `password` dari model `User`.
- Ganti `imageResId` menjadi `imageUrl`.
- Ganti enum `Category` statis menjadi model + mapping ikon berdasarkan `slug`.
- `Difficulty` tetap enum; mapper mengubah `easy/medium/hard` menjadi `EASY/MEDIUM/HARD`.

DTO:
- `RecipeDto`, `CategoryDto`, `UserDto`, `AuthResponse`, `PaginatedResponse<T>`.
- Mapper DTO → domain.

### 11.3 Layer jaringan

File yang disarankan:

```text
data/network/ApiService.kt
data/network/ApiClient.kt
data/network/AuthInterceptor.kt
data/local/SessionManager.kt
data/dto/RecipeDto.kt
data/dto/CategoryDto.kt
data/dto/UserDto.kt
data/dto/AuthResponse.kt
data/dto/PaginatedResponse.kt
data/mapper/RecipeMapper.kt
data/repository/RecipeRepository.kt
data/repository/UserRepository.kt
```

`SessionManager`:
- simpan token, nama, email, avatar.
- gunakan `EncryptedSharedPreferences` jika memungkinkan.
- sediakan `isLoggedIn()`, `saveSession()`, `clear()`.

`AuthInterceptor`:
- tambahkan `Authorization: Bearer <token>` jika token ada.
- jangan tambahkan untuk endpoint login/register.

`ApiClient`:
- base URL dari `BuildConfig.API_BASE_URL`.
- logging hanya di debug.
- timeout wajar (mis. 30 detik).

### 11.4 Repository

`RecipeRepository`:
- `getFeatured(): List<Recipe>`
- `getPopular(): List<Recipe>`
- `getRecipes(categorySlug: String?, search: String?, page: Int): PagedResult<Recipe>`
- `getRecipe(id: Int): Recipe`
- `getFavorites(): List<Recipe>`
- `addFavorite(id: Int)`
- `removeFavorite(id: Int)`

`UserRepository`:
- `login(email, password): AuthResult`
- `register(name, email, password, confirmation): AuthResult`
- `me(): User`
- `updateProfile(name, email, avatar): User`
- `logout()`

Semua fungsi `suspend` dan mengembalikan hasil/error yang bisa ditangani UI.

### 11.5 UI

- Tambah ViewModel per layar:
  - `HomeViewModel`
  - `RecipeListViewModel`
  - `RecipeDetailViewModel`
  - `FavoriteViewModel`
  - `ProfileViewModel`
  - `AuthViewModel`
- Gunakan `UiState`:

```kotlin
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
    data object Empty : UiState<Nothing>
}
```

- Home: observe featured/popular/categories; tampilkan loading/error.
- Recipe list: observe hasil filter/search; pertahankan empty state.
- Detail: observe detail; Glide load `imageUrl`; tombol favorit memanggil API.
- Favorite: observe favorit; hapus via API; refresh saat `onResume`.
- Profile: observe `/me`; Glide load `avatarUrl`; edit profil; logout API.
- Login/register: panggil ViewModel; tampilkan progress dan error validasi.
- Splash: cek token; jika ada, validasi `/me`; jika 401, ke login.
- Semua layar: tambah layout loading/error/retry; jangan biarkan layar kosong.

### 11.6 Mapping UI

| Backend | Android |
|---|---|
| `cooking_time` | `cookingTime` (menit) |
| `servings` | `servings` |
| `difficulty` | `Difficulty` enum |
| `difficulty_label` | teks badge |
| `category.slug` | ikon/background kategori |
| `image_url` | Glide |
| `is_favorite` | ikon hati |
| `is_featured` | bagian unggulan |
| `view_count` | dasar popular |

Fallback:
- `image_url` null → `placeholder_recipe`.
- `avatar_url` null → `placeholder_profile`.
- `slug` tidak dikenal → ikon kategori default.
- `difficulty` tidak dikenal → `EASY` atau teks apa adanya.

---

## 12. Integrasi Environment

### 12.1 Backend

```bash
cd MasakAja_backend/masakaja-web
composer install
php artisan key:generate
php artisan migrate:fresh --seed
php artisan storage:link
php artisan serve --host=0.0.0.0 --port=8000
```

Catatan:
- `--host=0.0.0.0` wajib agar emulator bisa mengakses.
- `pdo_sqlite` harus terpasang.
- `APP_URL` sebaiknya disesuaikan, tetapi `asset()` mengikuti host request.
- Untuk admin CSS: `npm install && npm run build` atau `npm run dev`.

### 12.2 Android

- Emulator: `http://10.0.2.2:8000/api/v1/`
- Perangkat fisik: `http://<IP-LAN-host>:8000/api/v1/`
- Pastikan firewall mengizinkan port 8000.
- HTTP lokal memerlukan cleartext config.
- Jangan gunakan `localhost` dari emulator.

### 12.3 Urutan start

1. Backend + database + storage link.
2. Seed data.
3. Cek API dengan curl/Postman.
4. Baru jalankan Android.
5. Uji login → home → detail → favorit.

---

## 13. Rencana Implementasi Bertahap

### Fase 0 — Perbaikan environment dan baseline

**Tugas**
- Isi `APP_KEY`.
- Pasang `pdo_sqlite`.
- Jalankan `storage:link`.
- Perbaiki `local.properties` dan permission `gradlew`.
- Pastikan `php artisan test` dan `bash gradlew test` bisa berjalan.

**Acceptance**
- `php artisan test` tidak gagal karena `MissingAppKeyException`.
- `php artisan migrate` berhasil.
- `public/storage` ada.
- Gradle bisa membaca SDK.

### Fase 1 — Database dan seed

**Tugas**
- Migration `users.is_admin`, `avatar_path`.
- Migration `categories.slug`.
- Migration resep: `cooking_time`, `servings`, `difficulty`, `is_featured`, `view_count`, JSON `ingredients`/`steps`.
- Migration `favorites`.
- Install Sanctum + migration token.
- Update model, cast, relasi, fillable.
- Factory `CategoryFactory`, `RecipeFactory`.
- Seeder: 4 kategori, 14 resep, admin, demo user.
- Backfill data lama.

**Acceptance**
- `php artisan migrate:fresh --seed` sukses.
- Ada 4 kategori dan 14 resep.
- Relasi kategori–resep dan favorit benar.
- Tidak ada data resep dummy yang tertinggal di Android setelah fase 5.

### Fase 2 — API dan auth

**Tugas**
- `routes/api.php` + registrasi di `bootstrap/app.php`.
- `AuthController`, `RecipeController`, `CategoryController`, `FavoriteController`.
- Form Request dan API Resource.
- Sanctum token, rate limit, validasi.
- Exception JSON untuk `/api/*`.
- Endpoint sesuai §8.

**Acceptance**
- Login/register mengembalikan token.
- `GET /recipes` mendukung search/category/sort/pagination.
- Detail menaikkan `view_count`.
- Favorit hanya bisa diakses dengan token.
- 401/422/404 mengembalikan JSON yang konsisten.

### Fase 3 — Admin

**Tugas**
- Auth admin nyata + middleware.
- Form resep field baru.
- Form kategori slug.
- User list dari DB + edit/hapus.
- Dashboard count nyata.
- `show` resep atau route `except('show')`.
- Perbaiki CSS admin via Vite.
- Proteksi route admin.

**Acceptance**
- Login admin hanya untuk `is_admin`.
- CRUD resep/kategori/user berjalan.
- Upload gambar tampil di admin.
- Dashboard menampilkan angka nyata.
- CSS admin termuat.

### Fase 4 — Fondasi jaringan Android

**Tugas**
- INTERNET permission + cleartext config.
- BuildConfig base URL.
- Dependency Retrofit/OkHttp/coroutines.
- DTO, mapper, ApiService, ApiClient, AuthInterceptor.
- SessionManager.
- Ganti repository in-memory dengan API.
- Update model `Recipe`, `Category`, `User`.

**Acceptance**
- Aplikasi bisa login dan menyimpan token.
- `GET /recipes` berhasil dari emulator.
- Token otomatis dikirim pada request terproteksi.
- Tidak ada lagi data resep hardcoded di repository.

### Fase 5 — UI Android

**Tugas**
- ViewModel + UiState.
- Home, list, detail, favorite, profile, auth, splash.
- Glide URL.
- Loading/error/retry.
- Kategori dari API + mapping ikon.
- Edit profil.
- Logout API + clear token.
- Handling 401.

**Acceptance**
- Semua layar memakai data backend.
- Search dan filter kategori berfungsi.
- Favorit bertahan setelah restart.
- Gambar dari server tampil.
- Error jaringan tidak membuat layar kosong.
- Logout kembali ke login.

### Fase 6 — Pengujian dan E2E

**Tugas**
- Feature test backend.
- Unit test mapper/SessionManager Android.
- MockWebServer test.
- Manual E2E di emulator.
- Perbaiki bug integrasi.

**Acceptance**
- `php artisan test` lulus.
- `bash gradlew test` lulus.
- Checklist E2E §14 lulus.
- Tidak ada error 500 pada alur utama.

### Fase 7 — Dokumentasi dan kebersihan

**Tugas**
- Update `README.md` proyek (bukan README Laravel default).
- Update `AGENTS.md` jika ada perubahan alur.
- Hapus data dummy yang tidak terpakai.
- Catat kredensial demo di dokumentasi lokal.
- Buat `docs/planning/` dan simpan dokumen ini.

**Acceptance**
- Developer baru bisa menjalankan backend + Android dari dokumentasi.
- Tidak ada file dummy/legacy yang membingungkan.

---

## 14. Checklist E2E

### Auth
- [ ] Register user baru berhasil.
- [ ] Login user demo berhasil.
- [ ] Token tersimpan setelah aplikasi ditutup.
- [ ] Logout menghapus token dan kembali ke login.
- [ ] Password salah menampilkan pesan.
- [ ] Email duplikat saat register menampilkan 422.

### Resep
- [ ] Home menampilkan unggulan, kategori, populer.
- [ ] Search “nasi” menampilkan hasil relevan.
- [ ] Filter kategori menampilkan resep yang benar.
- [ ] Detail menampilkan gambar, waktu, porsi, difficulty, bahan, langkah.
- [ ] Resep tanpa gambar memakai placeholder.
- [ ] `view_count` bertambah setelah detail dibuka.

### Favorit
- [ ] Tambah favorit dari home/list/detail.
- [ ] Favorit muncul di tab Favorit.
- [ ] Hapus favorit dari tab Favorit.
- [ ] Favorit tetap ada setelah restart.
- [ ] Favorit tidak bisa diakses tanpa token.

### Admin
- [ ] Admin login dengan akun `is_admin`.
- [ ] User biasa tidak bisa membuka `/admin`.
- [ ] Tambah resep + gambar muncul di Android.
- [ ] Edit resep mengubah data di Android.
- [ ] Hapus resep hilang dari Android.
- [ ] Tambah/edit kategori dengan slug.
- [ ] Dashboard menampilkan angka nyata.
- [ ] Hapus kategori yang masih punya resep ditolak.

### Error
- [ ] Backend mati → Android menampilkan error + retry.
- [ ] Token kadaluarsa → diarahkan ke login.
- [ ] 404 resep → pesan yang jelas.
- [ ] Upload gambar > 2 MB ditolak.

---

## 15. Risiko dan Mitigasi

| Risiko | Dampak | Mitigasi |
|---|---|---|
| `pdo_sqlite` tidak ada | Migration/query gagal | Pasang driver sebelum fase 1 |
| `APP_KEY` kosong | Session/test gagal | `php artisan key:generate` |
| `public/storage` belum ada | Gambar 404 | `php artisan storage:link` |
| URL gambar memakai `localhost` | Emulator tidak bisa load | Pakai `asset()`/host request atau IP yang benar |
| HTTP diblokir Android | Request gagal | Network security config + cleartext dev |
| `local.properties` Windows | Gradle gagal | Hapus/isi ulang path SDK |
| `gradlew` tidak executable | Build gagal | `chmod +x gradlew` |
| Token disimpan plain | Risiko keamanan | `EncryptedSharedPreferences` |
| Data lama `time` string | Migrasi gagal | Backfill bertahap + fallback |
| `ingredients` text lama | JSON invalid | Parser per baris + validasi |
| Admin/user satu tabel | Salah akses | Middleware `is_admin` + test |
| Scope melebar | Pekerjaan tidak selesai | Ikuti fase; lupa password/settings di luar scope |
| Gambar besar | Storage penuh | Validasi max 2 MB, kompresi opsional |
| Favorit duplikat | Data ganda | Unique constraint + `firstOrCreate` |

---

## 16. Keputusan yang Diusulkan

| Topik | Rekomendasi | Alasan |
|---|---|---|
| Tabel admin | Satu `users` + `is_admin` | Sederhana, tidak duplikasi auth |
| Format bahan/langkah | JSON array | Cocok dengan `List<String>` |
| Resep populer | `view_count` | Deterministik dan mudah |
| Resep unggulan | `is_featured` | Dikurasi admin |
| API version | `/api/v1` | Aman untuk perubahan berikutnya |
| Auth Android | Sanctum token | Standar Laravel, ringan |
| Gambar | Disk `public` lokal | Cukup untuk demo; S3 bisa nanti |
| Pagination | 20 per halaman | Standar; Android bisa load more |
| Profil | Edit nama/email + avatar opsional | String dan layout sudah ada |
| Lupa password | Di luar scope | Butuh konfigurasi email |
| Settings | Di luar scope | Belum ada layar/endpoint |
| Compose | Tidak dipakai untuk layar baru | Konsisten dengan XML/ViewBinding yang ada |

---

## 17. Definition of Done

Integrasi dianggap selesai jika:

1. Backend memiliki API `/api/v1` yang terdokumentasi dan teruji.
2. Android tidak lagi memakai `RecipeRepository`/`UserRepository` in-memory.
3. Register/login/logout berjalan dan token bertahan.
4. Home, search, kategori, detail, favorit, dan profil memakai backend.
5. Gambar resep berasal dari server.
6. Admin dapat mengelola resep/kategori/user dan perubahannya terlihat di Android.
7. Favorit tersimpan di database dan bertahan setelah restart.
8. Error 401/404/422/500 ditangani dengan UI yang jelas.
9. `php artisan test` dan `bash gradlew test` lulus.
10. Checklist E2E §14 lulus.
11. Dokumentasi setup ada di repo.

---

## 18. Lampiran: Peta File yang Akan Berubah

### Backend

```text
routes/api.php                                  (baru)
bootstrap/app.php                               (registrasi api)
app/Http/Controllers/Api/V1/AuthController.php  (baru)
app/Http/Controllers/Api/V1/RecipeController.php
app/Http/Controllers/Api/V1/CategoryController.php
app/Http/Controllers/Api/V1/FavoriteController.php
app/Http/Requests/Api/*                         (baru)
app/Http/Resources/*                            (baru)
app/Http/Middleware/EnsureUserIsAdmin.php       (baru)
app/Models/User.php                             (HasApiTokens, is_admin)
app/Models/Recipe.php                           (cast, fillable, relasi)
app/Models/Category.php                         (slug)
app/Models/Favorite.php                         (baru)
database/migrations/*                           (baru/ubah)
database/factories/RecipeFactory.php            (baru)
database/factories/CategoryFactory.php          (baru)
database/seeders/DatabaseSeeder.php             (14 resep + admin)
app/Http/Controllers/AdminController.php        (auth nyata)
app/Http/Controllers/UserController.php         (DB nyata)
resources/views/admin/*                         (field baru)
resources/views/layouts/admin.blade.php         (Vite)
resources/views/admin/login.blade.php           (Vite)
resources/css/admin.css                         (baru)
vite.config.js                                  (input admin.css)
tests/Feature/Api/*                             (baru)
tests/Feature/Admin/*                           (baru)
```

### Android

```text
app/build.gradle.kts                            (deps, buildConfig)
gradle/libs.versions.toml                       (versi deps)
app/src/main/AndroidManifest.xml                (INTERNET)
app/src/main/res/xml/network_security_config.xml (baru)
app/src/main/java/.../model/Recipe.kt           (imageUrl, field baru)
app/src/main/java/.../model/Category.kt         (baru)
app/src/main/java/.../model/User.kt             (tanpa password)
app/src/main/java/.../data/network/*            (baru)
app/src/main/java/.../data/dto/*                (baru)
app/src/main/java/.../data/mapper/*             (baru)
app/src/main/java/.../data/local/SessionManager.kt (baru)
app/src/main/java/.../data/RecipeRepository.kt  (API)
app/src/main/java/.../data/UserRepository.kt    (API)
app/src/main/java/.../ui/**/*ViewModel.kt       (baru)
app/src/main/java/.../ui/**/*Fragment.kt        (observe state)
app/src/main/java/.../ui/auth/*Activity.kt      (API)
app/src/main/java/.../ui/splash/SplashActivity.kt (token)
app/src/main/res/layout/*                       (loading/error)
app/src/test/java/...                           (unit test)
app/src/androidTest/java/...                    (instrumented test)
```

### Dokumentasi

```text
docs/planning/INTEGRATION_PLAN.md               (dokumen ini)
README.md                                       (setup proyek)
AGENTS.md                                       (update alur)
```

---

## 19. Lokasi Dokumen

Dokumen ini tersimpan di:

```text
/home/marcille/Downloads/ukom 2k26/MasakAja/docs/planning/INTEGRATION_PLAN.md
```

Salinan perencanaan juga tersedia di:

```text
/home/marcille/.opencode/plan/2026-11-29-masakaja-integration-plan.md
```

Implementasi dimulai dari Fase 0.
