package com.musacmyk.wovenote.ui

import com.musacmyk.wovenote.ai.Gaya
import com.musacmyk.wovenote.ai.HasilRapi
import com.musacmyk.wovenote.ai.Perapi
import com.musacmyk.wovenote.ai.rapikanJawaban
import com.musacmyk.wovenote.ai.tambahan
import com.musacmyk.wovenote.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RapiState(
    val asli: String = "",
    val hasil: String? = null,
    /** Nama, angka, atau percakapan di hasil yang tidak ada di catatan. */
    val tambahan: List<String> = emptyList(),
    val bekerja: Boolean = false,
    val pesan: String? = null,
    val selesai: Boolean = false,
)

/** Hasil AI baru disimpan setelah pengguna memilih Pakai, dan selalu terpisah dari tulisan asli. */
class RapiViewModel(private val repo: Repo, private val perapi: Perapi, private val id: String, private val scope: CoroutineScope, private val saatDipakai: () -> Unit = {}) {
    private val _state = MutableStateFlow(RapiState())
    val state: StateFlow<RapiState> = _state

    init {
        scope.launch { repo.ambil(id)?.let { i -> _state.update { it.copy(asli = i.isi.teks) } } }
    }

    fun minta(gaya: Gaya) {
        if (_state.value.bekerja) return
        _state.update { it.copy(bekerja = true, pesan = null) }
        scope.launch {
            when (val h = perapi.rapikan(_state.value.asli, gaya)) {
                is HasilRapi.Teks -> tampilkan(h.isi)
                is HasilRapi.Gagal -> _state.update { it.copy(bekerja = false, pesan = h.pesan) }
            }
        }
    }

    fun terimaTempelan(teks: String) {
        val bersih = rapikanJawaban(teks)
        if (bersih.isBlank()) _state.update { it.copy(pesan = "Belum ada teks yang disalin.") } else tampilkan(bersih)
    }

    private fun tampilkan(hasil: String) = _state.update { it.copy(hasil = hasil, tambahan = tambahan(it.asli, hasil), bekerja = false, pesan = null) }

    fun ubahHasil(teks: String) = _state.update { it.copy(hasil = teks) }

    fun buang() = _state.update { it.copy(hasil = null, tambahan = emptyList(), pesan = null) }

    fun pakai() {
        val hasil = _state.value.hasil?.takeIf { it.isNotBlank() } ?: return
        scope.launch {
            repo.aturCerita(id, hasil.trim())
            saatDipakai()
            _state.update { it.copy(selesai = true) }
        }
    }
}
