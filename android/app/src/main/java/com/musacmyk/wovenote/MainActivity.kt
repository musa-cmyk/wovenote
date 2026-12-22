package com.musacmyk.wovenote

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.activity.viewModels
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.musacmyk.wovenote.kunci.Tujuan
import com.musacmyk.wovenote.ui.BerandaUi
import com.musacmyk.wovenote.ui.BukuUi
import com.musacmyk.wovenote.ui.CadanganUi
import com.musacmyk.wovenote.ui.CariUi
import com.musacmyk.wovenote.ui.CatatUi
import com.musacmyk.wovenote.ui.DetailUi
import com.musacmyk.wovenote.ui.IkonTeks
import com.musacmyk.wovenote.ui.Layar
import com.musacmyk.wovenote.ui.Navigasi
import com.musacmyk.wovenote.ui.PengaturanAiUi
import com.musacmyk.wovenote.ui.PengaturanUi
import com.musacmyk.wovenote.ui.Pesan
import com.musacmyk.wovenote.ui.RapiUi
import com.musacmyk.wovenote.ui.RapikanUi
import com.musacmyk.wovenote.ui.SampahUi
import com.musacmyk.wovenote.ui.WovenoteTheme
import com.musacmyk.wovenote.ui.ikon
import com.musacmyk.wovenote.widget.mulaiDari

/** FragmentActivity dibutuhkan BiometricPrompt. */
class MainActivity : FragmentActivity() {
    private val app get() = application as WovenoteApp
    private val nav: Navigasi by viewModels()
    private val pengamanHp by lazy { getSystemService(KeyguardManager::class.java) }
    private var latarSejak: Long? = null
    private val konfirmasiHp = registerForActivityResult(StartActivityForResult()) { if (it.resultCode == RESULT_OK) kunciTerbuka() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        amankanLayar()
        if (savedInstanceState == null) terima(intent)
        setContent { WovenoteTheme { Isi() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        terima(intent)
    }

    /** Dibuka dari daftar aplikasi terakhir membawa intent lama, jadi tidak dianggap ketukan widget baru. */
    private fun terima(intent: Intent?) {
        val mulai = mulaiDari(intent) ?: return
        if (intent!!.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        latarSejak = null
        nav.buka(Layar.Catat(app.catatVm(null), mulai, dariWidget = true))
        nav.terkunci = harusMinta(Tujuan.CATAT_BARU)
    }

    override fun onStart() {
        super.onStart()
        if (app.aturanKunci.aktif && !pengamanHp.isDeviceSecure) {
            aturKunci(false)
            nav.pesan = Pesan("Kunci aplikasi dimatikan karena HP ini tidak lagi memakai kunci layar.")
        }
        val lamaPergi = latarSejak?.let { SystemClock.elapsedRealtime() - it >= 60_000 } ?: false
        latarSejak = null
        val catatBaru = (nav.puncak as? Layar.Catat)?.dariWidget == true && !lamaPergi
        nav.terkunci = harusMinta(if (catatBaru) Tujuan.CATAT_BARU else Tujuan.LAINNYA)
    }

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        app.cadangan.jadwalkan()
        latarSejak = SystemClock.elapsedRealtime()
        app.aturanKunci.keLatar(SystemClock.elapsedRealtime())
    }

    private fun harusMinta(tujuan: Tujuan) = app.aturanKunci.harusMinta(SystemClock.elapsedRealtime(), pengamanHp.isDeviceSecure, tujuan)

    private fun kembali() {
        val catat = nav.puncak as? Layar.Catat
        // Belum dibuka kuncinya: tutup aplikasi, jangan perlihatkan Beranda walau sekejap.
        if (catat?.dariWidget == true && harusMinta(Tujuan.LAINNYA)) {
            nav.tutupCatat()
            finish()
        } else nav.kembali()
    }

    private fun aturKunci(nyala: Boolean): Boolean {
        if (nyala && !pengamanHp.isDeviceSecure) {
            nav.pesan = Pesan("Pasang dulu PIN, pola, atau sidik jari di pengaturan HP.")
            return false
        }
        app.pengaturan.kunci = nyala
        app.aturanKunci.aktif = nyala
        if (nyala) app.aturanKunci.terbuka()
        amankanLayar()
        return nyala
    }

    private fun amankanLayar() {
        if (app.aturanKunci.aktif) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    private fun kunciTerbuka() {
        app.aturanKunci.terbuka()
        latarSejak = null
        nav.terkunci = false
    }

    private fun bukaKunci() {
        if (Build.VERSION.SDK_INT < 28) {
            @Suppress("DEPRECATION")
            pengamanHp.createConfirmDeviceCredentialIntent("Buka Wovenote", null)?.let(konfirmasiHp::launch)
            return
        }
        val panggil = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = kunciTerbuka()
        }
        BiometricPrompt(this, ContextCompat.getMainExecutor(this), panggil).authenticate(
            BiometricPrompt.PromptInfo.Builder().setTitle("Buka Wovenote").setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL).build(),
        )
    }

    @Composable
    private fun Isi() {
        val kabar = remember { SnackbarHostState() }
        val pesan = nav.pesan
        val ingatan = rememberSaveableStateHolder()
        LaunchedEffect(nav.tumpukan.size) { if (Layar.Cari !in nav.tumpukan) ingatan.removeState("Cari") }
        LaunchedEffect(pesan) {
            if (pesan == null) return@LaunchedEffect
            if (kabar.showSnackbar(pesan.teks, pesan.aksi, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) pesan.lakukan()
            if (nav.pesan === pesan) nav.pesan = null
        }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.safeDrawingPadding()) {
                if (nav.terkunci) Terkunci() else {
                    BackHandler(nav.tumpukan.size > 1) { kembali() }
                    val layar = nav.puncak
                    // Posisi gulir dan tab tetap ada saat kembali dari layar lain.
                    ingatan.SaveableStateProvider(if (layar is Layar.Catat) "Catat-${System.identityHashCode(layar)}" else layar.toString()) {
                        when (layar) {
                            Layar.Beranda -> BerandaUi(app, nav)
                            Layar.Rapikan -> RapikanUi(app, nav)
                            Layar.Cari -> CariUi(app, nav)
                            Layar.Sampah -> SampahUi(app, nav)
                            Layar.Pengaturan -> PengaturanUi(app, nav, ::aturKunci)
                            Layar.Buku -> BukuUi(app, nav)
                            Layar.PengaturanAi -> PengaturanAiUi(app, nav)
                            is Layar.Rapi -> RapiUi(app, nav, layar)
                            Layar.Cadangan -> CadanganUi(app, nav)
                            is Layar.Detail -> DetailUi(app, nav, layar.id)
                            is Layar.Catat -> CatatUi(app, layar, ::kembali)
                        }
                    }
                }
                SnackbarHost(kabar, Modifier.align(Alignment.BottomCenter)) { data ->
                    Snackbar(Modifier.padding(12.dp), action = data.visuals.actionLabel?.let { aksi ->
                        { TextButton(data::performAction, colors = ButtonDefaults.textButtonColors(contentColor = SnackbarDefaults.actionColor)) { IkonTeks(ikon(R.drawable.ikon_urungkan), aksi) } }
                    }) { Text(data.visuals.message) }
                }
            }
        }
    }

    @Composable
    private fun Terkunci() {
        LaunchedEffect(Unit) { bukaKunci() }
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
            Text("Wovenote", style = MaterialTheme.typography.headlineLarge)
            Button(::bukaKunci) { IkonTeks(Icons.Filled.Lock, "Buka kunci") }
        }
    }
}
