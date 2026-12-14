# Rencana Peningkatan UI/UX Panel Admin MasakAja

- **Tanggal:** 29 November 2026
- **Lingkup:** `MasakAja_backend/masakaja-web/resources/views/**`, `public/css/app.css`, komponen Blade admin
- **Status:** Dokumen perencanaan + crosscheck + eksekusi (29 November 2026); lihat §17 (pra-eksekusi) dan §18 (hasil)
- **Lokasi target di repo:** `docs/planning/ADMIN_UIUX_PLAN.md`
- **Sumber kebenaran:** pembacaan langsung view admin, `public/css/app.css`, controller, route, dan `docs/` yang sudah ada

> **Catatan crosscheck:** §17 memverifikasi ulang seluruh temuan sebelum eksekusi dan mencatat regresi dari refactor yang belum selesai. §18 mencatat hasil eksekusi, bukti verifikasi, dan sisa pekerjaan.

---

## 1. Ringkasan Eksekutif

Panel admin MasakAja **sudah berfungsi secara fungsional**. Crosscheck sebelumnya (`docs/planning/INTEGRATION_CROSSCHECK.md` §8) membuktikan seluruh CRUD, validasi, autentikasi, dan upload berjalan lewat pengujian HTTP nyata.

Masalahnya bukan pada fungsi, melainkan pada **lapisan pengalaman pengguna**. Dari audit ini ditemukan **35 temuan**, dengan distribusi:

| Tingkat | Jumlah | Dampak |
|---|---|---|
| P0 — kritis | 10 | Risiko kehilangan data, aksesibilitas gagal, admin tidak bisa dipakai di layar kecil |
| P1 — penting | 15 | Alur lambat, informasi sulit dipindai, feedback lemah |
| P2 — polish | 10 | Konsistensi visual, performa, maintainability |

Tiga temuan paling berdampak:

1. **Tidak ada konfirmasi hapus** di tiga halaman — satu klik menghapus resep beserta file gambarnya secara permanen.
2. **Nol `@media` query** di CSS — panel admin tidak dapat dipakai di tablet/HP.
3. **Kontras teks gagal WCAG AA** — putih di atas `#FF9800` hanya 2,2:1 (standar minimum 4,5:1).

Target akhir: panel admin yang aman dari salah klik, dapat dipakai di semua ukuran layar, lolos WCAG 2.1 AA untuk elemen inti, dan mempercepat pekerjaan pengelolaan konten.

---

## 2. Hubungan dengan Dokumen Lain

Dokumen ini **melengkapi**, bukan menggantikan, dokumen yang sudah ada.

| Dokumen | Isi | Hubungan |
|---|---|---|
| `docs/planning/INTEGRATION_PLAN.md` | Rencana integrasi backend–Android | Selesai dieksekusi; menjadi konteks arsitektur |
| `docs/planning/INTEGRATION_CROSSCHECK.md` | Audit fungsional + regresi | §8 membuktikan admin **berfungsi**; dokumen ini mengaudit **pengalamannya** |
| `docs/planning/INTEGRATION_STATUS.md` | Status implementasi | Menjadi baseline fitur yang sudah ada |
| `docs/planning/INTEGRATION_PLAN_REVIEW.md` | Review rencana integrasi | Tidak bersinggungan langsung |
| `docs/API.md` | Kontrak API `/api/v1` | Menjadi acuan konsistensi label & format data |
| **Dokumen ini** | **Peningkatan UI/UX admin** | Baru |

**Batasan tegas:** dokumen ini **tidak** mengubah kontrak API, skema database, atau alur autentikasi. Semua perubahan bersifat presentasi dan interaksi di sisi Blade/CSS.

---

## 3. Metode Crosscheck

### 3.1 Yang diverifikasi ulang

Karena repo berubah setelah analisis awal (penambahan `scripts/`, `README.md`, `docs/API.md`, dan pembaruan `AGENTS.md`), temuan diverifikasi ulang, bukan disalin dari catatan sebelumnya.

| Pemeriksaan | Perintah | Hasil |
|---|---|---|
| Jumlah view admin | `find resources/views -type f` | 12 file, 519 baris total |
| Media query | `grep -c "@media" public/css/app.css` | **0** |
| Focus indicator | `grep -c "focus-visible" public/css/app.css` | **0** |
| `aria-current` | `grep -rc "aria-current" resources/views/components/` | **0** |
| Ukuran CSS | `wc -l public/css/app.css` | 203 baris |
| Route admin | `php artisan route:list --path=admin` | 20 route, `show` sudah dihapus |
| Batas upload | `cat scripts/php-conf/99-upload.ini` | `upload_max_filesize=8M`, `post_max_size=12M` |
| Validasi gambar | `grep "max:5120" RecipeController.php` | 5 MB (5120 KB) |
| Build frontend | `cat vite.config.js` | Tailwind v4 + Vite aktif, tetapi hanya untuk `welcome.blade.php` |

### 3.2 Perubahan kondisi sejak analisis awal

| Perubahan | Dampak pada rencana |
|---|---|
| `scripts/serve.sh` + `scripts/php-conf/99-upload.ini` (8 MB / 12 MB) | **Temuan baru:** batas upload efektif bergantung cara server dijalankan |
| `AGENTS.md` menegaskan upload maksimal 5 MB | Form menulis "5 MB" hardcoded; perlu diturunkan dari konfigurasi server |
| `README.md` dibuat di root | Perlu ditambahkan rujukan ke dokumen ini |
| `docs/API.md` ada | Label UI admin harus konsisten dengan istilah di API (`cooking_time`, `difficulty`, `is_featured`) |
| `docs/planning/` berisi 4 dokumen | Dokumen ini menjadi dokumen ke-5; penamaan harus jelas agar tidak tertukar |

### 3.3 Kesimpulan crosscheck

**Analisis awal tetap valid.** Tidak ada satu pun temuan P0/P1 yang sudah diperbaiki di kode saat ini — CSS masih 203 baris tanpa media query, sidebar masih tanpa active state, dan tombol hapus masih tanpa konfirmasi.

> **Koreksi (§17):** pernyataan di atas adalah kondisi saat dokumen ditulis. Kondisi repo sekarang sudah berbeda: CSS 1.203 baris dengan 3 media query, sidebar punya active state, dan ada 13 komponen admin — tetapi migrasi view belum selesai. Lihat §17.1–§17.3.

---

## 4. Baseline Terverifikasi

### 4.1 Yang sudah baik (jangan diubah tanpa alasan)

| Aspek | Bukti |
|---|---|
| Autentikasi nyata + middleware `admin` | `routes/web.php:15-26` |
| Logout hanya POST + CSRF | `routes/web.php:18` |
| Resource `show` dihapus (tidak ada route mati) | `routes/web.php:21-23` |
| Validasi server lengkap + pesan kustom | `RecipeController.php:104-130` |
| Proteksi admin terakhir & akun sendiri | `UserController.php:26-37, 62-68` |
| Larangan hapus kategori berisi resep | `CategoryController.php:48-55` |
| Pagination mempertahankan query pencarian | `RecipeController.php:27` (`withQueryString`) |
| `alt` pada gambar | `recipes.blade.php:35`, `recipe-form.blade.php:77` |
| `lang="id"` + `viewport` | `layouts/admin.blade.php:2,5` |
| Judul halaman per-halaman | `@section('title', ...)` di semua view |

### 4.2 Struktur file admin

