package com.musacmyk.wovenote.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.buku.tulisBuku
import com.musacmyk.wovenote.buku.untukBuku
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun BukuUi(app: WovenoteApp, nav: Navigasi) {
    val semua by remember { app.repo.daftar(setOf(Jenis.CERITA)) }.collectAsStateWithLifecycle(emptyList<IsiLengkap>())
    val tahunIni = LocalDate.now().year
    var judul by rememberSaveable { mutableStateOf("Cerita Keluarga") }
    var dari by rememberSaveable { mutableLongStateOf(LocalDate.of(tahunIni, 1, 1).toEpochDay()) }
    var sampai by rememberSaveable { mutableLongStateOf(LocalDate.of(tahunIni, 12, 31).toEpochDay()) }
    var pilih by remember { mutableIntStateOf(0) }
    var bekerja by remember { mutableStateOf(false) }
    val terpilih = remember(semua, dari, sampai) { untukBuku(semua, LocalDate.ofEpochDay(dari), LocalDate.ofEpochDay(sampai)) }
    val rentang = rentangBuku(LocalDate.ofEpochDay(dari), LocalDate.ofEpochDay(sampai))
    val simpan = rememberLauncherForActivityResult(CreateDocument("application/pdf")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        bekerja = true
        app.scope.launch {
            val halaman = withContext(Dispatchers.IO) {
                runCatching { app.contentResolver.openOutputStream(uri, "wt")!!.use { tulisBuku(terpilih, judul.trim().ifEmpty { "Cerita Keluarga" }, rentang, app.media.folder, it) } }.getOrNull()
            }
            nav.pesan = Pesan(if (halaman != null) "Buku $halaman halaman sudah disimpan." else "Bukunya gagal dibuat. Coba simpan di tempat lain.")
            bekerja = false
        }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        BilahAtas("Buku PDF", nav::kembali)
        if (bekerja) LinearProgressIndicator(Modifier.fillMaxWidth())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TeksRedup("Ceritamu disusun menurut tanggal dalam ukuran A5, siap dibaca atau dicetak. Kalau sudah dirapikan, yang dipakai hasil rapiannya.")
            OutlinedTextField(judul, { judul = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Judul buku") })
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                semua.map { LocalDate.ofEpochDay(it.isi.tanggal).year }.distinct().sortedDescending().forEach { t ->
                    val awal = LocalDate.of(t, 1, 1).toEpochDay()
                    val akhir = LocalDate.of(t, 12, 31).toEpochDay()
                    ChipIkon("$t", Icons.Filled.DateRange, dari == awal && sampai == akhir) { dari = awal; sampai = akhir }
                }
            }
            Row {
                TombolTeks("Dari ${tanggalPendek(LocalDate.ofEpochDay(dari))}", Icons.Filled.DateRange, Modifier.weight(1f)) { pilih = 1 }
                TombolTeks("Sampai ${tanggalPendek(LocalDate.ofEpochDay(sampai))}", Icons.Filled.DateRange, Modifier.weight(1f)) { pilih = 2 }
            }
            Text(if (terpilih.isEmpty()) "Belum ada cerita di rentang ini. Hanya isi berjenis Cerita yang masuk buku." else "${terpilih.size} cerita akan masuk buku.", style = MaterialTheme.typography.titleMedium)
            Button({ simpan.launch("Wovenote - $rentang.pdf") }, Modifier.fillMaxWidth(), enabled = terpilih.isNotEmpty() && !bekerja) { IkonTeks(ikon(R.drawable.ikon_cerita), "Buat dan simpan PDF") }
            TeksRedup("Siapa pun yang menerima berkas PDF-nya bisa membaca isinya.", Modifier.padding(bottom = 32.dp))
        }
    }
    if (pilih != 0) DialogTanggal(LocalDate.ofEpochDay(if (pilih == 1) dari else sampai), { pilih = 0 }) {
        val hari = it.toEpochDay()
        if (pilih == 1) { dari = hari; if (sampai < hari) sampai = hari } else { sampai = hari; if (dari > hari) dari = hari }
    }
}
