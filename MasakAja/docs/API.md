# MasakAja API v1

Base URL development: `http://127.0.0.1:8000/api/v1`

Semua respons memakai JSON. Untuk request terproteksi, kirim header:

```http
Accept: application/json
Authorization: Bearer <token>
```

Token didapat dari `POST /login` atau `POST /register`.

---

## Autentikasi

### POST `/register`

```json
{
  "name": "Nama Pengguna",
  "email": "user@example.com",
  "password": "rahasia123",
  "password_confirmation": "rahasia123",
  "device_name": "android"
}
```

Respons `201`:

```json
{
  "data": {
    "user": { "id": 3, "name": "Nama Pengguna", "email": "user@example.com", "avatar_url": null, "is_admin": false },
    "token": "1|xxxxxxxx"
  }
}
```

### POST `/login`

```json
{ "email": "demo@masakaja.com", "password": "demo123", "device_name": "android" }
```

Respons `200` sama seperti register. Password salah → `422`.

### POST `/logout` (auth)

Mencabut token yang sedang dipakai. Respons `200`:

```json
{ "message": "Berhasil logout." }
```

---

## Profil (auth)

### GET `/me`

```json
{
  "data": { "id": 2, "name": "Demo User", "email": "demo@masakaja.com", "avatar_url": null, "is_admin": false }
}
```

### PUT `/me` atau POST `/me`

Update nama/email:

```json
{ "name": "Nama Baru", "email": "baru@example.com" }
```

Upload avatar (multipart) — gunakan `POST` dengan `_method=PUT`:

```text
POST /api/v1/me
_method=PUT
avatar=<file gambar>
```

Batas avatar: JPEG/PNG/WebP, maksimal 5 MB.

---

## Kategori

### GET `/categories`

```json
{
  "data": [
    { "id": 1, "name": "Makanan Tradisional", "slug": "traditional", "recipes_count": 4 }
  ]
}
```

---

## Resep

### GET `/recipes`

Query yang didukung:

| Parameter | Keterangan |
|---|---|
| `category` | ID atau slug kategori |
| `search` | Cari pada nama/deskripsi |
| `sort` | `latest` (default) atau `popular` |
| `per_page` | 1–50, default 20 |
| `page` | Halaman, default 1 |

```json
{
  "data": [
    {
      "id": 1,
      "name": "Nasi Goreng",
      "description": "Nasi goreng khas Indonesia...",
      "image_url": "http://127.0.0.1:8000/storage/products/nasi-goreng-362842.png",
      "cooking_time": 20,
      "servings": 2,
      "difficulty": "easy",
      "difficulty_label": "Mudah",
      "category": { "id": 1, "name": "Makanan Tradisional", "slug": "traditional" },
      "ingredients": ["2 piring nasi putih dingin", "2 butir telur"],
      "steps": ["Panaskan minyak...", "Masukkan telur..."],
      "is_favorite": false,
      "is_featured": true,
      "view_count": 150,
      "created_at": "2026-11-29T06:35:09+00:00"
    }
  ],
  "meta": { "current_page": 1, "per_page": 20, "total": 14, "last_page": 1 },
  "links": { "first": "...", "last": "...", "prev": null, "next": null }
}
```

`is_favorite` hanya `true` bila request menyertakan token dan resep ada di favorit user.

### GET `/recipes/featured`

Maksimal 10 resep dengan `is_featured=true`. Bentuk respons: `{ "data": [ ... ] }`.

### GET `/recipes/popular`

6 resep dengan `view_count` tertinggi.

### GET `/recipes/{id}`

Detail resep. Setiap request menaikkan `view_count` sebesar 1.

---

## Favorit (auth)

| Method | Endpoint | Fungsi |
|---|---|---|
| GET | `/favorites` | Daftar favorit user |
| POST | `/favorites/{recipeId}` | Tambah favorit (idempoten) |
| DELETE | `/favorites/{recipeId}` | Hapus favorit |

Respons tambah/hapus:

```json
{ "data": { "recipe_id": 1, "is_favorite": true } }
```

---

## Format Error

| Status | Arti |
|---|---|
| 401 | Token tidak ada / tidak valid |
| 403 | Bukan admin (khusus web admin) |
| 404 | Data tidak ditemukan |
| 422 | Validasi gagal |
| 429 | Terlalu banyak percobaan login |

Contoh `422`:

```json
{
  "message": "Email atau password salah.",
  "errors": { "email": ["Email atau password salah."] }
}
```

---

## Catatan implementasi

- Autentikasi memakai Laravel Sanctum (bearer token).
- `image_url` dan `avatar_url` memakai `asset('storage/...')`, sehingga host mengikuti request (mis. `10.0.2.2:8000` dari emulator atau `127.0.0.1:8000` lewat `adb reverse`).
- `is_admin` tidak dapat diisi lewat register/update profil.
- Rate limit login/register: 10 request per menit per IP.
