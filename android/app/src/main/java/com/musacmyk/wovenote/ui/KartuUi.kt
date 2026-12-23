package com.musacmyk.wovenote.ui

import android.content.ComponentName
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.MainActivity
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.kartu.Gaya
import com.musacmyk.wovenote.kartu.Kartu
import com.musacmyk.wovenote.kartu.LEBAR_KARTU
import com.musacmyk.wovenote.kartu.buatKartu
import com.musacmyk.wovenote.kartu.intentKirimGambar
import com.musacmyk.wovenote.kartu.simpanUntukDikirim
import com.musacmyk.wovenote.media.bacaFoto
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val OTOMATIS = "otomatis"

@Composable
fun KartuUi(app: WovenoteApp, nav: Navigasi, id: String) {
    val isi by remember(id) { app.repo.satu(id) }.collectAsStateWithLifecycle(null)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var gaya by rememberSaveable { mutableStateOf(Gaya.TERANG) }
    var pilihan by rememberSaveable { mutableStateOf<String?>(OTOMATIS) }
    var mengirim by remember { mutableStateOf(false) }
    val i = isi
    val foto = i?.media.orEmpty().filter { it.jenis == "foto" }
    val dipakai = if (pilihan == OTOMATIS) foto.firstOrNull()?.berkas else pilihan
    val teks = i?.isi?.let { it.cerita?.takeIf(String::isNotBlank) ?: it.teks }.orEmpty()
    val kartu by produceState<Kartu?>(null, i?.isi, dipakai, gaya) {
        if (i != null) value = withContext(Dispatchers.Default) {
            runCatching { buatKartu(i.isi.judul, teks, tanggalBuku(LocalDate.ofEpochDay(i.isi.tanggal)), dipakai?.let { bacaFoto(File(app.media.folder, it), LEBAR_KARTU * 2) }, gaya) }.getOrNull()
        }
    }
    fun kirim(niat: Intent) {
        val pilih = Intent.createChooser(niat, "Kirim lewat").putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))
        runCatching { context.startActivity(pilih) }.onFailure { nav.pesan = Pesan("Tidak ada aplikasi untuk berbagi.") }
    }
    Column(Modifier.fillMaxSize()) {
        BilahAtas("Kirim sebagai kartu", nav::kembali)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            kartu?.let { Image(it.gambar.asImageBitmap(), "Pratinjau kartu", Modifier.align(Alignment.CenterHorizontally).height(400.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Gaya.entries.forEach { g -> ChipIkon(g.nama, ikon(R.drawable.ikon_kuas), gaya == g) { gaya = g } } }
            if (foto.isNotEmpty()) PilihFoto(foto, dipakai, app.media.folder) { pilihan = it }
            if (kartu?.terpotong == true) {
                TeksRedup("Ceritanya panjang, jadi kartu ini hanya memuat bagian awalnya.")
                TombolTeks("Kirim tulisan lengkap", ikon(R.drawable.ikon_catatan)) {
                    kirim(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, listOf(i?.isi?.judul.orEmpty(), teks).filter { it.isNotBlank() }.joinToString("\n\n")))
                }
            }
            TeksRedup("Penerimanya bisa menyimpan dan meneruskan gambar ini.", Modifier.padding(bottom = 16.dp))
        }
        Button({
            val gambar = kartu?.gambar ?: return@Button
            mengirim = true
            scope.launch {
                withContext(Dispatchers.IO) { runCatching { simpanUntukDikirim(app, gambar) } }.onSuccess { kirim(intentKirimGambar(it)) }.onFailure { nav.pesan = Pesan("Kartunya gagal dibuat. Periksa sisa memori HP.") }
                mengirim = false
            }
        }, Modifier.fillMaxWidth().padding(20.dp, 12.dp).height(56.dp), enabled = kartu != null && !mengirim) { IkonTeks(Icons.Filled.Share, "Kirim") }
    }
}
