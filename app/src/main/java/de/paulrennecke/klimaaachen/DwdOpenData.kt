package de.paulrennecke.klimaaachen

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Point
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sinh
import kotlin.math.tan

// ---------------------------------------------------------------------------
// 1) DWD-REFERENZSTATION AACHEN-ORSBACH (ID 15000) via Bright Sky (DWD Open Data)
// ---------------------------------------------------------------------------

data class DwdOrsbachStation(
    val stationId: String = DwdOrsbachApi.STATION_ID,
    val name: String = DwdOrsbachApi.STATION_NAME,
    val lat: Double = DwdOrsbachApi.LAT,
    val lon: Double = DwdOrsbachApi.LON,
    val altitudeM: Int = DwdOrsbachApi.ALTITUDE_M,
    val observedAtIsoUtc: String = "",
    val temperature: Double? = null,
    val dewPoint: Double? = null,
    val humidity: Double? = null,
    val pressureMsl: Double? = null,
    val windSpeed: Double? = null,       // m/s
    val windGust: Double? = null,        // m/s
    val windDirDeg: Double? = null,
    val cloudCoverPct: Int? = null,
    val visibilityM: Int? = null,
    val precipitation60Mm: Double? = null,
    val precipitation10Mm: Double? = null,
    val sunshine60Min: Int? = null,
    val solarWm2: Double? = null,
    val condition: String? = null
) {
    val compareKey: String
        get() = DwdOrsbachApi.COMPARE_KEY

    fun toClimateSensor(
        referenceLat: Double = 50.7753,
        referenceLon: Double = 6.0839,
        isPinned: Boolean = false
    ): Sensor = Sensor(
        name = name,
        distanceKm = KlimaApi.distanceKm(referenceLat, referenceLon, lat, lon),
        lat = lat,
        lon = lon,
        temperature = temperature,
        tempMin = null,
        tempMax = null,
        humidity = humidity,
        pressure = pressureMsl,
        windSpeed = windSpeed,
        windSpeedDesc = LanuvApi.beaufortDescriptionDe(windSpeed),
        windSpeedMin = null,
        gust = windGust,
        windGust3s = windGust,
        windDir = LanuvApi.germanCompassLabel(windDirDeg),
        windDirDeg = windDirDeg,
        solarRadiation = solarWm2,
        observedAtHelix = observedAtIsoUtc,
        observedAtWind = observedAtIsoUtc,
        isPinned = isPinned,
        rainMm = precipitation60Mm ?: precipitation10Mm
    )
}

object DwdOrsbachApi {
    const val STATION_ID = "15000"
    const val STATION_NAME = "DWD Aachen-Orsbach"
    const val COMPARE_KEY = "dwd:15000"
    const val SOURCE_URL = "https://www.dwd.de/DE/leistungen/klimadatendeutschland/klimadatendeutschland.html"
    const val BRIGHTSKY_URL = "https://brightsky.dev/"
    const val LAT = 50.7983
    const val LON = 6.02439
    const val ALTITUDE_M = 231
    const val BADGE_COLOR = 0xFFE65100.toInt() // Distinct DWD Orange-Amber

    private const val CURRENT_CACHE_TTL_MS = 5L * 60L * 1000L
    private const val HISTORY_CACHE_TTL_MS = 15L * 60L * 1000L

    @Volatile
    private var cachedStation: DwdOrsbachStation? = null

    @Volatile
    private var lastFetchedMs: Long = 0L

    @Volatile
    private var cachedHistory24h: List<HistoryEntry>? = null

    @Volatile
    private var lastHistory24hMs: Long = 0L

    @Volatile
    private var cachedHistory30d: List<HistoryEntry>? = null

    @Volatile
    private var lastHistory30dMs: Long = 0L

