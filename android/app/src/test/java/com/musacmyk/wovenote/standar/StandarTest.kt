package com.musacmyk.wovenote.standar

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class StandarTest {
    @Test fun hanya_menunjuk_repo_sendiri() {
        listOf(StandarConfig.INFO_URL, StandarConfig.RELEASES_API, StandarConfig.REPO_URL).forEach { assertTrue(it, it.startsWith("https://") && it.contains("musa-cmyk/wovenote")) }
        assertEquals("Dibuat oleh musa-cmyk · Ruang Digital", StandarConfig.ATTRIBUTION)
    }

    @Test fun info_di_repo_bisa_dibaca() {
        val o = JSONObject(File("../../meta/info.json").readText())
        assertEquals(1, o.getInt("schema"))
        assertEquals(StandarConfig.DEFAULT_SAWERIA, o.getJSONObject("donation").getString("saweria"))
        assertTrue(o.getJSONArray("announcements").getJSONObject(0).getString("title").isNotBlank())
    }

    @Test fun versi_dibandingkan_dengan_benar() {
        assertTrue(Semver.compare("1.0.0", "0.1.99") > 0)
        assertTrue(Semver.compare("v1.0.10", "1.0.9") > 0)
        assertEquals("tag uji bukan versi", 0, Semver.compare("uji-19", "0.1.19"))
    }
}
