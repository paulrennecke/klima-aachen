package de.paulrennecke.klimaaachen

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Point
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

// --- Open Data Stadt Aachen WMS Tile Sources ---

internal fun createStadtplanAachenTileSource(): OnlineTileSourceBase = object : OnlineTileSourceBase(
    "StadtplanAachenWms",
    11,
    19,
    256,
    ".png",
    arrayOf("https://geoserver.aachen.de/opendata/stadtplan/wms")
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        val worldExtent = 20037508.342789244
        val span = (2.0 * worldExtent) / (1L shl z).toDouble()
        val minX = -worldExtent + x * span
        val maxX = minX + span
        val maxY = worldExtent - y * span
        val minY = maxY - span
        return String.format(
            Locale.US,
            "%s?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap&LAYERS=Stadtplan_Aachen&STYLES=&SRS=EPSG:3857&BBOX=%.6f,%.6f,%.6f,%.6f&WIDTH=256&HEIGHT=256&FORMAT=image/png&TRANSPARENT=FALSE",
            baseUrl, minX, minY, maxX, maxY
        )
    }
}

internal fun createBaumkatasterTileSource(): OnlineTileSourceBase = object : OnlineTileSourceBase(
    "BaumkatasterAachenWms",
    12,
    20,
    256,
    ".png",
    arrayOf("https://geoserver.aachen.de/opendata/baumkataster/wms")
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        val worldExtent = 20037508.342789244
        val span = (2.0 * worldExtent) / (1L shl z).toDouble()
        val minX = -worldExtent + x * span
        val maxX = minX + span
        val maxY = worldExtent - y * span
        val minY = maxY - span
        return String.format(
            Locale.US,
            "%s?SERVICE=WMS&VERSION=1.1.1&REQUEST=GetMap&LAYERS=baumkataster,naturdenkmal_baum&STYLES=&SRS=EPSG:3857&BBOX=%.6f,%.6f,%.6f,%.6f&WIDTH=256&HEIGHT=256&FORMAT=image/png&TRANSPARENT=TRUE",
            baseUrl, minX, minY, maxX, maxY
        )
    }
}

// --- Aachen Stadtbezirke Summary & Map Overlay ---

internal data class DistrictSummary(
    val district: AachenDistrict,
    val stationCount: Int,
    val avgTemp: Double?,
    val activeMetricAvg: Double?
)

internal fun computeDistrictSummaries(
    districts: List<AachenDistrict>,
    stations: List<Sensor>,
    mapMetric: MapMetric? = null
): List<DistrictSummary> {
    if (districts.isEmpty()) return emptyList()
    val nowMs = System.currentTimeMillis()
    val fresh = stations.filter { !it.isStale(nowMs) }.ifEmpty { stations }
    return districts.map { d ->
        val inside = fresh.filter { d.contains(it.lat, it.lon) }
        val avgTemp = inside.mapNotNull { it.temperature }.takeIf { it.isNotEmpty() }?.average()
        val metricAvg = if (mapMetric != null) {
            inside.mapNotNull { mapMetric.extractValue(it) }.takeIf { it.isNotEmpty() }?.average()
        } else avgTemp
        DistrictSummary(
            district = d,
            stationCount = inside.size,
            avgTemp = avgTemp,
            activeMetricAvg = metricAvg
        )
    }
}

internal class DistrictBordersOverlay(private val density: Float) : Overlay() {
    private var summaries: List<DistrictSummary> = emptyList()
    private var activeMetric: MapMetric = MapMetric.TEMPERATURE
    private var darkMode: Boolean = false
    private var visible: Boolean = false

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val labelBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val labelBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
    }
    private val labelTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11f * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val reusablePoint = Point()
    private val reusablePath = Path()
    private val reusableRect = RectF()

    fun update(
        visible: Boolean,
        summaries: List<DistrictSummary>,
        metric: MapMetric,
        darkMode: Boolean
    ) {
        this.visible = visible
        this.summaries = summaries
        this.activeMetric = metric
        this.darkMode = darkMode
    }

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow || !visible || summaries.isEmpty()) return
        val proj = mapView.projection
        val zoom = mapView.zoomLevelDouble

        strokePaint.strokeWidth = (if (zoom >= 13.5) 2.2f else 1.6f) * density
        strokePaint.color = if (darkMode) {
            android.graphics.Color.argb(175, 168, 199, 250)
        } else {
            android.graphics.Color.argb(175, 29, 78, 137)
        }
        fillPaint.color = if (darkMode) {
            android.graphics.Color.argb(18, 168, 199, 250)
        } else {
            android.graphics.Color.argb(14, 29, 78, 137)
        }

        labelBgPaint.color = if (darkMode) {
            android.graphics.Color.argb(205, 22, 28, 36)
        } else {
            android.graphics.Color.argb(215, 255, 255, 255)
        }
        labelBorderPaint.color = strokePaint.color
        labelTextPaint.color = if (darkMode) {
            android.graphics.Color.rgb(232, 240, 254)
        } else {
            android.graphics.Color.rgb(22, 46, 77)
        }

        summaries.forEach { summary ->
            val pts = summary.district.points
            if (pts.size < 3) return@forEach
            reusablePath.reset()
            pts.forEachIndexed { idx, (lat, lon) ->
                proj.toPixels(GeoPoint(lat, lon), reusablePoint)
                if (idx == 0) reusablePath.moveTo(reusablePoint.x.toFloat(), reusablePoint.y.toFloat())
                else reusablePath.lineTo(reusablePoint.x.toFloat(), reusablePoint.y.toFloat())
            }
            reusablePath.close()
            canvas.drawPath(reusablePath, fillPaint)
            canvas.drawPath(reusablePath, strokePaint)
        }

        // Draw district name + live average pill at zoom 10.5..14.8
        if (zoom in 10.5..15.0) {
            val padH = 7f * density
            val padV = 3.5f * density
            val fm = labelTextPaint.fontMetrics
            val textH = fm.descent - fm.ascent
            summaries.forEach { summary ->
                val avg = summary.activeMetricAvg
                val label = if (avg != null) {
                    val vStr = String.format(Locale.GERMANY, "%.${activeMetric.minDecimals}f", avg)
                    "${summary.district.shortName} · $vStr${activeMetric.markerSuffix}"
                } else {
                    summary.district.shortName
                }
                proj.toPixels(GeoPoint(summary.district.centerLat, summary.district.centerLon), reusablePoint)
                val cx = reusablePoint.x.toFloat()
                val cy = reusablePoint.y.toFloat()
                val tw = labelTextPaint.measureText(label)
                val halfW = tw / 2f + padH
                val halfH = textH / 2f + padV
                reusableRect.set(cx - halfW, cy - halfH, cx + halfW, cy + halfH)
                val corner = halfH
                canvas.drawRoundRect(reusableRect, corner, corner, labelBgPaint)
                canvas.drawRoundRect(reusableRect, corner, corner, labelBorderPaint)
                canvas.drawText(label, cx, cy - (fm.ascent + fm.descent) / 2f, labelTextPaint)
            }
        }
    }
}

