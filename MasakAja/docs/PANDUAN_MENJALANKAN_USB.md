# Panduan Menjalankan MasakAja di HP lewat Kabel USB (Windows)

Panduan ini untuk **Windows 10/11**. Tidak perlu paham istilah teknis — cukup ikuti langkahnya berurutan.

Yang dibutuhkan:

- Laptop Windows yang sudah berisi project ini.
- HP Android.
- Kabel USB (kabel data, bukan hanya kabel isi daya).
- PHP 8.3, Composer, MySQL 8, dan Android Studio (sudah terpasang).
- Aplikasi **Android SDK Platform-Tools** (berisi `adb`).

> Catatan: panduan ini memakai contoh folder `C:\MasakAja`. Jika project Anda ada di tempat lain (misalnya `C:\Users\Nama\Downloads\ukom 2k26\MasakAja`), sesuaikan semua perintah `cd`. Tanda kutip dipakai jika ada spasi.

---

## Prompt siap salin

Kalau ingin meminta bantuan orang lain atau asisten AI, salin seluruh teks di bawah ini:

```text
Tolong jalankan project MasakAja di HP Android lewat USB debugging di Windows.

Langkah:
1. Pastikan HP tersambung dengan kabel USB dan USB debugging sudah aktif.
2. Buka PowerShell, lalu jalankan dan biarkan tetap terbuka:
   cd C:\MasakAja
   .\scripts\windows\start-server-usb.bat
3. Di PowerShell kedua, jalankan:
   cd C:\MasakAja
   .\scripts\windows\install-app-usb.bat
4. Buka aplikasi MasakAja di HP, lalu login:
   email: demo@masakaja.com
   password: demo123

Jika HP tidak terdeteksi, tampilkan hasil perintah `adb devices` dan pesan error yang muncul.
```

---

## Gambaran singkat

Ada 4 langkah besar:

1. **Persiapan sekali saja** — pastikan PHP, MySQL, dan Android Studio siap.
2. **Siapkan HP** — aktifkan "USB debugging" (sekali saja).
3. **Nyalakan server** — jalankan satu file `.bat`, lalu biarkan jendelanya terbuka.
4. **Pasang aplikasi ke HP** — jalankan satu file `.bat` di jendela kedua.

Setelah itu buka aplikasi **MasakAja** di HP dan login.

---

## Persiapan sekali saja (Windows)

Lewati bagian ini jika laptop sudah pernah dipakai menjalankan project ini.

### 1. Pasang program yang dibutuhkan

Cara paling mudah: pasang **Laragon Full** (sudah berisi PHP, MySQL, dan Composer), lalu pasang **Android Studio**.

| Program | Kegunaan | Catatan |
|---|---|---|
| PHP 8.3 | Menjalankan backend | Aktifkan `pdo_mysql`, `fileinfo`, `mbstring`, `openssl`, `curl`, dan `zip` di `php.ini` |
| Composer | Memasang dependensi Laravel | Ikuti installer dari getcomposer.org |
| MySQL 8 | Menyimpan data resep | Laragon sudah menyertakan MySQL |
| Android Studio | Membangun aplikasi Android | Sudah termasuk JDK dan Android SDK |
| Android SDK Platform-Tools | Perintah `adb` untuk USB | Ada di `%LOCALAPPDATA%\Android\Sdk\platform-tools` |

Tambahkan folder-folder ini ke **PATH** Windows (Environment Variables):

```text
C:\laragon\bin\php\php-8.3.x
C:\laragon\bin\mysql\mysql-8.0.x\bin
C:\ProgramData\ComposerSetup\bin
%LOCALAPPDATA%\Android\Sdk\platform-tools
```

Tutup lalu buka lagi PowerShell, kemudian cek:

```powershell
php -v
composer -V
mysql --version
adb version
```

Jika salah satu perintah tidak dikenali, berarti foldernya belum masuk PATH.

### 2. Buat database MySQL

Pastikan MySQL sudah berjalan (di Laragon klik **Start All**). Buka PowerShell:

```powershell
mysql -u root -p
```

Masukkan password MySQL (di Laragon biasanya kosong, langsung Enter). Setelah masuk, jalankan:

```sql
CREATE DATABASE masakaja CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
exit;
```

### 3. Atur file `.env`

```powershell
cd C:\MasakAja\MasakAja_backend\masakaja-web
Copy-Item .env.example .env
notepad .env
```

Isi bagian database seperti ini (sesuaikan password):

```env
DB_CONNECTION=mysql
DB_HOST=127.0.0.1
DB_PORT=3306
DB_DATABASE=masakaja
DB_USERNAME=root
DB_PASSWORD=
```

Simpan, lalu tutup Notepad.

### 4. Pasang dependensi dan siapkan data

Masih di folder backend:

```powershell
composer install
php artisan key:generate
php artisan migrate:fresh --seed
php artisan storage:link
```

Atau jalankan skrip otomatis dari folder project:

```powershell
cd C:\MasakAja
.\scripts\windows\setup-backend.bat
```

