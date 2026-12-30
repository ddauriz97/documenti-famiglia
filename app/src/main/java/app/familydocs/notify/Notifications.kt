package app.familydocs.notify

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
import app.familydocs.MainActivity
import app.familydocs.R

object Notifications {
    private const val CHANNEL_ID = "scadenze"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notif_channel_desc)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun showExpiry(context: Context, notificationId: Int, name: String, personName: String, card: Boolean, daysLeft: Long) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val title = context.getString(
            when {
                card && daysLeft < 0 -> R.string.notif_card_expired
                card && daysLeft == 0L -> R.string.notif_card_today
                card -> R.string.notif_card_soon
                daysLeft < 0 -> R.string.notif_title_expired
                daysLeft == 0L -> R.string.notif_title_today
                else -> R.string.notif_title_soon
            },
        )
        val what = if (personName.isNotBlank()) {
            context.getString(R.string.calendar_of, name, personName)
        } else {
            name
        }
        val text = when {
            daysLeft < 0 -> context.getString(R.string.notif_text_expired, what)
            daysLeft == 0L -> context.getString(R.string.notif_text_today, what)
            daysLeft == 1L -> context.getString(R.string.notif_text_tomorrow, what)
            else -> context.resources.getQuantityString(R.plurals.notif_text_days, daysLeft.toInt(), what, daysLeft.toInt())
        }

        val intent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)

        // Sulla schermata di blocco si vede solo un testo generico, senza nomi.
        val publicVersion = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(if (card) R.string.notif_card_public else R.string.notif_public_text))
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

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
