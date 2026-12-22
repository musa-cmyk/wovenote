package com.musacmyk.wovenote.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.IsiLengkap
import kotlinx.coroutines.launch

@Composable
fun SampahUi(app: WovenoteApp, nav: Navigasi) {
    val daftar by remember { app.repo.sampah() }.collectAsStateWithLifecycle(null as List<IsiLengkap>?)
    Column(Modifier.fillMaxSize()) {
        BilahAtas("Sampah", nav::kembali)
        TeksRedup(if (daftar?.isEmpty() == true) "Sampah kosong." else "Isi Sampah dihapus permanen setelah 30 hari.", Modifier.padding(horizontal = 20.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(daftar.orEmpty(), { it.isi.id }) { i ->
                Row(Modifier.fillMaxWidth().padding(20.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(judulTampil(i), style = MaterialTheme.typography.titleMedium)
                        TeksRedup("${sisaHari(i.isi.dihapus ?: 0, System.currentTimeMillis())} hari lagi")
                    }
                    TombolTeks("Pulihkan", ikon(R.drawable.ikon_urungkan)) { app.scope.launch { app.repo.pulihkan(i.isi.id) } }
                }
            }
        }
    }
}
