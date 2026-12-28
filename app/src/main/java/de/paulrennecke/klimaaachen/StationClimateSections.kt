package de.paulrennecke.klimaaachen

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class ChartMetric(
    val label: String,
    val shortLabel: String,
    val unit: String,
    val decimals: Int,
    val icon: ImageVector,
    val extractor: (HistoryEntry) -> Double?
) {
    TEMPERATURE("Temperatur", "Temp", "°C", 1, Icons.Default.Thermostat, { it.temperature }),
    WIND("Wind", "Wind", "m/s", 1, Icons.Default.Air, { it.windSpeed }),
    HUMIDITY("Feuchtigkeit", "Feuchte", "%", 0, Icons.Default.WaterDrop, { it.humidity }),
    SOLAR("Sonne", "Sonne", "W/m²", 0, Icons.Default.WbSunny, { it.solarRadiation }),
    PRESSURE("Luftdruck", "Druck", "hPa", 0, Icons.Default.Speed, { it.pressure });

    companion object {
        fun fromMapMetric(metric: MapMetric): ChartMetric? = when (metric) {
            MapMetric.TEMPERATURE -> TEMPERATURE
            MapMetric.WIND -> WIND
            MapMetric.HUMIDITY -> HUMIDITY
            MapMetric.SOLAR -> SOLAR
            MapMetric.PRESSURE -> PRESSURE
            else -> null
        }
    }
}

internal fun formatIsoTimestampLocal(iso: String): String? {
    if (iso.isBlank()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ssXXX"
    )
    for (p in patterns) {
        try {
            val parser = SimpleDateFormat(p, Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = parser.parse(iso) ?: continue
            return SimpleDateFormat("dd.MM., HH:mm 'Uhr'", Locale.GERMANY).format(date)
        } catch (_: Exception) {
            // Try next pattern
        }
    }
    return null
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StationDetails(
    station: Sensor,
    allStations: List<Sensor>,
    airQualityStations: List<LanuvAirQualityStation>,
    rwthPhysikStation: RwthPhysikStation? = null,
    dwdOrsbachStation: DwdOrsbachStation? = null,
    mannheimStations: List<MannheimClimateStation> = emptyList(),
    stationTrends: Map<String, Int>,
    referenceLocation: GeoPoint,
    onPinnedChanged: (String, Boolean) -> Unit,
    onSelectMannheimStation: (MannheimClimateStation) -> Unit = {}
) {
    val context = LocalContext.current
    var pinned by remember(station.name) { mutableStateOf(KlimaStore.pinnedStations(context).contains(station.name)) }
    val distanceKm = remember(station, referenceLocation) {
        KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, station.lat, station.lon)
    }
    val isStale = remember(station) { station.isStale() }
    val stationTrend = stationTrends[station.name]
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
        val stationDistrict = remember(station.lat, station.lon) {
            AachenDistricts.findDistrict(context, station.lat, station.lon)?.name
        }
        val stationSourceUrl = remember(station.name) {
            "https://grafana.aachen.udp.regioit.de/public-dashboards/81d1ec92d3514238a9fe24069b462c96?var-selected_station=${android.net.Uri.encode(station.name)}"
        }
        StationDetailHeader(
            name = station.name,
            subtitle = stationSubtitle(
                stationDistrict,
                distanceKm,
                "${formatNum(station.lat, 4)}° N, ${formatNum(station.lon, 4)}° O"
            ),
            sourceLabel = "Klimanetz",
            sourceUrl = stationSourceUrl,
            pinned = pinned,
            onPinnedChange = { newState ->
                KlimaStore.setPinned(context, station.name, newState)
                pinned = newState
                onPinnedChanged(station.name, newState)
            }
        )
        // Stale sensor warning banner (> 2h old)
        if (isStale) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Messwert älter als 2 Stunden – Sensor liefert möglicherweise aktuell keine neuen Daten.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        StationClimateCardsSection(
            station = station,
            allStations = allStations,
            stationTrend = stationTrend,
            isStale = isStale,
            showGustColumn = true
        )

        if (mannheimStations.isNotEmpty()) {
            StationWeatherTwinPill(
                station = station,
                mannheimStations = mannheimStations,
                onSelectMannheimStation = onSelectMannheimStation
            )
        }

        StationClimateHistoryCompareCard(
            primaryKey = station.name,
            primaryName = station.name,
            primaryIsNrw = false,
            allStations = allStations,
            airQualityStations = airQualityStations,
            rwthPhysikStation = rwthPhysikStation,
            dwdOrsbachStation = dwdOrsbachStation,
            detailsScrollState = detailsScrollState
        )
        StationIgnoreFooter(station.name, originalDataUrl = stationSourceUrl)
    }
}

