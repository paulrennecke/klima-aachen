package de.paulrennecke.klimaaachen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class MapTimelineRange(
    val shortLabel: String,
    val fullLabel: String
) {
    HOURS_24("24h", "Letzte 24 Stunden"),
    DAYS_30("30 T", "Letzte 30 Tage")
}

internal data class MapTimelineDataset(
    val range: MapTimelineRange,
    val timestamps: List<Long>,
    val klimanetzByStation: Map<String, List<HistoryEntry>>,
    val nrwByKey: Map<Int, List<HistoryEntry>>,
    val dwdEntries: List<HistoryEntry>,
    val rwthEntries: List<HistoryEntry>
) {
    val is30Days: Boolean get() = range == MapTimelineRange.DAYS_30
}

internal object MapTimelineRepository {
    suspend fun loadDataset(
        range: MapTimelineRange,
        nrwStations: List<LanuvAirQualityStation>,
        includeKlimanetz: Boolean,
        includeNrw: Boolean,
        includeDwd: Boolean,
        includeRwth: Boolean
    ): MapTimelineDataset = coroutineScope {
        val is30Days = range == MapTimelineRange.DAYS_30
        val klimaDef = async {
            if (includeKlimanetz) runCatching { KlimaApi.getAllStationsHistory(is30Days) }.getOrDefault(emptyMap())
            else emptyMap()
        }
        val dwdDef = async {
            if (includeDwd) runCatching { DwdOrsbachApi.getHistoryEntries(is30Days) }.getOrDefault(emptyList())
            else emptyList()
        }
        val rwthDef = async {
            if (includeRwth) runCatching { RwthPhysikApi.getHistoryEntries(is30Days) }.getOrDefault(emptyList())
            else emptyList()
        }
        val nrwDefs = if (includeNrw) {
            nrwStations.filter { !it.isPassiveSampler }.map { st ->
                st.key to async {
                    runCatching { LanuvApi.getClimateHistoryEntries(st.key, is30Days) }.getOrDefault(emptyList())
                }
            }
        } else {
            emptyList()
        }

        val klimaMap = klimaDef.await()
        val dwdList = dwdDef.await()
        val rwthList = rwthDef.await()
        val nrwMap = nrwDefs.associate { (k, d) -> k to d.await() }.filterValues { it.isNotEmpty() }

        // Build clean canonical timeline buckets across all available sources
        val bucketSet = sortedSetOf<Long>()
        fun addNormalized(entries: List<HistoryEntry>) {
            entries.forEach { e ->
                val normalized = if (is30Days) {
                    normalizeUtcDayMs(e.time)
                } else {
                    normalizeHourMs(e.time)
                }
                bucketSet.add(normalized)
            }
        }
        klimaMap.values.forEach { addNormalized(it) }
        nrwMap.values.forEach { addNormalized(it) }
        addNormalized(dwdList)
        addNormalized(rwthList)

        val nowMs = System.currentTimeMillis()
        val minAllowed = if (is30Days) {
            nowMs - 31L * 24L * 3600_000L
        } else {
            nowMs - 25L * 3600_000L
        }
        val timestamps = bucketSet.filter { it in minAllowed..(nowMs + 3600_000L) }

        MapTimelineDataset(
            range = range,
            timestamps = timestamps,
            klimanetzByStation = klimaMap,
            nrwByKey = nrwMap,
            dwdEntries = dwdList,
            rwthEntries = rwthList
        )
    }

    private fun normalizeHourMs(timeMs: Long): Long =
        ((timeMs + 1_800_000L) / 3_600_000L) * 3_600_000L

    private fun normalizeUtcDayMs(timeMs: Long): Long =
        (timeMs / 86_400_000L) * 86_400_000L

    fun findEntryNear(entries: List<HistoryEntry>?, targetMs: Long, is30Days: Boolean): HistoryEntry? {
        if (entries.isNullOrEmpty()) return null
        val maxToleranceMs = if (is30Days) 14L * 3_600_000L else 45L * 60_000L
        var best: HistoryEntry? = null
        var bestDiff = Long.MAX_VALUE
        for (e in entries) {
            val diff = abs(e.time - targetMs)
            if (diff < bestDiff) {
                bestDiff = diff
                best = e
            }
        }
        return if (bestDiff <= maxToleranceMs) best else null
    }

