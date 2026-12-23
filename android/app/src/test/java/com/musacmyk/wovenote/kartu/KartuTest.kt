package com.musacmyk.wovenote.kartu

import android.graphics.Bitmap
import android.graphics.Color
import com.musacmyk.wovenote.media.potongTengah
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KartuTest {
    private fun foto(l: Int, t: Int) = Bitmap.createBitmap(l, t, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }

    @Test fun cerita_pendek_tanpa_foto_jadi_persegi() {
        val k = buatKartu("", "Makan malam di teras.", "23 Desember 2026", null, Gaya.TERANG)
        assertEquals(LEBAR_KARTU, k.gambar.width); assertEquals(LEBAR_KARTU, k.gambar.height); assertFalse(k.terpotong)
        assertEquals(Gaya.TERANG.latar, k.gambar.getPixel(5, 5))
    }

    @Test fun foto_mengisi_bagian_atas() {
        val k = buatKartu("Hujan", "Kami berteduh.", "23 Desember 2026", foto(800, 600), Gaya.MALAM)
        assertEquals(Color.RED, k.gambar.getPixel(0, 0)); assertEquals(Color.RED, k.gambar.getPixel(1079, 805))
        assertEquals(Gaya.MALAM.latar, k.gambar.getPixel(5, k.gambar.height - 5))
    }

    @Test fun cerita_panjang_tidak_melewati_batas() {
        val k = buatKartu("Hujan", "Sore tadi hujan turun dan kami berteduh. ".repeat(80), "23 Desember 2026", foto(600, 1200), Gaya.SEJUK)
        assertTrue(k.terpotong); assertTrue("${k.gambar.height}", k.gambar.height in 1700..TINGGI_KARTU)
    }

    @Test fun ringkas_di_batas_kata() = assertEquals("satu dua…", ringkas("satu dua, tiga empat", 14))

    @Test fun potongan_foto_di_tengah() {
        val r = potongTengah(200, 100, 50, 50)
        assertEquals(listOf(50, 0, 150, 100), listOf(r.left, r.top, r.right, r.bottom))
    }
}
