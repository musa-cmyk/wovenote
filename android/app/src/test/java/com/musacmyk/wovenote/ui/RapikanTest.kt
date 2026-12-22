package com.musacmyk.wovenote.ui

import com.musacmyk.wovenote.data.Db
import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Label
import com.musacmyk.wovenote.data.Repo
import com.musacmyk.wovenote.data.dbUji
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class RapikanTest {
    private lateinit var db: Db
    private lateinit var repo: Repo
    private lateinit var vm: RapikanViewModel
    private val scope = CoroutineScope(Job() + Dispatchers.Default)

    @Before fun siap(): Unit = runBlocking {
        db = dbUji(); repo = Repo(db, File("tidak-dipakai"), { 1L })
        listOf("a", "b", "c").forEach { repo.simpan(Isi(id = it, tanggal = 1, teks = it, dibuat = 1, diubah = 0)) }
        repo.simpanLabel(Label("k", "Keluarga"))
        vm = RapikanViewModel(repo, scope)
        tunggu(3)
        Unit
    }

    @After fun tutup() { scope.cancel(); db.close() }

    private suspend fun tunggu(jumlah: Int) = withTimeout(5_000) { vm.antrean.first { it?.size == jumlah } }

    @Test fun pilih_memindahkan_dari_antrean() = runBlocking {
        vm.pilih("a", Jenis.CERITA, setOf("k")).join()
        tunggu(2)
        assertEquals(Jenis.CERITA, repo.ambil("a")!!.isi.jenis)
        assertEquals(listOf("Keluarga"), repo.ambil("a")!!.label.map { it.nama })
    }

    @Test fun urungkan_mengembalikan_pilihan() = runBlocking {
        vm.pilih("a", Jenis.CEKLIS, setOf("k")).join()
        vm.urungkan().join()
        tunggu(3)
        assertEquals(Jenis.BARU, repo.ambil("a")!!.isi.jenis)
        assertEquals("a", repo.ambil("a")!!.isi.teks)
        assertTrue(repo.ambil("a")!!.label.isEmpty())
    }

    @Test fun lewati_tidak_mengubah_apa_pun() = runBlocking {
        vm.lewati("a")
        tunggu(2)
        assertEquals(Jenis.BARU, repo.ambil("a")!!.isi.jenis)
    }
}