    internal fun httpGetUtf8(url: String, timeoutMs: Int = 12_000): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "KlimaAachenApp/1.3")
            setRequestProperty("Accept", "application/json,text/html,*/*")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (has(key) && !isNull(key)) optDouble(key).takeIf { !it.isNaN() } else null

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (has(key) && !isNull(key)) optInt(key) else null

    suspend fun getCurrentStation(forceRefresh: Boolean = false): DwdOrsbachStation? =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val prev = cachedStation
            if (!forceRefresh && prev != null && (nowMs - lastFetchedMs) < CURRENT_CACHE_TTL_MS) {
                return@withContext prev
            }
            val body = runCatching {
                httpGetUtf8("https://api.brightsky.dev/current_weather?dwd_station_id=$STATION_ID")
            }.getOrNull() ?: return@withContext prev

            val parsed = runCatching {
                val root = JSONObject(body)
                val w = root.optJSONObject("weather") ?: return@runCatching null
                val windKmh = w.optNullableDouble("wind_speed_10")
                    ?: w.optNullableDouble("wind_speed_30")
                    ?: w.optNullableDouble("wind_speed_60")
                val gustKmh = w.optNullableDouble("wind_gust_speed_10")
                    ?: w.optNullableDouble("wind_gust_speed_30")
                    ?: w.optNullableDouble("wind_gust_speed_60")
                val windDir = w.optNullableDouble("wind_direction_10")
                    ?: w.optNullableDouble("wind_direction_30")
                    ?: w.optNullableDouble("wind_direction_60")
                val solarKwhM2 = w.optNullableDouble("solar_60")
                    ?: w.optNullableDouble("solar_30")?.let { it * 2.0 }
                    ?: w.optNullableDouble("solar_10")?.let { it * 6.0 }

                DwdOrsbachStation(
                    observedAtIsoUtc = w.optString("timestamp", ""),
                    temperature = w.optNullableDouble("temperature"),
                    dewPoint = w.optNullableDouble("dew_point"),
                    humidity = w.optNullableDouble("relative_humidity"),
                    pressureMsl = w.optNullableDouble("pressure_msl"),
                    windSpeed = windKmh?.let { it / 3.6 },
                    windGust = gustKmh?.let { it / 3.6 },
                    windDirDeg = windDir,
                    cloudCoverPct = w.optNullableInt("cloud_cover"),
                    visibilityM = w.optNullableInt("visibility"),
                    precipitation60Mm = w.optNullableDouble("precipitation_60"),
                    precipitation10Mm = w.optNullableDouble("precipitation_10"),
                    sunshine60Min = w.optNullableInt("sunshine_60"),
                    solarWm2 = solarKwhM2?.let { it * 1000.0 },
                    condition = w.optString("condition", "").takeIf { it.isNotBlank() && it != "null" }
                )
            }.getOrNull() ?: return@withContext prev

            cachedStation = parsed
            lastFetchedMs = nowMs
            parsed
        }

    suspend fun getHistoryEntries(is30Days: Boolean): List<HistoryEntry> = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        if (!is30Days) {
            val prev = cachedHistory24h
            if (prev != null && (nowMs - lastHistory24hMs) < HISTORY_CACHE_TTL_MS) return@withContext prev
        } else {
            val prev = cachedHistory30d
            if (prev != null && (nowMs - lastHistory30dMs) < HISTORY_CACHE_TTL_MS) return@withContext prev
        }

        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val lastDate = fmt.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, if (is30Days) -30 else -1)
        val firstDate = fmt.format(cal.time)

        val body = runCatching {
            httpGetUtf8(
                "https://api.brightsky.dev/weather?dwd_station_id=$STATION_ID&date=$firstDate&last_date=$lastDate",
                timeoutMs = 18_000
            )
        }.getOrNull() ?: return@withContext (if (is30Days) cachedHistory30d else cachedHistory24h).orEmpty()

        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
        val rows = runCatching {
            val arr = JSONObject(body).optJSONArray("weather") ?: JSONArray()
            val out = ArrayList<HistoryEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val tsStr = obj.optString("timestamp", "")
                val tsMs = runCatching { isoFmt.parse(tsStr)?.time }.getOrNull() ?: continue
                if (tsMs > nowMs + 15L * 60L * 1000L) continue // keep observed/current, skip future MOSMIX
                val windKmh = obj.optNullableDouble("wind_speed")
                val solarKwh = obj.optNullableDouble("solar")
                out.add(
                    HistoryEntry(
                        time = tsMs,
                        temperature = obj.optNullableDouble("temperature"),
                        humidity = obj.optNullableDouble("relative_humidity"),
                        pressure = obj.optNullableDouble("pressure_msl"),
                        windSpeed = windKmh?.let { it / 3.6 },
                        solarRadiation = solarKwh?.let { it * 1000.0 }
                    )
                )
            }
            out.sortedBy { it.time }
        }.getOrDefault(emptyList())

        val result = if (!is30Days) {
            val cutoff = nowMs - 24L * 3600L * 1000L
            rows.filter { it.time >= cutoff }.also {
                if (it.isNotEmpty()) {
                    cachedHistory24h = it
                    lastHistory24hMs = nowMs
                }
            }
        } else {
            // Downsample 30-day hourly to 6-hour buckets matching Klimanetz/RWTH density
            val bucketMs = 6L * 3600L * 1000L
            rows.groupBy { (it.time / bucketMs) * bucketMs }
                .entries
                .sortedBy { it.key }
                .map { (bucketTs, group) ->
                    HistoryEntry(
                        time = bucketTs,
                        temperature = group.mapNotNull { it.temperature }.takeIf { it.isNotEmpty() }?.average(),
                        humidity = group.mapNotNull { it.humidity }.takeIf { it.isNotEmpty() }?.average(),
                        pressure = group.mapNotNull { it.pressure }.takeIf { it.isNotEmpty() }?.average(),
                        windSpeed = group.mapNotNull { it.windSpeed }.takeIf { it.isNotEmpty() }?.average(),
                        solarRadiation = group.mapNotNull { it.solarRadiation }.takeIf { it.isNotEmpty() }?.average()
                    )
                }
                .also {
                    if (it.isNotEmpty()) {
                        cachedHistory30d = it
                        lastHistory30dMs = nowMs
                    }
                }
        }
        result
    }

    fun conditionLabelDe(condition: String?): String? = when (condition?.lowercase(Locale.US)) {
        "dry" -> "Trocken"
        "fog" -> "Nebel"
        "rain" -> "Regen"
        "sleet" -> "Schneeregen"
        "snow" -> "Schnee"
        "hail" -> "Hagel"
        "thunderstorm" -> "Gewitter"
        else -> null
    }
}