```text
resources/views/
├── layouts/admin.blade.php              26 baris
├── components/sidebar.blade.php         13 baris
├── components/navbar.blade.php          10 baris
└── admin/
    ├── dashboard.blade.php              74 baris
    ├── recipes.blade.php                63 baris
    ├── recipe-form.blade.php           113 baris
    ├── categories.blade.php             44 baris
    ├── category-form.blade.php          33 baris
    ├── users.blade.php                  51 baris
    ├── user-form.blade.php              47 baris
    ├── login.blade.php                  30 baris
    └── partials/pagination.blade.php    15 baris
```

Tidak ada satu pun Blade component kustom. Semua markup ditulis ulang per halaman, sehingga perbaikan harus dilakukan berulang di 9 tempat.

---

## 5. Temuan P0 — Risiko Data & Akses

### P0-1 · Hapus data tanpa konfirmasi

**Bukti:** `recipes.blade.php:48-52`, `categories.blade.php:29-33`, `users.blade.php:35-39`

Tombol `Hapus` adalah submit form langsung tanpa dialog. `RecipeController@destroy` (`RecipeController.php:77-88`) juga menghapus file gambar dari storage, dan favorit terkait ikut terhapus lewat cascade.

**Dampak:** satu klik salah = data permanen hilang, tanpa undo.

**Rekomendasi:** dialog konfirmasi yang menyebut nama item, dengan tombol destruktif berlabel jelas ("Hapus resep ini") dan fokus awal pada tombol Batal.

**Acceptance:** tidak ada aksi destruktif yang dapat dieksekusi tanpa konfirmasi eksplisit; nama item tampil di dialog; `Esc` membatalkan.

---

### P0-2 · Tidak ada responsif sama sekali

**Bukti:** `public/css/app.css` — 0 `@media`. `.sidebar { width: 250px }` (`app.css:14-20`), `.admin-container { display: flex }` (`app.css:9-12`).

**Dampak:** di layar < 768px sidebar memakan 250px, konten terhimpit, dan tabel 8 kolom (`recipes.blade.php:19-28`) meluber tanpa scroll container.

**Rekomendasi:** breakpoint `900px` untuk collapse sidebar (off-canvas + tombol ☰), dan wrapper `.table-wrap { overflow-x: auto }` untuk semua tabel.

**Acceptance:** seluruh alur CRUD dapat diselesaikan pada lebar 375px; tidak ada konten terpotong; tidak ada scroll horizontal pada level halaman.

---

### P0-3 · Kontras warna gagal WCAG AA

**Bukti:** `app.css:16` (`#4CAF50`), `app.css:54` (`#FF9800`), `app.css:97-105` (`.btn`).

| Elemen | Rasio | Standar | Status |
|---|---|---|---|
| Putih di `#FF9800` (navbar) | 2,2:1 | 4,5:1 | Gagal |
| Putih di `#4CAF50` (sidebar, tombol) | 2,8:1 | 4,5:1 | Gagal |

**Dampak:** teks navbar praktis tidak terbaca di layar terang; tombol utama sulit dibaca pengguna low-vision.

**Rekomendasi:** lihat §7.1 untuk palet pengganti yang tetap mempertahankan identitas hijau–oranye.

**Acceptance:** semua pasangan teks/latar ≥ 4,5:1; diverifikasi dengan DevTools contrast checker.

---

### P0-4 · Error validasi hanya tampil global

**Bukti:** `layouts/admin.blade.php:18-20` menampilkan `$errors->first()` di atas konten. Tidak ada `@error` per field di `recipe-form`, `category-form`, maupun `user-form`.

**Dampak:** pada form resep (113 baris, 8 field), user harus scroll ke atas dan menebak field mana yang salah. Tidak ada `aria-invalid`, tidak ada highlight input.

**Rekomendasi:** komponen `<x-admin.field>` yang merender label, input, hint, dan pesan error, plus `aria-invalid` dan `aria-describedby`.

**Acceptance:** setiap error tampil di sebelah field penyebab; field invalid punya border merah; screen reader mengumumkan error.

---

### P0-5 · Input pencarian tanpa label

**Bukti:** `recipes.blade.php:13`, `users.blade.php:10` — hanya `placeholder`, tanpa `<label>` atau `aria-label`.

**Dampak:** placeholder hilang saat mengetik; screen reader tidak mengenali nama field.

**Rekomendasi:** `<label class="sr-only">` atau `aria-label` eksplisit.

**Acceptance:** setiap input memiliki nama yang dapat dibaca assistive technology.

---

### P0-6 · Hierarki heading rusak

**Bukti:** `navbar.blade.php:2` memakai `<h1>` di semua halaman; konten memakai `<h2>`; `dashboard.blade.php:11,28,52` memakai `<h3>` untuk judul kartu **dan** judul section sekaligus.

**Dampak:** struktur dokumen tidak bermakna; navigasi heading di screen reader kacau.

**Rekomendasi:** satu `<h1>` per halaman (judul halaman di konten), navbar memakai `<span>`/`<p>`, kartu memakai `<h2>`, section memakai `<h2>`.

**Acceptance:** urutan heading tidak melompati level.

---

### P0-7 · Tidak ada focus indicator

**Bukti:** `grep "focus-visible"` → 0 hasil di `public/css/app.css`.

**Dampak:** navigasi keyboard tidak terlihat; panel tidak dapat dipakai tanpa mouse.

**Rekomendasi:** `:focus-visible { outline: 2px solid; outline-offset: 2px }` global, plus gaya khusus untuk `.btn`, link sidebar, dan input.

**Acceptance:** setiap elemen interaktif menampilkan cincin fokus saat dinavigasi dengan Tab.

---

### P0-8 · Login tanpa `autocomplete`

**Bukti:** `login.blade.php:19,23`.

**Dampak:** password manager tidak berfungsi; user harus mengetik manual.

**Rekomendasi:** `autocomplete="username"` pada email, `autocomplete="current-password"` pada password; `user-form.blade.php:25,30` memakai `new-password`.

**Acceptance:** browser menawarkan autofill kredensial tersimpan.

---

### P0-9 · Empty state menyesatkan

**Bukti:** `recipes.blade.php:56` selalu "Belum ada resep." dan `users.blade.php:44` selalu "Tidak ada user.", termasuk ketika pencarian tidak menemukan hasil.

**Dampak:** user mengira data hilang padahal hanya filter yang tidak cocok.

**Rekomendasi:** bedakan dua kondisi — "belum ada data" (dengan CTA tambah) versus "tidak ada hasil untuk '<kata kunci>'" (dengan tombol reset).

**Acceptance:** pesan berubah sesuai konteks; tombol reset mengembalikan daftar penuh.

---

### P0-10 · Batas upload tidak konsisten dengan konfigurasi server

**Bukti (temuan baru dari crosscheck):**
- `recipe-form.blade.php:75` dan `:107` menulis "5 MB" hardcoded.
- `RecipeController.php:116` memakai `max:5120` (5 MB).
- `scripts/php-conf/99-upload.ini` menaikkan batas PHP ke **8 MB**.
- `AGENTS.md` mencatat: `php artisan serve` polos tetap 2 MB.

**Dampak:** jika server dijalankan tanpa `scripts/serve.sh`, gambar 3 MB lolos cek klien (5 MB) tetapi ditolak PHP. Pesan yang muncul berasal dari `$file->getErrorMessage()` (`RecipeController.php:102`) — teknis dan menyebut `upload_max_filesize`, tidak ramah pengguna.

