package com.musacmyk.wovenote.ui

import com.musacmyk.wovenote.data.Butir
import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.IsiLengkap
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FormatTest {
    private val hari = 86_400_000L
    private fun isi(teks: String = "", judul: String = "", tanggal: LocalDate = LocalDate.of(2026, 12, 22)) =
        IsiLengkap(Isi(id = teks + tanggal, tanggal = tanggal.toEpochDay(), judul = judul, teks = teks, dibuat = 1, diubah = 1), emptyList(), emptyList(), emptyList())

    @Test fun judul_dari_kata_awal() {
        assertEquals("satu dua tiga empat lima enam…", judulTampil(isi("satu dua\ntiga empat lima enam tujuh")))
        assertEquals("satu dua tiga", judulTampil(isi("satu dua tiga")))
        assertEquals("Piknik", judulTampil(isi("satu dua", judul = "Piknik")))
    }

    @Test fun judul_tanpa_teks() = assertEquals("Tanpa judul", judulTampil(isi(" \n")))

    @Test fun kelompok_bulan_indonesia() {
        val a = isi("a"); val b = isi("b", tanggal = LocalDate.of(2026, 12, 1)); val c = isi("c", tanggal = LocalDate.of(2026, 8, 3))
        assertEquals(listOf("Desember 2026" to listOf(a, b), "Agustus 2026" to listOf(c)), kelompokBulan(listOf(a, b, c)))
    }

    @Test fun sisa_hari_sampah() {
        assertEquals(30, sisaHari(0, 0))
        assertEquals(1, sisaHari(0, 29 * hari))
    }

    @Test fun kemajuan_ceklis() {
        fun butir(selesai: Int, semua: Int) = List(semua) { Butir("$it", "a", "x", it < selesai, it) }
        assertEquals("2 dari 5 selesai", kemajuan(butir(2, 5)))
        assertEquals("Selesai", kemajuan(butir(3, 3)))
        assertEquals("Belum ada isi", kemajuan(emptyList()))
    }
}
