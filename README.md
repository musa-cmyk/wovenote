# Wovenote

Aplikasi Android untuk mencatat momen keluarga dan catatan sehari-hari dalam hitungan detik, lalu merapikannya saat senggang.

**Status:** tahap awal, belum siap dipakai sehari-hari. Belum ada cadangan ke Google Drive.

## Privasi

- Aplikasi terpasang dalam keadaan kosong. Kode dan APK tidak memuat API key atau data siapa pun.
- Tahap ini tidak meminta izin internet; isi catatan tersimpan di HP.

## Build

APK dibuat oleh GitHub Actions. Untuk membuat sendiri: `cd android && ./gradlew :app:testDebugUnitTest :app:assembleRelease` (Java 17 dan Android SDK 35).

Secret repo untuk rilis: `WOVENOTE_KEYSTORE_B64` (PKCS12, alias `wovenote`, dikodekan base64) dan `WOVENOTE_KEY_PASS`.

## Lisensi

GPL-3.0-or-later dengan ketentuan tambahan pasal 7(b). Lihat [LICENSE](LICENSE) dan [NOTICE](NOTICE).

Dibuat oleh musa-cmyk · Ruang Digital
