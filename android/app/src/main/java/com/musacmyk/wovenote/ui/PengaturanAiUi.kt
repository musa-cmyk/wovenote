package com.musacmyk.wovenote.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.ai.Gaya
import com.musacmyk.wovenote.ai.HasilRapi
import com.musacmyk.wovenote.ai.PILIHAN_MODEL
import kotlinx.coroutines.launch

@Composable
fun PengaturanAiUi(app: WovenoteApp, nav: Navigasi) {
    val context = LocalContext.current
    var terpasang by remember { mutableStateOf(app.kunciAi.terpasang) }
    var ketikan by remember { mutableStateOf("") } // Sengaja tidak rememberSaveable: key tidak ditulis ke penyimpanan sementara.
    var model by remember { mutableStateOf(app.pengaturan.modelAi) }
    var menguji by remember { mutableStateOf(false) }
    var kabar by remember { mutableStateOf<String?>(null) }
    fun uji() {
        menguji = true
        kabar = null
        app.scope.launch {
            kabar = when (val h = app.perapi.rapikan("ini cuma tes koneksi", Gaya.EJAAN)) {
                is HasilRapi.Teks -> "Berhasil. Key bisa dipakai."
                is HasilRapi.Gagal -> h.pesan
            }
            menguji = false
        }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        BilahAtas("AI perapi tulisan", nav::kembali)
        if (menguji) LinearProgressIndicator(Modifier.fillMaxWidth())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (terpasang) "Key Gemini sudah terpasang" else "Pasang key Gemini", style = MaterialTheme.typography.titleLarge)
            TeksRedup("Key disimpan terenkripsi di HP ini saja dan tidak ikut cadangan. Aktifkan penagihan dan pasang batas pengeluaran kecil di Google AI Studio. Tanpa penagihan aktif, isi tulisanmu bisa dibaca peninjau Google.")
            OutlinedTextField(ketikan, { ketikan = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text(if (terpasang) "Ganti dengan key lain" else "Tempel key di sini") },
                visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false))
            Button({
                if (app.kunciAi.simpan(ketikan)) { ketikan = ""; terpasang = true; uji() } else kabar = "HP ini menolak menyimpan key dengan aman, jadi key tidak disimpan."
            }, Modifier.fillMaxWidth(), enabled = ketikan.isNotBlank() && !menguji) { IkonTeks(Icons.Filled.Check, "Simpan dan coba") }
            kabar?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
            if (terpasang) {
                TombolTeks("Coba key yang terpasang", Icons.Filled.Refresh, enabled = !menguji) { uji() }
                TombolTeks("Hapus key dari HP ini", Icons.Filled.Delete, enabled = !menguji) { app.kunciAi.hapus(); terpasang = false; kabar = "Key sudah dihapus dari HP ini." }
            }
            TombolTeks("Buat key di Google AI Studio", Icons.Filled.Info) {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))) }.onFailure { nav.pesan = Pesan("Tidak ada aplikasi untuk membuka tautan.") }
            }
            HorizontalDivider()
            Text("Model", style = MaterialTheme.typography.titleMedium)
            PILIHAN_MODEL.forEach { (id, keterangan) -> ChipIkon("$id · $keterangan", Icons.Filled.Star, model == id) { model = id; app.pengaturan.modelAi = id } }
        }
    }
}
