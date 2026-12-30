package app.familydocs.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.familydocs.security.KeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(entities = [Person::class, Document::class, Attachment::class, StoreCard::class], version = 7, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun persons(): PersonDao
    abstract fun documents(): DocumentDao
    abstract fun attachments(): AttachmentDao
    abstract fun cards(): StoreCardDao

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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val textColumns = listOf(
                    "kind", "firstName", "lastName", "sex", "birthPlace", "birthPlaceCode",
                    "bloodType", "allergies", "medications", "exemptions", "doctor", "doctorPhone",
                    "emergencyContact", "emergencyPhone", "healthNotes", "plate",
                )
                textColumns.forEach { db.execSQL("ALTER TABLE `persone` ADD COLUMN `$it` TEXT") }
                db.execSQL("ALTER TABLE `persone` ADD COLUMN `birthDate` INTEGER")
                // Il vecchio campo unico "nome" viene diviso al primo spazio: si può correggere a mano.
                db.execSQL(
                    """
                    UPDATE `persone` SET
                        `firstName` = CASE WHEN instr(trim(`name`), ' ') > 0
                            THEN substr(trim(`name`), 1, instr(trim(`name`), ' ') - 1) ELSE trim(`name`) END,
                        `lastName` = CASE WHEN instr(trim(`name`), ' ') > 0
                            THEN trim(substr(trim(`name`), instr(trim(`name`), ' ') + 1)) ELSE '' END
                    """.trimIndent(),
                )
                db.execSQL("ALTER TABLE `documenti` ADD COLUMN `archivedAt` INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `allegati` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`documentId` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`file` TEXT NOT NULL, " +
                        "`label` TEXT NOT NULL, " +
                        "`position` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`documentId`) REFERENCES `documenti`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_allegati_documentId` ON `allegati` (`documentId`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `persone` ADD COLUMN `idNumbers` TEXT")
                db.execSQL("ALTER TABLE `documenti` ADD COLUMN `country` TEXT")
                db.execSQL("ALTER TABLE `documenti` ADD COLUMN `extraFields` TEXT")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("frontOriginal", "backOriginal", "frontCrop", "backCrop").forEach {
                    db.execSQL("ALTER TABLE `documenti` ADD COLUMN `$it` TEXT")
                }
                db.execSQL("ALTER TABLE `allegati` ADD COLUMN `original` TEXT")
                db.execSQL("ALTER TABLE `allegati` ADD COLUMN `crop` TEXT")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `persone` ADD COLUMN `avatar` TEXT")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tessere` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`prepaid` INTEGER NOT NULL, " +
                        "`code` TEXT NOT NULL, " +
                        "`format` TEXT, " +
                        "`personId` INTEGER, " +
                        "`colorIndex` INTEGER NOT NULL, " +
                        "`balance` INTEGER, " +
                        "`currency` TEXT, " +
                        "`balanceAt` INTEGER, " +
                        "`pin` TEXT NOT NULL, " +
                        "`expiryDate` INTEGER, " +
                        "`notes` TEXT NOT NULL, " +
                        "`uses` INTEGER NOT NULL, " +
                        "`lastUsedAt` INTEGER, " +
                        "`lastNotifiedDay` INTEGER, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`personId`) REFERENCES `persone`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tessere_personId` ON `tessere` (`personId`)")
            }
        }

        private fun build(context: Context): AppDatabase {
            System.loadLibrary("sqlcipher")
            // La password del database è casuale, generata al primo avvio e
            // custodita cifrata con una chiave del Keystore di Android.
            val passphrase = KeyManager.databasePassphrase(context)
            return Room.databaseBuilder(context, AppDatabase::class.java, "documenti.db")
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                .build()
        }
    }
}