**Rekomendasi:**
1. Kirim batas efektif dari controller: `min(5 MB, upload_max_filesize)`.
2. Render teks batas secara dinamis, bukan hardcoded.
3. Validasi ukuran klien memakai nilai yang sama.

**Acceptance:** teks batas di form selalu sama dengan batas yang benar-benar berlaku; tidak ada kasus "lolos cek klien tapi gagal di server".

---

## 6. Temuan P1 — Efisiensi & Kejelasan

### P1-1 · Navigasi tanpa penanda posisi

`sidebar.blade.php:3-8` tidak memiliki active state maupun `aria-current="page"`.

### P1-2 · Logout duplikat

`sidebar.blade.php:9-12` dan `navbar.blade.php:5-8` sama-sama merender tombol Logout berwarna penuh.

### P1-3 · Navbar menduplikasi judul halaman

`navbar.blade.php:2` selalu "Admin MasakAja", sementara konten punya `<h2>` sendiri. Tidak ada breadcrumb.

### P1-4 · Sidebar tidak sticky

`app.css:14-20` tanpa `position: sticky`. Pada daftar resep panjang, navigasi hilang saat scroll.

### P1-5 · Tabel resep terlalu padat

8 kolom (`recipes.blade.php:19-28`) tanpa `overflow-x`, dengan turunan:

| Elemen | Bukti | Masalah |
|---|---|---|
| Gambar `width="60"` | `:35` | Tanpa `height`/`aspect-ratio` → layout shift; tanpa `loading="lazy"`; tanpa placeholder |
| Kolom Unggulan | `:45` | Teks "Ya/Tidak", sulit dipindai |
| Kolom Kesulitan | `:44` | Teks polos, tanpa warna semantik |
| Kolom Aksi | `:46-53` | Dua tombol penuh warna, `gap: 6px` (`app.css:191`), tinggi ±38px (< 44px target sentuh) |

### P1-6 · Tidak ada filter, sort, atau bulk action

`RecipeController@index` (`:13-29`) hanya mendukung `search` dan hardcoded `paginate(15)`. Tidak ada filter kategori/kesulitan/unggulan, tidak ada sort, tidak ada jumlah hasil, tidak ada pilihan per-page.

### P1-7 · Form resep tanpa struktur

`recipe-form.blade.php` — satu kolom panjang tanpa pengelompokan. Field wajib tidak ditandai `*`. Tombol simpan di paling bawah (baris 89-92), tidak sticky. Tidak ada proteksi "perubahan belum disimpan".

### P1-8 · Bahan & langkah berupa textarea mentah

`recipe-form.blade.php:63-70` — "satu per baris", tanpa tambah/hapus baris, tanpa penomoran otomatis. User yang mengetik `- ` akan menyimpan tanda strip sebagai bagian data (`RecipeController::toLines` hanya `trim`).

### P1-9 · Preview gambar tidak menampilkan file baru

`recipe-form.blade.php:76-78` hanya merender `$recipe->image_url` (gambar lama). File yang baru dipilih tidak dipreview sebelum submit.

### P1-10 · Cek ukuran memakai `alert()` blocking

`recipe-form.blade.php:96-112` memakai `alert()` dan mengosongkan input. Tidak dapat di-style, memutus alur, dan tidak memberi tahu batas efektif server (lihat P0-10).

### P1-11 · Dashboard tidak membantu pengambilan keputusan

`dashboard.blade.php`:
- 4 kartu identik, angka `<p>` polos, tanpa ikon, **tanpa link**.
- Tidak ada quick action ("Tambah Resep").
- Tidak ada peringatan konten (resep tanpa gambar, kategori kosong).
- Dua tabel ditumpuk tanpa container kartu dan **tanpa link edit** — dead end.
- "Resep Terpopuler" menampilkan resep dengan `view_count = 0` pada database baru.

### P1-12 · Kategori minim kontrol

`categories.blade.php` — tanpa search/sort. `recipes_count` (baris 26) angka mati, tidak menuju daftar resep terfilter (filter tersebut belum ada, lihat P1-6). Error "masih punya resep" muncul sebagai teks global, tidak menempel ke baris (`CategoryController.php:50`).

### P1-13 · Pola pencarian tidak konsisten

Pencarian user berada **di dalam** `page-header` (`users.blade.php:9-12`), sedangkan pencarian resep berada **di bawah** header (`recipes.blade.php:12`) dan memakai inline style `margin-bottom:15px`.

### P1-14 · Checkbox admin menjanjikan aksi yang pasti gagal

`user-form.blade.php:33-39` membiarkan admin menurunkan status dirinya, padahal `UserController@update:26-30` menolak. UI seharusnya menonaktifkan opsi dengan helper text.

### P1-15 · Pagination minimal

`partials/pagination.blade.php` — hanya "Sebelumnya/Berikutnya", tanpa nomor halaman, tanpa total data, tanpa `aria-label`, halaman aktif tidak ditandai, tanpa `rel="prev/next"`.

---

## 7. Temuan P2 — Polish

| # | Temuan | Bukti |
|---|---|---|
| P2-1 | Tidak ada design token; 8+ warna hardcoded | `app.css` keseluruhan |
| P2-2 | Tipografi hanya `Arial`, tanpa skala | `app.css:3` |
| P2-3 | `.content` tanpa `max-width` → baris sangat panjang di 1920px | `app.css:77-80` |
| P2-4 | Tidak ada toast/dismiss; flash tanpa `role="alert"` | `admin.blade.php:15-20` |
| P2-5 | Tidak ada halaman error admin (403/404/419/500) | `resources/views/errors/` tidak ada |
| P2-6 | Tidak ada skeleton/loading; semua aksi full reload | seluruh view |
| P2-7 | Thumbnail tidak digenerate; gambar asli (hingga 5 MB) diunduh untuk ditampilkan 60px | `recipes.blade.php:35` |
| P2-8 | Inline `<style>`/`<script>` tersebar | `recipes.blade.php:12`, `recipe-form.blade.php:96-112` |
| P2-9 | `.stats` memakai `space-around` + `.card { margin: 10px }` → jarak tepi tidak rata | `app.css:82-95` |
| P2-10 | Tidak ada dark mode (opsional) | — |

---

## 8. Audit per Halaman

### 8.1 Login (`login.blade.php`, 30 baris)

| Aspek | Kondisi | Rekomendasi |
|---|---|---|
| Branding | Hanya teks "Admin Login" | Logo/nama produk + subjudul |
| Kredensial demo | Dicetak di layar (baris 27) | Beri panel bergaya "development only" atau sembunyikan lewat env |
| Password | Tanpa toggle | Tambah tombol lihat/sembunyikan |
| Error | `$errors->first()` global | Per field + `aria-invalid` |
| Submit | Tanpa loading state | Disable + spinner saat submit (cegah double submit) |
| Layout | `margin: 100px auto` tetap (`app.css:157`) | `min-height: 100dvh` + flex center |

### 8.2 Dashboard (`dashboard.blade.php`, 74 baris)

| Aspek | Rekomendasi |
|---|---|
| Kartu statistik | Tambah ikon, jadikan link ke daftar terkait, tambah label periode |
| Aksi cepat | Tombol "Tambah Resep" dan "Tambah Kategori" |
| Peringatan konten | Kartu "Perlu perhatian": resep tanpa gambar, kategori kosong, resep 0 view |
| Tabel | Bungkus dalam kartu; setiap baris punya link Edit |
| Resep terpopuler | Sembunyikan atau beri empty state bila semua `view_count = 0` |
| Heading | Perbaiki level (`h1` halaman, `h2` section, `h3` kartu) |

