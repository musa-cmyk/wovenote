package com.musacmyk.wovenote.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.musacmyk.wovenote.MainActivity
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.ui.Mulai

private const val AKSI = "com.musacmyk.wovenote.CATAT_"

/** Aksi berbeda per tombol; kalau hanya extra yang berbeda, Android menganggap ketiganya sama. */
fun intentCatat(context: Context, mulai: Mulai): Intent = Intent(context, MainActivity::class.java)
    .setAction(AKSI + mulai.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

fun mulaiDari(intent: Intent?): Mulai? = Mulai.entries.firstOrNull { intent?.action == AKSI + it.name }

/** Tiga tombol di layar depan. Sengaja tidak menampilkan isi catatan. */
class WidgetCatat : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val tampilan = RemoteViews(context.packageName, R.layout.widget_catat)
        listOf(R.id.tombol_ketik to Mulai.KETIK, R.id.tombol_suara to Mulai.SUARA, R.id.tombol_foto to Mulai.FOTO).forEach { (id, mulai) ->
            tampilan.setOnClickPendingIntent(id, PendingIntent.getActivity(context, 0, intentCatat(context, mulai), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        }
        manager.updateAppWidget(ids, tampilan)
    }
}
