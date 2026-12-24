package de.paulrennecke.klimaaachen

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.osmdroid.util.GeoPoint
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// 1) FLUGPLATZ AACHEN-MERZBRÜCK (EDKA) – https://wetter-edka.de/
// ---------------------------------------------------------------------------

data class EdkaStation(
    val name: String = EdkaApi.STATION_NAME,
    val lat: Double = EdkaApi.LAT,
    val lon: Double = EdkaApi.LON,
    val altitudeM: Int = EdkaApi.ALTITUDE_M,
    val observedAtIsoUtc: String = "",
    val observedAtLocalText: String = "",
    val metar: String = "",
    val temperature: Double? = null,
    val dewPoint: Double? = null,
    val humidityEstimated: Double? = null,
    val qnhHpa: Double? = null,
    val windDirDeg: Double? = null,
    val windSpeedMs: Double? = null,
    val windSpeedKt: Double? = null,
    val wind2MinDirDeg: Double? = null,
    val wind2MinKt: Double? = null,
    val wind10MinDirDeg: Double? = null,
    val wind10MinKt: Double? = null,
    val gustMaxMs: Double? = null,
    val gustMaxKt: Double? = null,
    val crosswindKt: Double? = null,
    val sunriseUtc: String = "",
    val sunsetUtc: String = ""
) {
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
        humidity = humidityEstimated,
        pressure = qnhHpa,
        windSpeed = windSpeedMs,
        windSpeedDesc = LanuvApi.beaufortDescriptionDe(windSpeedMs),
        windSpeedMin = null,
        gust = gustMaxMs,
        windGust3s = gustMaxMs,
        windDir = LanuvApi.germanCompassLabel(windDirDeg),
        windDirDeg = windDirDeg,
        solarRadiation = null,
        observedAtHelix = observedAtIsoUtc,
        observedAtWind = observedAtIsoUtc,
        isPinned = isPinned
    )
}

object EdkaApi {
    const val STATION_NAME = "Flugplatz Merzbrück"
    const val SOURCE_URL = "https://wetter-edka.de/"
    // Flugplatz Aachen-Merzbrück (EDKA), 188 m ü. NN
    const val LAT = 50.8232
    const val LON = 6.1864
    const val ALTITUDE_M = 188
    const val BADGE_COLOR = 0xFF00838F.toInt() // Aviation Teal

    private const val KT_TO_MS = 0.514444
    private const val CACHE_TTL_MS = 3L * 60L * 1000L

    @Volatile
    private var cachedStation: EdkaStation? = null

    @Volatile
    private var lastFetchedMs: Long = 0L

    suspend fun getCurrentStation(forceRefresh: Boolean = false): EdkaStation? =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val prev = cachedStation
            if (!forceRefresh && prev != null && (nowMs - lastFetchedMs) < CACHE_TTL_MS) {
                return@withContext prev
            }
            val html = runCatching { DwdOrsbachApi.httpGetUtf8(SOURCE_URL) }.getOrNull()
                ?: return@withContext prev
            val parsed = parseHtml(html) ?: return@withContext prev
            cachedStation = parsed
            lastFetchedMs = nowMs
            parsed
        }

    internal fun parseHtml(html: String): EdkaStation? {
        val clean = html
            .replace("&#x202F;", " ")
            .replace("&nbsp;", " ")
            .replace("&ndash;", "–")

        val metar = Regex("""\[\s*(EDKA[^\]]+)\]""").find(clean)?.groupValues?.get(1)?.trim() ?: ""
        val sunrise = Regex("""Sunrise:\s*([0-9:]+)\s*UTC""", RegexOption.IGNORE_CASE).find(clean)?.groupValues?.get(1) ?: ""
        val sunset = Regex("""Sunset:\s*([0-9:]+)\s*UTC""", RegexOption.IGNORE_CASE).find(clean)?.groupValues?.get(1) ?: ""
        val dateRaw = Regex("""(\d{8})-(\d{4})\s*UTC""").find(clean)

        var isoUtc = ""
        var localText = ""
        if (dateRaw != null) {
            runCatching {
                val parsedDate = SimpleDateFormat("yyyyMMdd HHmm", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse("${dateRaw.groupValues[1]} ${dateRaw.groupValues[2]}")
                if (parsedDate != null) {
                    isoUtc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                        timeZone = TimeZone.getTimeZone("UTC")
                    }.format(parsedDate)
                    localText = SimpleDateFormat("dd.MM.yyyy, HH:mm 'Uhr'", Locale.GERMANY).apply {
                        timeZone = TimeZone.getTimeZone("Europe/Berlin")
                    }.format(parsedDate)
                }
            }
        }

        val temp = Regex("""Temp:</td>\s*<td>\s*(-?[\d.,]+)\s*°C""", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()
        val dewP = Regex("""DewP:</td>\s*<td>\s*(-?[\d.,]+)\s*°C""", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()
        val qnh = Regex("""QNH:</td>\s*<td>\s*([\d.,]+)\s*hPa""", RegexOption.IGNORE_CASE)
            .find(clean)?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()

        fun parseWindRow(label: String): Pair<Double?, Double?> {
            val m = Regex(
                """$label:</td>\s*<td>\s*([\d.,]+)°?\s*</td>\s*<td>\s*([\d.,]+)\s*kt""",
                RegexOption.IGNORE_CASE
            ).find(clean) ?: return null to null
            val dir = m.groupValues[1].replace(",", ".").toDoubleOrNull()
            val kt = m.groupValues[2].replace(",", ".").toDoubleOrNull()
            return dir to kt
        }

        val (instDir, instKt) = parseWindRow("Inst")
        val (w2Dir, w2Kt) = parseWindRow("2min")
        val (w10Dir, w10Kt) = parseWindRow("10min")

        val extremKt = Regex(
            """Extrem:</td>\s*<td>[^<]*</td>\s*<td>\s*([\d.,]+)\s*kt""",
            RegexOption.IGNORE_CASE
        ).find(clean)?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()

        val crosswindKt = Regex(
            """Crosswind:</td>\s*<td>\s*</td>\s*<td>\s*([\d.,]+)\s*kt""",
            RegexOption.IGNORE_CASE
        ).find(clean)?.groupValues?.get(1)?.replace(",", ".")?.toDoubleOrNull()

        if (temp == null && qnh == null && w10Kt == null && instKt == null) return null

        // Estimate relative humidity from exact Temperature & DewPoint via Magnus formula
        val estimatedRh = if (temp != null && dewP != null) {
            val rh = 100.0 * exp((17.625 * dewP) / (243.04 + dewP)) / exp((17.625 * temp) / (243.04 + temp))
            rh.coerceIn(1.0, 100.0)
        } else null

        val primaryWindKt = w10Kt ?: w2Kt ?: instKt
        val primaryWindDir = w10Dir ?: w2Dir ?: instDir

        return EdkaStation(
            observedAtIsoUtc = isoUtc,
            observedAtLocalText = localText,
            metar = metar,
            temperature = temp,
            dewPoint = dewP,
            humidityEstimated = estimatedRh,
            qnhHpa = qnh,
            windDirDeg = primaryWindDir,
            windSpeedMs = primaryWindKt?.let { it * KT_TO_MS },
            windSpeedKt = primaryWindKt,
            wind2MinDirDeg = w2Dir,
            wind2MinKt = w2Kt,
            wind10MinDirDeg = w10Dir,
            wind10MinKt = w10Kt,
            gustMaxMs = extremKt?.let { it * KT_TO_MS },
            gustMaxKt = extremKt,
            crosswindKt = crosswindKt,
            sunriseUtc = sunrise,
            sunsetUtc = sunset
        )
    }
}

@Composable
internal fun SubtleEdkaPill(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val pillColor = if (isDark) Color(0xFF4DD0E1) else Color(EdkaApi.BADGE_COLOR)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = pillColor.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, pillColor.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = "EDKA",
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = pillColor,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
        )
    }
}

