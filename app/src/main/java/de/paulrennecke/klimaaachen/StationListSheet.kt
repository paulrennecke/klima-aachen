package de.paulrennecke.klimaaachen

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Storm
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint
import java.util.Locale

private enum class StationListSortMode {
    DISTANCE,
    LOWEST,
    HIGHEST;

    fun labelFor(metric: MapMetric): String = when (this) {
        DISTANCE -> "Nähe"
        LOWEST -> when (metric) {
            MapMetric.TEMPERATURE -> "Kühlste"
            MapMetric.WIND -> "Ruhigste"
            MapMetric.GUST -> "Schwächste"
            MapMetric.HUMIDITY -> "Trockenste"
            MapMetric.SOLAR -> "Schattigste"
            MapMetric.PM10, MapMetric.PM25, MapMetric.NO2 -> "Sauberste"
            MapMetric.RAIN -> "Trockenste"
            MapMetric.PRESSURE -> "Tiefster"
        }
        HIGHEST -> when (metric) {
            MapMetric.TEMPERATURE -> "Wärmste"
            MapMetric.WIND -> "Windigste"
            MapMetric.GUST -> "Stärkste"
            MapMetric.HUMIDITY -> "Feuchteste"
            MapMetric.SOLAR -> "Sonnigste"
            MapMetric.PM10, MapMetric.PM25, MapMetric.NO2 -> "Höchste"
            MapMetric.RAIN -> "Meister"
            MapMetric.PRESSURE -> "Höchster"
        }
    }

    fun iconFor(metric: MapMetric): ImageVector = when (this) {
        DISTANCE -> Icons.Default.NearMe
        LOWEST -> when (metric) {
            MapMetric.TEMPERATURE -> Icons.Default.AcUnit
            else -> Icons.Default.ArrowDownward
        }
        HIGHEST -> when (metric) {
            MapMetric.TEMPERATURE -> Icons.Default.Whatshot
            MapMetric.WIND -> Icons.Default.Air
            MapMetric.GUST -> Icons.Default.Storm
            MapMetric.HUMIDITY -> Icons.Default.WaterDrop
            MapMetric.SOLAR -> Icons.Default.WbSunny
            MapMetric.RAIN -> Icons.Default.Umbrella
            else -> Icons.Default.ArrowUpward
        }
    }
}

