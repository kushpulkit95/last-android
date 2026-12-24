package com.pulkit.last

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.data.repository.ActivityInput
import com.pulkit.last.data.repository.ActivityRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class RoomActivityTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = "room-test-${UUID.randomUUID()}.db"
    private fun open() = Room.databaseBuilder(context, LastDatabase::class.java, file).build()
    private var db = open()
    private val input = ActivityInput("  Read  ", "book", "purple", "7")

    @After fun cleanUp() {
        db.close()
        context.deleteDatabase(file)
    }

    @Test fun changesAreReactiveAndSurviveReopen() = runBlocking {
        withTimeout(10000) {
            val repo = ActivityRepository(db.activities())
            val observed = repo.observe().produceIn(this)
            assertTrue(observed.receive().isEmpty())
            val id = repo.create(input)
            val row = observed.receive().single()
            assertEquals(id, row.id)
            assertEquals("Read", row.name)
            assertEquals(7, row.preferredIntervalDays)
            assertEquals("purple", row.colorKey)
            assertEquals("book", row.iconKey)
            repo.setArchived(id, true)
            assertTrue(observed.receive().isEmpty())
            assertEquals(id, repo.observe(archived = true).first().single().id)
            repo.setArchived(id, false)
            assertEquals(row, observed.receive().single())
            observed.cancel()
            db.close()
            db = open()
            assertEquals(row, ActivityRepository(db.activities()).observe().first().single())
        }
    }

    @Test fun renamePreservesLogsAndDeleteCascades() = runBlocking {
        val repo = ActivityRepository(db.activities())
        val id = repo.create(input)
        val original = repo.observe().first().single()
        assertEquals(id, UUID.fromString(id).toString())
        val sql = db.openHelper.writableDatabase
        fun insertLog() = sql.execSQL(
            "INSERT INTO activity_logs (id,activityId,occurredAt,recordedDate,recordedZoneId) " +
                "VALUES (?, ?, 0, '1970-01-01', 'UTC')",
            arrayOf(UUID.randomUUID().toString(), id)
        )
        fun count() = sql.query("SELECT COUNT(*) FROM activity_logs").use {
            it.moveToFirst()
            it.getInt(0)
        }
        assertEquals(0, count())
        insertLog()
        insertLog()
        for (invalid in listOf(input.copy(name = " "), input.copy(interval = "0"))) {
            try {
                repo.edit(id, invalid)
                fail("Invalid edit accepted")
            } catch (_: IllegalArgumentException) {
                assertEquals(original, repo.observe().first().single())
            }
        }
        repo.edit(id, ActivityInput("  Books ", "heart", "pink", "14"))
        val edited = original.copy(name = "Books", iconKey = "heart", colorKey = "pink", preferredIntervalDays = 14)
        assertEquals(edited, repo.observe().first().single())
        repo.setArchived(id, true)
        assertEquals(edited.copy(archived = true), repo.observe(true).first().single())
        assertEquals(2, count())
        repo.setArchived(id, false)
        assertEquals(edited, repo.observe().first().single())
        repo.edit(id, input.copy(interval = ""))
        assertEquals(original.copy(preferredIntervalDays = null), repo.observe().first().single())
        assertEquals(2, count())
        repo.delete(id)
        assertEquals(0, count())
        assertThrows(SQLiteConstraintException::class.java) { insertLog() }
        Unit
    }
}
