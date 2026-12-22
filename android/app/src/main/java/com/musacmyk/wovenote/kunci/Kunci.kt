package com.musacmyk.wovenote.kunci

/** CATAT_BARU hanya menampilkan isi yang baru dibuat, jadi boleh dibuka tanpa kunci. */
enum class Tujuan { CATAT_BARU, LAINNYA }

/** Aturan kapan sidik jari/PIN HP diminta. Waktu dalam milidetik dari jam yang tidak bisa dimundurkan. */
class AturanKunci(var aktif: Boolean) {
    private var terkunci = true
    private var latarSejak: Long? = null

    fun keLatar(sekarang: Long) {
        if (latarSejak == null) latarSejak = sekarang
    }

    fun terbuka() {
        terkunci = false
        latarSejak = null
    }

    /** Panggil setiap aplikasi kembali tampil dan sebelum membuka layar berisi catatan lama. */
    fun harusMinta(sekarang: Long, hpPunyaKunci: Boolean, tujuan: Tujuan): Boolean {
        latarSejak?.let { if (sekarang - it >= JEDA_MS) terkunci = true }
        latarSejak = null
        return aktif && hpPunyaKunci && terkunci && tujuan != Tujuan.CATAT_BARU
    }

    private companion object {
        const val JEDA_MS = 60_000L
    }
}
