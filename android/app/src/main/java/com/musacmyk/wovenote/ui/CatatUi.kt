package com.musacmyk.wovenote.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.musacmyk.wovenote.IzinSuara
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.data.MS_SEHARI
import com.musacmyk.wovenote.data.Media
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.launch

private const val MAKS_FOTO = 10

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatatUi(app: WovenoteApp, layar: Layar.Catat, onSelesai: () -> Unit) {
    val vm = layar.vm
    val s by vm.state.collectAsStateWithLifecycle()
    val detik by app.perekam.detik.collectAsStateWithLifecycle()
    var merekam by remember(vm) { mutableStateOf(false) }
    var pilihTanggal by remember { mutableStateOf(false) }
    var hapus by remember { mutableStateOf<Media?>(null) }
    val fokus = remember { FocusRequester() }
    val siklus = LocalLifecycleOwner.current.lifecycle

    /** Memakai scope aplikasi: rekaman tetap diselesaikan walau layar ini sudah ditutup. */
    fun rekamanSelesai(mediaId: String, panjang: Int) {
        app.scope.launch {
            val izin = app.pengaturan.izinSuara
            val perluTanya = panjang > 0 && izin != IzinSuara.YA && app.transkrip.butuhIzinKirim()
            if (perluTanya && izin == IzinSuara.TANYA) vm.tanyaIzin(mediaId) else vm.selesaiRekam(mediaId, panjang, ubahKeTeks = !perluTanya)
        }
    }

    fun rekam() {
        merekam = true
        vm.mulaiRekam { mediaId, berkas ->
            if (merekam && siklus.currentState.isAtLeast(Lifecycle.State.STARTED)) app.perekam.mulai(berkas) { merekam = false; rekamanSelesai(mediaId, it) }
            else { merekam = false; vm.selesaiRekam(mediaId, 0, false) }
        }
    }
    val izinMikrofon = rememberLauncherForActivityResult(RequestPermission()) { if (it) rekam() else vm.mikrofonDitolak() }
    val ambilFoto = rememberLauncherForActivityResult(PickMultipleVisualMedia(MAKS_FOTO)) { daftar -> if (daftar.isNotEmpty()) vm.tambahFoto(daftar.map { sumberFoto(app, it) }) }
    fun mintaRekam() {
        if (ContextCompat.checkSelfPermission(app, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) rekam() else izinMikrofon.launch(Manifest.permission.RECORD_AUDIO)
    }
    fun bukaFoto() = ambilFoto.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))

    LaunchedEffect(layar) {
        if (layar.sudahMulai) return@LaunchedEffect
        layar.sudahMulai = true
        when (layar.mulai) {
            Mulai.KETIK -> if (vm.baru) fokus.requestFocus()
            Mulai.SUARA -> mintaRekam()
            Mulai.FOTO -> bukaFoto()
        }
    }
    DisposableEffect(vm, siklus) {
        val pengamat = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) { app.perekam.berhenti(); vm.simpanSekarang() } }
        siklus.addObserver(pengamat)
        onDispose { siklus.removeObserver(pengamat); merekam = false; app.perekam.berhenti() }
    }

    val polos = TextFieldDefaults.colors(
        focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, disabledContainerColor = Color.Transparent,
        focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent, disabledIndicatorColor = Color.Transparent,
    )
    Column(Modifier.fillMaxSize().imePadding()) {
        BilahAtas(if (vm.baru) "Catat" else "Ubah", onSelesai) { TombolTeks("Selesai", Icons.Filled.Check, onKlik = onSelesai) }
        if (!vm.baru) TextField(s.judul, vm::ubahJudul, Modifier.fillMaxWidth().padding(horizontal = 4.dp), enabled = s.siap, singleLine = true, textStyle = MaterialTheme.typography.titleLarge, placeholder = { Text("Judul (boleh kosong)") }, colors = polos)
        TextField(s.teks, vm::ubahTeks, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 4.dp).focusRequester(fokus), enabled = s.siap, textStyle = MaterialTheme.typography.bodyLarge, placeholder = { Text("Ada apa hari ini? Beberapa kata saja cukup.") }, colors = polos)
        if (s.punyaRapian) TeksRedup("Ini tulisan aslinya. Hasil rapian tidak ikut berubah; ketuk Rapikan lagi setelah selesai.", Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        if (s.media.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            s.media.forEachIndexed { i, m ->
                val berkas = File(app.media.folder, m.berkas)
                if (m.jenis == "foto") Box {
                    AsyncImage(berkas, "Foto ${i + 1}", Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
                    IconButton({ hapus = m }, Modifier.align(Alignment.TopEnd)) { Icon(Icons.Filled.Close, "Hapus foto ${i + 1}", tint = Color.White) }
                } else if (!merekam || i != s.media.lastIndex) Row(verticalAlignment = Alignment.CenterVertically) {
                    PemutarSuara(berkas)
                    IconButton({ hapus = m }) { Icon(Icons.Filled.Close, "Hapus suara") }
                }
            }
        }
        val status = s.pesan ?: when { merekam -> "Merekam… %d:%02d (paling lama 3 menit)".format(detik / 60, detik % 60); s.mengubahSuara -> "Mengubah suara menjadi teks…"; s.tersimpan -> "Tersimpan di HP"; else -> "" }
        TeksRedup(status, Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        if (merekam) Button({ app.perekam.berhenti() }, Modifier.fillMaxWidth().padding(20.dp, 8.dp)) { IkonTeks(ikon(R.drawable.ikon_henti), "Selesai merekam") }
        else Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            TombolTeks("Foto", ikon(R.drawable.ikon_foto), enabled = s.siap) { vm.pesanDibaca(); bukaFoto() }
            TombolTeks("Suara", ikon(R.drawable.ikon_mikrofon), enabled = s.siap && !s.mengubahSuara) { vm.pesanDibaca(); mintaRekam() }
            TombolTeks(tanggalPendek(s.tanggal), Icons.Filled.DateRange, enabled = s.siap) { pilihTanggal = true }
        }
    }
    s.tanyaIzin?.let { mediaId ->
        fun jawab(izin: IzinSuara) { app.pengaturan.izinSuara = izin; vm.selesaiRekam(mediaId, 1, izin == IzinSuara.YA) }
        AlertDialog({ vm.selesaiRekam(mediaId, 1, false) }, { TombolTeks("Ubah ke teks", ikon(R.drawable.ikon_catatan)) { jawab(IzinSuara.YA) } },
            dismissButton = { TombolTeks("Simpan suara saja", ikon(R.drawable.ikon_mikrofon)) { jawab(IzinSuara.TIDAK) } },
            title = { Text("Ubah suara menjadi teks?") },
            text = { Text("Untuk mengubah suara menjadi teks, rekaman ini bisa dikirim ke layanan suara bawaan HP-mu (biasanya Google). Lanjutkan? Pilihan ini bisa diganti di Pengaturan.") })
    }
    hapus?.let { m ->
        val nama = if (m.jenis == "foto") "foto" else "rekaman suara"
        AlertDialog({ hapus = null }, { TombolTeks("Hapus", Icons.Filled.Delete) { vm.hapusMedia(m.id); hapus = null } },
            dismissButton = { TombolTeks("Batal", Icons.Filled.Close) { hapus = null } },
            title = { Text("Hapus $nama ini?") }, text = { Text("Yang dihapus dari sini langsung hilang dan tidak masuk Sampah.") })
    }
    if (pilihTanggal) {
        val kalender = rememberDatePickerState(s.tanggal.toEpochDay() * MS_SEHARI)
        DatePickerDialog({ pilihTanggal = false }, {
            TombolTeks("Pilih", Icons.Filled.Check) { kalender.selectedDateMillis?.let { vm.ubahTanggal(LocalDate.ofEpochDay(Math.floorDiv(it, MS_SEHARI))) }; pilihTanggal = false }
        }, dismissButton = { TombolTeks("Batal", Icons.Filled.Close) { pilihTanggal = false } }) { DatePicker(kalender) }
    }
}

private fun sumberFoto(app: WovenoteApp, uri: Uri): SumberFoto {
    val ekstensi = app.contentResolver.getType(uri)?.let(MimeTypeMap.getSingleton()::getExtensionFromMimeType) ?: "jpg"
    return SumberFoto(ekstensi) { app.contentResolver.openInputStream(uri) }
}