internal enum class StationSourceFilter(
    val label: String,
    val icon: ImageVector,
    val bannerTitle: String? = null,
    val bannerDesc: String? = null,
    val bannerUrl: String? = null,
    val isDefaultEnabled: Boolean = true,
    val calibrationBadge: String = "",
    val dataSummary: String = "",
    val calibrationSummary: String = ""
) {
    ALL("Alle", Icons.Default.Public),
    KLIMANETZ(
        "Klimanetz",
        Icons.Default.Sensors,
        "Klimamessnetz · Stadt Aachen",
        "Städtisches Klimamessnetz & Umweltzwilling Aachen (offenedaten.aachen.de).",
        "https://www.aachen.de/in-aachen-leben/klima-umwelt/klimaanpassung/klimamessnetz/",
        isDefaultEnabled = true,
        calibrationBadge = "Kommunal · gewartet",
        dataSummary = "Rund 100 städtische Stationen mit Temperatur, Luftfeuchte, Wind, Böen, Luftdruck und Sonneneinstrahlung inkl. 24h- & 30-Tage-Verlauf.",
        calibrationSummary = "Kommunales Messnetz der Stadt Aachen (regio iT). Regelmäßig gewartet, aber stadtnah montiert (z. B. an Laternen/Gebäuden) – ideal für Mikroklima, lokal leicht durch Sonne oder Fassaden beeinflussbar."
    ),
    NRW(
        "NRW",
        Icons.Default.Air,
        "Landesmessnetz LUQS · LANUK NRW",
        "Stündliche Klima- & Luftqualitätsdaten sowie NO₂-Passivsammler in Aachen (luftqualitaet.nrw.de).",
        LanuvApi.SOURCE_URL,
        isDefaultEnabled = true,
        calibrationBadge = "Amtlich · EU/DIN-genormt",
        dataSummary = "Amtliche Luftqualität (LQI, NO₂, PM10, O₃, NO), Niederschlag sowie Temperatur, Luftfeuchte, Wind, Luftdruck & Strahlung (Burtscheid, Wilhelmstraße) plus NO₂-Passivsammler.",
        calibrationSummary = "Amtliches Landesmessnetz (LUQS NRW), nach strengen EU- und DIN-Normen kalibriert und qualitätsgesichert – höchste Messverlässlichkeit."
    ),
    DWD(
        "DWD",
        Icons.Default.Cloud,
        "Deutscher Wetterdienst (DWD Open Data)",
        "Offizielle Referenzstation Aachen-Orsbach (ID 15000) über Bright Sky API.",
        DwdOrsbachApi.SOURCE_URL,
        isDefaultEnabled = true,
        calibrationBadge = "Amtlich · WMO-Standard",
        dataSummary = "Temperatur, Taupunkt, Luftfeuchte, Luftdruck (NN), Wind, Böen, Niederschlag, Bewölkung, Sichtweite und Sonne sowie Wetterwarnungen, Pollen & UV.",
        calibrationSummary = "Offizielle Referenzstation des Deutschen Wetterdienstes (Aachen-Orsbach, ID 15000) nach internationalen WMO-Normen – höchste Genauigkeit und Normierung."
    ),
    RWTH(
        "RWTH",
        Icons.Default.Sensors,
        "RWTH Aachen · Physik & Klimageo",
        "Physikzentrum (Campus Melaten) sowie Klimamessstationen Aachen-Hörn & Wildenhof (Rursee).",
        RwthPhysikApi.SOURCE_URL,
        isDefaultEnabled = false,
        calibrationBadge = "Universität · Forschung",
        dataSummary = "Physikzentrum (Melaten: Temp., Feuchte, Wind, Luftdruck NN, Niederschlag & 30-Tage-Verlauf) sowie Klimageo Aachen-Hörn & Wildenhof (inkl. Bodentemperatur & Strahlungsbilanz).",
        calibrationSummary = "Wissenschaftliche Universitätsstationen (gut betreut, aber keine amtlichen DWD-Referenzstandorte). Die Klimageo-Livewerte werden automatisch per Texterkennung (OCR) aus 10-Minuten-Grafiken ausgelesen."
    ),
    EDKA(
        "EDKA",
        Icons.Default.FlightTakeoff,
        "Flugplatz Aachen-Merzbrück (EDKA)",
        "Automatisierte Flugplatzwetter-Daten (METAR, QNH, Wind & Böen · wetter-edka.de).",
        EdkaApi.SOURCE_URL,
        isDefaultEnabled = false,
        calibrationBadge = "Luftfahrt · lokal",
        dataSummary = "Automatisierte Flugplatzwetter-Daten (METAR, Temperatur, Taupunkt, QNH-Luftdruck, 2-/10-Min-Wind, Extremböen & Querwind).",
        calibrationSummary = "Nach Luftfahrt-Vorgaben kalibrierte Flugwetterstation außerhalb Aachens (Merzbrück); die Luftfeuchte wird rechnerisch aus Temperatur und Taupunkt geschätzt. Ersetzt keine Flugwetterberatung."
    ),
    COMMUNITY(
        "Community",
        Icons.Default.Groups,
        "Sensor.Community · Bürgerdaten",
        "Private Feinstaub- & Klimasensoren im Umkreis (8 km) – nicht amtlich kalibriert.",
        SensorCommunityApi.SOURCE_URL,
        isDefaultEnabled = false,
        calibrationBadge = "Bürgerdaten · unkalibriert",
        dataSummary = "Private Citizen-Science-Sensoren im 8-km-Umkreis mit Feinstaub (PM2.5, PM10) sowie teilweise Temperatur, Luftfeuchte und Luftdruck.",
        calibrationSummary = "Nicht amtlich kalibriert oder genormt. Je nach DIY-Sensortyp (z. B. SDS011, BME280), Montageort (Sonne/Hauswand) und hoher Luftfeuchtigkeit können Messwerte deutlich von Referenzstationen abweichen."
    ),
    MANNHEIM(
        "Mannheim",
        Icons.Default.LocationCity,
        "Stadtklima Mannheim · Smart City (MACspeeDZ)",
        "Kommunales Klimamessnetz Mannheim – baugleiche Sensoren wie Klimanetz Aachen (smartmannheim.de, dl-de/by-2-0).",
        MannheimClimateApi.SOURCE_URL,
        isDefaultEnabled = false,
        calibrationBadge = "Kommunal · MACspeeDZ",
        dataSummary = "Alle 17 Mannheimer Stadtbezirke live + ~400 weitere Sensor-Standorte per Tipp auf der Karte nachladbar (Temperatur, Luftfeuchte, Luftdruck, Sonne, Wind & Böen, plus Städtevergleich & Open-Data-Archiv).",
        calibrationSummary = "Baugleiche kommunale MACspeeDZ-Sensoren wie im Klimamessnetz Aachen (regelmäßig gewartet, stadtnah montiert). Wegen des API-Limits (30 Abrufe/Std.) werden die 17 Bezirks-Hauptstationen direkt geladen und alle weiteren Punkte erst beim Antippen live abgefragt."
    )
}

