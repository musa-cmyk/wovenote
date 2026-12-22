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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.IzinSuara
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.Label
import kotlinx.coroutines.launch
import java.util.UUID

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
            Saklar("Kunci aplikasi", "Buka dengan sidik jari atau PIN HP. Mencatat dari widget tetap bisa tanpa membuka kunci.", kunci) { kunci = onKunci(it) }
            Saklar("Boleh kirim suara", "Rekaman boleh dikirim ke layanan suara bawaan HP (biasanya Google) untuk diubah menjadi teks, kalau HP ini tidak bisa mengubahnya sendiri.", kirimSuara) {
                kirimSuara = it
                app.pengaturan.izinSuara = if (it) IzinSuara.YA else IzinSuara.TIDAK
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Label", style = MaterialTheme.typography.titleMedium)
            label.forEach { l ->
                Row(Modifier.fillMaxWidth().clickable { disunting = l }, verticalAlignment = Alignment.CenterVertically) {
                    Text(l.nama, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    IconButton({ dihapus = l }) { Icon(Icons.Filled.Close, "Hapus label ${l.nama}") }
                }
            }
            TextButton({ disunting = Label(UUID.randomUUID().toString(), "") }) { Text("Tambah label") }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            TextButton({ nav.buka(Layar.Sampah) }) { Text("Buka Sampah") }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Tentang", style = MaterialTheme.typography.titleMedium)
            TeksRedup("Wovenote $versi\n$ATRIBUSI\nVersi uji: belum ada cadangan ke Google Drive.", Modifier.padding(vertical = 4.dp))
            TextButton({ buka(REPO_URL) }) { Text("Kode sumber di GitHub") }
            TextButton({ buka("$REPO_URL/blob/main/LICENSE") }) { Text("Lisensi GPL-3.0") }
            TextButton({ buka("$REPO_URL/blob/main/NOTICE") }) { Text("Ketentuan tambahan (NOTICE)") }
        }
    }
    disunting?.let { l ->
        var nama by remember(l.id) { mutableStateOf(l.nama) }
        var ditolak by remember(l.id) { mutableStateOf(false) }
        AlertDialog({ disunting = null }, { TextButton({ app.scope.launch { if (app.repo.simpanLabel(l.copy(nama = nama))) disunting = null else ditolak = true } }) { Text("Simpan") } },
            dismissButton = { TextButton({ disunting = null }) { Text("Batal") } },
            title = { Text(if (l.nama.isEmpty()) "Label baru" else "Ganti nama label") },
            text = { OutlinedTextField(nama, { nama = it; ditolak = false }, singleLine = true, isError = ditolak, supportingText = { if (ditolak) Text("Nama kosong atau sudah dipakai.") }) })
    }
    dihapus?.let { l ->
        AlertDialog({ dihapus = null }, { TextButton({ app.scope.launch { app.repo.hapusLabel(l.id) }; dihapus = null }) { Text("Hapus") } },
            dismissButton = { TextButton({ dihapus = null }) { Text("Batal") } },
            title = { Text("Hapus label ${l.nama}?") }, text = { Text("Cerita dan catatannya tetap ada, hanya labelnya yang dilepas.") })
    }
}

@Composable
private fun Saklar(judul: String, keterangan: String, nyala: Boolean, onUbah: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(judul, style = MaterialTheme.typography.titleMedium)
            TeksRedup(keterangan)
        }
        Switch(nyala, onUbah)
    }
}