    fun projectSensor(station: Sensor, entry: HistoryEntry?): Sensor {
        if (entry == null) {
            return station.copy(
                temperature = null,
                tempMin = null,
                tempMax = null,
                humidity = null,
                pressure = null,
                windSpeed = null,
                windSpeedMin = null,
                gust = null,
                windGust3s = null,
                windDirDeg = null,
                solarRadiation = null,
                observedAtHelix = "",
                observedAtWind = "",
                pm10 = null,
                pm25 = null,
                no2 = null,
                rainMm = null
            )
        }
        return station.copy(
            temperature = entry.temperature,
            tempMin = entry.tempMin ?: entry.temperature,
            tempMax = entry.tempMax ?: entry.temperature,
            humidity = entry.humidity,
            pressure = entry.pressure,
            windSpeed = entry.windSpeed,
            windSpeedDesc = LanuvApi.beaufortDescriptionDe(entry.windSpeed),
            gust = entry.gust,
            windGust3s = null,
            windDirDeg = entry.windDirDeg,
            windDir = LanuvApi.germanCompassLabel(entry.windDirDeg),
            solarRadiation = entry.solarRadiation,
            observedAtHelix = "",
            observedAtWind = "",
            pm10 = entry.pm10,
            pm25 = entry.pm25,
            no2 = entry.no2,
            rainMm = entry.rainMm
        )
    }

    fun projectNrwStation(station: LanuvAirQualityStation, entry: HistoryEntry?, targetMs: Long): LanuvAirQualityStation {
        if (station.isPassiveSampler) return station.copy(latestReadings = emptyMap(), rain24hSum = null)
        val mezStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("GMT+1")
        }.format(Date(targetMs))