### 8.3 Daftar Resep (`recipes.blade.php`, 63 baris)

| Aspek | Rekomendasi |
|---|---|
| Toolbar | Gabungkan search + filter kategori + filter kesulitan + filter unggulan + reset dalam satu baris yang wrap |
| Hasil | Tampilkan "Menampilkan X dari Y resep" dan chip filter aktif |
| Tabel | Wrapper `overflow-x`; kolom Gambar 64px dengan `aspect-ratio: 1`; badge untuk kesulitan & unggulan |
| Aksi | Tombol ikon + label, jarak ≥ 8px, tinggi ≥ 40px; hapus pakai dialog |
| Empty state | Dua varian (belum ada data vs tidak ada hasil) |
| Pagination | Nomor halaman + total + `aria-label` |

### 8.4 Form Resep (`recipe-form.blade.php`, 113 baris)

Usulan pengelompokan:

```text
1. Informasi Dasar   → Nama, Kategori, Deskripsi
2. Detail Masakan    → Waktu, Porsi, Kesulitan
3. Bahan             → repeater baris
4. Langkah           → repeater baris bernomor
5. Media             → upload + preview + batas efektif
6. Publikasi         → checkbox unggulan
7. Action bar        → sticky: Simpan | Batal
```

Tambahan: penanda `*` pada field wajib, `maxlength` klien sesuai aturan server, preview file baru via `URL.createObjectURL`, pesan ukuran inline (bukan `alert`), dan guard `beforeunload` bila ada perubahan.

### 8.5 Kategori (`categories.blade.php` + `category-form.blade.php`)

| Aspek | Rekomendasi |
|---|---|
| Daftar | Tambah search; jadikan `recipes_count` link ke daftar resep terfilter |
| Slug | Tombol copy; peringatan bahwa mengubah slug memutus mapping ikon Android (`category-form.blade.php:24` sudah menyebut, angkat jadi warning visual) |
| Hapus | Dialog konfirmasi; error "masih punya resep" ditampilkan dekat baris atau sebagai toast yang jelas |
| Form | Preview slug otomatis saat nama diketik |

### 8.6 User (`users.blade.php` + `user-form.blade.php`)

| Aspek | Rekomendasi |
|---|---|
| Toolbar | Pindahkan search ke posisi konsisten (di bawah page header) |
| Tabel | Badge untuk status admin; tambah kolom "Terdaftar" relatif ("3 hari lalu") dengan tooltip tanggal penuh |
| Self-demote | Disable checkbox + helper text "Tidak dapat menurunkan status akun sendiri" |
| Password | Toggle lihat, indikator kekuatan sederhana, `autocomplete="new-password"` |
| Hapus | Dialog konfirmasi; jelaskan bahwa favorit user ikut terhapus |

---

## 9. Arah Desain

### 9.1 Palet (tetap hijau–oranye, lolos AA)

| Token | Nilai | Pemakaian | Kontras putih |
|---|---|---|---|
| `--brand-700` | `#2E7D32` | Sidebar, tombol primer | 5,1:1 ✅ |
| `--brand-600` | `#388E3C` | Hover primer | 4,6:1 ✅ |
| `--accent-700` | `#C2410C` | Aksen navbar, badge unggulan | 5,2:1 ✅ |
| `--danger-600` | `#C62828` | Tombol hapus | 5,6:1 ✅ |
| `--ink-900` | `#1F2937` | Teks utama | — |
| `--ink-600` | `#4B5563` | Teks sekunder | — |
| `--surface` | `#FFFFFF` | Kartu | — |
| `--bg` | `#F6F7F9` | Latar halaman | — |
| `--border` | `#E5E7EB` | Garis tabel/kartu | — |

Skala spacing: `4 / 8 / 12 / 16 / 24 / 32`. Skala teks: `12 / 14 / 16 / 20 / 24 / 30`. Radius: `6 / 10`. Shadow: satu level saja.

### 9.2 Shell

```text
┌─────────────┬──────────────────────────────┐
│ Sidebar     │ Topbar: breadcrumb · user ▾  │  ← logout pindah ke menu user
│ (sticky,    ├──────────────────────────────┤
│  off-canvas │ Page header: judul + aksi    │
│  di < 900px)│ ┌──────────────────────────┐ │
│  • Dashboard│ │ Konten (max-width 1280)  │ │
│  • Resep  ◀ │ └──────────────────────────┘ │
│  • Kategori │                              │
│  • User     │                              │
└─────────────┴──────────────────────────────┘
```

### 9.3 Komponen bersama

Membuat 9 komponen ini menghilangkan duplikasi di seluruh view:

| Komponen | Fungsi |
|---|---|
| `<x-admin.page-header>` | Judul + deskripsi + slot aksi |
| `<x-admin.button>` | Varian `primary`/`secondary`/`danger`/`ghost` |
| `<x-admin.badge>` | Varian `success`/`warning`/`danger`/`neutral` |
| `<x-admin.field>` | Label + input + hint + error + `aria-*` |
| `<x-admin.alert>` | Sukses/error/info, dismissible, `role="alert"` |
| `<x-admin.empty-state>` | Ikon + pesan + CTA |
| `<x-admin.confirm-delete>` | Dialog konfirmasi + nama item |
| `<x-admin.table-wrap>` | `overflow-x` + sticky header |
| `<x-admin.pagination>` | Nomor halaman + total + `aria-label` |

### 9.4 Pilihan pendekatan styling

| Opsi | Kelebihan | Kekurangan |
|---|---|---|
| **A. CSS vanilla + token** (rekomendasi) | Tanpa langkah build; sesuai kondisi sekarang (`layouts/admin.blade.php:7` memuat `public/css/app.css` langsung) | Perlu disiplin manual; tidak ada utility otomatis |
| B. Tailwind + Vite | Infrastruktur sudah ada (`vite.config.js` + Tailwind v4) | Deployment butuh `npm run build`; `public/css/app.css` harus dihapus/diganti |

Rekomendasi: **Opsi A** untuk fase ini, karena menghindari ketergantungan build pada panel admin yang saat ini berjalan tanpa aset terkompilasi. Migrasi ke Opsi B dapat dipertimbangkan setelah fase D.

---

## 10. Rencana Eksekusi

### Fase A — Pengaman & Aksesibilitas

**Estimasi:** ½–1 hari · **Risiko:** rendah · **Dampak:** tinggi

| # | Pekerjaan | File |
|---|---|---|
| A1 | Dialog konfirmasi hapus (native `<dialog>`, sebut nama item) | 3 view + komponen baru |
| A2 | Palet AA + `:focus-visible` + `aria-current` + `<th scope="col">` | `public/css/app.css`, sidebar |
| A3 | Error per field + `aria-invalid` + `aria-describedby` + penanda wajib | layout + 3 form |
| A4 | `<label>` pencarian, `autocomplete`, heading `h1` tunggal | 3 view + layout |
| A5 | Empty state kontekstual (data kosong vs hasil kosong) | recipes, users |
| A6 | Batas upload dinamis dari server | `RecipeController`, `recipe-form` |

**Acceptance Fase A**
- [ ] Tidak ada aksi destruktif tanpa konfirmasi
- [ ] Semua pasangan teks/latar ≥ 4,5:1
- [ ] Seluruh alur dapat diselesaikan dengan keyboard, fokus selalu terlihat
- [ ] Setiap error validasi tampil di field penyebab
- [ ] Pencarian kosong menampilkan pesan "tidak ada hasil" + tombol reset
- [ ] Teks batas upload sama dengan batas efektif server

