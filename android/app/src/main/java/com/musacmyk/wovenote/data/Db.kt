package com.musacmyk.wovenote.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/** Jangan pernah memakai fallbackToDestructiveMigration: isinya kenangan orang. */
@Database(entities = [Isi::class, Media::class, Butir::class, Label::class, IsiLabel::class], version = 1)
abstract class Db : RoomDatabase() {
    abstract fun dao(): IsiDao

    companion object {
        /** ID tetap supaya label yang sama tidak menjadi ganda saat sinkron antarperangkat. */
        private val LABEL_AWAL = listOf("Keluarga", "Sekolah", "Kuliah", "Ide")

        fun buka(context: Context): Db = Room.databaseBuilder(context, Db::class.java, "wovenote.db")
            .addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) = LABEL_AWAL.forEach {
                    db.execSQL("INSERT INTO label (id, nama) VALUES (?, ?)", arrayOf("awal-${it.lowercase()}", it))
                }
            }).build()
    }
}
