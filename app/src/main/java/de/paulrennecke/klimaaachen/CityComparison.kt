package de.paulrennecke.klimaaachen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// STÄDTEVERGLEICH AACHEN ↔ MANNHEIM (baugleiche MACspeeDZ-Messnetze)
// 1. Live-Vergleichskarte & Karten-Schnellsprung (AC ↔ MA)
// 2. Wärmeinsel-Duell (Urban Heat Island Index – UHI)
// 3. Doppel-Ranking (Klima-Extremwerte Top 3 / Flop 3)
// 4. 24h-Tagesgang, Abkühlungsrate & 30-Tage-Klimatage (Open-Data-Archiv)
// 5. Wetterzwilling-Matching (Bei dir & einzelne Aachen-Stationen)
// ---------------------------------------------------------------------------

internal val AACHEN_CENTER_LAT_LON = 50.7753 to 6.0839
internal val MANNHEIM_ACCENT_COLOR = Color(MannheimClimateApi.BADGE_COLOR)
internal val AACHEN_ACCENT_COLOR = Color(0xFF1565C0)

internal data class CityLiveStats(
    val cityName: String,
    val shortCode: String,
    val stationCount: Int,
    val avgTemp: Double?,
    val minTemp: Double?,
    val minTempStation: String?,
    val maxTemp: Double?,
    val maxTempStation: String?,
    val avgHumidity: Double?,
    val avgSolar: Double?,
    val avgPressure: Double?,
    val avgWind: Double?,
    val maxGust: Double?,
    val uhiDeltaK: Double?,
    val uhiWarmStation: String?,
    val uhiWarmTemp: Double?,
    val uhiCoolStation: String?,
    val uhiCoolTemp: Double?
)

internal data class CityComparisonSnapshot(
    val aachen: CityLiveStats,
    val mannheim: CityLiveStats
)

internal data class CombinedStationEntry(
    val cityCode: String, // "AC" or "MA"
    val displayName: String,
    val value: Double,
    val aachenSensor: Sensor? = null,
    val mannheimStation: MannheimClimateStation? = null
)

internal data class CombinedExtremeRanking(
    val metric: MapMetric,
    val top: List<CombinedStationEntry>,
    val bottom: List<CombinedStationEntry>
)

internal data class WeatherTwinMatch(
    val mannheimStation: MannheimClimateStation,
    val similarityPercent: Int,
    val tempDeltaC: Double?,
    val humidityDeltaPct: Double?
)

internal data class DiurnalHourPoint(
    val hourOfDay: Int, // 0..23 Europe/Berlin
    val tempC: Double?,
    val humidityPct: Double?,
    val solarWm2: Double?
)

internal data class MannheimDiurnalArchive(
    val dateIso: String,
    val dateLabel: String,
    val sensorCount: Int,
    val cityAvgByHour: List<DiurnalHourPoint>,
    val byDistrict: Map<String, List<DiurnalHourPoint>>,
    val peakHour: Int?,
    val peakTemp: Double?,
    val coolingRateCPerH: Double?
)

internal data class CityDaySummary(
    val dateIso: String,
    val labelShort: String,
    val avgTemp: Double?,
    val minTemp: Double?,
    val maxTemp: Double?,
    val avgHumidity: Double?
)

internal data class ClimateDaysCounter(
    val summerDays: Int,     // Tmax >= 25°C
    val hotDays: Int,        // Tmax >= 30°C
    val tropicalNights: Int, // Tmin >= 20°C
    val frostDays: Int,      // Tmin < 0°C
    val iceDays: Int,        // Tmax < 0°C
    val avgTemp: Double?,
    val minTemp: Double?,
    val maxTemp: Double?,
    val daysCount: Int
)

internal data class Comparison24hBundle(
    val mannheimArchive: MannheimDiurnalArchive,
    val aachenCityByHour: List<DiurnalHourPoint>,
    val aachenByStation: Map<String, List<DiurnalHourPoint>>,
    val aachenPeakHour: Int?,
    val aachenPeakTemp: Double?,
    val aachenCoolingRateCPerH: Double?
)

internal data class Comparison30dBundle(
    val aachenDays: List<CityDaySummary>,
    val mannheimDays: List<CityDaySummary>,
    val aachenCounters: ClimateDaysCounter,
    val mannheimCounters: ClimateDaysCounter
)

// ---------------------------------------------------------------------------
// LIVE COMPUTATION ENGINE (UHI, Live Stats, Extremes, Weather Twin)
// ---------------------------------------------------------------------------

internal object CityComparisonEngine {

    private data class TempPoint(val name: String, val temp: Double, val distFromCenterKm: Double)

    private fun computeUhi(
        points: List<TempPoint>,
        coreRadiusKm: Double,
        outerRadiusKm: Double
    ): QuadUhi? {
        if (points.size < 2) return null
        val core = points.filter { it.distFromCenterKm <= coreRadiusKm }
        val outer = points.filter { it.distFromCenterKm >= outerRadiusKm }

        val warm = core.maxByOrNull { it.temp } ?: points.maxByOrNull { it.temp } ?: return null
        val cool = outer.filter { it.name != warm.name }.minByOrNull { it.temp }
            ?: points.filter { it.name != warm.name }.minByOrNull { it.temp }
            ?: return null

        val delta = warm.temp - cool.temp
        if (delta < 0.0) {
            // If outer station is currently warmer (e.g. cold pool inversion), still report real spread
            val overallMax = points.maxByOrNull { it.temp } ?: return null
            val overallMin = points.minByOrNull { it.temp } ?: return null
            if (overallMax.name == overallMin.name) return null
            return QuadUhi(
                deltaK = overallMax.temp - overallMin.temp,
                warmName = overallMax.name,
                warmTemp = overallMax.temp,
                coolName = overallMin.name,
                coolTemp = overallMin.temp
            )
        }
        return QuadUhi(
            deltaK = delta,
            warmName = warm.name,
            warmTemp = warm.temp,
            coolName = cool.name,
            coolTemp = cool.temp
        )
    }

    private data class QuadUhi(
        val deltaK: Double,
        val warmName: String,
        val warmTemp: Double,
        val coolName: String,
        val coolTemp: Double
    )

    fun computeSnapshot(
        aachenStations: List<Sensor>,
        mannheimStations: List<MannheimClimateStation>,
        nowMs: Long = System.currentTimeMillis()
    ): CityComparisonSnapshot? {
        val acFresh = aachenStations.filter { !it.isStale(nowMs) }.ifEmpty { aachenStations }
        val maValid = mannheimStations.filter { it.temperature != null || it.humidity != null || it.solarRadiation != null }
        if (acFresh.isEmpty() || maValid.isEmpty()) return null

        val acTempPts = acFresh.mapNotNull { s ->
            val t = s.temperature ?: return@mapNotNull null
            val d = KlimaApi.distanceKm(AACHEN_CENTER_LAT_LON.first, AACHEN_CENTER_LAT_LON.second, s.lat, s.lon)
            TempPoint(s.name, t, d)
        }
        val maTempPts = maValid.mapNotNull { m ->
            val t = m.temperature ?: return@mapNotNull null
            val d = KlimaApi.distanceKm(MannheimClimateApi.CENTER.first, MannheimClimateApi.CENTER.second, m.lat, m.lon)
            TempPoint(m.districtName, t, d)
        }

        val acUhi = computeUhi(acTempPts, coreRadiusKm = 3.0, outerRadiusKm = 2.5)
        val maUhi = computeUhi(maTempPts, coreRadiusKm = 3.8, outerRadiusKm = 3.4)

        val acStats = CityLiveStats(
            cityName = "Aachen",
            shortCode = "AC",
            stationCount = acFresh.size,
            avgTemp = acTempPts.map { it.temp }.takeIf { it.isNotEmpty() }?.average(),
            minTemp = acTempPts.minByOrNull { it.temp }?.temp,
            minTempStation = acTempPts.minByOrNull { it.temp }?.name,
            maxTemp = acTempPts.maxByOrNull { it.temp }?.temp,
            maxTempStation = acTempPts.maxByOrNull { it.temp }?.name,
            avgHumidity = acFresh.mapNotNull { it.humidity }.takeIf { it.isNotEmpty() }?.average(),
            avgSolar = acFresh.mapNotNull { it.solarRadiation }.takeIf { it.isNotEmpty() }?.average(),
            avgPressure = acFresh.mapNotNull { it.pressure }.takeIf { it.isNotEmpty() }?.average(),
            avgWind = acFresh.mapNotNull { it.windSpeed }.takeIf { it.isNotEmpty() }?.average(),
            maxGust = acFresh.mapNotNull { it.gust ?: it.windGust3s }.maxOrNull(),
            uhiDeltaK = acUhi?.deltaK,
            uhiWarmStation = acUhi?.warmName,
            uhiWarmTemp = acUhi?.warmTemp,
            uhiCoolStation = acUhi?.coolName,
            uhiCoolTemp = acUhi?.coolTemp
        )

        val maStats = CityLiveStats(
            cityName = "Mannheim",
            shortCode = "MA",
            stationCount = maValid.size,
            avgTemp = maTempPts.map { it.temp }.takeIf { it.isNotEmpty() }?.average(),
            minTemp = maTempPts.minByOrNull { it.temp }?.temp,
            minTempStation = maTempPts.minByOrNull { it.temp }?.name,
            maxTemp = maTempPts.maxByOrNull { it.temp }?.temp,
            maxTempStation = maTempPts.maxByOrNull { it.temp }?.name,
            avgHumidity = maValid.mapNotNull { it.humidity }.takeIf { it.isNotEmpty() }?.average(),
            avgSolar = maValid.mapNotNull { it.solarRadiation }.takeIf { it.isNotEmpty() }?.average(),
            avgPressure = maValid.mapNotNull { it.pressureHpa }.takeIf { it.isNotEmpty() }?.average(),
            avgWind = maValid.mapNotNull { it.windSpeed }.takeIf { it.isNotEmpty() }?.average(),
            maxGust = maValid.mapNotNull { it.windGust3s ?: it.windGust1s }.maxOrNull(),
            uhiDeltaK = maUhi?.deltaK,
            uhiWarmStation = maUhi?.warmName,
            uhiWarmTemp = maUhi?.warmTemp,
            uhiCoolStation = maUhi?.coolName,
            uhiCoolTemp = maUhi?.coolTemp
        )

        return CityComparisonSnapshot(aachen = acStats, mannheim = maStats)
    }