> `php artisan storage:link` membuat tautan untuk gambar resep. Di Windows, jika gagal, jalankan PowerShell **as Administrator** atau aktifkan **Developer Mode** di Windows Settings.

### 5. Siapkan Android SDK

1. Buka **Android Studio**.
2. Pilih **Open**, arahkan ke `C:\MasakAja\MasakAja_frontend`.
3. Tunggu proses **Gradle Sync** selesai.
4. Android Studio akan membuat file `local.properties` otomatis.

> Jika folder project disalin dari laptop lain (misalnya Linux), hapus dulu file `local.properties` karena isinya masih menunjuk ke folder SDK lama:
>
> ```powershell
> Remove-Item C:\MasakAja\MasakAja_frontend\local.properties -ErrorAction SilentlyContinue
> ```
>
> Buka lagi project di Android Studio agar file itu dibuat ulang untuk Windows.

Jika file `local.properties` belum ada, buat manual di folder `MasakAja_frontend`:

```properties
sdk.dir=C\:\\Users\\NAMA\\AppData\\Local\\Android\\Sdk
```

Ganti `NAMA` dengan nama pengguna Windows Anda.

### 6. Atur JAVA_HOME

Di PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
```

Cek:

```powershell
cd C:\MasakAja\MasakAja_frontend
.\gradlew.bat -v
```

Kalau muncul versi Java 17 atau lebih baru, berarti sudah benar.

---

## Langkah 1 — Siapkan HP (sekali saja)

1. Di HP, buka **Setelan / Settings**.
2. Masuk ke **Tentang ponsel / About phone**.
3. Ketuk **Nomor build / Build number** sebanyak **7 kali** sampai muncul pesan "Anda sekarang menjadi pengembang".
4. Kembali ke Setelan, cari **Opsi pengembang / Developer options**.
5. Aktifkan **USB debugging / Debugging USB**.
6. Sambungkan HP ke laptop dengan kabel USB.
7. Akan muncul pertanyaan di HP: **"Izinkan debugging USB?"**
   - Centang **Selalu izinkan dari komputer ini / Always allow**.
   - Ketuk **Izinkan / Allow**.

> Jika pertanyaan tidak muncul, cabut dan sambungkan ulang kabelnya. Ubah mode USB di HP ke **Transfer file / File transfer (MTP)**, bukan "Hanya mengisi daya".

Cek dari PowerShell:

```powershell
adb devices
```

Yang benar akan terlihat seperti:

```text
List of devices attached
R58M123456A     device
```

Kalau tertulis `unauthorized`, buka HP dan tekan **Izinkan**. Kalau kosong, ganti kabel atau pasang driver USB resmi merk HP.

---

## Langkah 2 — Nyalakan server

Buka **PowerShell** (klik Start, ketik `powershell`, tekan Enter), lalu jalankan:

```powershell
cd C:\MasakAja
.\scripts\windows\start-server-usb.bat
```

Yang dilakukan file ini:

1. Memeriksa apakah HP terdeteksi.
2. Menghubungkan HP ke server lewat kabel USB (`adb reverse`).
3. Menjalankan server dengan batas upload 8 MB.

Kalau berhasil, akan muncul:

```text
OK: HP bisa mengakses server di 127.0.0.1:8000
== 3. Menjalankan server ==
```

**Penting:** biarkan jendela PowerShell ini tetap terbuka. Jangan ditutup selama memakai aplikasi. Server berhenti jika jendela ditutup atau menekan `Ctrl+C`.

> Jika muncul peringatan **Windows Defender Firewall**, pilih **Allow access** untuk jaringan **Private**.

---

## Langkah 3 — Pasang aplikasi ke HP

Buka **PowerShell kedua** (jangan tutup jendela pertama), lalu jalankan:

```powershell
cd C:\MasakAja
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\scripts\windows\install-app-usb.bat
```

Tunggu sampai muncul:

```text
BUILD SUCCESSFUL
Aplikasi sudah terpasang di HP.
```

Proses pertama kali bisa memakan waktu beberapa menit. Jangan cabut kabel selama proses berjalan.

> Perintah ini membuat versi aplikasi yang cocok untuk sambungan USB. Kalau sebelumnya aplikasi pernah dipasang untuk emulator, tetap jalankan langkah ini lagi.

---

## Langkah 4 — Buka aplikasi dan login

1. Di HP, buka aplikasi **MasakAja**.
2. Login dengan akun demo:

| Isi | Nilai |
|---|---|
| Email | `demo@masakaja.com` |
| Password | `demo123` |

3. Coba buka Beranda, pilih resep, buka detail, dan tekan ikon hati untuk favorit.

### Panel admin (opsional, lewat browser laptop)

Buka alamat ini di browser laptop:

```text
http://127.0.0.1:8000/admin/login
```

| Isi | Nilai |
|---|---|
| Email | `admin@masakaja.com` |
| Password | `admin123` |

Upload gambar resep maksimal **5 MB**. Server yang dijalankan lewat `serve.bat` / `start-server-usb.bat` sudah diatur agar PHP menerima file hingga 8 MB.

---

## Kalau ada masalah (Windows)

| Yang terlihat | Artinya | Yang perlu dilakukan |
|---|---|---|
| `php : The term 'php' is not recognized` | PHP belum masuk PATH | Tambahkan folder PHP ke Environment Variables, lalu buka PowerShell baru |
| `php.exe` gagal: `VCRUNTIME140.dll` tidak ditemukan | Visual C++ Redistributable belum terpasang | Pasang **Microsoft Visual C++ Redistributable 2015–2022 (x64)** |
| `composer : ... not recognized` | Composer belum masuk PATH | Pasang Composer, tambahkan `C:\ProgramData\ComposerSetup\bin` ke PATH |
| `mysql : ... not recognized` | MySQL belum masuk PATH | Gunakan terminal Laragon, atau tambahkan folder `bin` MySQL ke PATH |
| `adb : ... not recognized` | Platform-Tools belum masuk PATH | Tambahkan `%LOCALAPPDATA%\Android\Sdk\platform-tools` ke PATH |
| HP tertulis `unauthorized` | Izin di HP belum ditekan | Buka HP, tekan **Izinkan / Allow** pada pertanyaan USB debugging |
| HP tertulis `offline` | Sambungan bermasalah | Cabut kabel, sambungkan lagi, jalankan ulang Langkah 2 |
| HP tidak muncul sama sekali | Kabel/mode USB/driver salah | Pakai kabel data, pilih **Transfer file**, pasang driver USB merk HP |
| `Address already in use` / port 8000 dipakai | Server lain masih jalan | `netstat -ano \| findstr :8000` lalu `taskkill /PID <PID> /F` |
| `storage:link` gagal / gambar tidak muncul | Windows membatasi symlink, atau `public\storage` sisa dari laptop lain | Jalankan PowerShell **as Administrator**; jika perlu hapus `public\storage` lalu jalankan ulang `php artisan storage:link` |
| `JAVA_HOME is not set` | Java belum diatur | Jalankan `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"` |
| `SDK location not found` | `local.properties` belum ada | Buka project di Android Studio sekali, atau buat `local.properties` manual |
| Aplikasi bilang "Tidak dapat terhubung ke server" | Server mati atau sambungan USB terputus | Pastikan jendela server masih terbuka, lalu jalankan ulang Langkah 2 |
| Gambar resep tidak muncul | Server atau sambungan USB bermasalah | Pastikan server hidup dan HP tersambung, lalu jalankan ulang Langkah 2 |
| Gambar gagal diunggah dari admin | Ukuran gambar lebih dari 5 MB | Kompres gambar, lalu upload lagi lewat `http://127.0.0.1:8000/admin` |
| "Terlalu banyak percobaan" saat login | Batas percobaan login | Tunggu 1 menit, lalu coba lagi |
| Aplikasi tidak berubah setelah update | Versi lama masih terpasang | Jalankan ulang Langkah 3 |
| Jendela `.bat` langsung tertutup | Ada error yang tidak terbaca | Jalankan file itu dari PowerShell agar pesan error terlihat |

