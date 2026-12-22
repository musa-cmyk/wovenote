package com.musacmyk.wovenote.cadangan

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.Repo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.TimeUnit

enum class Bagian(val kunci: String, val nama: String, val mime: String) {
    TEKS("teks", "Wovenote-teks.json", "application/json"),
    MEDIA("media", "Wovenote-media.zip", "application/zip"),
}

data class StatusCadangan(
    val teksDipilih: Boolean = false,
    val mediaDipilih: Boolean = false,
    /** false jika penyedia berkas tidak memberi izin tetap, jadi cadangan hanya bisa lewat tombol. */
    val otomatis: Boolean = true,
    val terakhir: Long = 0,
    val gagal: String? = null,
    val bekerja: Boolean = false,
)

data class HasilPulih(val isi: Int, val media: Int, val mediaKurang: Int)

/** Menulis ke berkas yang dipilih pengguna (biasanya di Google Drive). Aplikasi ini sendiri tidak memakai internet. */
class Cadangan(private val context: Context, private val repo: Repo, private val folderMedia: File) {
    private val prefs = context.getSharedPreferences("cadangan", Context.MODE_PRIVATE)
    private val antre = Mutex()
    private val _status = MutableStateFlow(bacaStatus())
    val status: StateFlow<StatusCadangan> = _status

    private fun uri(b: Bagian) = prefs.getString("uri_${b.kunci}", null)?.let(Uri::parse)

    private fun bacaStatus(bekerja: Boolean = false) = StatusCadangan(
        uri(Bagian.TEKS) != null, uri(Bagian.MEDIA) != null, prefs.getBoolean("otomatis", true), prefs.getLong("terakhir", 0), prefs.getString("gagal", null), bekerja,
    )

    fun pilih(b: Bagian, baru: Uri) {
        val izin = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val tetap = runCatching { context.contentResolver.takePersistableUriPermission(baru, izin) }.isSuccess
        val lama = uri(b)
        if (lama != null && lama != baru) runCatching { context.contentResolver.releasePersistableUriPermission(lama, izin) }
        prefs.edit().putString("uri_${b.kunci}", baru.toString()).remove("sidik_${b.kunci}").putBoolean("otomatis", tetap && (b == Bagian.TEKS || prefs.getBoolean("otomatis", true))).apply()
        _status.value = bacaStatus()
    }

    /** true jika semua yang perlu ditulis sudah tertulis. */
    suspend fun jalankan(paksa: Boolean): Boolean = antre.withLock {
        val teks = uri(Bagian.TEKS) ?: return@withLock true
        _status.update { it.copy(bekerja = true) }
        try {
            withContext(Dispatchers.IO) {
                val c = repo.isiCadangan()
                if (c.isi.isEmpty()) return@withContext
                val sidikTeks = sidikCadangan(c)
                if (perluTulis(sidikTeks, prefs.getString("sidik_teks", null), c.isi.isEmpty(), paksa)) {
                    val data = tulisCadangan(c, System.currentTimeMillis()).toByteArray()
                    tulis(teks) { it.write(data) }
                    prefs.edit().putString("sidik_teks", sidikTeks).apply()
                }
                val media = uri(Bagian.MEDIA)
                val berkas = c.media.map { File(folderMedia, it.berkas) }.filter { it.isFile }.sortedBy { it.name }
                val sidikMedia = sidik(berkas.joinToString { "${it.name}:${it.length()}" })
                if (media != null && perluTulis(sidikMedia, prefs.getString("sidik_media", null), berkas.isEmpty(), paksa)) {
                    tulis(media) { tulisMedia(berkas, it) }
                    prefs.edit().putString("sidik_media", sidikMedia).apply()
                }
                prefs.edit().putLong("terakhir", System.currentTimeMillis()).remove("gagal").apply()
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val pesan = if (e is SecurityException || e is FileNotFoundException) "Berkas cadangan tidak bisa dibuka lagi. Pilih tempatnya sekali lagi." else "Cadangan terakhir gagal ditulis. Akan dicoba lagi."
            prefs.edit().putString("gagal", pesan).apply()
            false
        } finally {
            _status.value = bacaStatus()
        }
    }

    /** "t" mengosongkan berkas lama dulu, supaya sisa isi lama tidak tertinggal di belakang. */
    private fun tulis(uri: Uri, isi: (OutputStream) -> Unit) {
        val keluar = try {
            context.contentResolver.openOutputStream(uri, "wt")
        } catch (e: IllegalArgumentException) {
            context.contentResolver.openOutputStream(uri, "rwt")
        } catch (e: UnsupportedOperationException) {
            context.contentResolver.openOutputStream(uri, "rwt")
        } ?: throw IOException("Berkas tidak bisa dibuka")
        keluar.use(isi)
    }

    /** Teks selalu lebih dulu, karena daftar foto dan suara yang dibutuhkan ada di sana. */
    suspend fun pulihkan(pilihan: List<Uri>): HasilPulih = antre.withLock {
        withContext(Dispatchers.IO) {
            try {
                val (zip, teks) = pilihan.partition { u -> buka(u).use { it.read() == 'P'.code && it.read() == 'K'.code } }
                val cadangan = teks.map { u -> bacaCadangan(buka(u).use { it.readBytes().decodeToString() }) }
                val isi = cadangan.sumOf { repo.gabungkan(it) }
                fun kurang() = repo.namaMediaLangsung().filterNot { File(folderMedia, it).exists() }.toSet()
                val media = zip.sumOf { u -> buka(u).use { pulihkanMedia(it, folderMedia, kurang()) } }
                HasilPulih(isi, media, kurang().size)
            } catch (e: IOException) {
                throw CadanganSalah("Berkasnya tidak bisa dibaca. Pastikan internet menyala, lalu coba lagi.")
            } catch (e: SecurityException) {
                throw CadanganSalah("Berkasnya tidak bisa dibuka. Pilih sekali lagi.")
            }
        }
    }

    private fun buka(u: Uri) = context.contentResolver.openInputStream(u) ?: throw IOException("Berkas tidak bisa dibuka")

    /** KEEP: pekerjaan yang menunggu Wi-Fi membaca isi terbaru saat berjalan, jadi tidak perlu diganti. */
    fun jadwalkan() {
        val s = _status.value
        if (!s.teksDipilih || !s.otomatis) return
        val wifi = Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()
        val kerja = WorkManager.getInstance(context)
        kerja.enqueueUniqueWork("cadangan", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<PekerjaCadangan>().setConstraints(wifi).setInitialDelay(1, TimeUnit.MINUTES).build())
        kerja.enqueueUniquePeriodicWork("cadangan-harian", ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<PekerjaCadangan>(1, TimeUnit.DAYS).setConstraints(wifi).build())
    }
}

class PekerjaCadangan(context: Context, param: WorkerParameters) : CoroutineWorker(context, param) {
    override suspend fun doWork(): Result {
        val berhasil = (applicationContext as WovenoteApp).cadangan.jalankan(paksa = false)
        return if (berhasil || runAttemptCount >= 3) Result.success() else Result.retry()
    }
}
