package com.musacmyk.wovenote.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.IzinSuara
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.Label
import java.util.UUID
import kotlinx.coroutines.launch

const val ATRIBUSI = "Dibuat oleh musa-cmyk · Ruang Digital"
const val REPO_URL = "https://github.com/musa-cmyk/wovenote"

/** [onKunci] menyalakan/mematikan kunci dan mengembalikan keadaan yang benar-benar berlaku. */
@Composable
fun PengaturanUi(app: WovenoteApp, nav: Navigasi, onKunci: (Boolean) -> Boolean) {
    val context = LocalContext.current
    var kunci by remember { mutableStateOf(app.pengaturan.kunci) }
    var kirimSuara by remember { mutableStateOf(app.pengaturan.izinSuara == IzinSuara.YA) }
    val label by remember { app.repo.semuaLabel() }.collectAsStateWithLifecycle(emptyList())
    var disunting by remember { mutableStateOf<Label?>(null) }
    var dihapus by remember { mutableStateOf<Label?>(null) }
    val versi = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    fun buka(url: String) { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }.onFailure { nav.pesan = Pesan("Tidak ada aplikasi untuk membuka tautan.") } }
    Column(Modifier.fillMaxSize().imePadding()) {
        BilahAtas("Pengaturan", nav::kembali)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Saklar(Icons.Filled.Lock, "Kunci aplikasi", "Buka dengan sidik jari atau PIN HP. Mencatat dari widget tetap bisa tanpa membuka kunci.", kunci) { kunci = onKunci(it) }
            Saklar(ikon(R.drawable.ikon_mikrofon), "Boleh kirim suara", "Rekaman boleh dikirim ke layanan suara bawaan HP (biasanya Google) untuk diubah menjadi teks, kalau HP ini tidak bisa mengubahnya sendiri.", kirimSuara) {
                kirimSuara = it
                app.pengaturan.izinSuara = if (it) IzinSuara.YA else IzinSuara.TIDAK
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Label", style = MaterialTheme.typography.titleMedium)
            label.forEach { l ->
                Row(Modifier.fillMaxWidth().clickable { disunting = l }, verticalAlignment = Alignment.CenterVertically) {
                    Icon(ikon(R.drawable.ikon_label), null, Modifier.padding(end = 16.dp))
                    Text(l.nama, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    IconButton({ disunting = l }) { Icon(Icons.Filled.Edit, "Ganti nama label ${l.nama}") }
                    IconButton({ dihapus = l }) { Icon(Icons.Filled.Delete, "Hapus label ${l.nama}") }
                }
            }
            TombolTeks("Tambah label", Icons.Filled.Add) { disunting = Label(UUID.randomUUID().toString(), "") }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            TombolTeks("AI perapi tulisan", Icons.Filled.Star) { nav.buka(Layar.PengaturanAi) }
            TombolTeks("Cadangan dan pemulihan", ikon(R.drawable.ikon_awan)) { nav.buka(Layar.Cadangan) }
            TombolTeks("Buka Sampah", Icons.Filled.Delete) { nav.buka(Layar.Sampah) }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Tentang", style = MaterialTheme.typography.titleMedium)
            TeksRedup("Wovenote $versi\n$ATRIBUSI\nVersi uji.", Modifier.padding(vertical = 4.dp))
            TombolTeks("Kode sumber di GitHub", ikon(R.drawable.ikon_kode)) { buka(REPO_URL) }
            TombolTeks("Lisensi GPL-3.0", ikon(R.drawable.ikon_catatan)) { buka("$REPO_URL/blob/main/LICENSE") }
            TombolTeks("Ketentuan tambahan (NOTICE)", Icons.Filled.Info) { buka("$REPO_URL/blob/main/NOTICE") }
        }
    }
    disunting?.let { l ->
        var nama by remember(l.id) { mutableStateOf(l.nama) }
        var ditolak by remember(l.id) { mutableStateOf(false) }
        AlertDialog({ disunting = null }, { TombolTeks("Simpan", Icons.Filled.Check) { app.scope.launch { if (app.repo.simpanLabel(l.copy(nama = nama))) disunting = null else ditolak = true } } },
            dismissButton = { TombolTeks("Batal", Icons.Filled.Close) { disunting = null } },
            title = { Text(if (l.nama.isEmpty()) "Label baru" else "Ganti nama label") },
            text = { OutlinedTextField(nama, { nama = it; ditolak = false }, singleLine = true, isError = ditolak, supportingText = { if (ditolak) Text("Nama kosong atau sudah dipakai.") }) })
    }
    dihapus?.let { l ->
        AlertDialog({ dihapus = null }, { TombolTeks("Hapus", Icons.Filled.Delete) { app.scope.launch { app.repo.hapusLabel(l.id) }; dihapus = null } },
            dismissButton = { TombolTeks("Batal", Icons.Filled.Close) { dihapus = null } },
            title = { Text("Hapus label ${l.nama}?") }, text = { Text("Cerita dan catatannya tetap ada, hanya labelnya yang dilepas.") })
    }
}

@Composable
private fun Saklar(gambar: ImageVector, judul: String, keterangan: String, nyala: Boolean, onUbah: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(gambar, null, Modifier.padding(end = 16.dp))
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(judul, style = MaterialTheme.typography.titleMedium)
            TeksRedup(keterangan)
        }
        Switch(nyala, onUbah)
    }
}
