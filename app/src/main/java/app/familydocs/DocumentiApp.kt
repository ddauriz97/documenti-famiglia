package app.familydocs

import android.app.Application
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import app.familydocs.notify.ExpiryWorker
import app.familydocs.notify.Notifications
import app.familydocs.settings.AppSettings
import app.familydocs.share.Sharing
import java.io.File

class DocumentiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
        Sharing.clear(this)
        clearTemporaryCopies()
        Notifications.createChannel(this)
        ExpiryWorker.schedule(this)
        addCardsShortcut()
    }

    /** Foto appena scattate e PDF aperti stanno in chiaro nella cache: qui si tolgono quelli rimasti da una chiusura improvvisa. */
    private fun clearTemporaryCopies() {
        listOf("camera", "visualizza").forEach { File(cacheDir, it).deleteRecursively() }
        cacheDir.listFiles { file -> file.name.startsWith("allegato") }?.forEach { it.delete() }
    }

    /** Tenendo premuta l'icona dell'app si va dritti alle tessere. */
    private fun addCardsShortcut() {
        val shortcut = ShortcutInfoCompat.Builder(this, "tessere")
            .setShortLabel(getString(R.string.cards_title))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_shortcut_cards))
            .setIntent(Intent(MainActivity.ACTION_CARDS).setClass(this, MainActivity::class.java))
            .build()
        runCatching { ShortcutManagerCompat.setDynamicShortcuts(this, listOf(shortcut)) }
    }
}
