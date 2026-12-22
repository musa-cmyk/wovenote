package com.musacmyk.wovenote.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class RepoTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var db: Db
    private lateinit var repo: Repo
    private var sekarang = 100L
    private val hari = 86_400_000L

    @Before fun siap() {
        db = dbUji()
        repo = Repo(db, tmp.root, { sekarang })
    }

    @After fun tutup() = db.close()

    private suspend fun buat(id: String, tanggal: Long = 1, teks: String = "x", jenis: Jenis = Jenis.CATATAN, dibuat: Long = 1) =
        repo.simpan(Isi(id = id, jenis = jenis, tanggal = tanggal, teks = teks, dibuat = dibuat, diubah = 0))

    private suspend fun ambil(id: String) = repo.ambil(id)!!

    @Test fun daftar_terbaru_di_atas() = runBlocking {
        buat("a", 10); buat("b", 12, dibuat = 1); buat("c", 11); buat("d", 12, dibuat = 5)
        assertEquals(listOf("d", "b", "c", "a"), repo.daftar(setOf(Jenis.CATATAN)).first().map { it.isi.id })
    }

    @Test fun simpan_mengisi_waktu_ubah() = runBlocking {
        sekarang = 500
        val hasil = buat("a", dibuat = 7)
        assertEquals(500L, hasil.diubah)
        assertEquals(7L, ambil("a").isi.dibuat)
    }

    @Test fun jadi_ceklis_memecah_baris() = runBlocking {
        buat("a", teks = "susu\n\n telur ")
        repo.ubahJenis("a", Jenis.CEKLIS)
        assertEquals(listOf("susu", "telur"), ambil("a").butir.map { it.teks })
        assertEquals("susu\n\n telur ", ambil("a").isi.teks)
    }

    @Test fun ceklis_kembali_ke_catatan_utuh() = runBlocking {
        buat("a", teks = "susu\ntelur")
        repo.ubahJenis("a", Jenis.CEKLIS)
        val awal = ambil("a").butir
        repo.aturButir("a", listOf(awal[0].copy(selesai = true), awal[1], Butir("r", "a", "roti", false, 2)))
        repo.ubahJenis("a", Jenis.CATATAN)
        assertEquals("susu\ntelur\n\n- [x] susu\n- [ ] roti", ambil("a").isi.teks)
        repo.ubahJenis("a", Jenis.CEKLIS)
        assertEquals(listOf("susu" to true, "telur" to false, "roti" to false), ambil("a").butir.map { it.teks to it.selesai })
        repo.ubahJenis("a", Jenis.CATATAN)
        assertEquals("susu\ntelur\n\n- [x] susu\n- [ ] roti", ambil("a").isi.teks)
    }

    @Test fun cari_semua_tempat() = runBlocking {
        buat("teks", teks = "beli susu")
        repo.simpan(Isi(id = "judul", tanggal = 1, judul = "Susu pagi", dibuat = 1, diubah = 0))
        buat("butir", teks = "")
        repo.aturButir("butir", listOf(Butir("b1", "butir", "susu kotak", false, 0)))
        buat("label", teks = "")
        assertTrue(repo.simpanLabel(Label("l", "Persusuan")))
        repo.aturLabel("label", setOf("l"))
        buat("lain", teks = "roti")
        assertEquals(setOf("teks", "judul", "butir", "label"), repo.cari("SUSU").first().map { it.isi.id }.toSet())
    }

    @Test fun cari_tanda_persen_apa_adanya() = runBlocking {
        buat("a", teks = "nilai 100%"); buat("b", teks = "nilai 1000")
        assertEquals(listOf("a"), repo.cari("100%").first().map { it.isi.id })
    }

    @Test fun cari_tidak_menampilkan_sampah() = runBlocking {
        buat("a", teks = "susu"); repo.keSampah("a")
        assertTrue(repo.cari("susu").first().isEmpty())
    }

    @Test fun label_kembar_ditolak() = runBlocking {
        assertTrue(repo.simpanLabel(Label("1", "Sekolah")))
        assertFalse(repo.simpanLabel(Label("2", " sekolah ")))
        assertFalse(repo.simpanLabel(Label("3", "  ")))
        assertTrue(repo.simpanLabel(Label("1", "SEKOLAH")))
    }

    @Test fun hapus_label_isi_tetap() = runBlocking {
        buat("a"); repo.simpanLabel(Label("1", "Ide")); repo.aturLabel("a", setOf("1"))
        repo.hapusLabel("1")
        assertEquals("x", ambil("a").isi.teks)
        assertTrue(ambil("a").label.isEmpty())
    }

    private suspend fun lengkap(): File {
        buat("a", teks = "kenangan")
        val berkas = File(tmp.root, "f.jpg").apply { writeText("foto") }
        repo.tambahMedia(Media("m", "a", "foto", "f.jpg", 0, 1))
        repo.aturButir("a", listOf(Butir("b", "a", "satu", true, 0)))
        repo.simpanLabel(Label("1", "Ide")); repo.aturLabel("a", setOf("1"))
        return berkas
    }

    @Test fun pulihkan_mengembalikan_utuh() = runBlocking {
        lengkap()
        val asli = ambil("a")
        repo.keSampah("a")
        assertTrue(repo.daftar(setOf(Jenis.CATATAN)).first().isEmpty())
        assertEquals(1, repo.sampah().first().size)
        repo.pulihkan("a")
        assertEquals(asli, ambil("a"))
    }

    @Test fun sampah_29_hari_belum_dihapus() = runBlocking {
        buat("a"); repo.keSampah("a"); sekarang += 29 * hari
        assertEquals(0, repo.bersihkanSampah())
    }

    @Test fun sampah_30_hari_dihapus_dengan_berkas() = runBlocking {
        val berkas = lengkap()
        repo.keSampah("a"); sekarang += 30 * hari
        assertEquals(1, repo.bersihkanSampah())
        assertEquals(null, repo.ambil("a"))
        assertFalse(berkas.exists())
    }
}
