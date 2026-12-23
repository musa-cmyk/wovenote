package com.musacmyk.wovenote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Media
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

    @Composable
    fun Foto(m: Media, n: Int, modifier: Modifier) = FotoKetuk(File(app.media.folder, m.berkas), "Buka cerita foto ${n + 1}", ikon(R.drawable.ikon_cerita), modifier) { buka(m.isiId) }

    Column(Modifier.fillMaxSize()) {
        BilahAtas("Rangkuman", nav::kembali) {
            IconButton({ teksBulan = sebelum.toString() }, enabled = sebelum != null) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Bulan sebelumnya") }
            IconButton({ teksBulan = sesudah.toString() }, enabled = sesudah != null) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Bulan berikutnya") }
        }
        if (semua == null) return@Column
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(bottom = 32.dp)) {
            item("judul") {
                Column(Modifier.padding(20.dp, 8.dp, 20.dp, 16.dp)) {
                    Text(namaBulan(bulan), style = MaterialTheme.typography.headlineLarge)
                    TeksRedup(if (r.cerita.isEmpty()) "Tidak ada cerita di bulan ini." else r.ringkas)
                }
            }
            r.foto.firstOrNull()?.let { m -> item("foto-besar") { Foto(m, 0, Modifier.padding(horizontal = 20.dp).fillMaxWidth().aspectRatio(4f / 3)) } }
            itemsIndexed(r.foto.drop(1).chunked(3), { _, baris -> baris.first().id }) { n, baris ->
                Row(Modifier.padding(start = 20.dp, top = 8.dp, end = 20.dp), Arrangement.spacedBy(8.dp)) {
                    baris.forEachIndexed { k, m -> Foto(m, n * 3 + k + 1, Modifier.weight(1f).aspectRatio(1f)) }
                    repeat(3 - baris.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            items(r.cerita, { "c-" + it.isi.id }) { i -> BarisIsi(i, app.media.folder) { buka(i.isi.id) } }
            if (r.cerita.isNotEmpty()) item("buku") {
                TombolTeks("Jadikan buku bulan ini", ikon(R.drawable.ikon_cerita), Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) { nav.buka(Layar.Buku(bulan.atDay(1).toEpochDay(), bulan.atEndOfMonth().toEpochDay())) }
            }
        }
    }
}
