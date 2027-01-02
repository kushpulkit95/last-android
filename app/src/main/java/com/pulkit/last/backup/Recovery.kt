package com.pulkit.last.backup

import android.system.Os
import android.system.OsConstants
import androidx.room.withTransaction
import com.pulkit.last.*
import com.pulkit.last.data.local.LastDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

internal class Session(private val mutex: Mutex = Mutex(), val epoch: String = "initial") {
    private var live = true
    fun invalidate() { live = false } // called under the same mutex
    suspend fun <T> write(block: suspend () -> T): T = mutex.withLock {
        check(live)
        block()
    }
}

internal interface LiveData {
    suspend fun snapshot(): Backup
    suspend fun replaceRoom(value: Backup)
    suspend fun replacePreferences(value: Settings)
}

internal class LocalData(private val db: LastDatabase, private val prefs: StoredSettings,
    private val version: String) : LiveData {
    private val dao = db.activities()
    override suspend fun snapshot(): Backup {
        val (rows, logs) = db.withTransaction {
            val counts = dao.backupCounts()
            checkCapacity(counts.active.toLong() + counts.archived + counts.logs, counts.textBytes)
            dao.allActivities() to dao.allLogs()
        }
        return Backup(System.currentTimeMillis(), version,
            rows.map { Item(it.id, it.name, it.iconKey, it.colorKey, it.preferredIntervalDays, it.createdAt, it.archived) },
            logs.map { Entry(it.id, it.activityId, it.occurredAt, it.recordedDate, it.recordedZoneId, it.note) },
            prefs.data.first())
    }

    override suspend fun replaceRoom(value: Backup) {
        db.withTransaction {
            dao.removeActivities()
            dao.insertActivities(value.activities.map { it.entity() })
            dao.insertLogs(value.logs.map { it.entity() })
        }
    }

    override suspend fun replacePreferences(value: Settings) = prefs.replace(value)
}

internal fun Backup.organised() = copy(preferences = preferences.reconcile(activities.map { it.id }))

internal open class Journal(private val dir: File) {
    private fun sync(directory: File = dir) {
        val fd = Os.open(directory.path, OsConstants.O_RDONLY, 0)
        try { Os.fsync(fd) } finally { Os.close(fd) }
    }

    fun reserve(size: Long) {
        check(dir.isDirectory || dir.mkdirs())
        sync(requireNotNull(dir.parentFile))
        valid(dir.usableSpace > size * 4 + 8 * 1024 * 1024, "Free more device storage before restoring.")
    }

    fun exists(name: String): Boolean = try {
        Os.stat(File(dir, name).path)
        true
    } catch (error: android.system.ErrnoException) {
        if (error.errno != OsConstants.ENOENT) throw error
        false
    }
    fun read(name: String) = File(dir, name).inputStream().use { it.bounded() }

    open fun publish(name: String, bytes: ByteArray) {
        FileOutputStream(File(dir, "writing")).use {
            it.write(bytes)
            it.fd.sync()
        }
        rename("writing", name)
    }

    fun rename(from: String, to: String) {
        Os.rename(File(dir, from).path, File(dir, to).path)
        sync()
    }

    open fun remove(name: String) {
        if (exists(name)) {
            check(File(dir, name).delete())
            sync()
        }
    }
}

internal enum class Decision { PREPARED, COMMITTED }

internal class Recovery(private val live: LiveData, private val files: Journal) {
    private fun digest(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)

    suspend fun restore(candidate: Backup) {
        check(Decision.entries.none { files.exists(it.name) })
        candidate.validate()
        // Never start a replacement without a complete, replayable safety copy.
        val previous: Backup
        val old: ByteArray
        try {
            previous = live.snapshot().organised().validate(Long.MAX_VALUE)
            old = previous.encode()
        } catch (invalid: InvalidBackup) {
            throw InvalidBackup("Restore stopped before replacement. Cannot preserve current data. " + invalid.reason)
        }
        val next = candidate.encode()
        files.reserve(old.size.toLong() + next.size)
        files.publish("old", old)
        files.publish("new", next)
        check(files.read("old").contentEquals(old) && files.read("new").contentEquals(next))
        check(decodeBackup(old, Long.MAX_VALUE) == previous && decodeBackup(next, Long.MAX_VALUE) == candidate)
        files.publish("PREPARED", digest(old) + digest(next))
        applyAndVerify(candidate)
        files.rename("PREPARED", "COMMITTED")
        finish(Decision.COMMITTED, old)
    }

    private suspend fun applyAndVerify(value: Backup) {
        live.replaceRoom(value)
        live.replacePreferences(value.preferences)
        val actual = live.snapshot()
        check(actual.preferences == value.preferences &&
            actual.activities == value.activities.sortedWith(compareBy({ it.createdAt }, { it.id })) &&
            actual.logs == value.logs.sortedBy { it.id })
    }

    suspend fun recover(): Decision? {
        val phase = Decision.entries.filter { files.exists(it.name) }
        check(phase.size <= 1)
        val decision = phase.firstOrNull()
        if (decision != null) {
            val old = files.read("old")
            val next = files.read("new")
            check(files.read(decision.name).contentEquals(digest(old) + digest(next)))
            val source = if (decision == Decision.PREPARED) old else next
            applyAndVerify(decodeBackup(source, Long.MAX_VALUE))
            finish(decision, old)
        } else cleanup()
        return decision
    }

    private fun finish(decision: Decision, old: ByteArray) {
        if (decision == Decision.COMMITTED) {
            files.publish("previous", old)
            check(files.read("previous").contentEquals(old))
        }
        files.remove(decision.name)
        cleanup()
    }

    private fun cleanup() {
        // Only unreferenced staging files remain. Retry cleanup at startup if needed.
        for (name in listOf("old", "new", "writing")) {
            try { files.remove(name) } catch (_: Exception) { return }
        }
    }
}
