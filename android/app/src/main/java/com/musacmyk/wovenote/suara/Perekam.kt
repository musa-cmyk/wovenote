package com.musacmyk.wovenote.suara

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

/** Merekam ke WAV sampai [berhenti], 3 menit, atau suara diambil alih (misalnya telepon masuk). */
class Perekam(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val utama = Handler(Looper.getMainLooper())
    private val _detik = MutableStateFlow(0)
    val detik: StateFlow<Int> = _detik
    /** Tanda jalan milik rekaman terakhir; tiap rekaman punya tandanya sendiri. */
    private var aktif: AtomicBoolean? = null

    /** [selesai] dipanggil tepat sekali di utas utama dengan panjang rekaman; 0 berarti gagal merekam. */
    @SuppressLint("MissingPermission") // Izin diperiksa layar Catat sebelum memanggil.
    fun mulai(berkas: File, selesai: (Int) -> Unit) {
        berhenti()
        val jalan = AtomicBoolean(true)
        aktif = jalan
        _detik.value = 0
        val fokus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setOnAudioFocusChangeListener({ if (it < 0) jalan.set(false) }, utama).build()
        audio.requestAudioFocus(fokus)
        thread(name = "perekam") {
            var sampel = 0L
            runCatching {
                val ukuran = maxOf(AudioRecord.getMinBufferSize(LAJU_SUARA, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), 6_400)
                val alat = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, LAJU_SUARA, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, ukuran)
                try {
                    check(alat.state == AudioRecord.STATE_INITIALIZED)
                    alat.startRecording()
                    val data = ShortArray(1_600)
                    PenulisWav(berkas).use { wav ->
                        while (jalan.get() && sampel < MAKS_DETIK * LAJU_SUARA) {
                            val n = alat.read(data, 0, data.size)
                            if (n <= 0) break
                            wav.tulis(data, n)
                            sampel += n
                            _detik.value = (sampel / LAJU_SUARA).toInt()
                        }
                    }
                } finally {
                    alat.release()
                }
            }
            audio.abandonAudioFocusRequest(fokus)
            val panjang = if (sampel == 0L) 0 else maxOf(1, (sampel / LAJU_SUARA).toInt())
            utama.post { selesai(panjang) }
        }
    }

    fun berhenti() {
        aktif?.set(false)
    }

    companion object {
        const val MAKS_DETIK = 180L
    }
}
