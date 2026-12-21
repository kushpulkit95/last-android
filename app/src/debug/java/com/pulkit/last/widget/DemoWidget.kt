package com.pulkit.last.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.*
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.layout.*
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.pulkit.last.MainActivity
import com.pulkit.last.R
import com.pulkit.last.ui.theme.ActivityColor

class DemoReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = DemoWidget()
}

private val simulatedTaps = intPreferencesKey("demo_taps")

internal data class DemoStats(val taps: Int = 0) {
    val days = if (taps == 0) "02" else "00"
    val weekly = 2 + taps
}

class SimulateLog : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[simulatedTaps] = (prefs[simulatedTaps] ?: 0) + 1
        }
        DemoWidget().update(context, glanceId)
    }
}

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

class DemoWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(
        WidgetLayout.entries.map { it.minimum }.toSet()
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val taps = currentState<Preferences>()[simulatedTaps] ?: 0
            ShampooCard(DemoStats(taps))
        }
    }
}

@Composable
private fun ShampooCard(stats: DemoStats) {
    val layout = WidgetLayout.forSize(LocalSize.current)
    val context = LocalContext.current
    val digits = remember(stats.days) { counterBitmap(context, stats.days) }
    val card = GlanceModifier.fillMaxSize()
        .background(ImageProvider(R.drawable.widget_card))
        .clickable(actionStartActivity<MainActivity>())

    when (layout) {
        WidgetLayout.Compact -> Column(
            card, horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Shower(22)
                Label(" SHAMPOO", 12)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Counter(digits, stats, 34)
                DemoButton()
            }
            Label("DEMO  \u00B7  ${stats.weekly}\u00D7 / WEEK")
        }
        WidgetLayout.Expanded -> Row(
            card.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Shower(32)
            Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Label("SHAMPOO", 13)
                Counter(digits, stats, 42)
            }
            Column(GlanceModifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Label("${stats.weekly}\u00D7", 19)
                Label("THIS WEEK")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Label("DEMO")
                DemoButton()
            }
        }
        WidgetLayout.Slim -> Row(
            card.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            Shower(26)
            Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Label("SHAMPOO", 12)
                Label("DEMO  \u00B7  ${stats.weekly}\u00D7 / WEEK")
            }
            Counter(digits, stats, 26)
            DemoButton()
        }
        WidgetLayout.Minimal -> Row(card, verticalAlignment = Alignment.CenterVertically) {
            Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Label("SHAMPOO")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Digits(digits, stats, 18)
                    Label("d")
                }
                Label("DEMO")
            }
            DemoButton()
        }
    }
}

@Composable
private fun Label(text: String, size: Int = 10) {
    Text(text, maxLines = 1, style = TextStyle(
        color = ColorProvider(R.color.widget_ink), fontSize = size.sp,
        fontWeight = if (size > 10) FontWeight.Bold else FontWeight.Medium
    ))
}

@Composable
private fun Shower(size: Int) {
    Image(ImageProvider(R.drawable.widget_shower), null, GlanceModifier.size(size.dp),
        colorFilter = ColorFilter.tint(ColorProvider(ActivityColor.Blue.color)))
}

@Composable
private fun Counter(bitmap: Bitmap, stats: DemoStats, height: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Digits(bitmap, stats, height)
        Label("DAYS AGO")
    }
}

@Composable
private fun Digits(bitmap: Bitmap, stats: DemoStats, height: Int) {
    Image(ImageProvider(bitmap), stats.days.toInt().toString(),
        GlanceModifier.size((height * 1.6f).dp, height.dp),
        colorFilter = ColorFilter.tint(ColorProvider(R.color.widget_ink)))
}

@Composable
private fun DemoButton() {
    Image(ImageProvider(R.drawable.widget_plus), "Simulate Shampoo log",
        GlanceModifier.size(48.dp).clickable(actionRunCallback<SimulateLog>()))
}

// A small monochrome mask keeps Doto local. The host applies the day/night tint.
private fun counterBitmap(context: Context, digits: String): Bitmap {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = context.resources.getFont(R.font.doto)
        fontVariationSettings = "'wght' 900, 'ROND' 100"
        textSize = 128f
    }
    val bounds = Rect()
    paint.getTextBounds(digits, 0, digits.length, bounds)
    return Bitmap.createBitmap(bounds.width() + 8, bounds.height() + 8, Bitmap.Config.ARGB_8888)
        .also { Canvas(it).drawText(digits, 4f - bounds.left, 4f - bounds.top, paint) }
}