    fun computeExtremeRanking(
        aachenStations: List<Sensor>,
        mannheimStations: List<MannheimClimateStation>,
        metric: MapMetric,
        nowMs: Long = System.currentTimeMillis()
    ): CombinedExtremeRanking {
        val acFresh = aachenStations.filter { !it.isStale(nowMs) }.ifEmpty { aachenStations }
        val combined = buildList {
            acFresh.forEach { s ->
                val v = metric.extractValue(s) ?: return@forEach
                add(CombinedStationEntry("AC", s.name, v, aachenSensor = s))
            }
            mannheimStations.forEach { m ->
                val v = metric.extractValue(m.toClimateSensor()) ?: return@forEach
                add(CombinedStationEntry("MA", m.districtName, v, mannheimStation = m))
            }
        }
        val sortedDesc = combined.sortedByDescending { it.value }
        val top = sortedDesc.take(3)
        val bottom = sortedDesc.asReversed().take(3)
        return CombinedExtremeRanking(metric = metric, top = top, bottom = bottom)
    }

    fun findWeatherTwin(
        targetTemp: Double?,
        targetHumidity: Double?,
        targetSolar: Double?,
        targetPressure: Double?,
        mannheimStations: List<MannheimClimateStation>
    ): WeatherTwinMatch? {
        if (targetTemp == null || mannheimStations.isEmpty()) return null
        var bestStation: MannheimClimateStation? = null
        var bestDist = Double.POSITIVE_INFINITY

        for (m in mannheimStations) {
            val mt = m.temperature ?: continue
            var dist = abs(mt - targetTemp) * 1.0
            if (targetHumidity != null && m.humidity != null) {
                dist += abs(m.humidity - targetHumidity) * 0.05
            }
            if (targetSolar != null && m.solarRadiation != null && (targetSolar > 15.0 || m.solarRadiation > 15.0)) {
                dist += abs(m.solarRadiation - targetSolar) * 0.002
            }
            if (targetPressure != null && m.pressureHpa != null) {
                dist += abs(m.pressureHpa - targetPressure) * 0.04
            }
            if (dist < bestDist) {
                bestDist = dist
                bestStation = m
            }
        }
        val winner = bestStation ?: return null
        // Smooth exponential similarity mapping: 0 distance -> 100%, 1.0 -> ~82%, 3.0 -> ~55%, 6.0 -> ~30%
        val similarity = (100.0 * exp(-bestDist * 0.20)).roundToInt().coerceIn(5, 100)
        val tempDelta = winner.temperature?.let { it - targetTemp }
        val humDelta = if (targetHumidity != null && winner.humidity != null) winner.humidity - targetHumidity else null
        return WeatherTwinMatch(
            mannheimStation = winner,
            similarityPercent = similarity,
            tempDeltaC = tempDelta,
            humidityDeltaPct = humDelta
        )
    }

    fun computeCoolingRate(points: List<DiurnalHourPoint>): Triple<Int?, Double?, Double?> {
        // Find afternoon peak (11..19h), else overall max hour
        val withTemp = points.filter { it.tempC != null }
        if (withTemp.size < 4) return Triple(null, null, null)
        val afternoon = withTemp.filter { it.hourOfDay in 11..19 }
        val peak = (afternoon.ifEmpty { withTemp }).maxByOrNull { it.tempC!! } ?: return Triple(null, null, null)
        val peakTemp = peak.tempC ?: return Triple(null, null, null)

        // Compare against evening temperature 3..6 hours after peak (preferring +4h or latest evening hour <= 23)
        val targetHour = (peak.hourOfDay + 4).coerceAtMost(23)
        val eveningPoint = withTemp
            .filter { it.hourOfDay >= peak.hourOfDay + 2 }
            .minByOrNull { abs(it.hourOfDay - targetHour) }
            ?: return Triple(peak.hourOfDay, peakTemp, null)

        val hoursDiff = (eveningPoint.hourOfDay - peak.hourOfDay).toDouble()
        if (hoursDiff < 1.5) return Triple(peak.hourOfDay, peakTemp, null)
        // Positive = cooling (°C/h dropped), negative = warming after peak
        val coolingPerH = (peakTemp - eveningPoint.tempC!!) / hoursDiff
        return Triple(peak.hourOfDay, peakTemp, coolingPerH)
    }

    fun computeClimateDays(days: List<CityDaySummary>): ClimateDaysCounter {
        var summer = 0
        var hot = 0
        var tropical = 0
        var frost = 0
        var ice = 0
        val avgs = ArrayList<Double>(days.size)
        val mins = ArrayList<Double>(days.size)
        val maxs = ArrayList<Double>(days.size)
        for (d in days) {
            d.avgTemp?.let { avgs.add(it) }
            d.minTemp?.let { mn ->
                mins.add(mn)
                if (mn >= 20.0) tropical++
                if (mn < 0.0) frost++
            }
            d.maxTemp?.let { mx ->
                maxs.add(mx)
                if (mx >= 25.0) summer++
                if (mx >= 30.0) hot++
                if (mx < 0.0) ice++
            }
        }
        return ClimateDaysCounter(
            summerDays = summer,
            hotDays = hot,
            tropicalNights = tropical,
            frostDays = frost,
            iceDays = ice,
            avgTemp = avgs.takeIf { it.isNotEmpty() }?.average(),
            minTemp = mins.minOrNull(),
            maxTemp = maxs.maxOrNull(),
            daysCount = days.size
        )
    }
}

// ---------------------------------------------------------------------------
// MANNHEIM OPEN DATA ARCHIVE API (opendata.smartmannheim.de – NO rate limit!)
// ---------------------------------------------------------------------------

internal object MannheimOpenDataHistoryApi {
    private const val CKAN_PACKAGE_URL =
        "https://opendata.smartmannheim.de/api/3/action/package_show?id=klimadaten-mannheim"
    private const val INDEX_TTL_MS = 6L * 60L * 60L * 1000L
    private const val ARCHIVE_TTL_MS = 2L * 60L * 60L * 1000L

    private data class DailyZipResource(val dateIso: String, val url: String)

    @Volatile private var cachedResources: List<DailyZipResource>? = null
    @Volatile private var lastIndexFetchMs: Long = 0L

    @Volatile private var cached24h: Comparison24hBundle? = null
    @Volatile private var last24hFetchMs: Long = 0L

    @Volatile private var cached30d: Comparison30dBundle? = null
    @Volatile private var last30dFetchMs: Long = 0L

