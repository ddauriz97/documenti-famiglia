package io.github.ddauriz97.documenti

import android.app.Application
import io.github.ddauriz97.documenti.notify.ExpiryWorker
import io.github.ddauriz97.documenti.notify.Notifications
import io.github.ddauriz97.documenti.settings.AppSettings
import io.github.ddauriz97.documenti.share.Sharing

class DocumentiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppSettings.init(this)
        Sharing.clear(this)
        Notifications.createChannel(this)
        ExpiryWorker.schedule(this)
    }
}
