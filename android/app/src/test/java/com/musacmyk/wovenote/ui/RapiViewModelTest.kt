package com.musacmyk.wovenote.ui

import com.musacmyk.wovenote.ai.Gaya
import com.musacmyk.wovenote.ai.HasilRapi
import com.musacmyk.wovenote.ai.Perapi
import com.musacmyk.wovenote.data.Db
import com.musacmyk.wovenote.data.Isi
import com.musacmyk.wovenote.data.Repo
import com.musacmyk.wovenote.data.dbUji
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class RapiViewModelTest {
    private lateinit var db: Db
    private var hasil: HasilRapi = HasilRapi.Teks("Sore tadi hujan.")
    private var panggilan = 0
    private val perapi = object : Perapi { override suspend fun rapikan(teks: String, gaya: Gaya): HasilRapi { panggilan++; delay(1_000); return hasil } }

    @Before fun siap() { db = dbUji(); db.dao().simpan(Isi(id = "a", tanggal = 1, teks = "td sore ujan", dibuat = 1, diubah = 1)) }
    @After fun tutup() = db.close()

    private fun isi() = db.dao().ambil("a")!!.isi
    private fun TestScope.vm() = RapiViewModel(Repo(db, File("x"), { 9L }, StandardTestDispatcher(testScheduler)), perapi, "a", this).also { runCurrent() }

    @Test fun hasil_tidak_disimpan_sebelum_dipakai() = runTest {
        val vm = vm(); vm.minta(Gaya.CERITA); advanceUntilIdle()
        assertEquals("Sore tadi hujan.", vm.state.value.hasil)
        assertNull(isi().cerita)
        vm.pakai(); advanceUntilIdle()
        assertEquals("Sore tadi hujan.", isi().cerita)
        assertEquals("td sore ujan", isi().teks)
        assertTrue(vm.state.value.selesai)
    }

    @Test fun suntingan_hasil_yang_disimpan() = runTest {
        val vm = vm(); vm.minta(Gaya.EJAAN); advanceUntilIdle()
        vm.ubahHasil("Suntinganku."); vm.pakai(); advanceUntilIdle()
        assertEquals("Suntinganku.", isi().cerita)
    }

    @Test fun gagal_tidak_mengubah_apa_pun() = runTest {
        hasil = HasilRapi.Gagal("Sibuk.")
        val vm = vm(); vm.minta(Gaya.CERITA); advanceUntilIdle()
        assertEquals("Sibuk.", vm.state.value.pesan)
        assertNull(vm.state.value.hasil); assertNull(isi().cerita)
    }

    @Test fun ketuk_dua_kali_hanya_satu_permintaan() = runTest {
        val vm = vm(); vm.minta(Gaya.CERITA); vm.minta(Gaya.CERITA); advanceUntilIdle()
        assertEquals(1, panggilan)
    }

    @Test fun buang_mengosongkan_hasil() = runTest {
        val vm = vm(); vm.minta(Gaya.CERITA); advanceUntilIdle(); vm.buang()
        assertNull(vm.state.value.hasil); assertNull(isi().cerita)
    }

    @Test fun hasil_tempelan_diperlakukan_sama() = runTest {
        val vm = vm(); vm.terimaTempelan("Bertemu di Solo dengan Budi."); runCurrent()
        assertEquals("Bertemu di Solo dengan Budi.", vm.state.value.hasil)
        assertEquals(listOf("Solo", "Budi"), vm.state.value.tambahan)
        vm.buang(); vm.terimaTempelan("  "); assertNull(vm.state.value.hasil)
        assertEquals("Belum ada teks yang disalin.", vm.state.value.pesan)
    }

    @Test fun tulisan_asli_yang_baru_diubah_tidak_ditimpa() = runTest {
        val vm = vm(); vm.minta(Gaya.CERITA); advanceUntilIdle()
        db.dao().simpan(isi().copy(teks = "asli baru")); vm.pakai(); advanceUntilIdle()
        assertEquals("asli baru", isi().teks)
    }
}
