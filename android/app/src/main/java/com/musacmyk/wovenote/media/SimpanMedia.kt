package com.musacmyk.wovenote.media

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.UUID

/** Menyalin berkas ke folder privat aplikasi tanpa pernah meninggalkan berkas setengah jadi. */
class SimpanMedia(val folder: File) {
    fun salin(sumber: () -> InputStream?, ekstensi: String): Result<String> {
        val nama = namaBaru(ekstensi)
        val sementara = File(folder, "$nama.tmp")
        return runCatching {
            folder.mkdirs()
            val masuk = sumber() ?: throw IOException("Berkas tidak bisa dibuka")
            masuk.use { m -> sementara.outputStream().use { m.copyTo(it); it.fd.sync() } }
            if (!sementara.renameTo(berkas(nama))) throw IOException("Berkas tidak bisa disimpan")
            nama
        }.onFailure { sementara.delete() }
    }

    fun namaBaru(ekstensi: String) = "${UUID.randomUUID()}.$ekstensi"

    fun berkas(nama: String) = File(folder, nama)
}
