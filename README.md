# Wovenote

Aplikasi Android untuk mencatat momen keluarga dan catatan sehari-hari dalam hitungan detik, lalu merapikannya saat senggang.

**Status:** versi uji v1.1. Bisa mencatat teks, foto, dan suara; merapikan menjadi Cerita, Catatan, atau Ceklis; label, pencarian, widget, Sampah, kunci aplikasi, perapian tulisan dengan AI, pertanyaan pemancing, kenangan setahun lalu, pengingat, rangkuman bulanan, buku PDF, menerima tulisan dan foto dari menu Bagikan, serta mengirim cerita sebagai kartu gambar. Cadangan ditulis ke berkas pilihan pengguna, misalnya di Google Drive. Daftar uji: [docs/uji-tahap-1.md](docs/uji-tahap-1.md).

## Privasi

- Aplikasi terpasang dalam keadaan kosong. Kode dan APK tidak memuat API key atau data siapa pun.
- Isi catatan tersimpan di HP. Wovenote memakai internet untuk dua hal: membaca info dan versi baru dari GitHub (paling sering tiap 6 jam, tanpa mengirim data apa pun tentang pengguna), dan mengirim tulisan yang sedang dibuka ke Google Gemini saat pengguna mengetuk Rapikan, memakai key milik pengguna. Foto, suara, dan catatan lain tidak dikirim.
- Key Gemini disimpan terenkripsi (Android Keystore) dan tidak ikut cadangan. Dengan key gratis, Google dapat memakai isinya dan peninjau manusia dapat membacanya.
- Mengubah suara menjadi teks memakai layanan suara bawaan HP, yang bisa mengirim rekaman ke penyedianya (biasanya Google). Aplikasi meminta izin dulu.
- Kartu gambar dibuat di HP dan hanya dikirim ke aplikasi yang dipilih pengguna. Salinan sementaranya dibuang setelah sehari, saat kartu berikutnya dikirim.
- Berkas cadangan ditulis ke tempat pilihan pengguna dan tidak berkata sandi.

## Build

APK dibuat oleh GitHub Actions. Untuk membuat sendiri: `cd android && ./gradlew :app:testDebugUnitTest :app:assembleRelease` (Java 17 dan Android SDK 35).

Secret repo untuk rilis: `WOVENOTE_KEYSTORE_B64` (PKCS12, alias `wovenote`, dikodekan base64) dan `WOVENOTE_KEY_PASS`.

## Menulis pengumuman

Ubah `meta/info.json` di `main`. Tiap pengumuman butuh `id` unik; `type` boleh `info`, `update`, atau `penting` (muncul sekali sebagai dialog). `minVersion`/`maxVersion` membatasi versi yang menerimanya.

## Dukung Proyek Ini

Wovenote gratis, tanpa iklan, dan open source. Kalau terbantu, dukung pengembangannya lewat [Saweria](https://saweria.co/pixeldev). Semua fitur tetap gratis.

## Lisensi

GPL-3.0-or-later dengan ketentuan tambahan pasal 7(b). Lihat [LICENSE](LICENSE) dan [NOTICE](NOTICE).

Dibuat oleh musa-cmyk · Ruang Digital
