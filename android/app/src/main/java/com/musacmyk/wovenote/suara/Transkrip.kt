package com.musacmyk.wovenote.suara

import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.system.Os
import android.system.OsConstants
import androidx.annotation.RequiresApi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File

sealed interface HasilTranskrip {
    data class Teks(val isi: String) : HasilTranskrip
    data object TidakDidukung : HasilTranskrip
    data class Gagal(val pesan: String) : HasilTranskrip
}

interface Transkrip {
    /** true jika rekaman bisa keluar dari HP untuk diubah menjadi teks. */
    suspend fun butuhIzinKirim(): Boolean
    suspend fun ubah(wav: File): HasilTranskrip
}

/** Memakai pengenal suara bawaan HP. Membaca dari berkas baru tersedia mulai Android 13. */
class TranskripAndroid(private val context: Context) : Transkrip {
    private var lokal: Boolean? = null

    override suspend fun butuhIzinKirim(): Boolean =
        Build.VERSION.SDK_INT >= 33 && !bisaLokal() && SpeechRecognizer.isRecognitionAvailable(context)

    override suspend fun ubah(wav: File): HasilTranskrip {
        if (Build.VERSION.SDK_INT < 33) return HasilTranskrip.TidakDidukung
        val diHp = bisaLokal()
        if (!diHp && !SpeechRecognizer.isRecognitionAvailable(context)) return HasilTranskrip.TidakDidukung
        return runCatching { kenali(wav, diHp) }.getOrElse { GAGAL }
    }

    @RequiresApi(33)
    private suspend fun bisaLokal(): Boolean = lokal ?: withContext(Dispatchers.Main) {
        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) return@withContext false
        val jawaban = CompletableDeferred<Boolean>()
        val pengenal = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
        try {
            pengenal.checkRecognitionSupport(niat(), context.mainExecutor, object : RecognitionSupportCallback {
                override fun onSupportResult(dukungan: RecognitionSupport) {
                    jawaban.complete(dukungan.installedOnDeviceLanguages.any { it.startsWith("id", true) || it.startsWith("in", true) })
                }
                override fun onError(kode: Int) { jawaban.complete(false) }
            })
            withTimeoutOrNull(3_000) { jawaban.await() } ?: false
        } catch (e: RuntimeException) {
            false
        } finally {
            pengenal.destroy()
        }
    }.also { lokal = it }

    @RequiresApi(33)
    private suspend fun kenali(wav: File, diHp: Boolean): HasilTranskrip = withContext(Dispatchers.Main) {
        ParcelFileDescriptor.open(wav, ParcelFileDescriptor.MODE_READ_ONLY).use { sumber ->
            Os.lseek(sumber.fileDescriptor, PANJANG_KEPALA_WAV.toLong(), OsConstants.SEEK_SET)
            val pengenal = if (diHp) SpeechRecognizer.createOnDeviceSpeechRecognizer(context) else SpeechRecognizer.createSpeechRecognizer(context)
            val selesai = CompletableDeferred<HasilTranskrip>()
            val bagian = mutableListOf<String>()
            fun tampung(b: Bundle?) { b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let(bagian::add) }
            fun hasil() = if (bagian.isEmpty()) GAGAL else HasilTranskrip.Teks(bagian.joinToString(" "))
            pengenal.setRecognitionListener(object : RecognitionListener {
                override fun onSegmentResults(b: Bundle) = tampung(b)
                override fun onEndOfSegmentedSession() { selesai.complete(hasil()) }
                override fun onResults(b: Bundle?) { tampung(b); selesai.complete(hasil()) }
                override fun onError(kode: Int) { selesai.complete(hasil()) }
                override fun onReadyForSpeech(b: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(v: Float) = Unit
                override fun onBufferReceived(b: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onPartialResults(b: Bundle?) = Unit
                override fun onEvent(jenis: Int, b: Bundle?) = Unit
            })
            try {
                pengenal.startListening(niat().apply {
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, sumber)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, LAJU_SUARA)
                    putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                    putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION, RecognizerIntent.EXTRA_AUDIO_SOURCE)
                })
                withTimeoutOrNull(240_000) { selesai.await() } ?: hasil()
            } finally {
                pengenal.destroy()
            }
        }
    }

    private fun niat() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")

    private companion object {
        val GAGAL = HasilTranskrip.Gagal("Suara tersimpan, tapi belum bisa diubah ke teks.")
    }
}
