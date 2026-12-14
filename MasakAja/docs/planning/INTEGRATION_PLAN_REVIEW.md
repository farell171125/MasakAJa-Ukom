# Review Mendalam — `INTEGRATION_PLAN.md`

- **Tanggal review:** 29 November 2026
- **Objek:** `docs/planning/INTEGRATION_PLAN.md`
- **Metode:** pembacaan seluruh kode backend & Android, `php artisan route:list`, `php artisan test`, `php artisan migrate`, pemeriksaan modul PHP, isi SQLite, dan `Route::has()` lewat tinker.
- **Status:** review saja; tidak ada perubahan kode aplikasi.

---

## 0. Ringkasan Penilaian

Plan ini **di atas rata-rata**: struktur fase jelas, kontrak API konkret, dan sebagian besar temuan awal benar. Dari 28 fakta di §2.3, **26 terverifikasi persis**, 1 kurang lengkap, dan 1 tidak menangkap bug yang lebih besar.

Namun, jika dieksekusi harfiah, implementasi akan **gagal di beberapa titik** karena plan melewatkan bug yang sudah ada di kode saat ini dan beberapa jebakan teknis Laravel/PHP/Android:

| Tingkat | Jumlah | Contoh |
|---|---|---|
| Blocker (kode saat ini sudah rusak) | 3 | Nama route admin tidak cocok; `show` hilang di 3 resource; redirect `auth` ke route `login` yang tidak ada |
| High (akan gagal saat integrasi) | 5 | JSON tidak dipaksa; `PUT` multipart; konflik `/recipes/featured`; kategori Android hardcoded; seeder tanpa gambar |
| Medium (kualitas/keputusan) | 6 | Strategi migrasi vs backfill; `view_count` di GET; CSS admin; tipe argumen navigasi; token storage; `is_favorite` efisien |

**Verdict:** terima plan sebagai baseline, tetapi tambahkan **K1–K14** di bawah sebelum Fase 0 dimulai. Tanpa itu, Fase 3 dan Fase 4 hampir pasti gagal.

---

## 1. Verifikasi Klaim Penting

| # | Klaim plan | Hasil | Bukti |
|---|---|---|---|
| 1 | Hanya route web/admin | ✅ | `routes/` hanya `web.php` + `console.php`; 26 route |
| 2 | Tidak ada Sanctum | ✅ | `composer.json` tidak memuatnya; `sanctum` di lock hanya dev-dep Collision |
| 3 | Auth admin dummy | ✅ | `AdminController.php:21-25` |
| 4 | Hanya dashboard cek session | ✅ | `AdminController.php:30-34` |
| 5 | User admin hardcoded | ✅ | `UserController.php:9-13` |
| 6 | Statistik hardcoded | ✅ | `AdminController.php:37-41` |
| 7 | Seeder tanpa resep | ✅ | DB nyata: resep **0**, kategori **4**, user **1** |
| 8 | `time` string | ✅ | migrasi `2026_10_02_000002:16` |
| 9 | Tidak ada servings/difficulty/featured/favorit | ✅ | migrasi resep |
| 10 | Bahan/langkah text | ✅ | migrasi resep |
| 11 | Gambar path | ✅ | `RecipeController.php:26` |
| 12 | Route `show` tanpa method | ⚠️ **Kurang lengkap** | Bukan hanya resep: `categories.show` dan `users.show` juga tidak ada |
| 13 | CSS admin tidak ada | ✅ | `public/css/app.css` tidak ada, `public/build` tidak ada |
| 14 | Vite hanya di welcome | ✅ | `welcome.blade.php:15` |
| 15 | 14 resep hardcoded | ✅ | `RecipeRepository.kt` berisi 14 `Recipe(...)` |
| 16 | User hardcoded | ✅ | `UserRepository.kt`: 3 user, password plaintext |
| 17 | Gambar drawable | ✅ | `imageResId`; Glide `.load(recipe.imageResId)` |
| 18 | Kategori enum ID tetap | ✅ | `model/Recipe.kt:32-37` |
| 19 | Tidak ada layer jaringan | ✅ | tidak ada Retrofit/OkHttp/coroutines |
| 20 | Tidak ada izin INTERNET | ✅ | `AndroidManifest.xml` |
| 21 | Tidak ada buildConfig/base URL | ✅ | `app/build.gradle.kts:39-42` |
| 22 | SDK path Windows | ✅ | `local.properties` |
| 23 | `gradlew` tidak executable | ✅ | `-rw-rw-r--` |
| 24 | `APP_KEY` kosong | ✅ | `.env`; `php artisan test` gagal `MissingAppKeyException` |
| 25 | `pdo_sqlite` tidak ada | ✅ | `php -m`: hanya `PDO`, `pdo_pgsql`; `migrate` → "could not find driver" |
| 26 | Test placeholder | ✅ | hanya `ExampleTest` |
| 27 | Profil TODO | ✅ | `ProfileFragment.kt:45-58` |
| 28 | Lupa password toast | ✅ | `LoginActivity.kt:42-44` |

