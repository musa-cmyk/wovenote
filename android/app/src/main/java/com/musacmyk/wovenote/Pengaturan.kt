package com.musacmyk.wovenote

import android.content.Context
import com.musacmyk.wovenote.ai.MODEL_BAWAAN

enum class IzinSuara { TANYA, YA, TIDAK }

/** Pengaturan kecil yang hanya berlaku di HP ini. */
class Pengaturan(context: Context) {
    private val prefs = context.getSharedPreferences("pengaturan", Context.MODE_PRIVATE)

    var kunci: Boolean
        get() = prefs.getBoolean("kunci", false)
        set(v) = prefs.edit().putBoolean("kunci", v).apply()

    var modelAi: String
        get() = prefs.getString("model_ai", null) ?: MODEL_BAWAAN
        set(v) = prefs.edit().putString("model_ai", v).apply()

    /** Pengguna sudah membaca penjelasan bahwa tulisan dikirim ke Gemini. */
    var izinAi: Boolean
        get() = prefs.getBoolean("izin_ai", false)
        set(v) = prefs.edit().putBoolean("izin_ai", v).apply()

    /** Boleh tidaknya rekaman dikirim ke layanan suara bawaan HP. */
    var izinSuara: IzinSuara
        get() = IzinSuara.entries.firstOrNull { it.name == prefs.getString("izin_suara", null) } ?: IzinSuara.TANYA
        set(v) = prefs.edit().putString("izin_suara", v.name).apply()
}
