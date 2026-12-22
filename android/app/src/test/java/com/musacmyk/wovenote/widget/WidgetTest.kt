package com.musacmyk.wovenote.widget

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.musacmyk.wovenote.R
import com.musacmyk.wovenote.ui.Mulai
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WidgetTest {
    private val c = ApplicationProvider.getApplicationContext<Context>()

    @Test fun tiap_tombol_membuka_cara_yang_benar() = Mulai.entries.forEach { assertEquals(it, mulaiDari(intentCatat(c, it))) }

    @Test fun tiga_intent_tidak_saling_menimpa() {
        val (a, b, d) = Mulai.entries.map { intentCatat(c, it) }
        assertFalse(a.filterEquals(b)); assertFalse(b.filterEquals(d)); assertFalse(a.filterEquals(d))
    }

    @Test fun intent_biasa_bukan_catat() = assertNull(mulaiDari(Intent(Intent.ACTION_MAIN)))

    @Test fun widget_tidak_memuat_isi() {
        val teks = mutableListOf<String>()
        fun telusuri(v: View) { if (v is TextView) teks += v.text.toString(); if (v is ViewGroup) (0 until v.childCount).forEach { telusuri(v.getChildAt(it)) } }
        telusuri(LayoutInflater.from(c).inflate(R.layout.widget_catat, null))
        assertEquals(listOf("Wovenote", "Ketik", "Suara", "Foto"), teks)
    }
}
