package app.familydocs

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import app.familydocs.security.AppLock
import app.familydocs.ui.AppRoot
import app.familydocs.ui.AppViewModel
import app.familydocs.ui.theme.DocumentiTheme

class MainActivity : FragmentActivity() {

    private val vm: AppViewModel by viewModels()

    private val authenticators: Int
        get() = if (Build.VERSION.SDK_INT >= 30) {
            BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        } else {
            BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Niente screenshot, registrazioni dello schermo o anteprime nelle app recenti.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        if (savedInstanceState == null) openShortcut(intent)
        setContent {
            DocumentiTheme {
                AppRoot(
                    canAuthenticate = ::canAuthenticate,
                    onUnlockRequest = ::authenticate,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openShortcut(intent)
    }

    /** Scorciatoia "Tessere" dell'icona: lo sblocco si chiede comunque. */
    private fun openShortcut(intent: Intent?) {
        if (intent?.action == ACTION_CARDS) vm.openCards()
    }

    override fun onStart() {
        super.onStart()
        AppLock.onStart()
    }

    override fun onResume() {
        super.onResume()
        AppLock.onResume()
    }

    override fun onStop() {
        super.onStop()
        AppLock.onStop()
    }

    fun canAuthenticate(): Boolean =
        BiometricManager.from(this).canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS

    fun authenticate() {
        if (AppLock.authInProgress || AppLock.unlocked) return
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.biometric_title))
            .setSubtitle(getString(R.string.biometric_subtitle))
            .setAllowedAuthenticators(authenticators)
            .build()
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    AppLock.authInProgress = false
                    AppLock.markUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    AppLock.authInProgress = false
                }
            },
        )
        AppLock.authInProgress = true
        prompt.authenticate(info)
    }

    companion object {
        const val ACTION_CARDS = "app.familydocs.TESSERE"
    }
}
