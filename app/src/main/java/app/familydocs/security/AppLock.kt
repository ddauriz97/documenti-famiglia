package app.familydocs.security

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Stato di blocco dell'app: si richiude se resta in background più di [GRACE_MS]. */
object AppLock {
    private const val GRACE_MS = 30_000L
    /** Tempo concesso quando si esce per fotocamera, galleria, file o condivisione. */
    private const val EXTERNAL_GRACE_MS = 5 * 60_000L

    var unlocked by mutableStateOf(false)
        private set

    /** Vero dopo il primo sblocco: da lì in poi il blocco copre l'interfaccia senza distruggerla. */
    var everUnlocked by mutableStateOf(false)
        private set

    /** Impostato prima di aprire fotocamera o selettore file, per non bloccare al ritorno. */
    @Volatile
    var externalActivity = false

    @Volatile
    var authInProgress = false

    private var backgroundAt = 0L

    fun markUnlocked() {
        unlocked = true
        everUnlocked = true
    }

    fun lockNow() {
        unlocked = false
    }

    fun onStop() {
        if (unlocked) backgroundAt = SystemClock.elapsedRealtime()
    }

    /**
     * L'uscita verso un'altra app vale una volta sola. Il selettore delle foto non copre tutta l'app,
     * quindi non passa da [onStart]: senza questo il tempo più lungo varrebbe per l'uscita successiva.
     */
    fun onResume() {
        externalActivity = false
    }

    fun onStart() {
        if (!unlocked || authInProgress) return
        val grace = if (externalActivity) EXTERNAL_GRACE_MS else GRACE_MS
        externalActivity = false
        if (SystemClock.elapsedRealtime() - backgroundAt > grace) unlocked = false
    }
}
