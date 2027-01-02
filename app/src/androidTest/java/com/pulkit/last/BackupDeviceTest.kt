package com.pulkit.last

import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.platform.app.InstrumentationRegistry
import com.pulkit.last.backup.*
import com.pulkit.last.widget.resolveWidget
import com.pulkit.last.widget.Tracked
import com.pulkit.last.widget.Notice
import com.pulkit.last.widget.Bindings
import com.pulkit.last.widget.glanceId
import com.pulkit.last.widget.quickLog
import com.pulkit.last.widget.Target
import com.pulkit.last.data.local.LastDatabase
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import com.pulkit.last.data.repository.ActivityRepository
import java.time.LocalDate
import org.junit.*
import org.junit.Assert.*
import java.io.File
import java.io.IOException
import java.util.UUID

internal val android.content.Context.regressionStore by preferencesDataStore("regression")

class BackupDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext.also {
        check(it.packageName == "com.pulkit.last.isolated")
    }
    private val args = InstrumentationRegistry.getArguments()
    private val phase = args.getString("boundary")
    private val dir = File(context.noBackupFilesDir, if (phase == null) UUID.randomUUID().toString() else "death-test")
    private val db = if (phase == null) Room.inMemoryDatabaseBuilder(context, LastDatabase::class.java).build()
        else Room.databaseBuilder(context, LastDatabase::class.java, "death-test.db").build()
    private val settings = StoredSettings(context, context.regressionStore)
    private val live = LocalData(db, settings, "test")
    private val a = "00000000-0000-4000-8000-000000000001"
    private val b = "00000000-0000-4000-8000-000000000002"
    private val old = Backup(1000, "test", listOf(Item(a, "Café", "book", "purple", 2, 456, false),
        Item(b, "Books", "circle", "red", null, 567, true)),
        listOf(Entry(a,a,123,"1969-12-31","US/Eastern","漢字\n\"quoted\" \\ 🕐"),
            Entry(b,a,124,"1969-12-31","US/Eastern",null)),
        Settings(Appearance.Dark, Layout.LIST, Sort.MANUAL_ORDER, false, setOf(b), listOf(b,a)))
    private val empty = Backup(2000, "test", emptyList(), emptyList(), Settings())
    private val files = Journal(dir)

    @After fun close() {
        db.close()
        if (phase == null || phase.startsWith("read")) runBlocking { settings.replace(Settings()) }
    }

    private suspend fun verify(value: Backup) {
        check(live.snapshot().copy(createdAt = value.createdAt) == value)
        val rendered = ActivityRepository(db.activities()).resolveWidget(a)
        if (value == old) check((rendered as Tracked).stats.totalCount == old.logs.size)
        if (value == empty) check(rendered == Notice.Missing)
    }

    @Test fun portableClockPolicyAndPrivateReplay() = runBlocking {
        check(decodeBackup(old.portableBytes(124), 124) == old)
        assertThrows(InvalidBackup::class.java) { old.portableBytes(123) }
        check(decodeBackup(empty.portableBytes()) == empty)
        val future = old.copy(logs = listOf(old.logs.first().copy(
            occurredAt = 4102444800000L, recordedDate = "2100-01-01", zone = "UTC")))
        live.replaceRoom(future)
        live.replacePreferences(future.preferences)
        val service = Recovery(live, files)
        service.restore(empty)
        val retained = decodeBackup(files.read("previous"), Long.MAX_VALUE)
        check(retained.logs == future.logs)
        assertThrows(InvalidBackup::class.java) { retained.portableBytes() }
        verify(empty)
    }

    private fun fullSize(): Backup {
        // Include multibyte characters, line breaks and escaped quotes in the measured size.
        val chunk = "東京\n".repeat(32000)
        val records = (1..32).map {
            old.logs.first().copy(id = UUID.randomUUID().toString(), note = chunk + "end")
        }
        val base = old.copy(logs = records)
        val padding = "x".repeat(LIMIT - base.encode().size)
        return base.copy(logs = records.dropLast(1) + records.last().copy(note = chunk + "end" + padding))
    }

    @Test fun utf8AndIndentedDocumentBoundaries() {
        val full = fullSize()
        for (delta in listOf(-1, 0, 1)) {
            val value = full.copy(appVersion = "x".repeat(full.appVersion.length + delta))
            if (delta > 0) {
                assertThrows(InvalidBackup::class.java) { value.portableBytes() }
            } else {
                val bytes = value.portableBytes()
                check(bytes.size == LIMIT + delta)
                check(bytes.inputStream().use { it.bounded() }.size == bytes.size)
                check(decodeBackup(bytes) == value)
                if (delta == 0) assertThrows(InvalidBackup::class.java) { decodeBackup(bytes + 32.toByte()) }
            }
        }
    }

    @Test fun oversizedLiveDataAbortsBeforePreparation() = runBlocking {
        val service = Recovery(live, files)
        service.restore(old)
        val retained = files.read("previous")
        val full = fullSize()
        val large = full.copy(logs = full.logs + old.logs.last())
        live.replaceRoom(large)
        val failure = runCatching { service.restore(empty) }.exceptionOrNull()
        check(failure is InvalidBackup && failure.reason.contains("8 MiB"))
        check(!files.exists("PREPARED") && !files.exists("COMMITTED"))
        check(retained.contentEquals(files.read("previous")))
        check(live.snapshot().logs.toSet() == large.logs.toSet())
        check(live.snapshot().preferences == large.preferences)
    }

    @Test fun formatAndMalformedDocuments() {
        check(decodeBackup(old.encode()) == old)
        check(decodeBackup(empty.encode()) == empty)
        val text = old.encode().decodeToString()
        for (bad in listOf(text.dropLast(2), "{}", "[".repeat(20000),
            text.replace("\"version\": 1", "\"version\": 2"),
            text.replace("\"version\": 1", "\"version\": 1, \"version\": 1"),
            text.replace("\"DARK\"", "\"unknown\""), text.replace(": 123", ": 1.25"),
            text.replace(": 123", ": \"123\""), text.replace(": false", ": \"false\""), text.replace(": false", ": FALSE"),
            text.replace("1969-12-31", "1970-01-01"), text.replace("US/Eastern", "No/Zone"))) {
            assertThrows(InvalidBackup::class.java) { decodeBackup(bad.toByteArray()) }
        }
    }

    @Test fun replaceReverseAndRotate() = runBlocking {
        val service = Recovery(live, files)
        val repo = ActivityRepository(db.activities())
        val stats = repo.observeStats(flowOf(LocalDate.of(1969, 12, 31)))
        service.restore(old)
        verify(old)
        check(stats.first().getValue(a).totalCount == 2)
        check(repo.observe(true).first().single().id == b)
        service.restore(empty)
        verify(empty)
        check(stats.first().isEmpty())
        val saved = decodeBackup(files.read("previous"))
        check(saved.copy(createdAt = old.createdAt) == old)
        service.restore(saved)
        verify(old)
        check(decodeBackup(files.read("previous")).activities.isEmpty())
        files.remove("previous")
        verify(old)
    }

    @Test fun failureBoundaries() = runBlocking {
        for (point in listOf("capture","new","prepared","transaction","room","preferences","verified",
            "publication","cleanup","rollback")) {
            val clean = Recovery(live, files)
            clean.restore(old)
            val previous = files.read("previous")
            fun fail(at: String) { if (point == at) throw IOException(at) }
            var changed = false
            val store = object : LiveData by live {
                override suspend fun snapshot(): Backup {
                    fail(if (changed) "verified" else "capture")
                    return live.snapshot()
                }
                override suspend fun replaceRoom(value: Backup) {
                    fail("prepared")
                    db.withTransaction {
                        db.activities().removeActivities()
                        fail("transaction")
                        live.replaceRoom(value)
                    }
                    changed = true
                    fail("room")
                    fail("rollback")
                }
                override suspend fun replacePreferences(value: Settings) {
                    if (point == "preferences") settings.update { throw IOException() }
                    live.replacePreferences(value)
                }
            }
            val disk = object : Journal(dir) {
                override fun publish(name: String, bytes: ByteArray) {
                    if (name == "previous") fail("publication")
                    super.publish(name, bytes)
                    fail(name)
                }
                override fun remove(name: String) {
                    if (name == "COMMITTED") fail("cleanup")
                    super.remove(name)
                }
            }
            val broken = Recovery(store, disk)
            check(runCatching { broken.restore(empty) }.isFailure) { point }
            if (point == "transaction" || point == "prepared" || !files.exists("PREPARED") && !files.exists("COMMITTED")) {
                verify(old)
            }
            if (point == "rollback") {
                check(runCatching { broken.recover() }.isFailure)
                check(files.exists("PREPARED"))
            }
            val committed = point == "publication" || point == "cleanup"
            if (!committed) check(previous.contentEquals(files.read("previous")))
            clean.recover()
            check(clean.recover() == null)
            verify(if (committed) empty else old)
            if (!committed) check(previous.contentEquals(files.read("previous")))
        }
    }

    // With -e boundary, stop the isolated process externally while it waits at a durable boundary.
    @Test fun durableReplay() = runBlocking {
        val service = Recovery(live, files)
        val synthetic = context.glanceId(-190000063)
        if (phase?.startsWith("read") == true) {
            val committed = phase == "readCommitted"
            check(service.recover() == if (committed) Decision.COMMITTED else Decision.PREPARED)
            verify(if (committed) empty else old)
            if (committed) check(decodeBackup(files.read("previous")).preferences == old.preferences)
            check(service.recover() == null)
            if (args.getString("widgetAudit") == "yes") {
                val app = context.applicationContext as LastApplication
                val manager = BackupManager(app, db, settings, dir)
                manager.awaitStartup()
                val session = checkNotNull(manager.state.value.session)
                val binding = Bindings.current(context, synthetic)
                check(binding.uuid == a && session.epoch == "replacement-$committed")
                val stale = Target(-190000063, a, binding.generation, "prior")
                check(runCatching { manager.quickLog(stale, session, { binding }, { true }) }.isFailure)
                verify(if (committed) empty else old)
                Bindings.set(context, synthetic, null)
            }
        } else {
            service.recover()
            service.restore(old)
            if (phase != null && args.getString("widgetAudit") == "yes") {
                Bindings.set(context, synthetic, a)
                // Simulate the private marker that BackupManager writes before PREPARED.
                files.publish("widgetEpoch", ("replacement-" + (phase == "Committed")).encodeToByteArray())
            }
            fun interrupt() {
                if (phase == null) throw InterruptedException()
                File(dir, "waiting").writeText(phase)
                if (args.getString("terminateIsolated") == "yes") {
                    check(phase == "Prepared" || phase == "Committed")
                    check(android.app.Application.getProcessName() == "com.pulkit.last.isolated")
                    android.os.Process.killProcess(android.os.Process.myPid())
                }
                Thread.sleep(60000)
                error("Expected external stop")
            }
            val store = object : LiveData by live {
                override suspend fun replaceRoom(value: Backup) {
                    live.replaceRoom(value)
                    if (phase != "Committed") interrupt()
                }
            }
            val disk = object : Journal(dir) {
                override fun publish(name: String, bytes: ByteArray) {
                    if (name == "previous") interrupt()
                    super.publish(name, bytes)
                }
            }
            try { Recovery(store, disk).restore(empty) } catch (_: InterruptedException) {
                check(service.recover() == Decision.PREPARED)
                verify(old)
            }
        }
    }
}
