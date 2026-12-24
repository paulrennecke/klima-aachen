package de.paulrennecke.klimaaachen

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.osmdroid.util.GeoPoint
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Live meteorological station at RWTH Aachen Physics Center (Campus Melaten, III. Physikalisches Institut A).
 * Public live page: https://wetterstation.physik.rwth-aachen.de/aktuelle_daten.php
 */
data class RwthPhysikStation(
    val name: String = RwthPhysikApi.STATION_NAME,
    val lat: Double = RwthPhysikApi.LAT,
    val lon: Double = RwthPhysikApi.LON,
    val altitudeM: Int = RwthPhysikApi.ALTITUDE_M,
    val observedAtText: String = "",
    val observedAtIsoUtc: String = "",
    val temperature: Double? = null,
    val humidity: Double? = null,
    val pressureLocal: Double? = null,
    val pressureSeaLevel: Double? = null,
    val windSpeed: Double? = null,
    val windDirDeg: Double? = null,
    val rainCurrentMm: Double? = null,
    val rainIntensityMmH: Double? = null
) {
    val compareKey: String
        get() = RwthPhysikApi.COMPARE_KEY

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
        pressure = pressureLocal ?: pressureSeaLevel,
        windSpeed = windSpeed,
        windSpeedDesc = LanuvApi.beaufortDescriptionDe(windSpeed),
        windSpeedMin = null,
        gust = null,
        windDir = LanuvApi.germanCompassLabel(windDirDeg),
        windDirDeg = windDirDeg,
        solarRadiation = null,
        observedAtHelix = observedAtIsoUtc,
        observedAtWind = observedAtIsoUtc,
        isPinned = isPinned,
        rainMm = rainCurrentMm
    )
}

object RwthPhysikApi {
    const val STATION_NAME = "RWTH Physikzentrum"
    const val COMPARE_KEY = "rwth:physik"
    const val SOURCE_URL = "https://wetterstation.physik.rwth-aachen.de/aktuelle_daten.php"
    private const val BASE_URL = "https://wetterstation.physik.rwth-aachen.de/"
    // 50°46.890' N, 6°2.927' E (Otto-Blumenthal-Straße / Campus Melaten, 236m ü. NN)
    const val LAT = 50.7815
    const val LON = 6.04878
    const val ALTITUDE_M = 236
    const val BADGE_COLOR = 0xFF00549F.toInt() // RWTH Blue

    private const val CURRENT_CACHE_TTL_MS = 3L * 60L * 1000L
    private const val HISTORY_CACHE_TTL_MS = 10L * 60L * 1000L

    @Volatile
    private var cachedStation: RwthPhysikStation? = null

    @Volatile
    private var lastFetchedMs: Long = 0L

    @Volatile
    private var cachedHourly30d: List<HistoryEntry>? = null

    @Volatile
    private var lastHistoryFetchedMs: Long = 0L

    private val dateUtcPointRegex = Regex(
        """\[Date\.UTC\((\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+),\s*(\d+)\),\s*(-?[\d.]+)\]"""
    )

