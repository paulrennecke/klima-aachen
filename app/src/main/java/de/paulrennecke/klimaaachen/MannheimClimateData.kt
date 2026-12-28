package de.paulrennecke.klimaaachen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// SMART CITY MANNHEIM – STADTKLIMA (MACspeeDZ Partnernetz, api.smartmannheim.de)
// ---------------------------------------------------------------------------

data class MannheimClimateStation(
    val id: String,
    val sensorCode: String,
    val districtName: String,
    val windSensorId: String?,
    val lat: Double,
    val lon: Double,
    val timestampIso: String?,
    val windTimestampIso: String?,
    val temperature: Double?,
    val tempMin: Double?,
    val tempMax: Double?,
    val humidity: Double?,
    val pressureHpa: Double?,
    val solarRadiation: Double?,
    val solarMax: Double?,
    val dewPoint: Double?,
    val windSpeed: Double?,
    val windMin: Double?,
    val windGust3s: Double?,
    val windGust1s: Double?,
    val windDirDeg: Double?,
    val windGustDirDeg: Double?,
    val recentEntries: List<HistoryEntry> = emptyList(),
    val isPrimaryDistrictRep: Boolean = true
) {
    val displayName: String
        get() = if (isPrimaryDistrictRep) "Mannheim $districtName" else "Mannheim $districtName ($sensorCode)"

    fun toClimateSensor(
        referenceLat: Double = 50.7753,
        referenceLon: Double = 6.0839
    ): Sensor = Sensor(
        name = displayName,
        distanceKm = KlimaApi.distanceKm(referenceLat, referenceLon, lat, lon),
        lat = lat,
        lon = lon,
        temperature = temperature,
        tempMin = tempMin,
        tempMax = tempMax,
        humidity = humidity,
        pressure = pressureHpa,
        windSpeed = windSpeed,
        windSpeedMin = windMin,
        gust = windGust3s ?: windGust1s,
        windGust3s = windGust3s,
        windDir = windDirDeg?.let { "${it.roundToInt()}°" } ?: "",
        windDirDeg = windDirDeg,
        windDirGust = windGustDirDeg,
        solarRadiation = solarRadiation,
        observedAtHelix = timestampIso.orEmpty(),
        observedAtWind = windTimestampIso.orEmpty()
    )
}

data class MannheimUnloadedSensor(
    val id: String,
    val sensorCode: String,
    val districtName: String,
    val windSensorId: String?,
    val lat: Double,
    val lon: Double
) {
    val displayName: String
        get() = "Mannheim $districtName ($sensorCode)"
}

object MannheimClimateApi {
    const val SOURCE_URL = "https://smartmannheim.de/datenartikel/das-stadtklima-in-mannheim-im-ueberblick/"
    const val API_DOC_URL = "https://api.smartmannheim.de/doc"
    const val BADGE_COLOR = 0xFF00838F.toInt() // Smart City Mannheim Teal
    val CENTER = 49.4875 to 8.4660

    private const val SENSORS_URL = "https://api.smartmannheim.de/climate/sensors"
    private const val MEASUREMENTS_URL = "https://api.smartmannheim.de/climate/measurements/"
    private const val METADATA_TTL_MS = 60L * 60L * 1000L   // 60 min (limit: 4x/h)
    private const val LIVE_CACHE_TTL_MS = 40L * 60L * 1000L // 40 min (17 districts fit cleanly under 30 req/h)
    private const val ON_DEMAND_CACHE_TTL_MS = 15L * 60L * 1000L
    private const val WIND_CACHE_TTL_MS = 15L * 60L * 1000L
    private const val MAX_REQUESTS_PER_HOUR = 28            // Safety margin under documented 30 req/h
    private const val TARGET_LIVE_STATIONS = 17             // All 17 official Mannheim Stadtbezirke

    private data class RawSensorMeta(
        val id: String,
        val name: String,
        val lat: Double,
        val lon: Double,
        val paramSet: Int
    )

    private data class RepresentativeSpec(
        val climate: RawSensorMeta,
        val wind: RawSensorMeta?,
        val districtName: String
    )

    private data class MannheimDistrictCenter(
        val name: String,
        val lat: Double,
        val lon: Double,
        val priority: Int
    )

