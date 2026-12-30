package app.familydocs.backup

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.room.withTransaction
import app.familydocs.data.AppDatabase
import app.familydocs.data.Attachment
import app.familydocs.data.Document
import app.familydocs.data.Person
import app.familydocs.data.PhotoStore
import app.familydocs.data.StoreCard
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private class ParsedDoc(
    val doc: Document,
    val front: ByteArray?,
    val back: ByteArray?,
    val frontOriginal: ByteArray?,
    val backOriginal: ByteArray?,
)

class WrongPasswordException : Exception("Password errata")
class InvalidBackupException : Exception("File di backup non valido")

/**
 * Backup in un unico file cifrato con una password scelta dall'utente.
 * Formato: "DOCFAM01" + sale (16) + IV (12) + AES-256-GCM(gzip(JSON)).
 * Il file può essere ripristinato anche su un altro telefono.
 * Versione 2 del JSON: aggiunge i dati anagrafici e sanitari, i veicoli, l'archivio e gli allegati.
 * Versione 5: aggiunge le tessere dei negozi.
 */
class BackupManager(
    private val context: Context,
    private val db: AppDatabase,
    private val files: PhotoStore,
) {
    private companion object {
        val MAGIC = "DOCFAM01".toByteArray()
        const val SALT_SIZE = 16
        const val IV_SIZE = 12
        const val ITERATIONS = 310_000
    }

    suspend fun export(uri: Uri, password: CharArray): Int {
        val persons = db.persons().getAll()
        val documents = db.documents().getAll()
        val attachments = db.attachments().getAll()
        val cards = db.cards().getAll()

        val root = JSONObject()
            .put("version", 5)
            .put("createdAt", System.currentTimeMillis())
            .put("persons", JSONArray().apply { persons.forEach { put(it.toJson()) } })
            .put("documents", JSONArray().apply { documents.forEach { put(it.toJson()) } })
            .put("attachments", JSONArray().apply { attachments.forEach { a -> a.toJson()?.let { put(it) } } })
            .put("cards", JSONArray().apply { cards.forEach { put(it.toJson()) } })

        val plain = gzip(root.toString().toByteArray(Charsets.UTF_8))
        val salt = randomBytes(SALT_SIZE)
        val iv = randomBytes(IV_SIZE)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        val encrypted = cipher.doFinal(plain)

        val out = context.contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("Impossibile scrivere il file")
        out.use {
            it.write(MAGIC)
            it.write(salt)
            it.write(iv)
            it.write(encrypted)
        }
        return documents.size
    }

    suspend fun import(uri: Uri, password: CharArray): Int {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw InvalidBackupException()
        val header = MAGIC.size + SALT_SIZE + IV_SIZE
        if (bytes.size <= header || !bytes.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw InvalidBackupException()
        }
        val salt = bytes.copyOfRange(MAGIC.size, MAGIC.size + SALT_SIZE)
        val iv = bytes.copyOfRange(MAGIC.size + SALT_SIZE, header)

        val plain = try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
            cipher.doFinal(bytes, header, bytes.size - header)
        } catch (e: AEADBadTagException) {
            throw WrongPasswordException()
        }

        val root = try {
            JSONObject(String(gunzip(plain), Charsets.UTF_8))
        } catch (e: Exception) {
            throw InvalidBackupException()
        }

        // Prima si legge e si valida tutto, poi si sostituiscono i dati.
        val persons = root.getJSONArray("persons").objects().map { it.toPerson() }
        val parsedDocs = root.getJSONArray("documents").objects().map { obj ->
            ParsedDoc(obj.toDocument(), obj.optData("front"), obj.optData("back"), obj.optData("frontOriginalData"), obj.optData("backOriginalData"))
        }
        val parsedAttachments = root.optJSONArray("attachments")?.objects()?.mapNotNull { obj ->
            obj.optData("data")?.let { Triple(obj.toAttachment(), it, obj.optData("originalData")) }
        }.orEmpty()
        val cards = root.optJSONArray("cards")?.objects()?.map { it.toStoreCard() }.orEmpty()

        val oldFiles = files.allNames()
        val newFiles = mutableListOf<String>()
        fun store(data: ByteArray): String = files.save(data).also { newFiles += it }
        try {
            val documents = parsedDocs.map { p ->
                p.doc.copy(
                    frontPhoto = p.front?.let { store(it) },
                    backPhoto = p.back?.let { store(it) },
                    frontOriginal = p.frontOriginal?.let { store(it) },
                    backOriginal = p.backOriginal?.let { store(it) },
                    lastNotifiedDay = null,
                    calendarEvents = null,
                )
            }
            val attachments = parsedAttachments.map { (a, data, original) ->
                a.copy(file = store(data), original = original?.let { store(it) })
            }
            db.withTransaction {
                db.cards().deleteAll()
                db.attachments().deleteAll()
                db.documents().deleteAll()
                db.persons().deleteAll()
                persons.forEach { db.persons().insert(it) }
                documents.forEach { db.documents().insert(it) }
                attachments.forEach { db.attachments().insert(it) }
                cards.forEach { db.cards().insert(it) }
            }
        } catch (e: Exception) {
            newFiles.forEach { files.delete(it) }
            throw e
        }
        oldFiles.forEach { files.delete(it) }
        return parsedDocs.size
    }

    private fun Person.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("fiscalCode", fiscalCode)
        .put("colorIndex", colorIndex)
        .putOpt("avatar", avatar)
        .put("createdAt", createdAt)
        .putOpt("kind", kind)
        .putOpt("firstName", firstName)
        .putOpt("lastName", lastName)
        .putOpt("sex", sex)
        .putOpt("birthDate", birthDate)
        .putOpt("birthPlace", birthPlace)
        .putOpt("birthPlaceCode", birthPlaceCode)
        .putOpt("bloodType", bloodType)
        .putOpt("allergies", allergies)
        .putOpt("medications", medications)
        .putOpt("exemptions", exemptions)
        .putOpt("doctor", doctor)
        .putOpt("doctorPhone", doctorPhone)
        .putOpt("emergencyContact", emergencyContact)
        .putOpt("emergencyPhone", emergencyPhone)
        .putOpt("healthNotes", healthNotes)
        .putOpt("plate", plate)
        .putOpt("idNumbers", idNumbers)

    private fun JSONObject.toPerson() = Person(
        id = getLong("id"),
        name = getString("name"),
        fiscalCode = optString("fiscalCode", ""),
        colorIndex = optInt("colorIndex", 0),
        avatar = optText("avatar"),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
        kind = optText("kind"),
        firstName = optText("firstName"),
        lastName = optText("lastName"),
        sex = optText("sex"),
        birthDate = optNullableLong("birthDate"),
        birthPlace = optText("birthPlace"),
        birthPlaceCode = optText("birthPlaceCode"),
        bloodType = optText("bloodType"),
        allergies = optText("allergies"),
        medications = optText("medications"),
        exemptions = optText("exemptions"),
        doctor = optText("doctor"),
        doctorPhone = optText("doctorPhone"),
        emergencyContact = optText("emergencyContact"),
        emergencyPhone = optText("emergencyPhone"),
        healthNotes = optText("healthNotes"),
        plate = optText("plate"),
        idNumbers = optText("idNumbers"),
    )

    private fun Document.toJson(): JSONObject {
        val obj = JSONObject()
            .put("id", id)
            .put("personId", personId)
            .put("type", type)
            .put("customTitle", customTitle)
            .put("number", number)
            .put("issuedBy", issuedBy)
            .put("reminderDays", reminderDays)
            .put("notes", notes)
            .put("createdAt", createdAt)
            .putOpt("issueDate", issueDate)
            .putOpt("expiryDate", expiryDate)
            .putOpt("archivedAt", archivedAt)
            .putOpt("country", country)
            .putOpt("extraFields", extraFields)
        frontPhoto?.let { files.load(it) }?.let { obj.put("front", Base64.encodeToString(it, Base64.NO_WRAP)) }
        backPhoto?.let { files.load(it) }?.let { obj.put("back", Base64.encodeToString(it, Base64.NO_WRAP)) }
        frontOriginal?.let { files.load(it) }?.let { obj.put("frontOriginalData", Base64.encodeToString(it, Base64.NO_WRAP)) }
        backOriginal?.let { files.load(it) }?.let { obj.put("backOriginalData", Base64.encodeToString(it, Base64.NO_WRAP)) }
        obj.putOpt("frontCrop", frontCrop).putOpt("backCrop", backCrop)
        return obj
    }

    private fun JSONObject.toDocument() = Document(
        id = getLong("id"),
        personId = getLong("personId"),
        type = getString("type"),
        customTitle = optString("customTitle", ""),
        number = optString("number", ""),
        issuedBy = optString("issuedBy", ""),
        issueDate = optNullableLong("issueDate"),
        expiryDate = optNullableLong("expiryDate"),
        reminderDays = optInt("reminderDays", 60),
        notes = optString("notes", ""),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
        archivedAt = optNullableLong("archivedAt"),
        country = optText("country"),
        extraFields = optText("extraFields"),
        frontCrop = optText("frontCrop"),
        backCrop = optText("backCrop"),
    )

    private fun Attachment.toJson(): JSONObject? {
        val data = files.load(file) ?: return null
        return JSONObject()
            .put("documentId", documentId)
            .put("type", type)
            .put("label", label)
            .put("position", position)
            .put("createdAt", createdAt)
            .put("data", Base64.encodeToString(data, Base64.NO_WRAP))
            .putOpt("crop", crop)
            .apply { original?.let { files.load(it) }?.let { put("originalData", Base64.encodeToString(it, Base64.NO_WRAP)) } }
    }

    private fun JSONObject.toAttachment() = Attachment(
        documentId = getLong("documentId"),
        type = getString("type"),
        file = "",
        label = optString("label", ""),
        position = optInt("position", 0),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
        crop = optText("crop"),
    )

    private fun StoreCard.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("prepaid", prepaid)
        .put("code", code)
        .putOpt("format", format)
        .putOpt("personId", personId)
        .put("colorIndex", colorIndex)
        .putOpt("balance", balance)
        .putOpt("currency", currency)
        .putOpt("balanceAt", balanceAt)
        .put("pin", pin)
        .putOpt("expiryDate", expiryDate)
        .put("notes", notes)
        .put("uses", uses)
        .putOpt("lastUsedAt", lastUsedAt)
        .put("createdAt", createdAt)

    private fun JSONObject.toStoreCard() = StoreCard(
        id = getLong("id"),
        name = getString("name"),
        prepaid = optBoolean("prepaid", false),
        code = getString("code"),
        format = optText("format"),
        personId = optNullableLong("personId"),
        colorIndex = optInt("colorIndex", 0),
        balance = optNullableLong("balance"),
        currency = optText("currency"),
        balanceAt = optNullableLong("balanceAt"),
        pin = optString("pin", ""),
        expiryDate = optNullableLong("expiryDate"),
        notes = optString("notes", ""),
        uses = optInt("uses", 0),
        lastUsedAt = optNullableLong("lastUsedAt"),
        createdAt = optLong("createdAt", System.currentTimeMillis()),
    )

    private fun JSONObject.optText(key: String): String? =
        if (has(key) && !isNull(key)) getString(key) else null

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (has(key) && !isNull(key)) getLong(key) else null

    private fun JSONObject.optData(key: String): ByteArray? =
        if (has(key) && !isNull(key)) Base64.decode(getString(key), Base64.NO_WRAP) else null

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun randomBytes(size: Int) = ByteArray(size).also { SecureRandom().nextBytes(it) }

    private fun gzip(data: ByteArray): ByteArray =
        ByteArrayOutputStream().also { bos -> GZIPOutputStream(bos).use { it.write(data) } }.toByteArray()

    private fun gunzip(data: ByteArray): ByteArray =
        GZIPInputStream(ByteArrayInputStream(data)).use { it.readBytes() }
}
