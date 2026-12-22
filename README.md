# Wovenote

Aplikasi Android untuk mencatat momen keluarga dan catatan sehari-hari dalam hitungan detik, lalu merapikannya saat senggang.

**Status:** versi uji Tahap 3. Bisa mencatat teks, foto, dan suara; merapikan menjadi Cerita, Catatan, atau Ceklis; label, pencarian, widget, Sampah, kunci aplikasi, dan perapian tulisan dengan AI. Cadangan ditulis ke berkas pilihan pengguna, misalnya di Google Drive. Daftar uji: [docs/uji-tahap-1.md](docs/uji-tahap-1.md).

## Privasi

- Aplikasi terpasang dalam keadaan kosong. Kode dan APK tidak memuat API key atau data siapa pun.
- Isi catatan tersimpan di HP. Wovenote sendiri hanya memakai internet untuk satu hal: mengirim tulisan yang sedang dibuka ke Google Gemini saat pengguna mengetuk Rapikan, memakai key milik pengguna. Foto, suara, dan catatan lain tidak dikirim.
- Key Gemini disimpan terenkripsi (Android Keystore) dan tidak ikut cadangan. Dengan key gratis, Google dapat memakai isinya dan peninjau manusia dapat membacanya.
- Mengubah suara menjadi teks memakai layanan suara bawaan HP, yang bisa mengirim rekaman ke penyedianya (biasanya Google). Aplikasi meminta izin dulu.
- Berkas cadangan ditulis ke tempat pilihan pengguna dan tidak berkata sandi.

## Build

APK dibuat oleh GitHub Actions. Untuk membuat sendiri: `cd android && ./gradlew :app:testDebugUnitTest :app:assembleRelease` (Java 17 dan Android SDK 35).

Secret repo untuk rilis: `WOVENOTE_KEYSTORE_B64` (PKCS12, alias `wovenote`, dikodekan base64) dan `WOVENOTE_KEY_PASS`.

## Lisensi

GPL-3.0-or-later dengan ketentuan tambahan pasal 7(b). Lihat [LICENSE](LICENSE) dan [NOTICE](NOTICE).

Dibuat oleh musa-cmyk · Ruang Digital