@Composable
internal fun EdkaDetailSheet(
    station: EdkaStation,
    allStations: List<Sensor>,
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
    val climateSensor = remember(station, referenceLocation, pinned) {
        station.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude, isPinned = pinned)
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
                                    Intent(Intent.ACTION_VIEW, EdkaApi.SOURCE_URL.toUri()).apply {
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
                            Text("EDKA", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "wetter-edka.de öffnen", tint = cs.onSurfaceVariant, modifier = Modifier.size(11.dp))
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
            Text(
                text = "Würselen / Merzbrück · ${String.format(Locale.GERMANY, "%.1f", distanceKm)} km · ${station.altitudeM} m ü. NN · RWY 07/25",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }

        StationClimateCardsSection(
            station = climateSensor,
            allStations = allStations,
            stationTrend = null,
            isStale = climateSensor.isStale(),
            showGustColumn = station.gustMaxMs != null,
            climateSourceLabel = "Flugplatzwetter EDKA (Feuchte aus Taupunkt berechnet)",
            windSourceLabel = "Flugplatz EDKA 10-Min-Wind & Extremböen"
        )

        // Aviation METAR & Runway Wind Card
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = Color(EdkaApi.BADGE_COLOR), modifier = Modifier.size(16.dp))
                    Text(
                        text = "Flugwetter & METAR (EDKA)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (station.metar.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = station.metar,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = cs.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(shape = RoundedCornerShape(14.dp), color = cs.surfaceContainerHigh, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Wind (kt)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            Text(
                                text = station.wind10MinKt?.let { "${formatNum(it, 1)} kt" } ?: "–",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Querwind: ${station.crosswindKt?.let { "${formatNum(it, 1)} kt" } ?: "–"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = cs.surfaceContainerHigh, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.WbTwilight, contentDescription = null, tint = cs.primary, modifier = Modifier.size(12.dp))
                                Text("Sonne (UTC)", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            }
                            Text(
                                text = if (station.sunriseUtc.isNotBlank()) "${station.sunriseUtc} – ${station.sunsetUtc}" else "–",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "QNH: ${station.qnhHpa?.let { "${formatNum(it, 0)} hPa" } ?: "–"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                Text(
                    text = "Stand: ${station.observedAtLocalText.ifBlank { "aktuell" }} · Quelle: wetter-edka.de (automatisch ermittelt, ersetzt keine Flugwetterberatung).",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 2) RWTH KLIMAGEO STATIONEN (AACHEN-HÖRN & WOFFELSBACH-WILDENHOF)
//    Live-Messwerte via On-Device OCR aus den 10-Min-PNGs + Originalgrafiken
// ---------------------------------------------------------------------------

data class KlimageoChartSpec(val title: String, val shortLabel: String, val url: String)

enum class RwthKlimageoStationId(
    val id: String,
    val displayName: String,
    val shortMapLabel: String,
    val subtitlePlace: String,
    val lat: Double,
    val lon: Double,
    val altitudeM: Int,
    val sourceUrl: String,
    val charts: List<KlimageoChartSpec>
) {
    HOERN(
        id = "hoern",
        displayName = "RWTH Aachen-Hörn",
        shortMapLabel = "Hörn",
        subtitlePlace = "Aachen-Hörn",
        lat = 50.7795,
        lon = 6.0601,
        altitudeM = 222,
        sourceUrl = "https://www.klimageo.rwth-aachen.de/cms/klimageo/Das-Lehr-und-Forschungsgebiet/Ausstattung/Wetterstationen/Klimamessstation-Aachen-Hoern/~shdh/Aktuelle-Messdaten-und-graphische-Darste/",
        charts = listOf(
            KlimageoChartSpec("Aktuelle Messwerte (10-Min-Takt)", "Aktuell", "https://download.cms.rwth-aachen.de/klimageo/WetterdatenACHoern.png"),
            KlimageoChartSpec("Aktuelle Verlaufsgrafik", "Verlauf", "https://download.cms.rwth-aachen.de/klimageo/WettergrafikACHoern.png"),
            KlimageoChartSpec("Langzeitverlauf Aachen-Hörn", "Langzeit", "https://download.cms.rwth-aachen.de/klimageo/WetterdatenACHoernlang.png")
        )
    ),
    WILDENHOF(
        id = "wildenhof",
        displayName = "RWTH Wildenhof",
        shortMapLabel = "Wildenhof",
        subtitlePlace = "Woffelsbach · Rursee",
        lat = 50.63139,
        lon = 6.40361,
        altitudeM = 288,
        sourceUrl = "https://www.klimageo.rwth-aachen.de/cms/klimageo/Das-Lehr-und-Forschungsgebiet/Ausstattung/Wetterstationen/Klimamessstation-Woffelsbach-Wildenhof/~shfk/Aktuelle-Messdaten-und-Graphische-Darste/",
        charts = listOf(
            KlimageoChartSpec("Aktuelle Messwerte (10-Min-Takt)", "Aktuell", "https://download.cms.rwth-aachen.de/klimageo/WetterdatenWildenhof.png"),
            KlimageoChartSpec("Aktuelle Verlaufsgrafik", "Verlauf", "https://download.cms.rwth-aachen.de/klimageo/WettergrafikWildenhof.png"),
            KlimageoChartSpec("Langzeitverlauf Wildenhof", "Langzeit", "https://download.cms.rwth-aachen.de/klimageo/WetterdatenWildenhoflang.png")
        )
    )
}

data class RwthKlimageoStation(
    val stationId: RwthKlimageoStationId,
    val observedAtText: String = "",
    val observedAtIsoUtc: String = "",
    val temperature: Double? = null,
    val humidity: Double? = null,
    val soilTemp5Cm: Double? = null,
    val soilTemp50Cm: Double? = null,
    val windSpeed: Double? = null,
    val windDirDeg: Double? = null,
    val pressureLocal: Double? = null,
    val pressureSeaLevel: Double? = null,
    val solarRadiation: Double? = null,
    val radiationBalance: Double? = null
) {
    val name: String get() = stationId.displayName
    val lat: Double get() = stationId.lat
    val lon: Double get() = stationId.lon
    val altitudeM: Int get() = stationId.altitudeM

    val hasAnyReading: Boolean
        get() = temperature != null || humidity != null || windSpeed != null || pressureLocal != null || solarRadiation != null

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
        solarRadiation = solarRadiation,
        observedAtHelix = observedAtIsoUtc,
        observedAtWind = observedAtIsoUtc,
        isPinned = isPinned
    )
}

object RwthKlimageoApi {
    const val SOURCE_URL = "https://www.klimageo.rwth-aachen.de/"
    private const val CACHE_TTL_MS = 5L * 60L * 1000L
    private const val ALPHA_THRESHOLD = 95

    private val cachedStations = HashMap<RwthKlimageoStationId, RwthKlimageoStation>()
    private val lastFetchedMs = HashMap<RwthKlimageoStationId, Long>()

    // Quantized 8x12 normalized alpha templates (0..F -> 0..1) for Matplotlib DejaVu Sans digits 0..9
    // used in the RWTH Klimageo 600x400 table PNGs (zero external dependencies, <2ms offline).
    private val digitTemplates: Array<FloatArray> = arrayOf(
        "08CDDC706E9229E5B920029BB920029BD500015DE400004DE400004DD600016DB92003AAB92003AA5DB55BD506ACC950",
        "689A7000999DB0001009B0000009B0000009B0000009B0000009B0000009B0000009B0000009B000577CD8777AAAAAA8",
        "38898441DBB8AEE62000099C0000077C00000AAA00005DD400009CC10008C220088D20004DD60000DDD888879AAAAAA9",
        "39AAA84069777BD3000002D7000001D700555BB302BCCE8001677BB2000002B8000001AA100002C8AA889DC348A99620",
        "00025B700019ADA0006A8AA0008979A004C229A01B5019A07A1119A1CCBBBDEA56666CB644445BB4000019A000001880",
        "7BBBBBA29B86666199400000996221009DCCB85064446BF4000007B90000038C0000049B100005AA86557EC59BCBB750",
        "016ABB920BC876856D4110007B222110BB9CBC72CDA337C7DD30019CCA10005D9B10007C8C30018C2E9447E604ABBA60",
        "9CCCCCC8344447E6000008E1000009D100002D8000036D300007AA10000DD500004ED100005EC10001AA700003B42000",
        "158998515DA66AD5AA1001AAA91001AA5D9559C419DCCDA14AA77AB4B810019BD600007CC810019B6EB77BE604799740",
        "16AAA9306D855AC2C80001C7D60001B9C80001DB7E855AEC2BBAAABC014553AB000003E7000006E44B8AAE8028999400"
    ).map { hex ->
        FloatArray(96) { i -> hex[i].digitToInt(16) / 15f }
    }.toTypedArray()

    private data class GlyphBox(
        val x0: Int,
        val x1: Int,
        val y0: Int,
        val y1: Int,
        val relY0: Int,
        val relY1: Int
    ) {
        val w: Int get() = x1 - x0 + 1
        val h: Int get() = y1 - y0 + 1
    }

    suspend fun loadChartBitmap(url: String): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 15_000
                setRequestProperty("User-Agent", "KlimaAachenApp/1.3")
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching null
                val opts = BitmapFactory.Options().apply {
                    inScaled = false
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                conn.inputStream.use { BitmapFactory.decodeStream(it, null, opts) }
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun extractRows(pixels: IntArray, width: Int, height: Int): List<IntRange> {
        val rows = mutableListOf<IntRange>()
        var inRow = false
        var y0 = 0
        for (y in 0 until height) {
            val rowOff = y * width
            var hasInk = false
            for (x in 0 until width) {
                if (((pixels[rowOff + x] ushr 24) and 0xFF) > ALPHA_THRESHOLD) {
                    hasInk = true
                    break
                }
            }
            if (hasInk && !inRow) {
                inRow = true
                y0 = y
            } else if (!hasInk && inRow) {
                inRow = false
                if (y - y0 >= 6) rows.add(y0 until y)
            }
        }
        if (inRow && height - y0 >= 6) rows.add(y0 until height)
        return rows
    }

    private fun extractGlyphs(
        pixels: IntArray,
        width: Int,
        y0: Int,
        y1: Int,
        xMin: Int,
        xMax: Int
    ): List<GlyphBox> {
        val glyphs = mutableListOf<GlyphBox>()
        val clampedMin = xMin.coerceIn(0, width - 1)
        val clampedMax = xMax.coerceIn(clampedMin, width - 1)
        var inGlyph = false
        var gx0 = 0
        for (x in clampedMin..clampedMax) {
            var hasInk = false
            for (y in y0..y1) {
                if (((pixels[y * width + x] ushr 24) and 0xFF) > ALPHA_THRESHOLD) {
                    hasInk = true
                    break
                }
            }
            if (hasInk && !inGlyph) {
                inGlyph = true
                gx0 = x
            } else if (!hasInk && inGlyph) {
                inGlyph = false
                val gx1 = x - 1
                var gy0 = y1
                var gy1 = y0
                for (yy in y0..y1) {
                    val off = yy * width
                    for (xx in gx0..gx1) {
                        if (((pixels[off + xx] ushr 24) and 0xFF) > ALPHA_THRESHOLD) {
                            if (yy < gy0) gy0 = yy
                            if (yy > gy1) gy1 = yy
                        }
                    }
                }
                glyphs.add(GlyphBox(gx0, gx1, gy0, gy1, gy0 - y0, gy1 - y0))
            }
        }
        return glyphs
    }

    private fun matchDigit(pixels: IntArray, width: Int, g: GlyphBox): Char {
        val sample = FloatArray(96)
        val gw = g.w.toFloat()
        val gh = g.h.toFloat()
        for (ry in 0 until 12) {
            val iy = floor(g.y0 + (ry + 0.5f) * gh / 12f).toInt().coerceIn(g.y0, g.y1)
            val rowOff = iy * width
            for (rx in 0 until 8) {
                val ix = floor(g.x0 + (rx + 0.5f) * gw / 8f).toInt().coerceIn(g.x0, g.x1)
                sample[ry * 8 + rx] = ((pixels[rowOff + ix] ushr 24) and 0xFF) / 255f
            }
        }
        var bestDigit = '0'
        var bestDist = Float.MAX_VALUE
        for (d in 0..9) {
            val tmpl = digitTemplates[d]
            var dist = 0f
            for (i in 0 until 96) {
                val diff = sample[i] - tmpl[i]
                dist += diff * diff
            }
            if (dist < bestDist) {
                bestDist = dist
                bestDigit = ('0'.code + d).toChar()
            }
        }
        return bestDigit
    }

    private fun readNumericValue(
        pixels: IntArray,
        width: Int,
        row: IntRange,
        minVal: Double,
        maxVal: Double
    ): Double? {
        val glyphs = extractGlyphs(pixels, width, row.first, row.last, 380, minOf(540, width - 1))
        val sb = StringBuilder()
        var prevX1 = -1
        for (g in glyphs) {
            if (prevX1 >= 0 && (g.x0 - prevX1) >= 5) break
            // Stop before superscript degree symbol (°) directly following wind direction
            if (g.h <= 6 && g.relY1 <= 7 && g.relY0 <= 2) break
            prevX1 = g.x1
            when {
                g.h <= 3 && g.w >= 3 -> sb.append('-')
                g.w <= 3 && g.h <= 5 -> sb.append('.')
                g.w <= 3 && g.h >= 6 -> break
                else -> sb.append(matchDigit(pixels, width, g))
            }
        }
        val parsed = sb.toString().toDoubleOrNull() ?: return null
        return parsed.takeIf { it in minVal..maxVal }
    }

    private fun readTimestamp(pixels: IntArray, width: Int, row: IntRange): Pair<String, String>? {
        val glyphs = extractGlyphs(pixels, width, row.first, row.last, 65, minOf(215, width - 1))
        val dateSb = StringBuilder()
        val timeSb = StringBuilder()
        var inTime = false
        var prevX1 = -1
        for (g in glyphs) {
            if (prevX1 >= 0 && (g.x0 - prevX1) >= 5) {
                if (!inTime) inTime = true else break
            }
            prevX1 = g.x1
            val ch = when {
                g.h <= 3 && g.w >= 3 -> '-'
                g.w <= 3 && g.h >= 6 -> ':'
                else -> matchDigit(pixels, width, g)
            }
            if (!inTime) dateSb.append(ch) else timeSb.append(ch)
        }
        val raw = "$dateSb $timeSb".trim()
        if (!Regex("""20\d{2}-\d{2}-\d{2} \d{2}:\d{2}(?::\d{2})?""").matches(raw)) return null
        return runCatching {
            val mezTz = TimeZone.getTimeZone("GMT+1")
            val pattern = if (raw.length >= 19) "yyyy-MM-dd HH:mm:ss" else "yyyy-MM-dd HH:mm"
            val d = SimpleDateFormat(pattern, Locale.US).apply { timeZone = mezTz }.parse(raw)
                ?: return@runCatching null
            val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(d)
            val display = SimpleDateFormat("dd.MM., HH:mm 'Uhr'", Locale.GERMANY).apply {
                timeZone = TimeZone.getTimeZone("Europe/Berlin")
            }.format(d)
            iso to display
        }.getOrNull()
    }

    internal fun parseBitmap(
        stationId: RwthKlimageoStationId,
        bitmap: Bitmap
    ): RwthKlimageoStation = runCatching {
        val width = bitmap.width
        val height = bitmap.height
        if (width < 500 || height < 280) return@runCatching RwthKlimageoStation(stationId = stationId)

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val rows = extractRows(pixels, width, height)

        var latestTsIso = ""
        var latestTsText = ""
        fun acceptTimestamp(rowIdx: Int) {
            if (rowIdx !in rows.indices) return
            val (iso, text) = readTimestamp(pixels, width, rows[rowIdx]) ?: return
            if (iso > latestTsIso) {
                latestTsIso = iso
                latestTsText = text
            }
        }

        fun valueAt(rowIdx: Int, minVal: Double, maxVal: Double): Double? {
            if (rowIdx !in rows.indices) return null
            return readNumericValue(pixels, width, rows[rowIdx], minVal, maxVal)
        }

        when (stationId) {
            RwthKlimageoStationId.HOERN -> {
                if (rows.size < 15) return@runCatching RwthKlimageoStation(stationId = stationId)
                acceptTimestamp(4)
                acceptTimestamp(9)
                RwthKlimageoStation(
                    stationId = stationId,
                    observedAtText = latestTsText,
                    observedAtIsoUtc = latestTsIso,
                    temperature = valueAt(5, -40.0, 55.0),
                    humidity = valueAt(6, 0.0, 100.0),
                    soilTemp5Cm = valueAt(7, -25.0, 45.0),
                    soilTemp50Cm = valueAt(8, -25.0, 45.0),
                    windSpeed = valueAt(10, 0.0, 75.0),
                    windDirDeg = valueAt(11, 0.0, 360.0),
                    pressureLocal = valueAt(12, 850.0, 1080.0),
                    pressureSeaLevel = valueAt(13, 850.0, 1080.0),
                    solarRadiation = valueAt(14, 0.0, 1600.0)
                )
            }
            RwthKlimageoStationId.WILDENHOF -> {
                if (rows.size < 11) return@runCatching RwthKlimageoStation(stationId = stationId)
                acceptTimestamp(4)
                RwthKlimageoStation(
                    stationId = stationId,
                    observedAtText = latestTsText,
                    observedAtIsoUtc = latestTsIso,
                    temperature = valueAt(5, -40.0, 55.0),
                    humidity = valueAt(6, 0.0, 100.0),
                    windSpeed = valueAt(7, 0.0, 75.0),
                    windDirDeg = valueAt(8, 0.0, 360.0),
                    solarRadiation = valueAt(9, 0.0, 1600.0),
                    radiationBalance = valueAt(10, -400.0, 1200.0)
                )
            }
        }
    }.getOrElse { RwthKlimageoStation(stationId = stationId) }

    suspend fun getStation(
        stationId: RwthKlimageoStationId,
        forceRefresh: Boolean = false
    ): RwthKlimageoStation {
        val nowMs = System.currentTimeMillis()
        val prev = synchronized(cachedStations) { cachedStations[stationId] }
        val prevTime = synchronized(lastFetchedMs) { lastFetchedMs[stationId] ?: 0L }
        if (!forceRefresh && prev != null && prev.hasAnyReading && (nowMs - prevTime) < CACHE_TTL_MS) {
            return prev
        }

        val bmp = loadChartBitmap(stationId.charts.first().url)
            ?: return prev ?: RwthKlimageoStation(stationId = stationId)
        val parsed = withContext(Dispatchers.Default) {
            try {
                parseBitmap(stationId, bmp)
            } finally {
                bmp.recycle()
            }
        }
        val result = if (parsed.hasAnyReading) parsed else (prev ?: parsed)
        synchronized(cachedStations) {
            cachedStations[stationId] = result
            lastFetchedMs[stationId] = nowMs
        }
        return result
    }
}

@Composable
internal fun RwthKlimageoDetailSheet(
    station: RwthKlimageoStation,
    allStations: List<Sensor>,
    referenceLocation: GeoPoint,
    onStationRefreshed: (RwthKlimageoStation) -> Unit = {},
    onPinnedChanged: (String, Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var liveStation by remember(station.stationId) { mutableStateOf(station) }
    var pinned by remember(station.name) {
        mutableStateOf(KlimaStore.pinnedStations(context).contains(station.name))
    }
    var selectedChartIdx by remember(station.stationId) { mutableIntStateOf(0) }
    var refreshSeq by remember(station.stationId) { mutableIntStateOf(0) }
    var bitmap by remember(station.stationId) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(station.stationId) { mutableStateOf(true) }
    var loadError by remember(station.stationId) { mutableStateOf(false) }
    var zoomScale by remember(station.stationId) { mutableFloatStateOf(1f) }

    val spec = liveStation.stationId
    val activeChart = spec.charts[selectedChartIdx]
    val distanceKm = remember(spec, referenceLocation) {
        KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, spec.lat, spec.lon)
    }
    val climateSensor = remember(liveStation, referenceLocation, pinned) {
        liveStation.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude, isPinned = pinned)
    }

    LaunchedEffect(spec, selectedChartIdx, refreshSeq) {
        isLoading = true
        loadError = false
        zoomScale = 1f
        val bmp = RwthKlimageoApi.loadChartBitmap(activeChart.url)
        bitmap = bmp
        loadError = bmp == null
        isLoading = false
        if (refreshSeq > 0 || !liveStation.hasAnyReading) {
            val fresh = RwthKlimageoApi.getStation(spec, forceRefresh = refreshSeq > 0)
            if (fresh.hasAnyReading) {
                liveStation = fresh
                onStationRefreshed(fresh)
            }
        }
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
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = spec.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, spec.sourceUrl.toUri()).apply {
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
                            Text("Klimageo", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "klimageo.rwth-aachen.de öffnen", tint = cs.onSurfaceVariant, modifier = Modifier.size(11.dp))
                        }
                    }
                    FilledTonalIconToggleButton(
                        checked = pinned,
                        onCheckedChange = { newState ->
                            KlimaStore.setPinned(context, spec.displayName, newState)
                            pinned = newState
                            onPinnedChanged(spec.displayName, newState)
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
            Text(
                text = "${spec.subtitlePlace} · ${formatNum(distanceKm, 1)} km · ${spec.altitudeM} m ü. NN · RWTH Klimageo",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }

        // Standard climate & wind cards populated via live OCR extraction from the 10-min chart!
        if (liveStation.hasAnyReading) {
            StationClimateCardsSection(
                station = climateSensor,
                allStations = allStations,
                stationTrend = null,
                isStale = climateSensor.isStale(),
                showGustColumn = false,
                climateSourceLabel = "RWTH Klimageo (live aus 10-Min-Grafik extrahiert)",
                windSourceLabel = "Windmessung (10 m ü. Dach · RWTH Klimageo)"
            )

            // Extra Klimageo-exclusive readings (Erdbodentemperatur, Luftdruck NN, Strahlungsbilanz)
            val extraCards = buildList {
                liveStation.soilTemp5Cm?.let { add("Boden (5 cm)" to "${formatNum(it, 1)} °C") }
                liveStation.soilTemp50Cm?.let { add("Boden (50 cm)" to "${formatNum(it, 1)} °C") }
                liveStation.pressureSeaLevel?.let { add("Luftdruck (NN)" to "${formatNum(it, 1)} hPa") }
                liveStation.radiationBalance?.let { add("Strahlungsbilanz" to "${formatNum(it, 1)} W/m²") }
            }
            if (extraCards.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Weitere Klimageo-Messwerte",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        extraCards.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { (label, value) ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = cs.surfaceContainerHigh,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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

        // Original 10-min RWTH Klimageo PNG charts (Aktuell / Verlauf / Langzeit)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLow,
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
                    Text(
                        text = "Original-Messgrafiken (RWTH)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(
                        onClick = { scope.launch { refreshSeq++ } },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Grafik neu laden", modifier = Modifier.size(17.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    spec.charts.forEachIndexed { idx, chart ->
                        val sel = idx == selectedChartIdx
                        Surface(
                            onClick = { selectedChartIdx = idx },
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) cs.primaryContainer else cs.surfaceContainerHigh,
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = chart.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp, max = 420.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp)
                            .pointerInput(selectedChartIdx) {
                                detectTransformGestures { _, _, zoom, _ ->
                                    zoomScale = (zoomScale * zoom).coerceIn(1f, 3f)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isLoading -> CircularProgressIndicator(modifier = Modifier.size(28.dp))
                            loadError || bitmap == null -> Text(
                                text = "Grafik konnte nicht geladen werden. Tippe auf Aktualisieren oder öffne klimageo.rwth-aachen.de.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF455A64),
                                modifier = Modifier.padding(16.dp)
                            )
                            else -> Image(
                                bitmap = bitmap!!.asImageBitmap(),
                                contentDescription = activeChart.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                            )
                        }
                    }
                }
                Text(
                    text = "Quelle: Lehr- und Forschungsgebiet Physische Geographie & Klimatologie (RWTH Aachen). Mit zwei Fingern in die Grafik zoomen.",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 3) SENSOR.COMMUNITY (ehem. Luftdaten.info) – Bürgerdaten rund um Aachen
// ---------------------------------------------------------------------------

data class CommunitySensorStation(
    val locationId: Long,
    val lat: Double,
    val lon: Double,
    val altitudeM: Double?,
    val timestampUtc: String,
    val sensorTypes: List<String>,
    val pm25: Double?,
    val pm10: Double?,
    val temperature: Double?,
    val humidity: Double?,
    val pressureHpa: Double?
) {
    val displayName: String
        get() = "Sensor.Community #$locationId"

    fun toClimateSensor(
        referenceLat: Double = 50.7753,
        referenceLon: Double = 6.0839
    ): Sensor = Sensor(
        name = displayName,
        distanceKm = KlimaApi.distanceKm(referenceLat, referenceLon, lat, lon),
        lat = lat,
        lon = lon,
        temperature = temperature,
        tempMin = null,
        tempMax = null,
        humidity = humidity,
        pressure = pressureHpa,
        windSpeed = null,
        gust = null,
        windDir = "",
        solarRadiation = null,
        pm10 = pm10,
        pm25 = pm25
    )
}

object SensorCommunityApi {
    const val SOURCE_URL = "https://sensor.community/de/"
    const val BADGE_COLOR = 0xFF2E7D32.toInt() // Citizen Science Green
    private const val CACHE_TTL_MS = 5L * 60L * 1000L

    @Volatile
    private var cachedStations: List<CommunitySensorStation>? = null

    @Volatile
    private var lastFetchedMs: Long = 0L

    suspend fun getAachenStations(forceRefresh: Boolean = false): List<CommunitySensorStation> =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val prev = cachedStations
            if (!forceRefresh && prev != null && (nowMs - lastFetchedMs) < CACHE_TTL_MS) {
                return@withContext prev
            }

            val body = runCatching {
                DwdOrsbachApi.httpGetUtf8(
                    "https://data.sensor.community/airrohr/v1/filter/area=50.7753,6.0839,8",
                    timeoutMs = 15_000
                )
            }.getOrNull() ?: return@withContext prev.orEmpty()

            data class Acc(
                val locationId: Long,
                val lat: Double,
                val lon: Double,
                val alt: Double?,
                var ts: String,
                val types: MutableSet<String> = linkedSetOf(),
                var pm25: Double? = null,
                var pm10: Double? = null,
                var temp: Double? = null,
                var hum: Double? = null,
                var pres: Double? = null
            )

            val parsed = runCatching {
                val arr = JSONArray(body)
                val byLoc = LinkedHashMap<Long, Acc>()
                for (i in 0 until arr.length()) {
                    val row = arr.optJSONObject(i) ?: continue
                    val loc = row.optJSONObject("location") ?: continue
                    if (loc.optInt("indoor", 0) != 0) continue // outdoor only
                    val locId = loc.optLong("id", 0L)
                    val lat = loc.optString("latitude", "").toDoubleOrNull() ?: continue
                    val lon = loc.optString("longitude", "").toDoubleOrNull() ?: continue
                    val alt = loc.optString("altitude", "").toDoubleOrNull()
                    val ts = row.optString("timestamp", "")
                    val sType = row.optJSONObject("sensor")?.optJSONObject("sensor_type")?.optString("name", "").orEmpty()

                    val acc = byLoc.getOrPut(locId) { Acc(locId, lat, lon, alt, ts) }
                    if (ts > acc.ts) acc.ts = ts
                    if (sType.isNotBlank()) acc.types.add(sType)

                    val vals = row.optJSONArray("sensordatavalues") ?: continue
                    for (j in 0 until vals.length()) {
                        val vObj = vals.optJSONObject(j) ?: continue
                        val key = vObj.optString("value_type", "")
                        val num = vObj.optString("value", "").toDoubleOrNull() ?: continue
                        when (key) {
                            "P1" -> if (num in 0.0..999.0) acc.pm10 = num
                            "P2" -> if (num in 0.0..999.0) acc.pm25 = num
                            "temperature" -> if (num in -40.0..60.0) acc.temp = num
                            "humidity" -> if (num in 0.0..100.0) acc.hum = num
                            "pressure_at_sealevel" -> if (num > 50_000.0) acc.pres = num / 100.0
                            "pressure" -> if (acc.pres == null && num > 50_000.0) acc.pres = num / 100.0
                        }
                    }
                }
                byLoc.values
                    .filter { it.pm25 != null || it.pm10 != null || it.temp != null || it.hum != null }
                    .map {
                        CommunitySensorStation(
                            locationId = it.locationId,
                            lat = it.lat,
                            lon = it.lon,
                            altitudeM = it.alt,
                            timestampUtc = it.ts,
                            sensorTypes = it.types.toList(),
                            pm25 = it.pm25,
                            pm10 = it.pm10,
                            temperature = it.temp,
                            humidity = it.hum,
                            pressureHpa = it.pres
                        )
                    }
            }.getOrDefault(emptyList())

            if (parsed.isNotEmpty()) {
                cachedStations = parsed
                lastFetchedMs = nowMs
            }
            parsed.ifEmpty { prev.orEmpty() }
        }
}

@Composable
internal fun SubtleCommunityPill(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val pillColor = if (isDark) Color(0xFF81C784) else Color(SensorCommunityApi.BADGE_COLOR)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = pillColor.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, pillColor.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = "Community",
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = pillColor,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
        )
    }
}

@Composable
internal fun CommunitySensorDetailSheet(
    station: CommunitySensorStation,
    referenceLocation: GeoPoint
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val distKm = remember(station, referenceLocation) {
        KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, station.lat, station.lon)
    }
    val district = remember(station.lat, station.lon) {
        AachenDistricts.findDistrict(context, station.lat, station.lon)?.name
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val sub = buildString {
                    if (!district.isNullOrBlank()) append("$district · ")
                    append("${formatNum(distKm, 1)} km")
                    if (station.sensorTypes.isNotEmpty()) append(" · ${station.sensorTypes.joinToString(" + ")}")
                }
                Text(text = sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Surface(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, SensorCommunityApi.SOURCE_URL.toUri()).apply {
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
                    Text("Sensor.Community", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "sensor.community öffnen", tint = cs.onSurfaceVariant, modifier = Modifier.size(11.dp))
                }
            }
        }

        // Citizen science disclaimer banner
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
                Icon(Icons.Default.Groups, contentDescription = null, tint = cs.onSecondaryContainer, modifier = Modifier.size(18.dp))
                Text(
                    text = "Bürgerwissenschaftlicher Sensor (Sensor.Community / ehem. Luftdaten.info) – nicht amtlich kalibriert.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSecondaryContainer
                )
            }
        }

        // Readings Grid
        val items = buildList {
            station.pm25?.let { add("Feinstaub PM2.5" to "${formatNum(it, 1)} µg/m³") }
            station.pm10?.let { add("Feinstaub PM10" to "${formatNum(it, 1)} µg/m³") }
            station.temperature?.let { add("Temperatur" to "${formatNum(it, 1)} °C") }
            station.humidity?.let { add("Luftfeuchte" to "${formatNum(it, 0)} %") }
            station.pressureHpa?.let { add("Luftdruck (NN)" to "${formatNum(it, 1)} hPa") }
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (label, value) ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = cs.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Text(
                    text = "Zeitstempel (UTC): ${station.timestampUtc} · Quelle: data.sensor.community (ODbL)",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4) METEO AACHEN – REGIONALE PRIVATSTATIONEN (StädteRegion & Eifel)
// ---------------------------------------------------------------------------

data class MeteoAachenStation(
    val name: String,
    val subLabel: String,
    val lat: Double,
    val lon: Double,
    val morningTempC: Double?,
    val note: String?,
    val recentDays: List<Pair<String, String>>,
    val stationUrl: String?
) {
    val fullName: String
        get() = if (subLabel.isNotBlank()) "$name ($subLabel)" else name
}

data class MeteoAachenReport(
    val reportTitle: String,
    val reportMeta: String,
    val reportUrl: String,
    val stations: List<MeteoAachenStation>
)

object MeteoAachenApi {
    const val SOURCE_URL = "https://www.meteoaachen.de/"
    const val BADGE_COLOR = 0xFF6A1B9A.toInt() // Regional Purple
    private const val CACHE_TTL_MS = 20L * 60L * 1000L

    @Volatile
    private var cachedReport: MeteoAachenReport? = null

    @Volatile
    private var lastFetchedMs: Long = 0L

    // Known coordinates for the regional stations published in Meteo Aachen's "Frühwerte aus der Region"
    private val knownCoords: Map<String, Pair<Double, Double>> = mapOf(
        "aachen-forst" to (50.7618 to 6.1279),
        "stolberg" to (50.7797 to 6.2355),
        "linnich" to (50.9708 to 6.2981),
        "roetgen" to (50.6486 to 6.1972),
        "vossenack" to (50.6744 to 6.3489),
        "gemünd" to (50.5747 to 6.4981),
        "monschau" to (50.5535 to 6.2392),
        "lammersdorf" to (50.6414 to 6.2869),
        "mützenich" to (50.5625 to 6.2158),
        "rescheid" to (50.4533 to 6.4044)
    )

    suspend fun getReport(forceRefresh: Boolean = false): MeteoAachenReport? =
        withContext(Dispatchers.IO) {
            val nowMs = System.currentTimeMillis()
            val prev = cachedReport
            if (!forceRefresh && prev != null && (nowMs - lastFetchedMs) < CACHE_TTL_MS) {
                return@withContext prev
            }
            val html = runCatching { DwdOrsbachApi.httpGetUtf8(SOURCE_URL) }.getOrNull()
                ?: return@withContext prev

            val parsed = runCatching {
                val titleMatch = Regex("""<h1[^>]*id="tag-t"[^>]*><a href="([^"]+)">([^<]+)</a></h1>""").find(html)
                val relLink = titleMatch?.groupValues?.get(1).orEmpty()
                val reportTitle = titleMatch?.groupValues?.get(2)?.trim().orEmpty()
                val reportUrl = if (relLink.startsWith("http")) relLink else "$SOURCE_URL$relLink"
                val metaMatch = Regex("""<div class="hs-kopf">[\s\S]*?<p>([^<]+)</p>""").find(html)
                val reportMeta = metaMatch?.groupValues?.get(1)?.trim().orEmpty()

                val hsSection = Regex("""<section class="hs"[\s\S]*?</section>""").find(html)?.value.orEmpty()
                val stations = mutableListOf<MeteoAachenStation>()
                Regex("""<li class="st"[\s\S]*?</li>\s*(?=<li|</ol>)""").findAll(hsSection).forEach { m ->
                    val block = m.value
                    val nameMatch = Regex("""<span class="ort"><b>([^<]+)</b><small>([\s\S]*?)</small></span>""").find(block)
                        ?: return@forEach
                    val name = nameMatch.groupValues[1].trim()
                    val smallRaw = nameMatch.groupValues[2]
                    val note = Regex("""<i[^>]*>([^<]+)</i>""").find(smallRaw)?.groupValues?.get(1)?.trim()
                    val subClean = smallRaw
                        .replace(Regex("""<i[\s\S]*?</i>"""), "")
                        .replace(Regex("""<[^>]+>"""), "")
                        .replace("·", "")
                        .trim()
                    val tempRaw = Regex("""<span class="w">(-?[\d.,]+)""").find(block)?.groupValues?.get(1)
                    val tempC = tempRaw?.replace(",", ".")?.toDoubleOrNull()

                    val days = Regex("""<li><span>([^<]+)</span><b>([^<]+)</b></li>""")
                        .findAll(block)
                        .map { it.groupValues[1].trim() to it.groupValues[2].trim() }
                        .toList()
                    val stUrl = Regex("""<a href="([^"]+)"[^>]*>Zur Station</a>""").find(block)?.groupValues?.get(1)

                    val coords = knownCoords[name.lowercase(Locale.GERMANY)] ?: (50.76 to 6.15)
                    stations.add(
                        MeteoAachenStation(
                            name = name,
                            subLabel = subClean,
                            lat = coords.first,
                            lon = coords.second,
                            morningTempC = tempC,
                            note = note,
                            recentDays = days,
                            stationUrl = stUrl
                        )
                    )
                }

                if (stations.isEmpty()) return@runCatching null
                MeteoAachenReport(
                    reportTitle = reportTitle,
                    reportMeta = reportMeta,
                    reportUrl = reportUrl.ifBlank { SOURCE_URL },
                    stations = stations
                )
            }.getOrNull() ?: return@withContext prev

            cachedReport = parsed
            lastFetchedMs = nowMs
            parsed
        }
}

@Composable
internal fun SubtleMeteoPill(modifier: Modifier = Modifier) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val pillColor = if (isDark) Color(0xFFCE93D8) else Color(MeteoAachenApi.BADGE_COLOR)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = pillColor.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, pillColor.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = "Region",
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = pillColor,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
        )
    }
}

