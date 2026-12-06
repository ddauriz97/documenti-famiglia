package io.github.ddauriz97.documenti.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract.Calendars
import android.provider.CalendarContract.Events
import android.provider.CalendarContract.Reminders
import androidx.core.content.ContextCompat
import io.github.ddauriz97.documenti.R
import io.github.ddauriz97.documenti.data.Document
import io.github.ddauriz97.documenti.data.title
import java.time.LocalDate
import java.time.ZoneId

data class CalendarInfo(val id: Long, val name: String, val account: String, val isGoogle: Boolean, val primary: Boolean)

/**
 * Scrive le scadenze nel calendario del telefono (per esempio Google Calendar),
 * tramite il calendario di sistema: l'app non usa internet, la sincronizzazione
 * la fa l'app del calendario.
 *
 * Google Calendar non accetta promemoria più di 4 settimane prima di un evento,
 * quindi per ogni documento si creano due eventi:
 *  - "Rinnovare …" nel giorno del promemoria scelto nell'app, con avviso alle 9;
 *  - "Scade …" nel giorno della scadenza, con avviso una settimana prima e il giorno stesso.
 */
object CalendarSync {
    val PERMISSIONS = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)
    private const val PREFS = "calendario"
    private const val PREF_ID = "calendar_id"
    private const val PREF_NAME = "calendar_name"

    fun hasPermission(context: Context): Boolean = PERMISSIONS.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun savedCalendarId(context: Context): Long? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(PREF_ID, -1L).takeIf { it >= 0 }

    fun saveCalendarId(context: Context, id: Long, name: String? = null) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(PREF_ID, id)
            .apply { if (name != null) putString(PREF_NAME, name) }
            .apply()
    }

    /** Nome del calendario scelto, salvato al momento della scelta (visibile anche senza permesso). */
    fun savedCalendarName(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(PREF_NAME, null)

    fun calendars(context: Context): List<CalendarInfo> {
        if (!hasPermission(context)) return emptyList()
        val projection = arrayOf(
            Calendars._ID,
            Calendars.CALENDAR_DISPLAY_NAME,
            Calendars.ACCOUNT_NAME,
            Calendars.ACCOUNT_TYPE,
            Calendars.IS_PRIMARY,
        )
        val selection = "${Calendars.CALENDAR_ACCESS_LEVEL} >= ? AND ${Calendars.VISIBLE} = 1"
        val args = arrayOf(Calendars.CAL_ACCESS_CONTRIBUTOR.toString())
        val result = mutableListOf<CalendarInfo>()
        context.contentResolver.query(Calendars.CONTENT_URI, projection, selection, args, null)?.use { c ->
            while (c.moveToNext()) {
                result += CalendarInfo(
                    id = c.getLong(0),
                    name = c.getString(1) ?: context.getString(R.string.settings_calendar),
                    account = c.getString(2) ?: "",
                    isGoogle = c.getString(3) == "com.google",
                    primary = c.getInt(4) == 1,
                )
            }
        }
        return result.sortedWith(compareByDescending<CalendarInfo> { it.isGoogle && it.primary }.thenByDescending { it.isGoogle })
    }

    /** Crea (o ricrea) gli eventi del documento; restituisce gli id degli eventi creati. */
    fun sync(context: Context, calendarId: Long, document: Document, personName: String): String {
        remove(context, document.calendarEvents)
        val expiry = document.expiryDate ?: return ""
        val today = LocalDate.now().toEpochDay()
        val what = if (personName.isNotBlank()) {
            context.getString(R.string.calendar_of, document.title(context), personName)
        } else {
            document.title(context)
        }
        val expiryText = io.github.ddauriz97.documenti.util.Dates.format(expiry)
        val ids = mutableListOf<Long>()

        val reminderDay = expiry - document.reminderDays
        if (document.reminderDays > 0 && reminderDay >= today) {
            insertEvent(
                context, calendarId,
                title = context.getString(R.string.calendar_event_renew, what),
                description = context.getString(R.string.calendar_desc_renew, expiryText),
                day = reminderDay,
                reminderMinutes = listOf(0),
            )?.let { ids += it }
        }
        if (expiry >= today) {
            insertEvent(
                context, calendarId,
                title = context.getString(R.string.calendar_event_expiry, what),
                description = context.getString(R.string.calendar_desc),
                day = expiry,
                reminderMinutes = listOf(0, 7 * 24 * 60),
            )?.let { ids += it }
        }
        return ids.joinToString(",")
    }

    fun remove(context: Context, eventIds: String?) {
        if (eventIds.isNullOrBlank() || !hasPermission(context)) return
        eventIds.split(",").mapNotNull { it.trim().toLongOrNull() }.forEach { id ->
            runCatching { context.contentResolver.delete(ContentUris.withAppendedId(Events.CONTENT_URI, id), null, null) }
        }
    }

    private fun insertEvent(
        context: Context,
        calendarId: Long,
        title: String,
        description: String,
        day: Long,
        reminderMinutes: List<Int>,
    ): Long? {
        val zone = ZoneId.systemDefault()
        val start = LocalDate.ofEpochDay(day).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val values = ContentValues().apply {
            put(Events.CALENDAR_ID, calendarId)
            put(Events.TITLE, title)
            put(Events.DESCRIPTION, description)
            put(Events.DTSTART, start)
            put(Events.DTEND, start + 30 * 60_000L)
            put(Events.EVENT_TIMEZONE, zone.id)
            put(Events.HAS_ALARM, if (reminderMinutes.isEmpty()) 0 else 1)
        }
        val uri = context.contentResolver.insert(Events.CONTENT_URI, values) ?: return null
        val eventId = ContentUris.parseId(uri)
        reminderMinutes.forEach { minutes ->
            context.contentResolver.insert(
                Reminders.CONTENT_URI,
                ContentValues().apply {
                    put(Reminders.EVENT_ID, eventId)
                    put(Reminders.MINUTES, minutes)
                    put(Reminders.METHOD, Reminders.METHOD_ALERT)
                },
            )
        }
        return eventId
    }
}
