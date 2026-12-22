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
