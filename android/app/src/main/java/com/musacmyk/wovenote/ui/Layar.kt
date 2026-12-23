package com.musacmyk.wovenote.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import java.time.YearMonth

sealed interface Layar {
    data object Beranda : Layar
    data object Rapikan : Layar
    data object Cari : Layar
    data object Sampah : Layar
    data object Pengaturan : Layar
    data object Cadangan : Layar
    data object PengaturanAi : Layar
    /** Rentang hari (epochDay); null berarti tahun ini. */
    data class Buku(val dari: Long? = null, val sampai: Long? = null) : Layar
    data class Rangkuman(val bulan: YearMonth) : Layar
    data class Kartu(val id: String) : Layar
    class Rapi(val vm: RapiViewModel) : Layar
    data class Detail(val id: String) : Layar
    /** [dariWidget] boleh tampil saat terkunci karena isinya baru dibuat di layar itu juga. */
    class Catat(val vm: CatatViewModel, val mulai: Mulai, val dariWidget: Boolean, /** Selesai berarti kembali ke aplikasi pengirim. */ val dariKiriman: Boolean = false) : Layar {
        var sudahMulai = false
    }
}

class Pesan(val teks: String, val aksi: String? = null, val lakukan: () -> Unit = {})

/** Tumpukan layar; bertahan saat HP diputar. */
class Navigasi : ViewModel() {
    val tumpukan = mutableStateListOf<Layar>(Layar.Beranda)
    val puncak: Layar get() = tumpukan.last()
    var terkunci by mutableStateOf(false)
    var pesan by mutableStateOf<Pesan?>(null)

    fun buka(layar: Layar) {
        tutupCatat()
        if (puncak is Layar.Catat) tumpukan.removeAt(tumpukan.lastIndex)
        tumpukan.add(layar)
    }

    fun kembali() {
        tutupCatat()
        if (tumpukan.size > 1) tumpukan.removeAt(tumpukan.lastIndex)
    }

    fun tutupCatat() {
        (puncak as? Layar.Catat)?.vm?.tutup()
    }
}