Fakta tambahan yang belum tercatat plan: database SQLite **sudah berisi 4 kategori dan 1 user** (0 resep). Artinya §7.3 "backfill data lama" praktis tidak diperlukan.

---

## 2. Temuan Kritis (Blocker) yang Belum Ada di Plan

### K1. Nama route admin salah → panel admin 500 (paling penting)

`routes/web.php` memakai `Route::prefix('admin')->group(...)` dengan `Route::resource('recipes', ...)` **tanpa** `->name('admin.')`. Hasil `php artisan route:list`:

```
admin/recipes  recipes.index   ← nama sebenarnya
```

Tetapi semua view memanggil nama ber-prefix:

- `components/sidebar.blade.php:5-7` → `route('admin.recipes.index')`, `admin.categories.index`, `admin.users.index`
- `admin/recipes.blade.php` → `admin.recipes.create/edit/destroy`
- `admin/categories.blade.php`, `category-form.blade.php`, `recipe-form.blade.php` → `admin.categories.*`, `admin.recipes.*`

Verifikasi:

```text
Route::has('admin.recipes.index')    => false
Route::has('recipes.index')          => true
Route::has('admin.categories.index') => false
Route::has('categories.index')       => true
Route::has('admin.users.index')      => false
```

Karena `dashboard.blade.php` meng-extend layout yang meng-include sidebar, **halaman dashboard pun akan melempar `RouteNotFoundException`** setelah login. Plan §10 sama sekali tidak menyebut ini, padahal Fase 3 dianggap "admin beres".

**Perbaikan yang disarankan (pilih satu):**

1. Terapkan nama ber-prefix pada resource dan hapus prefix manual dari route eksplisit:
   ```php
   Route::prefix('admin')->name('admin.')->group(function () {
       Route::get('/login', [AdminController::class, 'login'])->name('login');
       Route::post('/login', [AdminController::class, 'authenticate'])->name('authenticate');
       Route::get('/dashboard', [AdminController::class, 'dashboard'])->name('dashboard');
       Route::post('/logout', [AdminController::class, 'logout'])->name('logout');
       // resource otomatis menjadi admin.recipes.*
   });
   ```
2. Atau tambahkan `->names('admin.recipes')`, `->names('admin.categories')`, `->names('admin.users')` pada masing-masing resource.

Tambahkan feature test yang memanggil `route()` untuk semua nama ini.

### K2. `show` hilang di tiga resource (bukan satu)

`route:list` mendaftarkan:

```
admin/categories/{category}  categories.show  → CategoryController@show (tidak ada)
admin/recipes/{recipe}       recipes.show     → RecipeController@show    (tidak ada)
admin/users/{user}           users.show       → UserController@show     (tidak ada)
```

Plan §2.3 #12 dan §3.2 hanya menyebut resep. Klik/akses langsung URL tersebut menghasilkan 500.

**Perbaikan:** tambahkan `show` untuk ketiganya, atau ubah ketiga resource menjadi `->except(['show'])` (paling cepat untuk panel admin).

### K3. Request API tidak akan mengembalikan JSON 401/422 tanpa penanganan khusus

Dua hal yang harus dipaksa:

1. **Header `Accept: application/json`** dari Android. Tanpa ini `expectsJson()` false.
2. **`shouldRenderJsonWhen`** untuk semua `/api/*` di `bootstrap/app.php`:
   ```php
   ->withExceptions(function (Exceptions $exceptions) {
       $exceptions->shouldRenderJsonWhen(
           fn ($request) => $request->is('api/*') || $request->expectsJson()
       );
   })
   ```