@Composable
internal fun SubtleDwdPill(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val pillColor = if (isDark) Color(0xFFFFB74D) else Color(DwdOrsbachApi.BADGE_COLOR)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = pillColor.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, pillColor.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = "DWD",
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = pillColor,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
        )
    }
}

@Composable
internal fun DwdOrsbachDetailSheet(
    station: DwdOrsbachStation,
    allStations: List<Sensor>,
    allAirQualityStations: List<LanuvAirQualityStation>,
    rwthPhysikStation: RwthPhysikStation?,
    referenceLocation: GeoPoint,
    onPinnedChanged: (String, Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var pinned by remember(station.name) {
        mutableStateOf(KlimaStore.pinnedStations(context).contains(station.name))
    }
    val distanceKm = remember(station, referenceLocation) {
        KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, station.lat, station.lon)
    }
    val stationDistrict = remember(station.lat, station.lon) {
        AachenDistricts.findDistrict(context, station.lat, station.lon)?.name
    }
    val climateSensor = remember(station, referenceLocation, pinned) {
        station.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude, isPinned = pinned)
    }
    val detailsScrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(detailsScrollState)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, DwdOrsbachApi.SOURCE_URL.toUri()).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                        shape = CircleShape,
                        color = cs.surfaceContainerHigh,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "DWD",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "DWD Open Data öffnen",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    FilledTonalIconToggleButton(
                        checked = pinned,
                        onCheckedChange = { newState ->
                            KlimaStore.setPinned(context, station.name, newState)
                            pinned = newState
                            onPinnedChanged(station.name, newState)
                        },
                        colors = IconButtonDefaults.filledTonalIconToggleButtonColors(
                            containerColor = cs.surfaceContainerHigh,
                            contentColor = cs.onSurfaceVariant,
                            checkedContainerColor = cs.primaryContainer,
                            checkedContentColor = cs.onPrimaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (pinned) "Pin entfernen" else "Station anpinnen"
                        )
                    }
                }
            }

            val subtitleLine = buildString {
                if (!stationDistrict.isNullOrBlank()) append("$stationDistrict · ")
                append("${String.format(Locale.GERMANY, "%.1f", distanceKm)} km · Station ${station.stationId} · ${station.altitudeM} m ü. NN")
            }
            Text(
                text = subtitleLine,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }

        StationClimateCardsSection(
            station = climateSensor,
            allStations = allStations,
            stationTrend = null,
            isStale = climateSensor.isStale(),
            showGustColumn = station.windGust != null,
            climateSourceLabel = "DWD Referenzstation (via Bright Sky)",
            windSourceLabel = "DWD 10-Min-Wind & Böen"
        )

        // Extra official DWD SYNOP metrics not available in municipal sensors
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DWD-Zusatzwerte (SYNOP)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    DwdOrsbachApi.conditionLabelDe(station.condition)?.let { cond ->
                        Surface(
                            shape = CircleShape,
                            color = cs.secondaryContainer
                        ) {
                            Text(
                                text = cond,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Cloud, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
                                Text("Bewölkung", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            }
                            Text(
                                text = station.cloudCoverPct?.let { "$it %" } ?: "–",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Sonne (1h): ${station.sunshine60Min?.let { "$it min" } ?: "–"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Visibility, contentDescription = null, tint = cs.primary, modifier = Modifier.size(14.dp))
                                Text("Sichtweite", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            }
                            Text(
                                text = station.visibilityM?.let { m ->
                                    if (m >= 1000) "${String.format(Locale.GERMANY, "%.1f", m / 1000.0)} km" else "$m m"
                                } ?: "–",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Regen (1h): ${station.precipitation60Mm?.let { String.format(Locale.GERMANY, "%.1f mm", it) } ?: "–"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    text = "Quelle: Deutscher Wetterdienst (DWD Open Data · Station 15000 Aachen-Orsbach) über Bright Sky API.",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        StationClimateHistoryCompareCard(
            primaryKey = station.compareKey,
            primaryName = station.name,
            primaryIsNrw = false,
            allStations = allStations,
            airQualityStations = allAirQualityStations,
            rwthPhysikStation = rwthPhysikStation,
            dwdOrsbachStation = station,
            detailsScrollState = detailsScrollState
        )
    }
}

// ---------------------------------------------------------------------------
// 2) AMTLICHE DWD-WETTERWARNUNGEN FÜR AACHEN (via Bright Sky /alerts)
// ---------------------------------------------------------------------------

data class DwdAlert(
    val id: String,
    val severity: String, // minor, moderate, severe, extreme
    val eventDe: String,
    val headlineDe: String,
    val descriptionDe: String,
    val instructionDe: String?,
    val onsetIso: String?,
    val expiresIso: String?
)

object DwdAlertsApi {
    const val SOURCE_URL = "https://www.dwd.de/DE/wetter/warnungen_gemeinden/warnWetter_node.html"
    private const val CACHE_TTL_MS = 5L * 60L * 1000L

    @Volatile
    private var cachedAlerts: List<DwdAlert>? = null

    @Volatile
    private var lastFetchedMs: Long = 0L

    suspend fun getAachenAlerts(forceRefresh: Boolean = false): List<DwdAlert> =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val prev = cachedAlerts
            if (!forceRefresh && prev != null && (nowMs - lastFetchedMs) < CACHE_TTL_MS) {
                return@withContext prev
            }
            val body = runCatching {
                DwdOrsbachApi.httpGetUtf8("https://api.brightsky.dev/alerts?lat=50.7753&lon=6.0839")
            }.getOrNull() ?: return@withContext prev.orEmpty()

            val parsed = runCatching {
                val arr = JSONObject(body).optJSONArray("alerts") ?: JSONArray()
                val list = ArrayList<DwdAlert>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val headline = o.optString("headline_de", "").ifBlank { o.optString("event_de", "Wetterwarnung") }
                    val desc = o.optString("description_de", "")
                    val instr = o.optString("instruction_de", "").takeIf { it.isNotBlank() && it != "null" }
                    list.add(
                        DwdAlert(
                            id = o.optString("id", "$i"),
                            severity = o.optString("severity", "minor").lowercase(Locale.US),
                            eventDe = o.optString("event_de", headline),
                            headlineDe = headline,
                            descriptionDe = desc,
                            instructionDe = instr,
                            onsetIso = o.optString("onset", "").takeIf { it.isNotBlank() && it != "null" },
                            expiresIso = o.optString("expires", "").takeIf { it.isNotBlank() && it != "null" }
                        )
                    )
                }
                list.sortedByDescending { severityRank(it.severity) }
            }.getOrDefault(emptyList())

            cachedAlerts = parsed
            lastFetchedMs = nowMs
            parsed
        }

    fun severityRank(severity: String): Int = when (severity.lowercase(Locale.US)) {
        "extreme" -> 4
        "severe" -> 3
        "moderate" -> 2
        "minor" -> 1
        else -> 0
    }

    fun severityColor(severity: String): Color = when (severity.lowercase(Locale.US)) {
        "extreme" -> Color(0xFF7B1FA2) // DWD Stufe 4 Violett
        "severe" -> Color(0xFFD32F2F)  // DWD Stufe 3 Rot
        "moderate" -> Color(0xFFEF6C00) // DWD Stufe 2 Orange
        else -> Color(0xFFF9A825)      // DWD Stufe 1 Gelb
    }

    fun severityLabelDe(severity: String): String = when (severity.lowercase(Locale.US)) {
        "extreme" -> "Stufe 4 · Extremes Unwetter"
        "severe" -> "Stufe 3 · Unwetterwarnung"
        "moderate" -> "Stufe 2 · Markantes Wetter"
        else -> "Stufe 1 · Wetterwarnung"
    }

    fun formatIsoRange(onsetIso: String?, expiresIso: String?): String {
        val inFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US)
        val outFmt = SimpleDateFormat("dd.MM., HH:mm", Locale.GERMANY).apply {
            timeZone = TimeZone.getTimeZone("Europe/Berlin")
        }
        val start = onsetIso?.let { runCatching { inFmt.parse(it)?.let(outFmt::format) }.getOrNull() }
        val end = expiresIso?.let { runCatching { inFmt.parse(it)?.let(outFmt::format) }.getOrNull() }
        return when {
            start != null && end != null -> "$start – $end Uhr"
            end != null -> "bis $end Uhr"
            start != null -> "ab $start Uhr"
            else -> ""
        }
    }
}

@Composable
internal fun DwdAlertMapBanner(
    alerts: List<DwdAlert>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val top = alerts.firstOrNull() ?: return
    val accent = DwdAlertsApi.severityColor(top.severity)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = 0.94f),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "DWD Wetterwarnung",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (alerts.size > 1) "${top.eventDe} (+${alerts.size - 1} weitere)" else top.headlineDe,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val range = DwdAlertsApi.formatIsoRange(top.onsetIso, top.expiresIso)
                Text(
                    text = listOfNotNull("Amtliche DWD-Warnung", range.takeIf { it.isNotBlank() }).joinToString(" · "),
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Details anzeigen",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
internal fun DwdAlertsDetailSheet(
    alerts: List<DwdAlert>
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Amtliche Wetterwarnungen",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Stadt & StädteRegion Aachen · Deutscher Wetterdienst (DWD)",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            Surface(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, DwdAlertsApi.SOURCE_URL.toUri()).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                },
                shape = CircleShape,
                color = cs.surfaceContainerHigh,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("DWD", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "DWD öffnen", tint = cs.onSurfaceVariant, modifier = Modifier.size(11.dp))
                }
            }
        }

        if (alerts.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Aktuell liegen für Aachen keine amtlichen Wetterwarnungen des Deutschen Wetterdienstes vor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            alerts.forEach { alert ->
                val accent = DwdAlertsApi.severityColor(alert.severity)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLow,
                    border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(shape = CircleShape, color = accent.copy(alpha = 0.18f)) {
                                Text(
                                    text = DwdAlertsApi.severityLabelDe(alert.severity),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = alert.headlineDe,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val range = DwdAlertsApi.formatIsoRange(alert.onsetIso, alert.expiresIso)
                        if (range.isNotBlank()) {
                            Text(
                                text = "Gültig: $range",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (alert.descriptionDe.isNotBlank()) {
                            Text(
                                text = alert.descriptionDe,
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurface
                            )
                        }
                        if (!alert.instructionDe.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = cs.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Handlungsempfehlung: ${alert.instructionDe}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3) DWD POLLENFLUG (Region 40 Rhein.-Westf. Tiefland) & UV-INDEX (DWD Open Data)
// ---------------------------------------------------------------------------

data class DwdPollenItem(
    val name: String,
    val today: String,
    val tomorrow: String,
    val dayAfter: String
) {
    val todaySeverity: Double
        get() = parseDwdPollenSeverity(today)
    val maxSeverity: Double
        get() = maxOf(parseDwdPollenSeverity(today), parseDwdPollenSeverity(tomorrow))
}

internal fun parseDwdPollenSeverity(raw: String): Double = when (raw.trim()) {
    "0" -> 0.0
    "0-1" -> 0.5
    "1" -> 1.0
    "1-2" -> 1.5
    "2" -> 2.0
    "2-3" -> 2.5
    "3" -> 3.0
    else -> 0.0
}

data class DwdPollenReport(
    val regionName: String,
    val lastUpdate: String,
    val items: List<DwdPollenItem>
)

data class DwdUvReport(
    val city: String,
    val forecastDay: String,
    val today: Int,
    val tomorrow: Int,
    val dayAfter: Int
)

data class DwdHealthSummary(
    val pollen: DwdPollenReport?,
    val uv: DwdUvReport?
)

object DwdHealthApi {
    const val POLLEN_SOURCE_URL = "https://www.dwd.de/DE/leistungen/gefahrenindizespollen/gefahrenindexpollen.html"
    const val UV_SOURCE_URL = "https://www.dwd.de/DE/leistungen/gefahrenindizesuvi/gefahrenindexuvi.html"
    private const val CACHE_TTL_MS = 30L * 60L * 1000L

    @Volatile
    private var cachedSummary: DwdHealthSummary? = null

    @Volatile
    private var lastFetchedMs: Long = 0L

    suspend fun getHealthSummary(forceRefresh: Boolean = false): DwdHealthSummary? =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val prev = cachedSummary
            if (!forceRefresh && prev != null && (nowMs - lastFetchedMs) < CACHE_TTL_MS) {
                return@withContext prev
            }

            val pollen = runCatching {
                val body = DwdOrsbachApi.httpGetUtf8("https://opendata.dwd.de/climate_environment/health/alerts/s31fg.json")
                val root = JSONObject(body)
                val lastUpdate = root.optString("last_update", "")
                val arr = root.optJSONArray("content") ?: JSONArray()
                var regionObj: JSONObject? = null
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (o.optInt("region_id") == 40 && o.optString("partregion_name", "").contains("Tiefland", ignoreCase = true)) {
                        regionObj = o
                        break
                    }
                }
                if (regionObj == null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        if (o.optInt("region_id") == 40) {
                            regionObj = o
                            break
                        }
                    }
                }
                val r = regionObj ?: return@runCatching null
                val pObj = r.optJSONObject("Pollen") ?: return@runCatching null
                val displayOrder = listOf(
                    "Hasel" to "Hasel",
                    "Erle" to "Erle",
                    "Esche" to "Esche",
                    "Birke" to "Birke",
                    "Graeser" to "Gräser",
                    "Roggen" to "Roggen",
                    "Beifuss" to "Beifuß",
                    "Ambrosia" to "Ambrosia"
                )
                val items = displayOrder.mapNotNull { (key, label) ->
                    val entry = pObj.optJSONObject(key) ?: return@mapNotNull null
                    DwdPollenItem(
                        name = label,
                        today = entry.optString("today", "0"),
                        tomorrow = entry.optString("tomorrow", "0"),
                        dayAfter = entry.optString("dayafter_to", "0")
                    )
                }
                DwdPollenReport(
                    regionName = r.optString("partregion_name", "Rhein.-Westf. Tiefland"),
                    lastUpdate = lastUpdate,
                    items = items
                )
            }.getOrNull()

            val uv = runCatching {
                val body = DwdOrsbachApi.httpGetUtf8("https://opendata.dwd.de/climate_environment/health/alerts/uvi.json")
                val root = JSONObject(body)
                val forecastDay = root.optString("forecast_day", "")
                val arr = root.optJSONArray("content") ?: JSONArray()
                val preferredCities = listOf("Aachen", "Bonn", "Köln", "Düsseldorf", "Hahn")
                var chosen: JSONObject? = null
                for (target in preferredCities) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        if (o.optString("city", "").equals(target, ignoreCase = true)) {
                            chosen = o
                            break
                        }
                    }
                    if (chosen != null) break
                }
                val c = chosen ?: return@runCatching null
                val fc = c.optJSONObject("forecast") ?: return@runCatching null
                DwdUvReport(
                    city = c.optString("city", "Bonn"),
                    forecastDay = forecastDay,
                    today = fc.optInt("today", 0),
                    tomorrow = fc.optInt("tomorrow", 0),
                    dayAfter = fc.optInt("dayafter_to", 0)
                )
            }.getOrNull()

            if (pollen == null && uv == null) return@withContext prev
            val summary = DwdHealthSummary(pollen = pollen ?: prev?.pollen, uv = uv ?: prev?.uv)
            cachedSummary = summary
            lastFetchedMs = nowMs
            summary
        }

    fun pollenLevelLabel(raw: String): String = when (raw.trim()) {
        "0" -> "keine"
        "0-1" -> "keine–gering"
        "1" -> "gering"
        "1-2" -> "gering–mittel"
        "2" -> "mittel"
        "2-3" -> "mittel–hoch"
        "3" -> "hoch"
        else -> raw
    }

    fun pollenColor(severity: Double): Color = when {
        severity >= 2.5 -> Color(0xFFD32F2F)
        severity >= 1.5 -> Color(0xFFEF6C00)
        severity >= 0.5 -> Color(0xFFF9A825)
        else -> Color(0xFF2E7D32)
    }

    fun uvLevelLabel(uvi: Int): String = when {
        uvi <= 2 -> "Niedrig"
        uvi <= 5 -> "Mäßig"
        uvi <= 7 -> "Hoch"
        uvi <= 10 -> "Sehr hoch"
        else -> "Extrem"
    }

    fun uvColor(uvi: Int): Color = when {
        uvi <= 2 -> Color(0xFF2E7D32)
        uvi <= 5 -> Color(0xFFF9A825)
        uvi <= 7 -> Color(0xFFEF6C00)
        uvi <= 10 -> Color(0xFFD32F2F)
        else -> Color(0xFF7B1FA2)
    }
}

@Composable
internal fun DwdPollenUvOverviewCard(
    health: DwdHealthSummary
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var expandedPollen by remember { mutableStateOf(false) }

    val pollen = health.pollen
    val uv = health.uv
    val activePollen = remember(pollen) {
        pollen?.items?.filter { it.maxSeverity > 0.0 }?.sortedByDescending { it.maxSeverity }.orEmpty()
    }
    val maxPollenToday = remember(pollen) {
        pollen?.items?.maxOfOrNull { it.todaySeverity } ?: 0.0
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cs.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Eco, contentDescription = null, tint = cs.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Pollenflug & UV-Index",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    SubtleDwdPill()
                }
                Surface(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, DwdHealthApi.POLLEN_SOURCE_URL.toUri()).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            )
                        }
                    },
                    shape = CircleShape,
                    color = cs.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("DWD", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "DWD öffnen", tint = cs.onSurfaceVariant, modifier = Modifier.size(10.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (pollen != null) {
                    val pColor = DwdHealthApi.pollenColor(maxPollenToday)
                    Surface(
                        onClick = { expandedPollen = !expandedPollen },
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Pollenflug", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                Icon(
                                    imageVector = if (expandedPollen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Details",
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (activePollen.isEmpty()) "Keine Belastung" else activePollen.take(2).joinToString(", ") { it.name },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = pColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activePollen.isEmpty()) "Alle 8 Pollenarten: 0" else "Heute bis ${DwdHealthApi.pollenLevelLabel(activePollen.first().today)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (uv != null) {
                    val uColor = DwdHealthApi.uvColor(uv.today)
                    Surface(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, DwdHealthApi.UV_SOURCE_URL.toUri()).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.WbSunny, contentDescription = null, tint = uColor, modifier = Modifier.size(13.dp))
                                Text("UV-Index", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                            }
                            Text(
                                text = "UV ${uv.today} · ${DwdHealthApi.uvLevelLabel(uv.today)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = uColor,
                                maxLines = 1
                            )
                            Text(
                                text = "Mo ${uv.tomorrow} · Üb ${uv.dayAfter} (Ref. ${uv.city})",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = expandedPollen && pollen != null) {
                if (pollen != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Pollenart", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant, modifier = Modifier.weight(1.3f))
                                Text("Heute", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                                Text("Morgen", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f))
                            }
                            pollen.items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1.3f))
                                    Text(
                                        text = DwdHealthApi.pollenLevelLabel(item.today),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DwdHealthApi.pollenColor(parseDwdPollenSeverity(item.today)),
                                        fontWeight = if (item.todaySeverity > 0.0) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = DwdHealthApi.pollenLevelLabel(item.tomorrow),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DwdHealthApi.pollenColor(parseDwdPollenSeverity(item.tomorrow)),
                                        fontWeight = if (parseDwdPollenSeverity(item.tomorrow) > 0.0) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            Text(
                                text = "Region: ${pollen.regionName} · Stand: ${pollen.lastUpdate} · Quelle: DWD Open Data",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4) REGENRADAR-LAYER (RainViewer Live Radar Tiles + Playback Control)
// ---------------------------------------------------------------------------

data class RainRadarFrame(
    val timestampSec: Long,
    val host: String,
    val path: String
) {
    fun formatLocalTime(): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.GERMANY).apply {
            timeZone = TimeZone.getTimeZone("Europe/Berlin")
        }
        return fmt.format(Date(timestampSec * 1000L))
    }
}

object RainRadarApi {
    const val SOURCE_URL = "https://www.rainviewer.com/"
    private const val CACHE_TTL_MS = 5L * 60L * 1000L

    @Volatile
    private var cachedFrames: List<RainRadarFrame>? = null

    @Volatile
    private var lastFetchedMs: Long = 0L

    suspend fun getRadarFrames(forceRefresh: Boolean = false): List<RainRadarFrame> =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val prev = cachedFrames
            if (!forceRefresh && prev != null && (nowMs - lastFetchedMs) < CACHE_TTL_MS) {
                return@withContext prev
            }
            val body = runCatching {
                DwdOrsbachApi.httpGetUtf8("https://api.rainviewer.com/public/weather-maps.json")
            }.getOrNull() ?: return@withContext prev.orEmpty()

            val frames = runCatching {
                val root = JSONObject(body)
                val host = root.optString("host", "https://tilecache.rainviewer.com")
                val radar = root.optJSONObject("radar") ?: return@runCatching emptyList()
                val past = radar.optJSONArray("past") ?: JSONArray()
                val out = ArrayList<RainRadarFrame>(past.length())
                for (i in 0 until past.length()) {
                    val o = past.optJSONObject(i) ?: continue
                    val ts = o.optLong("time", 0L)
                    val path = o.optString("path", "")
                    if (ts > 0L && path.isNotBlank()) {
                        out.add(RainRadarFrame(timestampSec = ts, host = host, path = path))
                    }
                }
                out
            }.getOrDefault(emptyList())

            if (frames.isNotEmpty()) {
                cachedFrames = frames
                lastFetchedMs = nowMs
            }
            frames.ifEmpty { prev.orEmpty() }
        }

    const val MAX_SUPPORTED_ZOOM = 7
    const val TILE_SIZE_PX = 512

    suspend fun fetchRadarTile(frame: RainRadarFrame, z: Int, x: Int, y: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            val safeZ = z.coerceIn(1, MAX_SUPPORTED_ZOOM)
            // Color scheme 2 (Universal Blue), smooth=1, snow=1 at 512x512 resolution
            val url = "${frame.host}${frame.path}/$TILE_SIZE_PX/$safeZ/$x/$y/2/1_1.png"
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("User-Agent", "KlimaAachenApp/1.3")
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching null
                    conn.inputStream.use { BitmapFactory.decodeStream(it) }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }

    fun createTileSource(frame: RainRadarFrame): OnlineTileSourceBase =
        object : OnlineTileSourceBase(
            "RainViewer_${frame.timestampSec}",
            1,
            MAX_SUPPORTED_ZOOM,
            TILE_SIZE_PX,
            ".png",
            arrayOf(frame.host)
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val z = MapTileIndex.getZoom(pMapTileIndex).coerceIn(1, MAX_SUPPORTED_ZOOM)
                val x = MapTileIndex.getX(pMapTileIndex)
                val y = MapTileIndex.getY(pMapTileIndex)
                return "${frame.host}${frame.path}/$TILE_SIZE_PX/$z/$x/$y/2/1_1.png"
            }
        }
}

