# Catatan Project App

File ini dipakai untuk mencatat fitur, perilaku, dan struktur penting yang sudah ditambah atau diubah di project. Ini bukan changelog git; isinya cukup ringkasan praktis supaya mudah ingat kondisi app saat ini.

## Aturan Build & Sinkronisasi

- Build menggunakan command bash ./gradlew assembleDebug --build-cache
- Install ulang APK debug menggunakan `adb install -r /storage/emulated/0/AndroidIDEProjects/SMAN4/app/build/outputs/apk/debug/app-debug.apk`
- Karena HP memakai multi-user, install APK ke user utama dengan `adb install --user 0 /storage/emulated/0/AndroidIDEProjects/SMAN4/app/build/outputs/apk/debug/app-debug.apk`
- Untuk replace di user utama gunakan `adb install --user 0 -r /storage/emulated/0/AndroidIDEProjects/SMAN4/app/build/outputs/apk/debug/app-debug.apk`
- Jangan uninstall aplikasi dulu saat install ulang, agar data aplikasi tetap aman
- Buka aplikasi lewat ADB menggunakan `adb shell am start -n id.web.bimasoft.sman4kotabengkuluv55/id.web.bimasoft.sman4kotabengkuluv55.MainActivity`
- Jangan gunakan `adb shell monkey` untuk membuka aplikasi karena di perangkat ini dapat memicu lock rotate

## Aturan Catatan

- Setiap perubahan berikutnya pada project dicatat di file `app.md`.
- Catatan cukup menjelaskan apa yang ditambah, dihapus, atau diubah.
- Tidak perlu mencatat seperti format git commit.
- Tidak perlu mencatat detail push file satu per satu, kecuali ada path khusus yang penting.
- Kalau ada perubahan perilaku app, tulis dampaknya secara singkat.

## Struktur Project Saat Ini

- Project sudah direkonstruksi menjadi Android app bersih dari hasil decompile APK.
- Source app utama ada di:
  - `app/src/main/java/id/web/bimasoft/sman4kotabengkuluv55/MainActivity.java`
  - `app/src/main/java/id/web/bimasoft/sman4kotabengkuluv55/WebViewActivity.java`
  - `app/src/main/java/id/web/bimasoft/sman4kotabengkuluv55/JSBridge.java`
- Package/app id saat ini:
  - `namespace`: `id.web.bimasoft.sman4kotabengkuluv55`
  - `applicationId`: `id.web.bimasoft.sman4kotabengkuluv55`
  - Java package: `id.web.bimasoft.sman4kotabengkuluv55`
- Package aplikasi sudah diubah penuh ke `id.web.bimasoft.sman4kotabengkuluv55`, termasuk namespace Gradle, applicationId, Manifest component, Java package, custom view XML, dan action string internal.

## Dependency

Source library hasil JADX tidak dipakai sebagai source app. Library AndroidX/Material diganti dependency Gradle resmi:

```gradle
implementation 'androidx.appcompat:appcompat:1.6.1'
implementation 'androidx.core:core:1.10.1'
implementation 'com.google.android.material:material:1.9.0'
```

Folder source library decompile yang sudah dihapus dari source app:

```text
android/
androidx/
com/
kotlin/
kotlinx/
org/
```

File generated/decompiled yang dihapus:

```text
R.java
BuildConfig.java
```

Keduanya akan dibuat otomatis oleh Android Gradle Plugin saat build.

## BuildConfig

- `BuildConfig` diaktifkan lagi lewat Gradle agar class `id.web.bimasoft.sman4kotabengkuluv55.BuildConfig` dibuat otomatis.
- Nilai release mengikuti metadata app: `APPLICATION_ID=id.web.bimasoft.sman4kotabengkuluv55`, `BUILD_TYPE=release`, `DEBUG=false`, `VERSION_CODE=1`, dan `VERSION_NAME=1.0`.

## Resource

Resource hasil decompile library yang tidak dipakai sudah dibersihkan, termasuk resource seperti:

```text
abc_*
mtrl_*
material_*
design_*
layout test
public.xml
META-INF
```

Resource app yang dipertahankan:

```text
activity_main.xml
activity_web_view.xml
strings.xml
colors.xml
styles.xml
values-night/styles.xml
backup_rules.xml
data_extraction_rules.xml
icon launcher
tutwuri.png
```

## Perilaku App

- `MainActivity` membuka halaman awal berisi tata tertib dan tombol masuk.
- URL default tetap:

```text
https://cbt-smanpa.sch.id/
```

- `WebViewActivity` memuat URL ke dalam WebView.
- `JSBridge` tetap tersedia dengan nama JavaScript:

```text
JSBridge
```

- Method bridge yang tersedia:

```text
checkBimasoftExamClient(String message)
```

## Perubahan Perilaku yang Dihapus

Logika deteksi keluar aplikasi dari sisi Java app sudah dihapus:

```text
onPause()
onWindowFocusChanged(...)
javascript:selesaiTest()
```

Logika pemberitahuan koneksi/error dari sisi Java app juga sudah dihapus:

```text
onReceivedError(...)
network_unstable
app_exit_detected
```

Artinya app tidak lagi secara eksplisit memanggil `selesaiTest()` saat user keluar aplikasi atau kehilangan fokus.

## Catatan Perubahan Terbaru
.
- **Pembaruan Halaman Utama (MainActivity):**
  - Menambahkan alur izin (Permission Flow) untuk meminta izin **Notifikasi** (Android 13+) dan **Layar Mengambang** (`SYSTEM_ALERT_WINDOW`).
  - Menambahkan *Loading Screen* native yang muncul di awal saat aplikasi dibuka.
  - Jika izin belum lengkap, setelah loading akan muncul halaman permintaan izin yang dilengkapi dengan animasi transisi yang halus ala Material 3.
  - Jika izin sudah lengkap, animasi loading akan memudar secara otomatis lalu langsung menampilkan UI ujian tanpa perlu menanyakan izin lagi.
- **Perbaikan Permission Notifikasi (Android 13+):**
  - Bug: dialog izin notifikasi tidak muncul karena kondisi `if-else` di `requestPermissionsFlow()` tidak menggunakan early return, sehingga kode langsung loncat ke overlay.
  - Fix: refactor `requestPermissionsFlow()` menggunakan pola `return` eksplisit — jika notifikasi belum granted, `launcher.launch()` dipanggil dan fungsi berhenti; callback launcher yang melanjutkan ke overlay.
  - Fix: `requestOverlayIfNeeded()` kini menangani kondisi di mana overlay sudah diberikan tapi notifikasi masih ditolak (layar permission tetap tampil, bukan crash atau diam).
  - Fix: `POST_NOTIFICATIONS` hanya diperiksa pada `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` (API 33), sudah benar untuk Android 13+.
- **Pembaruan Animasi & UI (Motion Graphics):**
  - Memisahkan layar permintaan izin Overlay dan Notifikasi menjadi dua layar terpisah (berurutan).
  - Menambahkan native motion graphics menggunakan `ObjectAnimator` pada ikon:
    - **Loading**: Animasi *pulse* membesar-mengecil (bouncy) dan rotasi ringan.
    - **Overlay**: Animasi *floating* melayang naik turun secara halus.
    - **Notifikasi**: Animasi *ringing bell* (berdering memutar kiri-kanan) ditambah efek *bouncy scaling*.

## Fitur License Checker (Supabase)

- Ditambahkan sistem verifikasi lisensi di awal aplikasi.
- Alur app baru: Loading → **License Check** → Permission Flow → Main Content.
- Jika lisensi sudah terverifikasi sebelumnya (cache lokal), layar lisensi dilewati.
- Device binding lisensi sekarang memakai Google Advertising ID atau GAID, bukan Android ID.
- Jika GAID tidak tersedia, app memakai fallback install ID lokal berupa UUID acak yang dibuat sekali per install aplikasi.
- Payload Supabase tetap memakai parameter `p_device_id`, tetapi nilainya sekarang dikirim mentah tanpa prefix seperti `gaid:` atau `install:`.
- Cache lisensi lokal tidak lagi dikunci memakai Android ID agar tidak ikut berubah saat signing key aplikasi berubah.

