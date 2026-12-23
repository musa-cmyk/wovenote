package com.musacmyk.wovenote.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.media.ExifInterface
import android.os.Build
import java.io.File

/** Diperkecil supaya hemat memori; null kalau berkasnya hilang atau rusak. */
fun bacaFoto(f: File, sisi: Int): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= 28) return@runCatching ImageDecoder.decodeBitmap(ImageDecoder.createSource(f)) { d, info, _ ->
        d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val terbesar = maxOf(info.size.width, info.size.height)
        if (terbesar > sisi) d.setTargetSize(maxOf(1, info.size.width * sisi / terbesar), maxOf(1, info.size.height * sisi / terbesar))
    }
    val ukuran = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(f.path, ukuran)
    var bagi = 1
    while (maxOf(ukuran.outWidth, ukuran.outHeight) / (bagi * 2) >= sisi) bagi *= 2
    val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = bagi })
    // ImageDecoder memutar foto sendiri; di Android 8 harus dibaca dari EXIF.
    val putar = when (ExifInterface(f.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) { 3 -> 180f; 6 -> 90f; 8 -> 270f; else -> 0f }
    if (putar == 0f) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(putar) }, true)
}.getOrNull()

/** Bagian tengah foto [lebar]x[tinggi] yang mengisi penuh kotak [kotakLebar]x[kotakTinggi]. */
fun potongTengah(lebar: Int, tinggi: Int, kotakLebar: Int, kotakTinggi: Int): Rect {
    val skala = minOf(lebar / kotakLebar.toFloat(), tinggi / kotakTinggi.toFloat())
    val l = (kotakLebar * skala).toInt().coerceIn(1, lebar)
    val t = (kotakTinggi * skala).toInt().coerceIn(1, tinggi)
    return Rect((lebar - l) / 2, (tinggi - t) / 2, (lebar + l) / 2, (tinggi + t) / 2)
}