---

### Fase B — Shell & Komponen

**Estimasi:** 1–2 hari · **Risiko:** sedang · **Dampak:** tinggi

| # | Pekerjaan |
|---|---|
| B1 | Sidebar sticky + active state + off-canvas di < 900px |
| B2 | Topbar: breadcrumb, menu user, logout tunggal |
| B3 | `.table-wrap` + sticky header untuk semua tabel |
| B4 | Badge kesulitan/unggulan/admin + thumbnail `aspect-ratio` + `loading="lazy"` + placeholder |
| B5 | Pagination bernomor + total + `aria-label` |
| B6 | Komponen bersama (§9.3) dan migrasi view ke komponen |

**Acceptance Fase B**
- [ ] Admin dapat dipakai penuh pada lebar 375px
- [ ] Tidak ada tabel meluber tanpa scroll container
- [ ] Posisi halaman selalu terlihat di sidebar
- [ ] Logout hanya satu tempat
- [ ] Tidak ada markup tombol/badge yang ditulis ulang per halaman

---

### Fase C — Form & Alur

**Estimasi:** 2–3 hari · **Risiko:** sedang · **Dampak:** tinggi

| # | Pekerjaan |
|---|---|
| C1 | Form resep dikelompokkan 6 bagian (§8.4) |
| C2 | Repeater bahan & langkah (tambah/hapus/reorder, auto-number) |
| C3 | Preview gambar file baru + validasi inline |
| C4 | Sticky action bar + guard perubahan belum disimpan |
| C5 | Filter resep: kategori, kesulitan, unggulan, sort, per-page, jumlah hasil, reset |
| C6 | User: disable self-demote + helper, password toggle |
| C7 | Kategori: search, `recipes_count` sebagai link, warning slug |
| C8 | Login: toggle password, loading state, catatan demo dibedakan |

**Acceptance Fase C**
- [ ] Menyimpan resep dengan 10 bahan tidak memerlukan scroll bolak-balik
- [ ] Filter dapat dikombinasikan dan di-reset dalam satu klik
- [ ] Gambar baru terlihat sebelum submit
- [ ] Meninggalkan form dengan perubahan memunculkan peringatan
- [ ] Opsi yang pasti ditolak server tidak ditawarkan di UI

---

### Fase D — Insight & Polish

**Estimasi:** 1–2 hari · **Risiko:** rendah · **Dampak:** sedang

| # | Pekerjaan |
|---|---|
| D1 | Dashboard: kartu dapat diklik, quick actions, panel "Perlu perhatian" |
| D2 | Baris dashboard menuju edit; "Terpopuler" kosong bila semua 0 |
| D3 | Toast + `aria-live`, halaman error admin (403/404/419/500) |
| D4 | Thumbnail generation saat upload |
| D5 | Rapikan CSS ke token + komponen; pindahkan inline style/script |
| D6 | (Opsional) Dark mode |

**Acceptance Fase D**
- [ ] Dashboard menjawab "apa yang perlu dikerjakan hari ini"
- [ ] Setiap notifikasi dapat ditutup dan diumumkan screen reader
- [ ] Halaman daftar tetap ringan meski berisi gambar besar
- [ ] Tidak ada inline style/script di view admin

---

## 11. Peta File yang Akan Berubah

```text
public/css/app.css                                  (rombak: token + komponen + responsif)
resources/views/layouts/admin.blade.php             (shell baru, flash/error)
resources/views/components/sidebar.blade.php        (active state, off-canvas)
resources/views/components/navbar.blade.php         (breadcrumb, menu user)
resources/views/components/admin/*.blade.php        (baru: 9 komponen §9.3)
resources/views/admin/dashboard.blade.php           (kartu link, quick action, alert)
resources/views/admin/recipes.blade.php             (toolbar filter, badge, empty state)
resources/views/admin/recipe-form.blade.php         (section, repeater, preview, sticky)
resources/views/admin/categories.blade.php          (search, link count, empty state)
resources/views/admin/category-form.blade.php       (warning slug, preview slug)
resources/views/admin/users.blade.php               (badge, toolbar konsisten)
resources/views/admin/user-form.blade.php           (self-demote, password toggle)
resources/views/admin/login.blade.php               (branding, toggle, loading)
resources/views/admin/partials/pagination.blade.php (nomor halaman, total, aria)
app/Http/Controllers/RecipeController.php           (filter, per-page, batas upload efektif)
app/Http/Controllers/CategoryController.php         (opsional: hitungan untuk link)
resources/views/errors/*.blade.php                  (baru: halaman error admin)
public/js/admin.js                                  (baru: dialog, repeater, preview, guard)
```

**Tidak berubah:** `routes/api.php`, `docs/API.md`, skema database, `app/Http/Controllers/Api/**`, seluruh kode Android.

---

## 12. Risiko & Mitigasi

| Risiko | Dampak | Mitigasi |
|---|---|---|
| Perubahan CSS memecah tampilan lama | Regresi visual | Kerjakan token dulu, verifikasi per halaman |
| `public/css/app.css` tidak punya cache busting | User melihat CSS lama | Tambahkan `?v=` atau hash saat deploy |
| Repeater bahan/langkah mengubah format simpan | Data lama tidak terbaca | Tetap simpan sebagai array string; konversi di controller |
| Filter baru menambah query berat | Daftar melambat | Batasi kombinasi, gunakan index `category_id`, `is_featured` |
| Dialog `<dialog>` tidak didukung browser lama | Hapus tanpa konfirmasi | Sediakan fallback `confirm()` |
| Perubahan form memutus test yang ada | Test gagal | Jalankan `php artisan test` tiap fase |
| Scope melebar ke redesign penuh | Pekerjaan tidak selesai | Ikuti fase; dark mode & Tailwind bersifat opsional |
| `php artisan serve` polos dipakai saat uji upload | Upload > 2 MB gagal | Dokumentasikan `bash scripts/serve.sh`; uji dengan file 4 MB |

---

## 13. Keputusan yang Perlu Dikonfirmasi

| # | Pertanyaan | Opsi |
|---|---|---|
| 1 | Pendekatan styling | **A. CSS vanilla + token** (rekomendasi) atau B. Tailwind + Vite |
| 2 | Cakupan eksekusi | **A+B dulu** (dampak terbesar, risiko kecil) atau langsung A–D |
| 3 | Bahan & langkah | **Repeater dinamis** (rekomendasi) atau perbaikan textarea |
| 4 | Thumbnail | Resize saat upload atau cukup `loading="lazy"` |
| 5 | Dark mode | Masuk lingkup atau tidak |

---

## 14. Definition of Done

Peningkatan UI/UX admin dianggap selesai jika:

1. Tidak ada aksi destruktif tanpa konfirmasi.
2. Seluruh halaman dapat dipakai pada lebar 375px tanpa scroll horizontal.
3. Semua pasangan teks/latar ≥ 4,5:1.
4. Seluruh alur CRUD dapat diselesaikan hanya dengan keyboard, dengan fokus terlihat.
5. Setiap error validasi tampil di field penyebabnya.
6. Tidak ada empty state yang menyesatkan.
7. Navigasi menampilkan posisi halaman aktif.
8. Daftar resep mendukung filter kategori/kesulitan/unggulan + reset.
9. Form resep terkelompok, dengan repeater bahan/langkah dan preview gambar.
10. Batas upload di UI selalu sama dengan batas efektif server.
11. `php artisan test` tetap lulus.
12. `docs/planning/INTEGRATION_STATUS.md` diperbarui dengan catatan pekerjaan UI/UX.

