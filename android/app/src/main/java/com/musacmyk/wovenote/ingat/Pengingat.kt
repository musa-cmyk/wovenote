package com.musacmyk.wovenote.ingat

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.WovenoteApp
import com.musacmyk.wovenote.ui.Mulai
import com.musacmyk.wovenote.widget.intentCatat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private const val KANAL = "pengingat"

/** Paling banyak sekali sehari, dan diam kalau hari ini sudah mencatat. Isi catatan tidak pernah ditampilkan. */
object Pengingat {
    fun atur(context: Context, menitSehari: Int?) {
        val kerja = WorkManager.getInstance(context)
        if (menitSehari == null) kerja.cancelUniqueWork(KANAL) else jadwalkan(context, menitSehari, ExistingWorkPolicy.REPLACE)
    }

    internal fun jadwalkan(context: Context, menitSehari: Int, cara: ExistingWorkPolicy) {
        val jeda = jedaKe(menitSehari / 60, menitSehari % 60, LocalDateTime.now())
        WorkManager.getInstance(context).enqueueUniqueWork(KANAL, cara, OneTimeWorkRequestBuilder<PekerjaPengingat>().setInitialDelay(jeda).build())
    }

    fun bolehTampil(context: Context) = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun tampilkan(context: Context) {
        if (!bolehTampil(context)) return
        val kabar = context.getSystemService(NotificationManager::class.java)
        kabar.createNotificationChannel(NotificationChannel(KANAL, "Pengingat mencatat", NotificationManager.IMPORTANCE_DEFAULT))
        val ketuk = PendingIntent.getActivity(context, 1, intentCatat(context, Mulai.KETIK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        kabar.notify(1, NotificationCompat.Builder(context, KANAL).setSmallIcon(R.drawable.ikon_ketik).setContentTitle("Ada momen hari ini?")
            .setContentText("Beberapa kata saja cukup.").setContentIntent(ketuk).setAutoCancel(true).build())
    }
}

class PekerjaPengingat(context: Context, param: WorkerParameters) : CoroutineWorker(context, param) {
    override suspend fun doWork(): Result {
        val app = applicationContext as WovenoteApp
        val menit = app.pengaturan.pengingat ?: return Result.success()
        val awalHari = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (!app.repo.adaSejak(awalHari)) Pengingat.tampilkan(app)
        // APPEND: menunggu pekerjaan ini selesai, jadi tidak membatalkan dirinya sendiri.
        Pengingat.jadwalkan(app, menit, ExistingWorkPolicy.APPEND_OR_REPLACE)
        return Result.success()
    }
}
