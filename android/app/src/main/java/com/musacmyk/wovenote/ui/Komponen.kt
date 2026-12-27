package com.musacmyk.wovenote.ui

import android.media.MediaPlayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Label
import java.io.File
import java.time.LocalDate

@Composable
fun BilahAtas(judul: String, onKembali: (() -> Unit)?, aksi: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onKembali != null) IconButton(onKembali) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali") }
        Text(judul, Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        aksi()
    }
}

@Composable
fun ikon(id: Int): ImageVector = ImageVector.vectorResource(id)

/** Isi tombol: ikon lalu tulisan. Ikon tanpa keterangan karena tulisannya sudah menjelaskan. */
@Composable
fun IkonTeks(gambar: ImageVector, teks: String) {
    Icon(gambar, null, Modifier.padding(end = 8.dp).size(18.dp))
    Text(teks, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun TombolTeks(teks: String, gambar: ImageVector, modifier: Modifier = Modifier, enabled: Boolean = true, onKlik: () -> Unit) =
    TextButton(onKlik, modifier, enabled) { IkonTeks(gambar, teks) }

@Composable
fun ChipIkon(teks: String, gambar: ImageVector, dipilih: Boolean, onKlik: () -> Unit) =
    FilterChip(dipilih, onKlik, { Text(teks) }, leadingIcon = { Icon(if (dipilih) Icons.Filled.Check else gambar, null, Modifier.size(18.dp)) })

@Composable
fun ikonJenis(jenis: Jenis): ImageVector = ikon(when (jenis) { Jenis.BARU -> R.drawable.ikon_antrean; Jenis.CERITA -> R.drawable.ikon_cerita; Jenis.CATATAN -> R.drawable.ikon_catatan; Jenis.CEKLIS -> R.drawable.ikon_ceklis })

@Composable
fun TeksRedup(teks: String, modifier: Modifier = Modifier) = TeksRedup(AnnotatedString(teks), modifier)

@Composable
fun TeksRedup(teks: AnnotatedString, modifier: Modifier = Modifier) =
    Text(teks, modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun BarisIsi(i: IsiLengkap, folder: File, onKlik: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onKlik).padding(horizontal = 20.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(ikonJenis(i.isi.jenis), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.secondary)
        i.media.firstOrNull { it.jenis == "foto" }?.let {
            AsyncImage(File(folder, it.berkas), null, Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(judulTampil(i), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val kutipan = if (i.isi.jenis == Jenis.CEKLIS) kemajuan(i.butir) else (i.isi.cerita ?: i.isi.teks).replace('\n', ' ').trim().takeIf { i.isi.judul.isNotBlank() || it.length > 40 }
            if (!kutipan.isNullOrBlank()) Text(kutipan, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val info = listOfNotNull(tanggalLengkap(LocalDate.ofEpochDay(i.isi.tanggal)), "ada suara".takeIf { _ -> i.media.any { it.jenis == "suara" } }) + i.label.map { it.nama }
            Text(info.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PilihLabel(semua: List<Label>, dipilih: Set<String>, modifier: Modifier = Modifier, onUbah: (Set<String>) -> Unit) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        semua.forEach { l ->
            val ada = l.id in dipilih
            ChipIkon(l.nama, ikon(R.drawable.ikon_label), ada) { onUbah(if (ada) dipilih - l.id else dipilih + l.id) }
        }
    }
}

@Composable
fun PemutarSuara(berkas: File, modifier: Modifier = Modifier) {
    var pemutar by remember(berkas) { mutableStateOf<MediaPlayer?>(null) }
    var gagal by remember(berkas) { mutableStateOf(false) }
    fun henti() { pemutar?.release(); pemutar = null }
    DisposableEffect(berkas) { onDispose { henti() } }
    OutlinedButton({
        if (pemutar != null) henti() else {
            val baru = MediaPlayer()
            runCatching {
                baru.setDataSource(berkas.path)
                baru.setOnCompletionListener { henti() }
                baru.prepare()
                baru.start()
            }.onSuccess { pemutar = baru; gagal = false }.onFailure { baru.release(); gagal = true }
        }
    }, modifier) {
        IkonTeks(if (pemutar == null) Icons.Filled.PlayArrow else ikon(R.drawable.ikon_henti), when { gagal -> "Suara tidak bisa diputar"; pemutar != null -> "Hentikan"; else -> "Putar suara" })
    }
}