    // 17 official Mannheim Stadtbezirke (priority 1..12 picked first for representative city coverage)
    private val DISTRICTS = listOf(
        MannheimDistrictCenter("Innenstadt / Jungbusch", 49.4890, 8.4660, 1),
        MannheimDistrictCenter("Lindenhof", 49.4765, 8.4720, 2),
        MannheimDistrictCenter("Neckarstadt-West", 49.5005, 8.4640, 3),
        MannheimDistrictCenter("Neckarstadt-Ost", 49.5000, 8.4900, 4),
        MannheimDistrictCenter("Oststadt", 49.4835, 8.4855, 5),
        MannheimDistrictCenter("Schwetzingerstadt", 49.4795, 8.4795, 6),
        MannheimDistrictCenter("Käfertal", 49.5150, 8.5150, 7),
        MannheimDistrictCenter("Feudenheim", 49.4930, 8.5320, 8),
        MannheimDistrictCenter("Neckarau", 49.4550, 8.4860, 9),
        MannheimDistrictCenter("Waldhof", 49.5270, 8.4810, 10),
        MannheimDistrictCenter("Sandhofen", 49.5480, 8.4500, 11),
        MannheimDistrictCenter("Rheinau", 49.4330, 8.5280, 12),
        MannheimDistrictCenter("Seckenheim", 49.4650, 8.5550, 13),
        MannheimDistrictCenter("Neuostheim", 49.4750, 8.5140, 14),
        MannheimDistrictCenter("Vogelstang", 49.5130, 8.5450, 15),
        MannheimDistrictCenter("Wallstadt", 49.5000, 8.5620, 16),
        MannheimDistrictCenter("Schönau", 49.5550, 8.4790, 17)
    )

    @Volatile private var cachedSpecs: List<RepresentativeSpec>? = null
    @Volatile private var cachedExtraSensors: List<MannheimUnloadedSensor> = emptyList()
    @Volatile private var cachedSensorNameToDistrict: Map<String, String> = emptyMap()
    @Volatile private var lastMetadataFetchMs: Long = 0L

    @Volatile private var cachedStations: List<MannheimClimateStation>? = null
    @Volatile private var lastLiveFetchMs: Long = 0L

    private val onDemandCache = LinkedHashMap<String, Pair<Long, MannheimClimateStation>>()
    private val windCache = LinkedHashMap<String, Pair<Long, WindSample>>()
    private val rateLimitLock = Any()
    private val recentMeasurementRequestsMs = ArrayDeque<Long>()

    fun remainingHourlyBudget(): Int = synchronized(rateLimitLock) {
        val cutoff = System.currentTimeMillis() - 60L * 60L * 1000L
        while (recentMeasurementRequestsMs.isNotEmpty() && recentMeasurementRequestsMs.first() < cutoff) {
            recentMeasurementRequestsMs.removeFirst()
        }
        (MAX_REQUESTS_PER_HOUR - recentMeasurementRequestsMs.size).coerceAtLeast(0)
    }

    fun getExtraSensors(): List<MannheimUnloadedSensor> = cachedExtraSensors

    private data class WindSample(
        val timestampIso: String?,
        val windSpeed: Double?,
        val windMin: Double?,
        val windGust3s: Double?,
        val windGust1s: Double?,
        val windDirDeg: Double?,
        val windGustDirDeg: Double?
    )

    private fun tryAcquireMeasurementSlot(reserveForManual: Int = 0): Boolean {
        synchronized(rateLimitLock) {
            val now = System.currentTimeMillis()
            val cutoff = now - 60L * 60L * 1000L
            while (recentMeasurementRequestsMs.isNotEmpty() && recentMeasurementRequestsMs.first() < cutoff) {
                recentMeasurementRequestsMs.removeFirst()
            }
            if (recentMeasurementRequestsMs.size >= (MAX_REQUESTS_PER_HOUR - reserveForManual)) {
                return false
            }
            recentMeasurementRequestsMs.addLast(now)
            return true
        }
    }

    private const val BURST_LIMIT = 5                         // Verified server Traefik burst = 5
    private const val TRICKLE_DELAY_MS = 21_500L            // Verified server Retry-After = 20s per token