/**
 * Custom RainViewer radar overlay that fetches 512x512 tiles capped at RainViewer's
 * maximum free public API zoom (z=7) and smoothly overscales them to any higher map zoom
 * (z=8..19) using exact Web-Mercator bounds, preventing RainViewer's "zoom level not supported" tile.
 */
internal class RainRadarOverlay : Overlay() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tileCache = object : LruCache<String, Bitmap>(72) {}
    private val inFlight = Collections.synchronizedSet(HashSet<String>())
    private val failedKeys = Collections.synchronizedSet(HashSet<String>())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        alpha = 185
    }
    private val nwPx = Point()
    private val sePx = Point()
    private val dstRect = RectF()

    @Volatile
    private var activeFrame: RainRadarFrame? = null

    fun update(enabled: Boolean, frame: RainRadarFrame?) {
        isEnabled = enabled && frame != null
        activeFrame = frame
    }

    fun clear() {
        isEnabled = false
        activeFrame = null
        scope.cancel()
        tileCache.evictAll()
        inFlight.clear()
        failedKeys.clear()
    }

    private fun lonToTileX(lon: Double, z: Int): Int {
        val n = 2.0.pow(z)
        return floor((lon + 180.0) / 360.0 * n).toInt().coerceIn(0, (1 shl z) - 1)
    }

    private fun latToTileY(lat: Double, z: Int): Int {
        val clampedLat = lat.coerceIn(-85.0511, 85.0511)
        val latRad = Math.toRadians(clampedLat)
        val n = 2.0.pow(z)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n
        return floor(y).toInt().coerceIn(0, (1 shl z) - 1)
    }

    private fun tileXToLon(x: Int, z: Int): Double = x.toDouble() / 2.0.pow(z) * 360.0 - 180.0

    private fun tileYToLat(y: Int, z: Int): Double {
        val n = PI - 2.0 * PI * y.toDouble() / 2.0.pow(z)
        return Math.toDegrees(atan(sinh(n)))
    }

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (shadow || !isEnabled) return
        val frame = activeFrame ?: return

        val z = floor(mapView.zoomLevelDouble).toInt().coerceIn(1, RainRadarApi.MAX_SUPPORTED_ZOOM)
        val bbox = mapView.boundingBox
        val xMin = lonToTileX(bbox.lonWest, z)
        val xMax = lonToTileX(bbox.lonEast, z)
        val yMin = latToTileY(bbox.latNorth, z)
        val yMax = latToTileY(bbox.latSouth, z)

        val proj = mapView.projection
        for (tx in xMin..xMax) {
            for (ty in yMin..yMax) {
                val key = "${frame.path}/$z/$tx/$ty"
                val bmp = tileCache.get(key)
                if (bmp != null && !bmp.isRecycled) {
                    val latN = tileYToLat(ty, z)
                    val latS = tileYToLat(ty + 1, z)
                    val lonW = tileXToLon(tx, z)
                    val lonE = tileXToLon(tx + 1, z)
                    proj.toPixels(GeoPoint(latN, lonW), nwPx)
                    proj.toPixels(GeoPoint(latS, lonE), sePx)
                    dstRect.set(nwPx.x.toFloat(), nwPx.y.toFloat(), sePx.x.toFloat(), sePx.y.toFloat())
                    canvas.drawBitmap(bmp, null, dstRect, paint)
                } else if (!failedKeys.contains(key) && inFlight.add(key)) {
                    scope.launch {
                        try {
                            val fetched = RainRadarApi.fetchRadarTile(frame, z, tx, ty)
                            if (fetched != null) {
                                tileCache.put(key, fetched)
                                mapView.postInvalidate()
                            } else {
                                failedKeys.add(key)
                            }
                        } finally {
                            inFlight.remove(key)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RainRadarControlBar(
    frames: List<RainRadarFrame>,
    currentIndex: Int,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (frames.isEmpty()) return
    val safeIdx = currentIndex.coerceIn(0, frames.lastIndex)
    val frame = frames[safeIdx]
    val cs = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.95f),
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Radar abspielen",
                    tint = cs.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = { onSelectIndex((safeIdx - 1).coerceAtLeast(0)) },
                enabled = safeIdx > 0,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Zurück",
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.Radar, contentDescription = null, tint = Color(0xFF1E88E5), modifier = Modifier.size(13.dp))
                    Text(
                        text = "Radar ${frame.formatLocalTime()} Uhr",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                }
                Text(
                    text = "RainViewer · ${safeIdx + 1}/${frames.size}",
                    fontSize = 9.5.sp,
                    lineHeight = 11.sp,
                    color = cs.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { onSelectIndex((safeIdx + 1).coerceAtMost(frames.lastIndex)) },
                enabled = safeIdx < frames.lastIndex,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Vor",
                    modifier = Modifier.size(18.dp)
                )
            }
            TextButton(
                onClick = onClose,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                modifier = Modifier.height(28.dp)
            ) {
                Text("Aus", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
