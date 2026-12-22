package de.paulrennecke.klimaaachen

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

class SensorWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(id)
        }.getOrNull()

        provideContent {
            val prefs = currentState<Preferences>()
            // Observe state version so Glance reliably recomposes even while a session is active
            val stateVersion = prefs[STATE_VERSION_KEY] ?: 0L
            val useFallback = prefs[USE_FALLBACK_KEY] ?: KlimaStore.widgetUseFallback(context, appWidgetId)
            val displayState = KlimaStore.widgetDisplayState(context, useFallback, appWidgetId)
            val updated = KlimaStore.updated(context)
            val widgetSize = LocalSize.current

            GlanceTheme {
                Content(
                    context = context,
                    appWidgetId = appWidgetId,
                    displayState = displayState,
                    updated = updated,
                    widgetSize = widgetSize,
                    stateVersion = stateVersion
                )
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Content(
        context: Context,
        appWidgetId: Int?,
        displayState: WidgetDisplayState,
        updated: Long,
        widgetSize: DpSize,
        @Suppress("UNUSED_PARAMETER") stateVersion: Long
    ) {
        val openApp = actionStartActivity(Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        })

        fun openStationAction(stationName: String) = actionStartActivity(
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_STATION
                putExtra(MainActivity.EXTRA_STATION_NAME, stationName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                data = Uri.parse("klima://station/${Uri.encode(stationName)}")
            }
        )

        val openCenterLocation = actionStartActivity(
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_LOCATION
                putExtra(MainActivity.EXTRA_USE_MANUAL, displayState.effectiveManual)
                if (appWidgetId != null) {
                    putExtra(MainActivity.EXTRA_WIDGET_ID, appWidgetId)
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                data = Uri.parse("klima://location/${if (displayState.effectiveManual) "manual" else "gps"}/${appWidgetId ?: "default"}")
            }
        )

        val openSettings = actionStartActivity(
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_SETTINGS
                if (appWidgetId != null) {
                    putExtra(MainActivity.EXTRA_WIDGET_ID, appWidgetId)
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                data = Uri.parse("klima://settings/${appWidgetId ?: "default"}")
            }
        )

        val rawCardFill = GlanceTheme.colors.surfaceVariant.getColor(context).toArgb()
        val rawHubFill = GlanceTheme.colors.widgetBackground.getColor(context).toArgb()
        val cardAlpha = if (displayState.bgOpacity < 0.99f) {
            (185 + (70 * displayState.bgOpacity).toInt()).coerceIn(185, 255)
        } else {
            255
        }
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val palette = GraphicPalette(
            cardFill = withAlpha(rawCardFill, cardAlpha),
            cardStroke = withAlpha(
                GlanceTheme.colors.outline.getColor(context).toArgb(),
                if (isDark) 46 else 42
            ),
            hubFill = withAlpha(rawHubFill, cardAlpha),
            textPrimary = GlanceTheme.colors.onSurface.getColor(context).toArgb(),
            textSecondary = GlanceTheme.colors.onSurfaceVariant.getColor(context).toArgb(),
            isDark = isDark
        )

        val contentWidthDp = (widgetSize.width.value - 20f).coerceAtLeast(180f)
        val activeMetrics = displayState.metrics
        val isScrollMode = displayState.overflowMode == WidgetOverflowMode.SCROLL
        val textScale = displayState.textScale
        val widgetBgComposeColor = GlanceTheme.colors.widgetBackground.getColor(context)
            .copy(alpha = displayState.bgOpacity)

        Column(
            modifier = GlanceModifier.fillMaxSize()
                .background(widgetBgComposeColor)
                .cornerRadius(24.dp)
                .padding(10.dp),
        ) {
            if (displayState.error != null) {
                Box(
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth().clickable(openApp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        displayState.error,
                        style = TextStyle(color = GlanceTheme.colors.error, fontSize = 12.sp),
                    )
                }
            } else if (displayState.nearestStations.isEmpty()) {
                Box(
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth().clickable(openApp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Lade Sensordaten …",
                        style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp),
                    )
                }
            } else if (displayState.showAverage) {
                // Combine nearest (connected to average hub) + extra pinned (same box size, no hub line)
                val allSlots = displayState.nearestStations.map { WidgetStationSlot(it, includedInAverage = true) } +
                    displayState.extraPinned.map { WidgetStationSlot(it, includedInAverage = false) }
                val graphicSlots = allSlots.take(8)

                val layout = computeAverageGraphicLayout(
                    widgetSize = widgetSize,
                    totalCount = graphicSlots.size
                )

                // In SCROLL mode, check if all stations + hub fit cleanly at readable font size inside the radial graphic.
                // If not (or if > 8 stations), switch to a smooth scrollable list with Average Banner + full-height uniform cards.
                val needsScrollableAverageLayout = if (isScrollMode) {
                    val sampleRect = layout.cardRectsDp.firstOrNull()
                    val cardsFit = sampleRect != null && graphicSlots.all { slot ->
                        measureRequiredCardHeightDp(
                            station = slot.station,
                            widthDp = sampleRect.width(),
                            metrics = activeMetrics,
                            textScale = textScale
                        ) <= sampleRect.height() + 1f
                    }
                    val hubFits = doesHubFitAtReadableSize(
                        avgStations = displayState.nearestStations,
                        hubRDp = layout.hubRDp,
                        metrics = activeMetrics,
                        textScale = textScale
                    )
                    allSlots.size > 8 || !cardsFit || !hubFits
                } else {
                    false
                }

                if (needsScrollableAverageLayout) {
                    val gapDp = 6f
                    val useTwoColumns = allSlots.size >= 2 && contentWidthDp >= 220f
                    val rows = if (useTwoColumns) allSlots.chunked(2) else allSlots.map { listOf(it) }
                    val cardWidthDp = if (useTwoColumns) {
                        ((contentWidthDp - gapDp) / 2f).coerceAtLeast(96f)
                    } else {
                        contentWidthDp
                    }
                    val bannerHeightDp = measureRequiredAverageBannerHeightDp(
                        avgStations = displayState.nearestStations,
                        widthDp = contentWidthDp,
                        metrics = activeMetrics,
                        textScale = textScale
                    )
                    val cardHeightDp = allSlots.maxOf { slot ->
                        measureRequiredCardHeightDp(slot.station, cardWidthDp, activeMetrics, textScale)
                    }

                    val bannerBmp = renderAverageBannerBitmap(
                        context = context,
                        avgStations = displayState.nearestStations,
                        widthDp = contentWidthDp,
                        heightDp = bannerHeightDp,
                        palette = palette,
                        metrics = activeMetrics,
                        textScale = textScale,
                        averageTrend = displayState.averageTrend
                    )

                    LazyColumn(
                        modifier = GlanceModifier.defaultWeight().fillMaxWidth()
                    ) {
                        item {
                            Image(
                                provider = ImageProvider(bannerBmp),
                                contentDescription = "Mittelwert der Klimastationen",
                                contentScale = ContentScale.FillBounds,
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .height(bannerHeightDp.dp)
                                    .padding(bottom = gapDp.dp)
                                    .clickable(openCenterLocation)
                            )
                        }

                        items(rows) { rowSlots ->
                            Row(
                                modifier = GlanceModifier.fillMaxWidth().padding(bottom = gapDp.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                rowSlots.forEachIndexed { idx, slot ->
                                    if (idx > 0) Spacer(GlanceModifier.width(gapDp.dp))
                                    val cardBmp = renderSingleStationCardBitmap(
                                        context = context,
                                        station = slot.station,
                                        widthDp = cardWidthDp,
                                        heightDp = cardHeightDp,
                                        palette = palette,
                                        metrics = activeMetrics,
                                        textScale = textScale,
                                        trend = displayState.stationTrends[slot.station.name]
                                    )
                                    Image(
                                        provider = ImageProvider(cardBmp),
                                        contentDescription = slot.station.name,
                                        contentScale = ContentScale.FillBounds,
                                        modifier = GlanceModifier
                                            .defaultWeight()
                                            .height(cardHeightDp.dp)
                                            .clickable(openStationAction(slot.station.name))
                                    )
                                }
                                if (useTwoColumns && rowSlots.size == 1) {
                                    Spacer(GlanceModifier.width(gapDp.dp))
                                    Spacer(GlanceModifier.defaultWeight())
                                }
                            }
                        }
                    }
                } else {
                    val graphicBitmap = renderAverageGraphicBitmap(
                        context = context,
                        slots = graphicSlots,
                        layout = layout,
                        palette = palette,
                        metrics = activeMetrics,
                        textScale = textScale,
                        stationTrends = displayState.stationTrends,
                        averageTrend = displayState.averageTrend
                    )

                    // Interactive Graphic Area: Bitmap + exact clickable hitboxes for all station cards & center hub
                    Box(
                        modifier = GlanceModifier.defaultWeight().fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .width(layout.availWdp.dp)
                                .height(layout.availHdp.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            Image(
                                provider = ImageProvider(graphicBitmap),
                                contentDescription = "Mittelwert-Grafik der Klimastationen",
                                contentScale = ContentScale.FillBounds,
                                modifier = GlanceModifier.fillMaxSize()
                            )

                            // Wrap card hitboxes inside a dedicated container to stay well within Glance's 10-child limit
                            Box(
                                modifier = GlanceModifier.fillMaxSize(),
                                contentAlignment = Alignment.TopStart
                            ) {
                                graphicSlots.forEachIndexed { idx, slot ->
                                    val rect = layout.cardRectsDp.getOrNull(idx) ?: return@forEachIndexed
                                    Box(
                                        modifier = GlanceModifier.padding(
                                            start = rect.left.dp,
                                            top = rect.top.dp
                                        )
                                    ) {
                                        Box(
                                            modifier = GlanceModifier
                                                .width(rect.width().dp)
                                                .height(rect.height().dp)
                                                .clickable(openStationAction(slot.station.name))
                                        ) {}
                                    }
                                }
                            }

                            // Click target for the central average hub -> jumps to Pin / GPS location in app
                            val hubLeft = (layout.hubCxDp - layout.hubRDp).coerceAtLeast(0f)
                            val hubTop = (layout.hubCyDp - layout.hubRDp).coerceAtLeast(0f)
                            val hubDia = layout.hubRDp * 2f
                            Box(
                                modifier = GlanceModifier.padding(
                                    start = hubLeft.dp,
                                    top = hubTop.dp
                                )
                            ) {
                                Box(
                                    modifier = GlanceModifier
                                        .width(hubDia.dp)
                                        .height(hubDia.dp)
                                        .clickable(openCenterLocation)
                                ) {}
                            }
                        }
                    }
                }
            } else {
                // No average hub: show nearest + extra pinned stations in uniform cards (shrink OR scroll without "...")
                val allCards = displayState.nearestStations + displayState.extraPinned
                val useTwoColumns = allCards.size >= 4 && contentWidthDp >= 220f
                val rows = if (useTwoColumns) allCards.chunked(2) else allCards.map { listOf(it) }
                val gapDp = 6f
                val availHdp = (widgetSize.height.value - 54f).coerceAtLeast(90f)
                val cardWidthDp = if (useTwoColumns) {
                    ((contentWidthDp - gapDp) / 2f).coerceAtLeast(88f)
                } else {
                    contentWidthDp
                }
                val naturalRowH = ((availHdp - (rows.size - 1).coerceAtLeast(0) * gapDp) / rows.size.coerceAtLeast(1))
                    .coerceIn(34f, 200f)
                val rowHeightDp = if (isScrollMode) {
                    val requiredH = allCards.maxOf { measureRequiredCardHeightDp(it, cardWidthDp, activeMetrics, textScale) }
                    max(naturalRowH, requiredH)
                } else {
                    naturalRowH
                }

                LazyColumn(
                    modifier = GlanceModifier.defaultWeight().fillMaxWidth()
                ) {
                    items(rows) { rowStations ->
                        Row(
                            modifier = GlanceModifier.fillMaxWidth().padding(bottom = gapDp.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowStations.forEachIndexed { idx, station ->
                                if (idx > 0) Spacer(GlanceModifier.width(gapDp.dp))
                                val cardBmp = renderSingleStationCardBitmap(
                                    context = context,
                                    station = station,
                                    widthDp = cardWidthDp,
                                    heightDp = rowHeightDp,
                                    palette = palette,
                                    metrics = activeMetrics,
                                    textScale = textScale,
                                    trend = displayState.stationTrends[station.name]
                                )
                                Image(
                                    provider = ImageProvider(cardBmp),
                                    contentDescription = station.name,
                                    contentScale = ContentScale.FillBounds,
                                    modifier = GlanceModifier
                                        .defaultWeight()
                                        .height(rowHeightDp.dp)
                                        .clickable(openStationAction(station.name))
                                )
                            }
                            // Keep identical box width even if the last row has only 1 station
                            if (useTwoColumns && rowStations.size == 1) {
                                Spacer(GlanceModifier.width(gapDp.dp))
                                Spacer(GlanceModifier.defaultWeight())
                            }
                        }
                    }
                }
            }

            // Material 3 Expressive Footer: separate Spacer so top spacing is NOT subtracted from Row height in Glance RemoteViews
            Spacer(GlanceModifier.height(6.dp))
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(30.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val locText = when {
                    displayState.effectiveManual && displayState.isAutoFallback -> "Auto-Pin"
                    displayState.effectiveManual -> "Manuell"
                    else -> "GPS"
                }
                val locIconRes = if (displayState.effectiveManual) R.drawable.ic_manual_pin else R.drawable.ic_gps

                Row(
                    modifier = GlanceModifier
                        .height(28.dp)
                        .background(GlanceTheme.colors.secondaryContainer)
                        .cornerRadius(14.dp)
                        .clickable(actionRunCallback<ToggleLocationCallback>())
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(locIconRes),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
                        modifier = GlanceModifier.size(13.dp)
                    )
                    Spacer(GlanceModifier.width(4.dp))
                    Text(
                        locText,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSecondaryContainer,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        ),
                    )
                }

                Spacer(GlanceModifier.defaultWeight())

                Row(
                    modifier = GlanceModifier
                        .height(28.dp)
                        .background(GlanceTheme.colors.surfaceVariant)
                        .cornerRadius(14.dp)
                        .padding(start = 6.dp, end = if (updated > 0) 9.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .size(22.dp)
                            .cornerRadius(11.dp)
                            .clickable(actionRunCallback<RefreshCallback>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_refresh),
                            contentDescription = "Aktualisieren",
                            colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                            modifier = GlanceModifier.size(15.dp)
                        )
                    }

                    if (updated > 0) {
                        Spacer(GlanceModifier.width(2.dp))
                        Box(
                            modifier = GlanceModifier
                                .clickable(openApp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                "Stand " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(updated)),
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                    fontSize = 10.5.sp,
                                    textAlign = TextAlign.Start
                                )
                            )
                        }
                    }
                }

                Spacer(GlanceModifier.width(6.dp))

                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .background(GlanceTheme.colors.surfaceVariant)
                        .cornerRadius(14.dp)
                        .clickable(openSettings),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_settings),
                        contentDescription = "Einstellungen öffnen",
                        colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                        modifier = GlanceModifier.size(15.dp)
                    )
                }
            }
        }
    }

    companion object {
        private val USE_FALLBACK_KEY = booleanPreferencesKey("use_fallback")
        private val STATE_VERSION_KEY = longPreferencesKey("state_version")

        suspend fun syncAndUpdateAll(context: Context) {
            val version = System.nanoTime()
            val manager = GlanceAppWidgetManager(context)
            val glanceIds = manager.getGlanceIds(SensorWidget::class.java)
            glanceIds.forEach { glanceId ->
                val appWidgetId = runCatching { manager.getAppWidgetId(glanceId) }.getOrNull()
                val useFallback = KlimaStore.widgetUseFallback(context, appWidgetId)
                updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[USE_FALLBACK_KEY] = useFallback
                        this[STATE_VERSION_KEY] = version
                    }
                }
            }
            SensorWidget().updateAll(context)
        }

        suspend fun syncAndUpdateSingle(context: Context, glanceId: GlanceId, useFallback: Boolean) {
            val version = System.nanoTime()
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[USE_FALLBACK_KEY] = useFallback
                    this[STATE_VERSION_KEY] = version
                }
            }
            SensorWidget().update(context, glanceId)
        }
    }
}