### Cara Kerja

1. User memasukkan license key format `XXXX-XXXX-XXXX-XXXX`.
2. App mengirim license key + GAID ke Supabase RPC function `verify_license`.
3. Server mengecek:
   - Key valid & aktif → jika belum ada device terdaftar, daftarkan. Jika sudah, cocokkan.
   - Key invalid / device tidak cocok → tolak.
4. Hasil disimpan di cache lokal terenkripsi (AES).

### Anti-Reverse Engineering

- **XOR String Obfuscation**: URL Supabase dan API key disimpan sebagai array int yang di-XOR, direkonstruksi runtime.
- **AES Encrypted Cache**: Status lisensi lokal dienkripsi AES-128 dengan seed internal app agar tidak bergantung pada Android ID.
- **ProGuard/R8**: `minifyEnabled = true` dan `shrinkResources = true` di release build.
- **Server-side Logic**: Semua validasi di PostgreSQL function (`SECURITY DEFINER`), client hanya panggil 1 RPC endpoint.

### File Terkait

- `LicenseChecker.java` — logika lisensi, obfuscation, enkripsi cache.
- `activity_main.xml` — tambah `licenseContainer` (layar input lisensi).
- `MainActivity.java` — integrasi license flow sebelum permission flow.

### Pembaruan UI License Screen

- Teks input (EditText) pada halaman lisensi telah diperbarui:
  - **Latar Transparan**: Menggunakan efek *glass* transparan tanpa latar putih solid, sehingga otomatis menyesuaikan dengan warna background.
  - **Hanya Angka**: Menggunakan `inputType="number"`, memastikan keyboard perangkat hanya menampilkan angka (NumPad).
  - **Auto-Formatting**: Menggunakan `TextWatcher` yang secara otomatis menyisipkan karakter hubung (`-`) pada setiap 4 digit angka yang diketik (Format: `XXXX-XXXX-XXXX-XXXX`).
  - **Maksimal 16 Angka**: Otomatis dibatasi oleh `maxLength="19"` (16 angka + 3 strip).

### Perubahan Auto Login WebView

- Fitur auto isi nama dan password sekarang dijalankan otomatis saat halaman awal WebView selesai dimuat
- Trigger otomatis dijalankan satu kali pada sesi masuk WebView agar tidak berulang di setiap perpindahan halaman
- Tombol `auto` tidak dihapus dan tetap tersedia untuk dialihfungsikan pada perubahan berikutnya
- Auto-login otomatis sekarang hanya mengisi field username dan password tanpa menekan tombol login
- Tombol `auto` di floating bubble sekarang tidak membuka menu auto dan tidak menjalankan auto-login manual, karena auto-login hanya berjalan otomatis dari pengaturan username dan password

## Fitur Broadcast Supabase

- App sekarang mengecek broadcast aktif dari Supabase saat halaman utama `MainActivity` tampil
- Broadcast ditampilkan sebagai popup native jika isi broadcast berbeda dari broadcast terakhir yang pernah ditampilkan di perangkat
- Broadcast yang sama tidak ditampilkan ulang setelah user menekan tombol `Mengerti`
- Pengecekan memakai Supabase URL dan anon key yang sudah dipakai oleh sistem lisensi

## Fitur WebView Session Recorder

- WebView sekarang membuat folder sesi otomatis saat `WebViewActivity` dibuka
- Lokasi output memakai app-specific external storage di `Android/data/id.web.bimasoft.sman4kotabengkuluv55/files/webview_sessions`
- Recorder menyimpan `session.json`, `latest.html`, `latest_text.txt`, snapshot HTML/JSON, log event user, dan log request resource
- Aktivitas user yang dicatat mencakup klik, input, change, submit, focus, keydown, dan scroll

## Perbaikan Floating Gemini

- Menu Gemini di floating bubble sekarang otomatis bergeser ke atas saat keyboard muncul agar textbox tetap terlihat ketika user mengetik
- Pergerakan menu memakai animasi singkat dan akan kembali ke posisi normal saat keyboard ditutup atau user keluar dari menu Gemini
- Value input disimpan apa adanya sesuai kebutuhan pembuatan clone HTML, termasuk field sensitif jika ada
- Resource statis seperti CSS, JavaScript, gambar, icon, dan font dicoba disimpan saat bisa diintercept tanpa memblokir WebView
- Penyimpanan resource dibatasi maksimal 150 MB per sesi, 5 MB per resource, dan 1000 resource agar storage tidak membengkak
- Fitur ini ditujukan sebagai bahan rekonstruksi halaman dan mode auto berikutnya, bukan jaminan full offline mirror sempurna

## Perubahan WebView dan Notifikasi

- `FLAG_SECURE` di `WebViewActivity` dihapus agar halaman WebView bisa di-screenshot atau screen record
- Ditambahkan `ExamClientApp` sebagai `Application` untuk memantau lifecycle semua activity aplikasi
- Saat activity terakhir aplikasi dihancurkan, notifikasi alat bantu dibatalkan dan service floating bubble dihentikan
- Perubahan ini menjaga notifikasi tetap ada saat berpindah dari WebView ke MainActivity, tetapi hilang saat app benar-benar ditutup
- Recorder resource WebView tidak lagi mengganti response asli dari `shouldInterceptRequest`
- Resource statis tetap dicatat dan dicoba disimpan secara async, tetapi WebView sekarang dibiarkan memuat resource lewat pipeline aslinya
- WebView diberi setting kompatibilitas browser tambahan: mixed content allowed, database storage, JS window open, media tanpa gesture, dan cache default
- Recorder DOM memakai `MutationObserver` agar elemen yang muncul belakangan setelah AJAX/render dinamis ikut memicu snapshot

## Perubahan Prompt Gemini

- Instruksi yang membatasi Gemini agar hanya menjawab pertanyaan dari WebView dihapus
- Gemini sekarang boleh menjawab pertanyaan di luar konteks WebView
- Tool `/foto` dan `/scale` tetap tersedia, tetapi hanya diarahkan dipakai jika pertanyaan user memang membutuhkan konteks WebView dan teks WebView tidak cukup
- Tool `/scale` dikembalikan ke model lama berbasis step 0-75
- Gemini sekarang diarahkan memakai `/scale default`, `/scale max`, atau `/scale <0-75>`
- Slider Scale kembali kontinu dari default 0 sampai maksimal 75, lalu WebView dihitung sebagai `100 - step`
- Instruksi tool Gemini dibuat bertahap agar setelah menerima gambar, Gemini tidak terus meminta `/foto` atau `/scale` berulang
- **Proxy Request Tunggal**: Ketika recorder menyala, recorder bertindak sebagai proxy request yang menyalin \Cookie\ dan \User-Agent\ asli WebView.

## Fitur Mode Simulasi Offline

- Menambahkan toggle **Mode Simulasi Offline** di halaman Pengaturan
- Saat aktif, tombol Masuk di halaman utama membuka file simulasi lokal (`file:///android_asset/offline/simulasi.html`) alih-alih URL CBT online
- Badge chip oranye **✈ Mode Simulasi Offline** muncul di bawah tombol Masuk saat mode aktif
- File simulasi dikemas di `app/src/main/assets/offline/simulasi.html` berdasarkan snapshot `offline_sesi_1/standalone.html`
- Session Recorder tidak dijalankan saat membuka URL `file://`
- WebView dikonfigurasi dengan `allowFileAccessFromFileURLs` dan `allowUniversalAccessFromFileURLs` agar resource dalam HTML bisa dimuat
- Floating bubble tools tetap aktif dan bekerja normal saat mode simulasi offline digunakan
 ke default otomatis
