package com.musacmyk.wovenote.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation

/** BARU = "Belum dirapikan": hasil catat cepat yang belum dipilih jenisnya. */
enum class Jenis { BARU, CERITA, CATATAN, CEKLIS }

@Entity(tableName = "isi")
data class Isi(
    @PrimaryKey val id: String,
    val jenis: Jenis = Jenis.BARU,
    /** LocalDate.toEpochDay() */
    val tanggal: Long,
    val judul: String = "",
    /** Tulisan asli; tidak pernah ditimpa proses otomatis. */
    val teks: String = "",
    /** Hasil rapian AI, dipakai mulai Tahap 3. */
    val cerita: String? = null,
    val dibuat: Long,
    val diubah: Long,
    val dihapus: Long? = null,
)

@Entity(tableName = "media", indices = [Index("isiId")])
data class Media(
    @PrimaryKey val id: String,
    val isiId: String,
    /** "foto" atau "suara" */
    val jenis: String,
    /** Nama relatif di folder media. */
    val berkas: String,
    val urutan: Int,
    val dibuat: Long,
)

@Entity(tableName = "butir", indices = [Index("isiId")])
data class Butir(@PrimaryKey val id: String, val isiId: String, val teks: String, val selesai: Boolean, val urutan: Int)

@Entity(tableName = "label")
data class Label(@PrimaryKey val id: String, val nama: String)

@Entity(tableName = "isi_label", primaryKeys = ["isiId", "labelId"], indices = [Index("labelId")])
data class IsiLabel(val isiId: String, val labelId: String)

/** Seluruh isi basis data, untuk cadangan. */
data class IsiCadangan(val isi: List<Isi>, val media: List<Media>, val butir: List<Butir>, val label: List<Label>, val isiLabel: List<IsiLabel>)

data class IsiLengkap(
    @Embedded val isi: Isi,
    @Relation(parentColumn = "id", entityColumn = "isiId") val media: List<Media>,
    @Relation(parentColumn = "id", entityColumn = "isiId") val butir: List<Butir>,
    @Relation(parentColumn = "id", entityColumn = "id", associateBy = Junction(IsiLabel::class, parentColumn = "isiId", entityColumn = "labelId"))
    val label: List<Label>,
) {
    /** Room tidak menjamin urutan relasi. */
    fun urut() = copy(media = media.sortedBy { it.urutan }, butir = butir.sortedBy { it.urutan }, label = label.sortedBy { it.nama.lowercase() })
}