private data class WidgetStationSlot(
    val station: Sensor,
    val includedInAverage: Boolean
)

private data class GraphicPalette(
    val cardFill: Int,
    val cardStroke: Int,
    val hubFill: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val isDark: Boolean
)

private data class AverageGraphicLayout(
    val availWdp: Float,
    val availHdp: Float,
    val hubCxDp: Float,
    val hubCyDp: Float,
    val hubRDp: Float,
    val cardRectsDp: List<RectF>
)

private data class FittedCardPlan(
    val nameSizePx: Float,
    val pinSizePx: Float,
    val primarySizePx: Float,
    val detailSizePx: Float,
    val titleGapPx: Float,
    val inlineTokens: List<String>,
    val extraLines: List<String>,
    val lineGapPx: Float
)

private fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

private fun temperatureColor(temp: Double?): Int {
    val t = temp ?: 10.0
    return when {
        t < 0 -> Color.parseColor("#1565C0")
        t < 5 -> Color.parseColor("#42A5F5")
        t < 10 -> Color.parseColor("#66BB6A")
        t < 15 -> Color.parseColor("#FBC02D")
        t < 20 -> Color.parseColor("#FB8C00")
        t < 25 -> Color.parseColor("#EF5350")
        else -> Color.parseColor("#C62828")
    }
}

private fun extractMetricValue(station: Sensor, metric: WidgetMetric): Double? = when (metric) {
    WidgetMetric.TEMPERATURE -> station.temperature
    WidgetMetric.HUMIDITY -> station.humidity
    WidgetMetric.WIND -> station.windSpeed
    WidgetMetric.GUST -> station.gust
    WidgetMetric.PRESSURE -> station.pressure
    WidgetMetric.SOLAR -> station.solarRadiation
    WidgetMetric.DISTANCE -> station.distanceKm
}