@Composable
internal fun SourceCalibrationWarningDialog(
    source: StationSourceFilter,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = source.icon,
                contentDescription = null,
                tint = cs.primary
            )
        },
        title = { Text("Quelle „${source.label}“ aktivieren?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Bitte beachte: Zusätzliche Datenquellen binden verschiedenste Sensoren aus unterschiedlichen Quellen ein, die teilweise nicht amtlich kalibriert, gewartet oder nach einheitlichen Standards genormt sind. Messwerte können je nach Sensortyp, Aufstellort und Witterung deutlich abweichen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cs.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${source.label} · ${source.calibrationBadge}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )
                        Text(
                            text = source.dataSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurface
                        )
                        Text(
                            text = source.calibrationSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Trotzdem aktivieren")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}

internal data class SourceLink(val title: String, val desc: String, val url: String)

/** Individual data sources behind a filter chip (RWTH bundles several stations from different providers). */
internal val StationSourceFilter.links: List<SourceLink>
    get() = when (this) {
        StationSourceFilter.RWTH -> listOf(
            SourceLink(
                "RWTH Aachen · Physikzentrum",
                "Wetterstation am Physikzentrum (Campus Melaten) mit Niederschlag, Luftdruck & Verläufen.",
                RwthPhysikApi.SOURCE_URL
            ),
            SourceLink(
                "RWTH Klimageo · Aachen-Hörn",
                "Klimamessstation des Lehr- und Forschungsgebiets Klimageographie (10-Minuten-Messgrafiken).",
                RwthKlimageoStationId.HOERN.sourceUrl
            ),
            SourceLink(
                "RWTH Klimageo · Woffelsbach-Wildenhof",
                "Klimamessstation am Rursee des Lehr- und Forschungsgebiets Klimageographie.",
                RwthKlimageoStationId.WILDENHOF.sourceUrl
            )
        )
        else -> if (bannerTitle != null && bannerUrl != null) {
            listOf(SourceLink(bannerTitle, bannerDesc.orEmpty(), bannerUrl))
        } else {
            emptyList()
        }
    }

private data class UnifiedStationEntry(
    val uniqueKey: String,
    val source: StationSourceFilter,
    val name: String,
    val distanceKm: Double,
    val temperature: Double?,
    val windSpeed: Double?,
    val solarRadiation: Double?,
    val metricValue: Double?,
    val subtitle: String,
    val trailingPrimary: String,
    val trailingColor: Color,
    val trailingBadge: Pair<String, Color>? = null,
    val dotColor: Color,
    val isPinned: Boolean = false,
    val isStale: Boolean = false,
    val searchTokens: String = "",
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StationListSheet(
    stations: List<Sensor>,
    airQualityStations: List<LanuvAirQualityStation>,
    rwthPhysikStation: RwthPhysikStation?,
    rwthKlimageoStations: List<RwthKlimageoStation>,
    dwdOrsbachStation: DwdOrsbachStation?,
    edkaStation: EdkaStation?,
    communityStations: List<CommunitySensorStation>,
    mannheimStations: List<MannheimClimateStation> = emptyList(),
    pinnedStationNames: Set<String>,
    referenceLocation: GeoPoint,
    trends: Map<String, Int>,
    selectedMetric: MapMetric,
    useRelativeScale: Boolean,
    metricStats: MapMetricStats?,
    enabledSources: Set<StationSourceFilter>,
    hiddenSources: Set<StationSourceFilter> = emptySet(),
    onToggleSource: (StationSourceFilter) -> Unit,
    onSetAllSources: (Boolean) -> Unit,
    onIgnoreStation: (String) -> Unit = {},
    onClose: (() -> Unit)? = null,
    onSelectStation: (Sensor) -> Unit,
    onSelectAirQualityStation: (LanuvAirQualityStation) -> Unit,
    onSelectRwthPhysikStation: (RwthPhysikStation) -> Unit,
    onSelectRwthKlimageoStation: (RwthKlimageoStation) -> Unit,
    onSelectDwdOrsbachStation: (DwdOrsbachStation) -> Unit,
    onSelectEdkaStation: (EdkaStation) -> Unit,
    onSelectCommunityStation: (CommunitySensorStation) -> Unit,
    onSelectMannheimStation: (MannheimClimateStation) -> Unit = {}
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(StationListSortMode.DISTANCE) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val nowMs = remember { System.currentTimeMillis() }

    LaunchedEffect(enabledSources, sortMode, query) {
        listState.scrollToItem(0)
    }

    fun formatMetricTrailing(value: Double?, trendArrowSuffix: String = ""): String {
        if (value == null) return "–"
        return when (selectedMetric) {
            MapMetric.TEMPERATURE -> "${formatNum(value, 1)}°$trendArrowSuffix"
            MapMetric.WIND, MapMetric.GUST -> "${formatNum(value, 1)} m/s"
            MapMetric.HUMIDITY -> "${formatNum(value, 0)}%"
            MapMetric.SOLAR -> "${formatNum(value, 0)} W/m²"
            MapMetric.PM10, MapMetric.PM25, MapMetric.NO2 -> "${formatNum(value, 0)} µg"
            MapMetric.RAIN -> "${formatNum(value, 1)} mm"
            MapMetric.PRESSURE -> "${formatNum(value, 0)} hPa"
        }
    }

    fun metricEntryColor(value: Double?, stale: Boolean = false): Color {
        if (value == null) return cs.onSurfaceVariant.copy(alpha = 0.45f)
        if (stale) return cs.onSurfaceVariant
        if (!useRelativeScale && selectedMetric == MapMetric.TEMPERATURE) {
            return composeTempColor(value)
        }
        val argb = if (useRelativeScale) {
            relativeColorForMetric(selectedMetric, value, metricStats)
        } else {
            fixedColorForMetric(selectedMetric, value)
        }
        return Color(argb)
    }

    val allEntries = remember(
        stations,
        airQualityStations,
        rwthPhysikStation,
        rwthKlimageoStations,
        dwdOrsbachStation,
        edkaStation,
        communityStations,
        mannheimStations,
        pinnedStationNames,
        referenceLocation,
        trends,
        selectedMetric,
        useRelativeScale,
        metricStats,
        nowMs
    ) {
        val list = ArrayList<UnifiedStationEntry>(stations.size + 40)

        // 1) Klimanetz Stadt Aachen
        stations.forEach { s ->
            val stale = s.isStale(nowMs)
            val dist = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, s.lat, s.lon)
            val trend = trends[s.name]
            val arrow = if (!stale && trend != null && selectedMetric == MapMetric.TEMPERATURE) " ${trendArrow(trend)}" else ""
            val mv = selectedMetric.extractValue(s)
            val sub = listOfNotNull(
                "${formatNum(dist, 1)} km",
                s.humidity?.let { "${formatNum(it, 0)}%" },
                s.windSpeed?.let { "${formatNum(it, 1)} m/s" },
                s.solarRadiation?.let { "${formatNum(it, 0)} W/m²" }
            ).joinToString(" · ")
            list.add(
                UnifiedStationEntry(
                    uniqueKey = "city:${s.name}",
                    source = StationSourceFilter.KLIMANETZ,
                    name = s.name,
                    distanceKm = dist,
                    temperature = s.temperature,
                    windSpeed = s.windSpeed,
                    solarRadiation = s.solarRadiation,
                    metricValue = mv,
                    subtitle = sub,
                    trailingPrimary = formatMetricTrailing(mv, arrow),
                    trailingColor = metricEntryColor(mv, stale),
                    dotColor = if (stale) Color.Gray else metricEntryColor(mv, false),
                    isPinned = s.isPinned || s.name in pinnedStationNames,
                    isStale = stale,
                    searchTokens = "klimanetz stadt aachen",
                    onClick = { onSelectStation(s) }
                )
            )
        }

        // 2) RWTH Physikzentrum
        rwthPhysikStation?.let { rwth ->
            val dist = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, rwth.lat, rwth.lon)
            val mv = selectedMetric.extractValue(rwth.toClimateSensor())
            val sub = listOfNotNull(
                "${formatNum(dist, 1)} km",
                rwth.humidity?.let { "${formatNum(it, 0)}%" },
                rwth.windSpeed?.let { "${formatNum(it, 1)} m/s" },
                rwth.pressureSeaLevel?.let { "${formatNum(it, 0)} hPa NN" },
                rwth.rainIntensityMmH?.takeIf { it > 0.0 }?.let { "Regen ${formatNum(it, 1)} mm/h" }
            ).joinToString(" · ")
            list.add(
                UnifiedStationEntry(
                    uniqueKey = "rwth:physik",
                    source = StationSourceFilter.RWTH,
                    name = rwth.name,
                    distanceKm = dist,
                    temperature = rwth.temperature,
                    windSpeed = rwth.windSpeed,
                    solarRadiation = null,
                    metricValue = mv,
                    subtitle = sub,
                    trailingPrimary = formatMetricTrailing(mv),
                    trailingColor = metricEntryColor(mv),
                    dotColor = metricEntryColor(mv),
                    isPinned = rwth.name in pinnedStationNames,
                    searchTokens = "rwth physik melaten",
                    onClick = { onSelectRwthPhysikStation(rwth) }
                )
            )
        }

        // 3) RWTH Klimageo (Aachen-Hörn & Wildenhof Rursee)
        rwthKlimageoStations.forEach { kg ->
            val dist = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, kg.lat, kg.lon)
            val mv = if (kg.hasAnyReading) selectedMetric.extractValue(kg.toClimateSensor()) else null
            val sub = if (kg.hasAnyReading) {
                listOfNotNull(
                    "${formatNum(dist, 1)} km",
                    kg.humidity?.let { "${formatNum(it, 0)}%" },
                    kg.windSpeed?.let { "${formatNum(it, 1)} m/s" },
                    kg.solarRadiation?.let { "${formatNum(it, 0)} W/m²" },
                    kg.soilTemp5Cm?.let { "Boden ${formatNum(it, 1)}°" }
                ).joinToString(" · ")
            } else {
                "${formatNum(dist, 1)} km · ${kg.stationId.subtitlePlace} · 10-Min-Grafiken"
            }
            list.add(
                UnifiedStationEntry(
                    uniqueKey = "rwth:klimageo:${kg.stationId.id}",
                    source = StationSourceFilter.RWTH,
                    name = kg.name,
                    distanceKm = dist,
                    temperature = kg.temperature,
                    windSpeed = kg.windSpeed,
                    solarRadiation = kg.solarRadiation,
                    metricValue = mv,
                    subtitle = sub,
                    trailingPrimary = if (kg.hasAnyReading) formatMetricTrailing(mv) else "Grafiken",
                    trailingColor = if (kg.hasAnyReading) metricEntryColor(mv) else cs.primary,
                    dotColor = if (mv != null) metricEntryColor(mv) else Color(RwthPhysikApi.BADGE_COLOR).copy(alpha = 0.5f),
                    isPinned = kg.name in pinnedStationNames,
                    searchTokens = "rwth klimageo ${kg.stationId.subtitlePlace}",
                    onClick = { onSelectRwthKlimageoStation(kg) }
                )
            )
        }

        // 4) DWD Aachen-Orsbach
        dwdOrsbachStation?.let { dwd ->
            val dist = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, dwd.lat, dwd.lon)
            val mv = selectedMetric.extractValue(dwd.toClimateSensor())
            val sub = listOfNotNull(
                "${formatNum(dist, 1)} km",
                dwd.humidity?.let { "${formatNum(it, 0)}%" },
                dwd.windSpeed?.let { "${formatNum(it, 1)} m/s" },
                dwd.cloudCoverPct?.let { "Wolken $it%" },
                dwd.visibilityM?.let { "Sicht ${formatNum(it / 1000.0, 1)} km" }
            ).joinToString(" · ")
            list.add(
                UnifiedStationEntry(
                    uniqueKey = "dwd:15000",
                    source = StationSourceFilter.DWD,
                    name = dwd.name,
                    distanceKm = dist,
                    temperature = dwd.temperature,
                    windSpeed = dwd.windSpeed,
                    solarRadiation = dwd.solarWm2,
                    metricValue = mv,
                    subtitle = sub,
                    trailingPrimary = formatMetricTrailing(mv),
                    trailingColor = metricEntryColor(mv),
                    dotColor = metricEntryColor(mv),
                    isPinned = dwd.name in pinnedStationNames,
                    searchTokens = "dwd orsbach wetterdienst",
                    onClick = { onSelectDwdOrsbachStation(dwd) }
                )
            )
        }

        // 5) Flugplatz Merzbrück (EDKA)
        edkaStation?.let { edka ->
            val dist = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, edka.lat, edka.lon)
            val mv = selectedMetric.extractValue(edka.toClimateSensor())
            val sub = listOfNotNull(
                "${formatNum(dist, 1)} km",
                edka.windSpeedMs?.let { "Wind ${formatNum(it, 1)} m/s" },
                edka.gustMaxMs?.let { "Böe ${formatNum(it, 1)} m/s" },
                edka.qnhHpa?.let { "QNH ${formatNum(it, 0)} hPa" }
            ).joinToString(" · ")
            list.add(
                UnifiedStationEntry(
                    uniqueKey = "edka:merzbrueck",
                    source = StationSourceFilter.EDKA,
                    name = edka.name,
                    distanceKm = dist,
                    temperature = edka.temperature,
                    windSpeed = edka.windSpeedMs,
                    solarRadiation = null,
                    metricValue = mv,
                    subtitle = sub,
                    trailingPrimary = formatMetricTrailing(mv),
                    trailingColor = metricEntryColor(mv),
                    dotColor = metricEntryColor(mv),
                    isPinned = edka.name in pinnedStationNames,
                    searchTokens = "edka flugplatz merzbrück metar",
                    onClick = { onSelectEdkaStation(edka) }
                )
            )
        }

        // 6) LANUK NRW (Live & NO2 Passive)
        airQualityStations.forEach { aq ->
            val dist = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, aq.lat, aq.lon)
            val climate = if (!aq.isPassiveSampler) aq.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude) else null
            val mv = if (!aq.isPassiveSampler && climate != null) {
                selectedMetric.extractValue(climate)
            } else if (selectedMetric == MapMetric.NO2) {
                aq.latestReadings[LanuvMetricType.NO2]?.rawValue
            } else {
                null
            }
            val badgeCol = if (aq.isPassiveSampler) Color(0xFF5C6BC0) else lqiComposeColor(aq.lqi)
            val badgeTxt = if (aq.isPassiveSampler) {
                if (selectedMetric == MapMetric.NO2) {
                    aq.latestPassivePeriod ?: "Passiv"
                } else {
                    aq.latestReadings[LanuvMetricType.NO2]?.let { "NO₂ ${it.displayText} µg" } ?: "Passiv"
                }
            } else {
                "Luft: ${lqiDisplayLabel(aq.lqi, aq.lqiText)}"
            }
            val sub = if (climate != null) {
                listOfNotNull(
                    "${formatNum(dist, 1)} km",
                    climate.humidity?.let { "${formatNum(it, 0)}%" },
                    climate.windSpeed?.let { "${formatNum(it, 1)} m/s" },
                    aq.latestReadings[LanuvMetricType.NO2]?.let { "NO₂ ${it.displayText}" },
                    aq.latestReadings[LanuvMetricType.PM10]?.let { "PM10 ${it.displayText}" },
                    aq.rain24hSum?.takeIf { it >= 0.1 }?.let { "Regen ${formatNum(it, 1)} mm" }
                ).joinToString(" · ")
            } else {
                listOfNotNull(
                    "${formatNum(dist, 1)} km",
                    "NO₂-Passivsammler",
                    aq.latestPassivePeriod ?: aq.address
                ).joinToString(" · ")
            }
            val tr = aq.temperatureTrend()
            val arrow = if (tr != null && selectedMetric == MapMetric.TEMPERATURE) " ${trendArrow(tr)}" else ""
            list.add(
                UnifiedStationEntry(
                    uniqueKey = "nrw:${aq.key}",
                    source = StationSourceFilter.NRW,
                    name = aq.name,
                    distanceKm = dist,
                    temperature = climate?.temperature,
                    windSpeed = climate?.windSpeed,
                    solarRadiation = climate?.solarRadiation,
                    metricValue = mv,
                    subtitle = sub,
                    trailingPrimary = formatMetricTrailing(mv, arrow),
                    trailingColor = metricEntryColor(mv),
                    trailingBadge = badgeTxt to badgeCol,
                    dotColor = if (mv != null) metricEntryColor(mv) else badgeCol.copy(alpha = 0.5f),
                    isPinned = aq.hasClimateData && aq.name in pinnedStationNames,
                    searchTokens = "nrw lanuk luftqualität feinstaub no2",
                    onClick = { onSelectAirQualityStation(aq) }
                )
            )
        }

        // 8) Sensor.Community (Citizen Science)
        communityStations.forEach { sc ->
            val dist = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, sc.lat, sc.lon)
            val mv = selectedMetric.extractValue(sc.toClimateSensor())
            val sub = listOfNotNull(
                "${formatNum(dist, 1)} km",
                sc.pm25?.let { "PM2.5 ${formatNum(it, 1)}" },
                sc.pm10?.let { "PM10 ${formatNum(it, 1)}" },
                sc.humidity?.let { "${formatNum(it, 0)}%" },
                sc.sensorTypes.takeIf { it.isNotEmpty() }?.joinToString("/")
            ).joinToString(" · ")
            list.add(
                UnifiedStationEntry(
                    uniqueKey = "sc:${sc.locationId}",
                    source = StationSourceFilter.COMMUNITY,
                    name = sc.displayName,
                    distanceKm = dist,
                    temperature = sc.temperature,
                    windSpeed = null,
                    solarRadiation = null,
                    metricValue = mv,
                    subtitle = sub,
                    trailingPrimary = formatMetricTrailing(mv),
                    trailingColor = metricEntryColor(mv),
                    dotColor = metricEntryColor(mv),
                    searchTokens = "community sensor feinstaub pm10 pm25 luftdaten",
                    onClick = { onSelectCommunityStation(sc) }
                )
            )
        }

        // 9) Stadtklima Mannheim (Smart City / MACspeeDZ)
        mannheimStations.forEach { ma ->
            val dist = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, ma.lat, ma.lon)
            val sensor = ma.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude)
            val mv = selectedMetric.extractValue(sensor)
            val sub = listOfNotNull(
                "${formatNum(dist, 0)} km",
                ma.humidity?.let { "${formatNum(it, 0)}%" },
                ma.pressureHpa?.let { "${formatNum(it, 0)} hPa" },
                ma.solarRadiation?.let { "${formatNum(it, 0)} W/m²" },
                ma.sensorCode
            ).joinToString(" · ")
            list.add(
                UnifiedStationEntry(
                    uniqueKey = "ma:${ma.id}",
                    source = StationSourceFilter.MANNHEIM,
                    name = ma.displayName,
                    distanceKm = dist,
                    temperature = ma.temperature,
                    windSpeed = ma.windSpeed,
                    solarRadiation = ma.solarRadiation,
                    metricValue = mv,
                    subtitle = sub,
                    trailingPrimary = formatMetricTrailing(mv),
                    trailingColor = metricEntryColor(mv),
                    dotColor = metricEntryColor(mv),
                    searchTokens = "mannheim smart city macspeedz ${ma.districtName.lowercase(Locale.GERMANY)} ${ma.sensorCode.lowercase(Locale.GERMANY)}",
                    onClick = { onSelectMannheimStation(ma) }
                )
            )
        }

        list
    }

    val activeMetricAvg = remember(allEntries, enabledSources) {
        val pool = allEntries.filter { !it.isStale && it.source in enabledSources }
        pool.mapNotNull { it.metricValue }.takeIf { it.isNotEmpty() }?.average()
            ?: allEntries.filter { !it.isStale }.mapNotNull { it.metricValue }.takeIf { it.isNotEmpty() }?.average()
    }

    val allSourcesEnabled = remember(enabledSources, hiddenSources) {
        StationSourceFilter.entries.all { it == StationSourceFilter.ALL || it in hiddenSources || it in enabledSources }
    }

    val countsBySource = remember(allEntries) {
        StationSourceFilter.entries.associateWith { f ->
            if (f == StationSourceFilter.ALL) allEntries.size
            else allEntries.count { it.source == f }
        }
    }

    val filteredSorted = remember(allEntries, enabledSources, query, sortMode, selectedMetric) {
        val q = query.trim().lowercase(Locale.GERMANY)
        val filtered = allEntries.filter { entry ->
            val sourceMatches = entry.source in enabledSources
            val queryMatches = q.isEmpty() ||
                entry.name.lowercase(Locale.GERMANY).contains(q) ||
                entry.subtitle.lowercase(Locale.GERMANY).contains(q) ||
                entry.searchTokens.lowercase(Locale.GERMANY).contains(q)
            sourceMatches && queryMatches
        }
        when (sortMode) {
            StationListSortMode.DISTANCE -> filtered.sortedBy { it.distanceKm }
            StationListSortMode.LOWEST -> filtered.sortedBy { it.metricValue ?: Double.POSITIVE_INFINITY }
            StationListSortMode.HIGHEST -> filtered.sortedByDescending { it.metricValue ?: Double.NEGATIVE_INFINITY }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Stationen (${filteredSorted.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeMetricAvg != null) {
                    Surface(
                        shape = CircleShape,
                        color = cs.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = selectedMetric.icon,
                                contentDescription = null,
                                tint = cs.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Ø ${formatNum(activeMetricAvg, selectedMetric.minDecimals)} ${selectedMetric.unit}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSecondaryContainer
                            )
                        }
                    }
                }
                if (onClose != null) {
                    FilledTonalIconButton(
                        onClick = onClose,
                        modifier = Modifier.size(34.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = cs.surfaceContainerHighest,
                            contentColor = cs.onSurfaceVariant
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Schließen",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Source strip: tri-state "Alle" master toggle, then one toggle per source (synced with the map's station layers)
        val filterShapeSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
        val noSourceEnabled = enabledSources.isEmpty()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val masterBg by animateColorAsState(
                targetValue = if (allSourcesEnabled) cs.primaryContainer else Color.Transparent,
                label = "srcAllBg"
            )
            val masterFg by animateColorAsState(
                targetValue = if (allSourcesEnabled) cs.onPrimaryContainer else cs.primary,
                label = "srcAllFg"
            )
            Row(
                modifier = Modifier
                    .height(36.dp)
                    .clip(CircleShape)
                    .background(masterBg)
                    .border(1.5.dp, cs.primary, CircleShape)
                    .clickable { onSetAllSources(!allSourcesEnabled) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = when {
                        allSourcesEnabled -> Icons.Default.DoneAll
                        noSourceEnabled -> Icons.Default.Public
                        else -> Icons.Default.Remove
                    },
                    contentDescription = if (allSourcesEnabled) "Alle Quellen abwählen" else "Alle Quellen auswählen",
                    tint = masterFg,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Alle (${countsBySource[StationSourceFilter.ALL] ?: 0})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = masterFg,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(cs.outlineVariant)
            )
            StationSourceFilter.entries.filter { it != StationSourceFilter.ALL && it !in hiddenSources }.forEach { source ->
                val count = countsBySource[source] ?: 0
                val sel = source in enabledSources
                val radius by animateDpAsState(
                    targetValue = if (sel) 16.dp else 11.dp,
                    animationSpec = filterShapeSpring,
                    label = "srcFilterR_${source.name}"
                )
                val bg by animateColorAsState(
                    targetValue = if (sel) cs.primaryContainer else cs.surfaceContainerHighest,
                    label = "srcFilterBg_${source.name}"
                )
                val fg by animateColorAsState(
                    targetValue = if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    label = "srcFilterFg_${source.name}"
                )
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(radius))
                        .background(bg)
                        .clickable { onToggleSource(source) }
                        .padding(horizontal = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = source.icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${source.label} ($count)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Collapsible reference list of the data sources currently in use
        val activeSources = StationSourceFilter.entries
            .filter { it in enabledSources }
            .flatMap { src -> src.links.map { src to it } }
        if (activeSources.isNotEmpty()) {
            var sourcesExpanded by remember { mutableStateOf(false) }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { sourcesExpanded = !sourcesExpanded }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = cs.primary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Verwendete Quellen (${activeSources.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (sourcesExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (sourcesExpanded) "Quellen einklappen" else "Quellen ausklappen",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (sourcesExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            activeSources.forEach { (src, link) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, link.url.toUri()).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = src.icon,
                                        contentDescription = null,
                                        tint = cs.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = link.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = link.desc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Quelle öffnen",
                                        tint = cs.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        TextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Station oder Quelle suchen …") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Suche leeren")
                    }
                }
            } else null,
            singleLine = true,
            shape = CircleShape,
            colors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = cs.surfaceContainerHigh,
                unfocusedContainerColor = cs.surfaceContainerHigh
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Connected 3-option dynamic sort selector adapting labels & icons to the active global metric
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val sortModes = StationListSortMode.entries
            val sortShapeSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
            sortModes.forEachIndexed { idx, mode ->
                val selected = sortMode == mode
                val sortLabel = mode.labelFor(selectedMetric)
                val sortIcon = mode.iconFor(selectedMetric)
                val startR by animateDpAsState(
                    targetValue = if (selected || idx == 0) 16.dp else 6.dp,
                    animationSpec = sortShapeSpring,
                    label = "sortStartR"
                )
                val endR by animateDpAsState(
                    targetValue = if (selected || idx == sortModes.lastIndex) 16.dp else 6.dp,
                    animationSpec = sortShapeSpring,
                    label = "sortEndR"
                )
                val bg by animateColorAsState(
                    targetValue = if (selected) cs.primaryContainer else cs.surfaceContainerHighest,
                    label = "sortBg"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    label = "sortFg"
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(topStart = startR, bottomStart = startR, topEnd = endR, bottomEnd = endR))
                        .background(bg)
                        .clickable {
                            if (sortMode == mode) {
                                scope.launch { listState.animateScrollToItem(0) }
                            } else {
                                sortMode = mode
                            }
                        }
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = sortIcon,
                        contentDescription = sortLabel,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = sortLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        if (filteredSorted.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        enabledSources.isEmpty() -> "Keine Quelle ausgewählt.\nWähle oben mindestens eine Quelle."
                        query.isNotBlank() -> "Keine passenden Stationen gefunden."
                        else -> "Daten werden geladen …"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = cs.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                itemsIndexed(filteredSorted, key = { _, e -> e.uniqueKey }) { index, entry ->
                    SegmentedListItem(
                        onClick = entry.onClick,
                        onLongClick = { onIgnoreStation(entry.name) },
                        shapes = ListItemDefaults.segmentedShapes(index, filteredSorted.size),
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = cs.surfaceContainerLow
                        ),
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(entry.dotColor)
                            )
                        },
                        supportingContent = {
                            Text(
                                text = entry.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingContent = {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (entry.trailingPrimary.isNotEmpty()) {
                                    // Trend arrow gets its own fixed-width slot so values line up across rows
                                    val raw = entry.trailingPrimary
                                    val arrow = raw.lastOrNull()?.takeIf { it == '↗' || it == '↘' || it == '→' }
                                    val valueText = if (arrow != null) raw.dropLast(1).trimEnd() else raw
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = valueText,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = entry.trailingColor
                                        )
                                        if (selectedMetric == MapMetric.TEMPERATURE) {
                                            Box(modifier = Modifier.width(22.dp), contentAlignment = Alignment.CenterEnd) {
                                                if (arrow != null) {
                                                    Text(
                                                        text = arrow.toString(),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = entry.trailingColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                entry.trailingBadge?.let { (txt, col) ->
                                    Surface(
                                        shape = CircleShape,
                                        color = col.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = txt,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = col,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        },
                        content = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = entry.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                when (entry.source) {
                                    StationSourceFilter.RWTH -> SubtleRwthPill()
                                    StationSourceFilter.DWD -> SubtleDwdPill()
                                    StationSourceFilter.EDKA -> SubtleEdkaPill()
                                    StationSourceFilter.NRW -> SubtleNrwPill()
                                    StationSourceFilter.COMMUNITY -> SubtleCommunityPill()
                                    StationSourceFilter.MANNHEIM -> SubtleMannheimPill()
                                    else -> Unit
                                }
                                if (entry.isPinned) {
                                    Icon(
                                        imageVector = Icons.Filled.PushPin,
                                        contentDescription = "Gepinnt",
                                        tint = cs.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                if (entry.isStale) {
                                    Text(
                                        text = "veraltet",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.error
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
