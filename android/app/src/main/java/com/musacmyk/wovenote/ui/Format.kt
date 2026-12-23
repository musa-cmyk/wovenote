package com.musacmyk.wovenote.ui

import com.musacmyk.wovenote.data.Butir
import com.musacmyk.wovenote.data.HARI_SAMPAH
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.MS_SEHARI
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val INDONESIA = Locale("id", "ID")
private val BULAN = DateTimeFormatter.ofPattern("MMMM yyyy", INDONESIA)
private val LENGKAP = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", INDONESIA)
private val PENDEK = DateTimeFormatter.ofPattern("d MMM yyyy", INDONESIA)
private val SPASI = Regex("\\s+")
private const val KATA_JUDUL = 6

fun judulTampil(i: IsiLengkap): String {
    if (i.isi.judul.isNotBlank()) return i.isi.judul.trim()
    val kata = i.isi.teks.trim().split(SPASI).filter { it.isNotEmpty() }
    return when {
        kata.isEmpty() -> "Tanpa judul"
        kata.size > KATA_JUDUL -> kata.take(KATA_JUDUL).joinToString(" ") + "…"
        else -> kata.joinToString(" ")
    }
}

fun kelompokBulan(daftar: List<IsiLengkap>): List<Pair<String, List<IsiLengkap>>> =
    daftar.groupBy { LocalDate.ofEpochDay(it.isi.tanggal).format(BULAN) }.toList()

fun namaBulan(b: YearMonth): String = b.format(BULAN)

fun tanggalLengkap(t: LocalDate): String = if (t == LocalDate.now()) "Hari ini" else t.format(LENGKAP)

fun tanggalPendek(t: LocalDate): String = if (t == LocalDate.now()) "Hari ini" else t.format(PENDEK)

private val PANJANG = DateTimeFormatter.ofPattern("d MMMM yyyy", INDONESIA)

/** Tanpa "Hari ini", karena buku dibaca kapan saja. */
fun tanggalBuku(t: LocalDate): String = t.format(LENGKAP)

fun rentangBuku(dari: LocalDate, sampai: LocalDate): String = when {
    dari.year == sampai.year && dari.dayOfYear == 1 && sampai.dayOfYear == sampai.lengthOfYear() -> "${dari.year}"
    dari == sampai -> dari.format(PANJANG)
    else -> "${dari.format(PANJANG)} sampai ${sampai.format(PANJANG)}"
}

fun sisaHari(dihapus: Long, sekarang: Long): Int = (HARI_SAMPAH - (sekarang - dihapus) / MS_SEHARI).toInt().coerceAtLeast(0)

fun kemajuan(butir: List<Butir>): String {
    val selesai = butir.count { it.selesai }
    return when {
        butir.isEmpty() -> "Belum ada isi"
        selesai == butir.size -> "Selesai"
        else -> "$selesai dari ${butir.size} selesai"
    }
}
