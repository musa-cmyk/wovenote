package com.musacmyk.wovenote.buku

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Media
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BukuTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun isi(id: String, tanggal: String, teks: String, judul: String = "", cerita: String? = null, jenis: Jenis = Jenis.CERITA, media: List<Media> = emptyList()) =
        IsiLengkap(Isi(id, jenis, LocalDate.parse(tanggal).toEpochDay(), judul, teks, cerita, 1, 1), media, emptyList(), emptyList())

    @Test fun potong_baris_ke_halaman() {
        val sepuluh = List(10) { 10 }
        assertEquals(listOf(0..9), potong(sepuluh, 100, 100))
        assertEquals(listOf(0..2, 3..7, 8..9), potong(sepuluh, 35, 50))
        assertEquals("baris pertama tidak muat", listOf(IntRange.EMPTY, 0..4, 5..9), potong(sepuluh, 5, 50))
        assertEquals("baris lebih tinggi dari halaman tidak membuat macet", listOf(0..0, 1..1), potong(listOf(90, 90), 50, 50).filterNot { it.isEmpty() })
    }

    @Test fun pilih_cerita_dalam_rentang_urut_waktu() {
        val semua = listOf(isi("c", "2026-12-31", "c"), isi("a", "2026-01-01", "a"), isi("luar", "2025-12-31", "x"), isi("catatan", "2026-05-05", "x", jenis = Jenis.CATATAN), isi("kosong", "2026-05-05", " "))
        assertEquals(listOf("a", "c"), untukBuku(semua, LocalDate.parse("2026-01-01"), LocalDate.parse("2026-12-31")).map { it.isi.id })
    }

    @Test fun buku_tersusun_ke_halaman() {
        val nama = "11111111-1111-1111-1111-111111111111.jpg"
        val gambar = Bitmap.createBitmap(1600, 1000, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(90, 140, 120)) }
        File(tmp.root, nama).outputStream().use { gambar.compress(Bitmap.CompressFormat.JPEG, 80, it) }
        val panjang = "Sore tadi hujan turun dan kami berteduh di sebuah warung. Sandalku putus, dan istriku tertawa karenanya. ".repeat(45)
        val cerita = listOf(
            isi("1", "2026-01-12", "td sore ujan", judul = "Hujan dan sandal putus", cerita = "Sore tadi hujan turun dan kami berteduh di sebuah warung. Sandalku putus, dan istriku tertawa karenanya.", media = listOf(Media("m", "1", "foto", nama, 0, 1), Media("n", "1", "foto", "hilang.jpg", 1, 1))),
            isi("2", "2026-06-30", panjang), isi("3", "2026-12-23", "Makan malam bersama di teras rumah."))
        val gambarHalaman = mutableListOf<Bitmap>()
        val kertas = object : Kertas {
            override fun halaman(nomor: Int, lebar: Int, tinggi: Int): Canvas = Canvas(Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888).also { it.eraseColor(Color.WHITE); gambarHalaman += it })
            override fun selesaiHalaman() = Unit
        }
        val halaman = susunBuku(cerita, "Cerita Keluarga", "2026", tmp.root, kertas, OpsiBuku(pembatasBulan = false))
        assertEquals(gambarHalaman.size, halaman)
        assertTrue("halaman: $halaman", halaman in 5..9)
    }

    @Test fun persembahan_dan_pembatas_bulan_menambah_halaman() {
        fun halaman(cerita: List<IsiLengkap>, opsi: OpsiBuku) = susunBuku(cerita, "Buku", "2026", tmp.root, object : Kertas {
            override fun halaman(nomor: Int, lebar: Int, tinggi: Int) = Canvas(Bitmap.createBitmap(lebar, tinggi, Bitmap.Config.ARGB_8888))
            override fun selesaiHalaman() = Unit
        }, opsi)
        val tigaBulan = listOf(isi("a", "2026-01-01", "a"), isi("b", "2026-02-01", "b"), isi("c", "2026-03-01", "c"))
        assertEquals("sampul dan satu halaman", 2, halaman(tigaBulan, OpsiBuku(pembatasBulan = false)))
        assertEquals("sampul, persembahan, 3 x (pembatas + cerita)", 8, halaman(tigaBulan, OpsiBuku(sampul = "hilang.jpg", persembahan = "Untuk keluargaku")))
        assertEquals("satu bulan tanpa pembatas", 2, halaman(listOf(isi("a", "2026-01-01", "a"), isi("b", "2026-01-09", "b")), OpsiBuku()))
    }

    @Test fun `foto mengecil kalau jumlahnya banyak`() {
        assertEquals(1_000, sisiFoto(0))
        assertEquals(1_000, sisiFoto(80))
        assertEquals(500, sisiFoto(333))
        assertEquals(400, sisiFoto(5_000))
    }
}