Tanpa ini, `ValidationException` dan `AuthenticationException` bisa menghasilkan redirect, bukan 401/422 JSON. Lebih berbahaya: `AuthenticationException` non-JSON melakukan `redirect()->guest(route('login'))` — dan route `login` **tidak ada** (yang ada `admin.login`), sehingga muncul error/500, bukan 401.

**Tambahan:** setelah admin memakai middleware `auth`, atur redirect-nya:
```php
Authenticate::redirectUsing(fn () => route('admin.login'));
```

### K4. `PUT /me` dengan upload avatar tidak akan terbaca di PHP

PHP hanya mem-parse `multipart/form-data` untuk `POST`. Jika plan §8.2 diimplementasikan sebagai `PUT /me` multipart dari Retrofit, `$request->file('avatar')` akan `null` tanpa error.

**Perbaikan:** pakai `POST /me` + `_method=PUT` (Retrofit `@Multipart @POST("me")` dengan part `_method=PUT`), atau pisahkan `POST /me/avatar`. Tulis eksplisit di kontrak API.

---

## 3. Temuan High (akan menggagalkan integrasi)

### K5. Konflik route `/recipes/featured`, `/recipes/popular`, `/recipes/{recipe}`

`{recipe}` akan menangkap string `featured` jika urutannya salah. Plan sudah menaruh `featured`/`popular` lebih dulu di tabel §8.1, tetapi ini rapuh.

**Perbaikan (pilih salah satu):**

- Definisikan route statis **sebelum** route dinamis, dan tambahkan `->whereNumber('recipe')`.
- Lebih aman: jadikan satu endpoint `GET /recipes?featured=1` dan `GET /recipes?sort=popular`, menghapus dua route statis.

### K6. Kategori Android tidak benar-benar berasal dari repository

Plan menyiratkan kategori sudah mengalir dari repository (`getAllCategories()`), tetapi:

- `CategoryAdapter.kt:17` memakai `Category.values().toList()` — **tidak menerima list**.
- `ItemCategory` memetakan ikon lewat `when (category)` pada enum, bukan `slug`.
- `RecipeListFragment` memakai `Category.values().find { it.id == categoryId }`.
- `nav_graph.xml:31-34` mendefinisikan `categoryId` sebagai **integer**, sedangkan plan §11.4 mendefinisikan `getRecipes(categorySlug: String?)`.

**Perbaikan:** putuskan satu identitas kategori dan konsisten:

- Opsi A (rekomendasi): tetap pakai `categoryId: Int` di navigasi + API filter `category` menerima ID **atau** slug. Android mapping ikon lewat `slug` dari DTO.
- Opsi B: ubah argumen navigasi menjadi `categorySlug: String`, dan semua pemanggil ikut berubah.

Apa pun pilihannya, `CategoryAdapter` harus diubah menjadi `ListAdapter<Category>` dengan konstruktor `(categories)`.

### K7. Seeder 14 resep tanpa gambar → checklist E2E gambar gagal

Plan meminta seeder berisi 14 resep, dan E2E memeriksa gambar tampil dari server. Tidak ada langkah menyiapkan file gambar.

**Perbaikan:** salin empat drawable Android yang ada (`food_traditional.png`, `food_fastfood.jpeg`, `food_drink.jpeg`, `food_dessert.png`) ke `storage/app/public/products/`, lalu isi `image_path` di seeder. Atau eksplisit tetapkan bahwa sebagian resep `image_path = null` untuk menguji placeholder, dan sisanya memakai gambar contoh.

### K8. Strategi migrasi bertentangan: `migrate:fresh` vs "backfill"

- §12.1 memakai `migrate:fresh --seed`.
- §13 Fase 1 meminta "Backfill data lama".
- §7.3 meminta parsing `time` lama dan pemecahan `ingredients`.

Dengan **0 resep** di database, backfill tidak relevan. Pilih satu strategi dan hapus yang lain:

- **Rekomendasi untuk demo:** ubah langsung migrasi asli (`create_recipes_table`, `create_categories_table`) karena DB masih throwaway. Lebih sedikit file, lebih mudah dibaca.
- Jika ingin aman untuk deploy: tambah migrasi `alter` terpisah dan jalankan `php artisan migrate` (bukan fresh).

### K9. `GET /recipes/{id}` menaikkan `view_count` (side effect pada GET)

Setiap refresh/retry/recomposition Android akan menambah hitungan. Ini membuat "populer" mudah terdistorsi dan mempersulit test.

