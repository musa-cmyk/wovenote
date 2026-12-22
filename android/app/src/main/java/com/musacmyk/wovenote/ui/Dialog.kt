package com.musacmyk.wovenote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.MS_SEHARI
import com.musacmyk.wovenote.ingat.pilihPertanyaan
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogTanggal(awal: LocalDate, onTutup: () -> Unit, onPilih: (LocalDate) -> Unit) {
    val kalender = rememberDatePickerState(awal.toEpochDay() * MS_SEHARI)
    DatePickerDialog(onTutup, {
        TombolTeks("Pilih", Icons.Filled.Check) { kalender.selectedDateMillis?.let { onPilih(LocalDate.ofEpochDay(Math.floorDiv(it, MS_SEHARI))) }; onTutup() }
    }, dismissButton = { TombolTeks("Batal", Icons.Filled.Close, onKlik = onTutup) }) { DatePicker(kalender) }
}

/** Waktu dalam menit sejak tengah malam. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DialogJam(awal: Int, onTutup: () -> Unit, onPilih: (Int) -> Unit) {
    val jam = rememberTimePickerState(awal / 60, awal % 60, is24Hour = true)
    AlertDialog(onTutup, { TombolTeks("Pilih", Icons.Filled.Check) { onPilih(jam.hour * 60 + jam.minute); onTutup() } },
        dismissButton = { TombolTeks("Batal", Icons.Filled.Close, onKlik = onTutup) }, text = { TimePicker(jam) })
}

/** Tiga pertanyaan ringan. Tiap jawaban langsung masuk ke catatan; semua boleh dilewati. */
@Composable
fun BantuIngat(app: WovenoteApp, onSelesai: () -> Unit, onJawab: (String) -> Unit) {
    val daftar = rememberSaveable { ArrayList(pilihPertanyaan(3, app.pengaturan.pertanyaanTerakhir)).also { app.pengaturan.pertanyaanTerakhir = it } }
    var ke by rememberSaveable { mutableIntStateOf(0) }
    var jawaban by rememberSaveable { mutableStateOf("") }
    fun lanjut() {
        if (jawaban.isNotBlank()) onJawab(jawaban)
        jawaban = ""
        if (ke == daftar.lastIndex) onSelesai() else ke++
    }
    AlertDialog({ if (jawaban.isNotBlank()) onJawab(jawaban); onSelesai() },
        { TombolTeks(if (ke == daftar.lastIndex) "Selesai" else "Lanjut", Icons.Filled.Check, onKlik = ::lanjut) },
        dismissButton = { TombolTeks("Lewati", ikon(R.drawable.ikon_lewati)) { jawaban = ""; lanjut() } },
        title = { Text(daftar[ke]) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(jawaban, { jawaban = it }, Modifier.fillMaxWidth(), placeholder = { Text("Beberapa kata saja") })
                Row { TeksRedup("${ke + 1} dari ${daftar.size}") }
            }
        })
}
