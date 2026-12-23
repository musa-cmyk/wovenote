package com.musacmyk.wovenote.kartu

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.musacmyk.wovenote.media.potongTengah
import java.io.File
import java.io.IOException

enum class Gaya(val nama: String, val latar: Int, val tinta: Int, val redup: Int) {
    TERANG("Terang", 0xFFF7F7F3.toInt(), 0xFF16181D.toInt(), 0xFF666A73.toInt()),
    MALAM("Malam", 0xFF14213D.toInt(), 0xFFF7F7F3.toInt(), 0xFFAEB8D0.toInt()),
    SEJUK("Sejuk", 0xFFEAF8C2.toInt(), 0xFF243300.toInt(), 0xFF55683A.toInt()),
}

class Kartu(val gambar: Bitmap, /** Ceritanya terlalu panjang untuk satu gambar. */ val terpotong: Boolean)

const val LEBAR_KARTU = 1080
const val TINGGI_KARTU = 1920
private const val TEPI = 84
private const val LEBAR_ISI = LEBAR_KARTU - 2 * TEPI

/** Sengaja tanpa nama aplikasi: gambar ini milik pengguna. */
fun buatKartu(judul: String, teks: String, tanggal: String, foto: Bitmap?, gaya: Gaya): Kartu {
    val tinggiFoto = foto?.let { (LEBAR_KARTU * it.height / it.width).coerceIn(600, LEBAR_KARTU) } ?: 0
    val atas = tinggiFoto + if (foto == null) TEPI + 20 else 64
    val tata = mutableListOf(susun(tanggal, huruf(32f, gaya.redup)))
    if (judul.isNotBlank()) tata += susun(judul.trim(), huruf(64f, gaya.tinta, Typeface.BOLD), 3)
    val pendek = foto == null && judul.isBlank() && teks.length <= 140
    val isi = teks.trim()
    var terpotong = false
    if (isi.isNotEmpty()) {
        val cat = huruf(if (pendek) 58f else 42f, gaya.tinta)
        val penuh = susun(isi, cat)
        val ruang = TINGGI_KARTU - TEPI - atas - tata.sumOf { it.height + JARAK }
        val muat = (0 until penuh.lineCount).count { penuh.getLineBottom(it) <= ruang }
        terpotong = muat < penuh.lineCount
        tata += if (terpotong) susun(ringkas(isi, penuh.getLineEnd(maxOf(0, muat - 1))), cat, maxOf(1, muat)) else penuh
    }
    val isiTinggi = tata.sumOf { it.height + JARAK } - JARAK
    val tinggi = maxOf(if (foto == null) LEBAR_KARTU else 0, atas + isiTinggi + TEPI)
    val gambar = Bitmap.createBitmap(LEBAR_KARTU, tinggi, Bitmap.Config.ARGB_8888)
    val kanvas = Canvas(gambar)
    kanvas.drawColor(gaya.latar)
    if (foto != null) kanvas.drawBitmap(foto, potongTengah(foto.width, foto.height, LEBAR_KARTU, tinggiFoto), RectF(0f, 0f, LEBAR_KARTU.toFloat(), tinggiFoto.toFloat()), Paint(Paint.FILTER_BITMAP_FLAG))
    var y = if (foto == null) (tinggi - isiTinggi) / 2 else atas
    tata.forEach {
        kanvas.save()
        kanvas.translate(TEPI.toFloat(), y.toFloat())
        it.draw(kanvas)
        kanvas.restore()
        y += it.height + JARAK
    }
    return Kartu(gambar, terpotong)
}

private const val JARAK = 28

/** Dipotong di batas kata sebelum [akhir], dengan ruang untuk tanda elipsis. */
fun ringkas(teks: String, akhir: Int): String {
    val potong = teks.take(maxOf(0, akhir - 2))
    val batas = potong.indexOfLast { it.isWhitespace() }
    return (if (batas > potong.length / 2) potong.take(batas) else potong).trimEnd().trimEnd(',', '.', ';', ':') + "…"
}

private fun huruf(ukuran: Float, warna: Int, gaya: Int = Typeface.NORMAL) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = ukuran
    color = warna
    typeface = Typeface.create(Typeface.SERIF, gaya)
}

private fun susun(teks: String, cat: TextPaint, maks: Int = Int.MAX_VALUE): StaticLayout =
    StaticLayout.Builder.obtain(teks, 0, teks.length, cat, LEBAR_ISI).setLineSpacing(0f, 1.3f).setMaxLines(maks).setEllipsize(android.text.TextUtils.TruncateAt.END).build()

/** Berkas sementara di cache; yang lebih tua dari sehari dibuang karena penerimanya sudah selesai membaca. */
fun simpanUntukDikirim(context: Context, gambar: Bitmap): Uri {
    val folder = File(context.cacheDir, "bagikan").apply { mkdirs() }
    val kini = System.currentTimeMillis()
    folder.listFiles()?.filter { kini - it.lastModified() > 86_400_000L }?.forEach { it.delete() }
    val f = File(folder, "cerita-$kini.jpg")
    f.outputStream().use { if (!gambar.compress(Bitmap.CompressFormat.JPEG, 92, it)) throw IOException("Gambar tidak bisa ditulis") }
    return FileProvider.getUriForFile(context, context.packageName + ".bagikan", f)
}

fun intentKirimGambar(uri: Uri): Intent = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri)
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).apply { clipData = ClipData.newRawUri(null, uri) }
