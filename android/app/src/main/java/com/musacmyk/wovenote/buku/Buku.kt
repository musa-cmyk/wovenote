package com.musacmyk.wovenote.buku

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.musacmyk.wovenote.data.IsiLengkap
import com.musacmyk.wovenote.data.Jenis
import com.musacmyk.wovenote.ui.tanggalBuku
import java.io.File
import java.io.OutputStream
import java.time.LocalDate
import kotlin.math.sqrt

/** A5 dalam titik PDF (1/72 inci). */
private const val LEBAR = 420
private const val TINGGI = 595
private const val TEPI = 50
private const val BAWAH = TINGGI - 58
private const val LEBAR_ISI = LEBAR - 2 * TEPI
private const val HITAM = 0xFF16181D.toInt()
private const val ABU = 0xFF666A73.toInt()

/** Membagi baris ke halaman. Rentang pertama kosong berarti tidak ada baris yang muat di sisa halaman ini. */
fun potong(tinggi: List<Int>, sisa: Int, penuh: Int): List<IntRange> {
    val hasil = mutableListOf<IntRange>()
    var awal = 0
    var ruang = sisa
    while (awal < tinggi.size) {
        var akhir = awal
        var pakai = 0
        while (akhir < tinggi.size && pakai + tinggi[akhir] <= ruang) pakai += tinggi[akhir++]
        if (akhir == awal && (hasil.isNotEmpty() || ruang >= penuh)) akhir++
        hasil += if (akhir == awal) IntRange.EMPTY else awal until akhir
        awal = akhir
        ruang = penuh
    }
    return hasil
}

fun untukBuku(semua: List<IsiLengkap>, dari: LocalDate, sampai: LocalDate): List<IsiLengkap> = semua.filter {
    it.isi.jenis == Jenis.CERITA && it.isi.dihapus == null && it.isi.tanggal in dari.toEpochDay()..sampai.toEpochDay() &&
        (it.isi.teks.isNotBlank() || !it.isi.cerita.isNullOrBlank() || it.media.any { m -> m.jenis == "foto" })
}.sortedWith(compareBy({ it.isi.tanggal }, { it.isi.dibuat }))

/** Tempat menggambar halaman; dipisah supaya tata letaknya bisa diuji tanpa pembuat PDF Android. */
interface Kertas {
    fun halaman(nomor: Int, lebar: Int, tinggi: Int): Canvas
    fun selesaiHalaman()
}

private class KertasPdf(private val dokumen: PdfDocument) : Kertas {
    private var kini: PdfDocument.Page? = null
    override fun halaman(nomor: Int, lebar: Int, tinggi: Int): Canvas = dokumen.startPage(PdfDocument.PageInfo.Builder(lebar, tinggi, nomor).create()).also { kini = it }.canvas
    override fun selesaiHalaman() {
        kini?.let(dokumen::finishPage)
        kini = null
    }
}

/** Mengembalikan jumlah halaman. */
fun tulisBuku(cerita: List<IsiLengkap>, judul: String, rentang: String, folder: File, keluar: OutputStream): Int {
    val dokumen = PdfDocument()
    val kertas = KertasPdf(dokumen)
    try {
        return susunBuku(cerita, judul, rentang, folder, kertas).also { dokumen.writeTo(keluar) }
    } finally {
        // close() menolak halaman yang masih terbuka dan akan menutupi kesalahan aslinya.
        runCatching { kertas.selesaiHalaman() }
        dokumen.close()
    }
}

fun susunBuku(cerita: List<IsiLengkap>, judul: String, rentang: String, folder: File, kertas: Kertas): Int {
    val buku = Penulis(kertas)
    val sisi = sisiFoto(cerita.sumOf { i -> i.media.count { it.jenis == "foto" } })
    buku.sampul(judul, rentang)
    for ((n, i) in cerita.withIndex()) {
        buku.mulaiCerita(n == 0)
        buku.teks(tanggalBuku(LocalDate.ofEpochDay(i.isi.tanggal)), huruf(9f, ABU), 4)
        if (i.isi.judul.isNotBlank()) buku.teks(i.isi.judul.trim(), huruf(17f, HITAM, Typeface.BOLD), 10)
        buku.teks((i.isi.cerita?.takeIf { it.isNotBlank() } ?: i.isi.teks).trim(), huruf(11f, HITAM), 12)
        i.media.filter { it.jenis == "foto" }.forEach { m -> bacaFoto(File(folder, m.berkas), sisi)?.let { buku.foto(it); it.recycle() } }
    }
    buku.selesai()
    return buku.halaman
}

