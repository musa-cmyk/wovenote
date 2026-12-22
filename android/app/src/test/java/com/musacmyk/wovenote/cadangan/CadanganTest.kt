package com.musacmyk.wovenote.cadangan

import com.musacmyk.wovenote.data.Butir
import com.musacmyk.wovenote.data.Db
import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Label
import com.musacmyk.wovenote.data.Media
import com.musacmyk.wovenote.data.Repo
import com.musacmyk.wovenote.data.dbUji
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
class CadanganTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var dbA: Db
    private lateinit var dbB: Db
    private lateinit var a: Repo
    private lateinit var b: Repo
    private var jam = 100L
    private val foto = "11111111-1111-1111-1111-111111111111.jpg"

    @Before fun siap() {
        dbA = dbUji(); dbB = dbUji()
        a = Repo(dbA, tmp.newFolder("a"), { jam }); b = Repo(dbB, tmp.newFolder("b"), { jam })
    }

    @After fun tutup() { dbA.close(); dbB.close() }

    private suspend fun Repo.tulis(id: String, teks: String, jenis: Jenis = Jenis.CERITA) = simpan(Isi(id = id, jenis = jenis, tanggal = 20_000, teks = teks, dibuat = 5, diubah = 0))
    private suspend fun salinKeB() = b.gabungkan(bacaCadangan(tulisCadangan(a.isiCadangan(), 1)))
    private suspend fun isiLengkap() {
        a.tulis("1", "hujan \"deras\"\n\\ emoji 🌧️")
        a.simpan(a.ambil("1")!!.isi.copy(judul = "Hujan", cerita = "rapi"))
        a.tulis("2", "", Jenis.CEKLIS)
        a.aturButir("2", listOf(Butir("x", "2", "susu", true, 0), Butir("y", "2", "roti", false, 1)))
        a.simpanLabel(Label("k", "Keluarga")); a.aturLabel("1", setOf("k"))
        a.tambahMedia(Media("m", "1", "foto", foto, 0, 9))
        a.tulis("3", "dibuang"); a.keSampah("3")
    }

    @Test fun pulih_di_hp_baru_sama_persis() = runBlocking {
        isiLengkap()
        assertEquals(3, salinKeB())
        listOf("1", "2", "3").forEach { assertEquals(a.ambil(it), b.ambil(it)) }
    }

    @Test fun pulih_dua_kali_tidak_menggandakan() = runBlocking {
        isiLengkap(); salinKeB()
        assertEquals(0, salinKeB())
        assertEquals(3, b.isiCadangan().isi.size)
    }

    @Test fun versi_hp_yang_lebih_baru_dipertahankan() = runBlocking {
        a.tulis("1", "lama"); jam = 200; b.tulis("1", "baru di HP")
        salinKeB()
        assertEquals("baru di HP", b.ambil("1")!!.isi.teks)
        assertEquals(1, b.isiCadangan().isi.size)
    }

    @Test fun versi_hp_yang_lebih_lama_disimpan_terpisah() = runBlocking {
        b.tulis("1", "tulisan HP"); jam = 200; a.tulis("1", "tulisan cadangan")
        salinKeB()
        assertEquals("tulisan cadangan", b.ambil("1")!!.isi.teks)
        val lain = b.isiCadangan().isi.single { it.id != "1" }
        assertEquals("tulisan HP", lain.teks)
        assertEquals("(versi HP ini)", lain.judul)
    }

    @Test fun label_bernama_sama_disatukan() = runBlocking {
        a.tulis("1", "x"); a.simpanLabel(Label("a1", "Sekolah")); a.aturLabel("1", setOf("a1"))
        b.tulis("9", "y"); b.simpanLabel(Label("b1", "sekolah"))
        salinKeB()
        assertEquals(listOf("b1"), b.ambil("1")!!.label.map { it.id })
    }

    @Test fun nama_label_yang_diganti_ikut_pulih() = runBlocking {
        a.simpanLabel(Label("awal", "Rumah")); a.tulis("1", "x")
        b.simpanLabel(Label("awal", "Keluarga"))
        salinKeB()
        assertEquals(listOf("Rumah"), b.isiCadangan().label.map { it.nama })
    }

    @Test fun berkas_asing_ditolak_dengan_jelas() {
        for (s in listOf("", "bukan json", "{}", "[]", "{\"app\":\"lain\",\"format\":1}"))
            assertEquals("Berkas ini bukan cadangan Wovenote.", assertThrows(CadanganSalah::class.java) { bacaCadangan(s) }.message)
        assertEquals("Cadangan ini dibuat oleh Wovenote yang lebih baru. Perbarui aplikasinya dulu.",
            assertThrows(CadanganSalah::class.java) { bacaCadangan("{\"app\":\"wovenote\",\"format\":99}") }.message)
    }

    @Test fun cadangan_terpotong_tidak_mengubah_apa_pun() = runBlocking {
        isiLengkap()
        val teks = tulisCadangan(a.isiCadangan(), 1)
        assertThrows(CadanganSalah::class.java) { bacaCadangan(teks.dropLast(40)) }
        assertTrue(b.isiCadangan().isi.isEmpty())
    }

    @Test fun media_pulih_sama_persis() {
        val asal = tmp.newFolder("asal"); val tujuan = tmp.newFolder("tujuan")
        val data = ByteArray(70_000) { (it * 7).toByte() }
        File(asal, foto).writeBytes(data)
        val zip = ByteArrayOutputStream().also { tulisMedia(listOf(File(asal, foto), File(asal, "hilang.jpg")), it) }.toByteArray()
        assertEquals(1, pulihkanMedia(zip.inputStream(), tujuan, setOf(foto)))
        assertTrue(data.contentEquals(File(tujuan, foto).readBytes()))
        assertEquals(0, pulihkanMedia(zip.inputStream(), tujuan, setOf(foto)))
    }

    @Test fun zip_jahat_tidak_menulis_ke_luar_folder() {
        val tujuan = tmp.newFolder("aman")
        val zip = ByteArrayOutputStream().also { o -> ZipOutputStream(o).use { z -> z.putNextEntry(ZipEntry("../jahat.jpg")); z.write(1); z.closeEntry() } }.toByteArray()
        assertEquals(0, pulihkanMedia(zip.inputStream(), tujuan, setOf("../jahat.jpg", foto)))
        assertFalse(File(tujuan.parentFile, "jahat.jpg").exists())
    }

    @Test fun zip_terpotong_memulihkan_yang_utuh_saja() {
        val asal = tmp.newFolder("p"); val tujuan = tmp.newFolder("q")
        val dua = foto.replace('1', '2')
        File(asal, foto).writeBytes(ByteArray(5_000) { 1 }); File(asal, dua).writeBytes(ByteArray(5_000) { it.toByte() })
        val zip = ByteArrayOutputStream().also { tulisMedia(listOf(File(asal, foto), File(asal, dua)), it) }.toByteArray()
        assertEquals(1, pulihkanMedia(zip.copyOf(8_000).inputStream(), tujuan, setOf(foto, dua)))
        assertEquals(listOf(foto), tujuan.list()!!.toList())
    }

    @Test fun menambah_dan_menghapus_foto_dihitung_perubahan() = runBlocking {
        a.tulis("1", "x"); val awal = sidikCadangan(a.isiCadangan())
        assertEquals(awal, sidikCadangan(a.isiCadangan()))
        jam = 300; a.tambahMedia(Media("m", "1", "foto", foto, 0, 9))
        assertEquals(300L, a.ambil("1")!!.isi.diubah)
        jam = 400; a.hapusMedia("m")
        assertEquals(400L, a.ambil("1")!!.isi.diubah)
        assertFalse(awal == sidikCadangan(a.isiCadangan()))
    }

    @Test fun kapan_harus_menulis() {
        assertTrue(perluTulis(sidik = "a", terakhir = null, kosong = false, paksa = false))
        assertFalse(perluTulis("a", "a", kosong = false, paksa = false))
        assertTrue(perluTulis("a", "a", kosong = false, paksa = true))
        assertFalse("isi kosong tidak menimpa cadangan", perluTulis("b", "a", kosong = true, paksa = false))
        assertFalse(perluTulis("b", "a", kosong = true, paksa = true))
    }
}