    private val berlinTz: TimeZone = TimeZone.getTimeZone("Europe/Berlin")
    private val utcTz: TimeZone = TimeZone.getTimeZone("UTC")
    private val dateRegex = Regex("""(\d{4}-\d{2}-\d{2})\.zip$""")

    private fun fetchDailyZipIndex(): List<DailyZipResource> {
        val now = System.currentTimeMillis()
        val prev = cachedResources
        if (prev != null && prev.isNotEmpty() && (now - lastIndexFetchMs) < INDEX_TTL_MS) {
            return prev
        }
        val conn = (URL(CKAN_PACKAGE_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "KlimaAachenAndroid/1.3 (OpenData)")
        }
        val body = try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else null
        } finally {
            conn.disconnect()
        } ?: return prev.orEmpty()

        val parsed = runCatching {
            val resources = JSONObject(body).optJSONObject("result")?.optJSONArray("resources")
                ?: return@runCatching emptyList<DailyZipResource>()
            val out = ArrayList<DailyZipResource>(resources.length())
            for (i in 0 until resources.length()) {
                val r = resources.optJSONObject(i) ?: continue
                val url = r.optString("url", "").trim()
                val name = r.optString("name", "").trim()
                val m = dateRegex.find(name) ?: dateRegex.find(url) ?: continue
                if (url.startsWith("http")) {
                    out.add(DailyZipResource(m.groupValues[1], url))
                }
            }
            out.distinctBy { it.dateIso }.sortedBy { it.dateIso }
        }.getOrDefault(emptyList())

