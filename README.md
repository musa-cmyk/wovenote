# Wovenote

Aplikasi Android untuk mencatat momen keluarga dan catatan sehari-hari dalam hitungan detik, lalu merapikannya saat senggang.

**Status:** versi uji Tahap 1. Bisa mencatat teks, foto, dan suara; merapikan menjadi Cerita, Catatan, atau Ceklis; label, pencarian, widget, Sampah, dan kunci aplikasi. Cadangan ditulis ke berkas pilihan pengguna, misalnya di Google Drive. Daftar uji: [docs/uji-tahap-1.md](docs/uji-tahap-1.md).

## Privasi

- Aplikasi terpasang dalam keadaan kosong. Kode dan APK tidak memuat API key atau data siapa pun.
- Wovenote tidak meminta izin internet; isi catatan tersimpan di HP. Mengubah suara menjadi teks memakai layanan suara bawaan HP, yang bisa mengirim rekaman ke penyedianya (biasanya Google). Aplikasi meminta izin dulu sebelum itu terjadi.

## Build

APK dibuat oleh GitHub Actions. Untuk membuat sendiri: `cd android && ./gradlew :app:testDebugUnitTest :app:assembleRelease` (Java 17 dan Android SDK 35).

Secret repo untuk rilis: `WOVENOTE_KEYSTORE_B64` (PKCS12, alias `wovenote`, dikodekan base64) dan `WOVENOTE_KEY_PASS`.

## Lisensi

GPL-3.0-or-later dengan ketentuan tambahan pasal 7(b). Lihat [LICENSE](LICENSE) dan [NOTICE](NOTICE).

Dibuat oleh musa-cmyk · Ruang Digital
