package com.musacmyk.wovenote.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

const val MODEL_BAWAAN = "gemini-3.5-flash-lite"
val PILIHAN_MODEL = listOf(MODEL_BAWAAN to "Hemat", "gemini-3.8-flash" to "Lebih teliti, lebih mahal")
const val MAKS_HURUF = 20_000
private const val ALAMAT = "https://generativelanguage.googleapis.com/v1beta/models/"

sealed interface HasilRapi {
    data class Teks(val isi: String) : HasilRapi
    data class Gagal(val pesan: String) : HasilRapi
}

interface Perapi {
    suspend fun rapikan(teks: String, gaya: Gaya): HasilRapi
}

class Balasan(val kode: Int, val isi: String)

/** Hanya mengirim aturan dan teks yang diminta. Tidak ada foto, suara, judul, tanggal, atau catatan lain. */
class GeminiPerapi(
    private val kunci: () -> String?,
    private val model: () -> String,
    private val jeda: Long = 2_000,
    private val kirim: suspend (url: String, kunci: String, isi: String) -> Balasan = ::kirimHttps,
) : Perapi {
    override suspend fun rapikan(teks: String, gaya: Gaya): HasilRapi {
        val k = kunci()?.takeIf { it.isNotBlank() } ?: return HasilRapi.Gagal("Key Gemini belum dipasang.")
        if (teks.isBlank()) return HasilRapi.Gagal("Belum ada tulisan untuk dirapikan.")
        if (teks.length > MAKS_HURUF) return HasilRapi.Gagal("Tulisannya terlalu panjang untuk sekali rapikan. Coba bagi dua.")
        fun bagian(t: String) = JSONArray().put(JSONObject().put("text", t))
        val isi = JSONObject().put("systemInstruction", JSONObject().put("parts", bagian(perintah(gaya))))
            .put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", bagian(bungkusCatatan(teks)))))
            .put("generationConfig", JSONObject().put("maxOutputTokens", 16_384)).toString()
        val url = ALAMAT + model() + ":generateContent"
        return try {
            var b = kirim(url, k, isi)
            if (b.kode == 408 || b.kode >= 500) {
                delay(jeda)
                b = kirim(url, k, isi)
            }
            if (b.kode == 200) baca(b.isi) else HasilRapi.Gagal(pesanSalah(b))
        } catch (e: IOException) {
            HasilRapi.Gagal("Tidak bisa terhubung ke Gemini. Periksa internetmu.")
        }
    }

    private fun baca(isi: String): HasilRapi {
        val kosong = HasilRapi.Gagal("Gemini tidak memberi hasil untuk tulisan ini.")
        return try {
            val c = JSONObject(isi).optJSONArray("candidates")?.optJSONObject(0) ?: return kosong
            if (c.optString("finishReason") == "MAX_TOKENS") return HasilRapi.Gagal("Hasilnya terpotong, jadi tidak dipakai. Coba bagi tulisannya.")
            val bagian = c.optJSONObject("content")?.optJSONArray("parts") ?: return kosong
            val teks = (0 until bagian.length()).map { bagian.getJSONObject(it) }.filterNot { it.optBoolean("thought") }.joinToString("") { it.optString("text") }
            rapikanJawaban(teks).takeIf { it.isNotBlank() }?.let(HasilRapi::Teks) ?: kosong
        } catch (e: JSONException) {
            kosong
        }
    }

    private fun pesanSalah(b: Balasan) = when {
        b.kode == 401 || (b.kode == 400 && b.isi.contains("API key", ignoreCase = true)) -> "Key Gemini tidak dikenali. Periksa lagi di Pengaturan."
        b.kode == 402 -> "Saldo Gemini habis. Isi lagi di Google AI Studio."
        b.kode == 403 -> "Key ini tidak diizinkan memakai Gemini. Periksa key dan penagihannya di Google AI Studio."
        b.kode == 404 -> "Model AI ini sudah tidak tersedia. Pilih model lain di Pengaturan."
        b.kode == 429 -> "Batas pemakaian Gemini sedang tercapai. Coba lagi nanti."
        b.kode == 408 || b.kode >= 500 -> "Gemini sedang sibuk. Coba lagi sebentar lagi."
        else -> "Permintaan ditolak Gemini. Coba lagi, atau pakai tombol Bagikan."
    }
}

private suspend fun kirimHttps(url: String, kunci: String, isi: String): Balasan = withContext(Dispatchers.IO) {
    val c = URL(url).openConnection() as HttpURLConnection
    try {
        c.requestMethod = "POST"
        c.connectTimeout = 15_000
        c.readTimeout = 60_000
        c.instanceFollowRedirects = false
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        c.setRequestProperty("x-goog-api-key", kunci)
        c.outputStream.use { it.write(isi.toByteArray()) }
        val kode = c.responseCode
        Balasan(kode, (if (kode in 200..299) c.inputStream else c.errorStream)?.use { it.readBytes().decodeToString() }.orEmpty())
    } finally {
        c.disconnect()
    }
}
