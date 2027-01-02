package com.pulkit.last

import android.os.SystemClock
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.backup.*
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.data.repository.*
import com.pulkit.last.widget.*
import com.pulkit.last.widget.Target
import java.io.File
import java.time.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*

class WidgetInteractionTest {
    private val app = (InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as LastApplication)
        .also { check(it.packageName == "com.pulkit.last.isolated") }
    private val db = Room.inMemoryDatabaseBuilder(app, LastDatabase::class.java).build()
    private val changes = java.util.concurrent.CopyOnWriteArrayList<String?>()
    private val manager = BackupManager(app, db, StoredSettings(app, app.regressionStore),
        File(app.noBackupFilesDir, "interaction-regression")) { changes.add(it) }
    private val session = runBlocking { manager.awaitStartup(); manager.state.value.session!! }
    private val repo = manager.activities(session)
    private val input = ActivityInput("Fixture", "book", "blue")
    private val id = runBlocking { repo.create(input) }
    private val target = Target(190000022, id, "binding", session.epoch)
    private val binding = Binding(id, "binding")

    @After fun close() {
        Feedback.clear(target.number)
        db.close()
    }

    @Test fun realTapAndConcurrentLogIdentity() = runBlocking {
        assertNull((manager.resolve(session, id) as Tracked).stats.elapsedDays)
        val start = System.currentTimeMillis()
        val log = manager.quickLog(target, session, { binding }, { true })
        val first = repo.observeLogs(id).first().single()
        val logged = (manager.resolve(session, id) as Tracked).stats
        assertEquals(0L, logged.elapsedDays)
        assertEquals(1, logged.weekCount)
        assertEquals(1, logged.totalCount)
        assertEquals(id, first.activityId)
        assertEquals(log, first.id)
        assertTrue(first.occurredAt in start..System.currentTimeMillis())
        assertEquals(ZoneId.systemDefault().id, first.recordedZoneId)
        assertEquals(Instant.ofEpochMilli(first.occurredAt).atZone(ZoneId.systemDefault()).toLocalDate().toString(),
            first.recordedDate)
        assertNull(first.note)
        assertTrue(Feedback.remaining(target, SystemClock.elapsedRealtime()) > 0)
        val ids = (1..6).map { n -> async(Dispatchers.IO) {
            if (n % 2 == 0) repo.log(id) else manager.quickLog(target, session, { binding }, { true })
        } }.awaitAll()
        assertEquals(7, (ids + log).distinct().size)
        assertEquals(7, repo.calendarEntries(repo.today()).first().size)
        val stats = repo.statsFor(id, repo.today())
        assertEquals(0L, stats.elapsedDays)
        assertEquals(7, stats.weekCount)
        assertEquals(List(8) { id }, changes.toList())
    }

    @Test fun customHistoricalLogRefreshesTheBoundDate() = runBlocking {
        val today = repo.today()
        val zone = ZoneId.systemDefault()
        repo.log(id, today.minusDays(14).atTime(12, 0).atZone(zone).toInstant())
        val yesterday = today.minusDays(1)
        repo.log(id, com.pulkit.last.domain.LogInput(yesterday.atTime(12, 0), zone))
        val stats = (manager.resolve(session, id) as Tracked).stats
        assertEquals(1L, stats.elapsedDays)
        assertEquals(yesterday, stats.latestRecordedDate)
        assertEquals(if (today.dayOfWeek == DayOfWeek.MONDAY) 0 else 1, stats.weekCount)
        assertEquals(2, stats.totalCount)
        assertEquals(listOf(id, id, id), changes.toList())
    }

    @Test fun rejectedOldBroadcastCannotClearNewBindingFeedback() {
        // No real widget ID or application record is targeted.
        val stale = target.copy(generation = "old")
        val done = java.util.concurrent.CountDownLatch(1)
        val now = SystemClock.elapsedRealtime()
        Feedback.mark(target, now)
        app.sendOrderedBroadcast(stale.intent(app, true), null, object : android.content.BroadcastReceiver() {
            override fun onReceive(context: android.content.Context, intent: android.content.Intent) {
                done.countDown()
            }
        }, null, 0, null, null)
        assertTrue(done.await(5, java.util.concurrent.TimeUnit.SECONDS))
        assertTrue("stale failure erased another binding's confirmation",
            Feedback.remaining(target, now) > 0)
    }

    @Test fun multiInstanceWritesAndRestoreDuringValidation() = runBlocking {
        withTimeout(10000) {
            val other = repo.create(input.copy(name = "Other"))
            val sibling = target.copy(number = target.number + 1)
            val separate = target.copy(number = target.number + 2, uuid = other)
            try {
                val before = repo.log(id, Instant.parse("2020-01-01T00:00:00Z"))
                val results = listOf(
                    async(Dispatchers.IO) { manager.quickLog(target, session, { binding }, { true }) },
                    async(Dispatchers.IO) { manager.quickLog(sibling, session, { binding }, { true }) },
                    async(Dispatchers.IO) { manager.quickLog(separate, session, { binding.copy(uuid = other) }, { true }) },
                    async(Dispatchers.IO) { repo.log(id, Instant.parse("2020-02-01T00:00:00Z")) }
                )
                check(repo.deleteLog(before))
                val logs = results.awaitAll()
                assertEquals(4, logs.distinct().size)
                assertEquals(setOf(logs[0], logs[1], logs[3]), repo.observeLogs(id).first().map { it.id }.toSet())
                assertEquals(logs[2], repo.observeLogs(other).first().single().id)
                val entered = CompletableDeferred<Unit>()
                val release = CompletableDeferred<Unit>()
                val pending = async(Dispatchers.IO) {
                    runCatching {
                        manager.quickLog(target, session, { entered.complete(Unit); release.await(); binding }, { true })
                    }
                }
                entered.await()
                manager.restore(Preview("empty", Backup(1000, "test", emptyList(), emptyList(), Settings())))
                release.complete(Unit)
                assertTrue(pending.await().isFailure)
                val fresh = manager.state.first { it.session != null && it.session !== session }.session!!
                assertEquals(Notice.Missing, manager.resolve(fresh, id))
                assertEquals(4, manager.inspect(null).value.logs.size)
                manager.deleteCopy()
            } finally {
                Feedback.clear(sibling.number)
                Feedback.clear(separate.number)
            }
        }
        Unit
    }

