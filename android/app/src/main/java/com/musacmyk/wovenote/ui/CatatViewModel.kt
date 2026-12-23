package com.musacmyk.wovenote.ui

import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.Media
import com.musacmyk.wovenote.data.Repo
import com.musacmyk.wovenote.media.SimpanMedia
import com.musacmyk.wovenote.suara.HasilTranskrip
import com.musacmyk.wovenote.suara.Transkrip
import com.musacmyk.wovenote.suara.gabungTeks
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.time.LocalDate
import java.util.UUID

enum class Mulai { KETIK, SUARA, FOTO }

class SumberFoto(val ekstensi: String, val buka: () -> InputStream?)

data class CatatState(
    val judul: String = "",
    val teks: String = "",
    val tanggal: LocalDate,
    val media: List<Media> = emptyList(),
    val pesan: String? = null,
    val tersimpan: Boolean = false,
    /** Sudah ada hasil rapian; yang diketik di sini hanya mengubah tulisan asli. */
    val punyaRapian: Boolean = false,
    /** false selama isi lama masih dimuat; layar belum boleh diketik. */
    val siap: Boolean = true,
    val mengubahSuara: Boolean = false,
    /** Banyaknya penyalinan foto yang belum selesai. */
    val menyalin: Int = 0,
    /** ID rekaman yang menunggu izin dikirim ke layanan suara. */
    val tanyaIzin: String? = null,
)