Jika masih gagal, kirimkan isi jendela PowerShell yang error (screenshot atau salin teksnya).

---

## Cara menghentikan

1. Di jendela server, tekan `Ctrl+C`.
2. Cabut kabel USB.

Saat ingin memakai lagi, ulangi **Langkah 2** dan **Langkah 3** (Langkah 3 hanya jika aplikasi belum ada di HP).

> Sambungan USB ke server perlu diaktifkan ulang setiap kali kabel dicabut atau laptop dihidupkan ulang. Itu sebabnya ada Langkah 2.

---

## Opsional — Memakai Wi-Fi (tanpa kabel)

Cara ini hanya jika kabel USB tidak tersedia.

1. Pastikan HP dan laptop terhubung ke Wi-Fi yang sama.
2. Cari alamat IP laptop:
   ```powershell
   ipconfig
   ```
   Lihat **IPv4 Address** pada adapter Wi-Fi, misalnya `192.168.1.10`.
3. Nyalakan server dari PowerShell:
   ```powershell
   cd C:\MasakAja
   .\scripts\windows\serve.bat
   ```
4. Buka PowerShell kedua, pasang aplikasi dengan alamat IP laptop:
   ```powershell
   cd C:\MasakAja\MasakAja_frontend
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat installDebug -PAPI_BASE_URL=http://192.168.1.10:8000/api/v1/
   ```
   Ganti `192.168.1.10` dengan hasil langkah 2.
5. Tambahkan IP tersebut ke `app\src\main\res\xml\network_security_config.xml`:
   ```xml
   <domain includeSubdomains="false">192.168.1.10</domain>
   ```
   lalu jalankan ulang perintah pemasangan.
6. Jika HP tetap tidak bisa terhubung, izinkan PHP/port 8000 di **Windows Defender Firewall** untuk jaringan Private.

Untuk pemakaian sehari-hari, cara USB lebih mudah karena tidak perlu mengatur IP dan firewall.
