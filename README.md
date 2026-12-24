<p align="center"><img src="docs/gambar/banner.webp" width="100%" alt="Wovenote: catat momen keluarga dalam hitungan detik, rapikan saat senggang"></p>

<p align="center">
  <a href="https://github.com/musa-cmyk/wovenote/releases"><img src="docs/gambar/tombol-android.webp" height="62" alt="Unduh untuk Android"></a>
</p>

# Wovenote

Aplikasi Android untuk mencatat momen keluarga dan catatan sehari-hari lewat ketikan, foto, atau suara. Tidak perlu memilih judul atau folder dulu; merapikannya bisa nanti, saat senggang. Gratis, tanpa iklan, dan open source.

Dibuat oleh **musa-cmyk · Ruang Digital** · [Dukung pengembangan](https://saweria.co/pixeldev) · [Lisensi GPL-3.0-or-later + NOTICE](#lisensi)

## Cara pakai

<picture>
  <source media="(max-width: 600px)" srcset="docs/gambar/cara-pakai-hp.webp">
  <img src="docs/gambar/cara-pakai.webp" width="100%" alt="Empat langkah: mencatat tulisan dan foto, memilih jenisnya, membaca ceritanya, lalu mengirimnya sebagai kartu gambar">
</picture>

1. **Catat.** Ketuk Catat dan tulis beberapa kata, atau bagikan foto dari Galeri ke Wovenote. Tersimpan sendiri.
2. **Rapikan.** Saat senggang, buka Belum dirapikan dan pilih Cerita, Catatan, atau Ceklis.
3. **Baca lagi.** Foto, tulisan, dan tanggalnya tersimpan jadi satu.
4. **Kirim.** Jadikan kartu gambar, lalu kirim ke keluarga lewat aplikasi yang biasa dipakai.

## Tampilan

<picture>
  <source media="(max-width: 600px)" srcset="docs/gambar/tampilan-hp.webp">
  <img src="docs/gambar/tampilan.webp" width="100%" alt="Beranda, rangkuman bulanan, daftar catatan, dan tema gelap">
</picture>

### Buku PDF

<img src="docs/gambar/buku.webp" width="100%" alt="Sampul dan tiga halaman buku PDF yang dibuat Wovenote">

Cerita bisa disusun menjadi buku ukuran A5, lengkap dengan foto sampul, halaman persembahan, dan pembatas bulan.

<sub>Layar dan halaman buku diambil dari aplikasinya langsung. Cerita dan gambarnya contoh buatan sendiri.</sub>

## Fitur

| | Keterangan |
|---|---|
| Catat cepat | Ketikan, foto, dan suara. Ada widget untuk layar depan HP |
| Terima dari aplikasi lain | Tulisan dan foto dari menu Bagikan, paling banyak 20 foto sekali kirim |
| Bantu aku ingat | Pertanyaan ringan saat bingung mau menulis apa |
| Rapikan tulisan | Memperbaiki ejaan, menghaluskan kalimat, atau menjadikannya cerita dengan AI. Tulisan asli tetap tersimpan. Perlu key Gemini milik sendiri, atau lewat aplikasi AI lain tanpa key |
| Kenangan | Cerita dari tanggal yang sama setahun lalu |
| Rangkuman bulanan | Foto dan cerita sebulan dalam satu halaman |
| Kartu gambar | Tiga gaya, tanpa watermark |
| Buku PDF | Ukuran A5, siap dibaca atau dicetak |
| Label dan pencarian | Mencari di judul, tulisan, ceklis, dan label |
| Pengingat harian | Mati secara bawaan, paling banyak sekali sehari |
| Kunci aplikasi | Sidik jari atau kunci layar HP |
| Cadangan | Ditulis ke tempat pilihan sendiri, misalnya Google Drive, dan bisa dipulihkan di HP baru |
| Sampah | Catatan yang dihapus bisa dikembalikan selama 30 hari |

## Memasang di HP

Perlu Android 8 atau yang lebih baru.

1. Ketuk **Unduh untuk Android** di atas. Di halaman rilis, pilih versi dengan nomor `uji` terbesar, lalu unduh berkas `Wovenote-uji-….apk`.
2. Buka berkasnya, lalu izinkan pemasangan dari sumber ini kalau diminta.
3. Buka **Pengaturan** di Wovenote dan atur cadangan sebelum menyimpan kenangan penting.

Versi baru dipasang langsung di atas versi lama, jadi catatan tidak hilang. Jangan menghapus aplikasinya dulu.

> Wovenote masih versi uji. Sebagian fitur baru lulus uji otomatis dan belum lama dipakai di HP sungguhan. Kalau ada yang aneh, laporkan di [Issues](https://github.com/musa-cmyk/wovenote/issues).

## Privasi

- Aplikasi terpasang dalam keadaan kosong, dan isi catatan tersimpan di HP.
- Berkas cadangan **tidak berkata sandi**. Siapa pun yang bisa membuka tempat penyimpanannya bisa membaca isinya.
- Tulisan baru dikirim ke AI kalau pengguna mengetuk Rapikan. Foto, suara, dan catatan lain tidak ikut dikirim.

<details>
<summary><b>Penjelasan privasi lengkap</b></summary>

- Kode dan APK tidak memuat API key atau data siapa pun.
- Wovenote memakai internet untuk dua hal: membaca info dan versi baru dari GitHub (paling sering tiap 6 jam, tanpa mengirim data apa pun tentang pengguna), dan mengirim tulisan yang sedang dibuka ke Google Gemini saat pengguna mengetuk Rapikan, memakai key milik pengguna.
- Key Gemini disimpan terenkripsi (Android Keystore) dan tidak ikut cadangan. Dengan key gratis, Google dapat memakai isinya dan peninjau manusia dapat membacanya.
- Mengubah suara menjadi teks memakai layanan suara bawaan HP, yang bisa mengirim rekaman ke penyedianya (biasanya Google). Aplikasi meminta izin dulu.
- Kartu gambar dibuat di HP dan hanya dikirim ke aplikasi yang dipilih pengguna. Salinan sementaranya dibuang setelah sehari, saat kartu berikutnya dikirim.
- Berkas cadangan ditulis ke tempat pilihan pengguna.

</details>

## Dukung Proyek Ini

Wovenote gratis, tanpa iklan, dan open source. Kalau terbantu, dukung pengembangannya lewat **[Saweria](https://saweria.co/pixeldev)**. Semua fitur tetap gratis.

<img src="android/app/src/main/res/drawable-nodpi/qr_dukung.png" width="180" alt="QR tautan ke Saweria">

## Untuk pengembang

<details>
<summary><b>Build sendiri</b></summary>

APK dibuat oleh GitHub Actions. Untuk membuat sendiri: `cd android && ./gradlew :app:testDebugUnitTest :app:assembleRelease` (Java 17 dan Android SDK 35).

Secret repo untuk rilis: `WOVENOTE_KEYSTORE_B64` (PKCS12, alias `wovenote`, dikodekan base64) dan `WOVENOTE_KEY_PASS`.

Setiap perubahan aplikasi di `main` menerbitkan versi uji baru. Perubahan yang hanya menyentuh README, `docs/`, `.github/`, dan berkas uji di `android/uji` atau `androidTest` tidak menerbitkan apa pun.

Daftar uji di HP: [Tahap 1](docs/uji-tahap-1.md), [Tahap 2](docs/uji-tahap-2.md), [Tahap 3](docs/uji-tahap-3.md), [Tahap 4](docs/uji-tahap-4.md), [v1.1](docs/uji-v1.1.md).

</details>

<details>
<summary><b>Menulis pengumuman</b></summary>

Ubah `meta/info.json` di `main`. Tiap pengumuman butuh `id` unik; `type` boleh `info`, `update`, atau `penting` (muncul sekali sebagai dialog). `minVersion`/`maxVersion` membatasi versi yang menerimanya.

</details>

<details>
<summary><b>Memperbarui gambar di README</b></summary>

Lakukan setiap kali tampilan aplikasi berubah.

1. Jalankan workflow **Potret layar untuk README** di tab Actions, lalu unduh hasilnya (`potret`). Isi layarnya diatur di `IsiContoh.kt` dan `android/uji/potret.py`.
2. Rangkai dengan `python3 docs/gambar/susun.py <folder-hasil>`. Perlu Playwright, Pillow, serta huruf Inter dan Noto Serif.

Ilustrasi contohnya digambar oleh `android/uji/ilustrasi.py`.

</details>

## Lisensi

Wovenote berlisensi **GNU GPL-3.0-or-later** ([LICENSE](LICENSE)) dengan **ketentuan tambahan pasal 7(b)** di [NOTICE](NOTICE): setiap salinan atau karya turunan wajib tetap menampilkan atribusi **"Dibuat oleh musa-cmyk · Ruang Digital"** dan tautan ke repositori ini di layar Tentang.

<details>
<summary><b>Komponen pihak ketiga</b></summary>

| Komponen | Lisensi |
|---|---|
| Kotlin, Kotlin Coroutines | Apache-2.0 |
| Jetpack Compose dan AndroidX (Activity, Biometric, Core, Fragment, Lifecycle, Room, WorkManager) | Apache-2.0 |
| Coil, beserta OkHttp dan Okio | Apache-2.0 |
| Material Icons | Apache-2.0 |

</details>
