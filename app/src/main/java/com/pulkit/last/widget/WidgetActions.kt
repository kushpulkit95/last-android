package com.pulkit.last.widget

import android.content.*
import android.os.SystemClock
import android.widget.Toast
import com.pulkit.last.WidgetDetailsActivity
import com.pulkit.last.backup.BackupManager
import com.pulkit.last.backup.Session
import kotlinx.coroutines.*
import java.util.UUID

internal data class Target(val number: Int, val uuid: String, val generation: String, val epoch: String) {
    fun intent(context: Context, log: Boolean): Intent {
        val component = if (log) WidgetLogReceiver::class.java else WidgetDetailsActivity::class.java
        return Intent(context, component).apply {
            // PendingIntent identity ignores extras. Rotate the action on rebind and restore.
            action = "$PREFIX$number.$generation.$epoch"
            putExtra("widget", number)
            putExtra("activity", uuid)
            putExtra("generation", generation)
            putExtra("epoch", epoch)
        }
    }

    fun matches(session: Session, binding: Binding) = session.epoch == epoch &&
        binding.uuid == uuid && binding.generation == generation &&
        runCatching { UUID.fromString(uuid).toString() == uuid }.getOrDefault(false)

    companion object {
        private const val PREFIX = "com.pulkit.last.widget.INSTANCE."
        fun from(intent: Intent) = Target(intent.getIntExtra("widget", 0),
            intent.getStringExtra("activity").orEmpty(), intent.getStringExtra("generation").orEmpty(),
            intent.getStringExtra("epoch").orEmpty())
    }
}

internal class FeedbackWindow {
    private val deadlines = mutableMapOf<Int, Pair<Target, Long>>()
    @Synchronized fun mark(target: Target, now: Long) {
        deadlines[target.number] = target to now + 1700
    }
    @Synchronized fun remaining(target: Target, now: Long): Long {
        val (owner, until) = deadlines[target.number] ?: return 0
        if (until <= now) deadlines.remove(target.number)
        return if (owner == target) (until - now).coerceAtLeast(0) else 0
    }
    @Synchronized fun clear(target: Target) {
        if (deadlines[target.number]?.first == target) deadlines.remove(target.number)
    }
    @Synchronized fun clear(number: Int) { deadlines.remove(number) }
    @Synchronized fun clearAll() = deadlines.clear()
}

internal val Feedback = FeedbackWindow()

internal suspend fun BackupManager.quickLog(target: Target, session: Session,
    binding: suspend () -> Binding, owned: () -> Boolean): String =
    activities(session).guardedQuickLog(target.uuid, {
        Feedback.mark(target, SystemClock.elapsedRealtime())
    }, stillValid = { state.value.session === session && owned() }) {
        check(state.value.session === session && owned() && target.matches(session, binding()))
    }

internal suspend fun BackupManager.canOpen(target: Target, session: Session,
    binding: suspend () -> Binding, owned: () -> Boolean): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        session.write {
            owned() && target.matches(session, binding()) &&
                activities(session).resolveWidget(target.uuid) is Tracked &&
                state.value.session === session && owned()
        }
    }.getOrDefault(false)
}

internal suspend fun Context.canOpen(target: Target, session: Session) =
    backups.canOpen(target, session, { Bindings.current(this, glanceId(target.number)) },
        { ownsWidget(target.number) })

class WidgetLogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = background {
        val app = context.applicationContext
        val target = Target.from(intent)
        val manager = app.backups
        try {
            withTimeout(4000) { manager.awaitStartup() }
            val session = checkNotNull(manager.state.value.session)
            manager.quickLog(target, session, { Bindings.current(app, app.glanceId(target.number)) },
                { app.ownsWidget(target.number) })
        } catch (_: Exception) {
            Feedback.clear(target)
            withContext(Dispatchers.Main) {
                Toast.makeText(app, "Could not confirm log. Check LAST.", Toast.LENGTH_SHORT).show()
            }
            if (app.ownsWidget(target.number)) {
                refreshSession(target.number)
                ActivityWidget().update(app, app.glanceId(target.number))
            }
            return@background
        }
        app.widgetSync.awaitDelivery()
    }
}
