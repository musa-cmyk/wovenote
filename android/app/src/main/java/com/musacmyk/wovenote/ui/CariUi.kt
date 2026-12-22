package com.musacmyk.wovenote.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.IsiLengkap
import kotlinx.coroutines.flow.flowOf

@Composable
fun CariUi(app: WovenoteApp, nav: Navigasi) {
    var kata by rememberSaveable { mutableStateOf("") }
    val fokus = remember { FocusRequester() }
    val hasil by remember(kata) { if (kata.isBlank()) flowOf(null) else app.repo.cari(kata) }.collectAsStateWithLifecycle(null as List<IsiLengkap>?)
    LaunchedEffect(Unit) { fokus.requestFocus() }
    Column(Modifier.fillMaxSize().imePadding()) {
        BilahAtas("Cari", nav::kembali)
        OutlinedTextField(kata, { kata = it }, Modifier.fillMaxWidth().padding(horizontal = 20.dp).focusRequester(fokus), singleLine = true, placeholder = { Text("Kata dalam cerita, catatan, ceklis, atau label") })
        if (hasil?.isEmpty() == true) TeksRedup("Tidak ada yang cocok.", Modifier.padding(20.dp))
        LazyColumn(Modifier.weight(1f)) { items(hasil.orEmpty(), { it.isi.id }) { BarisIsi(it, app.media.folder) { nav.buka(Layar.Detail(it.isi.id)) } } }
    }
}