private fun formatMetricValue(metric: WidgetMetric, value: Double?, compact: Boolean = false): String? {
    val v = value ?: return null
    return when (metric) {
        WidgetMetric.TEMPERATURE -> String.format(Locale.GERMANY, "%.1f°", v)
        WidgetMetric.HUMIDITY -> String.format(Locale.GERMANY, "%.0f%%", v)
        WidgetMetric.WIND -> String.format(Locale.GERMANY, "%.1f m/s", v)
        WidgetMetric.GUST -> if (compact) {
            String.format(Locale.GERMANY, "B %.1f", v)
        } else {
            String.format(Locale.GERMANY, "Böe %.1f m/s", v)
        }
        WidgetMetric.PRESSURE -> String.format(Locale.GERMANY, "%.0f hPa", v)
        WidgetMetric.SOLAR -> String.format(Locale.GERMANY, "%.0f W/m²", v)
        WidgetMetric.DISTANCE -> String.format(Locale.GERMANY, "%.1f km", v)
    }
}

private fun wrapTokensToLines(
    tokens: List<String>,
    paint: TextPaint,
    maxWidthPx: Float,
    separator: String = " · "
): List<String> {
    if (tokens.isEmpty()) return emptyList()
    val lines = mutableListOf<String>()
    var current = ""
    for (token in tokens) {
        if (current.isEmpty()) {
            current = token
        } else {
            val candidate = "$current$separator$token"
            if (paint.measureText(candidate) <= maxWidthPx) {
                current = candidate
            } else {
                lines.add(current)
                current = token
            }
        }
    }
    if (current.isNotEmpty()) {
        lines.add(current)
    }
    return lines
}

/**
 * Measures the card height (in dp) needed to render station name + ALL selected metrics at
 * comfortable readable font sizes with zero truncation ("...").
 */
private fun measureRequiredCardHeightDp(
    station: Sensor,
    widthDp: Float,
    metrics: Set<WidgetMetric>,
    textScale: Float = 1.0f
): Float {
    val contentWidth = (widthDp - 18f).coerceAtLeast(48f)
    val orderedMetrics = WidgetMetric.entries.filter { it in metrics }
        .ifEmpty { listOf(WidgetMetric.TEMPERATURE) }
    val secondaryMetrics = orderedMetrics.drop(1)
    val compactTokens = widthDp < 130f
    val secondaryTokens = secondaryMetrics.mapNotNull { m ->
        formatMetricValue(m, extractMetricValue(station, m), compact = compactTokens)
    }

    val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 10.6f * textScale
        typeface = Typeface.DEFAULT_BOLD
    }
    val primaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12.6f * textScale
        typeface = Typeface.DEFAULT_BOLD
    }
    val detailPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 9.4f * textScale
    }

    val nameH = namePaint.descent() - namePaint.ascent()
    val primaryH = primaryPaint.descent() - primaryPaint.ascent()
    val detailH = detailPaint.descent() - detailPaint.ascent()
    val lineGap = 3f * textScale
    val extraLines = wrapTokensToLines(secondaryTokens, detailPaint, contentWidth)
    val bodyH = primaryH + if (extraLines.isNotEmpty()) extraLines.size * (detailH + lineGap) else 0f

    return (7f + nameH + 3.5f * textScale + bodyH + 7f).coerceAtLeast(44f)
}

/**
 * Checks whether the central average hub of radius [hubRDp] can fit all selected average metrics
 * at a comfortable readable font size without shrinking or truncating.
 */
private fun doesHubFitAtReadableSize(
    avgStations: List<Sensor>,
    hubRDp: Float,
    metrics: Set<WidgetMetric>,
    textScale: Float = 1.0f
): Boolean {
    if (hubRDp < 28f) return false
    val orderedMetrics = WidgetMetric.entries.filter { it in metrics }
        .ifEmpty { listOf(WidgetMetric.TEMPERATURE) }
    val primaryMetric = orderedMetrics.firstOrNull { it != WidgetMetric.DISTANCE } ?: orderedMetrics.first()
    val secondaryMetrics = orderedMetrics.filter { it != primaryMetric }

    fun avgFor(metric: WidgetMetric): Double? =
        avgStations.mapNotNull { extractMetricValue(it, metric) }.takeIf { it.isNotEmpty() }?.average()

    val primaryStr = formatMetricValue(primaryMetric, avgFor(primaryMetric), compact = true) ?: "–"
    val subTokens = secondaryMetrics
        .filter { it != WidgetMetric.DISTANCE || secondaryMetrics.size == 1 }
        .mapNotNull { m -> formatMetricValue(m, avgFor(m), compact = true) }

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = (hubRDp * 0.20f).coerceIn(7.8f, 11.5f) * textScale
        typeface = Typeface.DEFAULT_BOLD
    }
    val primaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        val baseRatio = if (primaryMetric == WidgetMetric.TEMPERATURE) 0.44f else 0.32f
        textSize = (hubRDp * baseRatio).coerceIn(10.5f, 22f) * textScale
        typeface = Typeface.DEFAULT_BOLD
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = (hubRDp * 0.18f).coerceIn(7.8f, 10.5f) * textScale
    }

    return layoutHubLinesInsideCircle(
        hubR = hubRDp,
        innerInset = 5.5f,
        primaryStr = primaryStr,
        subTokens = subTokens,
        labelPaint = labelPaint,
        primaryPaint = primaryPaint,
        subPaint = subPaint
    ) != null
}

private data class HubCircleLayout(
    val labelY: Float,
    val primaryY: Float,
    val subLines: List<Pair<String, Float>>
)

/**
 * Attempts to lay out `"Ø Mittel"`, [primaryStr], and ALL [subTokens] inside a circle of radius
 * [hubR] without any truncation ("..."). Returns null if the text does not fit at current paint sizes.
 */
private fun layoutHubLinesInsideCircle(
    hubR: Float,
    innerInset: Float,
    primaryStr: String,
    subTokens: List<String>,
    labelPaint: TextPaint,
    primaryPaint: TextPaint,
    subPaint: TextPaint
): HubCircleLayout? {
    val innerR = (hubR - innerInset).coerceAtLeast(4f)
    fun chordAt(yFromCenter: Float): Float {
        val sq = innerR * innerR - yFromCenter * yFromCenter
        return if (sq <= 0f) 0f else 2f * sqrt(sq) * 0.92f
    }

    val labelH = labelPaint.descent() - labelPaint.ascent()
    val primaryH = primaryPaint.descent() - primaryPaint.ascent()
    val subH = subPaint.descent() - subPaint.ascent()
    val gap = (innerR * 0.045f).coerceAtLeast(1f)

    // Estimate vertical stack height iteratively so lines sit vertically centered inside the circle
    // First test with 1..4 sub-lines greedily placed by exact chord width at each line's y position.
    val estSubLines = if (subTokens.isEmpty()) 0 else {
        val roughMaxW = (innerR * 1.45f).coerceAtLeast(10f)
        wrapTokensToLines(subTokens, subPaint, roughMaxW).size
    }

    // Try a few top offsets from compactly centered to slightly higher so bottom lines stay inside wider chords
    val candidateTopOffsets = listOf(
        -(labelH + primaryH + estSubLines * (subH + gap) + gap * 2f) / 2f,
        -innerR * 0.72f,
        -innerR * 0.80f
    )

    for (topStart in candidateTopOffsets) {
        val labelTop = topStart
        val labelCenterY = labelTop + labelH / 2f
        if (labelTop < -innerR * 0.92f) continue
        if (labelPaint.measureText("Ø Mittel") > chordAt(labelCenterY)) continue

        val primaryTop = labelTop + labelH + gap
        val primaryCenterY = primaryTop + primaryH / 2f
        if (primaryPaint.measureText(primaryStr) > chordAt(primaryCenterY)) continue

        if (subTokens.isEmpty()) {
            if (primaryTop + primaryH <= innerR * 0.92f) {
                return HubCircleLayout(
                    labelY = labelTop - labelPaint.ascent(),
                    primaryY = primaryTop - primaryPaint.ascent(),
                    subLines = emptyList()
                )
            }
            continue
        }

        // Pack ALL subTokens line by line using each line's exact circular chord width
        val placedSub = mutableListOf<Pair<String, Float>>()
        var tokenIdx = 0
        var curTop = primaryTop + primaryH + gap
        var allFit = true

        while (tokenIdx < subTokens.size) {
            val lineBottom = curTop + subH
            if (lineBottom > innerR * 0.93f) {
                allFit = false
                break
            }
            val chord = min(chordAt(curTop), chordAt(lineBottom))
            if (chord <= 0f) {
                allFit = false
                break
            }
            var lineText = ""
            while (tokenIdx < subTokens.size) {
                val tok = subTokens[tokenIdx]
                val candidate = if (lineText.isEmpty()) tok else "$lineText · $tok"
                if (subPaint.measureText(candidate) <= chord) {
                    lineText = candidate
                    tokenIdx++
                } else {
                    break
                }
            }
            if (lineText.isEmpty()) {
                // Single token didn't fit on this chord -> shrink needed
                allFit = false
                break
            }
            placedSub.add(lineText to (curTop - subPaint.ascent()))
            curTop += subH + gap
        }

        if (allFit) {
            return HubCircleLayout(
                labelY = labelTop - labelPaint.ascent(),
                primaryY = primaryTop - primaryPaint.ascent(),
                subLines = placedSub
            )
        }
    }

    return null
}

