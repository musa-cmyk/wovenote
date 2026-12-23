package com.musacmyk.wovenote.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.Butir
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.standar.Standar
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.launch

val NAMA_JENIS = mapOf(Jenis.CERITA to "Cerita", Jenis.CATATAN to "Catatan", Jenis.CEKLIS to "Ceklis")

@Composable
fun DetailUi(app: WovenoteApp, nav: Navigasi, id: String) {
    val isi by remember(id) { app.repo.satu(id) }.collectAsStateWithLifecycle(null)
    val label by remember { app.repo.semuaLabel() }.collectAsStateWithLifecycle(emptyList())
    val i = isi
    var lihatAsli by rememberSaveable(id) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().imePadding()) {
        BilahAtas("", nav::kembali) {
            if (i != null) {
                IconButton({ nav.buka(Layar.Catat(app.catatVm(id), Mulai.KETIK, false)) }) { Icon(Icons.Filled.Edit, "Ubah") }
                IconButton({
                    app.scope.launch { app.repo.keSampah(id) }
                    nav.kembali()
                    nav.pesan = Pesan("Dipindahkan ke Sampah", "Urungkan") { app.scope.launch { app.repo.pulihkan(id) } }
                }) { Icon(Icons.Filled.Delete, "Hapus") }
            }
        }
        if (i == null) return@Column
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column {
                if (i.isi.judul.isNotBlank()) Text(i.isi.judul, style = MaterialTheme.typography.headlineLarge)
                TeksRedup(tanggalLengkap(LocalDate.ofEpochDay(i.isi.tanggal)))
            }
            i.media.filter { it.jenis == "foto" }.forEachIndexed { n, m ->
                AsyncImage(File(app.media.folder, m.berkas), "Foto ${n + 1}", Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.FillWidth)
            }
            if (i.isi.jenis == Jenis.CEKLIS) DaftarButir(i, {
                val lama = i.butir
                nav.pesan = Pesan("\"${it.teks}\" dihapus", "Urungkan") { app.scope.launch { app.repo.aturButir(id, lama) } }
            }) { app.scope.launch { app.repo.aturButir(id, it) } }
            val cerita = i.isi.cerita?.takeIf { i.isi.jenis != Jenis.CEKLIS }
            if (cerita != null) {
                SelectionContainer { Text(cerita, style = MaterialTheme.typography.bodyLarge) }
                TombolTeks(if (lihatAsli) "Sembunyikan tulisan asli" else "Lihat tulisan asli", ikon(R.drawable.ikon_catatan)) { lihatAsli = !lihatAsli }
            }
            if (i.isi.teks.isNotBlank() && (cerita == null || lihatAsli)) {
                if (i.isi.jenis == Jenis.CEKLIS) TeksRedup("Tulisan asli")
                SelectionContainer { Text(i.isi.teks, style = MaterialTheme.typography.bodyLarge, color = if (i.isi.jenis == Jenis.CEKLIS || cerita != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground) }
            }
            if (i.isi.teks.isNotBlank() && i.isi.jenis != Jenis.CEKLIS) Row(Modifier.horizontalScroll(rememberScrollState())) {
                TombolTeks(if (cerita == null) "Rapikan tulisan" else "Rapikan lagi", Icons.Filled.Star) { nav.buka(Layar.Rapi(RapiViewModel(app.repo, app.perapi, id, app.scope) { Standar.recordSuccess(2) })) }
                if (cerita != null) TombolTeks("Pakai yang asli", ikon(R.drawable.ikon_urungkan)) {
                    app.scope.launch { app.repo.aturCerita(id, null) }
                    nav.pesan = Pesan("Kembali ke tulisan asli", "Urungkan") { app.scope.launch { app.repo.aturCerita(id, cerita) } }
                }
            }
            if (i.isi.jenis != Jenis.CEKLIS && (i.isi.teks.isNotBlank() || i.media.any { it.jenis == "foto" })) TombolTeks("Kirim sebagai kartu", Icons.Filled.Share) { nav.buka(Layar.Kartu(id)) }
            i.media.filter { it.jenis == "suara" }.forEach { PemutarSuara(File(app.media.folder, it.berkas)) }
            HorizontalDivider()
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NAMA_JENIS.forEach { (jenis, nama) -> ChipIkon(nama, ikonJenis(jenis), i.isi.jenis == jenis) { app.scope.launch { app.repo.ubahJenis(id, jenis) } } }
            }
            PilihLabel(label, i.label.map { it.id }.toSet(), Modifier.padding(bottom = 32.dp)) { app.scope.launch { app.repo.aturLabel(id, it) } }
        }
    }
}

@Composable
private fun DaftarButir(i: IsiLengkap, onHapus: (Butir) -> Unit, onUbah: (List<Butir>) -> Unit) {
    var baru by rememberSaveable(i.isi.id) { mutableStateOf("") }
    fun tambah() {
        if (baru.isBlank()) return
        onUbah(i.butir + Butir(UUID.randomUUID().toString(), i.isi.id, baru.trim(), false, i.butir.size))
        baru = ""
    }
    Column {
        TeksRedup(kemajuan(i.butir))
        i.butir.forEachIndexed { n, b ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(b.selesai, { selesai -> onUbah(i.butir.map { if (it.id == b.id) it.copy(selesai = selesai) else it }) })
                Text(b.teks, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, textDecoration = if (b.selesai) TextDecoration.LineThrough else null)
                if (n > 0) IconButton({ onUbah(i.butir.toMutableList().apply { add(n - 1, removeAt(n)) }) }) { Icon(Icons.Filled.KeyboardArrowUp, "Naikkan ${b.teks}") }
                IconButton({ onUbah(i.butir - b); onHapus(b) }) { Icon(Icons.Filled.Close, "Hapus ${b.teks}") }
            }
        }
        OutlinedTextField(baru, { baru = it }, Modifier.fillMaxWidth().padding(top = 8.dp), singleLine = true, placeholder = { Text("Tambah isi") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { tambah() }),
            trailingIcon = { TombolTeks("Tambah", Icons.Filled.Add, onKlik = ::tambah) })
    }
}
