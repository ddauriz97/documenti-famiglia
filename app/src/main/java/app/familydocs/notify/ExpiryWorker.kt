package app.familydocs.notify

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.familydocs.data.AppDatabase
import app.familydocs.data.CARD_REMINDER_DAYS
import app.familydocs.data.title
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
            val daysLeft = daysLeftIfDue(doc.expiryDate, doc.reminderDays, doc.lastNotifiedDay, today) ?: continue
            val shown = Notifications.showExpiry(
                applicationContext, doc.id.toInt(), doc.title(applicationContext), names[doc.personId].orEmpty(), card = false, daysLeft,
            )
            if (shown) db.documents().setNotified(doc.id, today)
        }
        for (card in db.cards().getAll()) {
            val daysLeft = daysLeftIfDue(card.expiryDate, CARD_REMINDER_DAYS, card.lastNotifiedDay, today) ?: continue
            // Numeri negativi, per non sostituire la notifica di un documento con lo stesso id.
            val shown = Notifications.showExpiry(
                applicationContext, -card.id.toInt(), card.name, card.personId?.let { names[it] }.orEmpty(), card = true, daysLeft,
            )
            if (shown) db.cards().setNotified(card.id, today)
        }
        return Result.success()
    }

    /** Giorni alla scadenza se oggi va mandato un avviso, altrimenti null. */
    private fun daysLeftIfDue(expiry: Long?, reminderDays: Int, lastNotified: Long?, today: Long): Long? {
        if (expiry == null || reminderDays <= 0) return null
        val daysLeft = expiry - today
        if (daysLeft > reminderDays || daysLeft < -30) return null
        return daysLeft.takeIf { lastNotified == null || today - lastNotified >= 7 }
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
