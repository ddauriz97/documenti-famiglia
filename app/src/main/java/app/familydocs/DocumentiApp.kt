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

class DocumentiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
        Sharing.clear(this)
        Notifications.createChannel(this)
        ExpiryWorker.schedule(this)
        addCardsShortcut()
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
