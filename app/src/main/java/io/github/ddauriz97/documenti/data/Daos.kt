package io.github.ddauriz97.documenti.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {
    @Query("SELECT * FROM persone ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Person>>

    @Query("SELECT * FROM persone")
    suspend fun getAll(): List<Person>

    @Query("SELECT * FROM persone WHERE id = :id")
    suspend fun get(id: Long): Person?

    @Insert
    suspend fun insert(person: Person): Long

    @Update
    suspend fun update(person: Person)

    @Delete
    suspend fun delete(person: Person)

    @Query("DELETE FROM persone")
    suspend fun deleteAll()
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documenti ORDER BY type, createdAt")
    fun observeAll(): Flow<List<Document>>

    @Query("SELECT * FROM documenti")
    suspend fun getAll(): List<Document>

    @Query("SELECT * FROM documenti WHERE id = :id")
    suspend fun get(id: Long): Document?

    @Query("SELECT * FROM documenti WHERE personId = :personId")
    suspend fun forPerson(personId: Long): List<Document>

    @Insert
    suspend fun insert(document: Document): Long

    @Update
    suspend fun update(document: Document)

    @Delete
    suspend fun delete(document: Document)

    @Query("DELETE FROM documenti")
    suspend fun deleteAll()

    @Query("UPDATE documenti SET lastNotifiedDay = :day WHERE id = :id")
    suspend fun setNotified(id: Long, day: Long)

    @Query("UPDATE documenti SET calendarEvents = :events WHERE id = :id")
    suspend fun setCalendarEvents(id: Long, events: String?)

    @Query("UPDATE documenti SET archivedAt = :time, calendarEvents = NULL WHERE id = :id")
    suspend fun archive(id: Long, time: Long)
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM allegati ORDER BY documentId, position, id")
    fun observeAll(): Flow<List<Attachment>>

    @Query("SELECT * FROM allegati ORDER BY documentId, position, id")
    suspend fun getAll(): List<Attachment>

    @Query("SELECT * FROM allegati WHERE documentId = :documentId ORDER BY position, id")
    suspend fun forDocument(documentId: Long): List<Attachment>

    @Insert
    suspend fun insert(attachment: Attachment): Long

    @Update
    suspend fun update(attachment: Attachment)

    @Delete
    suspend fun delete(attachment: Attachment)

    @Query("DELETE FROM allegati")
    suspend fun deleteAll()
}
