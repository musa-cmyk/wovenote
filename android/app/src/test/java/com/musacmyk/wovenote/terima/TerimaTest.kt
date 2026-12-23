package com.musacmyk.wovenote.terima

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TerimaTest {
    private val foto = Uri.parse("content://media/external/images/1")
    private val foto2 = Uri.parse("content://media/external/images/2")
    private fun baca(i: Intent?) = bacaKiriman(i, "com.musacmyk.wovenote")
    private fun kirim(jenis: String) = Intent(Intent.ACTION_SEND).setType(jenis)

    @Test fun intent_biasa_bukan_kiriman() { assertNull(baca(null)); assertNull(baca(Intent(Intent.ACTION_MAIN))) }

    @Test fun tulisan() = assertEquals(Kiriman("nanti makan di luar yuk", emptyList()), baca(kirim("text/plain").putExtra(Intent.EXTRA_TEXT, " nanti makan di luar yuk\n")))

    @Test fun judul_halaman_ikut_tanpa_dobel() {
        assertEquals("Resep\nhttps://contoh.id", baca(kirim("text/plain").putExtra(Intent.EXTRA_SUBJECT, "Resep").putExtra(Intent.EXTRA_TEXT, "https://contoh.id"))!!.teks)
        assertEquals("Resep enak", baca(kirim("text/plain").putExtra(Intent.EXTRA_SUBJECT, "Resep").putExtra(Intent.EXTRA_TEXT, "Resep enak"))!!.teks)
    }

    @Test fun satu_foto_dengan_keterangan() = assertEquals(Kiriman("di pantai", listOf(foto)), baca(kirim("image/jpeg").putExtra(Intent.EXTRA_STREAM, foto).putExtra(Intent.EXTRA_TEXT, "di pantai")))

    @Test fun banyak_foto_tanpa_kembar() = assertEquals(listOf(foto, foto2), baca(Intent(Intent.ACTION_SEND_MULTIPLE).setType("image/*").putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(foto, foto2, foto)))!!.foto)

    @Test fun berkas_privat_dan_jenis_lain_ditolak() {
        assertTrue(baca(kirim("image/jpeg").putExtra(Intent.EXTRA_STREAM, Uri.parse("file:///data/data/com.musacmyk.wovenote/shared_prefs/ai.xml")))!!.kosong)
        assertTrue(baca(kirim("image/jpeg").putExtra(Intent.EXTRA_STREAM, Uri.parse("content://com.musacmyk.wovenote.bagikan/a.jpg")))!!.kosong)
        assertTrue(baca(kirim("text/plain").putExtra(Intent.EXTRA_STREAM, foto))!!.kosong)
    }

    @Test fun tulisan_terpilih() = assertEquals("besok libur", baca(Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").putExtra(Intent.EXTRA_PROCESS_TEXT, "besok libur"))!!.teks)
}
