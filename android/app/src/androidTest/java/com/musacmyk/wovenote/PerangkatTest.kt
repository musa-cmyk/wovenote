package com.musacmyk.wovenote

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.musacmyk.wovenote.ai.KunciAi
import com.musacmyk.wovenote.buku.OpsiBuku
import com.musacmyk.wovenote.buku.tulisBuku
import com.musacmyk.wovenote.data.Butir
import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Media
import com.musacmyk.wovenote.kartu.Gaya
import com.musacmyk.wovenote.kartu.buatKartu
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** Bagian yang hanya bisa dibuktikan di Android asli: PDF, Android Keystore, dan alur layar. Isinya contoh, bukan data orang. */
@RunWith(AndroidJUnit4::class)
class PerangkatTest {
    @get:Rule val layar = createAndroidComposeRule<MainActivity>()
    private val instrumen = InstrumentationRegistry.getInstrumentation()
    private val app get() = instrumen.targetContext.applicationContext as WovenoteApp

    private fun potret(nama: String) {
        layar.waitForIdle()
        Thread.sleep(700)
        ParcelFileDescriptor.AutoCloseInputStream(instrumen.uiAutomation.executeShellCommand("screencap -p /sdcard/Download/wn-$nama.png")).use { it.readBytes() }
    }

    private fun berkasUnduhan(nama: String, mime: String) = app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply { put(MediaStore.MediaColumns.DISPLAY_NAME, nama); put(MediaStore.MediaColumns.MIME_TYPE, mime) })!!

    private fun tunggu(teks: String) = layar.waitUntil(10_000) { layar.onAllNodesWithText(teks, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun kunci_ai_tersimpan_terenkripsi() {
        val k = KunciAi(app)
        assertTrue(k.simpan(" rahasia-uji "))
        assertEquals("rahasia-uji", KunciAi(app).ambil())
        assertFalse(File(app.dataDir, "shared_prefs/ai.xml").takeIf { it.exists() }?.readText().orEmpty().contains("rahasia-uji"))
        k.hapus()
        assertNull(k.ambil())
    }

    @Test fun alur_utama_dan_buku() {
        val hariIni = LocalDate.now()
        val nama = "22222222-2222-2222-2222-222222222222.jpg"
        val b = Bitmap.createBitmap(1600, 1000, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(196, 160, 110)) }
        app.media.berkas(nama).outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        val cerita = "Sore tadi hujan turun dan kami berteduh di sebuah warung. Sandalku putus, dan istriku tertawa karenanya."
        runBlocking {
            fun isi(id: String, t: LocalDate, teks: String, judul: String = "", jenis: Jenis = Jenis.CERITA, rapi: String? = null) = Isi(id, jenis, t.toEpochDay(), judul, teks, rapi, 1, 1)
            app.repo.simpan(isi("u1", hariIni.minusYears(1), "td sore ujan, neduh di warung, istri ketawa gara2 sandalku putus", "Hujan dan sandal putus", rapi = cerita))
            app.repo.tambahMedia(Media("um", "u1", "foto", nama, 0, 1))
            app.repo.simpan(isi("u2", hariIni.minusDays(3), "Makan malam di teras. Lampunya mati, jadi kami pakai lilin dan malah betah sampai malam."))
            app.repo.simpan(isi("u3", hariIni, (cerita + " ").repeat(40), "Cerita panjang"))
            listOf(Color.rgb(70, 110, 90), Color.rgb(150, 80, 60), Color.rgb(60, 80, 130), Color.rgb(200, 180, 90), Color.rgb(120, 90, 140)).forEachIndexed { n, warna ->
                val f = "33333333-3333-3333-3333-33333333333$n.jpg"
                app.media.berkas(f).outputStream().use { Bitmap.createBitmap(if (n % 2 == 0) 900 else 1600, 1200, Bitmap.Config.ARGB_8888).apply { eraseColor(warna) }.compress(Bitmap.CompressFormat.JPEG, 80, it) }
                app.repo.tambahMedia(Media("f$n", if (n < 3) "u2" else "u3", "foto", f, n, 1))
            }
            app.repo.simpan(isi("u4", hariIni, "", "Belanja", Jenis.CEKLIS))
            app.repo.aturButir("u4", listOf(Butir("b1", "u4", "susu", true, 0), Butir("b2", "u4", "telur", false, 1)))
            app.repo.simpan(isi("u5", hariIni, "telepon ibu nanti malam", jenis = Jenis.BARU))
        }
        tunggu("setahun lalu"); layar.waitForIdle()
        layar.onNodeWithText("Belum dirapikan", substring = true).assertIsDisplayed(); potret("1-beranda")
        layar.onAllNodesWithText("Hujan dan sandal putus").onFirst().performClick(); tunggu("Lihat tulisan asli"); potret("2-detail")
        layar.onNodeWithText("Kirim sebagai kartu").performScrollTo().performClick(); layar.waitUntil(10_000) { layar.onAllNodesWithContentDescription("Pratinjau kartu").fetchSemanticsNodes().isNotEmpty() }; potret("8-kartu")
        layar.onNodeWithContentDescription("Kembali").performClick(); tunggu("Lihat tulisan asli")
        layar.onNodeWithContentDescription("Kembali").performClick(); tunggu("Belum dirapikan")
        layar.onAllNodesWithText("Rangkuman").onFirst().performScrollTo().performClick(); tunggu("5 foto"); potret("9-rangkuman")
        layar.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Jadikan buku bulan ini")); potret("9b-rangkuman")
        layar.onNodeWithContentDescription("Kembali").performClick(); tunggu("Belum dirapikan")
        layar.onNodeWithText("Catat").performClick(); tunggu("Bantu aku ingat")
        layar.onAllNodes(hasSetTextAction()).onFirst().performTextInput("jalan pagi ke sawah"); potret("3-catat")
        layar.onNodeWithText("Bantu aku ingat").performClick(); tunggu("1 dari 3"); potret("4-pertanyaan")
        layar.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("makan pecel")
        layar.onNodeWithText("Lanjut").performClick(); tunggu("2 dari 3")
        layar.onNodeWithText("Lewati").performClick(); layar.onNodeWithText("Lewati").performClick()
        layar.onNodeWithText("Selesai").performClick(); tunggu("Belum dirapikan: 2")
        assertEquals("jalan pagi ke sawah\nmakan pecel", runBlocking { app.repo.isiCadangan() }.isi.single { it.id !in setOf("u1", "u2", "u3", "u4", "u5") }.teks)
        layar.onNodeWithText("Belum dirapikan", substring = true).performClick(); tunggu("Lewati dulu"); potret("5-rapikan")
        layar.onNodeWithContentDescription("Kembali").performClick(); tunggu("Belum dirapikan")
        layar.onNodeWithContentDescription("Pengaturan").performClick(); tunggu("Pengingat harian"); potret("6-pengaturan")
        layar.onNodeWithText("Buku PDF").performScrollTo().performClick(); tunggu("cerita akan masuk buku"); potret("7-buku")

        val uri = berkasUnduhan("wn-buku.pdf", "application/pdf")
        val semua = runBlocking { listOf("u1", "u2", "u3").map { app.repo.ambil(it)!! } }.sortedBy { it.isi.tanggal }
        val halaman = app.contentResolver.openOutputStream(uri)!!.use { tulisBuku(semua, "Cerita Keluarga", "2025 sampai 2026", app.media.folder, it, OpsiBuku(nama, "Untuk istri dan anak-anakku,\nyang membuat hari biasa jadi cerita.")) }
        app.contentResolver.openFileDescriptor(uri, "r")!!.use { PdfRenderer(it).use { r -> assertEquals(halaman, r.pageCount) } }
        assertTrue("halaman: $halaman", halaman in 9..15)

        Gaya.entries.forEach { g ->
            val teks = if (g == Gaya.MALAM) (cerita + " ").repeat(20) else cerita
            val gambar = buatKartu(if (g == Gaya.SEJUK) "" else "Hujan dan sandal putus", teks, "Senin, 22 Desember 2025", if (g == Gaya.SEJUK) null else b, g).gambar
            app.contentResolver.openOutputStream(berkasUnduhan("wn-kartu-${g.name.lowercase()}.png", "image/png"))!!.use { gambar.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }

        // Kiriman dari aplikasi lain: foto dan keterangan tersimpan, lalu layar menutup sendiri.
        val foto = berkasUnduhan("kiriman.jpg", "image/jpeg")
        app.contentResolver.openOutputStream(foto)!!.use { b.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        val niatAwal = layar.activity.intent
        app.startActivity(Intent(Intent.ACTION_SEND).setClass(app, MainActivity::class.java).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, foto).putExtra(Intent.EXTRA_TEXT, "kiriman dari galeri").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        tunggu("kiriman dari galeri"); tunggu("Tersimpan di HP"); potret("10-kiriman")
        val masuk = runBlocking { app.repo.isiCadangan() }.let { c -> c.isi.single { it.teks == "kiriman dari galeri" }.let { i -> c.media.single { it.isiId == i.id } } }
        assertTrue(app.media.berkas(masuk.berkas).length() > 0)
        val kegiatan = layar.activity
        // Alat uji mengenali layar dari intent pertamanya; tanpa ini penutupannya tidak terlacak.
        kegiatan.intent = niatAwal
        layar.onNodeWithText("Selesai").performClick()
        repeat(50) { if (!kegiatan.isFinishing) Thread.sleep(100) }
        assertTrue(kegiatan.isFinishing)
        val mulai = System.currentTimeMillis()
        while (!kegiatan.isDestroyed && System.currentTimeMillis() - mulai < 30_000) Thread.sleep(200)
        assertTrue("layar kiriman benar-benar tertutup", kegiatan.isDestroyed)
    }
}
