package com.pulkit.last.backup

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.pulkit.last.*
import com.pulkit.last.data.local.LastDatabase
import com.pulkit.last.data.repository.ActivityRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicBoolean

internal data class SessionState(val session: Session? = null, val error: Boolean = false,
    val message: String? = null)

internal data class Summary(val active: Int, val archived: Int, val logs: Int, val bytes: Int?,
    val previous: Backup?, val unreadable: Boolean, val exported: Long?)

internal data class Preview(val name: String, val value: Backup)

internal suspend fun exportDocument(bytes: ByteArray, open: () -> OutputStream?, success: suspend () -> Unit) {
    checkNotNull(open()).use { it.write(bytes); it.flush() }
    success()
}

internal class BackupManager(private val app: Application, private val db: LastDatabase,
    private val prefs: StoredSettings,
    private val directory: File = File(app.noBackupFilesDir, "restore"),
    private val changed: (String?) -> Unit = {}
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val local = LocalData(db, prefs, app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty())
    private val files by lazy { Journal(directory) }
    private val recovery by lazy { Recovery(local, files) }
    private val exported = longPreferencesKey("last_export_ms")
    private val revision = MutableStateFlow(0)
    private val status = MutableStateFlow(SessionState())
    val state = status.asStateFlow()

    private val starting = AtomicBoolean()
    private val exporting = AtomicBoolean()
    private val startup = CompletableDeferred<Unit>()
    suspend fun awaitStartup() = startup.await()

    init { start() }

    fun start() {
        if (status.value.session != null || !starting.compareAndSet(false, true)) return
        val retry = status.value.error
        status.value = SessionState()
        scope.launch {
            mutex.withLock {
                try {
                    resume(recovery.recover())
                    if (retry) notifyWidgets()
                } catch (_: Exception) {
                    status.value = SessionState(error = true)
                    notifyWidgets()
                } finally {
                    starting.set(false)
                    startup.complete(Unit)
                }
            }
        }
    }

    private fun resume(decision: Decision?, fallback: String? = null) {
        val message = when (decision) {
            Decision.COMMITTED -> "Backup restored. Previous data saved locally."
            Decision.PREPARED -> "Restore interrupted. Your previous data has been recovered."
            null -> fallback
        }
        val epoch = if (files.exists("widgetEpoch")) files.read("widgetEpoch").decodeToString() else "initial"
        status.value = SessionState(Session(mutex, epoch), message = message)
        if (decision != null || fallback != null) notifyWidgets()
    }

    private fun notifyWidgets() { runCatching { changed(null) } }

    fun acknowledge() { status.update { it.copy(message = null) } }

    fun restore(preview: Preview) {
        val old = status.value
        val session = old.session ?: return
        if (!status.compareAndSet(old, SessionState())) return
        notifyWidgets()
        scope.launch {
            mutex.withLock {
                session.invalidate()
                try {
                    // Invalidate rendered intents durably before PREPARED, including across process death.
                    files.reserve(0)
                    files.publish("widgetEpoch", java.util.UUID.randomUUID().toString().toByteArray())
                    recovery.restore(preview.value)
                    resume(Decision.COMMITTED)
                } catch (failure: Exception) {
                    try {
                        resume(recovery.recover(), (failure as? InvalidBackup)?.reason
                            ?: "Restore could not be completed. Check local storage and retry.")
                    } catch (_: Exception) {
                        status.value = SessionState(error = true)
                        notifyWidgets()
                    }
                }
            }
        }
    }

    fun preferences(session: Session) = object : SettingsRepository {
        override val data = prefs.data
        override suspend fun update(change: (Settings) -> Settings) = session.write {
            prefs.update(change)
        }
    }

    fun activities(session: Session) = ActivityRepository(db.activities(), mutations = session, changed = changed)

    private fun previous() = decodeBackup(files.read("previous"), Long.MAX_VALUE)

    @OptIn(ExperimentalCoroutinesApi::class)
    val summary = combine(db.invalidationTracker.createFlow("activities", "activity_logs"),
        prefs.store.data, revision) { _, metadata, _ -> metadata[exported] }
        .mapLatest { last ->
            mutex.withLock {
                val counts = db.activities().backupCounts()
                val size = try {
                    local.snapshot().organised().encode().size
                } catch (_: InvalidBackup) { null }
                val previous = if (files.exists("previous")) runCatching { previous() }.getOrNull() else null
                Summary(counts.active, counts.archived, counts.logs, size, previous,
                    previous == null && files.exists("previous"), last)
            }
        }.flowOn(Dispatchers.IO)

    suspend fun deleteCopy() = withContext(Dispatchers.IO) {
        val session = checkNotNull(status.value.session)
        session.write {
            files.remove("previous")
            revision.value++
        }
    }

    suspend fun inspect(uri: Uri?): Preview = withContext(Dispatchers.IO) {
        if (uri == null) return@withContext mutex.withLock { Preview("Previous local backup", previous().validate()) }
        require(uri.scheme == "content")
        val resolver = app.contentResolver
        val name = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0)?.take(120) else null
            }
        }.getOrNull()
        val bytes = checkNotNull(resolver.openInputStream(uri)).use { it.bounded() }
        val candidate = decodeBackup(bytes)
        candidate.encode() // The indented representation must also fit the recovery journal.
        Preview(name ?: "Selected document", candidate)
    }

    suspend fun export(uri: Uri, copy: Boolean) = withContext(Dispatchers.IO) {
        require(uri.scheme == "content")
        check(exporting.compareAndSet(false, true))
        try {
            val session = checkNotNull(status.value.session)
            val value = session.write { if (copy) previous() else local.snapshot().organised() }
            val bytes = value.portableBytes()
            exportDocument(bytes, { app.contentResolver.openOutputStream(uri, "wt") }) {
                session.write { prefs.store.edit { it[exported] = System.currentTimeMillis() } }
            }
        } finally {
            exporting.set(false)
        }
    }
}
