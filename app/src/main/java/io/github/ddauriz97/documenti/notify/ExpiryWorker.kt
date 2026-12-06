package io.github.ddauriz97.documenti.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.ddauriz97.documenti.data.AppDatabase
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Controllo giornaliero delle scadenze, fatto interamente sul telefono.
 * Avvisa quando mancano meno giorni di quelli scelti, poi ripete al massimo
 * una volta a settimana, fino a 30 giorni dopo la scadenza.
 */
class ExpiryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = AppDatabase.get(applicationContext)
        val names = db.persons().getAll().associate { it.id to it.name }
        val today = LocalDate.now().toEpochDay()

        for (doc in db.documents().getAll()) {
            if (doc.archivedAt != null) continue
            val expiry = doc.expiryDate ?: continue
            if (doc.reminderDays <= 0) continue
            val daysLeft = expiry - today
            if (daysLeft > doc.reminderDays || daysLeft < -30) continue
            val last = doc.lastNotifiedDay
            if (last != null && today - last < 7) continue

            Notifications.showExpiry(applicationContext, doc, names[doc.personId].orEmpty(), daysLeft)
            db.documents().setNotified(doc.id, today)
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ExpiryWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "controllo-scadenze",
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
