package com.musacmyk.wovenote.ingat

import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Media
import java.time.LocalDate
import java.time.YearMonth

fun bulanIsi(i: IsiLengkap): YearMonth = YearMonth.from(LocalDate.ofEpochDay(i.isi.tanggal))

/** Cerita sebulan, urut dari awal bulan. */
data class Rangkuman(val cerita: List<IsiLengkap>, val foto: List<Media>, val hari: Int) {
    val ringkas get() = listOfNotNull("${cerita.size} cerita", "${foto.size} foto".takeIf { foto.isNotEmpty() }, "$hari hari").joinToString(" · ")
}

fun rangkum(semua: List<IsiLengkap>, bulan: YearMonth): Rangkuman {
    val cerita = semua.filter { it.isi.jenis == Jenis.CERITA && it.isi.dihapus == null && bulanIsi(it) == bulan }.sortedWith(compareBy({ it.isi.tanggal }, { it.isi.dibuat }))
    return Rangkuman(cerita, cerita.flatMap { i -> i.media.filter { it.jenis == "foto" } }, cerita.distinctBy { it.isi.tanggal }.size)
}
