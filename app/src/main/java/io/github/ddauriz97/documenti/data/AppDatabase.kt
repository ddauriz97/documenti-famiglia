package io.github.ddauriz97.documenti.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import io.github.ddauriz97.documenti.security.KeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(entities = [Person::class, Document::class], version = 1, exportSchema = false)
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

        private fun build(context: Context): AppDatabase {
            System.loadLibrary("sqlcipher")
            // La password del database è casuale, generata al primo avvio e
            // custodita cifrata con una chiave del Keystore di Android.
            val passphrase = KeyManager.databasePassphrase(context)
            return Room.databaseBuilder(context, AppDatabase::class.java, "documenti.db")
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .build()
        }
    }
}
