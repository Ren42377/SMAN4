# Aturan Komunikasi Agen AI

Mulai sekarang, ikuti aturan ketat berikut dalam setiap balasan, baik dalam percakapan maupun saat menulis kode atau resource (seperti string Android):

1. **Dilarang menggunakan titik (.) di akhir paragraf atau akhir kalimat terakhir dalam sebuah blok teks.**
2. Aturan ini berlaku untuk percakapan biasa dengan *user*, penulisan *markdown*, dan pembuatan konten untuk aplikasi (seperti `strings.xml` atau pesan peringatan UI).
3. Jika kalimat tersebut berada di tengah paragraf, penggunaan titik masih diizinkan. Namun, kalimat paling akhir dari suatu pesan, paragraf, atau item *list* **tidak boleh** diakhiri dengan titik.
4. Tanda baca lain seperti tanda tanya (?), tanda seru (!), atau emoji di akhir paragraf masih diizinkan sesuai konteks, namun hindari penggunaan titik penutup.
5. Setiap kali fitur baru ditambahkan atau perilaku app diubah, perubahan harus dicatat seperlunya lalu dibuat commit git dengan nama commit yang sesuai

## Workflow Build dan Install

- Build menggunakan command bash ./gradlew assembleDebug --build-cache

- Hapus aplikasi sebelumnya terlebih dahulu

- Install melalui adb 
adb install /storage/emulated/0/AndroidIDEProjects/SMAN4/app/build/outputs/apk/debug/app-debug.apk

- Buka aplikasi nya dan testing sendiri menggunakan adb untuk membaca ui (jangan screenshot tapi pakai uiautomator dump) , tes fitur, cek error, dan klik

## Aturan Testing ADB

- Saat mengetes aplikasi lewat ADB, beri update singkat sebelum klik, input, dump UI, atau aksi yang terlihat di HP user
- Saat mengetes aplikasi, kirim notifikasi Termux API untuk memberi tahu user aksi yang sedang dilakukan, terutama sebelum membuka app, klik, input, dump UI, install, build, atau menunggu loading
- Gunakan `termux-notification` untuk notifikasi testing jika tersedia; isi title singkat dan content yang menjelaskan aksi saat itu
- Jangan melakukan `uiautomator dump` berulang di halaman yang sama; dump hanya saat pindah halaman, setelah klik penting, atau saat butuh bukti kondisi UI
- Jika masih berada di halaman yang sama, gunakan cek ringan seperti activity/log singkat dan jelaskan bahwa layar tidak sedang dibekukan
- Sebelum menjalankan test di satu halaman, buat alur klik/input yang ingin dilakukan, lalu eksekusi alur itu sepadat mungkin dalam satu rangkaian command jika aman
- Setelah alur dieksekusi, cek hasil akhirnya saja dengan dump UI, current activity, log singkat, atau data aplikasi yang relevan
- Hindari command yang menunggu terlalu lama; jika perlu menunggu loading, sebutkan durasi tunggu dan batasi waktunya
- Setelah mengubah setting perangkat sementara untuk testing, seperti skala animasi, kembalikan ke nilai awal sebelum selesai
- Setelah pengecekan aplikasi selesai, keluarkan aplikasi dari layar atau hentikan app lewat ADB jika aman, lalu kirim notifikasi Termux API bahwa pengecekan sudah selesai

## Aturan Catatan

- Setiap perubahan berikutnya pada project dicatat di file `app.md`.
- Catatan cukup menjelaskan apa yang ditambah, dihapus, atau diubah.
- Tidak perlu mencatat seperti format git commit.
- Tidak perlu mencatat detail push file satu per satu, kecuali ada path khusus yang penting.
- Kalau ada perubahan perilaku app, tulis dampaknya secara singkat.
