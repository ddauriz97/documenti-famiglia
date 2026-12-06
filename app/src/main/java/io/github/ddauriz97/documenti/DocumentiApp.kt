package io.github.ddauriz97.documenti

import android.app.Application
import io.github.ddauriz97.documenti.notify.ExpiryWorker
import io.github.ddauriz97.documenti.notify.Notifications

class DocumentiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifications.createChannel(this)
        ExpiryWorker.schedule(this)
    }
}
