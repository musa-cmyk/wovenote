package com.musacmyk.wovenote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import java.io.File
import java.time.LocalDate

@Composable
fun RapikanUi(app: WovenoteApp, nav: Navigasi) {
    val vm = remember { RapikanViewModel(app.repo, app.scope) }
    val antrean by vm.antrean.collectAsStateWithLifecycle()
    val label by remember { app.repo.semuaLabel() }.collectAsStateWithLifecycle(emptyList())
    val i = antrean?.firstOrNull()
    Column(Modifier.fillMaxSize()) {
        BilahAtas(antrean?.size?.takeIf { it > 0 }?.let { "Rapikan ($it)" } ?: "Rapikan", nav::kembali)
        if (antrean == null) return@Column
        if (i == null) {
            TeksRedup("Tidak ada yang perlu dirapikan sekarang.", Modifier.padding(20.dp))
            return@Column
        }
        var dipilih by remember(i.isi.id) { mutableStateOf(i.label.map { it.id }.toSet()) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TeksRedup(tanggalLengkap(LocalDate.ofEpochDay(i.isi.tanggal)))
            i.media.firstOrNull { it.jenis == "foto" }?.let { AsyncImage(File(app.media.folder, it.berkas), "Foto", Modifier.size(180.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop) }
            if (i.isi.teks.isNotBlank()) Text(i.isi.teks, style = MaterialTheme.typography.bodyLarge)
            i.media.filter { it.jenis == "suara" }.forEach { PemutarSuara(File(app.media.folder, it.berkas)) }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            TeksRedup("Label (boleh dikosongkan)")
            PilihLabel(label, dipilih) { dipilih = it }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NAMA_JENIS.forEach { (jenis, nama) ->
                    Button({
                        vm.pilih(i.isi.id, jenis, dipilih)
                        nav.pesan = Pesan("Masuk ke $nama", "Urungkan") { vm.urungkan() }
                    }, Modifier.weight(1f), contentPadding = PaddingValues(4.dp, 10.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(ikonJenis(jenis), null, Modifier.size(22.dp))
                            Text(nama, maxLines = 1)
                        }
                    }
                }
            }
            TombolTeks("Lewati dulu", ikon(R.drawable.ikon_lewati), Modifier.fillMaxWidth()) { vm.lewati(i.isi.id) }
        }
    }
}