// --- LANUK NRW (luftqualitaet.nrw.de) Colors, Map Marker & Detail Sheet ---

internal fun lqiColorInt(lqi: Int?): Int = when (lqi) {
    1 -> android.graphics.Color.parseColor("#00897B") // sehr gut
    2 -> android.graphics.Color.parseColor("#2E7D32") // gut
    3 -> android.graphics.Color.parseColor("#F9A825") // mäßig
    4 -> android.graphics.Color.parseColor("#EF6C00") // schlecht
    5 -> android.graphics.Color.parseColor("#C62828") // sehr schlecht
    else -> android.graphics.Color.parseColor("#607D8B")
}

internal fun lqiComposeColor(lqi: Int?): Color = Color(lqiColorInt(lqi))

internal fun lqiDisplayLabel(lqi: Int?, lqiText: String?): String {
    val raw = lqiText?.trim().orEmpty()
    if (raw.isNotEmpty()) return raw.replaceFirstChar { it.uppercaseChar() }
    return when (lqi) {
        1 -> "Sehr gut"
        2 -> "Gut"
        3 -> "Mäßig"
        4 -> "Schlecht"
        5 -> "Sehr schlecht"
        else -> "Luft NRW"
    }
}

/** Shared pixel metrics for the "NRW" rim badge so live circular and passive NRW markers match identically. */
internal object NrwBadgeMetrics {
    val accentColor: Int = android.graphics.Color.parseColor("#5C6BC0")
    const val textSizePx: Float = 15.5f
    const val heightPx: Float = 22f
    const val padHPx: Float = 15f
    const val overlapPx: Float = 6.5f
    const val borderStrokePx: Float = 2.2f
}

private fun formatPassiveStandShort(observedAt: String?, period: String?): String? {
    val months = arrayOf(
        "Jan", "Feb", "Mär", "Apr", "Mai", "Jun",
        "Jul", "Aug", "Sept", "Okt", "Nov", "Dez"
    )
    // Prefer period string like "01.09. – 30.09.2026" or "09/2026" (avoids exclusive 01.10. 00:00 edge)
    if (!period.isNullOrBlank()) {
        val fullDate = Regex("""(\d{2})\.(\d{2})\.(\d{4})""").findAll(period).lastOrNull()
        if (fullDate != null) {
            val m = fullDate.groupValues[2].toIntOrNull()
            val y = fullDate.groupValues[3].takeLast(2)
            if (m != null && m in 1..12) return "${months[m - 1]} $y"
        }
        val slashDate = Regex("""(\d{2})/(\d{4})""").find(period)
        if (slashDate != null) {
            val m = slashDate.groupValues[1].toIntOrNull()
            val y = slashDate.groupValues[2].takeLast(2)
            if (m != null && m in 1..12) return "${months[m - 1]} $y"
        }
    }
    if (!observedAt.isNullOrBlank() && observedAt.length >= 7) {
        val y = observedAt.substring(2, 4)
        val m = observedAt.substring(5, 7).toIntOrNull()
        if (m != null && m in 1..12) return "${months[m - 1]} $y"
    }
    return null
}

/**
 * Compact, rounded white pill marker for passive monthly NO₂ samplers (AAST, AAHA)
 * sized to blend naturally with the circular climate station markers:
 * - Top line: compact month/year (e.g. "Okt 26")
 * - Main line: "NO₂ 26,6"
 * - Bottom rim badge: identical "NRW" pill badge as live NRW circular markers
 */