    private fun httpGetLatin1(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "KlimaAachenApp/1.2")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.ISO_8859_1).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun getCurrentStation(forceRefresh: Boolean = false): RwthPhysikStation? =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val prev = cachedStation
            if (!forceRefresh && prev != null && (nowMs - lastFetchedMs) < CURRENT_CACHE_TTL_MS) {
                return@withContext prev
            }

            val html = runCatching { httpGetLatin1(SOURCE_URL) }.getOrNull() ?: return@withContext prev
            val parsed = parseCurrentHtml(html) ?: return@withContext prev
            cachedStation = parsed
            lastFetchedMs = nowMs
            parsed
        }

    internal fun parseCurrentHtml(html: String): RwthPhysikStation? {
        fun findDouble(pattern: String): Double? {
            val m = Regex(pattern, RegexOption.IGNORE_CASE).find(html) ?: return null
            return m.groupValues[1].replace(",", ".").toDoubleOrNull()
        }

        val temp = findDouble("""Temperatur:\s*(-?[\d.,]+)\s*(?:&deg;|°)C""")
        val windDir = findDouble("""Windrichtung:\s*(-?[\d.,]+)\s*(?:&deg;|°)""")
        val windSpeed = findDouble("""Windgeschwindigkeit:\s*(-?[\d.,]+)\s*m/s""")
        val humidity = findDouble("""rel\.\s*Luftfeuchte:\s*(-?[\d.,]+)\s*%""")
        val pressureMatch = Regex(
            """Luftdruck:\s*(-?[\d.,]+)\s*hPa(?:\s*\((-?[\d.,]+)\s*hPa\s+auf\s+NN\))?""",
            RegexOption.IGNORE_CASE
        ).find(html)
        val pressureLocal = pressureMatch?.groupValues?.getOrNull(1)?.replace(",", ".")?.toDoubleOrNull()
        val pressureSea = pressureMatch?.groupValues?.getOrNull(2)?.takeIf { it.isNotBlank() }?.replace(",", ".")?.toDoubleOrNull()
        val rainCurrent = findDouble("""aktueller\s+Niederschlag:\s*(-?[\d.,]+)\s*mm""")
        val rainIntensity = findDouble("""Niederschlagsintensit(?:&auml;|ä)t:\s*(-?[\d.,]+)\s*mm/h""")

        if (temp == null && humidity == null && windSpeed == null && pressureLocal == null) {
            return null
        }

        val dateMatch = Regex("""(\d{2}\.\d{2}\.\d{4}),\s*(\d{2}:\d{2})\s*Uhr""").find(html)
        val observedText = dateMatch?.let { "${it.groupValues[1]}, ${it.groupValues[2]} Uhr" } ?: ""
        val observedIso = dateMatch?.let { m ->
            runCatching {
                val parsedDate = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMANY).apply {
                    timeZone = TimeZone.getTimeZone("Europe/Berlin")
                }.parse("${m.groupValues[1]} ${m.groupValues[2]}")
                parsedDate?.let {
                    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }.format(it)
                }
            }.getOrNull()
        } ?: ""

        return RwthPhysikStation(
            observedAtText = observedText,
            observedAtIsoUtc = observedIso,
            temperature = temp,
            humidity = humidity,
            pressureLocal = pressureLocal,
            pressureSeaLevel = pressureSea,
            windSpeed = windSpeed,
            windDirDeg = windDir,
            rainCurrentMm = rainCurrent,
            rainIntensityMmH = rainIntensity
        )
    }

    private fun parseHighchartsPoints(html: String): Map<Long, Double> {
        val out = LinkedHashMap<Long, Double>()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        dateUtcPointRegex.findAll(html).forEach { m ->
            val y = m.groupValues[1].toIntOrNull() ?: return@forEach
            val monthZeroBased = m.groupValues[2].toIntOrNull() ?: return@forEach
            val d = m.groupValues[3].toIntOrNull() ?: return@forEach
            val h = m.groupValues[4].toIntOrNull() ?: return@forEach
            val min = m.groupValues[5].toIntOrNull() ?: return@forEach
            val s = m.groupValues[6].toIntOrNull() ?: return@forEach
            val v = m.groupValues[7].toDoubleOrNull() ?: return@forEach
            cal.clear()
            cal.set(y, monthZeroBased, d, h, min, s)
            val ts = cal.timeInMillis
            out[ts] = v
        }
        return out
    }

    suspend fun getHistoryEntries(is30Days: Boolean): List<HistoryEntry> = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        var hourly = cachedHourly30d
        if (hourly == null || (nowMs - lastHistoryFetchedMs) >= HISTORY_CACHE_TTL_MS) {
            val (tempHtml, humHtml, presHtml, windHtml) = coroutineScope {
                val tDef = async { runCatching { httpGetLatin1("${BASE_URL}letzten_30_tage_temperatur.php") }.getOrNull() }
                val hDef = async { runCatching { httpGetLatin1("${BASE_URL}letzten_30_tage_luftfeuchte.php") }.getOrNull() }
                val pDef = async { runCatching { httpGetLatin1("${BASE_URL}letzten_30_tage_luftdruck.php") }.getOrNull() }
                val wDef = async { runCatching { httpGetLatin1("${BASE_URL}letzten_30_tage_wind.php") }.getOrNull() }
                listOf(tDef.await(), hDef.await(), pDef.await(), wDef.await())
            }
            val tempMap = tempHtml?.let { parseHighchartsPoints(it) }.orEmpty()
            val humMap = humHtml?.let { parseHighchartsPoints(it) }.orEmpty()
            val presMap = presHtml?.let { parseHighchartsPoints(it) }.orEmpty()
            val windMap = windHtml?.let { parseHighchartsPoints(it) }.orEmpty()

            val allTimes = LinkedHashSet<Long>().apply {
                addAll(tempMap.keys)
                addAll(humMap.keys)
                addAll(presMap.keys)
                addAll(windMap.keys)
            }.sorted()

            if (allTimes.isNotEmpty()) {
                hourly = allTimes.map { ts ->
                    HistoryEntry(
                        time = ts,
                        temperature = tempMap[ts],
                        humidity = humMap[ts],
                        pressure = presMap[ts],
                        windSpeed = windMap[ts]
                    )
                }
                cachedHourly30d = hourly
                lastHistoryFetchedMs = nowMs
            }
        }

        val rows = hourly.orEmpty()
        if (rows.isEmpty()) return@withContext emptyList()

        if (!is30Days) {
            val cutoff = (rows.lastOrNull()?.time ?: nowMs) - 24L * 3600L * 1000L
            rows.filter { it.time >= cutoff }
        } else {
            val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            rows.groupBy { dayFmt.format(Date(it.time)) }
                .entries
                .sortedBy { it.key }
                .mapNotNull { (dayKey, dayRows) ->
                    val dayMs = runCatching { dayFmt.parse(dayKey)?.time }.getOrNull() ?: return@mapNotNull null
                    val temps = dayRows.mapNotNull { it.temperature }
                    val hums = dayRows.mapNotNull { it.humidity }
                    val press = dayRows.mapNotNull { it.pressure }
                    val winds = dayRows.mapNotNull { it.windSpeed }
                    HistoryEntry(
                        time = dayMs,
                        temperature = temps.takeIf { it.isNotEmpty() }?.average(),
                        tempMin = temps.minOrNull(),
                        tempMax = temps.maxOrNull(),
                        humidity = hums.takeIf { it.isNotEmpty() }?.average(),
                        pressure = press.takeIf { it.isNotEmpty() }?.average(),
                        windSpeed = winds.takeIf { it.isNotEmpty() }?.average()
                    )
                }
        }
    }
}

