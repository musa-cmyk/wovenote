package com.musacmyk.wovenote.ingat

import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.IsiLengkap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.random.Random

class IngatTest {
    private fun cerita(id: String, t: String) = IsiLengkap(Isi(id = id, tanggal = LocalDate.parse(t).toEpochDay(), dibuat = 1, diubah = 1), emptyList(), emptyList(), emptyList())

    @Test fun kenangan_tanggal_sama_tahun_sebelumnya() {
        val isi = listOf(cerita("ini", "2026-12-23"), cerita("dua", "2024-12-23"), cerita("satu", "2025-12-23"), cerita("lain", "2025-12-22"), cerita("depan", "2027-12-23"))
        assertEquals(listOf(1 to "satu", 2 to "dua"), kenangan(isi, LocalDate.parse("2026-12-23")).map { it.first to it.second.isi.id })
    }

    @Test fun kenangan_29_februari_muncul_tiap_tahun() {
        val isi = listOf(cerita("kabisat", "2024-02-29"))
        assertEquals(1, kenangan(isi, LocalDate.parse("2025-02-28")).size)
        assertEquals(0, kenangan(isi, LocalDate.parse("2028-02-28")).size)
        assertEquals(1, kenangan(isi, LocalDate.parse("2028-02-29")).size)
    }

    @Test fun pertanyaan_tiga_berbeda_dan_tidak_mengulang_yang_baru() {
        val pertama = pilihPertanyaan(3, emptyList(), Random(1))
        assertEquals(3, pertama.toSet().size)
        repeat(50) { assertTrue(pilihPertanyaan(3, pertama, Random(it)).none { p -> p in pertama }) }
        assertEquals(3, pilihPertanyaan(3, PERTANYAAN, Random(1)).size)
    }

    @Test fun jawaban_menjadi_baris_catatan() {
        assertEquals("hujan", tambahJawaban("", " hujan "))
        assertEquals("hujan\nsandal putus", tambahJawaban("hujan\n", "sandal putus"))
        assertEquals("hujan", tambahJawaban("hujan", " "))
    }

    @Test fun jeda_sampai_jam_pengingat() {
        val kini = LocalDateTime.parse("2026-12-23T20:00:00")
        assertEquals(Duration.ofMinutes(30), jedaKe(20, 30, kini))
        assertEquals(Duration.ofHours(23), jedaKe(19, 0, kini))
        assertEquals("jam yang sama berarti besok", Duration.ofDays(1), jedaKe(20, 0, kini))
    }
}
