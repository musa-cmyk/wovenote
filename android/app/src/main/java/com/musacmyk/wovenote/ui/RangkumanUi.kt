package com.musacmyk.wovenote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.ingat.bulanIsi
import com.musacmyk.wovenote.ingat.rangkum
import java.io.File
import java.time.YearMonth

@Composable
fun RangkumanUi(app: WovenoteApp, nav: Navigasi, awal: YearMonth) {
    val semua by remember { app.repo.daftar(setOf(Jenis.CERITA)) }.collectAsStateWithLifecycle(null as List<IsiLengkap>?)
    var teksBulan by rememberSaveable { mutableStateOf(awal.toString()) }
    val bulan = YearMonth.parse(teksBulan)
    val berisi = remember(semua) { semua.orEmpty().map(::bulanIsi).distinct().sorted() }
    val r = remember(semua, bulan) { rangkum(semua.orEmpty(), bulan) }
    val sebelum = berisi.lastOrNull { it < bulan }
    val sesudah = berisi.firstOrNull { it > bulan }
    fun buka(id: String) = nav.buka(Layar.Detail(id))
    Column(Modifier.fillMaxSize()) {
        BilahAtas("Rangkuman", nav::kembali) {
            IconButton({ teksBulan = sebelum.toString() }, enabled = sebelum != null) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Bulan sebelumnya") }
            IconButton({ teksBulan = sesudah.toString() }, enabled = sesudah != null) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Bulan berikutnya") }
        }
        if (semua == null) return@Column
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item("judul", { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(20.dp, 8.dp, 20.dp, 16.dp)) {
                    Text(namaBulan(bulan), style = MaterialTheme.typography.headlineLarge)
                    TeksRedup(if (r.cerita.isEmpty()) "Tidak ada cerita di bulan ini." else r.ringkas)
                }
            }
            itemsIndexed(r.foto, { _, m -> m.id }, { n, _ -> GridItemSpan(if (n == 0) maxLineSpan else 1) }) { n, m ->
                val tepi = if (n == 0) Modifier.padding(horizontal = 20.dp, vertical = 4.dp).aspectRatio(4f / 3) else Modifier.padding(start = if (n % 3 == 1) 20.dp else 4.dp, end = if (n % 3 == 0) 20.dp else 4.dp, top = 4.dp, bottom = 4.dp).aspectRatio(1f)
                FotoKetuk(File(app.media.folder, m.berkas), "Buka cerita foto ${n + 1}", ikon(R.drawable.ikon_cerita), tepi) { buka(m.isiId) }
            }
            itemsIndexed(r.cerita, { _, i -> "c-" + i.isi.id }, { _, _ -> GridItemSpan(maxLineSpan) }) { _, i -> BarisIsi(i, app.media.folder) { buka(i.isi.id) } }
            if (r.cerita.isNotEmpty()) item("buku", { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.padding(horizontal = 8.dp, vertical = 12.dp), Arrangement.Start, Alignment.CenterVertically) {
                    TombolTeks("Jadikan buku bulan ini", ikon(R.drawable.ikon_cerita)) { nav.buka(Layar.Buku(bulan.atDay(1).toEpochDay(), bulan.atEndOfMonth().toEpochDay())) }
                }
            }
        }
    }
}