@Composable
internal fun SubtleRwthPill(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val pillColor = if (isDark) Color(0xFF64B5F6) else Color(RwthPhysikApi.BADGE_COLOR)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = pillColor.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, pillColor.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = "RWTH",
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = pillColor,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
        )
    }
}

@Composable
internal fun RwthPhysikDetailSheet(
    station: RwthPhysikStation,
    allStations: List<Sensor>,
    allAirQualityStations: List<LanuvAirQualityStation>,
    dwdOrsbachStation: DwdOrsbachStation? = null,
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
        // Header matching StationDetails & AirQualityDetailSheet + RWTH source link + Pin toggle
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
                                    Intent(Intent.ACTION_VIEW, RwthPhysikApi.SOURCE_URL.toUri()).apply {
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
                                text = "RWTH",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "wetterstation.physik.rwth-aachen.de öffnen",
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
                        shapes = IconButtonDefaults.toggleableShapes(),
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
                append("${String.format(Locale.GERMANY, "%.1f", distanceKm)} km entfernt · Campus Melaten · ${station.altitudeM} m ü. NN")
            }
            Text(
                text = subtitleLine,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }

        // Standard climate & wind cards identical to Klimanetz & LANUK NRW
        StationClimateCardsSection(
            station = climateSensor,
            allStations = allStations,
            stationTrend = null,
            isStale = climateSensor.isStale(),
            showGustColumn = false,
            climateSourceLabel = "RWTH III. Physikalisches Institut A",
            windSourceLabel = "Windmessung (RWTH Physikzentrum)"
        )

        // Extra measurements unique to RWTH Physikzentrum: live rainfall, rain intensity & sea-level pressure
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Niederschlag & Luftdruck (NN)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WaterDrop,
                                    contentDescription = null,
                                    tint = Color(0xFF1E88E5),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Niederschlag",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Text(
                                text = station.rainCurrentMm?.let {
                                    "${String.format(Locale.GERMANY, "%.1f", it)} mm"
                                } ?: "–",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                            Text(
                                text = "Intensität: ${station.rainIntensityMmH?.let { String.format(Locale.GERMANY, "%.1f", it) } ?: "–"} mm/h",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Luftdruck (NN)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Text(
                                text = station.pressureSeaLevel?.let {
                                    "${String.format(Locale.GERMANY, "%.1f", it)} hPa"
                                } ?: "–",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = cs.onSurface
                            )
                            Text(
                                text = "Lokal (${station.altitudeM} m): ${station.pressureLocal?.let { String.format(Locale.GERMANY, "%.1f", it) } ?: "–"} hPa",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (station.observedAtText.isNotBlank()) {
                    Text(
                        text = "Stand: ${station.observedAtText} · Quelle: wetterstation.physik.rwth-aachen.de",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        // Full 24h & 30d interactive history + multi-station comparison chart
        StationClimateHistoryCompareCard(
            primaryKey = station.compareKey,
            primaryName = station.name,
            primaryIsNrw = false,
            allStations = allStations,
            airQualityStations = allAirQualityStations,
            rwthPhysikStation = station,
            dwdOrsbachStation = dwdOrsbachStation,
            detailsScrollState = detailsScrollState
        )
    }
}