---

## 15. Lampiran — Matriks Prioritas

| ID | Temuan | Tingkat | Fase | Dampak |
|---|---|---|---|---|
| P0-1 | Hapus tanpa konfirmasi | Kritis | A | Kehilangan data |
| P0-2 | Tidak responsif | Kritis | B | Tidak bisa dipakai di HP |
| P0-3 | Kontras gagal AA | Kritis | A | Aksesibilitas |
| P0-4 | Error hanya global | Kritis | A | Form sulit diperbaiki |
| P0-5 | Search tanpa label | Kritis | A | Aksesibilitas |
| P0-6 | Heading rusak | Kritis | A | Aksesibilitas |
| P0-7 | Tanpa focus indicator | Kritis | A | Tidak bisa keyboard |
| P0-8 | Tanpa autocomplete | Kritis | A | Login lambat |
| P0-9 | Empty state menyesatkan | Kritis | A | Salah paham data hilang |
| P0-10 | Batas upload tidak konsisten | Kritis | A | Upload gagal tanpa sebab jelas |
| P1-1 | Navigasi tanpa active state | Penting | B | Orientasi |
| P1-2 | Logout duplikat | Penting | B | Kebingungan |
| P1-3 | Navbar duplikasi judul | Penting | B | Hierarki |
| P1-4 | Sidebar tidak sticky | Penting | B | Navigasi hilang |
| P1-5 | Tabel terlalu padat | Penting | B | Sulit dipindai |
| P1-6 | Tanpa filter/sort | Penting | C | Pencarian lambat |
| P1-7 | Form tanpa struktur | Penting | C | Input lambat |
| P1-8 | Bahan/langkah textarea | Penting | C | Data kotor |
| P1-9 | Preview gambar baru | Penting | C | Salah upload |
| P1-10 | `alert()` blocking | Penting | C | Alur terputus |
| P1-11 | Dashboard pasif | Penting | D | Tidak actionable |
| P1-12 | Kategori minim kontrol | Penting | C | Navigasi data |
| P1-13 | Pola pencarian inkonsisten | Penting | B | Prediktabilitas |
| P1-14 | Checkbox admin menyesatkan | Penting | C | Error yang bisa dihindari |
| P1-15 | Pagination minimal | Penting | B | Navigasi data |
| P2-1…10 | Token, tipografi, toast, error page, skeleton, thumbnail, inline aset, spacing, dark mode | Polish | D | Konsistensi & performa |

---

## 16. Catatan Lokasi Dokumen

Dokumen ini tersimpan di:

```text
docs/planning/ADMIN_UIUX_PLAN.md
```

Dokumen terkait di folder yang sama:

| Dokumen | Isi |
|---|---|
| `INTEGRATION_PLAN.md` | Rencana integrasi backend–Android |
| `INTEGRATION_PLAN_REVIEW.md` | Review rencana integrasi |
| `INTEGRATION_CROSSCHECK.md` | Crosscheck fungsional (termasuk audit admin §8) |
| `INTEGRATION_STATUS.md` | Status implementasi terkini |
| `ADMIN_UIUX_PLAN.md` | Dokumen ini |

**Langkah berikutnya:** setelah dokumen ini disetujui, tambahkan baris rujukannya pada tabel `docs/planning` di `README.md`, lalu mulai eksekusi dari Fase A (§10).

---

## 17. Crosscheck Implementasi (29 November 2026)

### 17.1 Ringkasan kondisi repo saat crosscheck

Dokumen ini awalnya ditulis saat panel admin masih memakai CSS lama. Sejak itu ada refactor yang **belum selesai**: shell, token CSS, komponen, dan JavaScript baru sudah ditambahkan, tetapi sebagian besar view admin belum dimigrasikan.

| Ukuran | Saat dokumen ditulis (§3.1) | Kondisi sekarang |
|---|---|---|
| File `resources/views` | 12 | **26** |
| Total baris Blade admin | 519 | **1.249** |
| `public/css/app.css` | 203 baris | **1.203 baris** |
| `@media` | 0 | **3** (`900px`, `520px`, `prefers-reduced-motion`) |
| `focus-visible` | 0 | **1** (global) |
| `aria-current` | 0 | **2** (sidebar + breadcrumb) |
| Komponen admin | 0 | **13** + `navbar`/`sidebar` |
| `public/js/admin.js` | tidak ada | **12,5 KB** |
| Route admin | 20 | **20** (tetap) |

**Kesimpulan:** plan tidak lagi menggambarkan kondisi kode. Sebagian temuan sudah diperbaiki, sebagian baru setengah jalan, dan ada **regresi visual baru** yang lebih mendesak daripada temuan aslinya.

### 17.2 Status tiap temuan

