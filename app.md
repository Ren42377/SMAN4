# Catatan Project App

File ini dipakai untuk mencatat fitur, perilaku, dan struktur penting yang sudah ditambah atau diubah di project. Ini bukan changelog git; isinya cukup ringkasan praktis supaya mudah ingat kondisi app saat ini.

## Aturan Build & Sinkronisasi

- Build menggunakan command ./gradlew assembleDebug --build-cache

## Aturan Catatan

- Setiap perubahan berikutnya pada project dicatat di file `app.md`.
- Catatan cukup menjelaskan apa yang ditambah, dihapus, atau diubah.
- Tidak perlu mencatat seperti format git commit.
- Tidak perlu mencatat detail push file satu per satu, kecuali ada path khusus yang penting.
- Kalau ada perubahan perilaku app, tulis dampaknya secara singkat.

## Struktur Project Saat Ini

- Project sudah direkonstruksi menjadi Android app bersih dari hasil decompile APK.
- Source app utama ada di:
  - `app/src/main/java/com/innerhold/app/MainActivity.java`
  - `app/src/main/java/com/innerhold/app/WebViewActivity.java`
  - `app/src/main/java/com/innerhold/app/JSBridge.java`
- Package/app id saat ini:
  - `namespace`: `com.innerhold.app`
  - `applicationId`: `com.innerhold.app`
  - Java package: `com.innerhold.app`
- Package lama `id.web.bimasoft.sman4kotabengkuluv55` sudah diganti agar app bisa dipasang sebagai clone/varian terpisah.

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

### Cara Kerja

1. User memasukkan license key format `XXXX-XXXX-XXXX-XXXX`.
2. App mengirim license key + Android ID ke Supabase RPC function `verify_license`.
3. Server mengecek:
   - Key valid & aktif → jika belum ada device terdaftar, daftarkan. Jika sudah, cocokkan.
   - Key invalid / device tidak cocok → tolak.
4. Hasil disimpan di cache lokal terenkripsi (AES).

### Anti-Reverse Engineering

- **XOR String Obfuscation**: URL Supabase dan API key disimpan sebagai array int yang di-XOR, direkonstruksi runtime.
- **AES Encrypted Cache**: Status lisensi lokal dienkripsi AES-128 dengan kunci turunan dari Android ID + salt.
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
com.innerhold.app.ACTION_GET_WEBVIEW_TEXT
com.innerhold.app.ACTION_WEBVIEW_TEXT_RESULT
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
com.innerhold.app.ACTION_RUN_AUTO_LOGIN
```

- `WebViewActivity` menerima broadcast tersebut, mengambil data login lokal dari `AppSettings`, lalu menjalankan JavaScript autofill via `evaluateJavascript`.
- Script Auto memakai strategi hybrid:
  - Selector umum seperti `#username`, `#user`, `#nis`, `input[name=username]`, `input[name=user]`, `input[name=nis]`, dan `input[type=password]`.
  - Fallback detector berdasarkan `type`, `name`, `id`, `placeholder`, dan `aria-label`.
- Setelah field ditemukan, script mengisi username/password, men-trigger event `input`, `change`, dan `keyup`, lalu mencari tombol login/masuk/submit untuk diklik.
- Result Auto dikirim balik lewat broadcast:

```text
com.innerhold.app.ACTION_AUTO_LOGIN_RESULT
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
