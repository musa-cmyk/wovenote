package com.musacmyk.wovenote.terima

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat

private const val MAKS_TEKS = 100_000

/** Tulisan dan foto yang dibagikan aplikasi lain. */
data class Kiriman(val teks: String, val foto: List<Uri>) {
    val kosong get() = teks.isEmpty() && foto.isEmpty()
}

/** null kalau intent ini bukan kiriman. [paket] dipakai menolak berkas milik Wovenote sendiri. */
fun bacaKiriman(intent: Intent?, paket: String): Kiriman? {
    if (intent?.action == Intent.ACTION_PROCESS_TEXT) return Kiriman(rapikan(intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)), emptyList())
    val berkas = when (intent?.action) {
        Intent.ACTION_SEND -> listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        Intent.ACTION_SEND_MULTIPLE -> IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        else -> return null
    }
    val teks = rapikan(intent.getCharSequenceExtra(Intent.EXTRA_TEXT))
    val judul = rapikan(intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT))
    // Selain content:// ditolak supaya aplikasi lain tidak bisa menyuruh Wovenote membuka berkas privatnya sendiri.
    val aman = berkas.filter { it.scheme == ContentResolver.SCHEME_CONTENT && it.authority?.startsWith(paket) == false }
    return Kiriman(if (judul.isEmpty() || judul in teks) teks else "$judul\n$teks".trim(), if (intent.type?.startsWith("image/") == true) aman.distinct() else emptyList())
}

private fun rapikan(t: CharSequence?) = t?.toString().orEmpty().trim().take(MAKS_TEKS)
