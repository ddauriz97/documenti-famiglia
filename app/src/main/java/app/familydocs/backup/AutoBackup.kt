package app.familydocs.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.familydocs.R
import app.familydocs.data.AppDatabase
import app.familydocs.data.PhotoStore
import app.familydocs.security.KeyManager
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Backup automatico settimanale in una cartella scelta dall'utente.
 * La password del backup è conservata cifrata con la chiave del Keystore.
 * Vengono tenuti gli ultimi [KEEP] file.
 */
object AutoBackup {
    private const val PREFS = "backup_automatico"
    private const val KEY_FOLDER = "cartella"
    private const val KEY_PASSWORD = "password"
    private const val KEY_LAST = "ultimo"
    private const val KEY_ERROR = "errore"
    private const val WORK_WEEKLY = "backup-settimanale"
    private const val WORK_NOW = "backup-ora"
    private const val PREFIX = "documenti-backup-"
    private const val KEEP = 4

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getString(KEY_FOLDER, null) != null

    fun folderName(context: Context): String? {
        val uri = prefs(context).getString(KEY_FOLDER, null)?.let(Uri::parse) ?: return null
        return runCatching { DocumentFile.fromTreeUri(context, uri)?.name }.getOrNull()
    }

    fun lastBackup(context: Context): Long? = prefs(context).getLong(KEY_LAST, 0L).takeIf { it > 0 }

    fun lastError(context: Context): String? = prefs(context).getString(KEY_ERROR, null)

    fun enable(context: Context, folder: Uri, password: CharArray) {
        context.contentResolver.takePersistableUriPermission(
            folder,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        val encrypted = KeyManager.encrypt(String(password).toByteArray(Charsets.UTF_8))
        prefs(context).edit()
            .putString(KEY_FOLDER, folder.toString())
            .putString(KEY_PASSWORD, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .remove(KEY_ERROR)
            .apply()
        val weekly = PeriodicWorkRequestBuilder<AutoBackupWorker>(7, TimeUnit.DAYS).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_WEEKLY, ExistingPeriodicWorkPolicy.UPDATE, weekly)
        runNow(context)
    }

    fun disable(context: Context) {
        val folder = prefs(context).getString(KEY_FOLDER, null)
        if (folder != null) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    Uri.parse(folder),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
        }
        prefs(context).edit().clear().apply()
        WorkManager.getInstance(context).cancelUniqueWork(WORK_WEEKLY)
    }

    fun runNow(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            WORK_NOW,
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<AutoBackupWorker>().build(),
        )
    }

    /** Esegue il backup; restituisce true se riuscito. */
    suspend fun perform(context: Context): Boolean {
        val p = prefs(context)
        val folderUri = p.getString(KEY_FOLDER, null)?.let(Uri::parse) ?: return false
        val password = p.getString(KEY_PASSWORD, null)?.let {
            String(KeyManager.decrypt(Base64.decode(it, Base64.NO_WRAP)), Charsets.UTF_8).toCharArray()
        } ?: return false
        var created: DocumentFile? = null
        return try {
            val folder = DocumentFile.fromTreeUri(context, folderUri)
                ?: throw IllegalStateException(context.getString(R.string.auto_err_folder))
            if (!folder.canWrite()) throw IllegalStateException(context.getString(R.string.auto_err_write))
            val name = "$PREFIX${LocalDate.now()}.docfam"
            folder.findFile(name)?.delete()
            val file = folder.createFile("application/octet-stream", name)
                ?: throw IllegalStateException(context.getString(R.string.auto_err_create))
            created = file
            val db = AppDatabase.get(context)
            BackupManager(context, db, PhotoStore(context)).export(file.uri, password)
            folder.listFiles()
                .filter { it.name?.startsWith(PREFIX) == true }
                .sortedByDescending { it.name }
                .drop(KEEP)
                .forEach { it.delete() }
            p.edit().putLong(KEY_LAST, System.currentTimeMillis()).remove(KEY_ERROR).apply()
            true
        } catch (e: Throwable) {
            // Anche la memoria esaurita, che non è una Exception: un backup fallito si deve vedere nelle
            // impostazioni, e un file a metà non deve sembrare un backup buono.
            runCatching { created?.delete() }
            if (e is CancellationException) throw e
            p.edit().putString(KEY_ERROR, e.message ?: e.javaClass.simpleName).apply()
            false
        } finally {
            password.fill('\u0000')
        }
    }
}

class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = when {
        !AutoBackup.isEnabled(applicationContext) -> Result.success()
        AutoBackup.perform(applicationContext) -> Result.success()
        runAttemptCount < 3 -> Result.retry()
        else -> Result.failure()
    }
}
