package com.musacmyk.wovenote.suara

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class WavTest {
    @get:Rule val tmp = TemporaryFolder()
    private fun kepala(f: File) = ByteBuffer.wrap(f.readBytes()).order(ByteOrder.LITTLE_ENDIAN)

    @Test fun header_wav_benar() {
        val f = File(tmp.root, "a.wav")
        PenulisWav(f).use { it.tulis(ShortArray(16_000) { 7 }, 16_000) }
        val h = kepala(f)
        assertEquals(32_044L, f.length())
        assertEquals("RIFF", String(f.readBytes(), 0, 4))
        assertEquals(32_036, h.getInt(4))
        assertEquals(1, h.getShort(22).toInt())
        assertEquals(16_000, h.getInt(24))
        assertEquals(16, h.getShort(34).toInt())
        assertEquals(32_000, h.getInt(40))
        assertEquals(7, h.getShort(44).toInt())
    }

    @Test fun wav_terputus_bisa_diperbaiki() {
        val f = File(tmp.root, "b.wav")
        PenulisWav(f).tulis(ShortArray(500), 500)
        assertEquals(0, kepala(f).getInt(40))
        perbaikiWav(f)
        assertEquals(1_000, kepala(f).getInt(40))
        assertEquals(1_036, kepala(f).getInt(4))
    }

    @Test fun bukan_wav_dibiarkan() {
        val f = File(tmp.root, "c.wav").apply { writeText("x") }
        perbaikiWav(f)
        assertEquals("x", f.readText())
    }

    @Test fun gabung_tidak_menimpa() {
        assertEquals("Sore tadi\n\nhujan", gabungTeks("Sore tadi", "hujan"))
        assertEquals("hujan", gabungTeks("", " hujan "))
        assertEquals("Sore tadi", gabungTeks("Sore tadi", " "))
    }
}