| ID | Status | Bukti / catatan |
|---|---|---|
| P0-1 Hapus tanpa konfirmasi | **Terbuka** | View masih memakai `<form>` hapus langsung; komponen `confirm-delete` ada tetapi **0 pemakaian**. |
| P0-2 Tidak responsif | **Sebagian** | CSS punya off-canvas < 900px, tetapi view masih memakai `<table>` tanpa `.table-wrap`; tabel dan form lama belum responsif. |
| P0-3 Kontras gagal AA | **Sebagian** | Sidebar/navbar baru memakai `--brand-700` (5,13:1). Namun `--brand-600` hanya **4,12:1**, dipakai di `.btn-primary:hover` dengan teks putih. |
| P0-4 Error hanya global | **Terbuka** | Layout menampilkan daftar error global; form belum memakai `<x-admin.field>`/`<x-admin.input>` sehingga tidak ada error per field. |
| P0-5 Search tanpa label | **Terbuka** | `recipes.blade.php:13` dan `users.blade.php:10` masih hanya `placeholder`. |
| P0-6 Hierarki heading | **Sebagian** | Navbar tidak lagi memakai `<h1>`, tetapi halaman juga tidak punya `<h1>`; dashboard memakai `h2` lalu `h3`. |
| P0-7 Tanpa focus indicator | **Selesai** | `:focus-visible` global ada di `app.css:83-87`. |
| P0-8 Tanpa autocomplete | **Terbuka** | Login dan `user-form` belum punya `autocomplete`. |
| P0-9 Empty state menyesatkan | **Terbuka** | `recipes.blade.php:56` dan `users.blade.php:44` masih satu pesan untuk semua kondisi. |
| P0-10 Batas upload tidak konsisten | **Sebagian** | `RecipeController::uploadLimitMb()` sudah menghitung batas efektif, tetapi view masih hardcode **5 MB** (`recipe-form.blade.php:75`) dan JS hardcode 5 MB (`:102`); `$uploadLimitMb` tidak dipakai. |
| P1-1 Navigasi tanpa active state | **Selesai** | Sidebar memakai `is-active` + `aria-current="page"`. |
| P1-2 Logout duplikat | **Selesai** | Logout hanya di menu user navbar. |
| P1-3 Navbar duplikasi judul | **Selesai** | Navbar sekarang breadcrumb, bukan judul halaman. |
| P1-4 Sidebar tidak sticky | **Selesai** | `.sidebar` memakai `position: sticky`. |
| P1-5 Tabel terlalu padat | **Terbuka** | View masih `<table>` polos; gambar `width="60"` tanpa `height`/`loading="lazy"`; badge belum dipakai. |
| P1-6 Tanpa filter/sort/bulk | **Sebagian** | Backend sudah mendukung `search`, `category`, `difficulty`, `featured`, `sort`, `per_page`; view belum menampilkan filter apa pun. |
| P1-7 Form tanpa struktur | **Terbuka** | `recipe-form` masih satu kolom; belum ada section/sticky action bar. |
| P1-8 Bahan & langkah textarea | **Terbuka** | `toLines()` sudah menerima array, tetapi view masih textarea; tanda `- ` tetap tersimpan. |
| P1-9 Preview gambar baru | **Terbuka** | `admin.js` punya `initImageUpload`, tetapi view tidak memakai `data-image-input`/`data-image-preview`. |
| P1-10 `alert()` blocking | **Terbuka** | `recipe-form.blade.php:96-112` masih memakai `alert()`. |
| P1-11 Dashboard pasif | **Terbuka** | Dashboard masih 4 kartu tanpa link, tabel tanpa wrapper, tanpa quick action. |
| P1-12 Kategori minim kontrol | **Terbuka** | Belum ada search; `recipes_count` masih angka mati. |
| P1-13 Pola pencarian tidak konsisten | **Terbuka** | Search user di dalam `.page-header`; search resep di bawah header dengan inline style. |
| P1-14 Checkbox admin menyesatkan | **Terbuka** | Checkbox self-demote masih aktif; error baru muncul setelah submit. |
| P1-15 Pagination minimal | **Sebagian** | Komponen pagination baru ada, tetapi view masih memakai `admin.partials.pagination` lama. |
| P2-1 Design token | **Selesai** | Token warna, spacing, radius, shadow ada di `:root`. |
| P2-2 Tipografi | **Selesai** | Font system stack + skala teks. |
| P2-3 `max-width` konten | **Selesai** | `.content-inner { max-width: 1280px }`. |
| P2-4 Toast/`role="alert"` | **Sebagian** | Layout memakai `<x-admin.alert>` dengan `role`; belum ada toast. |
| P2-5 Halaman error admin | **Terbuka** | `resources/views/errors/` masih tidak ada. |
| P2-6 Skeleton/loading | **Terbuka** | Belum ada. |
| P2-7 Thumbnail | **Terbuka** | Masih memuat gambar asli untuk ukuran 60px. |
| P2-8 Inline style/script | **Terbuka** | `recipes.blade.php:12` dan `recipe-form.blade.php:96-112` masih inline. |
| P2-9 Spacing `.stats` | **Terbuka/regresi** | Dashboard masih memakai `.stats`; CSS baru hanya punya `.stat-grid`, sehingga kartu menumpuk vertikal. |
| P2-10 Dark mode | **Terbuka** | Tidak masuk lingkup. |

**Rekap:** 8 selesai, 7 sebagian, 20 terbuka dari 35 temuan.

### 17.3 Temuan baru dari crosscheck

#### N1 — Regresi visual kritis: CSS lama dihapus sebelum view dimigrasikan (P0)

**Bukti:**
- `login.blade.php` memakai `.login-container`, tetapi CSS baru tidak punya aturan itu (yang ada `.auth-card`).
- `recipes.blade.php`, `categories.blade.php`, `users.blade.php`, dan `dashboard.blade.php` memakai `<table>` polos; CSS baru hanya menata `.table`.
- View memakai `class="btn"` untuk tombol utama; CSS baru hanya memberi latar pada `.btn-primary`. Akibatnya "Tambah Resep", "Cari", "Edit", "Login", "Simpan" tampil seperti teks/link.
- Form memakai `<input>`/`<textarea>` polos; CSS baru hanya menata `.input`.
- Dashboard memakai `.stats`; CSS baru hanya punya `.stat-grid`, sehingga 4 kartu menumpuk penuh satu kolom.
- `.search-form`, `.form-row`, `.error`, `.login-container` → **0 aturan** di `public/css/app.css`.

**Bukti visual:** `artifacts/admin-uiux-audit/login.png`, `recipes.png`, `dashboard.png` (screenshot 1280×900). Login tampil tanpa kartu dan menempel di kiri atas; tabel tanpa garis; kartu statistik bertumpuk.

**Dampak:** panel **secara fungsi tetap 200/berjalan**, tetapi kualitas visual lebih buruk daripada sebelum refactor. Ini harus diselesaikan sebelum menambah fitur baru.

**Rekomendasi:** selesaikan migrasi view ke komponen/CSS baru (Fase B), atau sediakan CSS kompatibilitas sementara untuk kelas lama. Jangan menambah aturan baru di atas campuran dua sistem.

#### N2 — Dead code dan kontrak yang belum tersambung (P1)

- 13 komponen `x-admin.*` tersedia, tetapi hanya `icon` (13 pemakaian) dan `alert` (2 pemakaian) yang dipakai. `button`, `badge`, `field`, `input`, `select`, `textarea`, `empty-state`, `confirm-delete`, `table-wrap`, `page-header`, dan `pagination` **belum dipakai**.
- `public/js/admin.js` sudah berisi sidebar, dialog konfirmasi, repeater, preview gambar, guard perubahan, toggle password, preview slug, dan copy — tetapi view belum memakai `data-*` yang dibutuhkan, sehingga sebagian besar kode itu tidak pernah aktif.
- `RecipeController@index` mengirim `filters`, `filtersActive`, `categories`, `perPageOptions`; `recipe-form` menerima `uploadLimitMb`. Semua variabel itu **tidak dipakai** di view.

**Dampak:** mudah menafsirkan "Fase B/C selesai" padahal UI belum berubah; dead code menambah beban perawatan.

#### N3 — Klaim kontras `--brand-600` salah (P1)

Plan §9.1 menulis `#388E3C` = 4,6:1. Perhitungan WCAG: **4,12:1** terhadap putih. Warna ini dipakai di `.btn-primary:hover` (`app.css:386`) dengan teks putih, jadi gagal AA untuk teks normal.

**Rekomendasi:** hover memakai `--brand-700` (`#2E7D32`, 5,13:1) atau warna lebih gelap; simpan `--brand-600` hanya untuk border/aksen non-teks.

#### N4 — Target sentuh belum konsisten dengan acceptance (P2)

Plan P1-5 menyebut target 44px, tetapi CSS baru memakai `.btn { min-height: 40px }` dan `.btn-sm { min-height: 34px }`. Jika target 44px dipertahankan, nilai ini belum memenuhi; jika target WCAG 2.5.8 (minimum 24px), keduanya lolos. Tetapkan satu standar.

#### N5 — `scope="col"` dan label tabel belum ada (P2)

A2 menyebut `<th scope="col">`, tetapi **0** tabel admin memakainya. Belum ada `<caption>`/`aria-label` tabel.

#### N6 — Referensi baris dan jumlah di dokumen sudah usang (P2)

Contoh: §4.2 masih mencantumkan 12 file/519 baris; §9.3 menyebut 9 komponen (sekarang 13); §3.1 menyebut 0 media query (sekarang 3). Referensi yang masih akurat: `recipe-form.blade.php:75` dan `:107` untuk hardcode 5 MB; `recipes.blade.php:13`; `users.blade.php:10`; route admin tetap 20.

### 17.4 Yang tetap benar dari plan

