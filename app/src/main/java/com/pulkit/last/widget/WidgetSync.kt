package com.pulkit.last.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.*
import androidx.glance.appwidget.GlanceAppWidgetManager
import com.pulkit.last.LastApplication
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import java.time.Instant
import java.time.ZoneId

internal val Context.widgetSync get() = (applicationContext as LastApplication).container.widgets

private fun Context.installed() = AppWidgetManager.getInstance(this)
    .getAppWidgetIds(ComponentName(this, ActivityWidgetReceiver::class.java))

internal fun nextRollover(now: Instant, zone: ZoneId, count: Int): Instant? =
    if (count == 0) null else now.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant()

@Synchronized
internal fun scheduleRollover(context: Context) {
    val alarm = context.getSystemService(AlarmManager::class.java)
    val intent = PendingIntent.getBroadcast(context, 0, Intent(context, WidgetClockReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE)
    val next = nextRollover(Instant.now(), ZoneId.systemDefault(), context.installed().size)
    if (next == null) alarm.cancel(intent)
    else alarm.set(AlarmManager.RTC, next.toEpochMilli(), intent)
}

internal fun Context.glanceId(number: Int) = requireNotNull(GlanceAppWidgetManager(this).getGlanceIdBy(
    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, number)))

internal suspend fun refreshMatching(
    instances: IntArray,
    activities: Set<String>?,
    bound: suspend (Int) -> String?,
    update: suspend (Int) -> Unit
) {
    for (number in instances) {
        try {
            if (activities == null || bound(number) in activities) update(number)
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Exception) {
            // A failed instance must not block the others. The next host update retries presentation.
        }
    }
}

internal class WidgetSync(private val app: Context) {
    private val signal = Channel<Unit>(Channel.CONFLATED)
    private val pending = mutableSetOf<String>()
    private var all = false
    private var queued: CompletableDeferred<Unit>? = null
    private var running: CompletableDeferred<Unit>? = null

    suspend fun awaitDelivery() {
        synchronized(pending) { queued ?: running }?.await()
    }

    // One application consumer. No open database flow or per-instance job between events.
    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            for (event in signal) {
                delay(45)
                val batch = synchronized(pending) {
                    running = queued
                    queued = null
                    val ids = if (all) null else pending.toSet()
                    pending.clear()
                    all = false
                    ids
                }
                if (batch == null || batch.isNotEmpty()) runCatching { refresh(batch) }
                synchronized(pending) {
                    running?.complete(Unit)
                    running = null
                }
            }
        }
    }

    fun changed(uuid: String?) {
        if (uuid == null) Feedback.clearAll()
        synchronized(pending) {
            if (queued == null) queued = CompletableDeferred()
            if (uuid == null || pending.size >= 64) all = true
            else if (!all) pending.add(uuid)
        }
        signal.trySend(Unit)
    }

    suspend fun refresh(activities: Set<String>? = null) {
        refreshMatching(app.installed(), activities, { Bindings.read(app, app.glanceId(it)) }) { number ->
            if (app.ownsWidget(number)) {
                refreshSession(number)
                ActivityWidget().update(app, app.glanceId(number))
            }
        }
    }
}

internal fun BroadcastReceiver.background(block: suspend () -> Unit) {
    val result = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            withTimeout(8000) { block() }
        } catch (_: Exception) {
            // Never replay an ambiguous mutation or log personal data.
        } finally {
            result.finish()
        }
    }
}

class WidgetClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = background {
        val app = context.applicationContext
        runCatching { scheduleRollover(app) }
        if (app.installed().isNotEmpty()) app.widgetSync.refresh()
    }
}