private fun drawStationCard(
    canvas: Canvas,
    rect: RectF,
    station: Sensor,
    palette: GraphicPalette,
    metrics: Set<WidgetMetric>,
    dp: (Float) -> Float,
    textScale: Float = 1.0f,
    maxPrimaryDp: Float? = null,
    maxNameDp: Float? = null,
    trend: Int? = null
) {
    val unitPx = dp(1f).coerceAtLeast(1f)
    val hDp = rect.height() / unitPx
    val wDp = rect.width() / unitPx
    val isStale = station.isStale()

    val cornerR = dp(14f).coerceAtMost(min(rect.width(), rect.height()) * 0.34f)
    val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.cardFill
        style = Paint.Style.FILL
    }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.cardStroke
        style = Paint.Style.STROKE
        strokeWidth = dp(0.9f)
    }

    canvas.drawRoundRect(rect, cornerR, cornerR, cardBgPaint)
    canvas.drawRoundRect(rect, cornerR, cornerR, cardBorderPaint)

    // Left temperature color pill (muted gray when sensor is stale > 2h)
    val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isStale) withAlpha(palette.textSecondary, 140) else temperatureColor(station.temperature)
        style = Paint.Style.FILL
    }
    val barInset = dp((hDp * 0.13f).coerceIn(5f, 12f)).coerceAtMost(rect.height() * 0.20f)
    val barWidthPx = dp((hDp * 0.044f).coerceIn(3.4f, 5.5f))
    val barRect = RectF(
        rect.left + dp(5.5f),
        rect.top + barInset,
        rect.left + dp(5.5f) + barWidthPx,
        rect.bottom - barInset
    )
    canvas.drawRoundRect(barRect, barWidthPx / 2f, barWidthPx / 2f, accentBarPaint)

    val padVertDp = (hDp * 0.075f).coerceIn(3f, 10f)
    val contentLeft = barRect.right + dp((wDp * 0.032f).coerceIn(4f, 8.5f))
    val contentRight = rect.right - dp((wDp * 0.035f).coerceIn(6f, 11f))
    val contentWidth = (contentRight - contentLeft).coerceAtLeast(dp(20f))

    // Uniform station name font size derived strictly from card dimensions + user text scale
    // so ALL cards match identically and remain subordinate to the central average hub.
    val rawNameDp = min(hDp * 0.14f + 2.0f, wDp * 0.095f).coerceIn(7.5f, 15.0f) * textScale
    val fixedNameDp = (maxNameDp?.let { min(rawNameDp, it) } ?: rawNameDp).coerceIn(6.2f, 20.0f)
    val fixedPinDp = (fixedNameDp * 0.88f).coerceAtLeast(5.8f)

    // Base metric font sizes scale cleanly with card size & user text scale, and stay strictly
    // smaller than the central average hub when maxPrimaryDp is provided.
    val rawPrimaryDp = min(hDp * 0.20f + 2.2f, wDp * 0.145f).coerceIn(9.5f, 19.5f) * textScale
    val basePrimaryDp = (maxPrimaryDp?.let { min(rawPrimaryDp, it) } ?: rawPrimaryDp).coerceIn(6.5f, 26.0f)

    val rawDetailDp = min(hDp * 0.125f + 1.5f, wDp * 0.09f).coerceIn(7.6f, 13.5f) * textScale
    val baseDetailDp = min(rawDetailDp, basePrimaryDp * 0.76f).coerceIn(5.8f, 18.0f)

    val orderedMetrics = WidgetMetric.entries.filter { it in metrics }
        .ifEmpty { listOf(WidgetMetric.TEMPERATURE) }
    val primaryMetric = orderedMetrics.first()
    val secondaryMetrics = orderedMetrics.drop(1)
    val compactTokens = wDp < 130f

    val basePrimaryStr = formatMetricValue(primaryMetric, extractMetricValue(station, primaryMetric), compact = compactTokens) ?: "–"
    val trendSuffix = if (primaryMetric == WidgetMetric.TEMPERATURE && trend != null && !isStale) {
        " ${trendArrow(trend)}"
    } else ""
    val primaryStr = "$basePrimaryStr$trendSuffix"

    val secondaryTokens = secondaryMetrics.mapNotNull { m ->
        formatMetricValue(m, extractMetricValue(station, m), compact = compactTokens)
    }

    val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isStale) palette.textSecondary else palette.textPrimary
        typeface = Typeface.DEFAULT_BOLD
        textSize = dp(fixedNameDp)
    }
    val pinPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textSecondary
        textAlign = Paint.Align.RIGHT
        textSize = dp(fixedPinDp)
    }
    val primaryValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = when {
            isStale -> palette.textSecondary
            primaryMetric == WidgetMetric.TEMPERATURE -> temperatureColor(station.temperature)
            else -> palette.textPrimary
        }
        typeface = Typeface.DEFAULT_BOLD
    }
    val detailPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textSecondary
    }

    val badgeText = buildString {
        if (isStale) append("⏱")
        if (station.isPinned) append("📌")
    }
    val nameSizePx = namePaint.textSize
    val pinSizePx = pinPaint.textSize
    val pinReservedW = if (badgeText.isNotEmpty()) pinPaint.measureText(badgeText) + dp(2.5f) else 0f
    val nameMaxW = (contentWidth - pinReservedW).coerceAtLeast(dp(12f))
    val displayStationName = TextUtils.ellipsize(
        station.name,
        namePaint,
        nameMaxW,
        TextUtils.TruncateAt.END
    ).toString()

    val nameLineH = namePaint.descent() - namePaint.ascent()
    val availContentH = (rect.height() - dp(padVertDp) * 2f).coerceAtLeast(dp(12f))

    // Shrink-to-fit solver for metrics ONLY: keeps station name uniform across all cards and
    // guarantees ALL metric values fit both horizontally and vertically with ZERO "..."
    var chosenPlan: FittedCardPlan? = null
    var scale = 1.0f
    var cardAttempt = 0
    while (cardAttempt++ < 22) {
        val primarySizePx = dp((basePrimaryDp * scale).coerceAtLeast(4.8f))
        val detailSizePx = dp((baseDetailDp * scale).coerceAtLeast(4.3f))
        primaryValPaint.textSize = primarySizePx
        detailPaint.textSize = detailSizePx

        val titleGapPx = dp((hDp * 0.045f).coerceIn(1.5f, 7.0f) * scale.coerceAtLeast(0.5f))
        val availValuesH = (availContentH - nameLineH - titleGapPx).coerceAtLeast(dp(6f))

        val primaryW = primaryValPaint.measureText(primaryStr)
        val primaryLineH = primaryValPaint.descent() - primaryValPaint.ascent()
        val detailLineH = detailPaint.descent() - detailPaint.ascent()
        val lineGapPx = dp((hDp * 0.032f).coerceIn(1.5f, 6.0f) * scale.coerceAtLeast(0.5f))

        val widthsFit = primaryW <= contentWidth &&
            secondaryTokens.all { detailPaint.measureText(it) <= contentWidth }

        if (widthsFit) {
            // Option 1: Hero primary value on line 1, all secondary metrics wrapped below
            val wrappedBelow = wrapTokensToLines(secondaryTokens, detailPaint, contentWidth)
            val totalBelowH = primaryLineH + if (wrappedBelow.isNotEmpty()) {
                wrappedBelow.size * (detailLineH + lineGapPx)
            } else 0f

            if (totalBelowH <= availValuesH + 0.5f) {
                chosenPlan = FittedCardPlan(
                    nameSizePx = nameSizePx,
                    pinSizePx = pinSizePx,
                    primarySizePx = primarySizePx,
                    detailSizePx = detailSizePx,
                    titleGapPx = titleGapPx,
                    inlineTokens = emptyList(),
                    extraLines = wrappedBelow,
                    lineGapPx = lineGapPx
                )
                break
            }

            // Option 2: Pack leading secondary metrics inline next to primary, wrap remaining below
            val inlineAvailW = (contentWidth - primaryW - dp(3.5f)).coerceAtLeast(0f)
            val inlineToks = mutableListOf<String>()
            val remToks = mutableListOf<String>()
            var curInline = ""
            for (tok in secondaryTokens) {
                if (remToks.isEmpty()) {
                    val cand = if (curInline.isEmpty()) "· $tok" else "$curInline · $tok"
                    if (inlineAvailW > dp(8f) && detailPaint.measureText(cand) <= inlineAvailW) {
                        curInline = cand
                        inlineToks.add(tok)
                        continue
                    }
                }
                remToks.add(tok)
            }

            val wrappedRem = wrapTokensToLines(remToks, detailPaint, contentWidth)
            val totalInlineH = primaryLineH + if (wrappedRem.isNotEmpty()) {
                wrappedRem.size * (detailLineH + lineGapPx)
            } else 0f

            if (totalInlineH <= availValuesH + 0.5f) {
                chosenPlan = FittedCardPlan(
                    nameSizePx = nameSizePx,
                    pinSizePx = pinSizePx,
                    primarySizePx = primarySizePx,
                    detailSizePx = detailSizePx,
                    titleGapPx = titleGapPx,
                    inlineTokens = inlineToks,
                    extraLines = wrappedRem,
                    lineGapPx = lineGapPx
                )
                break
            }
        }

        scale *= 0.91f
    }

    // Fallback at smallest metric scale if widget is extremely tiny (still uniform name & ZERO "..." on values)
    val plan = chosenPlan ?: run {
        val minScale = 0.28f
        val primarySizePx = dp((basePrimaryDp * minScale).coerceAtLeast(4.6f))
        val detailSizePx = dp((baseDetailDp * minScale).coerceAtLeast(4.1f))
        primaryValPaint.textSize = primarySizePx
        detailPaint.textSize = detailSizePx
        val inlineAvailW = (contentWidth - primaryValPaint.measureText(primaryStr) - dp(3f)).coerceAtLeast(0f)
        val inlineToks = mutableListOf<String>()
        val remToks = mutableListOf<String>()
        var curInline = ""
        for (tok in secondaryTokens) {
            if (remToks.isEmpty()) {
                val cand = if (curInline.isEmpty()) "· $tok" else "$curInline · $tok"
                if (detailPaint.measureText(cand) <= inlineAvailW) {
                    curInline = cand
                    inlineToks.add(tok)
                    continue
                }
            }
            remToks.add(tok)
        }
        FittedCardPlan(
            nameSizePx = nameSizePx,
            pinSizePx = pinSizePx,
            primarySizePx = primarySizePx,
            detailSizePx = detailSizePx,
            titleGapPx = dp(1.2f),
            inlineTokens = inlineToks,
            extraLines = wrapTokensToLines(remToks, detailPaint, contentWidth),
            lineGapPx = dp(1f)
        )
    }

    // Render using the fitted plan, vertically centering the cohesive (Title + Values) group
    // so tall/huge cards have balanced proportions with no empty void between title and values.
    namePaint.textSize = plan.nameSizePx
    pinPaint.textSize = plan.pinSizePx
    primaryValPaint.textSize = plan.primarySizePx
    detailPaint.textSize = plan.detailSizePx

    val primaryLineH = primaryValPaint.descent() - primaryValPaint.ascent()
    val detailLineH = detailPaint.descent() - detailPaint.ascent()
    val totalValuesH = primaryLineH + plan.extraLines.size * (detailLineH + plan.lineGapPx)
    val totalStackH = nameLineH + plan.titleGapPx + totalValuesH
    val stackTopY = rect.top + dp(padVertDp) + ((availContentH - totalStackH) / 2f).coerceAtLeast(0f)

    val titleBaseline = stackTopY - namePaint.ascent()
    if (badgeText.isNotEmpty()) {
        canvas.drawText(badgeText, contentRight, titleBaseline, pinPaint)
    }
    canvas.drawText(displayStationName, contentLeft, titleBaseline, namePaint)

    val startY = stackTopY + nameLineH + plan.titleGapPx
    val primaryBaseline = startY - primaryValPaint.ascent()
    canvas.drawText(primaryStr, contentLeft, primaryBaseline, primaryValPaint)
    if (plan.inlineTokens.isNotEmpty()) {
        val inlineStr = "· " + plan.inlineTokens.joinToString(" · ")
        canvas.drawText(
            inlineStr,
            contentLeft + primaryValPaint.measureText(primaryStr) + dp(3.5f),
            primaryBaseline,
            detailPaint
        )
    }

    var cursorTop = startY + primaryLineH + plan.lineGapPx
    plan.extraLines.forEach { lineText ->
        val lineBaseline = cursorTop - detailPaint.ascent()
        canvas.drawText(lineText, contentLeft, lineBaseline, detailPaint)
        cursorTop += detailLineH + plan.lineGapPx
    }
}