        val readings = LinkedHashMap<LanuvMetricType, LanuvReading>()
        fun put(metric: LanuvMetricType, v: Double?) {
            if (v == null) return
            val disp = if (metric.minDecimals > 0) {
                String.format(Locale.GERMANY, "%.${metric.minDecimals}f", v)
            } else {
                String.format(Locale.GERMANY, "%.0f", v)
            }
            readings[metric] = LanuvReading(metric, v, disp, false, mezStr)
        }
        if (entry != null) {
            put(LanuvMetricType.TEMP, entry.temperature)
            put(LanuvMetricType.HUMIDITY, entry.humidity)
            put(LanuvMetricType.PRESSURE, entry.pressure)
            put(LanuvMetricType.WIND, entry.windSpeed)
            put(LanuvMetricType.WIND_DIR, entry.windDirDeg)
            put(LanuvMetricType.RADIATION, entry.solarRadiation)
            put(LanuvMetricType.RAIN, entry.rainMm)
            put(LanuvMetricType.PM10, entry.pm10)
            put(LanuvMetricType.PM25, entry.pm25)
            put(LanuvMetricType.NO2, entry.no2)
        }
        return station.copy(
            latestReadings = readings,
            rain24hSum = entry?.rainMm
        )
    }

    fun projectDwdStation(station: DwdOrsbachStation, entry: HistoryEntry?): DwdOrsbachStation {
        return station.copy(
            observedAtIsoUtc = "",
            temperature = entry?.temperature,
            dewPoint = calculateDewPointC(entry?.temperature, entry?.humidity),
            humidity = entry?.humidity,
            pressureMsl = entry?.pressure,
            windSpeed = entry?.windSpeed,
            windGust = entry?.gust,
            windDirDeg = entry?.windDirDeg,
            precipitation60Mm = entry?.rainMm,
            precipitation10Mm = null,
            solarWm2 = entry?.solarRadiation
        )
    }

    fun projectRwthStation(station: RwthPhysikStation, entry: HistoryEntry?): RwthPhysikStation {
        return station.copy(
            observedAtIsoUtc = "",
            temperature = entry?.temperature,
            humidity = entry?.humidity,
            pressureLocal = entry?.pressure,
            pressureSeaLevel = entry?.pressure,
            windSpeed = entry?.windSpeed,
            rainCurrentMm = entry?.rainMm,
            rainIntensityMmH = null
        )
    }

    fun formatTimelineLabel(timeMs: Long, is30Days: Boolean): String {
        if (is30Days) {
            val fmt = SimpleDateFormat("EE, dd.MM.yyyy", Locale.GERMANY).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return "${fmt.format(Date(timeMs))} · Ø Tag"
        }
        val berlin = TimeZone.getTimeZone("Europe/Berlin")
        val nowCal = Calendar.getInstance(berlin)
        val targetCal = Calendar.getInstance(berlin).apply { timeInMillis = timeMs }
        val timeStr = SimpleDateFormat("HH:mm 'Uhr'", Locale.GERMANY).apply { timeZone = berlin }.format(Date(timeMs))
        val dayPrefix = when {
            nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
                nowCal.get(Calendar.DAY_OF_YEAR) == targetCal.get(Calendar.DAY_OF_YEAR) -> "Heute"
            nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR) &&
                nowCal.get(Calendar.DAY_OF_YEAR) - targetCal.get(Calendar.DAY_OF_YEAR) == 1 -> "Gestern"
            else -> SimpleDateFormat("dd.MM.", Locale.GERMANY).apply { timeZone = berlin }.format(Date(timeMs))
        }
        return "$dayPrefix, $timeStr"
    }

    fun formatShortHeaderLabel(timeMs: Long, is30Days: Boolean): String {
        return if (is30Days) {
            SimpleDateFormat("dd.MM.", Locale.GERMANY).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(timeMs))
        } else {
            SimpleDateFormat("HH:mm 'Uhr'", Locale.GERMANY).apply {
                timeZone = TimeZone.getTimeZone("Europe/Berlin")
            }.format(Date(timeMs))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MapTimelineControlBar(
    range: MapTimelineRange,
    timestamps: List<Long>,
    selectedIndex: Int,
    isLive: Boolean,
    isLoading: Boolean,
    isPlaying: Boolean,
    onSelectRange: (MapTimelineRange) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val maxIdx = timestamps.size // index == timestamps.size means "Live"
    val safeIdx = selectedIndex.coerceIn(0, maxIdx)
    val selectedMs = if (isLive || timestamps.isEmpty()) null else timestamps.getOrNull(safeIdx)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerHigh.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onTogglePlay,
                    enabled = timestamps.isNotEmpty() && !isLoading,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Zeitstrahl abspielen",
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = if (isLive) cs.onSurfaceVariant else cs.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                isLoading -> "Lade Verlauf …"
                                selectedMs != null -> MapTimelineRepository.formatTimelineLabel(selectedMs, range == MapTimelineRange.DAYS_30)
                                else -> "Live (aktuell)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedMs != null) cs.primary else cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isLoading && timestamps.isEmpty()) {
                        Text(
                            text = "Keine historischen Daten für aktive Quellen",
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Connected 24h / 30 T switcher
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    MapTimelineRange.entries.forEachIndexed { idx, r ->
                        val sel = r == range
                        val startR = if (sel || idx == 0) 12.dp else 4.dp
                        val endR = if (sel || idx == MapTimelineRange.entries.lastIndex) 12.dp else 4.dp
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(topStart = startR, bottomStart = startR, topEnd = endR, bottomEnd = endR))
                                .background(if (sel) cs.primaryContainer else cs.surfaceContainerHighest)
                                .clickable { if (!sel) onSelectRange(r) }
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = r.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                color = if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Zeitstrahl schließen",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            } else if (timestamps.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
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

                    Slider(
                        value = safeIdx.toFloat(),
                        onValueChange = { raw ->
                            val idx = raw.roundToInt().coerceIn(0, maxIdx)
                            if (idx != safeIdx) onSelectIndex(idx)
                        },
                        valueRange = 0f..maxIdx.toFloat(),
                        modifier = Modifier
                            .weight(1f)
                            .height(30.dp)
                    )

                    IconButton(
                        onClick = { onSelectIndex((safeIdx + 1).coerceAtMost(maxIdx)) },
                        enabled = safeIdx < maxIdx,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Vor",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = MapTimelineRepository.formatShortHeaderLabel(timestamps.first(), range == MapTimelineRange.DAYS_30),
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = MapTimelineRepository.formatShortHeaderLabel(timestamps[timestamps.size / 2], range == MapTimelineRange.DAYS_30),
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = "Live",
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = if (isLive) FontWeight.Bold else FontWeight.Normal,
                        color = if (isLive) cs.primary else cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}