**Perbaikan:** minimal throttle per pengguna/IP, atau pindahkan ke `POST /recipes/{id}/view` yang dipanggil sekali per pembukaan detail. Jika tetap di GET, tulis eksplisit di test bahwa satu panggilan = +1.

### K10. `is_favorite` per daftar resep butuh auth opsional + query efisien

- Endpoint publik tetap harus bisa diakses guest; gunakan `$request->user('sanctum')` (tanpa middleware wajib) atau route dengan `auth:sanctum` opsional.
- Untuk list, hindari N+1: gunakan `withExists(['favorites as is_favorite' => fn ($q) => $q->where('user_id', $userId)])` atau ambil ID favorit sekali lalu map.

---

## 4. Temuan Medium & Keputusan yang Perlu Ditegaskan

### K11. CSS admin: Vite bukan satu-satunya jalan

Fakta: `resources/css/app.css` **sudah berisi** gaya admin (`/* Admin Styles */`, `.admin-container`, `.sidebar`, `.login-container`, total 179 baris) **plus** `@import 'tailwindcss'`.

Plan §10.6 menyarankan split ke `admin.css` + Vite. Itu benar tetapi menambah prasyarat `npm install` + build/dev server agar admin tampil.

**Alternatif lebih murah untuk demo:** buat `public/css/app.css` langsung (copy gaya admin), tanpa build step. Jika tetap Vite, jangan lupa:

1. `resources/css/admin.css` tanpa `@import 'tailwindcss'` (agar tidak memproses ulang),
2. daftarkan di `vite.config.js` input,
3. ganti `<link>` menjadi `@vite('resources/css/admin.css')`,
4. `npm install && npm run build`.

### K12. `RecipeController::validated()` mengirim `UploadedFile` ke `Recipe::create()`

`$request->validate([... 'image' => ...])` mengembalikan array termasuk `image` (objek file). Array itu diteruskan ke `Recipe::create($data)`. Saat ini tidak error karena `image` tidak ada di `$fillable` dan model membuang atribut tak terisi secara diam-diam. Ini akan menjadi bug jika nanti `Model::preventSilentlyDiscardingAttributes()` diaktifkan.

**Perbaikan:** `unset($data['image'])` sebelum `create/update`, lalu set `image_path` terpisah. Lakukan juga untuk `is_featured`/field baru.

### K13. Jangan pakai `Storage::url()` untuk gambar

`APP_URL=http://localhost`. `Storage::disk('public')->url(...)` akan menghasilkan `http://localhost/storage/...` yang tidak bisa diakses emulator. Plan sudah benar memilih `asset('storage/'.$path)` karena mengikuti host request. Tegaskan larangan `Storage::url()` kecuali `APP_URL` disetel ke host yang benar.

### K14. Sanctum: gunakan `php artisan install:api`

Laravel 12.48 menyediakan `install:api` (terverifikasi ada). Ini membuat `routes/api.php`, mendaftarkan `api:` di `bootstrap/app.php`, dan memasang Sanctum sekaligus — lebih sedikit langkah manual dan lebih kecil risiko lupa registrasi.

Untuk middleware admin, jangan lupa alias di `bootstrap/app.php`:
```php
$middleware->alias(['admin' => EnsureUserIsAdmin::class]);
```

### K15. `EncryptedSharedPreferences`

Plan §9.1 mewajibkan, §11.1 menyebut "opsional". Tegaskan. Untuk demo, `SharedPreferences` biasa sudah cukup; jika tetap memakai `androidx.security:security-crypto`, catat bahwa library ini sudah lama tidak aktif dikembangkan dan bisa menimbulkan masalah di perangkat tertentu. Alternatif: DataStore + enkripsi manual, atau terima risiko pada demo lokal.

### K16. `.kilo/` worktree duplikat

`MasakAja_backend/masakaja-web/.kilo/worktrees/flame-astronomy/` berisi skeleton Laravel duplikat. Jangan jalankan perintah dari sana dan jangan sertakan dalam pencarian/refactor. Ini sudah ada di `AGENTS.md`, tetapi plan tidak menyebut, sehingga mudah tersesat saat implementasi.

---

## 5. Review Desain per Area

### Database