@Composable
internal fun MeteoAachenDetailSheet(
    station: MeteoAachenStation,
    report: MeteoAachenReport?,
    referenceLocation: GeoPoint
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val distKm = remember(station, referenceLocation) {
        KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, station.lat, station.lon)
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = station.fullName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Regionale Privatstation · ${formatNum(distKm, 1)} km · Meteo Aachen",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            Surface(
                onClick = {
                    val target = station.stationUrl ?: report?.reportUrl ?: MeteoAachenApi.SOURCE_URL
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, target.toUri()).apply {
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
                    Text("Meteo AC", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = cs.onSurfaceVariant)
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "meteoaachen.de öffnen", tint = cs.onSurfaceVariant, modifier = Modifier.size(11.dp))
                }
            }
        }

        // Morning reading card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Frühwert (Tagesbericht)", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = station.morningTempC?.let { "${formatNum(it, 1)} °C" } ?: "–",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = composeTempColor(station.morningTempC)
                    )
                    if (!station.note.isNullOrBlank()) {
                        Surface(shape = CircleShape, color = cs.secondaryContainer) {
                            Text(
                                text = station.note,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                if (!report?.reportMeta.isNullOrBlank()) {
                    Text(
                        text = report!!.reportMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }

        if (station.recentDays.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Frühwerte der letzten Tage",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    station.recentDays.forEach { (dayLabel, valText) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(dayLabel, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                            Text(valText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (!report?.reportTitle.isNullOrBlank()) {
            Surface(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, report!!.reportUrl.toUri()).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Täglicher Wetterbericht (Willy Küches)", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                        Text(report!!.reportTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 5) COMPACT MAP MARKER DRAWABLES (RWTH Hörn, Sensor.Community, Meteo Aachen)
// ---------------------------------------------------------------------------

internal fun createCompactPillMarkerDrawable(
    context: Context,
    topText: String,
    mainText: String,
    badgeText: String,
    badgeColor: Int,
    darkMap: Boolean
): Pair<BitmapDrawable, Float> {
    val bgColor = if (darkMap) android.graphics.Color.parseColor("#1B222C") else android.graphics.Color.WHITE
    val borderColor = if (darkMap) android.graphics.Color.parseColor("#4B5B6E") else android.graphics.Color.parseColor("#CBD5E1")
    val primaryTextColor = if (darkMap) android.graphics.Color.parseColor("#ECF2F8") else android.graphics.Color.parseColor("#13191D")
    val secondaryTextColor = if (darkMap) android.graphics.Color.parseColor("#9FB0C2") else android.graphics.Color.parseColor("#546E7A")

    val topPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 15.5f
        color = secondaryTextColor
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 21f
        color = primaryTextColor
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = NrwBadgeMetrics.textSizePx
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    val topW = if (topText.isNotEmpty()) topPaint.measureText(topText) else 0f
    val mainW = mainPaint.measureText(mainText)
    val badgeW = badgePaint.measureText(badgeText) + NrwBadgeMetrics.padHPx
    val badgeH = NrwBadgeMetrics.heightPx
    val pillW = maxOf(topW, mainW, 64f) + 22f
    val pillH = if (topText.isNotEmpty()) 58f else 44f
    val overlap = NrwBadgeMetrics.overlapPx + 3.5f
    val extraBottom = (badgeH - overlap + 4f).coerceAtLeast(8f)

    val bmpW = maxOf(pillW + 8f, badgeW + 8f).roundToInt()
    val bmpH = (pillH + extraBottom + 6f).roundToInt()
    val cx = bmpW / 2f
    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val pillRect = RectF(cx - pillW / 2f, 3f, cx + pillW / 2f, 3f + pillH)
    val pillCorner = pillH / 2f
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor; style = Paint.Style.FILL }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor; style = Paint.Style.STROKE; strokeWidth = 3.5f }
    canvas.drawRoundRect(pillRect, pillCorner, pillCorner, bgPaint)
    canvas.drawRoundRect(pillRect, pillCorner, pillCorner, strokePaint)

    if (topText.isNotEmpty()) {
        canvas.drawText(topText, cx, pillRect.top + 20f, topPaint)
        canvas.drawText(mainText, cx, pillRect.top + 44f, mainPaint)
    } else {
        val fm = mainPaint.fontMetrics
        canvas.drawText(mainText, cx, pillRect.centerY() - (fm.ascent + fm.descent) / 2f, mainPaint)
    }

    val tagTop = pillRect.bottom - overlap
    val tagRect = RectF(cx - badgeW / 2f, tagTop, cx + badgeW / 2f, tagTop + badgeH)
    val tagBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor; style = Paint.Style.FILL }
    val tagStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor; style = Paint.Style.STROKE; strokeWidth = NrwBadgeMetrics.borderStrokePx }
    val cr = badgeH / 2f
    canvas.drawRoundRect(tagRect, cr, cr, tagBg)
    canvas.drawRoundRect(tagRect, cr, cr, tagStroke)
    val bfm = badgePaint.fontMetrics
    canvas.drawText(badgeText, cx, tagRect.centerY() - (bfm.ascent + bfm.descent) / 2f, badgePaint)

    val anchorY = pillRect.centerY() / bmpH.toFloat()
    return BitmapDrawable(context.resources, bitmap) to anchorY
}
