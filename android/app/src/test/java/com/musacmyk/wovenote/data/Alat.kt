package com.musacmyk.wovenote.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider

fun dbUji(): Db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), Db::class.java)
    .allowMainThreadQueries().build()
