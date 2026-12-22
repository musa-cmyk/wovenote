package com.musacmyk.wovenote.media

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.io.InputStream

class SimpanMediaTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun salin_menghasilkan_isi_sama() {
        val data = ByteArray(50_000) { it.toByte() }
        val media = SimpanMedia(tmp.root)
        val nama = media.salin({ data.inputStream() }, "jpg").getOrThrow()
        assertTrue(nama.matches(Regex("[0-9a-f-]{36}\\.jpg")))
        assertArrayEquals(data, media.berkas(nama).readBytes())
    }

    @Test fun salin_gagal_tidak_menyisakan_berkas() {
        val rusak = object : InputStream() {
            private var n = 0
            override fun read(): Int = if (n++ < 100) 1 else throw IOException("penuh")
        }
        assertTrue(SimpanMedia(tmp.root).salin({ rusak }, "jpg").isFailure)
        assertEquals(0, tmp.root.listFiles()!!.size)
    }

    @Test fun sumber_null_dianggap_gagal() {
        assertTrue(SimpanMedia(tmp.root).salin({ null }, "jpg").isFailure)
        assertEquals(0, tmp.root.listFiles()!!.size)
    }
}
