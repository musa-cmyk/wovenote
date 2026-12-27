package com.musacmyk.wovenote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LeadingIconTab
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.ingat.bulanIsi
import com.musacmyk.wovenote.ingat.kenangan
import com.musacmyk.wovenote.standar.Standar
import com.musacmyk.wovenote.standar.StandarConfig
import com.musacmyk.wovenote.standar.kredit
import com.musacmyk.wovenote.standar.ui.ImportantDialog
import com.musacmyk.wovenote.standar.ui.NotifBell
import com.musacmyk.wovenote.standar.ui.NotifPanel
import com.musacmyk.wovenote.standar.ui.NudgeDialog
import com.musacmyk.wovenote.standar.ui.SupportDialog
import java.time.LocalDate

@Composable
fun BerandaUi(app: WovenoteApp, nav: Navigasi) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var labelId by rememberSaveable { mutableStateOf<String?>(null) }
    val label by remember { app.repo.semuaLabel() }.collectAsStateWithLifecycle(emptyList())
    val saring = labelId?.takeIf { id -> tab == 1 && label.any { it.id == id } }
    val baru by remember { app.repo.daftar(setOf(Jenis.BARU)) }.collectAsStateWithLifecycle(emptyList())
    val daftar by remember(tab, saring) {
        app.repo.daftar(if (tab == 0) setOf(Jenis.CERITA) else setOf(Jenis.CATATAN, Jenis.CEKLIS), saring)
    }.collectAsStateWithLifecycle(null as List<IsiLengkap>?)
    val cadangan by app.cadangan.status.collectAsStateWithLifecycle()
    val standar by Standar.state.collectAsStateWithLifecycle()
    val gulir = rememberLazyListState()
    // Daftar menahan posisi pada baris lama, jadi kartu "Belum dirapikan" yang baru muncul bisa tersembunyi di atas layar.
    LaunchedEffect(baru.size) { if (baru.isNotEmpty() && gulir.firstVisibleItemIndex <= 5) gulir.requestScrollToItem(0) }
    var lonceng by remember { mutableStateOf(false) }
    var dukung by remember { mutableStateOf(false) }
    val kenangan = remember(daftar, tab) { if (tab == 0) kenangan(daftar.orEmpty(), LocalDate.now()) else emptyList() }
    Column(Modifier.fillMaxSize()) {
        BilahAtas("Wovenote", null) {
            NotifBell(standar.unread) { lonceng = true }
            IconButton({ nav.buka(Layar.Cari) }) { Icon(Icons.Filled.Search, "Cari") }
            IconButton({ nav.buka(Layar.Pengaturan) }) { Icon(Icons.Filled.Settings, "Pengaturan") }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), gulir) {
            if (baru.isNotEmpty()) {
                item("baru-judul") {
                    Surface(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).clickable { nav.buka(Layar.Rapikan) }, shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(ikon(R.drawable.ikon_antrean), null)
                            Column(Modifier.weight(1f)) {
                                Text("Belum dirapikan: ${baru.size}", style = MaterialTheme.typography.titleMedium)
                                Text("Ketuk kalau sedang senggang. Tidak dirapikan pun tetap tersimpan.", style = MaterialTheme.typography.bodyMedium)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                        }
                    }
                }
                items(baru.take(3), { "baru-" + it.isi.id }) { BarisIsi(it, app.media.folder) { nav.buka(Layar.Detail(it.isi.id)) } }
            }
            if (!cadangan.teksDipilih || cadangan.gagal != null || !cadangan.mediaDipilih) item("cadangan") {
                TombolTeks(when { !cadangan.teksDipilih -> "Belum dicadangkan. Atur sekarang"; cadangan.gagal != null -> "Cadangan bermasalah. Periksa"; else -> "Foto dan suara belum dicadangkan" }, ikon(R.drawable.ikon_awan), Modifier.padding(horizontal = 8.dp)) { nav.buka(Layar.Cadangan) }
            }
            item("tab") {
                TabRow(tab, Modifier.padding(top = 8.dp), containerColor = MaterialTheme.colorScheme.background) {
                    listOf("Cerita" to R.drawable.ikon_cerita, "Catatan" to R.drawable.ikon_catatan).forEachIndexed { i, (nama, gambar) -> LeadingIconTab(tab == i, { tab = i }, { Text(nama) }, { Icon(ikon(gambar), null, Modifier.size(20.dp)) }) }
                }
            }
            if (tab == 1 && label.isNotEmpty()) item("saring") {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    label.forEach { l -> ChipIkon(l.nama, ikon(R.drawable.ikon_label), saring == l.id) { labelId = if (saring == l.id) null else l.id } }
                }
            }
            val isi = daftar
            when {
                isi == null -> Unit
                isi.isEmpty() -> item("kosong") {
                    TeksRedup(when { tab == 0 -> "Belum ada cerita. Mulai dari hal kecil hari ini."; saring != null -> "Belum ada catatan dengan label ini."; else -> "Belum ada catatan." }, Modifier.padding(horizontal = 20.dp, vertical = 32.dp))
                }
                tab == 0 -> {
                    items(kenangan, { "kenangan-" + it.second.isi.id }) { (tahun, i) ->
                        Surface(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primaryContainer) {
                            Column(Modifier.padding(top = 12.dp)) {
                                Text(if (tahun == 1) "Hari ini, setahun lalu" else "Hari ini, $tahun tahun lalu", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.titleMedium)
                                BarisIsi(i, app.media.folder) { nav.buka(Layar.Detail(i.isi.id)) }
                            }
                        }
                    }
                    kelompokBulan(isi).forEach { (bulan, anggota) ->
                    item("bulan-$bulan") {
                        Row(Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(bulan, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                            TombolTeks("Rangkuman", ikon(R.drawable.ikon_foto)) { nav.buka(Layar.Rangkuman(bulanIsi(anggota.first()))) }
                        }
                    }
                    items(anggota, { it.isi.id }) { BarisIsi(it, app.media.folder) { nav.buka(Layar.Detail(it.isi.id)) } }
                    }
                    item("buku") { TombolTeks("Jadikan buku PDF", ikon(R.drawable.ikon_cerita), Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) { nav.buka(Layar.Buku()) } }
                }
                else -> items(isi, { it.isi.id }) { BarisIsi(it, app.media.folder) { nav.buka(Layar.Detail(it.isi.id)) } }
            }
        }
        Button({ nav.buka(Layar.Catat(app.catatVm(null), Mulai.KETIK, false)) }, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).height(60.dp)) {
            Icon(Icons.Filled.Add, null, Modifier.padding(end = 8.dp))
            Text("Catat", style = MaterialTheme.typography.titleMedium)
        }
        Text(kredit(StandarConfig.BYLINE), Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val penting = standar.important
    when {
        dukung -> SupportDialog(standar.donation) { dukung = false }
        lonceng -> NotifPanel(standar) { lonceng = false }
        penting != null -> ImportantDialog(penting)
        standar.showNudge -> NudgeDialog { dukung = true }
    }
}
