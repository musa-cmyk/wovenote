package com.musacmyk.wovenote.ui

import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.ai.Gaya
import com.musacmyk.wovenote.ai.teksBagikan

@Composable
fun RapiUi(app: WovenoteApp, nav: Navigasi, layar: Layar.Rapi) {
    val vm = layar.vm
    val context = LocalContext.current
    val s by vm.state.collectAsStateWithLifecycle()
    var menungguIzin by remember { mutableStateOf<Gaya?>(null) }
    var bagikan by remember { mutableStateOf(false) }
    val adaKunci = app.kunciAi.terpasang
    LaunchedEffect(s.selesai) { if (s.selesai) nav.kembali() }

    fun pilih(gaya: Gaya) {
        if (app.pengaturan.izinAi) vm.minta(gaya) else menungguIzin = gaya
    }

    fun kirimKeAplikasi(gaya: Gaya) {
        bagikan = false
        val niat = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, teksBagikan(s.asli, gaya))
        runCatching { context.startActivity(Intent.createChooser(niat, "Rapikan dengan")) }.onFailure { nav.pesan = Pesan("Tidak ada aplikasi untuk berbagi.") }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        BilahAtas("Rapikan tulisan", nav::kembali)
        if (s.bekerja) LinearProgressIndicator(Modifier.fillMaxWidth())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            s.pesan?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text("Tulisan aslimu", style = MaterialTheme.typography.titleMedium)
            Text(s.asli, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider()
            val hasil = s.hasil
            if (hasil != null) {
                Text("Hasil rapian", style = MaterialTheme.typography.titleMedium)
                if (s.tambahan.isNotEmpty()) Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.errorContainer) {
                    Text("Periksa dulu. Ini tidak ada di catatanmu: ${s.tambahan.joinToString(", ")}.", Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
                OutlinedTextField(hasil, vm::ubahHasil, Modifier.fillMaxWidth(), textStyle = MaterialTheme.typography.bodyLarge, supportingText = { Text("Boleh kamu ubah dulu. Tulisan asli tetap tersimpan.") })
            } else {
                if (adaKunci) {
                    Text("Mau dirapikan seperti apa?", style = MaterialTheme.typography.titleMedium)
                    Gaya.entries.forEach { PilihanGaya(it, !s.bekerja) { pilih(it) } }
                    if (s.bekerja) TeksRedup("Sedang dirapikan…")
                } else {
                    TeksRedup("Pasang key Gemini supaya bisa merapikan langsung di sini. Kalau tidak punya, bagikan ke aplikasi AI yang sudah ada di HP-mu.")
                    Button({ nav.buka(Layar.PengaturanAi) }, Modifier.fillMaxWidth()) { IkonTeks(Icons.Filled.Lock, "Pasang key Gemini") }
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                Text("Pakai aplikasi AI lain", style = MaterialTheme.typography.titleMedium)
                TeksRedup("Bagikan tulisannya, salin jawabannya, lalu kembali ke sini dan tempel. Privasinya mengikuti aplikasi itu.")
                OutlinedButton({ bagikan = true }, Modifier.fillMaxWidth(), enabled = !s.bekerja && s.asli.isNotBlank()) { IkonTeks(Icons.Filled.Share, "Bagikan tulisan") }
                OutlinedButton({
                    val salinan = context.getSystemService(ClipboardManager::class.java).primaryClip
                    vm.terimaTempelan(salinan?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty())
                }, Modifier.fillMaxWidth().padding(bottom = 32.dp), enabled = !s.bekerja) { IkonTeks(ikon(R.drawable.ikon_catatan), "Tempel hasilnya") }
            }
        }
        if (s.hasil != null) Row(Modifier.fillMaxWidth().padding(20.dp, 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(vm::buang, Modifier.weight(1f)) { IkonTeks(Icons.Filled.Close, "Buang") }
            Button(vm::pakai, Modifier.weight(1f), enabled = !s.hasil.isNullOrBlank()) { IkonTeks(Icons.Filled.Check, "Pakai") }
        }
    }
    menungguIzin?.let { gaya ->
        AlertDialog({ menungguIzin = null }, { TombolTeks("Kirim", Icons.Filled.Check) { app.pengaturan.izinAi = true; menungguIzin = null; vm.minta(gaya) } },
            dismissButton = { TombolTeks("Batal", Icons.Filled.Close) { menungguIzin = null } },
            title = { Text("Kirim tulisan ini ke Gemini?") },
            text = { Text("Setiap kali kamu mengetuk Rapikan, tulisan yang sedang dibuka dikirim ke Google Gemini memakai key-mu. Foto, suara, dan catatan lain tidak dikirim.\n\nKalau key-mu gratis (penagihan belum aktif), Google bisa memakai isinya untuk mengembangkan produk dan peninjau manusia bisa membacanya. Untuk cerita keluarga, pakai key dengan penagihan aktif.") })
    }
    if (bagikan) AlertDialog({ bagikan = false }, {}, dismissButton = { TombolTeks("Batal", Icons.Filled.Close) { bagikan = false } },
        title = { Text("Mau dirapikan seperti apa?") }, text = { Column { Gaya.entries.forEach { PilihanGaya(it, true) { kirimKeAplikasi(it) } } } })
}

@Composable
private fun PilihanGaya(gaya: Gaya, aktif: Boolean, onKlik: () -> Unit) {
    val gambar = ikon(when (gaya) { Gaya.EJAAN -> R.drawable.ikon_ceklis; Gaya.HALUSKAN -> R.drawable.ikon_ketik; Gaya.CERITA -> R.drawable.ikon_cerita })
    Surface(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(aktif, onClick = onKlik), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(gambar, null)
            Column(Modifier.weight(1f)) {
                Text(gaya.nama, style = MaterialTheme.typography.titleMedium)
                TeksRedup(gaya.keterangan)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
        }
    }
}
