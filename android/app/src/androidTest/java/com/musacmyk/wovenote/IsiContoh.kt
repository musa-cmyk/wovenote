package com.musacmyk.wovenote

import android.content.ContentValues
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.musacmyk.wovenote.buku.OpsiBuku
import com.musacmyk.wovenote.buku.tulisBuku
import com.musacmyk.wovenote.data.Butir
import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Media
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/** Mengisi aplikasi dengan cerita karangan untuk gambar README. Hanya jalan lewat android/uji/potret.py, bukan bagian dari uji biasa. */
@RunWith(AndroidJUnit4::class)
class IsiContoh {
    private val instrumen = InstrumentationRegistry.getInstrumentation()
    private val app = instrumen.targetContext.applicationContext as WovenoteApp

    private fun unduhan(nama: String, mime: String) = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, nama); put(MediaStore.MediaColumns.MIME_TYPE, mime) })!!

    private fun gambar(nama: String) = instrumen.context.assets.open("contoh/$nama.jpg")

    @Test fun isi() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("potret") == "ya")
        val hariIni = LocalDate.now()
        var n = 0
        suspend fun tulis(id: String, hari: LocalDate, judul: String, teks: String, vararg foto: String, jenis: Jenis = Jenis.CERITA) {
            app.repo.simpan(Isi(id, jenis, hari.toEpochDay(), judul, teks, null, 1L + n, 1L + n))
            foto.forEachIndexed { k, f ->
                val berkas = "00000000-0000-0000-0000-%012d.jpg".format(++n)
                gambar(f).use { a -> app.media.berkas(berkas).outputStream().use { a.copyTo(it) } }
                app.repo.tambahMedia(Media("m$n", id, "foto", berkas, k, 1L + n))
            }
        }
        tulis("c1", hariIni.minusYears(1), "Hujan dan sandal putus", "Sore tadi hujan turun dan kami berteduh di sebuah warung. Sandalku putus, dan istriku tertawa sampai hujannya reda.", "hujan")
        tulis("c2", hariIni.minusDays(5), "Pagi di pinggir sawah", "Jalan pagi bertiga sampai ke pinggir sawah. Si kecil menghitung capung, lalu lupa hitungannya di angka tujuh.", "sawah", "sarapan")
        tulis("c3", hariIni.minusDays(9), "Makan malam pakai lilin", "Lampu mati waktu mau makan. Kami pindah ke teras, menyalakan tiga lilin, dan malah betah sampai malam.", "lilin")
        tulis("c4", hariIni.minusDays(14), "Layang-layang pertama", "Percobaan keempat baru berhasil terbang. Benangnya habis, tetapi dia tidak mau pulang.", "layang")
        tulis("k1", hariIni.minusDays(1), "Ide liburan", "Naik kereta pagi, menginap semalam, pulang sebelum sore.", jenis = Jenis.CATATAN)
        tulis("k2", hariIni, "Belanja akhir pekan", "", jenis = Jenis.CEKLIS)
        app.repo.aturButir("k2", listOf("Beras" to true, "Telur" to true, "Kopi" to false, "Benang layang-layang" to false).mapIndexed { k, (t, s) -> Butir("b$k", "k2", t, s, k) })

        app.contentResolver.openOutputStream(unduhan("wn-pelangi.jpg", "image/jpeg"))!!.use { o -> gambar("pelangi").use { it.copyTo(o) } }
        val semua = listOf("c1", "c4", "c3", "c2").map { app.repo.ambil(it)!! }
        val sampul = semua.last().media.first { it.jenis == "foto" }.berkas
        app.contentResolver.openOutputStream(unduhan("wn-buku.pdf", "application/pdf"))!!.use {
            tulisBuku(semua, "Cerita Keluarga", "${hariIni.year - 1} sampai ${hariIni.year}", app.media.folder, it, OpsiBuku(sampul, "Untuk yang selalu ada\ndi setiap cerita."))
        }
        Unit
    }
}