private fun renderSingleStationCardBitmap(
    context: Context,
    station: Sensor,
    widthDp: Float,
    heightDp: Float,
    palette: GraphicPalette,
    metrics: Set<WidgetMetric>,
    textScale: Float = 1.0f,
    trend: Int? = null
): Bitmap {
    val maxCardPixels = 100_000f
    val baseDensity = context.resources.displayMetrics.density.coerceIn(1.5f, 2.2f)
    val pixelLimitScale = sqrt(maxCardPixels / (widthDp * heightDp).coerceAtLeast(1f))
    val scale = min(baseDensity, pixelLimitScale).coerceAtLeast(1f)
    val wPx = (widthDp * scale).toInt().coerceAtLeast(80)
    val hPx = (heightDp * scale).toInt().coerceAtLeast(36)
    val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val dp: (Float) -> Float = { v -> v * scale }
    val inset = dp(1f)
    drawStationCard(
        canvas = canvas,
        rect = RectF(inset, inset, wPx - inset, hPx - inset),
        station = station,
        palette = palette,
        metrics = metrics,
        dp = dp,
        textScale = textScale,
        trend = trend
    )
    return bmp
}

private fun measureRequiredAverageBannerHeightDp(
    avgStations: List<Sensor>,
    widthDp: Float,
    metrics: Set<WidgetMetric>,
    textScale: Float = 1.0f
): Float {
    val orderedMetrics = WidgetMetric.entries.filter { it in metrics }
        .ifEmpty { listOf(WidgetMetric.TEMPERATURE) }
    val primaryMetric = orderedMetrics.firstOrNull { it != WidgetMetric.DISTANCE } ?: orderedMetrics.first()
    val secondaryMetrics = orderedMetrics.filter { it != primaryMetric }

    fun avgFor(metric: WidgetMetric): Double? =
        avgStations.mapNotNull { extractMetricValue(it, metric) }.takeIf { it.isNotEmpty() }?.average()

    val subTokens = secondaryMetrics
        .filter { it != WidgetMetric.DISTANCE || secondaryMetrics.size == 1 }
        .mapNotNull { m -> formatMetricValue(m, avgFor(m), compact = false) }

    val detailPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10.0f * textScale }
    val textAreaW = (widthDp - 66f).coerceAtLeast(90f)
    val lines = wrapTokensToLines(subTokens, detailPaint, textAreaW)
    val detailLineH = detailPaint.descent() - detailPaint.ascent() + 3f * textScale
    val contentH = (14f + 22f) * textScale + lines.size * detailLineH
    return (contentH + 18f).coerceAtLeast(58f)
}

private fun renderAverageBannerBitmap(
    context: Context,
    avgStations: List<Sensor>,
    widthDp: Float,
    heightDp: Float,
    palette: GraphicPalette,
    metrics: Set<WidgetMetric>,
    textScale: Float = 1.0f,
    averageTrend: Int? = null
): Bitmap {
    val maxPixels = 120_000f
    val baseDensity = context.resources.displayMetrics.density.coerceIn(1.5f, 2.2f)
    val pixelLimitScale = sqrt(maxPixels / (widthDp * heightDp).coerceAtLeast(1f))
    val scale = min(baseDensity, pixelLimitScale).coerceAtLeast(1f)
    val wPx = (widthDp * scale).toInt().coerceAtLeast(120)
    val hPx = (heightDp * scale).toInt().coerceAtLeast(48)
    val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val dp: (Float) -> Float = { v -> v * scale }

    val inset = dp(1f)
    val rect = RectF(inset, inset, wPx - inset, hPx - inset)
    val avgTemp = avgStations.mapNotNull { it.temperature }.takeIf { it.isNotEmpty() }?.average()
    val accentColor = temperatureColor(avgTemp)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.cardFill
        style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(accentColor, if (palette.isDark) 130 else 115)
        style = Paint.Style.STROKE
        strokeWidth = dp(1.2f)
    }
    val bannerR = dp(14f).coerceAtMost(rect.height() * 0.34f)
    canvas.drawRoundRect(rect, bannerR, bannerR, bgPaint)
    canvas.drawRoundRect(rect, bannerR, bannerR, borderPaint)

    // Left circular average badge
    val badgeR = dp(18f).coerceAtMost((rect.height() - dp(12f)) / 2f)
    val badgeCx = rect.left + dp(12f) + badgeR
    val badgeCy = rect.centerY()

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        alpha = if (palette.isDark) 48 else 36
        style = Paint.Style.FILL
    }
    val badgeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.hubFill
        style = Paint.Style.FILL
    }
    val badgeRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.STROKE
        strokeWidth = dp(2.8f)
    }
    canvas.drawCircle(badgeCx, badgeCy, badgeR + dp(3f), haloPaint)
    canvas.drawCircle(badgeCx, badgeCy, badgeR, badgeFill)
    canvas.drawCircle(badgeCx, badgeCy, badgeR, badgeRing)

    val badgeSymbolPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textPrimary
        textSize = dp(13f)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    val symOffset = (badgeSymbolPaint.descent() + badgeSymbolPaint.ascent()) / 2f
    canvas.drawText("Ø", badgeCx, badgeCy - symOffset, badgeSymbolPaint)

    // Right text block: "Ø Mittelwert (N Stationen)", big primary average, ALL secondary averages wrapped
    val orderedMetrics = WidgetMetric.entries.filter { it in metrics }
        .ifEmpty { listOf(WidgetMetric.TEMPERATURE) }
    val primaryMetric = orderedMetrics.firstOrNull { it != WidgetMetric.DISTANCE } ?: orderedMetrics.first()
    val secondaryMetrics = orderedMetrics.filter { it != primaryMetric }

    fun avgFor(metric: WidgetMetric): Double? =
        avgStations.mapNotNull { extractMetricValue(it, metric) }.takeIf { it.isNotEmpty() }?.average()

    val primaryStr = formatMetricValue(primaryMetric, avgFor(primaryMetric), compact = false) ?: "–"
    val subTokens = secondaryMetrics
        .filter { it != WidgetMetric.DISTANCE || secondaryMetrics.size == 1 }
        .mapNotNull { m -> formatMetricValue(m, avgFor(m), compact = false) }

    val textLeft = badgeCx + badgeR + dp(12f)
    val textMaxW = (rect.right - dp(10f) - textLeft).coerceAtLeast(dp(60f))

    val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textSecondary
        textSize = dp(9.5f * textScale)
        typeface = Typeface.DEFAULT_BOLD
    }
    val primaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (primaryMetric == WidgetMetric.TEMPERATURE) accentColor else palette.textPrimary
        textSize = dp(16f * textScale)
        typeface = Typeface.DEFAULT_BOLD
    }
    val detailPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textSecondary
        textSize = dp(10.0f * textScale)
    }

    val lines = wrapTokensToLines(subTokens, detailPaint, textMaxW)
    val headerH = headerPaint.descent() - headerPaint.ascent()
    val primaryH = primaryPaint.descent() - primaryPaint.ascent()
    val detailH = detailPaint.descent() - detailPaint.ascent()
    val lineGap = dp(2.5f)
    val totalH = headerH + dp(1.5f) + primaryH + lines.size * (detailH + lineGap)
    var y = rect.centerY() - totalH / 2f

    val stationWord = if (avgStations.size == 1) "Station" else "Stationen"
    val bannerTrendSuffix = if (primaryMetric == WidgetMetric.TEMPERATURE && averageTrend != null) {
        " ${trendArrow(averageTrend)}"
    } else ""
    canvas.drawText("Ø Mittelwert (${avgStations.size} $stationWord)", textLeft, y - headerPaint.ascent(), headerPaint)
    y += headerH + dp(1.5f)

    canvas.drawText("$primaryStr$bannerTrendSuffix", textLeft, y - primaryPaint.ascent(), primaryPaint)
    y += primaryH + lineGap

    lines.forEach { line ->
        canvas.drawText(line, textLeft, y - detailPaint.ascent(), detailPaint)
        y += detailH + lineGap
    }

    return bmp
}