- Skema §7 sudah tepat: JSON array untuk bahan/langkah, `cooking_time` int, `servings`, `difficulty`, `is_featured`, `view_count`, `favorites` unik.
- Tambahan yang perlu ditulis: cast model (`ingredients` => `array`, `steps` => `array`, `is_featured` => `bool`), dan accessor `image_url`/`avatar_url`.
- Index `(is_featured, created_at)` bagus; tambahkan index `recipes.category_id` (sudah otomatis via FK) dan `favorites.user_id`.
- `restrictOnDelete` untuk kategori sudah ada; `cascadeOnDelete` untuk favorites tepat.
- Tidak perlu tabel admin terpisah; `is_admin` cukup untuk skala demo.

### API

- Envelope `data`/`meta` konsisten. Pagination memakai `Resource::collection(...->paginate())` sudah menghasilkan `data` + `meta` + `links`; pastikan Android hanya membaca `data` + `meta`.
- Tambahkan `per_page` clamp dan validasi `sort in latest,popular`.
- Search `LIKE` cukup untuk SQLite/MySQL demo; sebutkan batasannya.
- `difficulty_label` boleh tetap ada untuk kemudahan UI, tetapi Android bisa memetakan sendiri; jangan duplikasi logika di dua tempat tanpa alasan.
- Error format: 422 standar Laravel sudah cocok. Pastikan 404 model binding juga JSON (lihat K3).
- Rate limit login: `throttle:6,1`; tulis di route, bukan hanya di narasi.

### Auth

- Sanctum token + `device_name` tepat.
- Admin session: tambahkan `session()->regenerate()` setelah login dan `invalidate()` saat logout; ubah logout menjadi POST.
- Cegah `is_admin` diisi dari register/update; plan sudah menyebut.
- Untuk admin, `Auth::attempt` lalu cek `is_admin`; jika bukan admin, `Auth::logout()` dan kembalikan error. Plan menyebut cek, tetapi tidak menyebut logout saat gagal.

### Admin

- Selain K1/K2, `UserController` masih stub total: `create` mengembalikan `null`, `store/edit/update/destroy` kosong. Plan §10.4 sudah merencanakan, tetapi Fase 3 harus mencakup semua method ini.
- Dashboard sebaiknya juga menampilkan 5 resep terbaru/terpopuler (opsional, plan sudah menyebut).
- Tambahkan pencarian/pagination user sesuai plan.
- Pastikan `admin/users` menampilkan status admin dan mencegah penghapusan diri sendiri/admin terakhir (plan sudah menyebut).

### Android

- Model domain §11.2 tepat, tetapi `isFavorite` harus konsisten: API mengirim `is_favorite`, adapter saat ini membaca `recipe.isFavorite`. Dengan data class immutable, gunakan `copy(isFavorite = ...)` di ViewModel atau simpan state favorit terpisah.
- `RecipeDetailFragment` saat ini memutasi `recipe.isFavorite`; harus disesuaikan.
- `FavoriteFragment` selalu menampilkan pesan "dihapus" — bukan bug integrasi, tetapi perbaiki saat menyentuh file.
- Navigasi: putuskan ID vs slug (K6).
- `SplashActivity` menunggu 2,5 detik tetap; gabungkan dengan validasi token/`/me` agar tidak menambah waktu tunggu.
- Semua pemanggilan repository saat ini sinkron di main thread; setelah jaringan, wajib `suspend` + `viewModelScope`.
- Tambahkan `android:networkSecurityConfig` di `<application>`; membuat file XML saja tidak cukup.
- Tambahkan `Accept: application/json` di `AuthInterceptor`/header default OkHttp.

---

## 6. Koreksi terhadap Rencana Fase

### Fase 0 — tambahan

- Perbaiki nama route admin (K1) dan `show` (K2) — ini bisa masuk Fase 0 atau 3, tetapi jangan ditunda sampai setelah API.
- Putuskan strategi CSS (K11) sebelum menyentuh layout.
- Catat `pdo_sqlite` harus dipasang; tanpa itu `migrate` dan test berbasis DB gagal.
- `php artisan test` **lulus setelah** `key:generate` (terverifikasi: 2 passed), tetapi test baru yang memakai DB tetap butuh `pdo_sqlite`.

### Fase 1 — tambahan

- Tetapkan pilihan migrasi (rewrite vs alter) dan hapus bagian backfill jika memilih fresh.
- Tambahkan `CategoryFactory`, `RecipeFactory`, dan gambar seeder (K7).
- Tambahkan cast & accessor di model sejak awal.

