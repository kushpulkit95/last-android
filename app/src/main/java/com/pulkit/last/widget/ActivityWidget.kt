package com.pulkit.last.widget

import android.content.Context
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.collectAsState
import androidx.glance.action.actionStartActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import com.pulkit.last.MainActivity
import com.pulkit.last.R

internal enum class WidgetLayout(val minimum: DpSize) {
    Expanded(DpSize(230.dp, 96.dp)),
    Slim(DpSize(230.dp, 48.dp)),
    Compact(DpSize(110.dp, 96.dp)),
    Minimal(DpSize(110.dp, 48.dp));

    companion object {
        // The host can shrink both axes independently, including below the compact height.
        fun forSize(size: DpSize) = entries.firstOrNull {
            size.width >= it.minimum.width && size.height >= it.minimum.height
        } ?: Minimal
    }
}

// An update can reach an already-running Glance session without restarting provideGlance.
private val refresh = MutableSharedFlow<Int>(extraBufferCapacity = 64)

class ActivityWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ActivityWidget()

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { refresh.tryEmit(it) }
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager,
        appWidgetId: Int, newOptions: Bundle) {
        refresh.tryEmit(appWidgetId)
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    }
}

internal data class Frame(val data: WidgetData, val art: WidgetArt? = null)

internal val responsive = SizeMode.Responsive(WidgetLayout.entries.map { it.minimum }.toSet())

internal class ActivityWidget : GlanceAppWidget() {
    override val sizeMode = responsive

    override suspend fun onDelete(context: Context, glanceId: GlanceId) {
        Bindings.set(context, glanceId, null)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun provideGlance(context: Context, id: GlanceId): Unit = coroutineScope {
        val manager = context.backups
        val number = GlanceAppWidgetManager(context).getAppWidgetId(id)
        withTimeoutOrNull(2000) { manager.awaitStartup() }
        // One short-lived flow per Glance session, shared across responsive sizes. No Room subscription.
        val frame = combine(manager.state, refresh.filter { it == number }.onStart { emit(number) }) { state, _ ->
            state
        }.mapLatest { state ->
            try {
                val data = manager.resolve(state.session, Bindings.read(context, id))
                Frame(data, (data as? Tracked)?.art(context))
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                Frame(Notice.Busy)
            }
        }.flowOn(Dispatchers.IO).stateIn(this)
        provideContent {
            WidgetCard(frame.collectAsState().value, number)
        }
    }
}

// Compose before committing a configuration so synchronous render failures can be reported.
internal class SnapshotWidget(private val frame: Frame, private val number: Int) : GlanceAppWidget() {
    override val sizeMode = responsive
    override val stateDefinition = null
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { WidgetCard(frame, number) }
    }
}

internal fun refreshSession(number: Int) { refresh.tryEmit(number) }

@Composable
private fun WidgetCard(frame: Frame, number: Int) {
    val layout = WidgetLayout.forSize(LocalSize.current)
    val context = LocalContext.current
    val card = GlanceModifier.fillMaxSize().background(ImageProvider(R.drawable.widget_card))
    val data = frame.data
    if (data is Notice) {
        val intent = if (data.configure) Intent(context, WidgetConfigurationActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, number)
        else Intent(context, MainActivity::class.java)
        Column(card.clickable(actionStartActivity(intent)).padding(horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
            Text(data.text, maxLines = 2, style = TextStyle(color = ColorProvider(R.color.widget_ink),
                fontSize = 11.sp, textAlign = TextAlign.Center))
            if (data.configure && data != Notice.Empty) Label("Configure", 10, true)
        }
        return
    }
    data as Tracked
    val art = requireNotNull(frame.art)
    val open = GlanceModifier.clickable(actionStartActivity<MainActivity>())
    when (layout) {
        WidgetLayout.Compact -> Column(card.padding(horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically) {
            Row(open.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Glyph(data, art, 18)
                Label(" " + data.name.uppercase(), 11)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(open.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Digits(data, art, 50, 29)
                    Label(if (data.stats.elapsedDays == null) "NEVER" else "DAYS AGO", 8, true)
                }
                DisabledPlus()
            }
            Label(data.last, 10, true, open)
        }
        WidgetLayout.Slim, WidgetLayout.Expanded -> Row(card.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            val wide = layout == WidgetLayout.Expanded
            Row(open.defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
                Glyph(data, art, if (wide) 28 else 21)
                Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(data.name.uppercase(), 12)
                    if (wide) Counter(data, art, 85, 36)
                    Label(data.last, 10, true)
                }
                if (wide) {
                    Column(GlanceModifier.width(55.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Label("${data.stats.weekCount}×", 17)
                        Label("THIS WEEK", 9, true)
                    }
                } else Counter(data, art, 60, 24)
            }
            DisabledPlus()
        }
        WidgetLayout.Minimal -> Row(card.padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(open.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Label(data.name, 10)
                if (data.stats.elapsedDays == null) Label("Never", 10, true)
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    Digits(data, art, 41, 18)
                    Label("d", 9, true)
                }
            }
            DisabledPlus()
        }
    }
}

@Composable
private fun Label(text: String, size: Int, secondary: Boolean = false, modifier: GlanceModifier = GlanceModifier) {
    Text(text, modifier, maxLines = 1, style = TextStyle(
        color = ColorProvider(if (secondary) R.color.widget_muted else R.color.widget_ink),
        fontSize = size.sp, fontWeight = if (size > 10) FontWeight.Bold else FontWeight.Medium
    ))
}

@Composable
private fun Glyph(data: Tracked, art: WidgetArt, size: Int) {
    Image(ImageProvider(art.icon), null, GlanceModifier.size(size.dp),
        colorFilter = ColorFilter.tint(androidx.glance.color.ColorProvider(
            day = data.color.widgetTint(false), night = data.color.widgetTint(true))))
}

@Composable
private fun Counter(data: Tracked, art: WidgetArt, width: Int, height: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Digits(data, art, width, height)
        Label(if (data.stats.elapsedDays == null) "NEVER" else "DAYS AGO", 9, true)
    }
}

@Composable
private fun Digits(data: Tracked, art: WidgetArt, width: Int, height: Int) {
    Image(ImageProvider(art.counter), data.summary, GlanceModifier.size(width.dp, height.dp),
        colorFilter = ColorFilter.tint(ColorProvider(R.color.widget_ink)))
}

@Composable
private fun DisabledPlus() {
    Image(ImageProvider(R.drawable.widget_plus), "Quick log unavailable", GlanceModifier.size(48.dp))
}
