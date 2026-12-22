package com.musacmyk.wovenote.ingat

import com.musacmyk.wovenote.data.IsiLengkap
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.random.Random

/** Pertanyaan ringan yang cukup dijawab beberapa kata. Tidak menganggap semua keluarga atau semua hari sama. */
val PERTANYAAN = listOf(
    "Apa yang bikin kalian tertawa tadi?",
    "Tadi makan apa, dan sama siapa?",
    "Ada kalimat lucu yang terucap hari ini?",
    "Siapa yang paling kamu ingat dari hari ini?",
    "Tadi kalian pergi ke mana?",
    "Ada hal kecil yang bikin hatimu hangat?",
    "Apa yang dilakukan pasanganmu yang ingin kamu ingat?",
    "Ada yang baru pertama kali terjadi hari ini?",
    "Kebiasaan kecil apa yang terlihat lagi hari ini?",
    "Apa yang ingin kamu ceritakan sepuluh tahun lagi?",
    "Tadi cuacanya bagaimana?",
    "Ada bau, suara, atau rasa yang melekat dari hari ini?",
    "Apa yang tidak jadi sesuai rencana?",
    "Siapa yang membantumu hari ini?",
    "Apa yang kamu syukuri malam ini?",
    "Ada barang yang rusak, hilang, atau ketemu lagi?",
    "Apa obrolan terakhir kalian sebelum tidur?",
    "Ada kabar baik hari ini?",
    "Apa yang bikin rumah ramai tadi?",
    "Momen mana yang ingin kamu ulang?",
    "Tadi kalian mengerjakan apa bersama?",
    "Ada permainan, lagu, atau tontonan yang dinikmati bareng?",
    "Apa yang bikin kamu bangga hari ini?",
    "Kalau hari ini diberi judul, apa judulnya?",
)

fun pilihPertanyaan(jumlah: Int, baruDipakai: List<String>, acak: Random = Random.Default): List<String> {
    val segar = PERTANYAAN.filterNot { it in baruDipakai }.shuffled(acak)
    return (segar + PERTANYAAN.filter { it in baruDipakai }.shuffled(acak)).take(jumlah)
}

fun tambahJawaban(teks: String, jawaban: String): String = when {
    jawaban.isBlank() -> teks
    teks.isBlank() -> jawaban.trim()
    else -> teks.trimEnd() + "\n" + jawaban.trim()
}

/** Cerita pada tanggal yang sama di tahun-tahun sebelumnya, beserta selisih tahunnya. */
fun kenangan(isi: List<IsiLengkap>, hariIni: LocalDate): List<Pair<Int, IsiLengkap>> = isi.mapNotNull { i ->
    val t = LocalDate.ofEpochDay(i.isi.tanggal)
    val selisih = hariIni.year - t.year
    // withYear memindahkan 29 Februari ke 28 pada tahun biasa.
    if (selisih >= 1 && t.withYear(hariIni.year) == hariIni) selisih to i else null
}.sortedBy { it.first }

fun jedaKe(jam: Int, menit: Int, kini: LocalDateTime): Duration {
    val hariIni = kini.toLocalDate().atTime(LocalTime.of(jam, menit))
    return Duration.between(kini, if (hariIni.isAfter(kini)) hariIni else hariIni.plusDays(1))
}