- Pesan limit tool lama diganti agar tidak menampilkan error `Gemini terlalu sering meminta tool`
- Input Gemini dibuat satu baris dengan tombol keyboard Send/Enter untuk langsung mengirim prompt
- Saat input Gemini fokus dan keyboard muncul, area chat discroll ke bawah agar textbox tetap terlihat

## Perbaikan Cleanup Notifikasi

- Cleanup notifikasi aplikasi sekarang memakai `NotificationManager.cancelAll()` melalui `ToolsNotificationHelper.cancelAll`
- `CleanupService` sekarang tetap sticky, menangani `onTaskRemoved`, membersihkan semua notifikasi aplikasi, menghentikan `FloatingBubbleService`, lalu memanggil `stopSelf()`
- `FloatingBubbleService` juga menangani `onTaskRemoved` sebagai fallback agar bubble berhenti dan notifikasi status bar ikut hilang saat aplikasi di-dismiss dari recent apps
- Manifest service diberi `android:stopWithTask="false"` agar callback `onTaskRemoved` tetap bisa dipanggil saat task aplikasi dihapus

## Perbaikan Copy Clipboard

- Fungsi salin teks WebView sekarang memakai helper `copyToClipboard` yang mengecek isi teks dan service clipboard sebelum memanggil `setPrimaryClip`
- Hasil `evaluateJavascript` sekarang didecode dengan parser JSON agar newline, kutip, Unicode, dan karakter escape tersalin benar di Android 10 sampai 14+
- Tombol Salin di floating menu sekarang langsung menutup menu dan kembali menjadi floating bubble kecil setelah broadcast salin dikirim

## Perubahan Menu Gemini AI

- Auto-tool tangkap layar dari respons Gemini dihapus, sehingga Gemini tidak lagi bisa memicu `/foto` atau `/scale` sendiri dari jawaban model
- Command manual `/foto` ditambahkan lewat overlay command yang muncul saat user mengetik `/` di input Gemini
- Command `/foto` mengirim gambar WebView terbaru beserta prompt user ke Gemini
- Double-tap cepat pada tombol kirim Gemini sekarang mengambil teks WebView saat itu dan mengirimkannya sebagai prompt
- Icon tombol kirim Gemini diperbarui dengan tombol biru solid dan icon putih agar lebih jelas saat digunakan

## Perubahan Auto Update

- Popup update sekarang mengecek izin pasang aplikasi dari sumber tidak dikenal sebelum download dimulai
- Jika izin belum diberikan, popup update menampilkan tombol untuk membuka halaman izin pasang aplikasi
- Setelah user kembali dari halaman izin, app mengecek ulang izin dan download otomatis dimulai jika izin sudah diberikan
- Popup update memakai animasi pulse saat proses izin/download berlangsung
- Download update tidak dijalankan saat izin install belum tersedia
- Setelah APK update selesai didownload, file APK pending install disimpan di memori activity
- Installer update sekarang dibuka lewat Activity Result agar app langsung tahu saat installer ditutup atau dibatalkan
- Jika installer ditutup atau dibatalkan, app otomatis membuka installer update lagi selama APK pending install masih ada
- Animasi popup update diperjelas dengan pulse ring dan icon panah yang bergerak
- Desain popup update dipindahkan ke layout custom `dialog_update.xml` agar tidak terlihat seperti dialog Android bawaan
- Teks popup update dirapikan agar status izin, download, dan installer lebih mudah dipahami
- Area animasi icon update diperbesar dan clipping dimatikan agar efek circle pulse tidak terlihat terpotong frame kotak

### Setup Tabel Broadcast Supabase

Jalankan SQL berikut di Supabase SQL Editor untuk membuat tabel broadcast:

```sql
CREATE TABLE broadcasts (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  title TEXT DEFAULT 'Broadcast' NOT NULL,
  message TEXT NOT NULL,
  active BOOLEAN DEFAULT true NOT NULL,
  created_at TIMESTAMPTZ DEFAULT NOW() NOT NULL,
  updated_at TIMESTAMPTZ DEFAULT NOW() NOT NULL
);

ALTER TABLE broadcasts ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Allow anon read active broadcasts"
ON broadcasts
FOR SELECT
TO anon
USING (active = true);
```

Contoh menambahkan broadcast baru:

```sql
INSERT INTO broadcasts (title, message, active)
VALUES ('Informasi', 'Ujian dimulai pukul 08.00, pastikan koneksi internet stabil', true);
```

Jika ingin mengganti broadcast, update `message` dan `updated_at`, atau buat row baru dengan `active = true`

## Fitur Auto Update Supabase

- App sekarang mengecek versi terbaru dari Supabase saat halaman utama `MainActivity` tampil
- Jika `version_name` di Supabase sama dengan versi app yang terpasang, app tidak menampilkan popup, tidak download, dan tidak install
- Jika `version_name` berbeda, app menampilkan popup progress download, mengunduh APK dari `apk_url`, lalu membuka installer Android otomatis setelah download selesai
- Karena batasan Android normal, proses install tetap melewati layar konfirmasi installer sistem
- APK update disimpan sementara di folder external files khusus `updates/` dan dibagikan ke installer lewat `FileProvider`

### Setup Tabel Auto Update Supabase

Jalankan SQL berikut di Supabase SQL Editor:

```sql
CREATE TABLE app_updates (
  id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  version_name TEXT NOT NULL,
  version_code INTEGER DEFAULT 1 NOT NULL,
  apk_url TEXT NOT NULL,
  changelog TEXT,
  active BOOLEAN DEFAULT true NOT NULL,
  created_at TIMESTAMPTZ DEFAULT NOW() NOT NULL,
  updated_at TIMESTAMPTZ DEFAULT NOW() NOT NULL
);

ALTER TABLE app_updates ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Allow anon read active app updates"
ON app_updates
FOR SELECT
TO anon
USING (active = true);
```

Contoh menambahkan update baru:

```sql
INSERT INTO app_updates (version_name, version_code, apk_url, changelog, active)
VALUES ('1.1', 2, 'https://domain-kamu.com/app-debug.apk', '**Perubahan:**\n- Perbaikan bug\n- Tampilan lebih rapi', true);
```

Saat rilis APK baru, naikkan `updateVersionName` di `app/src/main/assets/update-version.properties`, upload APK, lalu update `app_updates.version_name`, `app_updates.apk_url`, dan `updated_at`

## Fitur Gemini Tool Execution

- Gemini sekarang bisa meminta app menjalankan tool dengan command khusus dari respons AI
- Command yang didukung:
  - `/foto` untuk mengambil gambar WebView saat ini dan mengirimkannya kembali ke Gemini sebagai input gambar
  - `/scale default` untuk mengembalikan scale ke step 0, mengambil gambar baru, lalu mengirimkannya kembali ke Gemini
  - `/scale <0-75>` untuk mengubah step scale, mengambil gambar baru, lalu mengirimkannya kembali ke Gemini
  - `/scale max` untuk mengubah scale ke step maksimal 75, mengambil gambar baru, lalu mengirimkannya kembali ke Gemini
- Command tool tidak ditampilkan sebagai jawaban akhir ke user, app langsung mengeksekusi tool lalu meminta Gemini menjawab ulang
- Jika konteks teks tidak jelas, Gemini diarahkan untuk mengirim `/foto` saja tanpa kata lain
- Jika gambar masih tidak jelas, Gemini diarahkan untuk mengirim `/scale default`, `/scale max`, atau `/scale <0-75>` saja tanpa kata lain
- Gambar WebView disimpan sementara di memori proses sebagai JPEG dan dikirim ke Gemini sebagai `inline_data`, bukan disimpan permanen ke storage
- Limit tool otomatis dibatasi maksimal 3 kali per pertanyaan agar tidak looping terus

## Pembaruan Settings, Broadcast, dan License Input