/** [scope] harus lebih panjang umurnya daripada layar, supaya simpan terakhir tidak ikut batal. */
class CatatViewModel(
    private val repo: Repo,
    private val simpanMedia: SimpanMedia,
    hariIni: () -> LocalDate,
    idIsi: String?,
    private val transkrip: Transkrip,
    private val scope: CoroutineScope,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val saatIsiBaru: () -> Unit = {},
) {
    val baru = idIsi == null
    private val id = idIsi ?: UUID.randomUUID().toString()
    private val _state = MutableStateFlow(CatatState(tanggal = hariIni(), siap = baru))
    val state: StateFlow<CatatState> = _state
    private val antre = Mutex()
    private var tunda: Job? = null
    private var ditutup = false

    init {
        if (!baru) scope.launch {
            repo.ambil(id)?.let { i ->
                _state.update { it.copy(judul = i.isi.judul, teks = i.isi.teks, tanggal = LocalDate.ofEpochDay(i.isi.tanggal), media = i.media, punyaRapian = i.isi.cerita != null, tersimpan = true, siap = true) }
            }
        }
    }

    fun ubahTeks(teks: String) = ubah { it.copy(teks = teks) }

    fun ubahJudul(judul: String) = ubah { it.copy(judul = judul) }

    fun ubahTanggal(tanggal: LocalDate) = ubah { it.copy(tanggal = tanggal) }

    private fun ubah(ganti: (CatatState) -> CatatState) {
        _state.update { ganti(it).copy(tersimpan = false) }
        tunda?.cancel()
        tunda = scope.launch {
            delay(JEDA_SIMPAN_MS)
            simpan()
        }
    }

    fun simpanSekarang() {
        tunda?.cancel()
        scope.launch { simpan() }
    }

    /** Dipanggil saat layar ditinggalkan. Isi yang sudah dikosongkan tidak dibiarkan menggantung di daftar. */
    fun tutup() {
        ditutup = true
        tunda?.cancel()
        scope.launch {
            simpan()
            val i = repo.ambil(id) ?: return@launch
            if (i.isi.teks.isBlank() && i.isi.judul.isBlank() && i.media.isEmpty() && i.butir.isEmpty()) repo.keSampah(id)
        }
    }

    private suspend fun simpan(paksa: Boolean = false) = antre.withLock {
        val s = _state.value
        val lama = repo.ambil(id)?.isi
        if (!s.siap || (lama == null && !paksa && s.teks.isBlank() && s.judul.isBlank())) return@withLock
        val dasar = lama ?: Isi(id = id, tanggal = 0, dibuat = System.currentTimeMillis(), diubah = 0)
        val isi = dasar.copy(judul = s.judul, teks = s.teks, tanggal = s.tanggal.toEpochDay(), dihapus = null)
        if (isi != lama) repo.simpan(isi)
        if (lama == null) saatIsiBaru()
        _state.update { if (it.teks == s.teks && it.judul == s.judul && it.tanggal == s.tanggal) it.copy(tersimpan = true) else it }
    }

    private suspend fun tambah(berkas: String, jenis: String): String {
        val m = Media(UUID.randomUUID().toString(), id, jenis, berkas, (_state.value.media.maxOfOrNull { it.urutan } ?: -1) + 1, System.currentTimeMillis())
        repo.tambahMedia(m)
        muatMedia()
        return m.id
    }

    private suspend fun muatMedia() {
        val media = repo.ambil(id)?.media.orEmpty()
        _state.update { it.copy(media = media) }
    }

    /** Isi yang dibagikan aplikasi lain; [lebih] adalah foto yang tidak ikut karena melewati batas. */
    fun terima(teks: String, foto: List<SumberFoto>, lebih: Int) {
        if (teks.isNotEmpty()) ubahTeks(teks)
        if (teks.isEmpty() && foto.isEmpty()) _state.update { it.copy(pesan = "Yang dibagikan belum bisa diterima. Wovenote menerima tulisan dan foto.") }
        if (foto.isNotEmpty()) tambahFoto(foto, lebih)
    }

    fun tambahFoto(foto: List<SumberFoto>, lebih: Int = 0) {
        _state.update { it.copy(menyalin = it.menyalin + 1) }
        scope.launch {
            var gagal = 0
            for (f in foto) {
                withContext(io) { simpanMedia.salin(f.buka, f.ekstensi) }
                    .onSuccess { simpan(paksa = true); tambah(it, "foto") }.onFailure { gagal++ }
            }
            val pesan = listOfNotNull("$gagal foto tidak bisa disimpan.".takeIf { gagal > 0 }, "Hanya ${foto.size} foto pertama yang diambil.".takeIf { lebih > 0 })
            _state.update { it.copy(menyalin = it.menyalin - 1, pesan = if (pesan.isEmpty()) it.pesan else pesan.joinToString(" ")) }
        }
    }

    fun hapusMedia(mediaId: String) {
        scope.launch {
            repo.hapusMedia(mediaId)
            muatMedia()
        }
    }

    /** Baris suara dibuat sebelum merekam, supaya rekaman tetap ketemu walau aplikasi mati di tengah jalan. */
    fun mulaiRekam(siap: (mediaId: String, berkas: File) -> Unit) {
        scope.launch {
            simpan(paksa = true)
            val nama = simpanMedia.namaBaru("wav")
            siap(tambah(nama, "suara"), simpanMedia.berkas(nama))
        }
    }

    fun selesaiRekam(mediaId: String, detik: Int, ubahKeTeks: Boolean) {
        scope.launch {
            _state.update { it.copy(tanyaIzin = null) }
            if (detik == 0) {
                repo.hapusMedia(mediaId)
                muatMedia()
                _state.update { it.copy(pesan = "Suara belum terekam. Coba sekali lagi.") }
                return@launch
            }
            if (!ubahKeTeks) return@launch
            val berkas = repo.ambil(id)?.media?.firstOrNull { it.id == mediaId }?.berkas ?: return@launch
            _state.update { it.copy(mengubahSuara = true) }
            val hasil = transkrip.ubah(simpanMedia.berkas(berkas))
            _state.update { it.copy(mengubahSuara = false) }
            when (hasil) {
                is HasilTranskrip.Teks -> if (ditutup) susulkan(hasil.isi) else ubah { it.copy(teks = gabungTeks(it.teks, hasil.isi)) }
                is HasilTranskrip.Gagal -> _state.update { it.copy(pesan = hasil.pesan) }
                HasilTranskrip.TidakDidukung -> _state.update { it.copy(pesan = "Suara tersimpan. Untuk menulis dengan suara, pakai tombol mikrofon di keyboard.") }
            }
        }
    }

    /** Layar sudah ditutup, jadi teksnya di sini bisa basi: tambahkan ke isi terbaru di basis data. */
    private suspend fun susulkan(teks: String) {
        repo.ambil(id)?.isi?.let { repo.simpan(it.copy(teks = gabungTeks(it.teks, teks))) }
    }

    fun tanyaIzin(mediaId: String) = _state.update { it.copy(tanyaIzin = mediaId) }

    fun mikrofonDitolak() = _state.update { it.copy(pesan = "Izin mikrofon belum diberikan. Kamu tetap bisa mengetik.") }

    fun pesanDibaca() = _state.update { it.copy(pesan = null) }

    private companion object {
        const val JEDA_SIMPAN_MS = 500L
    }
}