    private val isTrickleRunning = AtomicBoolean(false)

    private data class HttpJsonResponse(
        val code: Int,
        val body: String?,
        val retryAfterSec: Int?
    )

    private fun httpGetJson(url: String, timeoutMs: Int = 10_000): HttpJsonResponse {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("User-Agent", "KlimaAachenAndroid/1.3 (OpenData)")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val retryAfter = conn.getHeaderField("Retry-After")?.trim()?.toIntOrNull()
            val body = if (code in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
            HttpJsonResponse(code, body, retryAfter)
        } finally {
            conn.disconnect()
        }
    }

    private fun nearestDistrict(lat: Double, lon: Double): MannheimDistrictCenter =
        DISTRICTS.minBy { KlimaApi.distanceKm(lat, lon, it.lat, it.lon) }

    private fun loadRepresentativeSpecs(forceRefresh: Boolean): List<RepresentativeSpec> {
        val now = System.currentTimeMillis()
        val existing = cachedSpecs
        if (!forceRefresh && existing != null && (now - lastMetadataFetchMs) < METADATA_TTL_MS) {
            return existing
        }

        val resp = runCatching { httpGetJson(SENSORS_URL) }.getOrNull()
        val body = resp?.body
        if (body.isNullOrBlank()) return existing.orEmpty()

        val parsed = runCatching {
            val root = JSONObject(body)
            val arr = root.optJSONArray("sensors") ?: return@runCatching emptyList<RepresentativeSpec>()
            val climateSensors = ArrayList<RawSensorMeta>(450)
            val windSensors = ArrayList<RawSensorMeta>(450)

            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val name = obj.optString("name", "").trim()
                val pos = obj.optJSONArray("position") ?: continue
                if (id.isEmpty() || pos.length() < 2) continue
                val lon = pos.optDouble(0, Double.NaN)
                val lat = pos.optDouble(1, Double.NaN)
                if (!lat.isFinite() || !lon.isFinite()) continue
                if (lat !in 49.35..49.65 || lon !in 8.35..8.65) continue
                val ps = obj.optInt("paramSet", -1)
                val meta = RawSensorMeta(id, name.ifEmpty { id.takeLast(6) }, lat, lon, ps)
                when (ps) {
                    0, 2 -> climateSensors.add(meta)
                    1 -> windSensors.add(meta)
                }
            }

            // Group climate sensors by Mannheim Stadtbezirk and pick the best representative per district
            val nameToDistrict = HashMap<String, String>(climateSensors.size * 2)
            val paired = climateSensors.map { c ->
                val district = nearestDistrict(c.lat, c.lon)
                nameToDistrict[c.name] = district.name
                nameToDistrict[c.id] = district.name
                val nearbyWind = windSensors.minByOrNull { w ->
                    KlimaApi.distanceKm(c.lat, c.lon, w.lat, w.lon)
                }?.takeIf { w -> KlimaApi.distanceKm(c.lat, c.lon, w.lat, w.lon) <= 0.08 }
                Triple(c, nearbyWind, district)
            }
            if (nameToDistrict.isNotEmpty()) {
                cachedSensorNameToDistrict = nameToDistrict
            }

            val byDistrict = paired.groupBy { it.third.name }
            val chosen = ArrayList<RepresentativeSpec>(TARGET_LIVE_STATIONS)
            for (district in DISTRICTS.sortedBy { it.priority }) {
                if (chosen.size >= TARGET_LIVE_STATIONS) break
                val candidates = byDistrict[district.name].orEmpty()
                if (candidates.isEmpty()) continue
                val best = candidates.minWithOrNull(
                    compareBy<Triple<RawSensorMeta, RawSensorMeta?, MannheimDistrictCenter>>(
                        { if (it.second != null) 0 else 1 },
                        { if (it.first.name.startsWith("0101-")) 0 else 1 },
                        { KlimaApi.distanceKm(it.first.lat, it.first.lon, district.lat, district.lon) }
                    )
                ) ?: continue
                chosen.add(RepresentativeSpec(best.first, best.second, district.name))
            }
            val chosenIds = chosen.mapTo(mutableSetOf()) { it.climate.id }
            cachedExtraSensors = paired
                .filter { it.first.id !in chosenIds }
                .map { (climate, wind, district) ->
                    MannheimUnloadedSensor(
                        id = climate.id,
                        sensorCode = climate.name,
                        districtName = district.name,
                        windSensorId = wind?.id,
                        lat = climate.lat,
                        lon = climate.lon
                    )
                }
            chosen
        }.getOrDefault(emptyList())

