package com.musacmyk.wovenote

import android.app.Application
import com.musacmyk.wovenote.ai.GeminiPerapi
import com.musacmyk.wovenote.ai.KunciAi
import com.musacmyk.wovenote.ai.Perapi
import com.musacmyk.wovenote.cadangan.Cadangan
import com.musacmyk.wovenote.data.Db
import com.musacmyk.wovenote.data.Repo
import com.musacmyk.wovenote.kunci.AturanKunci
import com.musacmyk.wovenote.media.SimpanMedia
import com.musacmyk.wovenote.standar.Standar
import com.musacmyk.wovenote.suara.Perekam
import com.musacmyk.wovenote.suara.Transkrip
import com.musacmyk.wovenote.suara.TranskripAndroid
import com.musacmyk.wovenote.suara.perbaikiWav
import com.musacmyk.wovenote.ui.CatatViewModel
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class WovenoteApp : Application() {
    /** Hidup selama aplikasi hidup, supaya simpan tidak batal ketika layar ditutup. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val media by lazy { SimpanMedia(File(filesDir, "media").apply { mkdirs() }) }
    val repo by lazy { Repo(Db.buka(this), media.folder, System::currentTimeMillis) }
    val pengaturan by lazy { Pengaturan(this) }
    val aturanKunci by lazy { AturanKunci(pengaturan.kunci) }
    val perekam by lazy { Perekam(this) }
    val cadangan by lazy { Cadangan(this, repo, media.folder) }
    val kunciAi by lazy { KunciAi(this) }
    val perapi: Perapi by lazy { GeminiPerapi(kunciAi::ambil, { pengaturan.modelAi }) }
    val transkrip: Transkrip by lazy { TranskripAndroid(this) }

    override fun onCreate() {
        super.onCreate()
        Standar.init(this)
        scope.launch {
            val suara = repo.berkasSuara()
            withContext(Dispatchers.IO) { suara.forEach { runCatching { perbaikiWav(it) } } }
            repo.bersihkanSampah()
        }
    }

    fun catatVm(idIsi: String?) = CatatViewModel(repo, media, LocalDate::now, idIsi, transkrip, scope) { Standar.recordSuccess() }
}
