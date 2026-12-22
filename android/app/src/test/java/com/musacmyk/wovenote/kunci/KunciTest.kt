package com.musacmyk.wovenote.kunci

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KunciTest {
    private fun aktif() = AturanKunci(aktif = true)

    @Test fun mati_tidak_pernah_minta() = assertFalse(AturanKunci(aktif = false).harusMinta(0, true, Tujuan.LAINNYA))

    @Test fun buka_pertama_minta() = assertTrue(aktif().harusMinta(0, true, Tujuan.LAINNYA))

    @Test fun kembali_sebelum_60_detik_tidak_minta() {
        val k = aktif(); k.terbuka(); k.keLatar(1_000)
        assertFalse(k.harusMinta(60_999, true, Tujuan.LAINNYA))
        assertFalse("waktu di latar tidak menumpuk", k.harusMinta(500_000, true, Tujuan.LAINNYA))
    }

    @Test fun kembali_setelah_60_detik_minta() {
        val k = aktif(); k.terbuka(); k.keLatar(1_000)
        assertTrue(k.harusMinta(61_000, true, Tujuan.LAINNYA))
        assertTrue("tetap terkunci sampai dibuka", k.harusMinta(61_001, true, Tujuan.LAINNYA))
    }

    @Test fun catat_baru_boleh_tanpa_kunci() = assertFalse(aktif().harusMinta(0, true, Tujuan.CATAT_BARU))

    @Test fun setelah_catat_baru_beranda_tetap_terkunci() {
        val k = aktif(); k.harusMinta(0, true, Tujuan.CATAT_BARU)
        assertTrue(k.harusMinta(1, true, Tujuan.LAINNYA))
    }

    @Test fun kunci_hp_dihapus_tidak_terkunci_selamanya() = assertFalse(aktif().harusMinta(0, false, Tujuan.LAINNYA))
}