private fun huruf(ukuran: Float, warna: Int, gaya: Int = Typeface.NORMAL) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = ukuran
    color = warna
    typeface = Typeface.create(Typeface.SERIF, gaya)
}

private class Penulis(private val kertas: Kertas) {
    var halaman = 0
        private set
    private var kini: Canvas? = null
    private var y = TEPI
    private val kanvas: Canvas get() = kini!!

    private fun halamanBaru() {
        tutup()
        halaman++
        kini = kertas.halaman(halaman, LEBAR, TINGGI)
        y = TEPI
    }

    private fun tutup() {
        val h = kini ?: return
        if (halaman > 1) h.drawText("$halaman", LEBAR / 2f, TINGGI - 28f, huruf(8.5f, ABU).apply { textAlign = Paint.Align.CENTER })
        kertas.selesaiHalaman()
        kini = null
    }

    fun sampul(judul: String, rentang: String) {
        halamanBaru()
        y = 200
        teks(judul, huruf(30f, HITAM, Typeface.BOLD), 14, Layout.Alignment.ALIGN_CENTER)
        teks(rentang, huruf(12f, ABU), 0, Layout.Alignment.ALIGN_CENTER)
    }

    /** Cerita baru melanjutkan halaman yang sama kalau ruangnya masih lega. */
    fun mulaiCerita(pertama: Boolean) {
        if (pertama || y > TINGGI * 2 / 3) halamanBaru() else {
            kanvas.drawLine(LEBAR / 2f - 18, y + 8f, LEBAR / 2f + 18, y + 8f, Paint().apply { color = ABU; strokeWidth = 0.6f })
            y += 30
        }
    }

    fun teks(isi: String, cat: TextPaint, jarak: Int, rata: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL) {
        if (isi.isEmpty()) return
        val tata = StaticLayout.Builder.obtain(isi, 0, isi.length, cat, LEBAR_ISI).setLineSpacing(0f, 1.32f).setAlignment(rata).build()
        val tinggi = (0 until tata.lineCount).map { tata.getLineBottom(it) - tata.getLineTop(it) }
        potong(tinggi, BAWAH - y, BAWAH - TEPI).forEachIndexed { n, baris ->
            if (n > 0) halamanBaru()
            if (baris.isEmpty()) return@forEachIndexed
            val atas = tata.getLineTop(baris.first)
            val bawah = tata.getLineBottom(baris.last)
            kanvas.save()
            kanvas.translate(TEPI.toFloat(), (y - atas).toFloat())
            kanvas.clipRect(0, atas, LEBAR_ISI, bawah)
            tata.draw(kanvas)
            kanvas.restore()
            y += bawah - atas
        }
        y += jarak
    }

    fun foto(b: Bitmap) {
        val skala = minOf(LEBAR_ISI / b.width.toFloat(), 300f / b.height)
        val lebar = b.width * skala
        val tinggi = b.height * skala
        if (y + tinggi > BAWAH) halamanBaru()
        val kiri = TEPI + (LEBAR_ISI - lebar) / 2
        kanvas.drawBitmap(b, null, RectF(kiri, y.toFloat(), kiri + lebar, y + tinggi), Paint(Paint.FILTER_BITMAP_FLAG))
        y += tinggi.toInt() + 12
    }

    fun selesai() = tutup()
}

/** PdfDocument menahan semua foto sampai ditulis, jadi sisi terpanjangnya mengecil kalau fotonya banyak (total sekitar 250 MB, 4 byte per piksel, rasio 4:3). */
fun sisiFoto(jumlah: Int): Int = sqrt(250_000_000.0 / (3 * maxOf(1, jumlah))).toInt().coerceIn(400, 1_000)

/** Diperkecil supaya PDF tidak membengkak; null kalau berkasnya hilang atau rusak. */
private fun bacaFoto(f: File, sisi: Int): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= 28) ImageDecoder.decodeBitmap(ImageDecoder.createSource(f)) { d, info, _ ->
        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val terbesar = maxOf(info.size.width, info.size.height)
        if (terbesar > sisi) d.setTargetSize(maxOf(1, info.size.width * sisi / terbesar), maxOf(1, info.size.height * sisi / terbesar))
    } else {
        val ukuran = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, ukuran)
        var bagi = 1
        while (maxOf(ukuran.outWidth, ukuran.outHeight) / (bagi * 2) >= sisi) bagi *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = bagi })
    }
}.getOrNull()
