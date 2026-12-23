package com.musacmyk.wovenote.ui

import com.musacmyk.wovenote.data.Db
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Repo
import com.musacmyk.wovenote.data.dbUji
import com.musacmyk.wovenote.media.SimpanMedia
import com.musacmyk.wovenote.suara.HasilTranskrip
import com.musacmyk.wovenote.suara.Transkrip
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CatatViewModelTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var db: Db
    private var isiBaru = 0
    private var tundaTranskrip = 0L
    private var hasil: HasilTranskrip = HasilTranskrip.TidakDidukung
    private val transkrip = object : Transkrip {
        override suspend fun butuhIzinKirim() = false
        override suspend fun ubah(wav: File): HasilTranskrip { delay(tundaTranskrip); return hasil }
    }

    @Before fun siap() { db = dbUji() }
    @After fun tutup() = db.close()

    private fun semua(): List<IsiLengkap> = db.dao().daftarLangsung()

    private fun TestScope.vm(id: String? = null): CatatViewModel {
        val io = StandardTestDispatcher(testScheduler)
        return CatatViewModel(Repo(db, tmp.root, { 1L }, io), SimpanMedia(tmp.root), { LocalDate.of(2026, 12, 22) }, id, transkrip, this, io) { isiBaru++ }
    }

    private fun foto(isi: String?) = SumberFoto("jpg") { isi?.byteInputStream() }

    @Test fun mengetik_tersimpan_setelah_500_ms() = runTest {
        val vm = vm(); vm.ubahTeks("hujan")
        advanceTimeBy(499); runCurrent()
        assertEquals(0, semua().size)
        advanceTimeBy(1); runCurrent()
        assertEquals("hujan", semua().single().isi.teks)
        assertEquals(Jenis.BARU, semua().single().isi.jenis)
        assertEquals(LocalDate.of(2026, 12, 22).toEpochDay(), semua().single().isi.tanggal)
        assertTrue(vm.state.value.tersimpan)
    }

    @Test fun mengetik_terus_hanya_satu_isi() = runTest {
        val vm = vm()
        repeat(5) { vm.ubahTeks("versi $it"); advanceTimeBy(600) }
        advanceUntilIdle()
        assertEquals("versi 4", semua().single().isi.teks)
    }

    @Test fun kiriman_dari_aplikasi_lain_tersimpan() = runTest {
        val vm = vm(); vm.terima("di pantai", listOf(foto("a"), foto("b")), lebih = 3)
        assertEquals(1, vm.state.value.menyalin)
        advanceUntilIdle()
        assertEquals("di pantai", semua().single().isi.teks); assertEquals(2, semua().single().media.size)
        assertEquals(0, vm.state.value.menyalin); assertEquals("Hanya 2 foto pertama yang diambil.", vm.state.value.pesan)
    }

    @Test fun kiriman_tak_dikenal_tidak_membuat_catatan() = runTest {
        val vm = vm(); vm.terima("", emptyList(), 0); vm.tutup(); advanceUntilIdle()
        assertEquals(0, semua().size); assertTrue(vm.state.value.pesan!!.startsWith("Yang dibagikan"))
    }

    @Test fun isi_baru_dihitung_sekali() = runTest {
        val vm = vm(); vm.ubahTeks("a"); advanceUntilIdle(); vm.ubahTeks("ab"); advanceUntilIdle()
        assertEquals(1, isiBaru)
        vm(semua().single().isi.id).also { runCurrent() }.ubahTeks("abc"); advanceUntilIdle()
        assertEquals(1, isiBaru)
    }

    @Test fun kosong_tidak_disimpan() = runTest {
        val vm = vm(); vm.simpanSekarang(); advanceUntilIdle()
        vm.ubahTeks("  \n "); vm.simpanSekarang(); advanceUntilIdle()
        assertEquals(0, semua().size)
    }

    @Test fun foto_saja_cukup_untuk_menyimpan() = runTest {
        vm().tambahFoto(listOf(foto("a"))); advanceUntilIdle()
        assertEquals(1, semua().single().media.size)
    }

    @Test fun satu_foto_gagal_yang_lain_tetap() = runTest {
        val vm = vm(); vm.ubahTeks("liburan")
        vm.tambahFoto(listOf(foto("a"), foto(null), foto("b"))); advanceUntilIdle()
        assertEquals(2, semua().single().media.size)
        assertEquals("liburan", semua().single().isi.teks)
        assertEquals("1 foto tidak bisa disimpan.", vm.state.value.pesan)
    }

    @Test fun semua_foto_gagal_tidak_membuat_isi_kosong() = runTest {
        vm().tambahFoto(listOf(foto(null))); advanceUntilIdle()
        assertEquals(0, semua().size)
    }

    @Test fun membuka_lagi_melanjutkan() = runTest {
        vm().ubahTeks("awal"); advanceUntilIdle()
        val id = semua().single().isi.id
        db.dao().simpan(semua().single().isi.copy(jenis = Jenis.CERITA))
        val lagi = vm(id); advanceUntilIdle()
        assertEquals("awal", lagi.state.value.teks)
        lagi.ubahTeks("awal lanjut"); advanceUntilIdle()
        assertEquals("awal lanjut", semua().single().isi.teks)
        assertEquals(Jenis.CERITA, semua().single().isi.jenis)
    }

    private fun TestScope.rekam(vm: CatatViewModel) {
        var id = ""
        vm.mulaiRekam { mediaId, berkas -> id = mediaId; berkas.writeText("suara") }
        advanceUntilIdle()
        vm.selesaiRekam(id, 3, ubahKeTeks = true)
        advanceUntilIdle()
    }

    @Test fun transkrip_berhasil_digabung() = runTest {
        hasil = HasilTranskrip.Teks("hujan")
        val vm = vm(); vm.ubahTeks("Sore tadi"); rekam(vm)
        assertEquals("Sore tadi\n\nhujan", semua().single().isi.teks)
        assertEquals("suara", semua().single().media.single().jenis)
    }

    @Test fun transkrip_selesai_setelah_ditutup_tidak_menimpa_suntingan_baru() = runTest {
        hasil = HasilTranskrip.Teks("hujan")
        tundaTranskrip = 10_000
        val lama = vm(); lama.ubahTeks("awal"); advanceUntilIdle()
        var id = ""
        lama.mulaiRekam { mediaId, berkas -> id = mediaId; berkas.writeText("suara") }
        advanceTimeBy(100); runCurrent()
        lama.selesaiRekam(id, 3, ubahKeTeks = true); runCurrent()
        lama.tutup(); runCurrent()
        val baru = vm(semua().single().isi.id); runCurrent()
        baru.ubahTeks("awal disunting"); baru.tutup(); runCurrent()
        advanceUntilIdle()
        assertEquals("awal disunting\n\nhujan", semua().single().isi.teks)
    }

    @Test fun transkrip_gagal_suara_tetap_ada() = runTest {
        hasil = HasilTranskrip.Gagal("Belum bisa diubah ke teks.")
        val vm = vm(); vm.ubahTeks("Sore tadi"); rekam(vm)
        assertEquals("Sore tadi", semua().single().isi.teks)
        assertEquals(1, semua().single().media.size)
        assertTrue(File(tmp.root, semua().single().media.single().berkas).exists())
    }

    @Test fun mikrofon_ditolak_tetap_bisa_mengetik() = runTest {
        val vm = vm(); vm.mikrofonDitolak()
        assertEquals("Izin mikrofon belum diberikan. Kamu tetap bisa mengetik.", vm.state.value.pesan)
        vm.ubahTeks("tetap"); advanceUntilIdle()
        assertEquals("tetap", semua().single().isi.teks)
    }
}