private fun computeAverageGraphicLayout(
    widgetSize: DpSize,
    totalCount: Int
): AverageGraphicLayout {
    val n = totalCount.coerceIn(1, 8)
    val availWdp = (widgetSize.width.value - 20f).coerceAtLeast(180f)
    val availHdp = (widgetSize.height.value - 56f).coerceAtLeast(88f)
    val pad = 3f
    val isTall = (availHdp / availWdp) >= 0.62f

    val hubCxDp: Float
    val hubCyDp: Float
    val hubRDp: Float
    val cardRectsDp = mutableListOf<RectF>()

    // Use top/bottom uniform-width grid for tall widgets with 1..4 stations (or very narrow widgets),
    // and left/right uniform-width columns around the center hub for wide widgets or 5..8 stations.
    val useTopBottomLayout = isTall && (n <= 4 || availWdp < 210f)

    if (useTopBottomLayout) {
        val colW = ((availWdp - pad * 3f) / 2f).coerceAtLeast(78f)
        when (n) {
            1 -> {
                val cardW = (availWdp * 0.72f).coerceAtLeast(colW)
                val cardH = (availHdp * 0.38f).coerceIn(42f, 210f)
                val topRect = RectF(availWdp / 2f - cardW / 2f, pad, availWdp / 2f + cardW / 2f, pad + cardH)
                cardRectsDp.add(topRect)
                val remH = (availHdp - topRect.bottom - pad).coerceAtLeast(52f)
                hubCxDp = availWdp / 2f
                hubCyDp = topRect.bottom + remH / 2f
                hubRDp = min(remH * 0.42f, availWdp * 0.28f).coerceIn(26f, 115f)
            }

            2 -> {
                val cardH = (availHdp * 0.31f).coerceIn(38f, 190f)
                val topRect = RectF(availWdp / 2f - colW / 2f, pad, availWdp / 2f + colW / 2f, pad + cardH)
                val botRect = RectF(availWdp / 2f - colW / 2f, availHdp - pad - cardH, availWdp / 2f + colW / 2f, availHdp - pad)
                cardRectsDp.add(topRect)
                cardRectsDp.add(botRect)
                val gap = (botRect.top - topRect.bottom).coerceAtLeast(24f)
                hubCxDp = availWdp / 2f
                hubCyDp = (topRect.bottom + botRect.top) / 2f
                hubRDp = min(gap * 0.42f, availWdp * 0.26f).coerceIn(24f, 108f)
            }

            3 -> {
                val cardH = (availHdp * 0.31f).coerceIn(38f, 190f)
                val topRect = RectF(availWdp / 2f - colW / 2f, pad, availWdp / 2f + colW / 2f, pad + cardH)
                val botLeft = RectF(pad, availHdp - pad - cardH, pad + colW, availHdp - pad)
                val botRight = RectF(availWdp - pad - colW, availHdp - pad - cardH, availWdp - pad, availHdp - pad)
                cardRectsDp.add(topRect)
                cardRectsDp.add(botLeft)
                cardRectsDp.add(botRight)
                val gap = (botLeft.top - topRect.bottom).coerceAtLeast(24f)
                hubCxDp = availWdp / 2f
                hubCyDp = (topRect.bottom + botLeft.top) / 2f
                hubRDp = min(gap * 0.42f, availWdp * 0.26f).coerceIn(24f, 108f)
            }

            4 -> {
                val cardH = (availHdp * 0.31f).coerceIn(38f, 190f)
                val topLeft = RectF(pad, pad, pad + colW, pad + cardH)
                val topRight = RectF(availWdp - pad - colW, pad, availWdp - pad, pad + cardH)
                val botLeft = RectF(pad, availHdp - pad - cardH, pad + colW, availHdp - pad)
                val botRight = RectF(availWdp - pad - colW, availHdp - pad - cardH, availWdp - pad, availHdp - pad)
                cardRectsDp.add(topLeft)
                cardRectsDp.add(topRight)
                cardRectsDp.add(botLeft)
                cardRectsDp.add(botRight)
                val gap = (botLeft.top - topLeft.bottom).coerceAtLeast(24f)
                hubCxDp = availWdp / 2f
                hubCyDp = (topLeft.bottom + botLeft.top) / 2f
                hubRDp = min(gap * 0.42f, availWdp * 0.26f).coerceIn(24f, 108f)
            }

            else -> {
                val topCount = (n + 1) / 2
                val botCount = n - topCount
                val topRows = (topCount + 1) / 2
                val botRows = (botCount + 1) / 2
                val totalRows = topRows + botRows
                val vGap = 5f
                val minHubZone = (availHdp * 0.26f).coerceIn(54f, 165f)
                val cardH = ((availHdp - minHubZone - pad * 2f - vGap * (totalRows - 1)) / totalRows)
                    .coerceIn(28f, 150f)

                fun addGridRow(yTop: Float, countInRow: Int) {
                    if (countInRow == 1) {
                        val left = availWdp / 2f - colW / 2f
                        cardRectsDp.add(RectF(left, yTop, left + colW, yTop + cardH))
                    } else {
                        cardRectsDp.add(RectF(pad, yTop, pad + colW, yTop + cardH))
                        cardRectsDp.add(RectF(availWdp - pad - colW, yTop, availWdp - pad, yTop + cardH))
                    }
                }

                var remainingTop = topCount
                for (r in 0 until topRows) {
                    val inRow = min(2, remainingTop)
                    addGridRow(pad + r * (cardH + vGap), inRow)
                    remainingTop -= inRow
                }
                val topBlockBottom = pad + topRows * cardH + (topRows - 1).coerceAtLeast(0) * vGap

                val botBlockHeight = botRows * cardH + (botRows - 1).coerceAtLeast(0) * vGap
                val botBlockTop = availHdp - pad - botBlockHeight
                var remainingBot = botCount
                for (r in 0 until botRows) {
                    val inRow = min(2, remainingBot)
                    addGridRow(botBlockTop + r * (cardH + vGap), inRow)
                    remainingBot -= inRow
                }

                val gap = (botBlockTop - topBlockBottom).coerceAtLeast(24f)
                hubCxDp = availWdp / 2f
                hubCyDp = (topBlockBottom + botBlockTop) / 2f
                hubRDp = min(gap * 0.42f, availWdp * 0.24f).coerceIn(22f, 88f)
            }
        }
    } else {
        if (n == 1) {
            hubRDp = min(availHdp * 0.42f, availWdp * 0.19f).coerceIn(26f, 105f)
            hubCxDp = pad + hubRDp + 12f
            hubCyDp = availHdp * 0.50f
            val cardH = (availHdp * 0.72f).coerceIn(44f, 210f)
            val cardLeft = hubCxDp + hubRDp + 14f
            cardRectsDp.add(RectF(cardLeft, hubCyDp - cardH / 2f, availWdp - pad, hubCyDp + cardH / 2f))
        } else {
            hubCxDp = availWdp * 0.50f
            hubCyDp = availHdp * 0.50f
            hubRDp = min(availHdp * 0.37f, availWdp * 0.165f).coerceIn(24f, 98f)

            val sideGap = 7f
            val leftCount = (n + 1) / 2
            val rightCount = n - leftCount
            val maxColCount = max(leftCount, rightCount)
            val cardW = (hubCxDp - hubRDp - sideGap - pad).coerceAtLeast(70f)

            val vGap = if (maxColCount >= 3) 5f else 6f
            val cardH = ((availHdp - pad * 2f - vGap * (maxColCount - 1)) / maxColCount)
                .coerceIn(26f, 195f)

            fun addColumn(count: Int, leftX: Float) {
                val totalH = cardH * count + vGap * (count - 1).coerceAtLeast(0)
                val startY = (availHdp - totalH) / 2f
                for (i in 0 until count) {
                    val top = startY + i * (cardH + vGap)
                    cardRectsDp.add(RectF(leftX, top, leftX + cardW, top + cardH))
                }
            }

            addColumn(leftCount, pad)
            addColumn(rightCount, hubCxDp + hubRDp + sideGap)
        }
    }

    return AverageGraphicLayout(
        availWdp = availWdp,
        availHdp = availHdp,
        hubCxDp = hubCxDp,
        hubCyDp = hubCyDp,
        hubRDp = hubRDp,
        cardRectsDp = cardRectsDp
    )
}