        if (parsed.isNotEmpty()) {
            cachedSpecs = parsed
            lastMetadataFetchMs = now
            return parsed
        }
        return existing.orEmpty()
    }

    private fun JSONObject.optCleanDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isFinite() && v > -900.0) v else null
    }

    private fun parseIsoToEpochMs(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        val formats = arrayOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(iso)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    suspend fun getSensorNameToDistrictMap(): Map<String, String> = withContext(Dispatchers.IO) {
        if (cachedSensorNameToDistrict.isEmpty()) {
            loadRepresentativeSpecs(forceRefresh = false)
        }
        cachedSensorNameToDistrict
    }

    /**
     * Fast initial fetch of the top 5 priority Mannheim districts (fits cleanly inside the
     * verified Traefik burst=5 limit so initial load completes in < 1s without HTTP 429).
     * Remaining districts (6..17) are filled progressively via [trickleRemainingDistricts].
     */
    suspend fun getStations(forceRefresh: Boolean = false): List<MannheimClimateStation> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val prev = cachedStations
            if (!forceRefresh && prev != null && prev.isNotEmpty() && (now - lastLiveFetchMs) < LIVE_CACHE_TTL_MS) {
                return@withContext prev
            }

            val specs = loadRepresentativeSpecs(forceRefresh = false)
            if (specs.isEmpty()) return@withContext prev.orEmpty()

            val prevById = prev.orEmpty().associateBy { it.id }
            val burstSpecs = specs.take(BURST_LIMIT)
            val sem = Semaphore(BURST_LIMIT)
            val hitRateLimit = AtomicBoolean(false)

            val loadedBurst = coroutineScope {
                burstSpecs.map { spec ->
                    async {
                        if (hitRateLimit.get()) return@async prevById[spec.climate.id]
                        if (!tryAcquireMeasurementSlot(reserveForManual = 4)) {
                            return@async prevById[spec.climate.id]
                        }
                        sem.withPermit {
                            if (hitRateLimit.get()) return@withPermit prevById[spec.climate.id]
                            val resp = runCatching {
                                httpGetJson("$MEASUREMENTS_URL${spec.climate.id}")
                            }.getOrNull()
                            if (resp == null) return@withPermit prevById[spec.climate.id]
                            if (resp.code == 429) {
                                hitRateLimit.set(true)
                                return@withPermit prevById[spec.climate.id]
                            }
                            if (resp.body.isNullOrBlank()) return@withPermit prevById[spec.climate.id]
                            parseClimateStation(spec, resp.body, prevById[spec.climate.id])
                        }
                    }
                }.awaitAll().filterNotNull()
            }

            val loadedIds = loadedBurst.mapTo(mutableSetOf()) { it.id }
            val keepPrevious = prev.orEmpty().filter { it.id !in loadedIds }
            val extraLoaded = synchronized(onDemandCache) {
                onDemandCache.values.map { it.second }
            }.filter { ex -> ex.id !in loadedIds && keepPrevious.none { it.id == ex.id } }

            val merged = (loadedBurst + keepPrevious + extraLoaded).sortedWith(
                compareBy<MannheimClimateStation>({ !it.isPrimaryDistrictRep }, { it.districtName }, { it.sensorCode })
            )
            if (merged.isNotEmpty()) {
                cachedStations = merged
                lastLiveFetchMs = now
                return@withContext merged
            }
            prev.orEmpty()
        }

    /**
     * Gently fetches districts 6..17 one-by-one spaced by [TRICKLE_DELAY_MS] (21.5s) to stay
     * cleanly inside Traefik's 20s token-bucket refill and the documented 30 req/h limit.
     */
    suspend fun trickleRemainingDistricts(onUpdate: (List<MannheimClimateStation>) -> Unit) =
        withContext(Dispatchers.IO) {
            if (!isTrickleRunning.compareAndSet(false, true)) return@withContext
            try {
                val specs = loadRepresentativeSpecs(forceRefresh = false)
                if (specs.size <= BURST_LIMIT) return@withContext

                val remaining = specs.drop(BURST_LIMIT)
                for (spec in remaining) {
                    val existing = cachedStations.orEmpty().firstOrNull { it.id == spec.climate.id }
                    if (existing != null && (System.currentTimeMillis() - lastLiveFetchMs) < LIVE_CACHE_TTL_MS) {
                        continue
                    }
                    delay(TRICKLE_DELAY_MS)
                    if (!tryAcquireMeasurementSlot(reserveForManual = 4)) break

                    val resp = runCatching {
                        httpGetJson("$MEASUREMENTS_URL${spec.climate.id}")
                    }.getOrNull() ?: continue

                    if (resp.code == 429) {
                        val waitSec = (resp.retryAfterSec ?: 20).coerceIn(5, 60)
                        delay((waitSec + 1) * 1000L)
                        continue
                    }
                    val body = resp.body ?: continue
                    val parsed = parseClimateStation(spec, body, existing) ?: continue
                    val nextList = (cachedStations.orEmpty().filterNot { it.id == parsed.id } + parsed).sortedWith(
                        compareBy<MannheimClimateStation>({ !it.isPrimaryDistrictRep }, { it.districtName }, { it.sensorCode })
                    )
                    cachedStations = nextList
                    withContext(Dispatchers.Main) {
                        onUpdate(nextList)
                    }
                }
            } finally {
                isTrickleRunning.set(false)
            }
        }

    /** Loads live measurements for a single on-demand Mannheim sensor tapped on the map. */
    suspend fun fetchSingleStation(sensor: MannheimUnloadedSensor): Pair<MannheimClimateStation?, String?> =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val cached = synchronized(onDemandCache) {
                onDemandCache[sensor.id]?.takeIf { (now - it.first) < ON_DEMAND_CACHE_TTL_MS }?.second
            }
            if (cached != null) return@withContext cached to null

            if (!tryAcquireMeasurementSlot(reserveForManual = 0)) {
                return@withContext null to "API-Limit (30 Abrufe/Std.) erreicht – bitte später erneut versuchen"
            }

            val resp = runCatching { httpGetJson("$MEASUREMENTS_URL${sensor.id}") }.getOrNull()
            if (resp == null) {
                return@withContext null to "Verbindung zu Smart City Mannheim fehlgeschlagen"
            }
            if (resp.code == 429) {
                val waitMsg = resp.retryAfterSec?.let { " – bitte ca. $it Sek. warten" } ?: " – bitte kurz warten"
                return@withContext null to "API-Abruflimit aktiv$waitMsg"
            }
            if (resp.code !in 200..299 || resp.body.isNullOrBlank()) {
                return@withContext null to "Sensor ${sensor.sensorCode} liefert aktuell keine Messwerte"
            }

            val spec = RepresentativeSpec(
                climate = RawSensorMeta(sensor.id, sensor.sensorCode, sensor.lat, sensor.lon, 0),
                wind = sensor.windSensorId?.let { RawSensorMeta(it, "", sensor.lat, sensor.lon, 1) },
                districtName = sensor.districtName
            )
            val parsed = parseClimateStation(spec, resp.body, previous = null, isPrimary = false)
                ?: return@withContext null to "Keine aktuellen Messwerte für ${sensor.sensorCode}"

            synchronized(onDemandCache) {
                onDemandCache[sensor.id] = now to parsed
            }
            val current = cachedStations.orEmpty().filterNot { it.id == parsed.id } + parsed
            cachedStations = current.sortedWith(
                compareBy<MannheimClimateStation>({ !it.isPrimaryDistrictRep }, { it.districtName }, { it.sensorCode })
            )
            parsed to null
        }

    private fun parseClimateStation(
        spec: RepresentativeSpec,
        body: String,
        previous: MannheimClimateStation?,
        isPrimary: Boolean = true
    ): MannheimClimateStation? = runCatching {
        val root = JSONObject(body)
        val arr = root.optJSONArray("data") ?: return@runCatching previous
        if (arr.length() == 0) return@runCatching previous

        val latest = arr.optJSONObject(0) ?: return@runCatching previous
        val entries = ArrayList<HistoryEntry>(arr.length())
        for (i in arr.length() - 1 downTo 0) {
            val item = arr.optJSONObject(i) ?: continue
            val ts = item.optString("timestamp", "").takeIf { it.isNotBlank() } ?: continue
            val epochMs = parseIsoToEpochMs(ts) ?: continue
            val t = item.optCleanDouble("temperature")
            val h = item.optCleanDouble("airHumidity")
            val p = item.optCleanDouble("atmosphericPressure")
            val s = item.optCleanDouble("irradiation")
            entries.add(
                HistoryEntry(
                    time = epochMs,
                    temperature = t,
                    humidity = h,
                    windSpeed = null,
                    pressure = p,
                    solarRadiation = s
                )
            )
        }

        val cachedWind = spec.wind?.id?.let { wid ->
            synchronized(windCache) { windCache[wid]?.second }
        }
        MannheimClimateStation(
            id = spec.climate.id,
            sensorCode = spec.climate.name,
            districtName = spec.districtName,
            windSensorId = spec.wind?.id,
            lat = spec.climate.lat,
            lon = spec.climate.lon,
            timestampIso = latest.optString("timestamp", "").takeIf { it.isNotBlank() },
            windTimestampIso = cachedWind?.timestampIso ?: previous?.windTimestampIso,
            temperature = latest.optCleanDouble("temperature"),
            tempMin = latest.optCleanDouble("minTemperature"),
            tempMax = latest.optCleanDouble("maxTemperature"),
            humidity = latest.optCleanDouble("airHumidity"),
            pressureHpa = latest.optCleanDouble("atmosphericPressure"),
            solarRadiation = latest.optCleanDouble("irradiation"),
            solarMax = latest.optCleanDouble("maxIrradiation"),
            dewPoint = latest.optCleanDouble("dewPoint"),
            windSpeed = cachedWind?.windSpeed ?: previous?.windSpeed,
            windMin = cachedWind?.windMin ?: previous?.windMin,
            windGust3s = cachedWind?.windGust3s ?: previous?.windGust3s,
            windGust1s = cachedWind?.windGust1s ?: previous?.windGust1s,
            windDirDeg = cachedWind?.windDirDeg ?: previous?.windDirDeg,
            windGustDirDeg = cachedWind?.windGustDirDeg ?: previous?.windGustDirDeg,
            recentEntries = entries,
            isPrimaryDistrictRep = isPrimary
        )
    }.getOrNull() ?: previous

    /** Enriches a single Mannheim station with live wind measurements on-demand when opened. */
    suspend fun enrichWithWind(station: MannheimClimateStation): MannheimClimateStation =
        withContext(Dispatchers.IO) {
            val wid = station.windSensorId ?: return@withContext station
            val now = System.currentTimeMillis()
            val cached = synchronized(windCache) {
                windCache[wid]?.takeIf { (now - it.first) < WIND_CACHE_TTL_MS }?.second
            }
            val sample = cached ?: run {
                if (!tryAcquireMeasurementSlot(reserveForManual = 0)) return@withContext station
                val resp = runCatching { httpGetJson("$MEASUREMENTS_URL$wid") }.getOrNull()
                if (resp == null || resp.code !in 200..299 || resp.body.isNullOrBlank()) return@withContext station
                val parsed = runCatching {
                    val arr = JSONObject(resp.body).optJSONArray("data") ?: return@runCatching null
                    val latest = arr.optJSONObject(0) ?: return@runCatching null
                    WindSample(
                        timestampIso = latest.optString("timestamp", "").takeIf { it.isNotBlank() },
                        windSpeed = latest.optCleanDouble("averageWindSpeed"),
                        windMin = latest.optCleanDouble("minWindSpeed"),
                        windGust3s = latest.optCleanDouble("windGust3s"),
                        windGust1s = latest.optCleanDouble("windGust1s"),
                        windDirDeg = latest.optCleanDouble("averageWindDirection"),
                        windGustDirDeg = latest.optCleanDouble("windGustDirection")
                    )
                }.getOrNull() ?: return@withContext station
                synchronized(windCache) { windCache[wid] = now to parsed }
                parsed
            }

            val updated = station.copy(
                windTimestampIso = sample.timestampIso,
                windSpeed = sample.windSpeed,
                windMin = sample.windMin,
                windGust3s = sample.windGust3s,
                windGust1s = sample.windGust1s,
                windDirDeg = sample.windDirDeg,
                windGustDirDeg = sample.windGustDirDeg
            )
            cachedStations = cachedStations?.map { if (it.id == updated.id) updated else it }
            updated
        }
}

