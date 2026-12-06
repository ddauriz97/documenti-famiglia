package io.github.ddauriz97.documenti.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.ddauriz97.documenti.MainActivity
import io.github.ddauriz97.documenti.R
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.title

object Notifications {
    private const val CHANNEL_ID = "scadenze"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Scadenze documenti",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Avvisi quando un documento sta per scadere"
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun showExpiry(context: Context, document: Document, personName: String, daysLeft: Long) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val title = when {
            daysLeft < 0 -> "Documento scaduto"
            daysLeft == 0L -> "Documento in scadenza oggi"
            else -> "Documento in scadenza"
        }
        val owner = if (personName.isNotBlank()) " di $personName" else ""
        val text = document.title() + owner + when {
            daysLeft < 0 -> " è scaduto"
            daysLeft == 0L -> " scade oggi"
            daysLeft == 1L -> " scade domani"
            else -> " scade tra $daysLeft giorni"
        }

        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        // Sulla schermata di blocco si vede solo un testo generico, senza nomi.
        val publicVersion = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Documenti")
            .setContentText("Un documento richiede attenzione")
            .build()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .build()

        NotificationManagerCompat.from(context).notify(document.id.toInt(), notification)
    }
}