private fun renderAverageGraphicBitmap(
    context: Context,
    slots: List<WidgetStationSlot>,
    layout: AverageGraphicLayout,
    palette: GraphicPalette,
    metrics: Set<WidgetMetric>,
    textScale: Float = 1.0f,
    stationTrends: Map<String, Int> = emptyMap(),
    averageTrend: Int? = null
): Bitmap {
    val maxPixels = 550_000f
    val baseDensity = context.resources.displayMetrics.density.coerceIn(1.5f, 2.5f)
    val pixelLimitScale = sqrt(maxPixels / (layout.availWdp * layout.availHdp))
    val scale = min(baseDensity, pixelLimitScale).coerceAtLeast(1f)

    val widthPx = (layout.availWdp * scale).toInt().coerceAtLeast(180)
    val heightPx = (layout.availHdp * scale).toInt().coerceAtLeast(88)
    val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val dp: (Float) -> Float = { v -> v * scale }
    val spokeColor = withAlpha(palette.textSecondary, if (palette.isDark) 115 else 95)

    val avgStations = slots.filter { it.includedInAverage }.map { it.station }
    val avgTemp = avgStations.mapNotNull { it.temperature }.takeIf { it.isNotEmpty() }?.average()
    val hubAccentColor = temperatureColor(avgTemp)

    val hubCx = dp(layout.hubCxDp)
    val hubCy = dp(layout.hubCyDp)
    val hubR = dp(layout.hubRDp)

    // Pre-solve central average hub typography FIRST so station cards are guaranteed to stay
    // visually subordinate (strictly smaller than the central average primary value).
    val orderedMetrics = WidgetMetric.entries.filter { it in metrics }
        .ifEmpty { listOf(WidgetMetric.TEMPERATURE) }
    val primaryMetric = orderedMetrics.firstOrNull { it != WidgetMetric.DISTANCE } ?: orderedMetrics.first()
    val secondaryMetrics = orderedMetrics.filter { it != primaryMetric }

    fun avgFor(metric: WidgetMetric): Double? =
        avgStations.mapNotNull { extractMetricValue(it, metric) }.takeIf { it.isNotEmpty() }?.average()

    val primaryHubStr = formatMetricValue(primaryMetric, avgFor(primaryMetric), compact = true) ?: "–"
    val hubTitleStr = if (primaryMetric == WidgetMetric.TEMPERATURE && averageTrend != null) {
        "Ø Mittel ${trendArrow(averageTrend)}"
    } else {
        "Ø Mittel"
    }
    val subTokens = secondaryMetrics
        .filter { it != WidgetMetric.DISTANCE || secondaryMetrics.size == 1 }
        .mapNotNull { m -> formatMetricValue(m, avgFor(m), compact = true) }

    val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textSecondary
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    val avgPrimaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textPrimary
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    val avgSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.textSecondary
        textAlign = Paint.Align.CENTER
    }

    val baseRatio = if (primaryMetric == WidgetMetric.TEMPERATURE) 0.45f else 0.33f
    val maxLabelDp = (15.5f * textScale).coerceAtLeast(8.0f)
    val maxHubPrimaryDp = (32.0f * textScale).coerceAtLeast(13.0f)
    val maxHubSubDp = (14.5f * textScale).coerceAtLeast(7.5f)
    var hubLayout: HubCircleLayout? = null
    var hubScale = 1.0f
    var hubAttempt = 0
    while (hubAttempt++ < 22) {
        labelPaint.textSize = (hubR * 0.20f * textScale * hubScale).coerceIn(dp(4.2f), dp(maxLabelDp))
        avgPrimaryPaint.textSize = (hubR * baseRatio * textScale * hubScale).coerceIn(dp(5.5f), dp(maxHubPrimaryDp))
        avgSubPaint.textSize = (hubR * 0.18f * textScale * hubScale).coerceIn(dp(4.0f), dp(maxHubSubDp))

        val attempt = layoutHubLinesInsideCircle(
            hubR = hubR,
            innerInset = dp(5f),
            primaryStr = primaryHubStr,
            subTokens = subTokens,
            labelPaint = labelPaint,
            primaryPaint = avgPrimaryPaint,
            subPaint = avgSubPaint
        )
        if (attempt != null) {
            hubLayout = attempt
            break
        }
        hubScale *= 0.90f
    }

    val resolvedHubPrimaryDp = if (hubLayout != null) {
        avgPrimaryPaint.textSize / dp(1f)
    } else {
        6.0f
    }
    val cardMaxPrimaryDp = (resolvedHubPrimaryDp * 0.78f).coerceAtLeast(6.5f)
    val cardMaxNameDp = (resolvedHubPrimaryDp * 0.62f).coerceAtLeast(6.2f)

    // 1. Connecting spokes ONLY for stations included in the average (NOT extra pinned stations),
    // clipped outside the average hub and all station cards so lines never show through semi-transparent surfaces
    val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = spokeColor
        strokeWidth = dp(1.5f)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    val clipOutPath = Path().apply {
        addCircle(hubCx, hubCy, hubR, Path.Direction.CW)
        layout.cardRectsDp.forEach { rDp ->
            val rPx = RectF(dp(rDp.left), dp(rDp.top), dp(rDp.right), dp(rDp.bottom))
            val cardCornerR = dp(14f).coerceAtMost(min(rPx.width(), rPx.height()) * 0.34f)
            addRoundRect(
                rPx,
                cardCornerR,
                cardCornerR,
                Path.Direction.CW
            )
        }
    }
    canvas.save()
    canvas.clipOutPath(clipOutPath)
    slots.forEachIndexed { idx, slot ->
        if (!slot.includedInAverage) return@forEachIndexed
        val rDp = layout.cardRectsDp.getOrNull(idx) ?: return@forEachIndexed
        canvas.drawLine(hubCx, hubCy, dp(rDp.centerX()), dp(rDp.centerY()), spokePaint)
    }
    canvas.restore()

    // 2. All station cards (average + extra pinned) rendered in identical scalable format with ZERO "..." on values
    slots.forEachIndexed { idx, slot ->
        val rDp = layout.cardRectsDp.getOrNull(idx) ?: return@forEachIndexed
        val rect = RectF(dp(rDp.left), dp(rDp.top), dp(rDp.right), dp(rDp.bottom))
        drawStationCard(
            canvas = canvas,
            rect = rect,
            station = slot.station,
            palette = palette,
            metrics = metrics,
            dp = dp,
            textScale = textScale,
            maxPrimaryDp = cardMaxPrimaryDp,
            maxNameDp = cardMaxNameDp,
            trend = stationTrends[slot.station.name]
        )
    }

    // 3. Central Average Hub
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = hubAccentColor
        alpha = if (palette.isDark) 42 else 30
        style = Paint.Style.FILL
    }
    val hubFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.hubFill
        style = Paint.Style.FILL
    }
    val hubRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = hubAccentColor
        style = Paint.Style.STROKE
        strokeWidth = dp(3.2f)
    }

    canvas.drawCircle(hubCx, hubCy, hubR + dp(4.5f), haloPaint)
    canvas.drawCircle(hubCx, hubCy, hubR, hubFillPaint)
    canvas.drawCircle(hubCx, hubCy, hubR, hubRingPaint)

    // 4. Accent dots where average spokes meet the hub ring
    val dotFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val dotBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.hubFill
        style = Paint.Style.STROKE
        strokeWidth = dp(1.2f)
    }
    slots.forEachIndexed { idx, slot ->
        if (!slot.includedInAverage) return@forEachIndexed
        val rDp = layout.cardRectsDp.getOrNull(idx) ?: return@forEachIndexed
        val angle = atan2((dp(rDp.centerY()) - hubCy).toDouble(), (dp(rDp.centerX()) - hubCx).toDouble())
        val dotX = hubCx + hubR * cos(angle).toFloat()
        val dotY = hubCy + hubR * sin(angle).toFloat()
        dotFillPaint.color = temperatureColor(slot.station.temperature)
        canvas.drawCircle(dotX, dotY, dp(3f), dotFillPaint)
        canvas.drawCircle(dotX, dotY, dp(3f), dotBorderPaint)
    }

    // 5. Render the pre-solved shrink-to-fit text inside the hub circle
    val finalHub = hubLayout
    if (finalHub != null) {
        canvas.drawText(hubTitleStr, hubCx, hubCy + finalHub.labelY, labelPaint)
        canvas.drawText(primaryHubStr, hubCx, hubCy + finalHub.primaryY, avgPrimaryPaint)
        finalHub.subLines.forEach { (text, yOff) ->
            canvas.drawText(text, hubCx, hubCy + yOff, avgSubPaint)
        }
    } else {
        // Ultra-tiny circle fallback (still renders all values shrunk without "...")
        labelPaint.textSize = dp(4.2f)
        avgPrimaryPaint.textSize = dp(6.0f)
        avgSubPaint.textSize = dp(4.0f)
        canvas.drawText(hubTitleStr, hubCx, hubCy - hubR * 0.45f, labelPaint)
        canvas.drawText(primaryHubStr, hubCx, hubCy - hubR * 0.05f, avgPrimaryPaint)
        val lines = wrapTokensToLines(subTokens, avgSubPaint, hubR * 1.45f)
        val step = avgSubPaint.descent() - avgSubPaint.ascent() + dp(1f)
        lines.forEachIndexed { idx, line ->
            canvas.drawText(line, hubCx, hubCy + hubR * 0.28f + idx * step, avgSubPaint)
        }
    }

    return bmp
}

