package io.github.ddauriz97.documenti.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.ddauriz97.documenti.security.KeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(entities = [Person::class, Document::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun persons(): PersonDao
    abstract fun documents(): DocumentDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `documenti` ADD COLUMN `calendarEvents` TEXT")
            }
        }

        private fun build(context: Context): AppDatabase {
            System.loadLibrary("sqlcipher")
            // La password del database è casuale, generata al primo avvio e
            // custodita cifrata con una chiave del Keystore di Android.
            val passphrase = KeyManager.databasePassphrase(context)
            return Room.databaseBuilder(context, AppDatabase::class.java, "documenti.db")
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .addMigrations(MIGRATION_1_2)
                .build()
        }
    }
}
