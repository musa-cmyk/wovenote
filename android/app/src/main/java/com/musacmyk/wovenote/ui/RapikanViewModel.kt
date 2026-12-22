package com.musacmyk.wovenote.ui

import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Antrean "Belum dirapikan". Yang dilewati hanya disembunyikan sampai layar ini dibuka lagi. */
class RapikanViewModel(private val repo: Repo, private val scope: CoroutineScope) {
    private val dilewati = MutableStateFlow(emptySet<String>())
    private var terakhir: IsiLengkap? = null
    val antrean: StateFlow<List<IsiLengkap>?> = combine(repo.daftar(setOf(Jenis.BARU)), dilewati) { d, l -> d.filter { it.isi.id !in l } }
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), null)

    fun pilih(id: String, jenis: Jenis, label: Set<String>): Job = scope.launch {
        terakhir = repo.ambil(id)
        repo.aturLabel(id, label)
        repo.ubahJenis(id, jenis)
    }

    fun urungkan(): Job = scope.launch {
        val lama = terakhir ?: return@launch
        terakhir = null
        repo.ubahJenis(lama.isi.id, lama.isi.jenis)
        repo.aturLabel(lama.isi.id, lama.label.map { it.id }.toSet())
    }

    fun lewati(id: String) = dilewati.update { it + id }
}