@Composable
internal fun StationClimateCardsSection(
    station: Sensor,
    allStations: List<Sensor>,
    stationTrend: Int?,
    isStale: Boolean,
    showGustColumn: Boolean = true,
    showWindCard: Boolean = true,
    climateSourceLabel: String = "Klimasensor",
    windSourceLabel: String = "Windsensor"
) {
    val feelsLikeTemp = remember(station.temperature, station.humidity, station.windSpeed) {
        calculateFeelsLikeC(station.temperature, station.humidity, station.windSpeed)
    }
    val dewPointTemp = remember(station.temperature, station.humidity) {
        calculateDewPointC(station.temperature, station.humidity)
    }
    val freshStations = remember(allStations) {
        val now = System.currentTimeMillis()
        allStations.filter { !it.isStale(now) }.ifEmpty { allStations }
    }
    val cityAvgTemp = remember(freshStations) {
        freshStations.mapNotNull { it.temperature }.takeIf { it.isNotEmpty() }?.average()
    }
    val cityDelta = if (station.temperature != null && cityAvgTemp != null) {
        station.temperature - cityAvgTemp
    } else null
    val helixTime = remember(station.observedAtHelix) { formatIsoTimestampLocal(station.observedAtHelix) }
    val windTime = remember(station.observedAtWind) { formatIsoTimestampLocal(station.observedAtWind) }

    val sectionBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // Hero Temperature & Atmosphere Card
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = sectionBorder,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = if (showWindCard) 8.dp else 22.dp, bottomEnd = if (showWindCard) 8.dp else 22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        IconLabel(icon = Icons.Default.Thermostat, text = "Temperatur")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${formatNum(station.temperature, 1)} °C",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                color = composeTempColor(station.temperature)
                            )
                            if (stationTrend != null && !isStale) {
                                Spacer(Modifier.width(8.dp))
                                val trendText = when {
                                    stationTrend > 0 -> "↗ steigend"
                                    stationTrend < 0 -> "↘ fallend"
                                    else -> "→ stabil"
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                ) {
                                    Text(
                                        text = trendText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = "Minimum", tint = Color(0xFF1E88E5), modifier = Modifier.size(15.dp))
                            Text(
                                text = "${formatNum(station.tempMin, 1)} °C",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = "Maximum", tint = Color(0xFFE53935), modifier = Modifier.size(15.dp))
                            Text(
                                text = "${formatNum(station.tempMax, 1)} °C",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                // Urban Heat Island / Aachen City Average Delta Badge
                if (cityDelta != null && cityAvgTemp != null) {
                    val sign = if (cityDelta >= 0) "+" else ""
                    val deltaDesc = when {
                        cityDelta >= 0.25 -> "wärmer als Stadtschnitt"
                        cityDelta <= -0.25 -> "kühler als Stadtschnitt"
                        else -> "im Aachener Stadtschnitt"
                    }
                    val badgeColor = when {
                        cityDelta >= 0.5 -> Color(0xFFE53935).copy(alpha = 0.14f)
                        cityDelta <= -0.5 -> Color(0xFF1E88E5).copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    }
                    val badgeTextColor = when {
                        cityDelta >= 0.5 -> Color(0xFFD32F2F)
                        cityDelta <= -0.5 -> Color(0xFF1565C0)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgeColor
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.LocationCity, contentDescription = null, tint = badgeTextColor, modifier = Modifier.size(14.dp))
                            Text(
                                text = "$sign${formatNum(cityDelta, 1)} °C $deltaDesc (Ø ${formatNum(cityAvgTemp, 1)} °C)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = badgeTextColor
                            )
                        }
                    }
                }

                var expandedClimateMetric by remember(station.name) { mutableStateOf<String?>(null) }
                val climateMetricInfos = remember {
                    mapOf(
                        "Gefühlt" to "Die gefühlte Temperatur berücksichtigt bei Kälte den Wind (Windchill) und bei Hitze die Luftfeuchtigkeit (Hitzeindex). So lässt sich besser einschätzen, wie warm oder kalt sich die Luft real anfühlt.",
                        "Taupunkt" to "Temperatur, ab der Wasserdampf zu Tau oder Nebel kondensiert – zugleich ein klares Maß für Schwüle: < 10 °C angenehm trocken, 13–16 °C leicht feucht, > 16 °C schwül, > 20 °C drückend.",
                        "Feuchtigkeit" to "Relative Luftfeuchtigkeit in Prozent der maximal möglichen Wassermenge. 40–60 % gelten als angenehm; > 80 % begünstigen Nebel, Tau oder im Sommer Schwüle.",
                        "Luftdruck" to "Atmosphärischer Druck in hPa (Normaldruck auf Meereshöhe ~1013 hPa). Steigender Druck weist oft auf ruhigeres Wetter hin, fallender auf Fronten/Wind/Regen. Städtische Sensoren messen teils den unreduzierten Stationsdruck (höhenabhängig).",
                        "Sonneneinstrahlung" to "Globalstrahlung in W/m². Einordnung: 0 W/m² nachts, 50–200 W/m² bei dichter Bewölkung, 400–600 W/m² bei heiterem Wetter/Frühling, 800–1000+ W/m² im klaren Hochsommermittag."
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricTile(
                                label = "Gefühlt",
                                icon = Icons.Default.Person,
                                value = "${formatNum(feelsLikeTemp, 1)} °C",
                                hasInfo = true,
                                infoExpanded = expandedClimateMetric == "Gefühlt",
                                onToggleInfo = { expandedClimateMetric = if (expandedClimateMetric == "Gefühlt") null else "Gefühlt" },
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Taupunkt",
                                icon = Icons.Default.WaterDrop,
                                value = "${formatNum(dewPointTemp, 1)} °C",
                                hasInfo = true,
                                infoExpanded = expandedClimateMetric == "Taupunkt",
                                onToggleInfo = { expandedClimateMetric = if (expandedClimateMetric == "Taupunkt") null else "Taupunkt" },
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Feuchtigkeit",
                                icon = Icons.Default.Opacity,
                                value = "${formatNum(station.humidity, 1)} %",
                                hasInfo = true,
                                infoExpanded = expandedClimateMetric == "Feuchtigkeit",
                                onToggleInfo = { expandedClimateMetric = if (expandedClimateMetric == "Feuchtigkeit") null else "Feuchtigkeit" },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MetricTile(
                                label = "Luftdruck",
                                icon = Icons.Default.Speed,
                                value = "${formatNum(station.pressure, 0)} hPa",
                                hasInfo = true,
                                infoExpanded = expandedClimateMetric == "Luftdruck",
                                onToggleInfo = { expandedClimateMetric = if (expandedClimateMetric == "Luftdruck") null else "Luftdruck" },
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Sonneneinstrahlung",
                                icon = Icons.Default.WbSunny,
                                value = "${formatNum(station.solarRadiation, 0)} W/m²",
                                hasInfo = true,
                                infoExpanded = expandedClimateMetric == "Sonneneinstrahlung",
                                onToggleInfo = { expandedClimateMetric = if (expandedClimateMetric == "Sonneneinstrahlung") null else "Sonneneinstrahlung" },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.weight(1f))
                        }

                        ExpandableInfoBox(
                            visible = expandedClimateMetric != null,
                            title = expandedClimateMetric.orEmpty(),
                            body = expandedClimateMetric?.let { climateMetricInfos[it] }.orEmpty(),
                            sourceLabel = "DWD Wetterlexikon",
                            sourceUrl = "https://www.dwd.de/DE/service/lexikon/lexikon_node.html"
                        )
                    }
                }

                if (helixTime != null) {
                    Text(
                        text = "$climateSourceLabel: $helixTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Complete Wind (& Gusts) Card
        if (showWindCard) {
        var showWindInfo by remember(station.name) { mutableStateOf(false) }
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            border = sectionBorder,
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Air, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (showGustColumn) "Wind & Böen" else "Wind",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    InlineInfoIconButton(
                        expanded = showWindInfo,
                        contentDescription = "Erklärung zu Wind und Böen",
                        onClick = { showWindInfo = !showWindInfo }
                    )
                }
                ExpandableInfoBox(
                    visible = showWindInfo,
                    title = if (showGustColumn) "Wind, Böen & Richtung" else "Wind & Richtung",
                    body = "Windgeschwindigkeit ist der geglättete Mittelwert (1 m/s = 3,6 km/h). Böen und die 3s-Spitze zeigen kurzzeitige, stärkere Windstöße. Die Windrichtung gibt an, woher der Wind weht (z. B. West = aus Westen); σ beschreibt die Richtungsstreuung bzw. Turbulenz.",
                    sourceLabel = "DWD Wetterlexikon",
                    sourceUrl = "https://www.dwd.de/DE/service/lexikon/lexikon_node.html"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        IconLabel(icon = Icons.Default.Speed, text = "Geschwindigkeit")
                        val windKmh = station.windSpeed?.let { it * 3.6 }
                        Text(
                            text = "${formatNum(station.windSpeed, 2)} m/s (${formatNum(windKmh, 1)} km/h)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (station.windSpeedDesc.isNotBlank()) {
                            Text(
                                text = station.windSpeedDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val minStdParts = listOfNotNull(
                            station.windSpeedMin?.let { "Min ${formatNum(it, 1)}" },
                            station.windSpeedStdDev?.let { "σ ${formatNum(it, 1)}" }
                        ).joinToString(" · ")
                        if (minStdParts.isNotEmpty()) {
                            Text(
                                text = "$minStdParts m/s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (showGustColumn) {
                        Column(modifier = Modifier.weight(1f)) {
                            IconLabel(icon = Icons.Default.Storm, text = "Böen")
                            val gustKmh = station.gust?.let { it * 3.6 }
                            Text(
                                text = "${formatNum(station.gust, 2)} m/s (${formatNum(gustKmh, 1)} km/h)",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            if (station.gustDesc.isNotBlank()) {
                                Text(
                                    text = station.gustDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (station.windGust3s != null) {
                                Text(
                                    text = "3s-Spitze: ${formatNum(station.windGust3s, 2)} m/s (${formatNum(station.windGust3s * 3.6, 1)} km/h)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconLabel(icon = Icons.Default.Explore, text = "Windrichtung")
                        val dirMain = buildString {
                            append(station.windDir.ifBlank { "–" })
                            station.windDirDeg?.let { append(" · ${formatNum(it, 0)}°") }
                        }
                        Text(
                            text = dirMain,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        val dirExtras = listOfNotNull(
                            if (station.windDirMin != null && station.windDirMax != null) {
                                "Bereich ${formatNum(station.windDirMin, 0)}°–${formatNum(station.windDirMax, 0)}°"
                            } else null,
                            station.windDirGust?.let { "Böe ${formatNum(it, 0)}°" },
                            station.windDirStdDev?.let { "σ ${formatNum(it, 0)}°" }
                        ).joinToString(" · ")
                        if (dirExtras.isNotEmpty()) {
                            Text(
                                text = dirExtras,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (windTime != null) {
                    Text(
                        text = "$windSourceLabel: $windTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        }
    }
}

private data class CompareCandidateItem(
    val key: String,
    val name: String,
    val temperature: Double?,
    val isPinned: Boolean,
    val isNrw: Boolean,
    val isRwth: Boolean = false,
    val isDwd: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StationClimateHistoryCompareCard(
    primaryKey: String,
    primaryName: String,
    primaryIsNrw: Boolean,
    allStations: List<Sensor>,
    airQualityStations: List<LanuvAirQualityStation>,
    rwthPhysikStation: RwthPhysikStation? = null,
    dwdOrsbachStation: DwdOrsbachStation? = null,
    detailsScrollState: ScrollState
) {
    val context = LocalContext.current
    val globalMapMetric = LocalSelectedMapMetric.current
    val initialChartMetric = remember(primaryKey, globalMapMetric) {
        ChartMetric.fromMapMetric(globalMapMetric) ?: ChartMetric.TEMPERATURE
    }
    var history24h by remember(primaryKey) { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var history30d by remember(primaryKey) { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var isLoadingHistory by remember(primaryKey) { mutableStateOf(true) }
    var show30Days by remember(primaryKey) { mutableStateOf(false) }
    var selectedMetric by remember(primaryKey, initialChartMetric) { mutableStateOf(initialChartMetric) }

    var compareTargets by remember(primaryKey) { mutableStateOf<List<CompareTarget>>(emptyList()) }
    var showCompareDialog by remember(primaryKey) { mutableStateOf(false) }
    val compareHistories24h = remember(primaryKey) { mutableStateMapOf<String, List<HistoryEntry>>() }
    val compareHistories30d = remember(primaryKey) { mutableStateMapOf<String, List<HistoryEntry>>() }
    val loadingCompareKeys = remember(primaryKey) { mutableStateMapOf<String, Boolean>() }

    val freshStations = remember(allStations) {
        val now = System.currentTimeMillis()
        allStations.filter { !it.isStale(now) }.ifEmpty { allStations }
    }
    val coldestOtherStation = remember(freshStations, primaryKey) {
        freshStations.filter { it.name != primaryKey && it.temperature != null }
            .minByOrNull { it.temperature!! }
    }
    val warmestOtherStation = remember(freshStations, primaryKey) {
        freshStations.filter { it.name != primaryKey && it.temperature != null }
            .maxByOrNull { it.temperature!! }
    }

    val compareCandidates = remember(allStations, airQualityStations, rwthPhysikStation, dwdOrsbachStation, primaryKey) {
        val pinnedSet = KlimaStore.pinnedStations(context)
        val nrwCandidates = airQualityStations
            .filter { it.hasClimateData && it.compareKey != primaryKey }
            .map { aq ->
                CompareCandidateItem(
                    key = aq.compareKey,
                    name = aq.name,
                    temperature = aq.latestReadings[LanuvMetricType.TEMP]?.rawValue,
                    isPinned = aq.name in pinnedSet,
                    isNrw = true
                )
            }
        val rwthCandidates = listOfNotNull(
            rwthPhysikStation?.takeIf { it.compareKey != primaryKey }?.let { rwth ->
                CompareCandidateItem(
                    key = rwth.compareKey,
                    name = rwth.name,
                    temperature = rwth.temperature,
                    isPinned = rwth.name in pinnedSet,
                    isNrw = false,
                    isRwth = true
                )
            }
        )
        val dwdCandidates = listOfNotNull(
            dwdOrsbachStation?.takeIf { it.compareKey != primaryKey }?.let { dwd ->
                CompareCandidateItem(
                    key = dwd.compareKey,
                    name = dwd.name,
                    temperature = dwd.temperature,
                    isPinned = dwd.name in pinnedSet,
                    isNrw = false,
                    isDwd = true
                )
            }
        )
        val cityCandidates = allStations
            .filter { it.name != primaryKey }
            .sortedWith(compareByDescending<Sensor> { it.isPinned }.thenBy { it.name })
            .map { s ->
                CompareCandidateItem(
                    key = s.name,
                    name = s.name,
                    temperature = s.temperature,
                    isPinned = s.isPinned,
                    isNrw = false
                )
            }
        val externalAll = nrwCandidates + rwthCandidates + dwdCandidates
        val pinnedAll = (cityCandidates.filter { it.isPinned } + externalAll.filter { it.isPinned })
            .sortedBy { it.name }
        val unpinnedExt = externalAll.filterNot { it.isPinned }
        val unpinnedCity = cityCandidates.filterNot { it.isPinned }
        pinnedAll + unpinnedExt + unpinnedCity
    }

    LaunchedEffect(primaryKey) {
        isLoadingHistory = true
        history24h = try { KlimaApi.getHistory(primaryKey) } catch (_: Exception) { emptyList() }
        history30d = try { KlimaApi.getHistory30Days(primaryKey) } catch (_: Exception) { emptyList() }
        isLoadingHistory = false
    }

    LaunchedEffect(compareTargets) {
        compareTargets.forEach { target ->
            val key = target.key
            if (key !in compareHistories24h && loadingCompareKeys[key] != true) {
                launch {
                    loadingCompareKeys[key] = true
                    try {
                        compareHistories24h[key] = try { KlimaApi.getHistory(key) } catch (_: Exception) { emptyList() }
                        compareHistories30d[key] = try { KlimaApi.getHistory30Days(key) } catch (_: Exception) { emptyList() }
                    } finally {
                        loadingCompareKeys.remove(key)
                    }
                }
            }
        }
    }

    var lastCompareCount by remember(primaryKey) { mutableIntStateOf(0) }
    var autoScrollChartUntilMs by remember(primaryKey) { mutableLongStateOf(0L) }

    LaunchedEffect(compareTargets.size, showCompareDialog) {
        if (compareTargets.size > lastCompareCount && !primaryIsNrw) {
            autoScrollChartUntilMs = SystemClock.elapsedRealtime() + 1800L
            if (!showCompareDialog) {
                withFrameNanos { }
                withFrameNanos { }
                detailsScrollState.animateScrollTo(detailsScrollState.maxValue)
            }
        }
        if (!showCompareDialog) {
            lastCompareCount = compareTargets.size
        }
    }

    LaunchedEffect(detailsScrollState.maxValue, showCompareDialog) {
        if (!primaryIsNrw && !showCompareDialog && SystemClock.elapsedRealtime() < autoScrollChartUntilMs) {
            detailsScrollState.animateScrollTo(detailsScrollState.maxValue)
        }
    }

    val sectionBorder = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = sectionBorder,
        shape = RoundedCornerShape(22.dp)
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
                    text = "Verlauf",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val compareChipLabel = when (compareTargets.size) {
                        0 -> "Vergleich"
                        1 -> compareTargets.first().label
                        else -> "Vergleich (${compareTargets.size})"
                    }
                    val compareActive = compareTargets.isNotEmpty()
                    Row(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(
                                if (compareActive) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                            .clickable { showCompareDialog = true }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = null,
                            tint = if (compareActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = compareChipLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (compareActive) FontWeight.Bold else FontWeight.Medium,
                            color = if (compareActive) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 112.dp)
                        )
                    }

                    // Connected 24h / 30 T selector
                    val rangeSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
                    val r24End by animateDpAsState(
                        targetValue = if (!show30Days) 16.dp else 5.dp,
                        animationSpec = rangeSpring,
                        label = "r24End"
                    )
                    val r30Start by animateDpAsState(
                        targetValue = if (show30Days) 16.dp else 5.dp,
                        animationSpec = rangeSpring,
                        label = "r30Start"
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = r24End, bottomEnd = r24End))
                                .background(
                                    if (!show30Days) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .clickable { show30Days = false }
                                .padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "24h",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (!show30Days) FontWeight.Bold else FontWeight.Medium,
                                color = if (!show30Days) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(topStart = r30Start, bottomStart = r30Start, topEnd = 16.dp, bottomEnd = 16.dp))
                                .background(
                                    if (show30Days) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                .clickable { show30Days = true }
                                .padding(horizontal = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "30 T",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (show30Days) FontWeight.Bold else FontWeight.Medium,
                                color = if (show30Days) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (compareTargets.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = primaryName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (primaryIsNrw) {
                            Spacer(Modifier.width(4.dp))
                            SubtleNrwPill()
                        }
                    }
                    compareTargets.forEachIndexed { idx, comp ->
                        val seriesColor = COMPARE_SERIES_COLORS[idx % COMPARE_SERIES_COLORS.size]
                        val isCompLoading = loadingCompareKeys[comp.key] == true
                        val compIsNrw = LanuvApi.parseCompareKey(comp.key) != null
                        Row(
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                .clickable {
                                    compareTargets = compareTargets.filterNot { it.key == comp.key }
                                }
                                .padding(start = 8.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCompLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(10.dp),
                                    strokeWidth = 1.5.dp,
                                    color = seriesColor
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(seriesColor)
                                )
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = comp.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 135.dp)
                            )
                            if (compIsNrw) {
                                Spacer(Modifier.width(4.dp))
                                SubtleNrwPill()
                            }
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "${comp.label} entfernen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            // Connected Expressive 5-metric chart selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val chartMetrics = ChartMetric.entries
                val chartShapeSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
                chartMetrics.forEachIndexed { idx, metric ->
                    val selected = selectedMetric == metric
                    val startR by animateDpAsState(
                        targetValue = if (selected || idx == 0) 16.dp else 6.dp,
                        animationSpec = chartShapeSpring,
                        label = "chartStartR"
                    )
                    val endR by animateDpAsState(
                        targetValue = if (selected || idx == chartMetrics.lastIndex) 16.dp else 6.dp,
                        animationSpec = chartShapeSpring,
                        label = "chartEndR"
                    )
                    val bg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
                        label = "chartBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "chartFg"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(topStart = startR, bottomStart = startR, topEnd = endR, bottomEnd = endR))
                            .background(bg)
                            .clickable { selectedMetric = metric },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = metric.icon,
                            contentDescription = metric.label,
                            tint = fg,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = metric.shortLabel,
                            fontSize = 10.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            val activeHistory = if (show30Days) history30d else history24h
            val activeCompareSeries = compareTargets.mapIndexed { idx, comp ->
                val entriesMap = if (show30Days) compareHistories30d else compareHistories24h
                val seriesLabel = if (LanuvApi.parseCompareKey(comp.key) != null) "${comp.label} (NRW)" else comp.label
                CompareChartSeries(
                    stationName = seriesLabel,
                    color = COMPARE_SERIES_COLORS[idx % COMPARE_SERIES_COLORS.size],
                    entries = entriesMap[comp.key].orEmpty()
                )
            }
            if (isLoadingHistory) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingIndicator(modifier = Modifier.size(40.dp))
                }
            } else {
                InteractiveClimateChart(
                    entries = activeHistory,
                    metric = selectedMetric,
                    is30Days = show30Days,
                    stationName = primaryName,
                    compareSeries = activeCompareSeries
                )
            }
        }
    }

    if (showCompareDialog) {
        var compareQuery by remember { mutableStateOf("") }
        val filteredCandidates = remember(compareCandidates, compareQuery) {
            val q = compareQuery.trim().lowercase(Locale.GERMANY)
            if (q.isEmpty()) compareCandidates
            else compareCandidates.filter {
                it.name.lowercase(Locale.GERMANY).contains(q) ||
                    (it.isNrw && ("nrw".contains(q) || "lanuk".contains(q))) ||
                    (it.isRwth && "rwth".contains(q)) ||
                    (it.isDwd && "dwd".contains(q))
            }
        }
        val cityAvgTarget = CompareTarget(KlimaApi.CITY_AVERAGE_KEY, "Ø Stadt Aachen")

        fun toggleTarget(target: CompareTarget) {
            compareTargets = if (compareTargets.any { it.key == target.key }) {
                compareTargets.filterNot { it.key == target.key }
            } else {
                compareTargets + target
            }
        }

        AlertDialog(
            onDismissRequest = { showCompareDialog = false },
            title = {
                Column {
                    Text("Stationen vergleichen")
                    if (compareTargets.isNotEmpty()) {
                        Text(
                            text = "${compareTargets.size} ausgewählt",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = compareQuery,
                        onValueChange = { compareQuery = it },
                        placeholder = { Text("Station suchen …") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = if (compareQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { compareQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Suche leeren")
                                }
                            }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = compareTargets.any { it.key == cityAvgTarget.key },
                            onClick = { toggleTarget(cityAvgTarget) },
                            label = { Text("Ø Stadt Aachen") }
                        )
                        coldestOtherStation?.let { c ->
                            val t = CompareTarget(c.name, c.name)
                            FilterChip(
                                selected = compareTargets.any { it.key == t.key },
                                onClick = { toggleTarget(t) },
                                label = { Text("Kühlste (${formatNum(c.temperature, 1)}°)") }
                            )
                        }
                        warmestOtherStation?.let { w ->
                            val t = CompareTarget(w.name, w.name)
                            FilterChip(
                                selected = compareTargets.any { it.key == t.key },
                                onClick = { toggleTarget(t) },
                                label = { Text("Wärmste (${formatNum(w.temperature, 1)}°)") }
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .padding(4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(filteredCandidates, key = { it.key }) { candidate ->
                                val selectedIdx = compareTargets.indexOfFirst { it.key == candidate.key }
                                val isSelected = selectedIdx >= 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            toggleTarget(CompareTarget(candidate.key, candidate.name))
                                        }
                                        .padding(horizontal = 8.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(COMPARE_SERIES_COLORS[selectedIdx % COMPARE_SERIES_COLORS.size]),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .border(
                                                    width = 1.5.dp,
                                                    color = MaterialTheme.colorScheme.outline,
                                                    shape = CircleShape
                                                )
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = (if (candidate.isPinned) "📌 " else "") + candidate.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (candidate.isNrw) {
                                            SubtleNrwPill()
                                        } else if (candidate.isRwth) {
                                            SubtleRwthPill()
                                        } else if (candidate.isDwd) {
                                            SubtleDwdPill()
                                        }
                                    }
                                    candidate.temperature?.let { temp ->
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${formatNum(temp, 1)}°",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showCompareDialog = false }) {
                    Text("Fertig")
                }
            },
            dismissButton = if (compareTargets.isNotEmpty()) {
                {
                    TextButton(
                        onClick = {
                            compareTargets = emptyList()
                            showCompareDialog = false
                        }
                    ) {
                        Text("Alle entfernen")
                    }
                }
            } else null
        )
    }
}

@Composable
private fun IconLabel(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    hasInfo: Boolean = false,
    infoExpanded: Boolean = false,
    onToggleInfo: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .then(
                if (hasInfo && onToggleInfo != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (infoExpanded) cs.primaryContainer.copy(alpha = 0.35f) else Color.Transparent)
                        .clickable(onClick = onToggleInfo)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                } else Modifier
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(icon, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(13.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (infoExpanded) cs.primary else cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (hasInfo) {
                Icon(
                    imageVector = if (infoExpanded) Icons.Default.Info else Icons.Outlined.Info,
                    contentDescription = "Info zu $label",
                    tint = if (infoExpanded) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.size(11.dp)
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private data class CompareTarget(
    val key: String,
    val label: String
)

internal val COMPARE_SERIES_COLORS = listOf(
    Color(0xFFFB8C00), // Orange
    Color(0xFF00897B), // Teal
    Color(0xFF8E24AA), // Purple
    Color(0xFFE53935), // Red
    Color(0xFF3949AB), // Indigo
    Color(0xFF43A047)  // Green
)

private data class CompareChartSeries(
    val stationName: String,
    val color: Color,
    val entries: List<HistoryEntry>
)

private data class PreparedCompareSeries(
    val stationName: String,
    val color: Color,
    val points: List<Pair<HistoryEntry, Double>>,
    val byTime: Map<Long, Double>
) {
    fun valueNear(targetTime: Long, is30Days: Boolean): Double? {
        byTime[targetTime]?.let { return it }
        val maxTolMs = if (is30Days) 14L * 3600_000L else 36L * 60_000L
        var bestVal: Double? = null
        var bestDiff = Long.MAX_VALUE
        for ((e, v) in points) {
            val diff = abs(e.time - targetTime)
            if (diff <= maxTolMs && diff < bestDiff) {
                bestDiff = diff
                bestVal = v
            }
        }
        return bestVal
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveClimateChart(
    entries: List<HistoryEntry>,
    metric: ChartMetric,
    is30Days: Boolean,
    stationName: String = "",
    compareSeries: List<CompareChartSeries> = emptyList()
) {
    val validPoints = remember(entries, metric) {
        entries.mapNotNull { entry ->
            val v = metric.extractor(entry) ?: return@mapNotNull null
            entry to v
        }
    }
    val preparedCompares = remember(compareSeries, metric) {
        compareSeries.mapNotNull { series ->
            val pts = series.entries.mapNotNull { entry ->
                val v = metric.extractor(entry) ?: return@mapNotNull null
                entry to v
            }
            if (pts.isEmpty()) return@mapNotNull null
            PreparedCompareSeries(
                stationName = series.stationName,
                color = series.color,
                points = pts,
                byTime = pts.associate { (e, v) -> e.time to v }
            )
        }
    }
    val hasCompares = preparedCompares.isNotEmpty()

    var selectedIndex by remember(validPoints) { mutableStateOf<Int?>(null) }

    if (validPoints.isEmpty()) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Keine Verlaufsdaten für ${metric.label} verfügbar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val allYValues = remember(validPoints, preparedCompares, metric) {
        buildList {
            validPoints.forEach { (e, v) ->
                add(v)
                if (metric == ChartMetric.TEMPERATURE && !hasCompares) {
                    e.tempMin?.let { add(it) }
                    e.tempMax?.let { add(it) }
                }
            }
            preparedCompares.forEach { series ->
                series.points.forEach { (_, v) -> add(v) }
            }
        }
    }
    val rawMin = allYValues.minOrNull() ?: 0.0
    val rawMax = allYValues.maxOrNull() ?: 1.0
    val range = (rawMax - rawMin).let { if (it < 0.5) 1.0 else it }
    val minY = rawMin - range * 0.10
    val maxY = rawMax + range * 0.10
    val spanY = (maxY - minY).coerceAtLeast(0.5)

    val lineColor = MaterialTheme.colorScheme.primary
    val bandColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    val cursorColor = MaterialTheme.colorScheme.secondary
    val dotCenterColor = MaterialTheme.colorScheme.surface

    val minTime = validPoints.first().first.time
    val maxTime = validPoints.last().first.time
    val timeSpan = (maxTime - minTime).coerceAtLeast(1L)

    // Selected-value callout or summary bar (expands cleanly for multi-station values)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selectedIndex != null) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            }
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
    ) {
        val sel = selectedIndex?.let { validPoints.getOrNull(it) }
        if (sel != null) {
            val (entry, value) = sel
            val timeFmt = if (is30Days) {
                SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            } else {
                SimpleDateFormat("dd.MM., HH:mm 'Uhr'", Locale.GERMANY)
            }
            val timeLabel = timeFmt.format(Date(entry.time))
            val compareValuesAtTime = preparedCompares.mapNotNull { series ->
                val cv = series.valueNear(entry.time, is30Days) ?: return@mapNotNull null
                Triple(series.stationName, series.color, cv)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${formatNum(value, metric.decimals)} ${metric.unit}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                if (compareValuesAtTime.size == 1) {
                    val (cName, cColor, cVal) = compareValuesAtTime.first()
                    val diff = value - cVal
                    val sign = if (diff >= 0) "+" else ""
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(cColor)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "$cName: ${formatNum(cVal, metric.decimals)} ${metric.unit} (Δ $sign${formatNum(diff, metric.decimals)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (compareValuesAtTime.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        compareValuesAtTime.forEach { (cName, cColor, cVal) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(cColor)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "$cName: ${formatNum(cVal, metric.decimals)} ${metric.unit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    val extra = when (metric) {
                        ChartMetric.TEMPERATURE -> {
                            if (entry.tempMin != null && entry.tempMax != null) {
                                "Min ${formatNum(entry.tempMin, 1)}° · Max ${formatNum(entry.tempMax, 1)}°"
                            } else null
                        }
                        ChartMetric.WIND -> entry.gust?.let { "Böen ${formatNum(it, 1)} m/s" }
                        else -> null
                    }
                    if (extra != null) {
                        Text(
                            text = extra,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            val periodMin = validPoints.minOf { it.second }
            val periodMax = validPoints.maxOf { it.second }
            val periodAvg = validPoints.map { it.second }.average()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Tippen oder wischen für Einzelwerte",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Ø ${formatNum(periodAvg, metric.decimals)} ${metric.unit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (preparedCompares.size == 1) {
                    val c = preparedCompares.first()
                    val cAvg = c.points.map { it.second }.average()
                    val diff = periodAvg - cAvg
                    val sign = if (diff >= 0) "+" else ""
                    Text(
                        text = "$stationName Ø ${formatNum(periodAvg, metric.decimals)} vs. ${c.stationName} Ø ${formatNum(cAvg, metric.decimals)} ($sign${formatNum(diff, metric.decimals)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else if (preparedCompares.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        preparedCompares.forEach { c ->
                            val cAvg = c.points.map { it.second }.average()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(c.color)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${c.stationName} Ø ${formatNum(cAvg, metric.decimals)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Min ${formatNum(periodMin, metric.decimals)} · Max ${formatNum(periodMax, metric.decimals)} ${metric.unit}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Y-axis + Canvas Chart + Clean Horizontal X-axis
    val yTickCount = 4
    val yTicks = List(yTickCount) { i ->
        maxY - (spanY * i / (yTickCount - 1))
    }

    fun pickIndex(xPx: Float, widthPx: Float): Int {
        if (validPoints.size <= 1 || widthPx <= 0f) return 0
        val fraction = (xPx / widthPx).coerceIn(0f, 1f)
        return (fraction * (validPoints.size - 1)).roundToInt().coerceIn(0, validPoints.lastIndex)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(190.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.width(46.dp).fillMaxHeight().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                yTicks.forEach { tick ->
                    Text(
                        text = formatNum(tick, metric.decimals),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            ComposeCanvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 8.dp)
                    .pointerInput(validPoints) {
                        detectTapGestures { offset ->
                            val idx = pickIndex(offset.x, size.width.toFloat())
                            selectedIndex = if (selectedIndex == idx) null else idx
                        }
                    }
                    .pointerInput(validPoints) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                selectedIndex = pickIndex(offset.x, size.width.toFloat())
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                selectedIndex = pickIndex(change.position.x, size.width.toFloat())
                            }
                        )
                    }
            ) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@ComposeCanvas

                fun xFor(i: Int): Float =
                    if (validPoints.size <= 1) w / 2f else (i.toFloat() / (validPoints.size - 1)) * w

                fun xForTime(t: Long): Float =
                    if (validPoints.size <= 1) w / 2f else (((t - minTime).toFloat() / timeSpan.toFloat()) * w).coerceIn(0f, w)

                fun yFor(v: Double): Float =
                    (h - ((v - minY) / spanY).toFloat() * h).coerceIn(0f, h)

                for (i in 0 until yTickCount) {
                    val y = h * i / (yTickCount - 1)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (metric == ChartMetric.TEMPERATURE && validPoints.size > 1 && !hasCompares) {
                    val hasRange = validPoints.any { (e, _) -> e.tempMin != null && e.tempMax != null }
                    if (hasRange) {
                        val bandPath = ComposePath().apply {
                            validPoints.forEachIndexed { idx, (e, v) ->
                                val x = xFor(idx)
                                val y = yFor(e.tempMax ?: v)
                                if (idx == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            for (idx in validPoints.lastIndex downTo 0) {
                                val (e, v) = validPoints[idx]
                                lineTo(xFor(idx), yFor(e.tempMin ?: v))
                            }
                            close()
                        }
                        drawPath(path = bandPath, color = bandColor)
                    }
                }

                preparedCompares.forEach { series ->
                    if (series.points.size > 1) {
                        val compPath = ComposePath()
                        series.points.forEachIndexed { idx, (e, v) ->
                            val x = xForTime(e.time)
                            val y = yFor(v)
                            if (idx == 0) compPath.moveTo(x, y) else compPath.lineTo(x, y)
                        }
                        drawPath(
                            path = compPath,
                            color = series.color,
                            style = Stroke(
                                width = 2.1.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    } else if (series.points.size == 1) {
                        val (e, v) = series.points.first()
                        drawCircle(
                            color = series.color,
                            radius = 3.5.dp.toPx(),
                            center = Offset(xForTime(e.time), yFor(v))
                        )
                    }
                }

                val linePath = ComposePath()
                val fillPath = ComposePath()
                validPoints.forEachIndexed { idx, (_, v) ->
                    val x = xFor(idx)
                    val y = yFor(v)
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                }
                if (validPoints.size > 1) {
                    fillPath.lineTo(xFor(validPoints.lastIndex), h)
                    fillPath.close()
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = if (!hasCompares) 0.28f else 0.12f), Color.Transparent),
                            startY = 0f,
                            endY = h
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                } else {
                    drawCircle(
                        color = lineColor,
                        radius = 4.dp.toPx(),
                        center = Offset(xFor(0), yFor(validPoints[0].second))
                    )
                }

                val selIdx = selectedIndex
                if (selIdx != null && selIdx in validPoints.indices) {
                    val selEntry = validPoints[selIdx].first
                    val sx = xFor(selIdx)
                    val sy = yFor(validPoints[selIdx].second)

                    drawLine(
                        color = cursorColor.copy(alpha = 0.8f),
                        start = Offset(sx, 0f),
                        end = Offset(sx, h),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                    )
                    preparedCompares.forEach { series ->
                        series.valueNear(selEntry.time, is30Days)?.let { cv ->
                            val cy = yFor(cv)
                            drawCircle(color = series.color.copy(alpha = 0.25f), radius = 8.5.dp.toPx(), center = Offset(sx, cy))
                            drawCircle(color = series.color, radius = 4.5.dp.toPx(), center = Offset(sx, cy))
                            drawCircle(color = dotCenterColor, radius = 2.dp.toPx(), center = Offset(sx, cy))
                        }
                    }
                    drawCircle(
                        color = lineColor.copy(alpha = 0.25f),
                        radius = 10.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 5.5.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = dotCenterColor,
                        radius = 2.5.dp.toPx(),
                        center = Offset(sx, sy)
                    )
                }
            }
        }

        val xLabelCount = minOf(5, validPoints.size)
        val xLabelIndices = remember(validPoints, xLabelCount) {
            if (xLabelCount <= 1) {
                listOf(0)
            } else {
                List(xLabelCount) { i ->
                    ((i.toFloat() / (xLabelCount - 1)) * validPoints.lastIndex).roundToInt()
                }.distinct()
            }
        }
        val xFmt = remember(is30Days) {
            SimpleDateFormat(if (is30Days) "dd.MM." else "HH:mm", Locale.GERMANY).apply {
                if (is30Days) timeZone = TimeZone.getTimeZone("UTC")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 54.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            xLabelIndices.forEach { idx ->
                Text(
                    text = xFmt.format(Date(validPoints[idx].first.time)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