internal fun createPassiveNo2MarkerDrawable(
    context: Context,
    station: LanuvAirQualityStation,
    isDarkMap: Boolean
): Pair<BitmapDrawable, Float> {
    val accentColor = NrwBadgeMetrics.accentColor
    val no2Reading = station.latestReadings[LanuvMetricType.NO2]
    val valueText = no2Reading?.let { "NO₂ ${it.displayText}" } ?: "NO₂ –"
    val standText = formatPassiveStandShort(no2Reading?.observedAt, station.latestPassivePeriod) ?: "Monat"
    val tagText = "NRW"

    val standPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 15.0f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        color = if (isDarkMap) android.graphics.Color.rgb(174, 188, 204) else android.graphics.Color.rgb(92, 105, 118)
        textAlign = Paint.Align.CENTER
    }
    val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 19.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = if (isDarkMap) android.graphics.Color.rgb(236, 242, 249) else android.graphics.Color.rgb(24, 32, 40)
        textAlign = Paint.Align.CENTER
    }
    val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = NrwBadgeMetrics.textSizePx
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
    }

    val standFm = standPaint.fontMetrics
    val valFm = valPaint.fontMetrics
    val tagFm = tagPaint.fontMetrics

    val standH = standFm.descent - standFm.ascent
    val valH = valFm.descent - valFm.ascent
    val textGap = 1.5f
    val contentW = maxOf(standPaint.measureText(standText), valPaint.measureText(valueText))

    val badgeH = NrwBadgeMetrics.heightPx
    val badgeW = tagPaint.measureText(tagText) + NrwBadgeMetrics.padHPx
    val badgeOverlap = NrwBadgeMetrics.overlapPx

    val pillW = maxOf(88f, contentW + 24f)
    val pillH = maxOf(56f, standH + textGap + valH + 18f)
    val outerPad = 5f
    val badgeExtraBottom = (badgeH - badgeOverlap + 4f).coerceAtLeast(10f)

    val bmpW = maxOf(pillW + outerPad * 2f, badgeW + outerPad * 2f).roundToInt()
    val bmpH = (outerPad + pillH + badgeExtraBottom).roundToInt()
    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val cx = bmpW / 2f
    val rect = RectF(cx - pillW / 2f, outerPad, cx + pillW / 2f, outerPad + pillH)
    val corner = pillH / 2f

    val bgColor = if (isDarkMap) android.graphics.Color.rgb(28, 35, 44) else android.graphics.Color.WHITE
    val outlineColor = if (isDarkMap) {
        android.graphics.Color.parseColor("#8C9EFF")
    } else {
        accentColor
    }

    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgColor
        style = Paint.Style.FILL
    }
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = outlineColor
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
    }
    canvas.drawRoundRect(rect, corner, corner, cardPaint)
    canvas.drawRoundRect(rect, corner, corner, borderPaint)

    // Center both text lines vertically inside the pill, slightly above the rim badge overlap
    val totalTextH = standH + textGap + valH
    var y = rect.centerY() - totalTextH / 2f - 1.5f
    canvas.drawText(standText, cx, y - standFm.ascent, standPaint)
    y += standH + textGap
    canvas.drawText(valueText, cx, y - valFm.ascent, valPaint)

    // Bottom rim "NRW" badge — identical in size & style to live circular NRW stations
    val tagTop = rect.bottom - badgeOverlap
    val badgeRect = RectF(cx - badgeW / 2f, tagTop, cx + badgeW / 2f, tagTop + badgeH)
    val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        style = Paint.Style.FILL
    }
    val badgeBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isDarkMap) android.graphics.Color.rgb(45, 56, 68) else android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = NrwBadgeMetrics.borderStrokePx
    }
    val badgeCr = badgeH / 2f
    canvas.drawRoundRect(badgeRect, badgeCr, badgeCr, badgeBgPaint)
    canvas.drawRoundRect(badgeRect, badgeCr, badgeCr, badgeBorderPaint)
    canvas.drawText(
        tagText,
        cx,
        badgeRect.centerY() - (tagFm.ascent + tagFm.descent) / 2f,
        tagPaint
    )

    val anchorY = rect.centerY() / bmpH.toFloat()
    return BitmapDrawable(context.resources, bitmap) to anchorY
}