### Fase 2 — tambahan

- `shouldRenderJsonWhen` + `Accept` (K3).
- Urutan route / `whereNumber` (K5).
- Auth opsional untuk `is_favorite` (K10).
- Kebijakan `view_count` (K9).
- `POST /me` + `_method=PUT` untuk avatar (K4).

### Fase 3 — tambahan

- Semua di K1, K2, K11.
- `session()->regenerate()` / `invalidate()`.
- Rate limit login admin.
- Feature test nama route dan akses non-admin.

### Fase 4 — tambahan

- Header `Accept`.
- `android:networkSecurityConfig` di manifest.
- Keputusan penyimpanan token (K15).
- Hapus total data dummy *setelah* repository API berfungsi, bukan sebelumnya (agar build tetap bisa jalan selama transisi).

### Fase 5 — tambahan

- `CategoryAdapter` menerima list; mapping ikon via `slug`.
- Argumen navigasi konsisten (K6).
- State favorit immutable.

### Fase 6 — tambahan test

- 401 JSON tanpa token, 422 JSON validasi, 404 JSON.
- Favorit idempoten (`POST` dua kali → tetap satu).
- `view_count` bertambah sesuai kebijakan.
- `image_url` mengikuti host request (mis. `10.0.2.2`).
- Admin non-admin ditolak (403/redirect).
- MockWebServer: 401 → token dihapus; 500 → state error + retry.

---

## 7. Estimasi & Risiko

Estimasi kasar untuk satu developer yang menguasai Laravel + Android:

| Fase | Estimasi |
|---|---|
| 0 | 0,5 hari |
| 1 | 0,5–1 hari |
| 2 | 1,5–2 hari |
| 3 | 1–1,5 hari |
| 4 | 1–1,5 hari |
| 5 | 2–3 hari |
| 6 | 1–1,5 hari |
| 7 | 0,5 hari |
| **Total** | **±8–11 hari kerja** |

Risiko terbesar bukan teknis, melainkan **scope**: plan sudah benar mengecualikan lupa password dan settings. Pertahankan itu. Risiko teknis terbesar adalah environment (`pdo_sqlite`, `APP_KEY`, `npm` build) dan refactor UI Android yang menyentuh hampir semua fragment.

---

## 8. Keputusan yang Harus Diambil Sebelum Mulai

1. **CSS admin:** Vite (`npm run build`) atau `public/css/app.css` langsung?
2. **Migrasi:** rewrite migrasi asli (fresh, disarankan untuk demo) atau migrasi `alter` + backfill?
3. **Identitas kategori:** `categoryId` (Int) atau `categorySlug` (String) di navigasi Android?
4. **Penyimpanan token:** `EncryptedSharedPreferences` atau `SharedPreferences` biasa?
5. **Sumber gambar seeder:** salin drawable Android, atau sediakan aset lain?
6. **`view_count`:** di `GET` detail (dengan throttle) atau endpoint `POST` terpisah?

---

## 9. Verdict

Plan **layak dipakai** sebagai dokumen induk. Yang perlu dilakukan bukan menulis ulang, melainkan:

1. Menambahkan **K1–K3** sebagai blocker yang harus diselesaikan lebih dulu (kode admin saat ini benar-benar 500).
2. Menambahkan **K4–K7** ke Fase 2/4/5 agar kontrak API dan perubahan Android konsisten.
3. Menegaskan **K8–K15** sebagai keputusan, bukan catatan opsional.
4. Menambahkan test untuk route, JSON error, favorit idempoten, dan admin authorization.

Dengan koreksi itu, target §17 (Definition of Done) realistis dicapai.

---

## Lampiran — Perintah Verifikasi yang Dijalankan

```bash
php artisan route:list --except-vendor        # 26 route; nama resource tanpa prefix admin
php artisan test                              # gagal MissingAppKeyException
php artisan migrate --force                   # gagal "could not find driver" (sqlite)
php -m | grep -iE "pdo|sqlite"                # hanya PDO + pdo_pgsql
sqlite3 database/database.sqlite ".tables"    # 4 kategori, 1 user, 0 resep
php artisan tinker --execute="Route::has('admin.recipes.index')"   # false
php artisan list | grep install:api           # tersedia
APP_KEY=... php artisan test                  # 2 passed setelah key diisi
```
