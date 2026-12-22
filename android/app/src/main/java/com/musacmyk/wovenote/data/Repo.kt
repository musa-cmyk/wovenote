package com.musacmyk.wovenote.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

const val HARI_SAMPAH = 30
const val MS_SEHARI = 86_400_000L

/** Satu-satunya pintu untuk mengubah data. */
class Repo(private val db: Db, private val folderMedia: File, private val jam: () -> Long, private val io: CoroutineDispatcher = Dispatchers.IO) {
    private val dao = db.dao()

    fun daftar(jenis: Set<Jenis>, labelId: String? = null): Flow<List<IsiLengkap>> = dao.daftar(jenis.toList(), labelId).urut()

    fun satu(id: String): Flow<IsiLengkap?> = dao.satu(id).map { it?.urut() }

    fun sampah(): Flow<List<IsiLengkap>> = dao.sampah().urut()

    fun semuaLabel(): Flow<List<Label>> = dao.semuaLabel()

    fun cari(kata: String): Flow<List<IsiLengkap>> {
        val aman = kata.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        return dao.cari("%$aman%").urut()
    }

    suspend fun ambil(id: String): IsiLengkap? = withContext(io) { dao.ambil(id)?.urut() }

    suspend fun simpan(isi: Isi): Isi = withContext(io) { isi.copy(diubah = jam()).also(dao::simpan) }

    suspend fun ubahJenis(id: String, jenis: Jenis) = withContext(io) {
        val lama = dao.ambil(id)?.urut() ?: return@withContext
        val isi = lama.isi.copy(jenis = jenis, diubah = jam())
        when {
            lama.isi.jenis == jenis -> Unit
            jenis == Jenis.CEKLIS -> dao.gantiButir(isi, uraikan(lama.isi.teks).mapIndexed { i, (teks, selesai) -> Butir(UUID.randomUUID().toString(), id, teks, selesai, i) })
            lama.isi.jenis == Jenis.CEKLIS -> dao.gantiButir(isi.copy(teks = tambahButirBaru(lama.isi.teks, lama.butir)), emptyList())
            else -> dao.simpan(isi)
        }
    }

    suspend fun aturButir(isiId: String, butir: List<Butir>) = withContext(io) {
        val isi = dao.ambil(isiId)?.isi ?: return@withContext
        dao.gantiButir(isi.copy(diubah = jam()), butir.mapIndexed { i, b -> b.copy(isiId = isiId, urutan = i) })
    }

    suspend fun tambahMedia(m: Media) = withContext(io) {
        dao.simpanMedia(m)
        dao.ubah(m.isiId) { it.copy(diubah = jam()) }
    }

    /** Baris dihapus lebih dulu: berkas tanpa baris hanya boros tempat, baris tanpa berkas terlihat rusak. */
    suspend fun hapusMedia(id: String) = withContext(io) {
        val m = dao.media(id) ?: return@withContext
        dao.hapusMedia(id)
        dao.ubah(m.isiId) { it.copy(diubah = jam()) }
        File(folderMedia, m.berkas).delete()
        Unit
    }

    suspend fun berkasSuara(): List<File> = withContext(io) { dao.semuaSuara().map { File(folderMedia, it.berkas) } }

    /** false jika nama kosong atau sudah dipakai label lain. */
    suspend fun simpanLabel(l: Label): Boolean = withContext(io) {
        val nama = l.nama.trim()
        if (nama.isEmpty() || dao.labelLangsung().any { it.id != l.id && it.nama.equals(nama, ignoreCase = true) }) return@withContext false
        dao.simpanLabel(l.copy(nama = nama))
        true
    }

    suspend fun hapusLabel(id: String) = withContext(io) { dao.hapusLabel(id) }

    suspend fun aturLabel(isiId: String, labelId: Set<String>) = withContext(io) {
        val isi = dao.ambil(isiId)?.isi ?: return@withContext
        dao.gantiLabel(isi.copy(diubah = jam()), labelId)
    }

    /** null berarti kembali memakai tulisan asli. */
    suspend fun aturCerita(id: String, cerita: String?) = withContext(io) { dao.ubah(id) { it.copy(cerita = cerita, diubah = jam()) } }

    suspend fun keSampah(id: String) = withContext(io) { dao.ubah(id) { it.copy(dihapus = jam(), diubah = jam()) } }

    suspend fun pulihkan(id: String) = withContext(io) { dao.ubah(id) { it.copy(dihapus = null, diubah = jam()) } }

    suspend fun isiCadangan(): IsiCadangan = withContext(io) { dao.semua() }

    /** Mengembalikan jumlah isi yang ditambahkan atau diperbarui. */
    suspend fun gabungkan(c: IsiCadangan): Int = withContext(io) { dao.gabung(c) { UUID.randomUUID().toString() } }

    /** Memblokir; hanya untuk utas latar. */
    fun namaMediaLangsung(): List<String> = dao.semuaMedia().map { it.berkas }

    suspend fun adaSejak(waktu: Long): Boolean = withContext(io) { dao.adaSejak(waktu) }

    suspend fun bersihkanSampah(): Int = withContext(io) {
        val daftar = dao.lewatBatas(jam() - HARI_SAMPAH * MS_SEHARI)
        for (id in daftar) {
            val berkas = dao.ambil(id)?.media.orEmpty().map { File(folderMedia, it.berkas) }
            dao.hapusPermanen(id)
            berkas.forEach { it.delete() }
        }
        daftar.size
    }

    private fun Flow<List<IsiLengkap>>.urut() = map { daftar -> daftar.map { it.urut() } }
}

private val CENTANG = Regex("^- \\[([ xX])] (.+)$")

/** Baris tulisan menjadi butir. Baris "- [x] susu" menandai "susu" yang sudah ada, bukan menambah yang kedua. */
private fun uraikan(teks: String): List<Pair<String, Boolean>> {
    val hasil = mutableListOf<Pair<String, Boolean>>()
    for (baris in teks.lines().map { it.trim() }.filter { it.isNotEmpty() }) {
        val cocok = CENTANG.find(baris)
        if (cocok == null) {
            hasil += baris to false
            continue
        }
        val (tanda, isi) = cocok.destructured
        val butir = isi.trim() to (tanda != " ")
        val ada = hasil.indexOfFirst { it.first == butir.first && it.second != butir.second }
        if (ada >= 0) hasil[ada] = butir else hasil += butir
    }
    return hasil
}

/** Tulisan asli dibiarkan; hanya butir baru atau yang tanda centangnya berubah yang ditambahkan di bawahnya. */
private fun tambahButirBaru(teks: String, butir: List<Butir>): String {
    val sisa = uraikan(teks).toMutableList()
    val baru = butir.filterNot { sisa.remove(it.teks to it.selesai) }
    if (baru.isEmpty()) return teks
    val daftar = baru.joinToString("\n") { "- [${if (it.selesai) "x" else " "}] ${it.teks}" }
    return if (teks.isBlank()) daftar else teks.trimEnd() + "\n\n" + daftar
}
