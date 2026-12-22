package com.musacmyk.wovenote.ui

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.cadangan.Bagian
import com.musacmyk.wovenote.cadangan.CadanganSalah
import com.musacmyk.wovenote.cadangan.HasilPulih
import kotlinx.coroutines.launch

@Composable
fun CadanganUi(app: WovenoteApp, nav: Navigasi) {
    val s by app.cadangan.status.collectAsStateWithLifecycle()
    var memulihkan by remember { mutableStateOf(false) }
    fun cadangkan() {
        app.scope.launch {
            val berhasil = app.cadangan.jalankan(paksa = true)
            nav.pesan = Pesan(when { !berhasil -> "Cadangan belum berhasil."; app.cadangan.status.value.terakhir == 0L -> "Belum ada catatan untuk dicadangkan."; else -> "Cadangan sudah ditulis." })
        }
    }
    val pilihMedia = rememberLauncherForActivityResult(CreateDocument(Bagian.MEDIA.mime)) { uri ->
        uri?.let { app.cadangan.pilih(Bagian.MEDIA, it) }
        cadangkan()
    }
    val pilihTeks = rememberLauncherForActivityResult(CreateDocument(Bagian.TEKS.mime)) { uri ->
        if (uri != null) {
            app.cadangan.pilih(Bagian.TEKS, uri)
            pilihMedia.launch(Bagian.MEDIA.nama)
        }
    }
    val pilihPulih = rememberLauncherForActivityResult(OpenMultipleDocuments()) { pilihan ->
        if (pilihan.isEmpty()) return@rememberLauncherForActivityResult
        memulihkan = true
        app.scope.launch {
            nav.pesan = Pesan(try { kabarPulih(app.cadangan.pulihkan(pilihan)) } catch (e: CadanganSalah) { e.message.orEmpty() })
            memulihkan = false
        }
    }
    val sibuk = s.bekerja || memulihkan
    Column(Modifier.fillMaxSize()) {
        BilahAtas("Cadangan", nav::kembali)
        if (sibuk) LinearProgressIndicator(Modifier.fillMaxWidth())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Simpan ke Google Drive", style = MaterialTheme.typography.titleLarge)
            if (!s.teksDipilih) {
                TeksRedup("Kamu akan diminta memilih tempat dua kali: untuk tulisan, lalu untuk foto dan suara. Ketuk menu ☰ di layar pemilih, pilih Drive, pilih foldernya, lalu ketuk Simpan.")
                Button({ pilihTeks.launch(Bagian.TEKS.nama) }, Modifier.fillMaxWidth(), enabled = !sibuk) { IkonTeks(ikon(R.drawable.ikon_awan), "Pilih tempat di Drive") }
            } else {
                Text(if (s.terakhir == 0L) "Belum pernah tertulis." else "Terakhir ditulis " + DateUtils.getRelativeTimeSpanString(s.terakhir, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS), style = MaterialTheme.typography.bodyLarge)
                s.gagal?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                TeksRedup(if (s.otomatis) "Diperbarui otomatis lewat Wi-Fi kalau ada perubahan. Aplikasi Drive yang mengunggahnya, jadi bisa muncul di Drive beberapa saat kemudian." else "Tempat ini tidak mengizinkan pembaruan otomatis. Ketuk tombol di bawah setelah mencatat hal penting.")
                Button(::cadangkan, Modifier.fillMaxWidth(), enabled = !sibuk) { IkonTeks(ikon(R.drawable.ikon_awan), "Cadangkan sekarang") }
                if (!s.mediaDipilih) {
                    Text("Foto dan suara belum dicadangkan.", color = MaterialTheme.colorScheme.error)
                    OutlinedButton({ pilihMedia.launch(Bagian.MEDIA.nama) }, Modifier.fillMaxWidth(), enabled = !sibuk) { IkonTeks(ikon(R.drawable.ikon_foto), "Pilih tempat foto dan suara") }
                }
                TombolTeks("Ganti tempat cadangan", Icons.Filled.Edit, enabled = !sibuk) { pilihTeks.launch(Bagian.TEKS.nama) }
            }
            TeksRedup("Berkasnya tidak berkata sandi. Siapa pun yang bisa membuka Drive-mu bisa membacanya, dan kunci aplikasi tidak melindunginya.")
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Pulihkan", style = MaterialTheme.typography.titleLarge)
            TeksRedup("Pilih ${Bagian.TEKS.nama} dan ${Bagian.MEDIA.nama} sekaligus: tekan lama berkas pertama, lalu ketuk yang kedua. Isi yang sudah ada di HP ini tidak dihapus.")
            OutlinedButton({ pilihPulih.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth().padding(bottom = 32.dp), enabled = !sibuk) { IkonTeks(Icons.Filled.Refresh, "Pulihkan dari cadangan") }
        }
    }
}

private fun kabarPulih(h: HasilPulih) = buildString {
    append(if (h.isi == 0 && h.media == 0) "Tidak ada yang perlu dipulihkan." else "${h.isi} catatan dan ${h.media} foto/suara dipulihkan.")
    if (h.mediaKurang > 0) append(" ${h.mediaKurang} foto/suara belum ada; pilih juga ${Bagian.MEDIA.nama}.")
}
