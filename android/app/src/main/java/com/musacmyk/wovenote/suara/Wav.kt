package com.musacmyk.wovenote.suara

import java.io.Closeable
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

const val LAJU_SUARA = 16_000
const val PANJANG_KEPALA_WAV = 44

/** Menulis WAV PCM 16-bit mono. Ukuran di kepala berkas baru benar setelah [close] atau [perbaikiWav]. */
class PenulisWav(berkas: File) : Closeable {
    private val keluar = RandomAccessFile(berkas, "rw").apply { setLength(0); write(kepala(0)) }

    fun tulis(data: ShortArray, jumlah: Int) {
        val b = ByteBuffer.allocate(jumlah * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until jumlah) b.putShort(data[i])
        keluar.write(b.array())
    }

    override fun close() {
        val ukuran = (keluar.length() - PANJANG_KEPALA_WAV).toInt()
        keluar.seek(0)
        keluar.write(kepala(ukuran))
        keluar.close()
    }
}

/** Membetulkan rekaman yang terputus karena aplikasi mati. Berkas lain tidak disentuh. */
fun perbaikiWav(berkas: File) {
    if (berkas.length() < PANJANG_KEPALA_WAV) return
    RandomAccessFile(berkas, "rw").use { f ->
        val kepala = ByteArray(PANJANG_KEPALA_WAV).also(f::readFully)
        val ukuran = (f.length() - PANJANG_KEPALA_WAV).toInt() / 2 * 2
        if (String(kepala, 0, 4, Charsets.US_ASCII) != "RIFF" || ByteBuffer.wrap(kepala).order(ByteOrder.LITTLE_ENDIAN).getInt(40) == ukuran) return
        f.seek(0)
        f.write(kepala(ukuran))
    }
}

private fun kepala(ukuran: Int): ByteArray = ByteBuffer.allocate(PANJANG_KEPALA_WAV).order(ByteOrder.LITTLE_ENDIAN).apply {
    put("RIFF".toByteArray()); putInt(ukuran + 36); put("WAVEfmt ".toByteArray())
    putInt(16); putShort(1); putShort(1); putInt(LAJU_SUARA); putInt(LAJU_SUARA * 2); putShort(2); putShort(16)
    put("data".toByteArray()); putInt(ukuran)
}.array()

fun gabungTeks(lama: String, baru: String): String = when {
    baru.isBlank() -> lama
    lama.isBlank() -> baru.trim()
    else -> lama.trimEnd() + "\n\n" + baru.trim()
}