/**
 * Renders a live, faithful preview bitmap of the widget body for use inside SettingsScreen.
 */
internal fun renderWidgetLivePreviewBitmap(
    context: Context,
    displayState: WidgetDisplayState,
    widthDp: Float,
    heightDp: Float,
    surfaceColor: Int,
    surfaceVariantColor: Int,
    outlineColor: Int,
    onSurfaceColor: Int,
    onSurfaceVariantColor: Int,
    isDark: Boolean
): Bitmap {
    val cardAlpha = if (displayState.bgOpacity < 0.99f) {
        (185 + (70 * displayState.bgOpacity).toInt()).coerceIn(185, 255)
    } else {
        255
    }
    val palette = GraphicPalette(
        cardFill = withAlpha(surfaceVariantColor, cardAlpha),
        cardStroke = withAlpha(outlineColor, if (isDark) 46 else 42),
        hubFill = withAlpha(surfaceColor, cardAlpha),
        textPrimary = onSurfaceColor,
        textSecondary = onSurfaceVariantColor,
        isDark = isDark
    )
    // Add exact outer widget horizontal (20dp) and vertical+footer (56dp) insets so
    // computeAverageGraphicLayout resolves availWdp == widthDp and availHdp == heightDp with zero distortion.
    val previewSize = DpSize((widthDp + 20f).dp, (heightDp + 56f).dp)
    if (displayState.showAverage && displayState.nearestStations.isNotEmpty()) {
        val allSlots = displayState.nearestStations.map { WidgetStationSlot(it, true) } +
            displayState.extraPinned.map { WidgetStationSlot(it, false) }
        val slots = allSlots.take(8)
        val layout = computeAverageGraphicLayout(previewSize, slots.size)
        val isScrollMode = displayState.overflowMode == WidgetOverflowMode.SCROLL
        val needsScrollable = if (isScrollMode) {
            val sampleRect = layout.cardRectsDp.firstOrNull()
            val cardsFit = sampleRect != null && slots.all { slot ->
                measureRequiredCardHeightDp(
                    station = slot.station,
                    widthDp = sampleRect.width(),
                    metrics = displayState.metrics,
                    textScale = displayState.textScale
                ) <= sampleRect.height() + 1f
            }
            val hubFits = doesHubFitAtReadableSize(
                avgStations = displayState.nearestStations,
                hubRDp = layout.hubRDp,
                metrics = displayState.metrics,
                textScale = displayState.textScale
            )
            allSlots.size > 8 || !cardsFit || !hubFits
        } else {
            false
        }
        if (!needsScrollable) {
            return renderAverageGraphicBitmap(
                context = context,
                slots = slots,
                layout = layout,
                palette = palette,
                metrics = displayState.metrics,
                textScale = displayState.textScale,
                stationTrends = displayState.stationTrends,
                averageTrend = displayState.averageTrend
            )
        } else {
            // Faithfully preview the scrollable Banner + Cards layout inside the preview viewport
            val density = context.resources.displayMetrics.density.coerceIn(1.5f, 2.2f)
            val wPx = (widthDp * density).toInt().coerceAtLeast(180)
            val hPx = (heightDp * density).toInt().coerceAtLeast(90)
            val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val dp: (Float) -> Float = { v -> v * density }
            val gapDp = 6f
            val bannerH = measureRequiredAverageBannerHeightDp(
                avgStations = displayState.nearestStations,
                widthDp = widthDp,
                metrics = displayState.metrics,
                textScale = displayState.textScale
            )
            val bannerBmp = renderAverageBannerBitmap(
                context = context,
                avgStations = displayState.nearestStations,
                widthDp = widthDp,
                heightDp = bannerH,
                palette = palette,
                metrics = displayState.metrics,
                textScale = displayState.textScale,
                averageTrend = displayState.averageTrend
            )
            canvas.drawBitmap(bannerBmp, null, RectF(0f, 0f, wPx.toFloat(), dp(bannerH)), null)
            var cursorTop = bannerH + gapDp
            val allCards = displayState.nearestStations + displayState.extraPinned
            val cardH = allCards.maxOfOrNull {
                measureRequiredCardHeightDp(it, widthDp, displayState.metrics, displayState.textScale)
            } ?: 56f
            for (station in allCards) {
                if (cursorTop >= heightDp) break
                drawStationCard(
                    canvas = canvas,
                    rect = RectF(0f, dp(cursorTop), wPx.toFloat(), dp(cursorTop + cardH)),
                    station = station,
                    palette = palette,
                    metrics = displayState.metrics,
                    dp = dp,
                    textScale = displayState.textScale,
                    trend = displayState.stationTrends[station.name]
                )
                cursorTop += cardH + gapDp
            }
            return bmp
        }
    } else {
        val density = context.resources.displayMetrics.density.coerceIn(1.5f, 2.2f)
        val wPx = (widthDp * density).toInt().coerceAtLeast(180)
        val hPx = (heightDp * density).toInt().coerceAtLeast(90)
        val bmp = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val dp: (Float) -> Float = { v -> v * density }
        val allCards = (displayState.nearestStations + displayState.extraPinned).take(6)
        if (allCards.isEmpty()) return bmp
        val useTwoCols = allCards.size >= 4 && widthDp >= 220f
        val rows = if (useTwoCols) allCards.chunked(2) else allCards.map { listOf(it) }
        val gapDp = 6f
        val cardW = if (useTwoCols) (widthDp - gapDp) / 2f else widthDp
        val rowH = if (displayState.overflowMode == WidgetOverflowMode.SCROLL) {
            allCards.maxOfOrNull {
                measureRequiredCardHeightDp(it, cardW, displayState.metrics, displayState.textScale)
            }?.coerceAtLeast(48f) ?: 56f
        } else {
            ((heightDp - (rows.size - 1).coerceAtLeast(0) * gapDp) / rows.size.coerceAtLeast(1))
                .coerceIn(32f, 160f)
        }
        rows.forEachIndexed { rIdx, rowStations ->
            val topDp = rIdx * (rowH + gapDp)
            if (topDp >= heightDp) return@forEachIndexed
            rowStations.forEachIndexed { cIdx, station ->
                val leftDp = cIdx * (cardW + gapDp)
                drawStationCard(
                    canvas = canvas,
                    rect = RectF(dp(leftDp), dp(topDp), dp(leftDp + cardW), dp(topDp + rowH)),
                    station = station,
                    palette = palette,
                    metrics = displayState.metrics,
                    dp = dp,
                    textScale = displayState.textScale,
                    trend = displayState.stationTrends[station.name]
                )
            }
        }
        return bmp
    }
}

class ToggleLocationCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val appWidgetId = runCatching {
            GlanceAppWidgetManager(context).getAppWidgetId(glanceId)
        }.getOrNull()
        val newUseFallback = !KlimaStore.widgetUseFallback(context, appWidgetId)
        KlimaStore.setWidgetUseFallback(context, appWidgetId, newUseFallback)
        if (appWidgetId == null) {
            KlimaStore.setUseFallback(context, newUseFallback)
        }

        if (!newUseFallback && KlimaStore.gpsLocation(context) == null) {
            LocationHelper.getBestLocation(context, timeoutMs = 1500L)
        }

        SensorWidget.syncAndUpdateSingle(context, glanceId, newUseFallback)

        if (!KlimaStore.hasAllStations(context)) {
            UpdateWorker.refreshNow(context)
        }
    }
}

class RefreshCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        UpdateWorker.refreshNow(context)
    }
}

class SensorWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = SensorWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        UpdateWorker.schedule(context)
        UpdateWorker.refreshNow(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        UpdateWorker.refreshNow(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { KlimaStore.clearWidgetInstanceConfig(context, it) }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        UpdateWorker.cancel(context)
    }
}