- Halaman pengaturan mengganti label `Gemini Key Lokal` menjadi `Gemini Key`
- Hint Gemini key tidak lagi menyebut key default atau key Supabase
- Teks deskripsi atas halaman pengaturan dihapus
- Kata `NIS` di label dan hint auto username dihapus
- Pengaturan sekarang otomatis disimpan saat user meninggalkan input box
- Saat user mengetuk area kosong di halaman pengaturan, cursor input dihilangkan, keyboard ditutup, dan perubahan disimpan
- Broadcast popup sekarang mendukung newline dan teks tebal dengan format `**teks**`
- Isi broadcast panjang sekarang bisa discroll di dalam popup
- Tombol `Mengerti` di broadcast tetap terlihat normal, tetapi harus ditahan untuk menutup popup agar informasi tidak tertutup karena sekali tap
- Link di broadcast dan changelog update otomatis dibuat biru dan bisa dibuka di browser
- Popup update sekarang mengambil field `changelog` dari Supabase dan menampilkannya di dalam area scroll dengan dukungan newline, bold, dan link
- Input license key sekarang bisa diverifikasi lewat tombol enter/done di keyboard, lalu keyboard ditutup
- Deskripsi izin notifikasi diperbarui agar menjelaskan bahwa alat bantu diakses melalui notifikasi

## Pembaruan Floating Tools dan Tutorial Main

- Saat panel Gemini di floating bubble ditutup dari area luar, menu langsung tertutup tanpa kembali ke menu utama
- Jika floating bubble dibuka lagi setelah panel Gemini ditutup, panel Gemini langsung tampil kembali
- Untuk kembali ke menu utama dari panel Gemini, user harus menekan tombol back di panel Gemini
- Floating menu sekarang menampilkan tutorial pertama kali saat user membuka float bubble, berisi ringkasan Salin, Scale, Auto, Gemini, dan tombol tutup
- Panel Gemini sekarang menampilkan tutorial pertama kali saat dibuka, berisi cara kirim prompt, konteks WebView, tool `/foto`, tool `/scale <0-75>`, dan tombol back
- Floating bubble sekarang memberi vibrasi ringan saat muncul atau di-reset dari notifikasi
- Notifikasi alat bantu sekarang dibuat saat user sudah masuk halaman utama aplikasi, bukan saat WebView dibuka
- Halaman utama menampilkan tutorial satu kali untuk menunjukkan lokasi pengaturan dan memberi tahu akses alat lewat notifikasi
- Tutorial halaman utama diganti dari alert biasa menjadi overlay fullscreen yang menggelapkan area lain dan menyorot tombol pengaturan dengan ring animasi
- Tutorial highlight diperbarui menjadi dua langkah: pertama menyorot tombol pengaturan, lalu setelah layar diketuk berpindah animasi ke area notifikasi di bagian atas layar
- Overlay tutorial sekarang digambar langsung di atas decor window dengan background gelap dan hint text pada setiap langkah
- Highlight langkah notifikasi sekarang berbentuk bar rounded-rect sepanjang area notification bar, bukan lingkaran
- Vibrasi floating bubble diperkuat dengan fallback haptic feedback dan `VibratorManager` untuk Android baru
- Judul popup broadcast sekarang selalu ditampilkan sebagai `Notification`
- Tombol WhatsApp dipindahkan ke popup broadcast di bawah kiri isi broadcast, bukan di halaman utama
- Icon WhatsApp sekarang memakai satu resource `drawable/whatsapp.xml` berwarna hijau
- Tombol WhatsApp dan tombol `Mengerti` pada popup broadcast sekarang berada di action row yang sama
- Isi teks broadcast diberi padding horizontal agar margin kembali rapi seperti dialog standar
- Popup broadcast diganti menjadi custom dialog modern dengan card rounded, header icon, subtitle, spacing rapi, dan animasi masuk
- Warna popup broadcast disamakan dengan nuansa gelap halaman pengaturan, termasuk teks terang dan aksen ungu lembut
- Dim background popup broadcast dikurangi agar layar belakang tidak terlihat seperti dihitamkan total
- Warna card tutorial disamakan dengan nuansa gelap halaman pengaturan dan overlay tutorial dibuat tidak terlalu pekat
- Tutorial pengaturan/notifikasi tidak muncul sebelum update check dan broadcast selesai
- Jika ada broadcast, tutorial baru muncul setelah user menekan `Mengerti`
- Overlay tutorial diberi animasi masuk dan keluar berupa fade serta scale halus
- Notifikasi alat bantu tidak lagi dibatalkan saat keluar dari WebView
- Aksi `Tutup` di notifikasi alat bantu dihapus agar notifikasi hanya hilang saat aplikasi ditutup
- Channel notifikasi alat bantu diganti ke channel importance high agar tampil sebagai notifikasi penting
- `CleanupService` sekarang dimulai dari MainActivity agar notifikasi alat bantu dibersihkan saat task aplikasi ditutup
- Channel notifikasi alat bantu diturunkan ke importance default dengan channel id baru `tools_channel_normal` agar tidak muncul sebagai spanduk

### Setup Supabase (Reference Kode)