        if (parsed.isNotEmpty()) {
            cachedResources = parsed
            lastIndexFetchMs = now
            return parsed
        }
        return prev.orEmpty()
    }

    private fun formatDateLabelDe(dateIso: String): String {
        val parts = dateIso.split("-")
        return if (parts.size == 3) "${parts[2]}.${parts[1]}.${parts[0]}" else dateIso
    }

    private fun formatDateShortDe(dateIso: String): String {
        val parts = dateIso.split("-")
        return if (parts.size == 3) "${parts[2]}.${parts[1]}." else dateIso
    }

    private class HourAccum {
        var tempSum = 0.0; var tempN = 0
        var humSum = 0.0; var humN = 0
        var solSum = 0.0; var solN = 0
        fun add(t: Double?, h: Double?, s: Double?) {
            if (t != null) { tempSum += t; tempN++ }
            if (h != null) { humSum += h; humN++ }
            if (s != null) { solSum += s; solN++ }
        }
        fun toPoint(hour: Int) = DiurnalHourPoint(
            hourOfDay = hour,
            tempC = if (tempN > 0) tempSum / tempN else null,
            humidityPct = if (humN > 0) humSum / humN else null,
            solarWm2 = if (solN > 0) solSum / solN else null
        )
    }

    private fun parseDailyZipForDiurnal(
        res: DailyZipResource,
        sensorToDistrict: Map<String, String>
    ): MannheimDiurnalArchive? {
        val conn = (URL(res.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            setRequestProperty("User-Agent", "KlimaAachenAndroid/1.3 (OpenData)")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val cityHours = Array(24) { HourAccum() }
            val districtHours = LinkedHashMap<String, Array<HourAccum>>()
            var climateFileCount = 0

            ZipInputStream(conn.inputStream).use { zis ->
                val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = utcTz }
                val cal = Calendar.getInstance(berlinTz)
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".csv", ignoreCase = true)) {
                        val sensorCode = entry.name.substringAfterLast('/').removeSuffix(".csv")
                        val district = sensorToDistrict[sensorCode]
                        val reader = BufferedReader(InputStreamReader(zis, Charsets.UTF_8))
                        val header = reader.readLine()
                        if (header != null && header.contains("temperature")) {
                            val cols = header.split(',').map { it.trim() }
                            val tsIdx = cols.indexOf("timestamps")
                            val tempIdx = cols.indexOf("temperature")
                            val humIdx = cols.indexOf("airHumidity")
                            val solIdx = cols.indexOf("irradiation")
                            if (tsIdx >= 0 && tempIdx >= 0) {
                                climateFileCount++
                                val dArr = district?.let { d ->
                                    districtHours.getOrPut(d) { Array(24) { HourAccum() } }
                                }
                                var line = reader.readLine()
                                while (line != null) {
                                    val parts = line.split(',')
                                    if (parts.size > tempIdx) {
                                        val tsRaw = parts.getOrNull(tsIdx)?.trim().orEmpty()
                                        val temp = parts.getOrNull(tempIdx)?.trim()?.toDoubleOrNull()
                                            ?.takeIf { it.isFinite() && it in -50.0..65.0 }
                                        val hum = if (humIdx >= 0) parts.getOrNull(humIdx)?.trim()?.toDoubleOrNull()
                                            ?.takeIf { it.isFinite() && it in 0.0..100.0 } else null
                                        val sol = if (solIdx >= 0) parts.getOrNull(solIdx)?.trim()?.toDoubleOrNull()
                                            ?.takeIf { it.isFinite() && it >= 0.0 } else null
                                        if (temp != null && tsRaw.length >= 19) {
                                            val ms = runCatching { isoFmt.parse(tsRaw.substring(0, 19) + "Z")?.time }.getOrNull()
                                            if (ms != null) {
                                                cal.timeInMillis = ms
                                                val h = cal.get(Calendar.HOUR_OF_DAY)
                                                if (h in 0..23) {
                                                    cityHours[h].add(temp, hum, sol)
                                                    dArr?.get(h)?.add(temp, hum, sol)
                                                }
                                            }
                                        }
                                    }
                                    line = reader.readLine()
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val cityPoints = (0..23).map { cityHours[it].toPoint(it) }
            if (cityPoints.none { it.tempC != null }) return null
            val districtMap = districtHours.entries
                .sortedBy { it.key }
                .associate { (k, arr) -> k to (0..23).map { arr[it].toPoint(it) } }
                .filterValues { pts -> pts.count { it.tempC != null } >= 6 }

            val (peakH, peakT, coolRate) = CityComparisonEngine.computeCoolingRate(cityPoints)
            MannheimDiurnalArchive(
                dateIso = res.dateIso,
                dateLabel = formatDateLabelDe(res.dateIso),
                sensorCount = climateFileCount,
                cityAvgByHour = cityPoints,
                byDistrict = districtMap,
                peakHour = peakH,
                peakTemp = peakT,
                coolingRateCPerH = coolRate
            )
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun parseDailyZipForDaySummary(res: DailyZipResource): CityDaySummary? {
        val conn = (URL(res.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "KlimaAachenAndroid/1.3 (OpenData)")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            // Aggregate per-timestamp city averages first so a single outlier sensor doesn't distort city Tmin/Tmax
            val byTimestampTempSum = HashMap<String, Double>(160)
            val byTimestampTempN = HashMap<String, Int>(160)
            var humSum = 0.0
            var humN = 0

            ZipInputStream(conn.inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && entry.name.endsWith(".csv", ignoreCase = true)) {
                        val reader = BufferedReader(InputStreamReader(zis, Charsets.UTF_8))
                        val header = reader.readLine()
                        if (header != null && header.contains("temperature")) {
                            val cols = header.split(',').map { it.trim() }
                            val tsIdx = cols.indexOf("timestamps")
                            val tempIdx = cols.indexOf("temperature")
                            val humIdx = cols.indexOf("airHumidity")
                            if (tsIdx >= 0 && tempIdx >= 0) {
                                var line = reader.readLine()
                                while (line != null) {
                                    val parts = line.split(',')
                                    if (parts.size > tempIdx) {
                                        val ts = parts.getOrNull(tsIdx)?.trim().orEmpty()
                                        val t = parts.getOrNull(tempIdx)?.trim()?.toDoubleOrNull()
                                            ?.takeIf { it.isFinite() && it in -50.0..65.0 }
                                        if (t != null && ts.isNotEmpty()) {
                                            byTimestampTempSum[ts] = (byTimestampTempSum[ts] ?: 0.0) + t
                                            byTimestampTempN[ts] = (byTimestampTempN[ts] ?: 0) + 1
                                        }
                                        if (humIdx >= 0) {
                                            val h = parts.getOrNull(humIdx)?.trim()?.toDoubleOrNull()
                                                ?.takeIf { it.isFinite() && it in 0.0..100.0 }
                                            if (h != null) { humSum += h; humN++ }
                                        }
                                    }
                                    line = reader.readLine()
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val cityTimelineTemps = byTimestampTempSum.entries.mapNotNull { (ts, sum) ->
                val n = byTimestampTempN[ts] ?: 0
                if (n > 0) sum / n else null
            }
            if (cityTimelineTemps.isEmpty()) return null
            CityDaySummary(
                dateIso = res.dateIso,
                labelShort = formatDateShortDe(res.dateIso),
                avgTemp = cityTimelineTemps.average(),
                minTemp = cityTimelineTemps.minOrNull(),
                maxTemp = cityTimelineTemps.maxOrNull(),
                avgHumidity = if (humN > 0) humSum / humN else null
            )
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

    private fun entriesToDiurnalHours(entries: List<HistoryEntry>): List<DiurnalHourPoint> {
        val hours = Array(24) { HourAccum() }
        val cal = Calendar.getInstance(berlinTz)
        entries.forEach { e ->
            cal.timeInMillis = e.time
            val h = cal.get(Calendar.HOUR_OF_DAY)
            if (h in 0..23) {
                hours[h].add(e.temperature, e.humidity, e.solarRadiation)
            }
        }
        return (0..23).map { hours[it].toPoint(it) }
    }

    suspend fun load24hComparison(): Comparison24hBundle? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val prev = cached24h
        if (prev != null && (now - last24hFetchMs) < ARCHIVE_TTL_MS) {
            return@withContext prev
        }
        coroutineScope {
            val resourcesDef = async { fetchDailyZipIndex() }
            val districtMapDef = async { MannheimClimateApi.getSensorNameToDistrictMap() }
            val aachenCityDef = async { runCatching { KlimaApi.getHistory(KlimaApi.CITY_AVERAGE_KEY) }.getOrDefault(emptyList()) }
            val aachenAllDef = async { runCatching { KlimaApi.getAllStationsHistory(is30Days = false) }.getOrDefault(emptyMap()) }

            val resources = resourcesDef.await()
            val districtMap = districtMapDef.await()
            val latestRes = resources.lastOrNull() ?: return@coroutineScope prev

            val mannheim = parseDailyZipForDiurnal(latestRes, districtMap) ?: return@coroutineScope prev
            val acCityEntries = aachenCityDef.await()
            val acAllMap = aachenAllDef.await()

            val acCityByHour = entriesToDiurnalHours(acCityEntries)
            val acByStation = acAllMap.entries
                .sortedBy { it.key }
                .associate { (name, list) -> name to entriesToDiurnalHours(list) }
                .filterValues { pts -> pts.count { it.tempC != null } >= 6 }

            val (acPeakH, acPeakT, acCoolRate) = CityComparisonEngine.computeCoolingRate(acCityByHour)
            val bundle = Comparison24hBundle(
                mannheimArchive = mannheim,
                aachenCityByHour = acCityByHour,
                aachenByStation = acByStation,
                aachenPeakHour = acPeakH,
                aachenPeakTemp = acPeakT,
                aachenCoolingRateCPerH = acCoolRate
            )
            cached24h = bundle
            last24hFetchMs = now
            bundle
        }
    }

    suspend fun load30dComparison(): Comparison30dBundle? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val prev = cached30d
        if (prev != null && (now - last30dFetchMs) < INDEX_TTL_MS) {
            return@withContext prev
        }
        coroutineScope {
            val resourcesDef = async { fetchDailyZipIndex() }
            val aachen30Def = async { runCatching { KlimaApi.getHistory30Days(KlimaApi.CITY_AVERAGE_KEY) }.getOrDefault(emptyList()) }

            val resources = resourcesDef.await().takeLast(30)
            if (resources.isEmpty()) return@coroutineScope prev

            val sem = Semaphore(5)
            val maDays = resources.map { res ->
                async {
                    sem.withPermit { parseDailyZipForDaySummary(res) }
                }
            }.awaitAll().filterNotNull().sortedBy { it.dateIso }

            val acEntries = aachen30Def.await()
            val isoDayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = berlinTz }
            val acByDay = acEntries.groupBy { isoDayFmt.format(Date(it.time)) }
            val acDays = acByDay.entries
                .sortedBy { it.key }
                .map { (dateIso, list) ->
                    val temps = list.mapNotNull { it.temperature }
                    val mins = list.mapNotNull { it.tempMin ?: it.temperature }
                    val maxs = list.mapNotNull { it.tempMax ?: it.temperature }
                    val hums = list.mapNotNull { it.humidity }
                    CityDaySummary(
                        dateIso = dateIso,
                        labelShort = formatDateShortDe(dateIso),
                        avgTemp = temps.takeIf { it.isNotEmpty() }?.average(),
                        minTemp = mins.minOrNull(),
                        maxTemp = maxs.maxOrNull(),
                        avgHumidity = hums.takeIf { it.isNotEmpty() }?.average()
                    )
                }

            if (maDays.isEmpty()) return@coroutineScope prev

            val bundle = Comparison30dBundle(
                aachenDays = acDays,
                mannheimDays = maDays,
                aachenCounters = CityComparisonEngine.computeClimateDays(acDays),
                mannheimCounters = CityComparisonEngine.computeClimateDays(maDays)
            )
            cached30d = bundle
            last30dFetchMs = now
            bundle
        }
    }
}

// ---------------------------------------------------------------------------
// UI 1: KARTEN-SCHNELLSPRUNG-PILL (AC ↔ MA + Vergleich-Icon)
// ---------------------------------------------------------------------------

@Composable
internal fun MapCityJumpPill(
    isNearMannheim: Boolean,
    containerColor: Color,
    contentColor: Color,
    onJumpCity: () -> Unit,
    onOpenComparison: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 4.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MANNHEIM_ACCENT_COLOR.copy(alpha = 0.32f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(42.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onJumpCity)
                    .padding(start = 11.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationCity,
                    contentDescription = if (isNearMannheim) "Zurück nach Aachen springen" else "Nach Mannheim springen",
                    tint = if (isNearMannheim) AACHEN_ACCENT_COLOR else MANNHEIM_ACCENT_COLOR,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isNearMannheim) "→ AC" else "→ MA",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(contentColor.copy(alpha = 0.16f))
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onOpenComparison)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                    contentDescription = "Städtevergleich Aachen ↔ Mannheim",
                    tint = MANNHEIM_ACCENT_COLOR,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// UI 2: KOMPAKTE LIVE-VERGLEICHSKARTE IN „MEIN AACHEN“
// ---------------------------------------------------------------------------

@Composable
internal fun OverviewCityComparisonCard(
    aachenStations: List<Sensor>,
    mannheimStations: List<MannheimClimateStation>,
    localSnapshot: LocalOverviewSnapshot?,
    onOpenComparison: () -> Unit,
    onSelectMannheimStation: (MannheimClimateStation) -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = remember(aachenStations, mannheimStations) {
        CityComparisonEngine.computeSnapshot(aachenStations, mannheimStations)
    } ?: return

    val twin = remember(localSnapshot, mannheimStations) {
        localSnapshot?.let {
            CityComparisonEngine.findWeatherTwin(
                targetTemp = it.temperature,
                targetHumidity = it.humidity,
                targetSolar = it.solarRadiation,
                targetPressure = it.pressure,
                mannheimStations = mannheimStations
            )
        }
    }

    val cs = MaterialTheme.colorScheme
    val tempDelta = if (snap.aachen.avgTemp != null && snap.mannheim.avgTemp != null) {
        snap.mannheim.avgTemp - snap.aachen.avgTemp
    } else null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenComparison),
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, MANNHEIM_ACCENT_COLOR.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                        contentDescription = null,
                        tint = MANNHEIM_ACCENT_COLOR,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Aachen ↔ Mannheim",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                }
                if (tempDelta != null) {
                    val sign = if (tempDelta >= 0) "+" else ""
                    val deltaColor = if (abs(tempDelta) < 0.3) cs.onSurfaceVariant
                    else if (tempDelta > 0) Color(0xFFD84315) else Color(0xFF1565C0)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = deltaColor.copy(alpha = 0.13f)
                    ) {
                        Text(
                            text = "MA $sign${formatNum(tempDelta, 1)} °C",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = deltaColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Städtevergleich öffnen",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Two-column compact live stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactCityMiniTile(
                    stats = snap.aachen,
                    accent = AACHEN_ACCENT_COLOR,
                    modifier = Modifier.weight(1f)
                )
                CompactCityMiniTile(
                    stats = snap.mannheim,
                    accent = MANNHEIM_ACCENT_COLOR,
                    modifier = Modifier.weight(1f)
                )
            }

            // Weather Twin strip for "Bei dir"
            if (twin != null) {
                val deltaStr = twin.tempDeltaC?.let { d ->
                    val s = if (d >= 0) "+" else ""
                    "$s${formatNum(d, 1)} °C"
                } ?: ""
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MANNHEIM_ACCENT_COLOR.copy(alpha = 0.10f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectMannheimStation(twin.mannheimStation) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationCity,
                            contentDescription = null,
                            tint = MANNHEIM_ACCENT_COLOR,
                            modifier = Modifier.size(15.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wetterzwilling bei dir: ${twin.mannheimStation.districtName}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${twin.similarityPercent} % ähnlich · $deltaStr · Tippen für Station",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Wärmeinsel, Doppel-Ranking, 24h & 30-Tage-Vergleich",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Alle Details",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MANNHEIM_ACCENT_COLOR
                )
            }
        }
    }
}

@Composable
private fun CompactCityMiniTile(
    stats: CityLiveStats,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(
                    text = stats.cityName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Text(
                    text = "(${stats.stationCount})",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            Text(
                text = stats.avgTemp?.let { "${formatNum(it, 1)} °C" } ?: "–",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = composeTempColor(stats.avgTemp)
            )
            val subParts = buildList {
                stats.avgHumidity?.let { add("${formatNum(it, 0)} %") }
                stats.avgSolar?.let { if (it > 0.5) add("${formatNum(it, 0)} W/m²") }
                stats.uhiDeltaK?.let { add("UHI +${formatNum(it, 1)} K") }
            }
            Text(
                text = subParts.joinToString(" · ").ifEmpty { "–" },
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ---------------------------------------------------------------------------
// UI 3: WETTERZWILLING-PILL FÜR AACHENER STATIONSDETAILS
// ---------------------------------------------------------------------------

@Composable
internal fun StationWeatherTwinPill(
    station: Sensor,
    mannheimStations: List<MannheimClimateStation>,
    onSelectMannheimStation: (MannheimClimateStation) -> Unit,
    modifier: Modifier = Modifier
) {
    val twin = remember(station, mannheimStations) {
        CityComparisonEngine.findWeatherTwin(
            targetTemp = station.temperature,
            targetHumidity = station.humidity,
            targetSolar = station.solarRadiation,
            targetPressure = station.pressure,
            mannheimStations = mannheimStations
        )
    } ?: return

    val cs = MaterialTheme.colorScheme
    val deltaStr = twin.tempDeltaC?.let { d ->
        val s = if (d >= 0) "+" else ""
        "$s${formatNum(d, 1)} °C"
    } ?: ""

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onSelectMannheimStation(twin.mannheimStation) },
        shape = RoundedCornerShape(14.dp),
        color = MANNHEIM_ACCENT_COLOR.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, MANNHEIM_ACCENT_COLOR.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocationCity,
                contentDescription = null,
                tint = MANNHEIM_ACCENT_COLOR,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Wetterzwilling in Mannheim",
                    style = MaterialTheme.typography.labelSmall,
                    color = MANNHEIM_ACCENT_COLOR,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${twin.mannheimStation.displayName} · ${twin.similarityPercent} % ähnlich ($deltaStr)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Station öffnen",
                tint = MANNHEIM_ACCENT_COLOR,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// UI 4: VOLLSTÄNDIGES STÄDTEVERGLEICH-SHEET (Alle 5 Features vereint)
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun CityComparisonSheet(
    aachenStations: List<Sensor>,
    mannheimStations: List<MannheimClimateStation>,
    localSnapshot: LocalOverviewSnapshot?,
    initialMetric: MapMetric,
    onJumpToAachen: () -> Unit,
    onJumpToMannheim: () -> Unit,
    onSelectAachenStation: (Sensor) -> Unit,
    onSelectMannheimStation: (MannheimClimateStation) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val snapshot = remember(aachenStations, mannheimStations) {
        CityComparisonEngine.computeSnapshot(aachenStations, mannheimStations)
    }

    val comparableMetrics = remember {
        listOf(
            MapMetric.TEMPERATURE,
            MapMetric.HUMIDITY,
            MapMetric.SOLAR,
            MapMetric.PRESSURE,
            MapMetric.WIND,
            MapMetric.GUST
        )
    }
    var rankingMetric by remember {
        mutableStateOf(if (initialMetric in comparableMetrics) initialMetric else MapMetric.TEMPERATURE)
    }
    val ranking = remember(aachenStations, mannheimStations, rankingMetric) {
        CityComparisonEngine.computeExtremeRanking(aachenStations, mannheimStations, rankingMetric)
    }

    val localTwin = remember(localSnapshot, mannheimStations) {
        localSnapshot?.let {
            CityComparisonEngine.findWeatherTwin(
                targetTemp = it.temperature,
                targetHumidity = it.humidity,
                targetSolar = it.solarRadiation,
                targetPressure = it.pressure,
                mannheimStations = mannheimStations
            )
        }
    }

    // Open-Data History states (lazy-loaded per selected tab)
    var historyTab by remember { mutableIntStateOf(0) } // 0 = 24h Tagesgang, 1 = 30 Tage
    var bundle24h by remember { mutableStateOf<Comparison24hBundle?>(null) }
    var loading24h by remember { mutableStateOf(false) }
    var bundle30d by remember { mutableStateOf<Comparison30dBundle?>(null) }
    var loading30d by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        loading24h = true
        bundle24h = MannheimOpenDataHistoryApi.load24hComparison()
        loading24h = false
    }

    LaunchedEffect(historyTab) {
        if (historyTab == 1 && bundle30d == null && !loading30d) {
            loading30d = true
            bundle30d = MannheimOpenDataHistoryApi.load30dComparison()
            loading30d = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- HEADER ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                        contentDescription = null,
                        tint = MANNHEIM_ACCENT_COLOR,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Aachen ↔ Mannheim",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                }
                Text(
                    text = "Direktvergleich zweier baugleicher MACspeeDZ-Stadtklimanetze",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        // Quick map jump buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = onJumpToAachen,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(AACHEN_ACCENT_COLOR))
                Spacer(Modifier.width(6.dp))
                Text("Karte: Aachen", style = MaterialTheme.typography.labelMedium)
            }
            FilledTonalButton(
                onClick = onJumpToMannheim,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(MANNHEIM_ACCENT_COLOR))
                Spacer(Modifier.width(6.dp))
                Text("Karte: Mannheim", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (snapshot == null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LoadingIndicator(modifier = Modifier.size(22.dp), color = MANNHEIM_ACCENT_COLOR)
                    Text(
                        text = "Lade Live-Daten aus Aachen und Mannheim…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        } else {
            // ---------------------------------------------------------------
            // 1) LIVE-DUELL KARTE
            // ---------------------------------------------------------------
            LiveCityDuelCard(snapshot = snapshot)

            // ---------------------------------------------------------------
            // 2) WÄRMEINSEL-DUELL (URBAN HEAT ISLAND INDEX – UHI)
            // ---------------------------------------------------------------
            UrbanHeatIslandCard(snapshot = snapshot)

            // ---------------------------------------------------------------
            // 3) WETTERZWILLING FÜR „BEI DIR“
            // ---------------------------------------------------------------
            if (localTwin != null && localSnapshot != null) {
                WeatherTwinHeroCard(
                    localSnapshot = localSnapshot,
                    twin = localTwin,
                    onSelectMannheimStation = onSelectMannheimStation
                )
            }

            // ---------------------------------------------------------------
            // 4) DOPPEL-RANKING (KLIMA-EXTREMWERTE TOP 3 & FLOP 3)
            // ---------------------------------------------------------------
            CombinedExtremeRankingCard(
                comparableMetrics = comparableMetrics,
                selectedMetric = rankingMetric,
                onSelectMetric = { rankingMetric = it },
                ranking = ranking,
                onSelectAachenStation = onSelectAachenStation,
                onSelectMannheimStation = onSelectMannheimStation
            )
        }

        // -------------------------------------------------------------------
        // 5) 24H-TAGESGANG, ABKÜHLUNGSRATE & 30-TAGE-KLIMATAGE (OPEN DATA)
        // -------------------------------------------------------------------
        OpenDataHistoryComparisonCard(
            selectedTab = historyTab,
            onSelectTab = { historyTab = it },
            bundle24h = bundle24h,
            loading24h = loading24h,
            bundle30d = bundle30d,
            loading30d = loading30d
        )
    }
}

@Composable
private fun LiveCityDuelCard(snapshot: CityComparisonSnapshot) {
    val cs = MaterialTheme.colorScheme
    val ac = snapshot.aachen
    val ma = snapshot.mannheim

    val summaryParts = buildList {
        if (ac.avgTemp != null && ma.avgTemp != null) {
            val d = ma.avgTemp - ac.avgTemp
            when {
                d > 0.25 -> add("Mannheim +${formatNum(d, 1)} °C wärmer")
                d < -0.25 -> add("Aachen +${formatNum(-d, 1)} °C wärmer")
                else -> add("Beide Städte fast gleich warm")
            }
        }
        if (ac.avgHumidity != null && ma.avgHumidity != null) {
            val dh = ma.avgHumidity - ac.avgHumidity
            when {
                dh <= -4.0 -> add("Mannheim ${formatNum(-dh, 0)} % trockener")
                dh >= 4.0 -> add("Aachen ${formatNum(dh, 0)} % trockener")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live-Stadtdurchschnitt",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Text(
                    text = "${ac.stationCount} AC · ${ma.stationCount} MA",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }

            if (summaryParts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MANNHEIM_ACCENT_COLOR.copy(alpha = 0.11f)
                ) {
                    Text(
                        text = summaryParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Column headers
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Messwert", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1.1f))
                Text("Aachen", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AACHEN_ACCENT_COLOR, modifier = Modifier.weight(0.95f))
                Text("Mannheim", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MANNHEIM_ACCENT_COLOR, modifier = Modifier.weight(0.95f))
                Text("Δ MA", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, modifier = Modifier.width(60.dp))
            }
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

            DuelMetricRow("Ø Temperatur", ac.avgTemp, ma.avgTemp, "°C", 1)
            DuelMetricRow("Spanne (Min–Max)", null, null, "", 1,
                customAc = if (ac.minTemp != null && ac.maxTemp != null) "${formatNum(ac.minTemp, 1)}–${formatNum(ac.maxTemp, 1)}°" else "–",
                customMa = if (ma.minTemp != null && ma.maxTemp != null) "${formatNum(ma.minTemp, 1)}–${formatNum(ma.maxTemp, 1)}°" else "–",
                customDelta = if (ac.minTemp != null && ac.maxTemp != null && ma.minTemp != null && ma.maxTemp != null) {
                    val d = (ma.maxTemp - ma.minTemp) - (ac.maxTemp - ac.minTemp)
                    "${if (d >= 0) "+" else ""}${formatNum(d, 1)} K"
                } else "–"
            )
            DuelMetricRow("Ø Luftfeuchte", ac.avgHumidity, ma.avgHumidity, "%", 0)
            DuelMetricRow("Ø Sonne", ac.avgSolar, ma.avgSolar, "W/m²", 0)
            if (ac.avgPressure != null || ma.avgPressure != null) {
                DuelMetricRow("Ø Luftdruck", ac.avgPressure, ma.avgPressure, "hPa", 0)
            }
        }
    }
}

@Composable
private fun DuelMetricRow(
    label: String,
    acVal: Double?,
    maVal: Double?,
    unit: String,
    decimals: Int,
    customAc: String? = null,
    customMa: String? = null,
    customDelta: String? = null
) {
    val cs = MaterialTheme.colorScheme
    val acText = customAc ?: acVal?.let { "${formatNum(it, decimals)} $unit".trim() } ?: "–"
    val maText = customMa ?: maVal?.let { "${formatNum(it, decimals)} $unit".trim() } ?: "–"
    val deltaVal = if (acVal != null && maVal != null) maVal - acVal else null
    val deltaText = customDelta ?: deltaVal?.let { d ->
        val sign = if (d >= 0) "+" else ""
        "$sign${formatNum(d, decimals)}"
    } ?: "–"
    val deltaColor = when {
        deltaVal == null -> cs.onSurfaceVariant
        abs(deltaVal) < 0.15 -> cs.onSurfaceVariant
        deltaVal > 0 -> Color(0xFFD84315)
        else -> Color(0xFF1565C0)
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1.1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(acText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface, modifier = Modifier.weight(0.95f))
        Text(maText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface, modifier = Modifier.weight(0.95f))
        Text(deltaText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = deltaColor, modifier = Modifier.width(60.dp))
    }
}

@Composable
private fun UrbanHeatIslandCard(snapshot: CityComparisonSnapshot) {
    val cs = MaterialTheme.colorScheme
    val acUhi = snapshot.aachen.uhiDeltaK
    val maUhi = snapshot.mannheim.uhiDeltaK
    if (acUhi == null && maUhi == null) return
    val maxScale = maxOf(acUhi ?: 0.0, maUhi ?: 0.0, 2.5)

    val interpretation = when {
        acUhi != null && maUhi != null && maUhi > acUhi + 0.5 ->
            "Stärkerer Wärmeinseleffekt in Mannheim (+${formatNum(maUhi, 1)} K vs. +${formatNum(acUhi, 1)} K in Aachen)."
        acUhi != null && maUhi != null && acUhi > maUhi + 0.5 ->
            "Stärkeres Stadt-Umland-Gefälle in Aachen (+${formatNum(acUhi, 1)} K vs. +${formatNum(maUhi, 1)} K in Mannheim)."
        else ->
            "Beide Städte zeigen aktuell ein ähnlich ausgeprägtes Stadt-Umland-Temperaturgefälle."
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Whatshot,
                    contentDescription = null,
                    tint = Color(0xFFE65100),
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Wärmeinsel-Duell (UHI)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Wärmste Innenstadt- vs. kühlste Stadtrand-Station",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            UhiBarRow(
                cityName = "Aachen",
                accent = AACHEN_ACCENT_COLOR,
                deltaK = acUhi,
                maxScale = maxScale,
                warmLabel = snapshot.aachen.uhiWarmStation,
                warmTemp = snapshot.aachen.uhiWarmTemp,
                coolLabel = snapshot.aachen.uhiCoolStation,
                coolTemp = snapshot.aachen.uhiCoolTemp
            )
            UhiBarRow(
                cityName = "Mannheim",
                accent = MANNHEIM_ACCENT_COLOR,
                deltaK = maUhi,
                maxScale = maxScale,
                warmLabel = snapshot.mannheim.uhiWarmStation,
                warmTemp = snapshot.mannheim.uhiWarmTemp,
                coolLabel = snapshot.mannheim.uhiCoolStation,
                coolTemp = snapshot.mannheim.uhiCoolTemp
            )

            Text(
                text = interpretation,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UhiBarRow(
    cityName: String,
    accent: Color,
    deltaK: Double?,
    maxScale: Double,
    warmLabel: String?,
    warmTemp: Double?,
    coolLabel: String?,
    coolTemp: Double?
) {
    val cs = MaterialTheme.colorScheme
    val frac = ((deltaK ?: 0.0) / maxScale).toFloat().coerceIn(0.05f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(cityName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = cs.onSurface)
            Text(
                text = deltaK?.let { "+${formatNum(it, 1)} K" } ?: "–",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(cs.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(accent)
            )
        }
        if (warmLabel != null && coolLabel != null) {
            Text(
                text = "Warm: $warmLabel (${formatNum(warmTemp, 1)} °C)  ·  Kühl: $coolLabel (${formatNum(coolTemp, 1)} °C)",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WeatherTwinHeroCard(
    localSnapshot: LocalOverviewSnapshot,
    twin: WeatherTwinMatch,
    onSelectMannheimStation: (MannheimClimateStation) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val localLabel = if (localSnapshot.isAverage) {
        "Dein Standort (Ø ${localSnapshot.selectedStations.size} AC-Stationen)"
    } else {
        localSnapshot.selectedStations.firstOrNull()?.name ?: "Dein Standort"
    }
    val deltaT = twin.tempDeltaC?.let { d -> "${if (d >= 0) "+" else ""}${formatNum(d, 1)} °C" }
    val deltaH = twin.humidityDeltaPct?.let { d -> "${if (d >= 0) "+" else ""}${formatNum(d, 0)} % rF" }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onSelectMannheimStation(twin.mannheimStation) },
        shape = RoundedCornerShape(20.dp),
        color = MANNHEIM_ACCENT_COLOR.copy(alpha = 0.09f),
        border = BorderStroke(1.dp, MANNHEIM_ACCENT_COLOR.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MANNHEIM_ACCENT_COLOR.copy(alpha = 0.16f),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${twin.similarityPercent}%",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MANNHEIM_ACCENT_COLOR
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Dein Wetterzwilling in Mannheim",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MANNHEIM_ACCENT_COLOR
                )
                Text(
                    text = twin.mannheimStation.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Text(
                    text = "$localLabel → ${listOfNotNull(deltaT, deltaH).joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Station öffnen",
                tint = MANNHEIM_ACCENT_COLOR
            )
        }
    }
}

@Composable
private fun CombinedExtremeRankingCard(
    comparableMetrics: List<MapMetric>,
    selectedMetric: MapMetric,
    onSelectMetric: (MapMetric) -> Unit,
    ranking: CombinedExtremeRanking,
    onSelectAachenStation: (Sensor) -> Unit,
    onSelectMannheimStation: (MannheimClimateStation) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Doppel-Ranking (Top 3 & Flop 3)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                comparableMetrics.forEach { m ->
                    val active = m == selectedMetric
                    FilterChip(
                        selected = active,
                        onClick = { onSelectMetric(m) },
                        label = { Text(m.shortLabel, style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = {
                            Icon(m.icon, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    )
                }
            }

            if (ranking.top.isEmpty()) {
                Text(
                    text = "Aktuell keine gemeinsamen Messwerte für ${selectedMetric.label}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Höchstwerte",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD84315)
                )
                ranking.top.forEachIndexed { idx, entry ->
                    ExtremeRankingRow(
                        rank = idx + 1,
                        entry = entry,
                        metric = selectedMetric,
                        onClick = {
                            entry.aachenSensor?.let(onSelectAachenStation)
                            entry.mannheimStation?.let(onSelectMannheimStation)
                        }
                    )
                }
                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
                Text(
                    text = "Tiefstwerte",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1565C0)
                )
                ranking.bottom.forEachIndexed { idx, entry ->
                    ExtremeRankingRow(
                        rank = idx + 1,
                        entry = entry,
                        metric = selectedMetric,
                        onClick = {
                            entry.aachenSensor?.let(onSelectAachenStation)
                            entry.mannheimStation?.let(onSelectMannheimStation)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtremeRankingRow(
    rank: Int,
    entry: CombinedStationEntry,
    metric: MapMetric,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isMa = entry.cityCode == "MA"
    val badgeColor = if (isMa) MANNHEIM_ACCENT_COLOR else AACHEN_ACCENT_COLOR
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$rank.",
            style = MaterialTheme.typography.labelMedium,
            color = cs.onSurfaceVariant,
            modifier = Modifier.width(18.dp)
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeColor.copy(alpha = 0.16f)
        ) {
            Text(
                text = entry.cityCode,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Text(
            text = entry.displayName,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${formatNum(entry.value, metric.minDecimals)} ${metric.unit}".trim(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (metric == MapMetric.TEMPERATURE) composeTempColor(entry.value)
            else Color(fixedColorForMetric(metric, entry.value))
        )
    }
}

// ---------------------------------------------------------------------------
// UI 5: OPEN-DATA TAGESGANG (24H), ABKÜHLUNGSRATE & 30-TAGE-KLIMATAGE
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OpenDataHistoryComparisonCard(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    bundle24h: Comparison24hBundle?,
    loading24h: Boolean,
    bundle30d: Comparison30dBundle?,
    loading30d: Boolean
) {
    val cs = MaterialTheme.colorScheme
    var selectedAcSeries by remember { mutableStateOf("Ø Aachen") }
    var selectedMaSeries by remember { mutableStateOf("Ø Mannheim") }
    var acMenuOpen by remember { mutableStateOf(false) }
    var maMenuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Verlauf & Klimatage",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                }
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { onSelectTab(0) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = {}
                    ) { Text("Tagesgang", style = MaterialTheme.typography.labelSmall) }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { onSelectTab(1) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = {}
                    ) { Text("30 Tage", style = MaterialTheme.typography.labelSmall) }
                }
            }

            if (selectedTab == 0) {
                if (loading24h && bundle24h == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LoadingIndicator(modifier = Modifier.size(20.dp), color = MANNHEIM_ACCENT_COLOR)
                        Spacer(Modifier.width(10.dp))
                        Text("Lade Open-Data-Tagesgang…", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                } else if (bundle24h == null) {
                    Text(
                        text = "Open-Data-Tagesarchiv von Mannheim aktuell nicht erreichbar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "Aachen (letzte 24h) vs. Mannheim Open-Data-Archiv (${bundle24h.mannheimArchive.dateLabel}, ${bundle24h.mannheimArchive.sensorCount} Sensoren)",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )

                    // Station / District Pickers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { acMenuOpen = true },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(AACHEN_ACCENT_COLOR))
                                Spacer(Modifier.width(5.dp))
                                Text(selectedAcSeries, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(expanded = acMenuOpen, onDismissRequest = { acMenuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Ø Aachen (alle)", fontWeight = FontWeight.Bold) },
                                    onClick = { selectedAcSeries = "Ø Aachen"; acMenuOpen = false }
                                )
                                bundle24h.aachenByStation.keys.forEach { stName ->
                                    DropdownMenuItem(
                                        text = { Text(stName) },
                                        onClick = { selectedAcSeries = stName; acMenuOpen = false }
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { maMenuOpen = true },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(MANNHEIM_ACCENT_COLOR))
                                Spacer(Modifier.width(5.dp))
                                Text(selectedMaSeries, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            DropdownMenu(expanded = maMenuOpen, onDismissRequest = { maMenuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Ø Mannheim (alle)", fontWeight = FontWeight.Bold) },
                                    onClick = { selectedMaSeries = "Ø Mannheim"; maMenuOpen = false }
                                )
                                bundle24h.mannheimArchive.byDistrict.keys.forEach { dist ->
                                    DropdownMenuItem(
                                        text = { Text(dist) },
                                        onClick = { selectedMaSeries = dist; maMenuOpen = false }
                                    )
                                }
                            }
                        }
                    }

                    val acPts = remember(bundle24h, selectedAcSeries) {
                        if (selectedAcSeries == "Ø Aachen") bundle24h.aachenCityByHour
                        else bundle24h.aachenByStation[selectedAcSeries] ?: bundle24h.aachenCityByHour
                    }
                    val maPts = remember(bundle24h, selectedMaSeries) {
                        if (selectedMaSeries == "Ø Mannheim") bundle24h.mannheimArchive.cityAvgByHour
                        else bundle24h.mannheimArchive.byDistrict[selectedMaSeries] ?: bundle24h.mannheimArchive.cityAvgByHour
                    }

                    val acSeries = remember(acPts) { (0..23).map { h -> acPts.firstOrNull { it.hourOfDay == h }?.tempC } }
                    val maSeries = remember(maPts) { (0..23).map { h -> maPts.firstOrNull { it.hourOfDay == h }?.tempC } }
                    val labels = remember { (0..23).map { String.format(Locale.GERMANY, "%02d:00", it) } }

                    DualCityLineChart(
                        labels = labels,
                        aachenValues = acSeries,
                        mannheimValues = maSeries,
                        aachenLabel = selectedAcSeries,
                        mannheimLabel = selectedMaSeries,
                        unit = "°C"
                    )

                    // Evening cooling rate comparison
                    val (acPeakH, acPeakT, acCool) = remember(acPts) { CityComparisonEngine.computeCoolingRate(acPts) }
                    val (maPeakH, maPeakT, maCool) = remember(maPts) { CityComparisonEngine.computeCoolingRate(maPts) }
                    if (acCool != null || maCool != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.NightsStay, contentDescription = null, tint = cs.primary, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = "Abendliche Abkühlungsrate (nach Tagesmaximum)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = cs.onSurface
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CoolingRateMiniCol(
                                        title = selectedAcSeries,
                                        accent = AACHEN_ACCENT_COLOR,
                                        coolingRate = acCool,
                                        peakHour = acPeakH,
                                        peakTemp = acPeakT,
                                        modifier = Modifier.weight(1f)
                                    )
                                    CoolingRateMiniCol(
                                        title = selectedMaSeries,
                                        accent = MANNHEIM_ACCENT_COLOR,
                                        coolingRate = maCool,
                                        peakHour = maPeakH,
                                        peakTemp = maPeakT,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // 30-DAY TAB
                if (loading30d && bundle30d == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LoadingIndicator(modifier = Modifier.size(20.dp), color = MANNHEIM_ACCENT_COLOR)
                        Spacer(Modifier.width(10.dp))
                        Text("Lade 30-Tage-Archive aus Mannheim & Aachen…", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                } else if (bundle30d == null) {
                    Text(
                        text = "30-Tage-Archivdaten konnten nicht geladen werden.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                } else {
                    val allDates = remember(bundle30d) {
                        (bundle30d.aachenDays.map { it.dateIso } + bundle30d.mannheimDays.map { it.dateIso })
                            .distinct()
                            .sorted()
                            .takeLast(30)
                    }
                    val acMap = remember(bundle30d) { bundle30d.aachenDays.associateBy { it.dateIso } }
                    val maMap = remember(bundle30d) { bundle30d.mannheimDays.associateBy { it.dateIso } }
                    val labels = remember(allDates) {
                        allDates.map { iso ->
                            val p = iso.split("-")
                            if (p.size == 3) "${p[2]}.${p[1]}." else iso
                        }
                    }
                    val acVals = remember(allDates, acMap) { allDates.map { acMap[it]?.avgTemp } }
                    val maVals = remember(allDates, maMap) { allDates.map { maMap[it]?.avgTemp } }

                    Text(
                        text = "Tagesmittel-Temperatur über die letzten ${allDates.size} Tage",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )

                    DualCityLineChart(
                        labels = labels,
                        aachenValues = acVals,
                        mannheimValues = maVals,
                        aachenLabel = "Ø Aachen",
                        mannheimLabel = "Ø Mannheim",
                        unit = "°C"
                    )

                    // Climate Days Counter Table
                    ClimateDaysComparisonTable(
                        ac = bundle30d.aachenCounters,
                        ma = bundle30d.mannheimCounters
                    )
                }
            }
        }
    }
}

@Composable
private fun CoolingRateMiniCol(
    title: String,
    accent: Color,
    coolingRate: Double?,
    peakHour: Int?,
    peakTemp: Double?,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val rateText = when {
            coolingRate == null -> "–"
            coolingRate >= 0.05 -> "−${formatNum(coolingRate, 2)} °C/Std."
            coolingRate <= -0.05 -> "+${formatNum(-coolingRate, 2)} °C/Std."
            else -> "±0,0 °C/Std."
        }
        Text(rateText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = cs.onSurface)
        if (peakHour != null && peakTemp != null) {
            Text(
                text = "Max ${formatNum(peakTemp, 1)} °C um ${String.format(Locale.GERMANY, "%02d", peakHour)}h",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ClimateDaysComparisonTable(
    ac: ClimateDaysCounter,
    ma: ClimateDaysCounter
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Klimatage (30 T)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = cs.onSurface, modifier = Modifier.weight(1.4f))
                Text("Aachen", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = AACHEN_ACCENT_COLOR, modifier = Modifier.weight(0.6f))
                Text("Mannheim", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MANNHEIM_ACCENT_COLOR, modifier = Modifier.weight(0.6f))
            }
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.4f))
            ClimateDayRow("30-Tage Ø", ac.avgTemp?.let { "${formatNum(it, 1)} °C" } ?: "–", ma.avgTemp?.let { "${formatNum(it, 1)} °C" } ?: "–")
            ClimateDayRow("Höchstwert (Max)", ac.maxTemp?.let { "${formatNum(it, 1)} °C" } ?: "–", ma.maxTemp?.let { "${formatNum(it, 1)} °C" } ?: "–")
            ClimateDayRow("Tiefstwert (Min)", ac.minTemp?.let { "${formatNum(it, 1)} °C" } ?: "–", ma.minTemp?.let { "${formatNum(it, 1)} °C" } ?: "–")
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.3f))
            ClimateDayRow("Sommertage (≥ 25 °C)", "${ac.summerDays}", "${ma.summerDays}")
            ClimateDayRow("Hitzetage (≥ 30 °C)", "${ac.hotDays}", "${ma.hotDays}")
            ClimateDayRow("Tropennächte (Min ≥ 20 °C)", "${ac.tropicalNights}", "${ma.tropicalNights}")
            ClimateDayRow("Frosttage (Min < 0 °C)", "${ac.frostDays}", "${ma.frostDays}")
            ClimateDayRow("Eistage (Max < 0 °C)", "${ac.iceDays}", "${ma.iceDays}")
        }
    }
}

@Composable
private fun ClimateDayRow(label: String, acText: String, maText: String) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.weight(1.4f))
        Text(acText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface, modifier = Modifier.weight(0.6f))
        Text(maText, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = cs.onSurface, modifier = Modifier.weight(0.6f))
    }
}

@Composable
private fun DualCityLineChart(
    labels: List<String>,
    aachenValues: List<Double?>,
    mannheimValues: List<Double?>,
    aachenLabel: String,
    mannheimLabel: String,
    unit: String
) {
    val cs = MaterialTheme.colorScheme
    val count = labels.size
    if (count < 2) return
    val allNums = (aachenValues.filterNotNull() + mannheimValues.filterNotNull())
    if (allNums.isEmpty()) return

    val rawMin = allNums.min()
    val rawMax = allNums.max()
    val pad = ((rawMax - rawMin) * 0.14).coerceAtLeast(0.8)
    val minY = rawMin - pad
    val maxY = rawMax + pad
    val spanY = (maxY - minY).coerceAtLeast(1.0)

    var selectedIndex by remember(labels) { mutableStateOf<Int?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Scrubber readout or legend
        val idx = selectedIndex?.coerceIn(0, count - 1)
        if (idx != null) {
            val acV = aachenValues.getOrNull(idx)
            val maV = mannheimValues.getOrNull(idx)
            val deltaStr = if (acV != null && maV != null) {
                val d = maV - acV
                " · Δ ${if (d >= 0) "+" else ""}${formatNum(d, 1)} $unit"
            } else ""
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${labels[idx]}  ·  AC: ${acV?.let { "${formatNum(it, 1)} $unit" } ?: "–"}  ·  MA: ${maV?.let { "${formatNum(it, 1)} $unit" } ?: "–"}$deltaStr",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.width(12.dp).height(3.dp).clip(CircleShape).background(AACHEN_ACCENT_COLOR))
                    Text(aachenLabel, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.width(12.dp).height(3.dp).clip(CircleShape).background(MANNHEIM_ACCENT_COLOR))
                    Text(mannheimLabel, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        val gridColor = cs.outlineVariant.copy(alpha = 0.45f)
        val scrubberColor = cs.onSurface.copy(alpha = 0.35f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(cs.surfaceContainer)
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(count) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            selectedIndex = (frac * (count - 1)).roundToInt()
                        }
                    }
                    .pointerInput(count) {
                        detectHorizontalDragGestures(
                            onDragEnd = { },
                            onHorizontalDrag = { change, _ ->
                                val frac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                selectedIndex = (frac * (count - 1)).roundToInt()
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                val stepX = w / (count - 1).coerceAtLeast(1)

                // Horizontal grid lines
                listOf(0f, 0.5f, 1f).forEach { f ->
                    val y = h * f
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }

                fun drawSeries(values: List<Double?>, color: Color) {
                    val path = Path()
                    var started = false
                    values.forEachIndexed { i, v ->
                        if (v == null) {
                            started = false
                        } else {
                            val x = i * stepX
                            val y = h - (((v - minY) / spanY).toFloat().coerceIn(0f, 1f) * h)
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                        }
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                drawSeries(aachenValues, AACHEN_ACCENT_COLOR)
                drawSeries(mannheimValues, MANNHEIM_ACCENT_COLOR)

                // Scrubber vertical line & dots
                val sel = selectedIndex?.coerceIn(0, count - 1)
                if (sel != null) {
                    val x = sel * stepX
                    drawLine(scrubberColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.2.dp.toPx())
                    aachenValues.getOrNull(sel)?.let { v ->
                        val y = h - (((v - minY) / spanY).toFloat().coerceIn(0f, 1f) * h)
                        drawCircle(AACHEN_ACCENT_COLOR, radius = 4.5.dp.toPx(), center = Offset(x, y))
                    }
                    mannheimValues.getOrNull(sel)?.let { v ->
                        val y = h - (((v - minY) / spanY).toFloat().coerceIn(0f, 1f) * h)
                        drawCircle(MANNHEIM_ACCENT_COLOR, radius = 4.5.dp.toPx(), center = Offset(x, y))
                    }
                }
            }

            // Min / Max Y labels tucked cleanly on top-left and bottom-left
            Text(
                text = "${formatNum(rawMax, 1)} $unit",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = cs.onSurfaceVariant,
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                text = "${formatNum(rawMin, 1)} $unit",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = cs.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }

        // X-Axis ticks (Start, 1/3, 2/3, End)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val tickIndices = listOf(0, count / 3, (count * 2) / 3, count - 1).distinct()
            tickIndices.forEach { ti ->
                Text(
                    text = labels[ti],
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}