@Composable
internal fun SubtleMannheimPill(modifier: Modifier = Modifier) {
    val isDark = isSystemInDarkTheme()
    val pillColor = if (isDark) Color(0xFF4DD0E1) else Color(MannheimClimateApi.BADGE_COLOR)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = pillColor.copy(alpha = if (isDark) 0.22f else 0.14f),
        border = BorderStroke(0.75.dp, pillColor.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Text(
            text = "Mannheim",
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Bold,
            color = pillColor,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
        )
    }
}

@Composable
internal fun MannheimStationDetailSheet(
    station: MannheimClimateStation,
    referenceLocation: GeoPoint,
    aachenStations: List<Sensor> = emptyList()
) {
    val cs = MaterialTheme.colorScheme
    var current by remember(station.id) { mutableStateOf(station) }

    LaunchedEffect(station.id) {
        if (station.windSensorId != null && current.windSpeed == null) {
            current = MannheimClimateApi.enrichWithWind(station)
        }
    }

    val distKm = remember(current, referenceLocation) {
        KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, current.lat, current.lon)
    }
    val sensor = remember(current, referenceLocation) {
        current.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StationDetailHeader(
            name = current.displayName,
            subtitle = stationSubtitle("Mannheim · ${current.sensorCode}", distKm, "MACspeeDZ"),
            sourceLabel = "Smart Mannheim",
            sourceUrl = MannheimClimateApi.SOURCE_URL
        )

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cs.secondaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationCity,
                    contentDescription = null,
                    tint = cs.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Partner-Messnetz aus dem Projekt MACspeeDZ (baugleiche Klimasensoren wie in Aachen · Smart City Mannheim, dl-de/by-2-0).",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSecondaryContainer
                )
            }
        }

        StationClimateCardsSection(
            station = sensor,
            allStations = aachenStations,
            stationTrend = null,
            isStale = false,
            showGustColumn = current.windGust3s != null || current.windGust1s != null,
            showWindCard = current.windSpeed != null || current.windGust3s != null || current.windDirDeg != null,
            climateSourceLabel = "Smart City Mannheim"
        )

        if (current.recentEntries.size >= 2) {
            StationExtraCard(
                title = "Letzte 60 Minuten (10-Min.-Takt)",
                icon = Icons.Default.Schedule,
                footer = "Live-Daten über api.smartmannheim.de (Zeitraum: letzte 60 Min.)"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    current.recentEntries.reversed().forEach { pt ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val hhmm = remember(pt.time) {
                                SimpleDateFormat("HH:mm", Locale.GERMANY).apply {
                                    timeZone = TimeZone.getTimeZone("Europe/Berlin")
                                }.format(Date(pt.time))
                            }
                            Text(
                                text = "$hhmm Uhr",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                            val summary = buildList {
                                pt.temperature?.let { add("${formatNum(it, 1)} °C") }
                                pt.humidity?.let { add("${formatNum(it, 0)} %") }
                                pt.pressure?.let { add("${formatNum(it, 0)} hPa") }
                                pt.solarRadiation?.let { if (it > 0.0) add("${formatNum(it, 0)} W/m²") }
                            }.joinToString(" · ")
                            Text(
                                text = summary.ifEmpty { "–" },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurface
                            )
                        }
                    }
                }
            }
        }

        StationIgnoreFooter(
            stationName = current.displayName,
            originalDataUrl = MannheimClimateApi.SOURCE_URL
        )
    }
}