- Baseline fungsional tetap: **39 test lulus (138 assertion)**, `pint` lulus, dan halaman `/admin/dashboard`, `/admin/recipes`, `/admin/recipes/create`, `/admin/categories`, `/admin/users` merespons **200**.
- Proteksi keamanan (auth, CSRF, admin terakhir, larangan hapus kategori berisi resep) tidak berubah.
- Sebagian besar temuan P0/P1 untuk **view** masih akurat: konfirmasi hapus, error per field, label pencarian, autocomplete, empty state, tabel, filter UI, form, dashboard, kategori, user, dan pagination.
- Backend sudah siap untuk filter, per-page, dynamic upload limit, dan repeater; pekerjaan yang tersisa adalah **migrasi view**, bukan menulis ulang controller.

### 17.5 Verifikasi yang dijalankan

```text
find resources/views -type f -name '*.blade.php' | wc -l   → 26
wc -l public/css/app.css                                  → 1203
grep -c '@media' public/css/app.css                       → 3
grep -c 'focus-visible' public/css/app.css                → 1
grep -rc 'aria-current' resources/views/components/       → 2
php artisan route:list --path=admin                       → 20 route
php artisan test                                          → 39 passed (138 assertions)
php vendor/bin/pint --test                                → PASS 60 files
GET /admin/{dashboard,recipes,recipes/create,categories,users} → 200
```

Screenshot audit (bukan bagian aplikasi, hanya bukti):
`artifacts/admin-uiux-audit/login.png`, `recipes.png`, `dashboard.png`.

### 17.6 Rekomendasi urutan kerja baru

1. **P0-regresi (N1):** migrasikan login, dashboard, daftar resep/kategori/user, dan ketiga form ke komponen/CSS baru; gunakan `.btn-primary`, `.table`, `.table-wrap`, `.input`, `.field`, `.stat-grid`, `confirm-delete`, dan pagination baru. Ini menghapus regresi sekaligus menutup P0-1/P0-4/P0-5/P0-9/P1-5/P1-15.
2. **P0-10:** tampilkan `$uploadLimitMb` di form dan JS (`data-max-bytes`), jangan hardcode 5 MB.
3. **Fase C:** filter UI (backend sudah siap), repeater bahan/langkah, preview gambar, guard, self-demote, search kategori.
4. **Fase D:** dashboard actionable, toast, halaman error, thumbnail.
5. **Perbaikan kecil:** ganti hover `--brand-600` menjadi `--brand-700`; tambahkan `scope="col"`; tetapkan standar target sentuh 40 atau 44px; perbarui §4.2/§9.3 setelah migrasi.

**Definition of Done §14 belum tercapai.** Item 1, 3, 5, 6, 7, 8, 9, 10 masih terbuka atau sebagian; item 2, 4, 11, 12 perlu diverifikasi ulang setelah migrasi view.

---

## 18. Hasil Eksekusi (29 November 2026)

### 18.1 Ringkasan

Migrasi view ke sistem komponen/CSS baru selesai untuk seluruh halaman admin. Regresi N1 (login/tabel/tombol/form tidak bergaya) sudah dihapus, dan backend filter/repeater/upload limit yang sebelumnya belum tersambung kini dipakai oleh UI.

| Status | Jumlah |
|---|---|
| Selesai | **30** dari 35 |
| Sebagian | 1 (P2-4 toast) |
| Terbuka (P2 opsional) | 4 (P2-5 error page, P2-6 skeleton, P2-7 thumbnail, P2-10 dark mode) |

### 18.2 Yang dieksekusi

| Area | Perubahan |
|---|---|
| Login | Kartu auth terpusat, logo, field per-field, toggle password, `autocomplete`, loading state, catatan demo |
| Dashboard | `h1`, grid 4 kartu berlink, quick action, tabel dalam kartu, link edit, empty state "belum ada kunjungan" |
| Daftar resep | Toolbar filter (search/kategori/kesulitan/unggulan/sort/per-page), chip filter, jumlah hasil, tabel `.table` + `.table-wrap`, thumbnail lazy, badge, dialog hapus, pagination baru, empty state kontekstual |
| Form resep | 6 section, field per-field, repeater bahan/langkah, auto-number, preview gambar + validasi ukuran, batas upload dinamis, sticky action bar, guard perubahan |
| Kategori | Search, jumlah resep sebagai link ke daftar terfilter, tombol hapus dinonaktifkan bila masih berisi resep, dialog hapus, pagination |
| Form kategori | Field per-field, slug otomatis, peringatan perubahan slug |
| User | Toolbar search konsisten, badge status, "Anda", tanggal relatif (locale `id`), dialog hapus, pagination |
| Form user | Field per-field, toggle password, `autocomplete`, self-demote dinonaktifkan + helper, hidden `is_admin` untuk akun sendiri |
| Pagination | Partial lama diganti komponen `x-admin.pagination` (nomor halaman, total, `aria-label`, `rel`) |
| CSS | `.btn` default terisi, hover `--brand-800`, `--brand-600` dikoreksi ke `#337A36` (5,28:1), `[hidden]` fix, utility tanpa inline style |
| Controller | `RecipeController` filter + dynamic upload + `toLines` membersihkan marker; `CategoryController` search; `UserController` trim search |

### 18.3 Bukti verifikasi

```text
php artisan test                → 42 passed (149 assertions)
php vendor/bin/pint --test      → PASS 60 files
php artisan view:cache          → Blade templates cached successfully
GET /admin/{dashboard,recipes,recipes/create,categories,users} → 200
```

**Audit geometri 375px (Chrome headless):**

| Halaman | `documentElement.scrollWidth` | Tabel | Overflow |
|---|---|---|---|
| Dashboard | 375 | 2 tabel, semua dalam `.table-wrap` | tidak |
| Resep | 375 | 1 tabel, dalam `.table-wrap` | tidak |
| Form resep | 375 | — | tidak |
| Kategori | 375 | 1 tabel, dalam `.table-wrap` | tidak |
| User | 375 | 1 tabel, dalam `.table-wrap` | tidak |

- Tombol primer terukur `rgb(46, 125, 50)` dengan teks putih.
- Setiap halaman memiliki tepat satu `<h1>`.
- 10 tombol konfirmasi hapus tampil di daftar resep (sesuai 10 baris per halaman).

**Audit interaksi (Chrome CDP):**

| Uji | Hasil |
|---|---|
| Klik Hapus | Dialog terbuka, judul "Hapus resep ini?", fokus awal "Batal" |
| Batal | Dialog tertutup |
| Toggle sidebar 375px | `is-open`, `aria-expanded=true`, body overflow hidden |
| Repeater bahan | 1 → 2 baris saat tambah, kembali 1 saat hapus |
| Slug kategori | "Makanan Tradisional" → `makanan-tradisional` |
| Form user sendiri | Hidden `is_admin=1`, checkbox dinonaktifkan |

**Batas upload dinamis:**

| Server | Teks di form |
|---|---|
| `scripts/serve.sh` (8 MB) | Maksimal **5 MB** |
| `php artisan serve` polos (2 MB) | Maksimal **2 MB** |

### 18.4 Sisa pekerjaan (P2 opsional)

1. **P2-4:** toast stack `aria-live` (saat ini flash alert sudah `role=status/alert`).
2. **P2-5:** halaman error admin 403/404/419/500.
3. **P2-6:** skeleton/loading state.
4. **P2-7:** thumbnail generation saat upload (saat ini `loading="lazy"` + ukuran tetap).
5. **P2-10:** dark mode.

Tidak ada temuan P0/P1 yang tersisa. Definition of Done §14 item 1–12 terpenuhi; item 12 ditindaklanjuti di `docs/planning/INTEGRATION_STATUS.md`.
