package com.musacmyk.wovenote.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val GUDANG = "AndroidKeyStore"
private const val NAMA = "wovenote-ai"
private const val PANJANG_IV = 12

/** Key Gemini milik pengguna, terenkripsi dengan kunci di Android Keystore. Tidak ikut cadangan. */
class KunciAi(context: Context) {
    private val prefs = context.getSharedPreferences("ai", Context.MODE_PRIVATE)
    val terpasang get() = prefs.contains("kunci")

    /** false jika HP menolak menyimpan dengan aman; key tidak pernah disimpan tanpa enkripsi. */
    fun simpan(kunci: String): Boolean = runCatching {
        val sandi = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, kunciHp()) }
        val data = sandi.iv + sandi.doFinal(kunci.trim().toByteArray())
        prefs.edit().putString("kunci", Base64.encodeToString(data, Base64.NO_WRAP)).apply()
    }.isSuccess

    fun ambil(): String? = try {
        prefs.getString("kunci", null)?.let {
            val data = Base64.decode(it, Base64.NO_WRAP)
            val sandi = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.DECRYPT_MODE, kunciHp(), GCMParameterSpec(128, data, 0, PANJANG_IV)) }
            sandi.doFinal(data, PANJANG_IV, data.size - PANJANG_IV).decodeToString()
        }
    } catch (e: GeneralSecurityException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }

    fun hapus() = prefs.edit().remove("kunci").apply()

    private fun kunciHp(): SecretKey {
        val gudang = KeyStore.getInstance(GUDANG).apply { load(null) }
        (gudang.getKey(NAMA, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, GUDANG).apply {
            init(KeyGenParameterSpec.Builder(NAMA, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        }.generateKey()
    }
}