private fun formatLanuvTimestamp(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return if (raw.length >= 16) {
        val day = raw.substring(8, 10)
        val month = raw.substring(5, 7)
        val hm = raw.substring(11, 16)
        "$day.$month., $hm Uhr (MEZ)"
    } else raw
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AirQualityDetailSheet(
    station: LanuvAirQualityStation,
    allStations: List<Sensor>,
    allAirQualityStations: List<LanuvAirQualityStation>,
    rwthPhysikStation: RwthPhysikStation? = null,
    dwdOrsbachStation: DwdOrsbachStation? = null,
    referenceLocation: GeoPoint,
    onPinnedChanged: (String, Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var pinned by remember(station.name) {
        mutableStateOf(KlimaStore.pinnedStations(context).contains(station.name))
    }
    val lqiAccent = if (station.isPassiveSampler) Color(0xFF5C6BC0) else lqiComposeColor(station.lqi)
    val lqiLabel = lqiDisplayLabel(station.lqi, station.lqiText)
    val distanceKm = remember(station, referenceLocation) {
        KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, station.lat, station.lon)
    }
    val stationDistrict = remember(station.lat, station.lon) {
        AachenDistricts.findDistrict(context, station.lat, station.lon)?.name
    }
    val climateSensor = remember(station, referenceLocation) {
        if (station.hasClimateData) {
            station.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude)
        } else null
    }
    val detailsScrollState = rememberScrollState()

    val availableRanges = remember(station.isPassiveSampler) {
        if (station.isPassiveSampler) {
            listOf(LanuvTimeRange.MONTHS_12, LanuvTimeRange.YEARS)
        } else {
            listOf(LanuvTimeRange.HOURS_24, LanuvTimeRange.DAYS_30, LanuvTimeRange.MONTHS_12, LanuvTimeRange.YEARS)
        }
    }
    var selectedRange by remember(station.key) { mutableStateOf(availableRanges.first()) }
    var activeHistory by remember(station.key) { mutableStateOf(station.hourlyHistory) }
    var isLoadingHistory by remember(station.key) { mutableStateOf(false) }

    LaunchedEffect(station.key, selectedRange) {
        if (selectedRange == LanuvTimeRange.HOURS_24 && !station.isPassiveSampler) {
            activeHistory = station.hourlyHistory
            isLoadingHistory = false
        } else {
            isLoadingHistory = true
            activeHistory = LanuvApi.getHistory(station, selectedRange)
            isLoadingHistory = false
        }
    }

    var annualSummary by remember(station.key) { mutableStateOf<LanuvAnnualSummary?>(null) }
    var isLoadingAnnual by remember(station.key) { mutableStateOf(!station.isPassiveSampler) }
    LaunchedEffect(station.key) {
        if (!station.isPassiveSampler) {
            isLoadingAnnual = true
            annualSummary = LanuvApi.getAnnualLabSummary(station.key)
            isLoadingAnnual = false
        }
    }

    val globalMapMetric = LocalSelectedMapMetric.current
    val headerOrderedLanuvMetrics = remember {
        listOf(
            LanuvMetricType.TEMP,
            LanuvMetricType.WIND,
            LanuvMetricType.HUMIDITY,
            LanuvMetricType.RADIATION,
            LanuvMetricType.PM10,
            LanuvMetricType.PM25,
            LanuvMetricType.NO2,
            LanuvMetricType.O3,
            LanuvMetricType.NO,
            LanuvMetricType.RAIN,
            LanuvMetricType.PRESSURE
        )
    }
    val preferredLanuvMetric = remember(globalMapMetric) {
        when (globalMapMetric) {
            MapMetric.TEMPERATURE -> LanuvMetricType.TEMP
            MapMetric.WIND -> LanuvMetricType.WIND
            MapMetric.HUMIDITY -> LanuvMetricType.HUMIDITY
            MapMetric.SOLAR -> LanuvMetricType.RADIATION
            MapMetric.PM10 -> LanuvMetricType.PM10
            MapMetric.PM25 -> LanuvMetricType.PM25
            MapMetric.NO2 -> LanuvMetricType.NO2
            MapMetric.RAIN -> LanuvMetricType.RAIN
            MapMetric.PRESSURE -> LanuvMetricType.PRESSURE
            else -> null
        }
    }
    val availableChartMetrics = remember(activeHistory, station.hasClimateData, selectedRange, headerOrderedLanuvMetrics) {
        headerOrderedLanuvMetrics.filter { m ->
            // For 24h & 30d, climate metrics are already shown in the unified comparison chart above;
            // keep them available on 12M & Years so users can still inspect multi-year climate trends since 2010!
            if (station.hasClimateData &&
                (selectedRange == LanuvTimeRange.HOURS_24 || selectedRange == LanuvTimeRange.DAYS_30) &&
                m in listOf(
                    LanuvMetricType.TEMP,
                    LanuvMetricType.HUMIDITY,
                    LanuvMetricType.PRESSURE,
                    LanuvMetricType.WIND,
                    LanuvMetricType.RADIATION
                )
            ) {
                return@filter false
            }
            (activeHistory[m]?.size ?: 0) >= 2
        }
    }
    var selectedChartMetric by remember(station.key, preferredLanuvMetric) {
        mutableStateOf(
            preferredLanuvMetric?.takeIf { it in availableChartMetrics }
                ?: availableChartMetrics.firstOrNull()
                ?: LanuvMetricType.NO2
        )
    }
    var compareStations by remember(station.key) { mutableStateOf<List<LanuvAirQualityStation>>(emptyList()) }
    var showCompareDialog by remember { mutableStateOf(false) }
    val compareHistories = remember(station.key) {
        mutableStateMapOf<String, Map<LanuvMetricType, List<LanuvHourlyPoint>>>()
    }
    val compareCandidates = remember(station.key, allAirQualityStations) {
        allAirQualityStations
            .filter { it.key != station.key && it.isPassiveSampler == station.isPassiveSampler }
            .sortedBy { it.name }
    }
    LaunchedEffect(compareStations, selectedRange) {
        compareStations.forEach { other ->
            val cacheKey = "${other.key}|${selectedRange.name}"
            if (cacheKey !in compareHistories) {
                launch {
                    compareHistories[cacheKey] = if (selectedRange == LanuvTimeRange.HOURS_24 && !other.isPassiveSampler) {
                        other.hourlyHistory
                    } else {
                        runCatching { LanuvApi.getHistory(other, selectedRange) }.getOrDefault(emptyMap())
                    }
                }
            }
        }
    }
    val nrwStationUrl = remember(station.code) {
        "https://luftqualitaet.nrw.de/index.php?station=${station.code}"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(detailsScrollState)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StationDetailHeader(
            name = station.name,
            subtitle = stationSubtitle(
                stationDistrict,
                distanceKm,
                station.stationClass,
                station.address,
                "${station.altitudeM} m"
            ),
            sourceLabel = "LANUK NRW",
            sourceUrl = nrwStationUrl,
            pinned = if (station.hasClimateData) pinned else null,
            onPinnedChange = { newState ->
                KlimaStore.setPinned(context, station.name, newState)
                pinned = newState
                onPinnedChanged(station.name, newState)
            }
        )
        // Part 1: Matching Climate Values & Comparison Chart rendered identically to normal stations
        if (climateSensor != null) {
            StationClimateCardsSection(
                station = climateSensor,
                allStations = allStations,
                stationTrend = station.temperatureTrend(),
                isStale = false,
                showGustColumn = false,
                climateSourceLabel = "Klimamessung (LANUK NRW)",
                windSourceLabel = "Windmessung (LANUK NRW)"
            )

            StationClimateHistoryCompareCard(
                primaryKey = station.compareKey,
                primaryName = station.name,
                primaryIsNrw = true,
                allStations = allStations,
                airQualityStations = allAirQualityStations,
                rwthPhysikStation = rwthPhysikStation,
                dwdOrsbachStation = dwdOrsbachStation,
                detailsScrollState = detailsScrollState
            )
        }

        // Hero Card: Passive NO2 Sampler OR Official LQI NRW
        if (station.isPassiveSampler) {
            val no2 = station.latestReadings[LanuvMetricType.NO2]
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, lqiAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Stickstoffdioxid (NO₂) · Passivsammler",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = no2?.let { "${it.displayText} µg/m³" } ?: "Keine Daten",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = lqiAccent
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = lqiAccent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Monatswert",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = lqiAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                    if (!station.latestPassivePeriod.isNullOrBlank()) {
                        Text(
                            text = "Letzter Messzeitraum: ${station.latestPassivePeriod}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Passivsammler werden monatlich im Labor ausgewertet (kein Live-Stundensensor). EU-Jahresgrenzwert: 40 µg/m³.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else {
            var showLqiInfo by remember(station.key) { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, lqiAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Luftqualitätsindex (LQI NRW)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant
                                )
                                InlineInfoIconButton(
                                    expanded = showLqiInfo,
                                    contentDescription = "Erklärung zum Luftqualitätsindex",
                                    onClick = { showLqiInfo = !showLqiInfo }
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(lqiAccent)
                                )
                                Text(
                                    text = lqiLabel,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = lqiAccent
                                )
                            }
                        }
                        if (station.lqi != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = lqiAccent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Stufe ${station.lqi} / 5",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = lqiAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    ExpandableInfoBox(
                        visible = showLqiInfo,
                        title = "Luftqualitätsindex (LQI NRW)",
                        body = "Der LQI des LANUK NRW bewertet die Luftqualität stündlich auf einer Skala von 1 (sehr gut) bis 5 (sehr schlecht). Ausschlaggebend ist stets der jeweils ungünstigste Schadstoff (NO₂, PM10, PM2.5 oder Ozon).",
                        sourceLabel = "LANUK NRW · LuftQualität.NRW",
                        sourceUrl = LanuvApi.SOURCE_URL
                    )
                    val primaryMetricName = station.lqiPrimaryComponentKey?.let { LanuvMetricType.fromKey(it)?.fullLabel }
                    val lqiTime = formatLanuvTimestamp(station.lqiObservedAt)
                    val infoLine = listOfNotNull(
                        primaryMetricName?.let { "Bestimmend: $it" },
                        lqiTime?.let { "Stand $it" }
                    ).joinToString(" · ")
                    if (infoLine.isNotEmpty()) {
                        Text(
                            text = infoLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            // Section 1: Air Quality & Precipitation Live Hourly Readings (non-climate extras from LANUK NRW)
            val aqAndRainMetrics = listOf(
                LanuvMetricType.NO2,
                LanuvMetricType.PM10,
                LanuvMetricType.PM25,
                LanuvMetricType.O3,
                LanuvMetricType.NO,
                LanuvMetricType.RAIN
            ).filter { it in station.latestReadings }

            if (aqAndRainMetrics.isNotEmpty()) {
                val hasRain = LanuvMetricType.RAIN in aqAndRainMetrics
                val hasPollutants = aqAndRainMetrics.any { it != LanuvMetricType.RAIN }
                val sectionTitle = when {
                    hasPollutants && hasRain -> "Schadstoffe & Niederschlag (Stundenmittel)"
                    hasRain -> "Niederschlag (Stundenmittel)"
                    else -> "Schadstoffe (Stundenmittel)"
                }
                LanuvReadingsCard(
                    title = sectionTitle,
                    metrics = aqAndRainMetrics,
                    station = station
                )
            }
        }

        // Interactive Multi-Range Air Quality & Long-Term History Chart (24h · 30 T · 12 M · Jahre seit 2010)
        // Layout mirrors the "Verlauf" card of the other stations: title + compare pill, range selector, icon metric selector
        var showAqChartInfo by remember(station.key) { mutableStateOf(false) }
        Card(
            colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Luftqualität",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            InlineInfoIconButton(
                                expanded = showAqChartInfo,
                                contentDescription = "Erklärung zum Luftqualitätsverlauf",
                                onClick = { showAqChartInfo = !showAqChartInfo }
                            )
                        }
                        Text(
                            text = selectedRange.fullLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    if (compareCandidates.isNotEmpty()) {
                        val compareActive = compareStations.isNotEmpty()
                        Row(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(if (compareActive) cs.primaryContainer else cs.surfaceContainerHighest)
                                .clickable { showCompareDialog = true }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = null,
                                tint = if (compareActive) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = when (compareStations.size) {
                                    0 -> "Vergleich"
                                    1 -> compareStations.first().name
                                    else -> "Vergleich (${compareStations.size})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (compareActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (compareActive) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 112.dp)
                            )
                        }
                    }
                }

                ExpandableInfoBox(
                    visible = showAqChartInfo,
                    title = "Luftqualität · Verlauf & Einordnung",
                    body = "Zeigt amtliche Zeitreihen des LANUK NRW für Luftschadstoffe (NO₂, PM10, PM2.5, O₃ und NO in µg/m³) über 24 Stunden, 30 Tage, 12 Monate oder Jahre seit 2010. Tippe oder wische im Diagramm für Einzelwerte; über „Vergleich“ lassen sich weitere Aachener Messstellen einblenden.",
                    sourceLabel = "LANUK NRW · LuftQualität.NRW",
                    sourceUrl = LanuvApi.SOURCE_URL
                )

                // Connected time range selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    availableRanges.forEachIndexed { idx, range ->
                        val sel = range == selectedRange
                        val startR = if (sel || idx == 0) 16.dp else 5.dp
                        val endR = if (sel || idx == availableRanges.lastIndex) 16.dp else 5.dp
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(topStart = startR, bottomStart = startR, topEnd = endR, bottomEnd = endR))
                                .background(if (sel) cs.primaryContainer else cs.surfaceContainerHighest)
                                .clickable { selectedRange = range },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = range.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (compareStations.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        compareStations.forEachIndexed { idx, other ->
                            val color = COMPARE_SERIES_COLORS[idx % COMPARE_SERIES_COLORS.size]
                            val loaded = compareHistories.containsKey("${other.key}|${selectedRange.name}")
                            Row(
                                modifier = Modifier
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.surfaceVariant.copy(alpha = 0.7f))
                                    .clickable { compareStations = compareStations.filterNot { it.key == other.key } }
                                    .padding(start = 8.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (loaded) {
                                    Box(Modifier.size(9.dp).clip(CircleShape).background(color))
                                } else {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(10.dp),
                                        strokeWidth = 1.5.dp,
                                        color = color
                                    )
                                }
                                Text(other.name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Vergleich entfernen",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
                if (isLoadingHistory) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                if (availableChartMetrics.isNotEmpty()) {
                    val chartMetric = if (selectedChartMetric in availableChartMetrics) {
                        selectedChartMetric
                    } else {
                        availableChartMetrics.first()
                    }
                    val pts = activeHistory[chartMetric].orEmpty()
                    var selectedIdx by remember(station.key, selectedRange, chartMetric) { mutableStateOf<Int?>(null) }

                    if (availableChartMetrics.size > 1) {
                        // Icon-over-label tiles like the selector of the other stations (scrollable when many metrics)
                        val scrollable = availableChartMetrics.size > 5
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (scrollable) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            availableChartMetrics.forEachIndexed { idx, metric ->
                                val sel = metric == chartMetric
                                val startR = if (sel || idx == 0) 16.dp else 6.dp
                                val endR = if (sel || idx == availableChartMetrics.lastIndex) 16.dp else 6.dp
                                val fg = if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant
                                Column(
                                    modifier = Modifier
                                        .then(if (scrollable) Modifier.width(58.dp) else Modifier.weight(1f))
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(topStart = startR, bottomStart = startR, topEnd = endR, bottomEnd = endR))
                                        .background(if (sel) cs.primaryContainer else cs.surfaceContainerHighest)
                                        .clickable { selectedChartMetric = metric },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = lanuvMetricIcon(metric),
                                        contentDescription = metric.fullLabel,
                                        tint = fg,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.height(1.dp))
                                    Text(
                                        text = metric.shortLabel,
                                        fontSize = 10.5.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        color = fg,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                    if (pts.size >= 2) {
                        val minV = pts.minOf { it.value }
                        val maxV = pts.maxOf { it.value }
                        val avgV = pts.map { it.value }.average()
                        val selPoint = selectedIdx?.let { pts.getOrNull(it) }
                        val isBarChart = chartMetric.useSumForLongRanges || selectedRange == LanuvTimeRange.YEARS
                        val compareSeries = if (isBarChart) emptyList() else compareStations.mapIndexedNotNull { idx, other ->
                            compareHistories["${other.key}|${selectedRange.name}"]?.get(chartMetric)
                                ?.takeIf { it.size >= 2 }
                                ?.let { Triple(other, it, COMPARE_SERIES_COLORS[idx % COMPARE_SERIES_COLORS.size]) }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (selPoint != null) {
                                        val timeSuffix = if (selectedRange == LanuvTimeRange.HOURS_24) " Uhr" else ""
                                        "${selPoint.hourLabel}$timeSuffix: ${String.format(Locale.GERMANY, "%.${chartMetric.minDecimals}f", selPoint.value)} ${chartMetric.unit}"
                                    } else {
                                        "Min ${String.format(Locale.GERMANY, "%.${chartMetric.minDecimals}f", minV)} · Max ${String.format(Locale.GERMANY, "%.${chartMetric.minDecimals}f", maxV)} ${chartMetric.unit}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selPoint != null) FontWeight.Bold else FontWeight.Normal,
                                    color = cs.onSurface
                                )
                                Text(
                                    text = if (chartMetric.useSumForLongRanges) {
                                        "Σ ${String.format(Locale.GERMANY, "%.1f", pts.sumOf { it.value })} mm"
                                    } else {
                                        "Ø ${String.format(Locale.GERMANY, "%.${chartMetric.minDecimals}f", avgV)} ${chartMetric.unit}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary
                                )
                            }
                        }

                        if (selPoint != null && compareSeries.isNotEmpty()) {
                            val frac = selectedIdx!!.toFloat() / (pts.size - 1).coerceAtLeast(1)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                compareSeries.forEach { (other, cPts, cColor) ->
                                    val cp = cPts[(frac * (cPts.size - 1)).roundToInt().coerceIn(0, cPts.lastIndex)]
                                    Text(
                                        text = "${other.name}: ${String.format(Locale.GERMANY, "%.${chartMetric.minDecimals}f", cp.value)} ${chartMetric.unit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cColor
                                    )
                                }
                            }
                        }

                        val lineColor = if (chartMetric == LanuvMetricType.RAIN) Color(0xFF1E88E5) else cs.primary
                        val gridColor = cs.outlineVariant.copy(alpha = 0.45f)
                        val scaleMin = minOf(minV, compareSeries.minOfOrNull { s -> s.second.minOf { it.value } } ?: minV)
                        val scaleMax = maxOf(maxV, compareSeries.maxOfOrNull { s -> s.second.maxOf { it.value } } ?: maxV)
                        val span = (scaleMax - scaleMin).let { if (it < 0.5) 1.0 else it }
                        val yMin = if (isBarChart) 0.0 else if (chartMetric == LanuvMetricType.TEMP) (scaleMin - span * 0.12) else (scaleMin - span * 0.12).coerceAtLeast(0.0)
                        val yMax = scaleMax + span * 0.15

                        val yTickCount = 4
                        val yTicks = List(yTickCount) { i ->
                            yMax - ((yMax - yMin) * i / (yTickCount - 1))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(42.dp)
                                    .fillMaxHeight()
                                    .padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.End
                            ) {
                                yTicks.forEach { tick ->
                                    Text(
                                        text = String.format(Locale.GERMANY, "%.${chartMetric.minDecimals}f", tick),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(Modifier.width(6.dp))

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .pointerInput(pts) {
                                        detectTapGestures { offset ->
                                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            selectedIdx = (frac * (pts.size - 1)).roundToInt().coerceIn(0, pts.lastIndex)
                                        }
                                    }
                                    .pointerInput(pts) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = { selectedIdx = null },
                                            onDragCancel = { selectedIdx = null }
                                        ) { change, _ ->
                                            val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                            selectedIdx = (frac * (pts.size - 1)).roundToInt().coerceIn(0, pts.lastIndex)
                                        }
                                    }
                            ) {
                                ComposeCanvas(modifier = Modifier.fillMaxSize().padding(top = 6.dp, bottom = 6.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    for (g in 0 until yTickCount) {
                                        val gy = h * g / (yTickCount - 1).toFloat()
                                        drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1.dp.toPx())
                                    }

                                    if (isBarChart) {
                                        val barW = (w / pts.size) * 0.64f
                                        val step = w / pts.size
                                        pts.forEachIndexed { idx, p ->
                                            val ratio = ((p.value - yMin) / (yMax - yMin).coerceAtLeast(0.1)).toFloat().coerceIn(0f, 1f)
                                            val barH = (h * ratio).coerceAtLeast(if (p.value > 0) 3.dp.toPx() else 0f)
                                            if (barH > 0f) {
                                                drawRoundRect(
                                                    color = if (idx == selectedIdx) lineColor else lineColor.copy(alpha = 0.78f),
                                                    topLeft = Offset(idx * step + (step - barW) / 2f, h - barH),
                                                    size = Size(barW, barH),
                                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                                )
                                            }
                                        }
                                    } else {
                                        val path = ComposePath()
                                        val fillPath = ComposePath()
                                        pts.forEachIndexed { idx, p ->
                                            val px = w * idx / (pts.size - 1).coerceAtLeast(1)
                                            val ratio = ((p.value - yMin) / (yMax - yMin).coerceAtLeast(0.1)).toFloat().coerceIn(0f, 1f)
                                            val py = h * (1f - ratio)
                                            if (idx == 0) {
                                                path.moveTo(px, py)
                                                fillPath.moveTo(px, h)
                                                fillPath.lineTo(px, py)
                                            } else {
                                                path.lineTo(px, py)
                                                fillPath.lineTo(px, py)
                                            }
                                        }
                                        fillPath.lineTo(w, h)
                                        fillPath.close()

                                        drawPath(
                                            path = fillPath,
                                            brush = Brush.verticalGradient(
                                                listOf(lineColor.copy(alpha = 0.22f), lineColor.copy(alpha = 0.0f))
                                            )
                                        )
                                        drawPath(
                                            path = path,
                                            color = lineColor,
                                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        )
                                        compareSeries.forEach { (_, cPts, cColor) ->
                                            val cPath = ComposePath()
                                            cPts.forEachIndexed { idx, p ->
                                                val px = w * idx / (cPts.size - 1).coerceAtLeast(1)
                                                val ratio = ((p.value - yMin) / (yMax - yMin).coerceAtLeast(0.1)).toFloat().coerceIn(0f, 1f)
                                                val py = h * (1f - ratio)
                                                if (idx == 0) cPath.moveTo(px, py) else cPath.lineTo(px, py)
                                            }
                                            drawPath(
                                                path = cPath,
                                                color = cColor,
                                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                            )
                                        }
                                        selectedIdx?.let { idx ->
                                            val p = pts[idx]
                                            val px = w * idx / (pts.size - 1).coerceAtLeast(1)
                                            val ratio = ((p.value - yMin) / (yMax - yMin).coerceAtLeast(0.1)).toFloat().coerceIn(0f, 1f)
                                            val py = h * (1f - ratio)
                                            drawLine(lineColor.copy(alpha = 0.45f), Offset(px, 0f), Offset(px, h), strokeWidth = 1.dp.toPx())
                                            drawCircle(lineColor, radius = 5.dp.toPx(), center = Offset(px, py))
                                        }
                                    }
                                }
                            }
                        }

                        val xLabelCount = minOf(5, pts.size)
                        val xLabelIndices = remember(pts, xLabelCount) {
                            if (xLabelCount <= 1) listOf(0)
                            else List(xLabelCount) { i ->
                                ((i.toFloat() / (xLabelCount - 1)) * pts.lastIndex).roundToInt()
                            }.distinct()
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            xLabelIndices.forEach { idx ->
                                val pt = pts[idx]
                                val rawLabel = pt.hourLabel.ifBlank {
                                    if (pt.timestamp.length >= 16) pt.timestamp.substring(11, 16)
                                    else pt.timestamp.take(10)
                                }
                                Text(
                                    text = rawLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else if (!isLoadingHistory) {
                    Text(
                        text = "Für diesen Zeitraum liegen keine Messwerte vor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        if (showCompareDialog) {
            AlertDialog(
                onDismissRequest = { showCompareDialog = false },
                title = { Text("Stationen vergleichen") },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        compareCandidates.forEach { other ->
                            val checked = compareStations.any { it.key == other.key }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        compareStations = if (checked) {
                                            compareStations.filterNot { it.key == other.key }
                                        } else {
                                            compareStations + other
                                        }
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = null)
                                Spacer(Modifier.width(10.dp))
                                Text(other.name, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showCompareDialog = false }) { Text("Fertig") } },
                dismissButton = {
                    if (compareStations.isNotEmpty()) {
                        TextButton(onClick = { compareStations = emptyList() }) { Text("Alle entfernen") }
                    }
                }
            )
        }

        // Lab & Annual Balance Card (PM10 exceedance days + Benzol, Ruß, BaP, Heavy Metals)
        if (!station.isPassiveSampler && (isLoadingAnnual || annualSummary?.let { it.pm10Exceedances.isNotEmpty() || it.labValues.isNotEmpty() } == true)) {
            var showLabInfo by remember(station.key) { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Labor- & Jahresbilanz (LANUK NRW)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            InlineInfoIconButton(
                                expanded = showLabInfo,
                                contentDescription = "Erklärung zu Labor- und Jahreswerten",
                                onClick = { showLabInfo = !showLabInfo }
                            )
                        }
                        Text(
                            text = "Filter- & Sorbens-Auswertungen werden zeitverzögert als Jahreswerte veröffentlicht.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    ExpandableInfoBox(
                        visible = showLabInfo,
                        title = "Labor- & Jahresbilanz",
                        body = "PM10-Überschreitungstage zählen Tage mit einem Tagesmittel > 50 µg/m³ (EU-Grenzwert: max. 35 Tage pro Jahr). Stoffe wie Benzol (Grenzwert 5 µg/m³), Ruß (EC), Benzo(a)pyren (Zielwert 1 ng/m³) und Schwermetalle werden auf Filtern gesammelt und im Labor als Jahresmittel ausgewertet.",
                        sourceLabel = "Umweltbundesamt · Luftschadstoffe",
                        sourceUrl = "https://www.umweltbundesamt.de/themen/luft/luftschadstoffe-im-ueberblick"
                    )

                    if (isLoadingAnnual) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        val summary = annualSummary
                        if (summary != null && summary.pm10Exceedances.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "PM10-Überschreitungstage (> 50 µg/m³, EU-Limit: max. 35/Jahr)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    summary.pm10Exceedances.forEach { ex ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = cs.surfaceContainerHigh,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = ex.year,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "${ex.days} Tage",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (ex.days > 35) cs.error else cs.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (summary != null && summary.labValues.isNotEmpty()) {
                            summary.labValues.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { item ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = cs.surfaceContainerHigh,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Text(
                                                    text = item.metric.shortLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = item.displayValue,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = cs.onSurface
                                                )
                                                Text(
                                                    text = "Jahresmittel ${item.year}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = cs.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
        StationIgnoreFooter(station.name, originalDataUrl = nrwStationUrl)
    }
}

private fun lanuvMetricIcon(metric: LanuvMetricType): ImageVector = when (metric) {
    LanuvMetricType.PM10, LanuvMetricType.PM25 -> Icons.Default.Grain
    LanuvMetricType.NO2, LanuvMetricType.NO -> Icons.Default.Science
    LanuvMetricType.O3 -> Icons.Default.Cloud
    LanuvMetricType.RAIN -> Icons.Default.Umbrella
    LanuvMetricType.TEMP -> Icons.Default.Thermostat
    LanuvMetricType.HUMIDITY -> Icons.Default.WaterDrop
    LanuvMetricType.PRESSURE -> Icons.Default.Speed
    LanuvMetricType.WIND, LanuvMetricType.WIND_DIR -> Icons.Default.Air
    LanuvMetricType.RADIATION -> Icons.Default.WbSunny
    else -> Icons.Default.Science
}

private data class MetricInfoSpec(
    val body: String,
    val sourceLabel: String,
    val sourceUrl: String
)

private fun lanuvMetricExplanation(metric: LanuvMetricType): MetricInfoSpec? = when (metric) {
    LanuvMetricType.NO2 -> MetricInfoSpec(
        body = "Stickstoffdioxid (NO₂) ist ein Reizgas, das vor allem aus Straßenverkehr und Verbrennungsanlagen stammt. EU-Jahresgrenzwert: 40 µg/m³ (WHO-Empfehlung: 10 µg/m³); Stundenwerte > 200 µg/m³ gelten als stark erhöht.",
        sourceLabel = "Umweltbundesamt · Stickstoffoxide",
        sourceUrl = "https://www.umweltbundesamt.de/themen/luft/luftschadstoffe/stickstoffoxide"
    )
    LanuvMetricType.PM10 -> MetricInfoSpec(
        body = "Feinstaubpartikel mit ≤ 10 µm Durchmesser aus Verkehr, Reifen-/Bremsenabrieb, Heizungen und Natur. EU-Tagesgrenzwert: 50 µg/m³ (max. 35 Tage/Jahr), WHO-Richtwert (24 h): 45 µg/m³.",
        sourceLabel = "Umweltbundesamt · Feinstaub",
        sourceUrl = "https://www.umweltbundesamt.de/themen/luft/luftschadstoffe/feinstaub"
    )
    LanuvMetricType.PM25 -> MetricInfoSpec(
        body = "Besonders feine, lungengängige Partikel (≤ 2,5 µm), die tief in die Atemwege gelangen können. EU-Jahresgrenzwert: 25 µg/m³, WHO-Richtwert (24 h): 15 µg/m³.",
        sourceLabel = "Umweltbundesamt · Feinstaub",
        sourceUrl = "https://www.umweltbundesamt.de/themen/luft/luftschadstoffe/feinstaub"
    )
    LanuvMetricType.O3 -> MetricInfoSpec(
        body = "Bodennahes Ozon (O₃) entsteht bei starker Sonneneinstrahlung aus Vorläuferstoffen (Sommersmog) und reizt Atemwege. Informationsschwelle: 180 µg/m³ (1h), WHO-Richtwert (8h): 100 µg/m³.",
        sourceLabel = "Umweltbundesamt · Ozon",
        sourceUrl = "https://www.umweltbundesamt.de/themen/luft/luftschadstoffe/ozon"
    )
    LanuvMetricType.NO -> MetricInfoSpec(
        body = "Stickstoffmonoxid (NO) entsteht direkt bei Verbrennungsvorgängen (z. B. Motoren), wandelt sich in der Luft rasch in NO₂ um und baut dabei Ozon ab.",
        sourceLabel = "Umweltbundesamt · Stickstoffoxide",
        sourceUrl = "https://www.umweltbundesamt.de/themen/luft/luftschadstoffe/stickstoffoxide"
    )
    LanuvMetricType.RAIN -> MetricInfoSpec(
        body = "1 mm Niederschlag entspricht 1 Liter Wasser pro Quadratmeter. Einordnung: < 0,5 mm/h leichter Regen, 0,5–4 mm/h mäßiger Regen, > 10 mm/h Starkregen.",
        sourceLabel = "DWD Wetterlexikon",
        sourceUrl = "https://www.dwd.de/DE/service/lexikon/lexikon_node.html"
    )
    else -> null
}

@Composable
private fun LanuvReadingsCard(
    title: String,
    metrics: List<LanuvMetricType>,
    station: LanuvAirQualityStation
) {
    val cs = MaterialTheme.colorScheme
    var expandedMetric by remember(station.key, metrics) { mutableStateOf<LanuvMetricType?>(null) }
    val expandedInfo = expandedMetric?.let { lanuvMetricExplanation(it) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            metrics.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { metric ->
                        val reading = station.latestReadings[metric]!!
                        val windDirStr = if (metric == LanuvMetricType.WIND) {
                            station.latestReadings[LanuvMetricType.WIND_DIR]?.rawValue?.let { deg ->
                                "${LanuvApi.germanCompassLabel(deg)} · ${deg.roundToInt()}°"
                            }
                        } else null
                        val hasInfo = lanuvMetricExplanation(metric) != null
                        val isExpanded = hasInfo && expandedMetric == metric

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainerHigh,
                            border = if (isExpanded) BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (hasInfo) {
                                        Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                expandedMetric = if (isExpanded) null else metric
                                            }
                                    } else Modifier
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = lanuvMetricIcon(metric),
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = metric.fullLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (hasInfo) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.Info else Icons.Outlined.Info,
                                            contentDescription = "Erklärung zu ${metric.fullLabel}",
                                            tint = if (isExpanded) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${reading.displayText} ${metric.unit}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = cs.onSurface
                                )
                                val note = when {
                                    metric == LanuvMetricType.RAIN && station.rain24hSum != null ->
                                        "24h-Summe: ${String.format(Locale.GERMANY, "%.1f", station.rain24hSum)} mm"
                                    windDirStr != null -> "Richtung $windDirStr"
                                    reading.isBelowLimit -> "unter Nachweisgrenze"
                                    else -> formatLanuvTimestamp(reading.observedAt)?.substringAfter(", ") ?: ""
                                }
                                if (note.isNotEmpty()) {
                                    Text(
                                        text = note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            ExpandableInfoBox(
                visible = expandedMetric != null && expandedInfo != null,
                title = expandedMetric?.fullLabel.orEmpty(),
                body = expandedInfo?.body.orEmpty(),
                sourceLabel = expandedInfo?.sourceLabel,
                sourceUrl = expandedInfo?.sourceUrl
            )
        }
    }
}