Berikut adalah kode SQL yang harus dijalankan di [Supabase SQL Editor](https://supabase.com/dashboard) untuk membuat sistem penyimpanan lisensi:

```sql
-- 1. Buat tabel penyimpanan license key
CREATE TABLE licenses (
  id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  license_key TEXT    UNIQUE NOT NULL,
  device_id   TEXT    DEFAULT '',
  activated_at TIMESTAMPTZ,
  active      BOOLEAN DEFAULT true NOT NULL,
  created_at  TIMESTAMPTZ DEFAULT NOW()
);

-- 2. Aktifkan Row Level Security (WAJIB)
ALTER TABLE licenses ENABLE ROW LEVEL SECURITY;

-- 3. Buat RPC Function untuk Validasi (Dipanggil oleh App Android)
CREATE OR REPLACE FUNCTION verify_license(p_license_key TEXT, p_device_id TEXT)
RETURNS JSON
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_record RECORD;
BEGIN
  SELECT * INTO v_record FROM licenses WHERE license_key = p_license_key AND active = true;

  IF NOT FOUND THEN
    RETURN json_build_object('success', false, 'error', 'invalid_key');
  END IF;

  IF v_record.device_id = '' OR v_record.device_id IS NULL THEN
    UPDATE licenses SET device_id = p_device_id, activated_at = NOW() WHERE license_key = p_license_key;
    RETURN json_build_object('success', true, 'message', 'activated');
  END IF;

  IF v_record.device_id = p_device_id THEN
    RETURN json_build_object('success', true, 'message', 'verified');
  END IF;

  RETURN json_build_object('success', false, 'error', 'device_mismatch');
END;
$$;

-- 4. Beri izin ke Anon Key (API Key Public) untuk mengakses Function ini
GRANT EXECUTE ON FUNCTION verify_license(TEXT, TEXT) TO anon;
```

## Fitur Alat Bantu Mengambang (Floating Bubble Tools)

- Mengimplementasikan sistem notifikasi persisten dan bola mengambang untuk alat bantu ujian.

### 1. Notifikasi Alat Bantu (Tools Notification)

- **Judul Notifikasi**: **"SMAN 4 KOTA BENGKULU"**
- **Tombol Aksi**:
  - **Salin**: Menyalin seluruh teks dari halaman webview ke clipboard (menggunakan JavaScript injection).
  - **Float**: Menjalankan/memunculkan bola mengambang di layar.
  - **Tutup**: Menghapus notifikasi secara manual.
- Notifikasi bersifat permanen (`Ongoing`) dan otomatis hilang jika aplikasi ditutup paksa dari *Recent Apps* (menggunakan `CleanupService`).

### 2. Bola Mengambang (Floating Bubble)

- **Desain**: Bola melayang dengan ikon *tutwuri* seukuran standar (`60dp`).
- **Mekanik Gerak**:
  - **Drag & Drop**: Dapat digeser ke mana saja di layar.
  - **Edge Snapping**: Bola otomatis terbang menempel ke sisi kanan atau kiri layar saat dilepas dengan animasi pantul (*Overshoot*).
- **Efek Visual**:
  - Tombol/target hapus bawah sudah dihapus; bubble hanya bisa dibuka, digeser, dan snap ke sisi layar.

### File Terkait

- `FloatingBubbleService.java` — Logika sistem koordinat, drag, edge snapping, dan manajemen window.
- `CleanupService.java` — Menangani penghapusan notifikasi saat task aplikasi dihapus.
- `layout_floating_bubble.xml` — Layout bola.


## Fitur Gemini AI Floating Chat

- Tombol **Gemini AI** pada floating menu kini membuka panel chat native di dalam kotak menu yang sama.
- Perpindahan dari menu tools ke chat memakai animasi fade pada isi kotak, tanpa membuka activity baru.
- Panel chat berisi riwayat pesan, input pertanyaan, tombol kirim, status loading/error, dan tombol kembali ke menu tools.
- Panel chat tidak lagi menampilkan pesan pembuka otomatis saat pertama dibuka.
- Setiap pertanyaan akan meminta teks halaman WebView terbaru melalui broadcast internal:

```text
id.web.bimasoft.sman4kotabengkuluv55.ACTION_GET_WEBVIEW_TEXT
id.web.bimasoft.sman4kotabengkuluv55.ACTION_WEBVIEW_TEXT_RESULT
extra: webview_text
```

- Jika teks WebView tidak tersedia, pertanyaan tetap dikirim ke Gemini dengan konteks chat saja.
- API key dan model Gemini diambil dari Supabase RPC:

```text
/rest/v1/rpc/get_gemini_config
```

## Pembaruan Salin Control Center

- Tombol **Salin** di Control Center tidak lagi mengubah label notifikasi menjadi variasi "Teks disalin".
- App tidak menampilkan feedback toast buatan sendiri setelah salin; jika masih muncul indikator "Disalin", itu berasal dari sistem Android saat clipboard diperbarui.
- Action **Salin** pada notifikasi alat bantu diganti menjadi **Pengaturan**.
- Tombol **Pengaturan** di Control Center dihapus, sehingga pengaturan hanya tersedia dari notifikasi.
- Judul **Control Center** pada floating menu diganti menjadi **Menu**.
- Prompt utama Gemini ditambahkan pada setiap request agar jawaban singkat, memakai teks biasa, tidak memakai LaTeX, markdown, bold, bullet, atau strip.

## Fitur Pengaturan

- Action **Pengaturan** pada notifikasi kini membuka halaman `SettingsActivity`.
- Halaman pengaturan berisi:
  - Text box **Gemini Key Lokal**. Jika diisi, Gemini memakai key lokal ini. Jika kosong, app tetap memakai key dari Supabase.
  - Text box **Prompt AI** dengan isi default aturan jawaban Gemini.
  - Icon AI default di samping text box prompt.
- Setelah pengaturan disimpan, cache config Gemini di-reset agar key/prompt terbaru dipakai pada request berikutnya.
- Fitur pengubah nama dan logo aplikasi dihapus; app kembali memakai nama dan logo default.

## Pembaruan Lifecycle Floating Bubble

- `WebViewActivity.onDestroy()` kini menghentikan `FloatingBubbleService`.
- `CleanupService.onTaskRemoved()` kini juga menghentikan `FloatingBubbleService`.
- Dampaknya, floating bubble ikut hilang saat aplikasi/halaman ujian ditutup.

## Pembaruan Scale DPI & Ikon

- Ikon **Scale** diganti menjadi ikon frame/crop custom agar lebih jelas.
- Ikon **Gemini AI** dibuat ulang menjadi bentuk sparkle berwarna yang lebih dekat dengan gaya logo Gemini.
- Panel **Scale DPI** tidak lagi memakai tombol kembali.
- Saat panel Scale atau Gemini terbuka, mengetuk area luar kotak akan kembali ke menu utama.
- Slider Scale DPI dibuat lebih rapi dengan track dan thumb custom.
- Ditambahkan tombol reset/default DPI berbentuk ikon.
- Arah slider diubah: semakin ke bawah, nilai DPI semakin tinggi dan tampilan WebView semakin kecil.
- Scale WebView kini dibatasi hanya untuk mengecilkan tampilan halaman dari default, bukan memperbesar halaman.

## Pembaruan Ikon Video MP4

- File MP4 dari folder project AndroidIDE dipakai sebagai resource `res/raw`:
  - `copy.mp4`
  - `scale.mp4`
  - `gemini.mp4`
  - `gemini_answer.mp4`
- Ikon tombol **Copy**, **Scale**, dan **Gemini AI** pada menu floating diganti menjadi video loop.
- Video `gemini_answer.mp4` ditaruh di samping chatbox Gemini.
- Video `gemini_answer.mp4` berhenti pada kondisi idle dan berjalan saat Gemini sedang menjawab.
- Teks status kecil seperti "Siap" dan "Menjawab" tidak lagi terlihat karena status digantikan oleh video.
- Video MP4 dirender dengan custom `LoopingVideoView` berbasis `TextureView + MediaPlayer`, supaya MP4 tetap muncul dan ikut alpha/fade/morph lebih halus dibanding `VideoView`.
- Indikator `gemini_answer.mp4` dipindahkan ke samping kotak jawaban Gemini, bukan di samping input chat.

## Pembaruan Interaksi Menu & Slider

- Efek ripple/gelap saat menekan ikon menu dihapus agar lebih menyatu dengan ikon MP4.
- Tombol menu kini memakai animasi press scale ringan saat ditekan.
- Tombol **Auto** menjadi toggle: default ikon play, saat ditekan berubah menjadi ikon pause dengan animasi membesar ringan.
- Slider Scale DPI diganti dari `SeekBar` rotate menjadi custom `VerticalScaleSlider`.
- Titik awal slider Scale DPI berada di bawah sebagai default.
- Label hint "Normal" dan "Kecil" pada slider dihapus.
- Tampilan slider dibuat lebih bersih dengan track vertikal, fill warna biru, dan thumb bulat.

## Pembaruan Auto, Scale, dan Transisi Bubble

- Ikon **Auto** memakai dua state: **play** saat idle/nonaktif dan **pause** saat aktif.
- Ikon **Auto** memiliki animasi idle melayang, lalu membesar sebentar saat ditekan/berganti state.
- Tombol reset/default pada panel **Scale DPI** dihapus dari UI.
- Label tombol Gemini di menu utama diganti menjadi **Gemini**, sedangkan judul teks pada panel chat Gemini tetap dihapus.
- Transisi dari floating bubble ke kotak menu diperbaiki: gambar bubble asli hanya fade out/fade in di posisi tetap, tidak ikut berubah bentuk mengikuti morph kotak.
- Ikon **Auto** play/pause dibuat lebih rounded agar tidak terlihat tajam.
- Animasi buka/tutup floating menu diberi guard agar tap berulang saat transisi tidak memulai ulang animasi dan tidak menyebabkan jitter.
- Animasi interaksi **Auto** diganti dari shake menjadi scale-up ringan saat disentuh.
- Warna ikon **Auto** play/pause dibuat hitam pekat (`#000000`).
- Tombol kirim/enter pada panel Gemini memakai ikon outline default dan berubah menjadi ikon filled biru dengan animasi fade saat disentuh.
- Logika magnet hapus/target X/tempat sampah pada floating bubble dihapus seluruhnya.
- Menu utama floating diberi titik merah kecil di kanan header; tombol ini mematikan floating bubble/service.
- Kotak floating menu diberi margin atas/bawah lebih besar saat dibuka, sehingga tidak bisa muncul terlalu menempel di paling atas atau bawah layar.
- Floating bubble menyembunyikan gambar ikon sepenuhnya, termasuk saat disentuh/drag, dan hanya menyisakan spot transparan gelap sebagai penanda posisi.
- Blur background dihapus; spot bubble sekarang memakai overlay hitam transparan 2% (`#05000000`) sehingga latar belakang tetap terlihat dan hanya sedikit digelapkan.
- Saat floating bubble baru muncul dari tombol Float, outline hitam bulat putus-putus terus berputar/berdenyut sampai bubble disentuh.
- Saat menu kotak ditutup, bubble menampilkan outline hitam bulat putus-putus yang berputar dan berdenyut selama 0.5 detik sebagai penanda posisi.
- Tombol merah kanan pada menu utama menutup kotak dengan animasi collapse terlebih dahulu, lalu mematikan floating bubble/service.
- Zona buang floating bubble memakai gradasi hitam full-screen dari bawah layar tanpa ikon X/tempat sampah, dan muncul lebih awal saat bubble mendekati bagian bawah.
- Jika bubble dilepas saat berada di zona gradasi bawah, floating bubble/service langsung dimatikan.

## Fitur Auto Login WebView

- Tombol **Auto** pada floating menu kini menjalankan autofill login terbatas untuk WebView.
- Data login disimpan dari halaman **Pengaturan**:
  - **Auto Username/NIS**
  - **Auto Password** (input dimask).
- Saat Auto dinyalakan, `FloatingBubbleService` menjalankan loop ringan setiap `1500ms` dan mengirim broadcast:

```text
id.web.bimasoft.sman4kotabengkuluv55.ACTION_RUN_AUTO_LOGIN
```

- `WebViewActivity` menerima broadcast tersebut, mengambil data login lokal dari `AppSettings`, lalu menjalankan JavaScript autofill via `evaluateJavascript`.
- Script Auto memakai strategi hybrid:
  - Selector umum seperti `#username`, `#user`, `#nis`, `input[name=username]`, `input[name=user]`, `input[name=nis]`, dan `input[type=password]`.
  - Fallback detector berdasarkan `type`, `name`, `id`, `placeholder`, dan `aria-label`.
- Setelah field ditemukan, script mengisi username/password, men-trigger event `input`, `change`, dan `keyup`, lalu mencari tombol login/masuk/submit untuk diklik.
- Result Auto dikirim balik lewat broadcast:

```text
id.web.bimasoft.sman4kotabengkuluv55.ACTION_AUTO_LOGIN_RESULT
extra: auto_login_status
```

- Auto berhenti otomatis jika status result `clicked` atau `missing_credentials`.
- Jika halaman belum siap atau field belum ditemukan, Auto tetap mencoba pada tick berikutnya.

## Pembaruan Pengaturan & Reset Floating Bubble

- Action **Pengaturan** di notifikasi alat bantu dihapus; notifikasi kini hanya menampilkan **Float** dan **Tutup**.
- Akses awal ke **Pengaturan** dipindahkan ke `MainActivity` lewat ikon gear di pojok kanan atas.
- Ikon gear di halaman utama berdenyut sampai pertama kali dipencet, lalu disembunyikan permanen sebagai tanda entry pengaturan sudah pernah dibuka.
- Tombol **Float** pada notifikasi sekarang juga berfungsi sebagai reset posisi: jika floating bubble sudah aktif, bubble dipindahkan kembali ke posisi awal dan outline penanda lokasi ditampilkan sampai bubble disentuh.

### File Terkait

- `GeminiConfigProvider.java` - mengambil API key dan model Gemini dari Supabase.
- `GeminiClient.java` - memanggil REST Gemini `generateContent`.
- `FloatingBubbleService.java` - mengelola UI chat, state chat, dan request Gemini.
- `WebViewActivity.java` - mengirim teks halaman WebView ke floating service.
- `layout_floating_menu.xml` - menambahkan panel chat Gemini di dalam kotak floating menu.

### Setup Supabase Gemini Config

Contoh SQL untuk menyimpan config Gemini dan mengembalikannya hanya jika lisensi valid untuk device:

```sql
CREATE TABLE app_config (
  key        TEXT PRIMARY KEY,
  value      TEXT NOT NULL,
  updated_at TIMESTAMPTZ DEFAULT NOW()
);

INSERT INTO app_config (key, value)
VALUES
  ('gemini_api_key', 'ISI_GEMINI_API_KEY'),
  ('gemini_model', 'gemini-2.5-flash')
ON CONFLICT (key) DO UPDATE
SET value = EXCLUDED.value,
    updated_at = NOW();

ALTER TABLE app_config ENABLE ROW LEVEL SECURITY;

CREATE OR REPLACE FUNCTION get_gemini_config(p_license_key TEXT, p_device_id TEXT)
RETURNS JSON
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_license RECORD;
  v_api_key TEXT;
  v_model TEXT;
BEGIN
  SELECT * INTO v_license
  FROM licenses
  WHERE license_key = p_license_key
    AND device_id = p_device_id
    AND active = true;

  IF NOT FOUND THEN
    RETURN json_build_object('success', false, 'error', 'invalid_license');
  END IF;

  SELECT value INTO v_api_key FROM app_config WHERE key = 'gemini_api_key';
  SELECT value INTO v_model FROM app_config WHERE key = 'gemini_model';

  IF v_api_key IS NULL OR v_api_key = '' THEN
    RETURN json_build_object('success', false, 'error', 'missing_api_key');
  END IF;

  RETURN json_build_object(
    'success', true,
    'api_key', v_api_key,
    'model', COALESCE(NULLIF(v_model, ''), 'gemini-2.5-flash')
  );
END;
$$;

GRANT EXECUTE ON FUNCTION get_gemini_config(TEXT, TEXT) TO anon;
```

## Pembaruan UI & Fitur Tambahan (Terbaru)

- **Menu Persegi Panjang (Slimmer Floating Menu):**
  - Kotak menu diubah proporsinya menjadi `180dp` x `300dp` sehingga tampak sebagai persegi panjang tegak (lebih ramping).
- **Gemini AI State Retention:**
  - Jika pengguna mengklik di luar kotak menu saat sedang berada di halaman Gemini AI, menu akan mengecil menjadi bubble seperti biasa.
  - Namun, ketika bubble diklik kembali, kotak akan langsung terbuka pada halaman Gemini AI (state tersimpan), tidak kembali ke menu utama.
- **Pintasan Kirim Konteks (3x Klik):**
  - Tombol **Kirim** pada Gemini AI (sekarang berupa ikon *Send*) telah diperbarui.
  - Jika textbox masih kosong dan pengguna mengeklik tombol Kirim 3x dengan cepat, aplikasi otomatis mengisi textbox dengan prompt `"Jawablah pertanyaan ini"`, menyalin isi halaman WebView (konteks berjalan), dan mengirimkannya ke Gemini AI.
- **Fitur Scale DPI Realtime:**
  - Menambahkan menu **Scale** dengan ikon *zoom* di menu alat bantu (sebelah Salin).
  - Ketika diklik, akan muncul tampilan *slider bar* (SeekBar) dengan transisi memudar.
  - Menggeser slider akan mengatur persentase pembesaran/pengecilan teks (*text zoom*) pada WebView secara langsung (*realtime*).

## Pembaruan Desain Pengaturan

- Halaman `SettingsActivity` mengikuti referensi desain dari `/sdcard/text.html`:
  - Background gelap `#131313`
  - Top app bar dengan tombol kembali
  - Input rounded gelap dengan border tipis
  - Prompt AI memakai card gelap dengan ikon AI
  - Tombol **Simpan** dipindahkan ke bottom save bar
- Ikon gear pengaturan di `MainActivity` dipindahkan ke samping teks nama app **Exam SMAN 4 Kota Bengkulu**
- Jika entry pengaturan sudah disembunyikan, tombol gear kini ikut disabled dan tidak bisa ditekan dari area kosongnya

## Helper Visual Check HP

- Ditambahkan script lokal `test-phone-app.ps1` untuk menjalankan app di HP lewat ADB, mengambil screenshot, mengambil UI dump, menjalankan aksi test sederhana, lalu menutup app otomatis dengan `force-stop`
- Screenshot dan dump hasil cek disimpan di folder `phone-test-artifacts/`
- Script mendukung aksi opsional seperti `wait:S`, `tap:X,Y`, `text:VALUE`, `key:KEYCODE`, dan `shot:NAME`

## Perbaikan Posisi Gear Pengaturan

- Tombol gear pengaturan di halaman utama tidak lagi berada di bawah logo
- Tombol gear dikembalikan ke posisi kanan atas halaman utama seperti versi yang sudah terlihat berfungsi
- Jika entry pengaturan sudah dipencet, ikon gear dibuat transparan tetapi area tombol tetap aktif sehingga pengaturan masih bisa dibuka dari titik yang sama

## Pembaruan Animasi Gear Pengaturan

- Animasi penanda awal pada gear pengaturan tidak lagi memakai tombol bulat putih solid
- Gear kini tampil sebagai ikon saja dengan efek pulse ringan, ditambah ring putih transparan yang melebar untuk menunjukkan posisi tombol
- Ring pulse diberi area lebih longgar agar tidak terlihat terpotong frame, dan gerakan ikon dibuat lebih jelas membesar-mengecil
- Halaman pengaturan dirapikan lebih dekat ke referensi `text.html` dengan font sans-serif/medium dan ikon sparkle `auto_awesome` untuk Prompt AI
- Saat halaman pengaturan ditutup, icon gear muncul sebentar lalu fade dari opacity 100 ke 0 sebagai penanda posisi tombol tersembunyi

## Pembaruan Aturan Testing ADB

- `AGENTS.md` ditambah aturan agar testing lewat ADB dilakukan lebih singkat dan jelas untuk user yang memakai HP yang sama dengan device ADB
- UI dump tidak dilakukan berulang di halaman yang sama, hanya saat pindah halaman, setelah klik penting, atau saat perlu bukti kondisi UI
- Agen harus memberi update sebelum aksi yang terlihat di HP dan mengembalikan setting perangkat sementara setelah testing
- Testing dalam satu halaman harus disusun dulu alurnya, dieksekusi ringkas dalam satu rangkaian command jika aman, lalu cukup cek hasil akhir

## Pembaruan Pengaturan Otomatis Tersimpan

- Tombol **Simpan** pada halaman pengaturan dihapus
- Pengaturan Gemini Key Lokal, Auto Username/NIS, Auto Password, dan Prompt AI kini otomatis tersimpan saat user keluar dari halaman pengaturan
- Dampaknya user tidak perlu menekan tombol Simpan; kembali dari menu pengaturan langsung menyimpan perubahan

## Pembaruan Notifikasi Testing Termux

- Paket `termux-api` dipasang agar agent bisa mengirim notifikasi lewat `termux-notification`
- Notifikasi Termux API berhasil dites dengan title `Codex Test`
- `AGENTS.md` ditambah aturan agar saat testing aplikasi, agent mengirim notifikasi untuk memberi tahu aksi yang sedang dilakukan
- Setelah pengecekan selesai, agent harus mengeluarkan aplikasi dari layar atau menghentikannya lewat ADB jika aman, lalu mengirim notifikasi selesai

## Pembaruan Tampilan Auto Password

- Field **Auto Password** di halaman pengaturan tidak lagi disembunyikan sebagai bullet
- Password auto login kini tampil sebagai teks biasa agar mudah dicek dan diedit

## Perbaikan Tutorial Floating Bubble

- Menambahkan elevation pada `TutorialHighlightView` agar layar tutorial tampil di atas layer bubble menu dan tidak tertutup
- Perbaikan ini mencegah tutorial tersembunyi di belakang layer kartu bubble yang memiliki animasi elevation
- Menambahkan langkah ketiga (step tambahan) pada tutorial Gemini AI untuk menyorot ikon *Send*
- Langkah tambahan tersebut menjelaskan bahwa mengetuk tombol *Send* 3x dengan cepat saat kotak kosong akan otomatis mengambil konteks teks halaman dan mengirimkannya ke AI
## Pembaruan UI, Tutorial, dan Tema Adaptif
- Menambahkan layar permintaan izin Installer (Install Unknown Apps) pada saat startup (setelah notifikasi) yang dilengkapi dengan animasi *floating*.
- Memperbarui dialog Broadcast: mengubah judul menjadi "Pemberitahuan", menghapus sub-judul "Informasi terbaru", serta menambahkan animasi dering (bouncy) pada ikon lonceng.
- Memperbarui teks tutorial di halaman utama untuk memperjelas fungsi ikon pengaturan (layanan penghubung Gemini, fitur auto isi data masuk).
- Mengubah mekanisme navigasi tutorial (TutorialHighlightView) sehingga pengguna kini diwajibkan untuk mengetuk kotak/popup tutorial untuk melanjutkan, bukan lagi di sembarang area layar.
- Memperbarui panduan *floating menu*: memecah langkah tutorial menjadi penjelasan individual untuk tombol Salin, Auto, Scale, dan Gemini.
- Menghapus deskripsi "Fitur Gemini" yang panjang dari tutorial Gemini, diganti dengan penjelasan padat tentang fungsi input dan pengiriman (termasuk fitur klik 3x secara langsung).
- Menambahkan langkah tutorial khusus untuk menjelaskan fitur Scale saat panel Scale DPI pertama kali dibuka.
- Menerapkan *Adaptive Theming* (Light/Dark Mode) secara global. Menghapus *hardcoded hex colors* dari layout (pengaturan, dialog, dll.) dan memindahkannya ke referensi @color/ di colors.xml dan  alues-night/colors.xml agar teks selalu terbaca di tema gelap maupun terang.

## Pembaruan Teks Petunjuk Tutorial
- Mengubah petunjuk langkah tutorial (hint) dari "Ketuk untuk lanjut" menjadi "Ketuk popup untuk lanjut" agar pengguna lebih jelas bahwa interaksi klik harus dilakukan pada area card/popup tutorial saja

## Perbaikan Crash Tema Terang
- Memperbaiki crash saat aplikasi dibuka dalam mode tema terang
- Penyebabnya adalah `android:statusBarColor` memakai referensi theme attribute `?attr/colorPrimaryVariant`, lalu pada perangkat ini resource color juga masih dibaca sebagai reference saat theme diterapkan
- Nilai status bar theme light dan dark diganti memakai warna hex literal agar aplikasi bisa start normal
- Semua item warna utama di `Theme.ExamClient` juga dibuat memakai hex literal untuk menghindari crash `Can't convert value to color` dari ROM perangkat saat menerapkan theme
- Warna penting di `activity_main.xml` yang dipakai saat startup juga diganti ke hex literal karena resource color pada TextView dapat memicu `Can't convert to ComplexColor` di mode terang pada perangkat ini

## Perbaikan Tema Terang Lanjutan
- Box input aktivasi lisensi dibuat lebih kontras di tema terang dan tetap punya style khusus untuk tema gelap
- Popup broadcast sekarang menerapkan warna light atau dark secara runtime, judulnya memakai title dari Supabase, dan tombol WhatsApp diarahkan ke `6285668269648`
- Popup tutorial menu utama sekarang mengikuti tema terang atau gelap
- Halaman pengaturan menerapkan warna teks, input, icon, dan kartu prompt secara runtime agar tetap terbaca di tema terang
- Popup tutorial floating menu dibuat putih, hint selesai diganti menjadi `Ketuk popup untuk selesai`, dan transisi highlight kotak diperbaiki agar tidak berubah menjadi bulat saat berpindah langkah

## Perbaikan Popup Installer dan Versi Update
- Layar izin installer dan dialog update sekarang menerapkan warna light atau dark secara runtime agar tidak tetap hitam di tema terang
- Logika update sempat dipisahkan dari `PackageInfo.versionName` agar versi update internal tidak perlu mengikuti metadata Android
- Versi update internal kemudian dipindahkan ke file assets agar `UpdateChecker` bisa membacanya langsung saat aplikasi berjalan

## Pemisahan File Versi Update
- Versi update internal sempat dipindahkan ke `app/update-version.properties`
- Mekanisme ini diganti lagi menjadi pembacaan langsung dari assets agar `app/build.gradle` tidak perlu memuat logika versi update
- Nilai versi update internal dinaikkan menjadi `1.1`

## Pembaruan Pembacaan Versi Update
- Versi update internal dipindahkan lagi ke `app/src/main/assets/update-version.properties` agar dibaca langsung oleh `UpdateChecker` saat aplikasi berjalan
- `app/build.gradle` tidak lagi membaca atau menyimpan versi update internal, sehingga metadata Android tetap memakai `versionName 1.0`
- Update checker tetap membandingkan `app_updates.version_name` dari Supabase dengan nilai `updateVersionName` di file assets

## Pembaruan Simulasi Offline Dinamis
- Menambahkan halaman **Atur Simulasi Offline** dari pengaturan untuk mengubah username, nama lengkap, mata pelajaran, judul ujian, durasi, jumlah soal, teks soal, dan pilihan A sampai E
- Konfigurasi simulasi offline disimpan sebagai JSON lokal di `SharedPreferences`
- `simulasi.html` tetap dipakai sebagai template tampilan dan tombol, lalu konten soal dan identitas diganti dari konfigurasi lokal saat halaman dibuka
- Jumlah soal di halaman ujian dan modal **DAFTAR SOAL** sekarang mengikuti jumlah yang diatur user, dengan batas 1 sampai 100 soal
- Mode simulasi offline tetap tanpa kunci jawaban, skor, hasil review, atau mode latihan
- Detail halaman konfirmasi simulasi offline sekarang ikut konfigurasi lokal, termasuk kode mapel, nama test, subtest, tanggal, waktu, durasi test, jumlah soal, status, username, dan nama lengkap
- Form login simulasi offline tidak lagi otomatis diisi dari konfigurasi username
- Default detail test simulasi offline diubah menjadi kode mapel `SIMULASI-UJIAN`, nama test `Simulasi ujian`, subtest `SIMULASI UJIAN`, tanggal `0000-00-00`, waktu `00:00`, dan durasi `0 MENIT` saat field terkait kosong
- Template HTML simulasi offline dibersihkan dari identitas contoh lama agar nama default kembali ke `Nama Siswa` dan username default tetap `siswa01`
- Editor simulasi offline sekarang menyimpan field kosong tetap kosong, lalu halaman simulasi memakai nilai default hanya saat config efektif dibaca oleh WebView
- Editor simulasi offline menghapus input mata pelajaran, input status, tombol terapkan jumlah soal, tombol tambah soal, dan tombol reset contoh
- Input jumlah soal sekarang mengubah daftar soal secara langsung saat diketik, dengan pesan merah di bawah input untuk nilai kurang dari 1 atau lebih dari 100
- Status simulasi offline ditetapkan otomatis menjadi `AKTIF`
- Pesan validasi jumlah soal dipindahkan tepat di bawah input jumlah soal
- Resize jumlah soal di editor simulasi offline dioptimalkan agar hanya menambah atau menghapus kartu soal dari belakang, bukan merender ulang semua kartu
- Tombol hapus pada kartu soal diganti menjadi ikon sampah di pojok kanan atas kartu
- Soal dan pilihan bawaan di editor dibuat kosong, sedangkan halaman simulasi tetap memakai teks default saat field soal atau pilihan dibiarkan kosong
- Editor soal simulasi offline diubah menjadi satu kartu soal aktif dengan navigasi sebelumnya dan selanjutnya agar jumlah soal besar tidak membuat banyak `EditText` aktif sekaligus
- Gambar profil contoh berinisial `BA` di halaman simulasi offline dihapus agar tidak muncul saat tampilan diperbesar
- Menu pengaturan simulasi offline digabung menjadi satu baris `Simulasi Ujian` dengan switch Material dan ikon buka halaman editor
- Judul halaman editor simulasi offline diganti menjadi `Simulasi Ujian`
- Switch Material simulasi offline dipaksa tanpa teks ON/OFF internal agar tidak crash saat halaman pengaturan diukur di perangkat
- Switch simulasi offline diganti menjadi komponen custom bergaya Material agar tetap terlihat jelas dan stabil di perangkat
- Login simulasi offline kini memakai animasi toast seperti CBT asli: loading, dismiss, lalu toast sukses `Login Berhasil` dengan animasi bounce Toastify
- Toast login simulasi offline dibatasi hanya satu yang aktif dan klik login dikunci agar animasi tidak muncul dobel

## Fitur Auto (Otomatisasi Ujian)

- Implementasi alur otomatisasi ujian yang dipicu melalui tombol Auto di floating bubble
- Tombol Auto sekarang berfungsi sebagai saklar Play/Pause dengan perubahan ikon dinamis (`play` menjadi `pause` dan sebaliknya)
- Penambahan validasi halaman ujian secara otomatis sebelum memulai proses scraping
- Scraping konten soal kini menyertakan URL gambar secara inline di dalam teks soal untuk menjaga konteks (mendukung folder `wp-content/uploads`)
- Manajemen gambar menggunakan RAM Cache: sistem mendeteksi, mengunduh, dan menyimpan sementara gambar dalam format Base64 di memori sebelum dikirim ke API
- Integrasi Gemini API dengan system prompt khusus untuk mewajibkan respons dalam format JSON array terstruktur
- Eksekusi jawaban otomatis ke pilihan ganda di WebView setelah menerima respons dari Gemini
- Fitur Pause/Cancel yang menghentikan seluruh thread/executor yang berjalan dan membersihkan cache gambar di RAM
- Penambahan Toast progres untuk memberikan informasi langkah yang sedang dijalankan oleh sistem secara real-time

## Fitur JSON Sendiri (Self JSON Mode)

- Toggle **"Jawab dengan JSON Sendiri"** ditambahkan di halaman Pengaturan
- Saat toggle aktif:
  - Tekan Auto → soal + link gambar disalin ke clipboard (tanpa download)
  - Ikon berubah ke **tempel**, tetap display hingga user memencet lagi
  - Tekan lagi tombol tempel → jawaban diterapkan dari clipboard otomatis (satu per satu dengan delay 800ms)
- Saat toggle tidak aktif:
  - Perilaku normal: mengirim soal ke Gemini API untuk dijawab otomatis
  - Ikon tetap **pause** (`ic_auto_pause`)
- System prompt yang ditambahkan pada clipboard:
  ```
  Kamu adalah asisten ujian CBT. Jawablah soal-soal pilihan ganda berikut.
  WAJIB merespons HANYA dalam format JSON array: [{"no": 1, "jawaban": "A"}, ...].
  Jawaban harus dalam format JSON yang valid dan lengkap.
  Jika tidak yakin dengan jawaban, tetap jawab dengan JSON array.
  ```

## Perbaikan Auto Scrape

- Perbaikan selector JavaScript di `runAutoScrape()`:
  - Mengganti `options` (querySelectorAll) menjadi `optionsList` untuk menghindari conflict nama
  - Mengganti `.option` selector menjadi `.inneroption` untuk mengambil huruf opsi
  - Perbaikan ekstraksi teks pilihan menggunakan querySelector('div') untuk mendapatkanteks jawaban
- Struktur HTML soal CBT memiliki pola:
  - `<div id="soal-X">` dengan child `<div class="q">` untuk soal dan `<div class="options-group">` untuk opsi
  - Opsi menggunakan `<span class="inneroption">` untuk huruf (A, B, C, D, E)
  - Teks jawaban ada di div sibling setelah span option

## Perbaikan Apply Answers Sequential

- Jawaban diterapkan **satu per satu** dengan delay **800ms** antar soal
- Toast menampilkan progres: "Menjawab soal 1/40", "Menjawab soal 2/40", dst
- Mode JSON Sendiri: ikon tempel tetap survive saat menu ditutup
- Reset ikon ke `ic_tool_auto` hanya saat semua jawaban sudah diterapkan atau ada error
