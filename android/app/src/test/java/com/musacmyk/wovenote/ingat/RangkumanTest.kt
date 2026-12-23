package com.musacmyk.wovenote.ingat

import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Media
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class RangkumanTest {
    private fun isi(id: String, t: String, jenis: Jenis = Jenis.CERITA, foto: Int = 0) =
        IsiLengkap(Isi(id, jenis, LocalDate.parse(t).toEpochDay(), dibuat = 1, diubah = 1), List(foto) { Media("$id$it", id, "foto", "$id$it.jpg", it, 1) } + Media("s$id", id, "suara", "$id.wav", 9, 1), emptyList(), emptyList())

    @Test fun hanya_cerita_bulan_itu() {
        val r = rangkum(listOf(isi("c", "2026-12-31"), isi("b", "2026-12-01", foto = 2), isi("a", "2026-12-01", foto = 1), isi("x", "2026-11-30"), isi("y", "2025-12-05"), isi("z", "2026-12-04", Jenis.CATATAN)), YearMonth.of(2026, 12))
        assertEquals(listOf("b", "a", "c"), r.cerita.map { it.isi.id })
        assertEquals(listOf("b0", "b1", "a0"), r.foto.map { it.id })
        assertEquals("3 cerita · 3 foto · 2 hari", r.ringkas)
    }
}
