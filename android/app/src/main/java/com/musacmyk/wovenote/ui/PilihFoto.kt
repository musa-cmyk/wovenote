package com.musacmyk.wovenote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.data.Media
import java.io.File

/** Foto yang bisa diketuk, dengan ikon kecil di sudutnya. */
@Composable
fun FotoKetuk(berkas: File, keterangan: String, gambar: ImageVector, modifier: Modifier = Modifier, terpilih: Boolean = false, onKlik: () -> Unit) {
    val bentuk = RoundedCornerShape(12.dp)
    Box(modifier.clip(bentuk).clickable(onClickLabel = keterangan, onClick = onKlik).then(if (terpilih) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, bentuk) else Modifier)) {
        AsyncImage(berkas, keterangan, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Icon(gambar, null, Modifier.align(Alignment.BottomEnd).padding(6.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape).padding(4.dp).size(14.dp), tint = Color.White)
    }
}

/** Satu foto atau tanpa foto; [dipilih] adalah nama berkasnya. */
@Composable
fun PilihFoto(foto: List<Media>, dipilih: String?, folder: File, onPilih: (String?) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        item("tanpa") { ChipIkon("Tanpa foto", Icons.Filled.Close, dipilih == null) { onPilih(null) } }
        itemsIndexed(foto, { _, m -> m.id }) { n, m ->
            FotoKetuk(File(folder, m.berkas), "Pilih foto ${n + 1}", if (dipilih == m.berkas) Icons.Filled.Check else ikon(R.drawable.ikon_foto), Modifier.size(72.dp), dipilih == m.berkas) { onPilih(m.berkas) }
        }
    }
}
