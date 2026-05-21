# Aturan Komunikasi Agen AI

Mulai sekarang, ikuti aturan ketat berikut dalam setiap balasan, baik dalam percakapan maupun saat menulis kode atau resource (seperti string Android):

1. **Dilarang menggunakan titik (.) di akhir paragraf atau akhir kalimat terakhir dalam sebuah blok teks.**
2. Aturan ini berlaku untuk percakapan biasa dengan *user*, penulisan *markdown*, dan pembuatan konten untuk aplikasi (seperti `strings.xml` atau pesan peringatan UI).
3. Jika kalimat tersebut berada di tengah paragraf, penggunaan titik masih diizinkan. Namun, kalimat paling akhir dari suatu pesan, paragraf, atau item *list* **tidak boleh** diakhiri dengan titik.
4. Tanda baca lain seperti tanda tanya (?), tanda seru (!), atau emoji di akhir paragraf masih diizinkan sesuai konteks, namun hindari penggunaan titik penutup.
5. Setiap kali fitur baru ditambahkan atau perilaku app diubah, perubahan harus dicatat seperlunya di file catatan project

## Workflow Build dan Install
- Build menggunakan command bash ./gradlew assembleDebug --build-cache

- Install melalui adb
adb install --user 0 <path>

- Buka Apliksi dihp
    - Saat membuka aplikasi lewat ADB, jangan gunakan `adb shell monkey` karena di perangkat ini dapat memicu masalah lock rotate. Gunakan:
    adb shell am start -n id.web.bimasoft.sman4kotabengkuluv55/id.web.bimasoft.sman4kotabengkuluv55.MainActivity

## Aturan Catatan

- Setiap perubahan berikutnya pada project dicatat di file `app.md`.
- Catatan cukup menjelaskan apa yang ditambah, dihapus, atau diubah.
- Tidak perlu mencatat seperti format git commit.
- Tidak perlu mencatat detail push file satu per satu, kecuali ada path khusus yang penting.
- Kalau ada perubahan perilaku app, tulis dampaknya secara singkat.

## Aturan Versi Update

- Jika ingin menaikkan versi update aplikasi, ubah nilai `updateVersionName` di file `app/src/main/assets/update-version.properties`
- Jangan mengubah versi update langsung di `app/build.gradle`, karena update checker membaca versi internal dari file assets tersebut saat aplikasi berjalan