    @Test fun removalDuringBindingReadMustRejectTheTap() = runBlocking {
        var installed = true
        assertFalse(manager.canOpen(target, session, { installed = false; binding }, { installed }))
        installed = true
        val result = runCatching {
            manager.quickLog(target, session, {
                // Model the host removing the instance during the suspending state read.
                installed = false
                binding
            }, { installed })
        }
        assertTrue("removed widget committed a log", result.isFailure)
        assertTrue(repo.observeLogs(id).first().isEmpty())
    }

    @Test fun staleActionsAndInactiveTargetsCannotCommit() = runBlocking {
        suspend fun reject(value: Binding, owned: Boolean = true) {
            assertTrue(runCatching { manager.quickLog(target, session, { value }, { owned }) }.isFailure)
            assertEquals(0L, Feedback.remaining(target, SystemClock.elapsedRealtime()))
            assertTrue(repo.observeLogs(id).first().isEmpty())
        }
        assertTrue(manager.canOpen(target, session, { binding }, { true }))
        assertFalse(manager.canOpen(target, session, { binding.copy(generation = "old") }, { true }))
        reject(binding, false)
        reject(binding.copy(uuid = repo.create(input)))
        reject(binding.copy(generation = "rebound"))
        repo.setArchived(id, true)
        reject(binding)
        assertFalse(manager.canOpen(target, session, { binding }, { true }))
        repo.setArchived(id, false)
        repo.delete(id)
        reject(binding)
        assertFalse(manager.canOpen(target, session, { binding }, { true }))
    }

    @Test fun committedChangesOnlyAndRefreshFailureCannotDuplicate() = runBlocking {
        repo.edit(id, input.copy(name = "Changed", iconKey = "drop", colorKey = "green"))
        val log = repo.log(id, Instant.parse("2020-03-01T12:00:00Z"))
        val row = repo.observeLogs(id).first().single()
        check(repo.editLog(row, row.asInput().copy(note = "Changed")))
        check(repo.deleteLog(log))
        check(!repo.deleteLog(log))
        check(repo.deleteLog(repo.log(id)))
        repo.setArchived(id, true)
        repo.setArchived(id, false)
        assertEquals(List(9) { id }, changes.toList())
        val fails = ActivityRepository(db.activities(), changed = { error("refresh failed") })
        val committed = fails.log(id)
        assertEquals(committed, repo.observeLogs(id).first().single().id)
        repo.delete(id)
        assertEquals(10, changes.size)
    }

    @Test fun restoreRejectsOldActionEvenWithSameUuid() = runBlocking {
        val item = Item(id, "Restored", "book", "blue", null, 100, false)
        val entry = Entry(java.util.UUID.randomUUID().toString(), id, 0, "1970-01-01", "UTC", null)
        manager.restore(Preview("fixture", Backup(1000,"test",listOf(item),listOf(entry),Settings(order = listOf(id)))))
        val restored = withTimeout(5000) { manager.state.first { it.session != null && it.session !== session }.session!! }
        assertNotEquals(session.epoch, restored.epoch)
        for (current in listOf(session,restored)) {
            assertTrue(runCatching { manager.quickLog(target, current, { binding }, { true }) }.isFailure)
        }
        assertEquals("Restored", (manager.resolve(restored, id) as Tracked).name)
        assertEquals(entry.id, repo.observeLogs(id).first().single().id)
        assertEquals(1, (manager.resolve(restored, id) as Tracked).stats.totalCount)
        manager.restore(manager.inspect(null))
        val previous = withTimeout(5000) { manager.state.first { it.session != null && it.session !== restored }.session!! }
        assertEquals("Fixture", (manager.resolve(previous, id) as Tracked).name)
        assertEquals(0, (manager.resolve(previous, id) as Tracked).stats.totalCount)
        assertEquals(4, changes.count { it == null })
        manager.deleteCopy()
        Unit
    }

    @Test fun actionDestinationsAreSeparateAndInvalidBodiesAreSafe() = runBlocking {
        val body = target.intent(app, false)
        val plus = target.intent(app, true)
        assertEquals(WidgetDetailsActivity::class.java.name, body.component!!.className)
        assertEquals(WidgetLogReceiver::class.java.name, plus.component!!.className)
        assertEquals(target, Target.from(body))
        assertFalse(plus.filterEquals(target.copy(generation = "new").intent(app, true)))
        assertFalse(app.canOpen(target, session))
        assertTrue(repo.observeLogs(id).first().isEmpty())
    }
}
