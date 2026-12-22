package com.musacmyk.wovenote.ai

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.net.URL

@RunWith(RobolectricTestRunner::class)
class PerapiTest {
    private val kiriman = mutableListOf<Triple<String, String, String>>()
    private var jawab: (Int) -> Balasan = { Balasan(200, sukses("Hasil rapi.")) }
    private fun sukses(teks: String, alasan: String = "STOP") =
        """{"candidates":[{"content":{"parts":[{"text":"pikiran","thought":true},{"text":${JSONObject.quote(teks)}}]},"finishReason":"$alasan"}]}"""
    private fun perapi(kunci: String? = "kunci-uji") = GeminiPerapi({ kunci }, { MODEL_BAWAAN }, jeda = 0) { url, k, isi -> kiriman += Triple(url, k, isi); jawab(kiriman.size) }
    private fun rapikan(teks: String = "td sore hujan", gaya: Gaya = Gaya.CERITA, kunci: String? = "kunci-uji") = runBlocking { perapi(kunci).rapikan(teks, gaya) }
    private fun pesan(kode: Int, isi: String = "{}"): String { jawab = { Balasan(kode, isi) }; return (rapikan() as HasilRapi.Gagal).pesan }

    @Test fun berhasil_mengambil_teks_tanpa_pikiran() = assertEquals(HasilRapi.Teks("Hasil rapi."), rapikan())

    @Test fun hanya_ke_gemini_dan_kunci_tidak_di_alamat() {
        rapikan()
        val (url, kunci, isi) = kiriman.single()
        assertEquals("https", URL(url).protocol)
        assertEquals("generativelanguage.googleapis.com", URL(url).host)
        assertTrue(url.endsWith("/models/$MODEL_BAWAAN:generateContent"))
        assertEquals("kunci-uji", kunci)
        assertFalse(url.contains("kunci-uji") || isi.contains("kunci-uji"))
    }

    @Test fun permintaan_memuat_aturan_dan_catatan_saja() {
        rapikan("istri ketawa \"haha\"")
        val o = JSONObject(kiriman.single().third)
        val aturan = o.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text")
        assertTrue(aturan.contains("Jangan menambah orang, tempat, percakapan, perasaan, atau kejadian"))
        assertTrue(o.getJSONArray("contents").getJSONObject(0).getJSONArray("parts").getJSONObject(0).getString("text").contains("istri ketawa \"haha\""))
        assertEquals(1, o.getJSONArray("contents").length())
    }

    @Test fun tiap_gaya_punya_perintah_sendiri() = assertEquals(3, Gaya.entries.map { perintah(it) }.toSet().size)

    @Test fun kesalahan_dijelaskan_dengan_bahasa_biasa() {
        assertEquals("Key Gemini tidak dikenali. Periksa lagi di Pengaturan.", pesan(400, """{"error":{"message":"API key not valid. Please pass a valid API key."}}"""))
        assertEquals("Permintaan ditolak Gemini. Coba lagi, atau pakai tombol Bagikan.", pesan(400))
        assertEquals("Saldo Gemini habis. Isi lagi di Google AI Studio.", pesan(402))
        assertEquals("Key ini tidak diizinkan memakai Gemini. Periksa key dan penagihannya di Google AI Studio.", pesan(403))
        assertEquals("Model AI ini sudah tidak tersedia. Pilih model lain di Pengaturan.", pesan(404))
        assertEquals("Batas pemakaian Gemini sedang tercapai. Coba lagi nanti.", pesan(429))
        assertEquals("Gemini sedang sibuk. Coba lagi sebentar lagi.", pesan(503))
    }

    @Test fun sibuk_dicoba_sekali_lagi() {
        jawab = { if (it == 1) Balasan(503, "") else Balasan(200, sukses("ok")) }
        assertEquals(HasilRapi.Teks("ok"), rapikan())
        assertEquals(2, kiriman.size)
    }

    @Test fun tanpa_internet() {
        jawab = { throw IOException("x") }
        assertEquals("Tidak bisa terhubung ke Gemini. Periksa internetmu.", (rapikan() as HasilRapi.Gagal).pesan)
    }

    @Test fun tanpa_kunci_atau_terlalu_panjang_tidak_mengirim() {
        assertEquals("Key Gemini belum dipasang.", (rapikan(kunci = null) as HasilRapi.Gagal).pesan)
        assertTrue(rapikan("x".repeat(20_001)) is HasilRapi.Gagal)
        assertTrue(rapikan("  ") is HasilRapi.Gagal)
        assertEquals(0, kiriman.size)
    }

    @Test fun jawaban_terpotong_atau_kosong_tidak_dipakai() {
        jawab = { Balasan(200, sukses("Setengah cer", "MAX_TOKENS")) }
        assertEquals("Hasilnya terpotong, jadi tidak dipakai. Coba bagi tulisannya.", (rapikan() as HasilRapi.Gagal).pesan)
        for (isi in listOf("""{"promptFeedback":{"blockReason":"SAFETY"}}""", """{"candidates":[{"finishReason":"SAFETY"}]}""", "bukan json", sukses("  ")))
            assertEquals("Gemini tidak memberi hasil untuk tulisan ini.", pesan(200, isi))
    }

    @Test fun pembungkus_dibuang() {
        assertEquals("Isi", rapikanJawaban("```\nIsi\n```"))
        assertEquals("Isi", rapikanJawaban("\"Isi\""))
        assertEquals("\"Hai,\" katanya. \"Pulang?\"", rapikanJawaban("\"Hai,\" katanya. \"Pulang?\""))
    }

    @Test fun tambahan_yang_perlu_diperiksa() {
        val asli = "td sore ujan, neduh di warung bu tini, istri ketawa gara2 sandalku putus jam 5"
        assertEquals(emptyList<String>(), tambahan(asli, "Sore tadi hujan. Kami berteduh di warung Bu Tini. Pukul 5, istriku tertawa."))
        assertEquals(listOf("Budi", "2019"), tambahan(asli, "Kami bertemu Budi di sana. Itu tahun 2019, dan Budi senang."))
        assertEquals(listOf("kalimat percakapan"), tambahan(asli, "Istriku berkata, \"lucu sekali\"."))
        assertEquals(emptyList<String>(), tambahan("kata dia \"lucu\"", "Dia berkata, \"Lucu.\""))
    }

    @Test fun teks_bagikan_memuat_aturan_dan_catatan() {
        val t = teksBagikan("td hujan", Gaya.EJAAN)
        assertTrue(t.contains("td hujan") && t.contains(perintah(Gaya.EJAAN)))
    }
}
