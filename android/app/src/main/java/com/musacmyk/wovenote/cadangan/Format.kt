package com.musacmyk.wovenote.cadangan

import com.musacmyk.wovenote.data.Butir
import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.IsiCadangan
import com.musacmyk.wovenote.data.IsiLabel
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Label
import com.musacmyk.wovenote.data.Media
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val APP = "wovenote"
private const val FORMAT = 1
private val NAMA_MEDIA = Regex("[0-9a-f-]{36}\\.[A-Za-z0-9]{1,5}")

/** [message] sudah berupa kalimat untuk pengguna. */
class CadanganSalah(pesan: String) : Exception(pesan)

fun tulisCadangan(c: IsiCadangan, waktu: Long): String {
    fun <T> daftar(isi: List<T>, ubah: JSONObject.(T) -> Unit) = JSONArray().apply { isi.forEach { put(JSONObject().apply { ubah(it) }) } }
    return JSONObject().put("app", APP).put("format", FORMAT).put("waktu", waktu)
        .put("isi", daftar(c.isi) {
            put("id", it.id); put("jenis", it.jenis.name); put("tanggal", it.tanggal); put("judul", it.judul); put("teks", it.teks)
            putOpt("cerita", it.cerita); put("dibuat", it.dibuat); put("diubah", it.diubah); putOpt("dihapus", it.dihapus)
        })
        .put("media", daftar(c.media) { put("id", it.id); put("isiId", it.isiId); put("jenis", it.jenis); put("berkas", it.berkas); put("urutan", it.urutan); put("dibuat", it.dibuat) })
        .put("butir", daftar(c.butir) { put("id", it.id); put("isiId", it.isiId); put("teks", it.teks); put("selesai", it.selesai); put("urutan", it.urutan) })
        .put("label", daftar(c.label) { put("id", it.id); put("nama", it.nama) })
        .put("isiLabel", daftar(c.isiLabel) { put("isiId", it.isiId); put("labelId", it.labelId) })
        .toString()
}

/** Seluruh berkas dibaca dan diperiksa dulu; tidak ada data yang diubah kalau ada yang salah. */
fun bacaCadangan(teks: String): IsiCadangan {
    try {
        val o = JSONObject(teks)
        if (o.optString("app") != APP) throw CadanganSalah(BUKAN_CADANGAN)
        if (o.getInt("format") > FORMAT) throw CadanganSalah("Cadangan ini dibuat oleh Wovenote yang lebih baru. Perbarui aplikasinya dulu.")
        fun <T> daftar(nama: String, ubah: (JSONObject) -> T): List<T> = o.getJSONArray(nama).let { a -> (0 until a.length()).map { ubah(a.getJSONObject(it)) } }
        return IsiCadangan(
            isi = daftar("isi") {
                Isi(it.getString("id"), Jenis.valueOf(it.getString("jenis")), it.getLong("tanggal"), it.getString("judul"), it.getString("teks"),
                    if (it.has("cerita")) it.getString("cerita") else null, it.getLong("dibuat"), it.getLong("diubah"), if (it.has("dihapus")) it.getLong("dihapus") else null)
            },
            media = daftar("media") { Media(it.getString("id"), it.getString("isiId"), it.getString("jenis"), it.getString("berkas"), it.getInt("urutan"), it.getLong("dibuat")) }
                .filter { NAMA_MEDIA.matches(it.berkas) },
            butir = daftar("butir") { Butir(it.getString("id"), it.getString("isiId"), it.getString("teks"), it.getBoolean("selesai"), it.getInt("urutan")) },
            label = daftar("label") { Label(it.getString("id"), it.getString("nama")) },
            isiLabel = daftar("isiLabel") { IsiLabel(it.getString("isiId"), it.getString("labelId")) },
        )
    } catch (e: JSONException) {
        throw CadanganSalah(BUKAN_CADANGAN)
    } catch (e: IllegalArgumentException) {
        throw CadanganSalah(BUKAN_CADANGAN)
    }
}

private const val BUKAN_CADANGAN = "Berkas ini bukan cadangan Wovenote."

/** Penanda isi: sama berarti tidak ada yang perlu ditulis ulang. */
fun sidikCadangan(c: IsiCadangan): String = sidik(tulisCadangan(c, 0))

fun sidik(teks: String): String = MessageDigest.getInstance("SHA-256").digest(teks.toByteArray()).joinToString("") { "%02x".format(it) }

fun perluTulis(sidik: String, terakhir: String?, kosong: Boolean, paksa: Boolean) = !kosong && (paksa || sidik != terakhir)

/** Foto dan suara sudah padat, jadi disimpan tanpa dikompres supaya cepat. */
fun tulisMedia(berkas: List<File>, keluar: OutputStream) = ZipOutputStream(keluar).use { zip ->
    zip.setLevel(Deflater.NO_COMPRESSION)
    for (f in berkas.filter { it.isFile }) {
        zip.putNextEntry(ZipEntry(f.name))
        f.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }
}

/** Mengambil hanya berkas yang [perlu] dan belum ada. Zip yang terpotong tetap memulihkan bagian yang utuh. */
fun pulihkanMedia(masuk: InputStream, folder: File, perlu: Set<String>): Int {
    var jumlah = 0
    folder.mkdirs()
    try {
        ZipInputStream(masuk).use { zip ->
            while (true) {
                val nama = (zip.nextEntry ?: break).name
                if (nama !in perlu || !NAMA_MEDIA.matches(nama) || File(folder, nama).exists()) continue
                val sementara = File(folder, "$nama.tmp")
                try {
                    sementara.outputStream().use { zip.copyTo(it) }
                    if (sementara.renameTo(File(folder, nama))) jumlah++
                } finally {
                    sementara.delete()
                }
            }
        }
    } catch (e: IOException) {
        return jumlah
    }
    return jumlah
}
