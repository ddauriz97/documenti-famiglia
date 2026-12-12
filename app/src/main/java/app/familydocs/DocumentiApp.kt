package app.familydocs

import android.app.Application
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
    }
}
