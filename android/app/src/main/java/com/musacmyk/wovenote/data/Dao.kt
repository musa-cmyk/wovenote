package com.musacmyk.wovenote.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Fungsi langsung bersifat memblokir; [Repo] yang memindahkannya ke utas latar. */
@Dao
abstract class IsiDao {
    @Transaction
    @Query("SELECT * FROM isi WHERE dihapus IS NULL AND jenis IN (:jenis) AND (:labelId IS NULL OR id IN (SELECT isiId FROM isi_label WHERE labelId = :labelId)) ORDER BY tanggal DESC, dibuat DESC")
    abstract fun daftar(jenis: List<Jenis>, labelId: String?): Flow<List<IsiLengkap>>

    @Transaction
    @Query("SELECT * FROM isi WHERE dihapus IS NULL ORDER BY tanggal DESC, dibuat DESC")
    abstract fun daftarLangsung(): List<IsiLengkap>

    @Transaction
    @Query("SELECT * FROM isi WHERE id = :id")
    abstract fun satu(id: String): Flow<IsiLengkap?>

    @Transaction
    @Query("SELECT * FROM isi WHERE id = :id")
    abstract fun ambil(id: String): IsiLengkap?

    @Transaction
    @Query("SELECT * FROM isi WHERE dihapus IS NOT NULL ORDER BY dihapus DESC")
    abstract fun sampah(): Flow<List<IsiLengkap>>

    /** [pola] sudah berisi % di kedua sisi, dengan \ sebagai tanda lolos. */
    @Transaction
    @Query(
        """SELECT * FROM isi WHERE dihapus IS NULL AND (
            judul LIKE :pola ESCAPE '\' OR teks LIKE :pola ESCAPE '\' OR cerita LIKE :pola ESCAPE '\'
            OR id IN (SELECT isiId FROM butir WHERE teks LIKE :pola ESCAPE '\')
            OR id IN (SELECT il.isiId FROM isi_label il JOIN label l ON l.id = il.labelId WHERE l.nama LIKE :pola ESCAPE '\')
        ) ORDER BY tanggal DESC, dibuat DESC""",
    )
    abstract fun cari(pola: String): Flow<List<IsiLengkap>>

    @Query("SELECT * FROM label ORDER BY nama COLLATE NOCASE")
    abstract fun semuaLabel(): Flow<List<Label>>

    @Query("SELECT * FROM label")
    abstract fun labelLangsung(): List<Label>

    @Query("SELECT * FROM media WHERE id = :id")
    abstract fun media(id: String): Media?

    @Query("SELECT * FROM media WHERE jenis = 'suara'")
    abstract fun semuaSuara(): List<Media>

    @Query("SELECT id FROM isi WHERE dihapus IS NOT NULL AND dihapus <= :batas")
    abstract fun lewatBatas(batas: Long): List<String>

    @Query("SELECT * FROM isi ORDER BY id") abstract fun semuaIsi(): List<Isi>
    @Query("SELECT * FROM media ORDER BY id") abstract fun semuaMedia(): List<Media>
    @Query("SELECT * FROM butir ORDER BY id") abstract fun semuaButir(): List<Butir>
    @Query("SELECT * FROM isi_label ORDER BY isiId, labelId") abstract fun semuaIsiLabel(): List<IsiLabel>
    @Query("DELETE FROM label") abstract fun hapusSemuaLabel()

    @Transaction
    open fun semua() = IsiCadangan(semuaIsi(), semuaMedia(), semuaButir(), labelLangsung().sortedBy { it.id }, semuaIsiLabel())

    /** Isi yang lebih baru menang. Versi HP yang kalah tetapi berbeda disimpan sebagai isi terpisah. */
    @Transaction
    open fun gabung(c: IsiCadangan, idBaru: () -> String): Int {
        if (semuaIsi().isEmpty()) hapusSemuaLabel()
        val lokal = labelLangsung()
        val petaLabel = c.label.associate { l ->
            val ada = lokal.firstOrNull { it.id == l.id } ?: lokal.firstOrNull { it.nama.equals(l.nama, ignoreCase = true) }
            if (ada == null) simpanLabel(l)
            l.id to (ada?.id ?: l.id)
        }
        val media = c.media.groupBy { it.isiId }
        val butir = c.butir.groupBy { it.isiId }
        val label = c.isiLabel.groupBy { it.isiId }
        var jumlah = 0
        for (isi in c.isi) {
            val lama = ambil(isi.id)
            if (lama != null && lama.isi.diubah >= isi.diubah) continue
            val butirBaru = butir[isi.id].orEmpty()
            if (lama != null && (lama.isi.teks != isi.teks || lama.isi.judul != isi.judul || (lama.isi.cerita != null && lama.isi.cerita != isi.cerita) || lama.butir.map { it.teks }.toSet() != butirBaru.map { it.teks }.toSet())) {
                val id = idBaru()
                simpan(lama.isi.copy(id = id, judul = "${lama.isi.judul} (versi HP ini)".trim()))
                tambahButir(lama.butir.map { it.copy(id = idBaru(), isiId = id) })
            }
            gantiButir(isi, butirBaru)
            gantiLabel(isi, label[isi.id].orEmpty().mapNotNull { petaLabel[it.labelId] }.toSet())
            media[isi.id].orEmpty().forEach(::simpanMedia)
            jumlah++
        }
        return jumlah
    }

    @Query("SELECT EXISTS(SELECT 1 FROM isi WHERE dibuat >= :waktu AND dihapus IS NULL)") abstract fun adaSejak(waktu: Long): Boolean

    @Upsert abstract fun simpan(isi: Isi)
    @Upsert abstract fun simpanMedia(media: Media)
    @Upsert abstract fun simpanLabel(label: Label)
    @Insert abstract fun tambahButir(butir: List<Butir>)
    @Insert abstract fun tambahIsiLabel(daftar: List<IsiLabel>)
    @Query("DELETE FROM isi WHERE id = :id") abstract fun hapusIsi(id: String)
    @Query("DELETE FROM media WHERE id = :id") abstract fun hapusMedia(id: String)
    @Query("DELETE FROM media WHERE isiId = :isiId") abstract fun hapusMediaIsi(isiId: String)
    @Query("DELETE FROM butir WHERE isiId = :isiId") abstract fun hapusButir(isiId: String)
    @Query("DELETE FROM isi_label WHERE isiId = :isiId") abstract fun lepasLabelIsi(isiId: String)
    @Query("DELETE FROM isi_label WHERE labelId = :labelId") abstract fun lepasLabel(labelId: String)
    @Query("DELETE FROM label WHERE id = :id") abstract fun hapusLabelSaja(id: String)

    @Transaction
    open fun ubah(id: String, ubah: (Isi) -> Isi) {
        ambil(id)?.let { simpan(ubah(it.isi)) }
    }

    @Transaction
    open fun gantiButir(isi: Isi, butir: List<Butir>) {
        simpan(isi)
        hapusButir(isi.id)
        tambahButir(butir)
    }

    @Transaction
    open fun gantiLabel(isi: Isi, labelId: Set<String>) {
        simpan(isi)
        lepasLabelIsi(isi.id)
        tambahIsiLabel(labelId.map { IsiLabel(isi.id, it) })
    }

    @Transaction
    open fun hapusLabel(id: String) {
        lepasLabel(id)
        hapusLabelSaja(id)
    }

    @Transaction
    open fun hapusPermanen(id: String) {
        hapusMediaIsi(id)
        hapusButir(id)
        lepasLabelIsi(id)
        hapusIsi(id)
    }
}
