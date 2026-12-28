package de.paulrennecke.klimaaachen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storm
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.osmdroid.util.GeoPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

internal data class LocalOverviewSnapshot(
    val selectedStations: List<Sensor>,
    val isAverage: Boolean,
    val temperature: Double?,
    val humidity: Double?,
    val pressure: Double?,
    val windSpeed: Double?,
    val gust: Double?,
    val solarRadiation: Double?,
    val feelsLike: Double?,
    val dewPoint: Double?,
    val trend: Int?
) {
    fun valueFor(metric: MapMetric): Double? = when (metric) {
        MapMetric.TEMPERATURE -> temperature
        MapMetric.WIND -> windSpeed
        MapMetric.GUST -> gust
        MapMetric.HUMIDITY -> humidity
        MapMetric.SOLAR -> solarRadiation
        MapMetric.PRESSURE -> pressure
        else -> null
    }
}

internal fun computeLocalOverviewSnapshot(
    stations: List<Sensor>,
    referenceLocation: GeoPoint,
    stationCount: Int,
    trends: Map<String, Int>,
    nowMs: Long = System.currentTimeMillis()
): LocalOverviewSnapshot? {
    if (stations.isEmpty()) return null
    val fresh = stations.filter { !it.isStale(nowMs) }.ifEmpty { stations }
    val selected = fresh
        .map { s ->
            s.copy(
                distanceKm = KlimaApi.distanceKm(
                    referenceLocation.latitude,
                    referenceLocation.longitude,
                    s.lat,
                    s.lon
                )
            )
        }
        .sortedBy { it.distanceKm }
        .take(stationCount.coerceIn(1, 5))
    if (selected.isEmpty()) return null

    fun avgOf(selector: (Sensor) -> Double?): Double? =
        selected.mapNotNull(selector).takeIf { it.isNotEmpty() }?.average()

    val temp = avgOf { it.temperature }
    val hum = avgOf { it.humidity }
    val pres = avgOf { it.pressure }
    val wind = avgOf { it.windSpeed }
    val gust = avgOf { it.gust ?: it.windGust3s }
    val solar = avgOf { it.solarRadiation }

    val trendValues = selected.mapNotNull { trends[it.name] }
    val aggTrend = if (trendValues.isEmpty()) {
        null
    } else if (selected.size == 1) {
        trendValues.first()
    } else {
        val meanT = trendValues.average()
        when {
            meanT >= 0.35 -> 1
            meanT <= -0.35 -> -1
            else -> 0
        }
    }

    return LocalOverviewSnapshot(
        selectedStations = selected,
        isAverage = selected.size > 1,
        temperature = temp,
        humidity = hum,
        pressure = pres,
        windSpeed = wind,
        gust = gust,
        solarRadiation = solar,
        feelsLike = calculateFeelsLikeC(temp, hum, wind),
        dewPoint = calculateDewPointC(temp, hum),
        trend = aggTrend
    )
}

/**
 * Flush 56dp Material 3 Expressive bottom cockpit pill placed between the bottom-left
 * Station List FAB and bottom-right GPS FAB. Uses zero extra vertical map space while
 * surfacing the user's immediate local value for the currently selected metric, air quality, and 1-tap refresh.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MapBottomLiveCockpit(
    stations: List<Sensor>,
    extraStationsForMetric: List<Sensor> = emptyList(),
    selectedMetric: MapMetric = MapMetric.TEMPERATURE,
    useRelativeScale: Boolean = false,
    metricStats: MapMetricStats? = null,
    stationCount: Int,
    trends: Map<String, Int>,
    hasGps: Boolean,
    airQualityStations: List<LanuvAirQualityStation>,
    dwdAlerts: List<DwdAlert> = emptyList(),
    referenceLocation: GeoPoint,
    lastRefreshMs: Long,
    isRefreshing: Boolean,
    containerColor: Color,
    contentColor: Color,
    onOpenOverview: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val timeStr = remember(lastRefreshMs) {
        if (lastRefreshMs > 0L) SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date(lastRefreshMs))
        else null
    }

    val snapshot = remember(stations, referenceLocation, stationCount, trends) {
        computeLocalOverviewSnapshot(
            stations = stations,
            referenceLocation = referenceLocation,
            stationCount = stationCount,
            trends = trends
        )
    }

    val nearestOnlineAq = remember(airQualityStations, referenceLocation) {
        airQualityStations
            .filter { !it.isPassiveSampler && it.lqi != null }
            .minByOrNull { KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, it.lat, it.lon) }
    }

    val snapshotMetricValue = snapshot?.valueFor(selectedMetric)
    val fallbackMetricValue = remember(snapshotMetricValue, extraStationsForMetric, referenceLocation, selectedMetric) {
        if (snapshotMetricValue != null) {
            null
        } else {
            extraStationsForMetric
                .mapNotNull { s ->
                    val v = selectedMetric.extractValue(s) ?: return@mapNotNull null
                    val d = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, s.lat, s.lon)
                    d to v
                }
                .minByOrNull { it.first }
                ?.second
        }
    }
    val displayValue = snapshotMetricValue ?: fallbackMetricValue
    val isAvgValue = snapshotMetricValue != null && snapshot.isAverage

    val dotColor = remember(selectedMetric, displayValue, useRelativeScale, metricStats) {
        if (displayValue == null) {
            composeTempColor(null)
        } else if (!useRelativeScale && selectedMetric == MapMetric.TEMPERATURE) {
            composeTempColor(displayValue)
        } else {
            val argb = if (useRelativeScale) {
                relativeColorForMetric(selectedMetric, displayValue, metricStats)
            } else {
                fixedColorForMetric(selectedMetric, displayValue)
            }
            Color(argb)
        }
    }

    val arrow = if (selectedMetric == MapMetric.TEMPERATURE && snapshot?.trend != null) {
        " ${trendArrow(snapshot.trend)}"
    } else ""

    val primaryText = if (displayValue != null) {
        val prefix = if (isAvgValue) "Bei dir Ø " else "Bei dir "
        val formatted = when (selectedMetric) {
            MapMetric.TEMPERATURE -> "${formatNum(displayValue, 1)}°$arrow"
            MapMetric.WIND, MapMetric.GUST -> "${formatNum(displayValue, 1)} m/s"
            MapMetric.HUMIDITY -> "${formatNum(displayValue, 0)}%"
            MapMetric.SOLAR -> "${formatNum(displayValue, 0)} W/m²"
            MapMetric.PM10, MapMetric.PM25, MapMetric.NO2 -> "${formatNum(displayValue, 0)} µg"
            MapMetric.RAIN -> "${formatNum(displayValue, 1)} mm"
            MapMetric.PRESSURE -> "${formatNum(displayValue, 0)} hPa"
        }
        "$prefix$formatted"
    } else {
        "Mein Aachen"
    }

    val subParts = buildList {
        if (nearestOnlineAq != null) {
            add("Luft ${lqiDisplayLabel(nearestOnlineAq.lqi, nearestOnlineAq.lqiText)}")
        } else if (snapshot != null) {
            if (snapshot.isAverage) add("${snapshot.selectedStations.size} Stationen")
            else snapshot.selectedStations.firstOrNull()?.let { add(it.name) }
        }
        if (isRefreshing) {
            add("lädt …")
        } else if (timeStr != null) {
            add(timeStr)
        }
    }
    val secondaryText = subParts.joinToString(" · ").ifEmpty { "Tippen für Überblick" }

    Surface(
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(18.dp),
        color = containerColor.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenOverview),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = primaryText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Überblick öffnen",
                            tint = cs.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = buildString {
                            append(if (hasGps) "GPS" else "Pin")
                            if (secondaryText.isNotEmpty()) {
                                append(" · ")
                                append(secondaryText)
                            }
                        },
                        fontSize = 10.5.sp,
                        lineHeight = 12.sp,
                        color = contentColor.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val topAlert = dwdAlerts.firstOrNull()
                if (topAlert != null) {
                    val alertColor = DwdAlertsApi.severityColor(topAlert.severity)
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Amtliche Wetterwarnung aktiv",
                        tint = alertColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                onClick = onRefresh,
                shape = RoundedCornerShape(12.dp),
                color = cs.surfaceContainerHighest.copy(alpha = 0.85f),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isRefreshing) {
                        LoadingIndicator(
                            modifier = Modifier.size(17.dp),
                            color = cs.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Daten aktualisieren",
                            tint = contentColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class OverviewMiniChip(
    val label: String,
    val value: String,
    val icon: ImageVector,
    val targetMetric: MapMetric?
)

private data class PinnedOverviewEntry(
    val sensor: Sensor,
    val aqStation: LanuvAirQualityStation? = null,
    val rwthStation: RwthPhysikStation? = null,
    val klimageoStation: RwthKlimageoStation? = null,
    val dwdStation: DwdOrsbachStation? = null,
    val edkaStation: EdkaStation? = null,
    val trend: Int? = null
)

private data class OverviewMetricEntry(
    val sensor: Sensor,
    val onClick: () -> Unit
)

/**
 * "Mein Aachen – Live-Überblick" dashboard bottom sheet synthesizing local microclimate
 * across all global MapMetric options (synchronized with the map header), plus DWD weather alerts,
 * Pollen/UV index, LANUK NRW air quality & rainfall, city-wide extremes, pinned favorites,
 * and all 7 Aachen districts ranked by the active metric.
 */
@Composable
internal fun OverviewDashboardSheet(
    stations: List<Sensor>,
    districts: List<AachenDistrict>,
    airQualityStations: List<LanuvAirQualityStation>,
    rwthPhysikStation: RwthPhysikStation? = null,
    rwthKlimageoStations: List<RwthKlimageoStation> = emptyList(),
    dwdOrsbachStation: DwdOrsbachStation? = null,
    edkaStation: EdkaStation? = null,
    communityStations: List<CommunitySensorStation> = emptyList(),
    mannheimStations: List<MannheimClimateStation> = emptyList(),
    totalStationCount: Int = stations.size,
    dwdAlerts: List<DwdAlert> = emptyList(),
    dwdHealth: DwdHealthSummary? = null,
    referenceLocation: GeoPoint,
    hasGps: Boolean,
    canUseGps: Boolean = false,
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onSetUseGps: (Boolean) -> Unit = {},
    selectedMetric: MapMetric,
    onSelectMetric: (MapMetric) -> Unit,
    showInlineMetricSelector: Boolean = false,
    onClose: (() -> Unit)? = null,
    stationCount: Int,
    onStationCountChange: (Int) -> Unit,
    trends: Map<String, Int>,
    lastRefreshMs: Long,
    onSelectStation: (Sensor) -> Unit,
    onSelectAirQualityStation: (LanuvAirQualityStation) -> Unit,
    onSelectRwthPhysikStation: (RwthPhysikStation) -> Unit = {},
    onSelectRwthKlimageoStation: (RwthKlimageoStation) -> Unit = {},
    onSelectDwdOrsbachStation: (DwdOrsbachStation) -> Unit = {},
    onSelectEdkaStation: (EdkaStation) -> Unit = {},
    onSelectCommunityStation: (CommunitySensorStation) -> Unit = {},
    onSelectMannheimStation: (MannheimClimateStation) -> Unit = {},
    onOpenCityComparison: () -> Unit = {},
    onOpenDwdAlerts: () -> Unit = {},
    onDismissDwdAlert: (DwdAlert) -> Unit = {},
    onSelectDistrictOnMap: (AachenDistrict) -> Unit,
    onOpenFullStationList: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val cs = MaterialTheme.colorScheme
    val nowMs = remember { System.currentTimeMillis() }

    val freshStations = remember(stations, nowMs) {
        stations.filter { !it.isStale(nowMs) }.ifEmpty { stations }
    }
    val localSnapshot = remember(freshStations, referenceLocation, stationCount, trends, nowMs) {
        computeLocalOverviewSnapshot(
            stations = freshStations,
            referenceLocation = referenceLocation,
            stationCount = stationCount,
            trends = trends,
            nowMs = nowMs
        )
    }
    val primaryNearest = localSnapshot?.selectedStations?.firstOrNull()
    val nearestDistrict = remember(primaryNearest) {
        primaryNearest?.let { AachenDistricts.findDistrict(context, it.lat, it.lon)?.shortName }
    }
    // Combined live station pool (used when the active metric is measured by external sources like PM10/PM2.5/NO2/Rain)
    val allMetricEntries = remember(
        freshStations,
        airQualityStations,
        rwthPhysikStation,
        rwthKlimageoStations,
        dwdOrsbachStation,
        edkaStation,
        communityStations,
        referenceLocation
    ) {
        buildList {
            freshStations.forEach { s ->
                val withDist = s.copy(
                    distanceKm = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, s.lat, s.lon)
                )
                add(OverviewMetricEntry(withDist) { onSelectStation(s) })
            }
            airQualityStations.filter { !it.isPassiveSampler }.forEach { aq ->
                val s = aq.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude)
                add(OverviewMetricEntry(s) { onSelectAirQualityStation(aq) })
            }
            rwthPhysikStation?.let { rwth ->
                val s = rwth.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude)
                add(OverviewMetricEntry(s) { onSelectRwthPhysikStation(rwth) })
            }
            rwthKlimageoStations.filter { it.hasAnyReading }.forEach { kg ->
                val s = kg.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude)
                add(OverviewMetricEntry(s) { onSelectRwthKlimageoStation(kg) })
            }
            dwdOrsbachStation?.let { dwd ->
                val s = dwd.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude)
                add(OverviewMetricEntry(s) { onSelectDwdOrsbachStation(dwd) })
            }
            edkaStation?.let { edka ->
                val s = edka.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude)
                add(OverviewMetricEntry(s) { onSelectEdkaStation(edka) })
            }
            communityStations.forEach { sc ->
                val s = sc.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude)
                add(OverviewMetricEntry(s) { onSelectCommunityStation(sc) })
            }
        }
    }
    val activeMetricPool = remember(freshStations, allMetricEntries, selectedMetric) {
        val cityWithMetric = freshStations.filter { selectedMetric.extractValue(it) != null }
        if (cityWithMetric.isNotEmpty()) {
            cityWithMetric.map { s -> OverviewMetricEntry(s) { onSelectStation(s) } }
        } else {
            allMetricEntries.filter { selectedMetric.extractValue(it.sensor) != null }
        }
    }
    val nearestExternalForMetric = remember(allMetricEntries, selectedMetric) {
        allMetricEntries
            .filter { selectedMetric.extractValue(it.sensor) != null }
            .minByOrNull { it.sensor.distanceKm }
    }
    val cityAvgForMetric = remember(activeMetricPool, selectedMetric) {
        activeMetricPool.mapNotNull { selectedMetric.extractValue(it.sensor) }.takeIf { it.isNotEmpty() }?.average()
    }
    val minEntry = remember(activeMetricPool, selectedMetric) {
        activeMetricPool.minByOrNull { selectedMetric.extractValue(it.sensor)!! }
    }
    val maxEntry = remember(activeMetricPool, selectedMetric) {
        activeMetricPool.maxByOrNull { selectedMetric.extractValue(it.sensor)!! }
    }
    val pinnedNames = remember(stations, airQualityStations, rwthPhysikStation, rwthKlimageoStations, dwdOrsbachStation, edkaStation) {
        KlimaStore.pinnedStations(context)
    }
    val pinnedEntries = remember(stations, airQualityStations, rwthPhysikStation, rwthKlimageoStations, dwdOrsbachStation, edkaStation, referenceLocation, pinnedNames) {
        val cityItems = stations
            .filter { it.isPinned || it.name in pinnedNames }
            .map { s ->
                val withDist = s.copy(
                    distanceKm = KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, s.lat, s.lon),
                    isPinned = true
                )
                PinnedOverviewEntry(sensor = withDist, trend = trends[s.name])
            }
        val usedNames = cityItems.mapTo(mutableSetOf()) { it.sensor.name }
        val nrwItems = airQualityStations
            .filter { it.hasClimateData && it.name in pinnedNames && it.name !in usedNames }
            .map { aq ->
                usedNames.add(aq.name)
                val sensor = aq.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude, isPinned = true)
                PinnedOverviewEntry(sensor = sensor, aqStation = aq, trend = aq.temperatureTrend())
            }
        val rwthItem = rwthPhysikStation
            ?.takeIf { it.name in pinnedNames && it.name !in usedNames }
            ?.let { rwth ->
                usedNames.add(rwth.name)
                val sensor = rwth.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude, isPinned = true)
                PinnedOverviewEntry(sensor = sensor, rwthStation = rwth)
            }
        val klimageoItems = rwthKlimageoStations
            .filter { it.name in pinnedNames && it.name !in usedNames }
            .map { kg ->
                usedNames.add(kg.name)
                val sensor = kg.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude, isPinned = true)
                PinnedOverviewEntry(sensor = sensor, klimageoStation = kg)
            }
        val dwdItem = dwdOrsbachStation
            ?.takeIf { it.name in pinnedNames && it.name !in usedNames }
            ?.let { dwd ->
                usedNames.add(dwd.name)
                val sensor = dwd.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude, isPinned = true)
                PinnedOverviewEntry(sensor = sensor, dwdStation = dwd)
            }
        val edkaItem = edkaStation
            ?.takeIf { it.name in pinnedNames && it.name !in usedNames }
            ?.let { edka ->
                usedNames.add(edka.name)
                val sensor = edka.toClimateSensor(referenceLocation.latitude, referenceLocation.longitude, isPinned = true)
                PinnedOverviewEntry(sensor = sensor, edkaStation = edka)
            }
        (cityItems + nrwItems + klimageoItems + listOfNotNull(rwthItem, dwdItem, edkaItem)).sortedBy { it.sensor.distanceKm }
    }
    val districtSummaries = remember(districts, stations, selectedMetric) {
        computeDistrictSummaries(districts, stations, selectedMetric)
            .filter { it.stationCount > 0 && it.activeMetricAvg != null }
            .sortedByDescending { it.activeMetricAvg ?: Double.NEGATIVE_INFINITY }
    }
    val nearestOnlineAq = remember(airQualityStations, referenceLocation) {
        airQualityStations
            .filter { !it.isPassiveSampler }
            .minByOrNull { KlimaApi.distanceKm(referenceLocation.latitude, referenceLocation.longitude, it.lat, it.lon) }
    }
    val rainStation = remember(airQualityStations) {
        airQualityStations.firstOrNull { !it.isPassiveSampler && (LanuvMetricType.RAIN in it.latestReadings || it.rain24hSum != null) }
    }
    val standTime = remember(lastRefreshMs) {
        if (lastRefreshMs > 0L) SimpleDateFormat("HH:mm 'Uhr'", Locale.GERMANY).format(Date(lastRefreshMs))
        else null
    }

    fun metricComposeColor(metric: MapMetric, value: Double?): Color =
        if (metric == MapMetric.TEMPERATURE) composeTempColor(value)
        else Color(fixedColorForMetric(metric, value))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header: same structure as the station list (title left, count chip + 34 dp close button right)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mein Aachen",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenFullStationList,
                        shape = CircleShape,
                        color = cs.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sensors,
                                contentDescription = null,
                                tint = cs.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Stationen ($totalStationCount)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSecondaryContainer,
                                maxLines = 1
                            )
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Same location pill as in the widget footer (tap toggles GPS <-> manual pin)
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(CircleShape)
                        .background(cs.secondaryContainer)
                        .then(
                            if (canUseGps) Modifier.clickable { onSetUseGps(!hasGps) } else Modifier
                        )
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(id = if (hasGps) R.drawable.ic_gps else R.drawable.ic_manual_pin),
                        contentDescription = if (hasGps) "GPS-Standort" else "Manueller Pin",
                        tint = cs.onSecondaryContainer,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (hasGps) "GPS" else "Manuell",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSecondaryContainer,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.weight(1f))
                // Right-aligned timestamp that doubles as the refresh button
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHighest)
                        .clickable(enabled = !isRefreshing, onClick = onRefresh)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Aktualisieren",
                            tint = cs.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = if (standTime != null) "Stand $standTime" else "Aktualisieren",
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.onSurfaceVariant,
                        maxLines = 1
                    )
                }            }
        }

        // Synchronized scrollable metric selector (hidden when embedded seamlessly below the global map header)
        if (showInlineMetricSelector) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val metrics = MapMetric.entries
                val shapeSpring = remember { spring<Dp>(dampingRatio = 0.74f, stiffness = 520f) }
                metrics.forEachIndexed { idx, metric ->
                    val sel = selectedMetric == metric
                    val startR by animateDpAsState(
                        targetValue = if (sel || idx == 0) 16.dp else 6.dp,
                        animationSpec = shapeSpring,
                        label = "ovMetricStartR"
                    )
                    val endR by animateDpAsState(
                        targetValue = if (sel || idx == metrics.lastIndex) 16.dp else 6.dp,
                        animationSpec = shapeSpring,
                        label = "ovMetricEndR"
                    )
                    val bg by animateColorAsState(
                        targetValue = if (sel) cs.primaryContainer else cs.surfaceContainerHighest,
                        label = "ovMetricBg"
                    )
                    val fg by animateColorAsState(
                        targetValue = if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant,
                        label = "ovMetricFg"
                    )
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(topStart = startR, bottomStart = startR, topEnd = endR, bottomEnd = endR))
                            .background(bg)
                            .clickable { onSelectMetric(metric) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = metric.icon,
                            contentDescription = metric.label,
                            tint = fg,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.height(1.dp))
                        Text(
                            text = metric.shortLabel,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 0) OFFICIAL DWD WEATHER ALERTS (listed inside "Mein Aachen" instead of over the map)
        if (dwdAlerts.isNotEmpty()) {
            DwdAlertsOverviewCard(
                alerts = dwdAlerts,
                onOpenDetails = onOpenDwdAlerts,
                onDismissAlert = onDismissDwdAlert
            )
        }

        // 1) HERO CARD: "Direkt bei dir" (Local Microclimate – 1 nearest station or Ø average of 2..5, plus live fallback for PM10/PM2.5/NO2/Rain)
        if (localSnapshot != null && primaryNearest != null) {
            val selectedList = localSnapshot.selectedStations
            val localVal = localSnapshot.valueFor(selectedMetric)
            val usingExternalFallback = localVal == null && nearestExternalForMetric != null
            val isAvg = !usingExternalFallback && localSnapshot.isAverage
            val heroVal = localVal ?: nearestExternalForMetric?.let { selectedMetric.extractValue(it.sensor) }
            val heroColor = metricComposeColor(selectedMetric, heroVal)
            val heroTitleStation = if (usingExternalFallback) nearestExternalForMetric!!.sensor.name else primaryNearest.name
            val heroClick: (() -> Unit)? = when {
                usingExternalFallback -> nearestExternalForMetric?.onClick
                !isAvg -> ({ onSelectStation(primaryNearest) })
                else -> null
            }
            val trend = if (selectedMetric == MapMetric.TEMPERATURE) localSnapshot.trend else null
            val trendText = when {
                trend == null -> null
                trend > 0 -> "↗ steigend"
                trend < 0 -> "↘ fallend"
                else -> "→ stabil"
            }
            val delta = if (heroVal != null && cityAvgForMetric != null && activeMetricPool.size > 1) {
                heroVal - cityAvgForMetric
            } else null

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.28f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (heroClick != null) {
                                        Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(onClick = heroClick)
                                    } else Modifier
                                ),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = selectedMetric.icon,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isAvg) {
                                        "Bei dir · Ø ${selectedList.size} Stationen"
                                    } else {
                                        "Bei dir · $heroTitleStation"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = cs.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (heroClick != null) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Stationsdetails öffnen",
                                        tint = cs.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            val minDist = selectedList.first().distanceKm
                            val maxDist = selectedList.last().distanceKm
                            Text(
                                text = buildString {
                                    if (usingExternalFallback) {
                                        append("Nächste ${selectedMetric.shortLabel}-Messstelle · ${formatNum(nearestExternalForMetric!!.sensor.distanceKm, 1)} km")
                                    } else {
                                        if (!nearestDistrict.isNullOrBlank()) append("$nearestDistrict · ")
                                        if (isAvg) {
                                            append("Mittelwert (${formatNum(minDist, 1)}–${formatNum(maxDist, 1)} km)")
                                        } else {
                                            append("${formatNum(primaryNearest.distanceKm, 1)} km entfernt")
                                        }
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        // 1–5 nearest stations selector (1 = single nearest, 2..5 = Ø average)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            (1..5).forEach { count ->
                                val sel = stationCount == count
                                val startR = if (sel || count == 1) 10.dp else 4.dp
                                val endR = if (sel || count == 5) 10.dp else 4.dp
                                Box(
                                    modifier = Modifier
                                        .size(width = 25.dp, height = 27.dp)
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = startR,
                                                bottomStart = startR,
                                                topEnd = endR,
                                                bottomEnd = endR
                                            )
                                        )
                                        .background(if (sel) cs.primaryContainer else cs.surfaceContainerHighest)
                                        .clickable { if (!sel) onStationCountChange(count) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = count.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (sel) cs.onPrimaryContainer else cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Big Hero Value + Contextual Right-Side Info
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (heroClick != null) {
                                    Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = heroClick)
                                } else Modifier
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${if (isAvg) "Ø " else ""}${formatNum(heroVal, selectedMetric.minDecimals)} ${selectedMetric.unit}",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = heroColor
                            )
                            if (trendText != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = cs.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = trendText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            when (selectedMetric) {
                                MapMetric.TEMPERATURE -> {
                                    localSnapshot.feelsLike?.let {
                                        Text(
                                            text = "Gefühlt ${formatNum(it, 1)} °C",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                    }
                                    localSnapshot.dewPoint?.let {
                                        Text(
                                            text = "Taupunkt ${formatNum(it, 1)} °C",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                MapMetric.WIND -> {
                                    heroVal?.let { v ->
                                        Text(
                                            text = "${formatNum(v * 3.6, 1)} km/h",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                        val desc = if (!isAvg && primaryNearest.windSpeedDesc.isNotBlank()) {
                                            primaryNearest.windSpeedDesc
                                        } else {
                                            LanuvApi.beaufortDescriptionDe(v)
                                        }
                                        if (desc.isNotBlank()) {
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                MapMetric.GUST -> {
                                    heroVal?.let { v ->
                                        Text(
                                            text = "${formatNum(v * 3.6, 1)} km/h",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                        val desc = if (!isAvg && primaryNearest.gustDesc.isNotBlank()) {
                                            primaryNearest.gustDesc
                                        } else {
                                            LanuvApi.beaufortDescriptionDe(v)
                                        }
                                        if (desc.isNotBlank()) {
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                MapMetric.HUMIDITY -> {
                                    localSnapshot.dewPoint?.let {
                                        Text(
                                            text = "Taupunkt ${formatNum(it, 1)} °C",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                    }
                                    localSnapshot.pressure?.let {
                                        Text(
                                            text = "Druck ${formatNum(it, 0)} hPa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                MapMetric.SOLAR -> {
                                    localSnapshot.temperature?.let {
                                        Text(
                                            text = "Temp ${formatNum(it, 1)} °C",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                    }
                                    localSnapshot.pressure?.let {
                                        Text(
                                            text = "Druck ${formatNum(it, 0)} hPa",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                MapMetric.PRESSURE -> {
                                    localSnapshot.temperature?.let {
                                        Text(
                                            text = "Temp ${formatNum(it, 1)} °C",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                    }
                                    localSnapshot.humidity?.let {
                                        Text(
                                            text = "Feuchte ${formatNum(it, 0)} %",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                MapMetric.PM10, MapMetric.PM25, MapMetric.NO2, MapMetric.RAIN -> {
                                    localSnapshot.temperature?.let {
                                        Text(
                                            text = "Bei dir ${formatNum(it, 1)} °C",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = cs.onSurface
                                        )
                                    }
                                    Text(
                                        text = "${activeMetricPool.size} Messstellen",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Dynamic City-Average Delta Pill for the selected metric
                    if (delta != null && cityAvgForMetric != null) {
                        val eps = when (selectedMetric) {
                            MapMetric.TEMPERATURE -> 0.15
                            MapMetric.WIND, MapMetric.GUST -> 0.15
                            MapMetric.HUMIDITY -> 1.0
                            MapMetric.SOLAR -> 5.0
                            else -> 0.5
                        }
                        val sign = if (delta >= 0) "+" else ""
                        val word = when (selectedMetric) {
                            MapMetric.TEMPERATURE -> if (delta > eps) "wärmer als Stadtschnitt" else if (delta < -eps) "kühler als Stadtschnitt" else ""
                            MapMetric.WIND -> if (delta > eps) "windiger als Stadtschnitt" else if (delta < -eps) "ruhiger als Stadtschnitt" else ""
                            MapMetric.GUST -> if (delta > eps) "böiger als Stadtschnitt" else if (delta < -eps) "ruhiger als Stadtschnitt" else ""
                            MapMetric.HUMIDITY -> if (delta > eps) "feuchter als Stadtschnitt" else if (delta < -eps) "trockener als Stadtschnitt" else ""
                            MapMetric.SOLAR -> if (delta > eps) "sonniger als Stadtschnitt" else if (delta < -eps) "schattiger als Stadtschnitt" else ""
                            else -> if (delta > eps) "über Stadtschnitt" else if (delta < -eps) "unter Stadtschnitt" else ""
                        }
                        val accentHigh = if (selectedMetric.invertRelativeGradient) Color(0xFF1E88E5) else Color(0xFFE53935)
                        val accentLow = if (selectedMetric.invertRelativeGradient) Color(0xFFFB8C00) else Color(0xFF1E88E5)
                        val pillBg = when {
                            delta > eps * 2 -> accentHigh.copy(alpha = 0.14f)
                            delta < -eps * 2 -> accentLow.copy(alpha = 0.14f)
                            else -> cs.surfaceContainerHigh
                        }
                        val pillFg = when {
                            delta > eps * 2 -> accentHigh
                            delta < -eps * 2 -> accentLow
                            else -> cs.onSurfaceVariant
                        }
                        Surface(shape = RoundedCornerShape(10.dp), color = pillBg) {
                            Text(
                                text = if (abs(delta) <= eps) {
                                    "Genau im Aachener Stadtschnitt (Ø ${formatNum(cityAvgForMetric, selectedMetric.minDecimals)} ${selectedMetric.unit})"
                                } else {
                                    "$sign${formatNum(delta, selectedMetric.minDecimals)} ${selectedMetric.unit} $word (Ø ${formatNum(cityAvgForMetric, selectedMetric.minDecimals)} ${selectedMetric.unit})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = pillFg,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Compact 4-metric chips row WITH matching icons (tapping switches active metric!)
                    val otherChips = buildList {
                        if (selectedMetric != MapMetric.TEMPERATURE) {
                            localSnapshot.temperature?.let {
                                add(OverviewMiniChip("Temp", "${formatNum(it, 1)} °C", Icons.Default.Thermostat, MapMetric.TEMPERATURE))
                            }
                        }
                        if (selectedMetric != MapMetric.HUMIDITY) {
                            localSnapshot.humidity?.let {
                                add(OverviewMiniChip("Feuchte", "${formatNum(it, 0)} %", Icons.Default.WaterDrop, MapMetric.HUMIDITY))
                            }
                        }
                        if (selectedMetric != MapMetric.WIND) {
                            localSnapshot.windSpeed?.let {
                                add(OverviewMiniChip("Wind", "${formatNum(it, 1)} m/s", Icons.Default.Air, MapMetric.WIND))
                            }
                        }
                        if (selectedMetric != MapMetric.GUST) {
                            localSnapshot.gust?.let {
                                add(OverviewMiniChip("Böen", "${formatNum(it, 1)} m/s", Icons.Default.Storm, MapMetric.GUST))
                            }
                        }
                        if (selectedMetric != MapMetric.SOLAR && size < 4) {
                            if ((localSnapshot.solarRadiation ?: 0.0) >= 10.0) {
                                add(OverviewMiniChip("Sonne", "${formatNum(localSnapshot.solarRadiation, 0)} W/m²", Icons.Default.WbSunny, MapMetric.SOLAR))
                            } else if (selectedMetric != MapMetric.PRESSURE) {
                                localSnapshot.pressure?.let {
                                    add(OverviewMiniChip("Druck", "${formatNum(it, 0)} hPa", Icons.Default.Speed, MapMetric.PRESSURE))
                                }
                            }
                        }
                    }.take(4)

                    if (otherChips.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            otherChips.forEach { chip ->
                                Surface(
                                    onClick = { chip.targetMetric?.let { onSelectMetric(it) } },
                                    enabled = chip.targetMetric != null,
                                    shape = RoundedCornerShape(12.dp),
                                    color = cs.surfaceContainerHigh,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = chip.icon,
                                                contentDescription = null,
                                                tint = cs.primary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = chip.label,
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                color = cs.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = chip.value,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = cs.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // When averaging 2..5 stations, show clickable chips for each contributing station
                    if (isAvg) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            selectedList.forEach { s ->
                                val sv = selectedMetric.extractValue(s)
                                Surface(
                                    onClick = { onSelectStation(s) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = cs.surfaceContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(metricComposeColor(selectedMetric, sv))
                                        )
                                        val valLabel = sv?.let {
                                            "${formatNum(it, selectedMetric.minDecimals)}${selectedMetric.markerSuffix}"
                                        } ?: "–"
                                        Text(
                                            text = "${s.name} · $valLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = cs.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1b) STÄDTEVERGLEICH AACHEN ↔ MANNHEIM (nur sichtbar wenn Mannheim-Quelle aktiv & geladen)
        if (mannheimStations.isNotEmpty() && freshStations.isNotEmpty()) {
            OverviewCityComparisonCard(
                aachenStations = freshStations,
                mannheimStations = mannheimStations,
                localSnapshot = localSnapshot,
                onOpenComparison = onOpenCityComparison,
                onSelectMannheimStation = onSelectMannheimStation
            )
        }

        // 2) CITY-WIDE METRIC SPREAD ACROSS AACHEN (adapts dynamically to active metric & uses matching icons)
        val minStation = minEntry?.sensor
        val maxStation = maxEntry?.sensor
        val minVal = minStation?.let { selectedMetric.extractValue(it) }
        val maxVal = maxStation?.let { selectedMetric.extractValue(it) }
        if (minEntry != null && maxEntry != null && minStation != null && maxStation != null && minVal != null && maxVal != null && minStation.name != maxStation.name) {
            val spread = maxVal - minVal
            val lowLabel = when (selectedMetric) {
                MapMetric.TEMPERATURE -> "Kühlste"
                MapMetric.WIND -> "Ruhigste"
                MapMetric.GUST -> "Schwächste"
                MapMetric.HUMIDITY -> "Trockenste"
                MapMetric.SOLAR -> "Schattigste"
                else -> "Niedrigste"
            }
            val highLabel = when (selectedMetric) {
                MapMetric.TEMPERATURE -> "Wärmste"
                MapMetric.WIND -> "Windigste"
                MapMetric.GUST -> "Stärkste Böe"
                MapMetric.HUMIDITY -> "Feuchteste"
                MapMetric.SOLAR -> "Sonnigste"
                else -> "Höchste"
            }
            val lowIcon = if (selectedMetric == MapMetric.TEMPERATURE) Icons.Default.AcUnit else selectedMetric.icon
            val highIcon = if (selectedMetric == MapMetric.TEMPERATURE) Icons.Default.Whatshot else selectedMetric.icon
            val lowColor = if (selectedMetric == MapMetric.TEMPERATURE) Color(0xFF42A5F5) else metricComposeColor(selectedMetric, minVal)
            val highColor = if (selectedMetric == MapMetric.TEMPERATURE) Color(0xFFEF5350) else metricComposeColor(selectedMetric, maxVal)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(
                                imageVector = selectedMetric.icon,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${selectedMetric.label}-Spannweite",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Δ ${formatNum(spread, selectedMetric.minDecimals)} ${selectedMetric.unit}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.primary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(lowColor, metricComposeColor(selectedMetric, cityAvgForMetric), highColor)
                                )
                            )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = minEntry.onClick,
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = lowIcon,
                                    contentDescription = lowLabel,
                                    tint = lowColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${formatNum(minVal, selectedMetric.minDecimals)} ${selectedMetric.unit}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = lowColor
                                    )
                                    Text(
                                        text = "$lowLabel · ${minStation.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Surface(
                            onClick = maxEntry.onClick,
                            shape = RoundedCornerShape(12.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = highIcon,
                                    contentDescription = highLabel,
                                    tint = highColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${formatNum(maxVal, selectedMetric.minDecimals)} ${selectedMetric.unit}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = highColor
                                    )
                                    Text(
                                        text = "$highLabel · ${maxStation.name}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4) PINNED FAVORITE STATIONS
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Angepinnte Favoriten",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (pinnedEntries.isEmpty()) {
                    Text(
                        text = "Noch keine Station angepinnt – tippe in einer Stationsansicht auf das Pin-Symbol oder wähle Favoriten in den Widget-Einstellungen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                } else {
                    pinnedEntries.forEach { entry ->
                        val s = entry.sensor
                        val aqStation = entry.aqStation
                        val rwthStation = entry.rwthStation
                        val klimageoStation = entry.klimageoStation
                        val dwdStation = entry.dwdStation
                        val edkaSt = entry.edkaStation
                        val itemTrend = entry.trend
                        val v = selectedMetric.extractValue(s)
                        val arrow = if (selectedMetric == MapMetric.TEMPERATURE) {
                            itemTrend?.let { " ${trendArrow(it)}" }.orEmpty()
                        } else ""
                        Surface(
                            onClick = {
                                when {
                                    dwdStation != null -> onSelectDwdOrsbachStation(dwdStation)
                                    edkaSt != null -> onSelectEdkaStation(edkaSt)
                                    klimageoStation != null -> onSelectRwthKlimageoStation(klimageoStation)
                                    rwthStation != null -> onSelectRwthPhysikStation(rwthStation)
                                    aqStation != null -> onSelectAirQualityStation(aqStation)
                                    else -> onSelectStation(s)
                                }
                            },
                            shape = RoundedCornerShape(13.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = s.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        when {
                                            aqStation != null -> SubtleNrwPill()
                                            rwthStation != null || klimageoStation != null -> SubtleRwthPill()
                                            dwdStation != null -> SubtleDwdPill()
                                            edkaSt != null -> SubtleEdkaPill()
                                        }
                                    }
                                    Text(
                                        text = listOfNotNull(
                                            "${formatNum(s.distanceKm, 1)} km",
                                            s.humidity?.let { "${formatNum(it, 0)}%" },
                                            s.windSpeed?.let { "${formatNum(it, 1)} m/s" }
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${formatNum(v, selectedMetric.minDecimals)}${selectedMetric.markerSuffix.ifEmpty { " ${selectedMetric.unit}" }}$arrow",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = metricComposeColor(selectedMetric, v)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5) ALL 7 AACHEN STADTBEZIRKE RANKED COMPARISON (follows selected metric!)
        if (districtSummaries.isNotEmpty()) {
            val minD = districtSummaries.minOf { it.activeMetricAvg ?: 0.0 }
            val maxD = districtSummaries.maxOf { it.activeMetricAvg ?: 0.0 }
            val spanD = (maxD - minD).coerceAtLeast(selectedMetric.minRelativeSpan * 0.5)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Icon(
                                imageVector = Icons.Default.Map,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Stadtbezirke · ${selectedMetric.shortLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Tippen zeigt Bezirk",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                    districtSummaries.forEach { ds ->
                        val avg = ds.activeMetricAvg ?: 0.0
                        val barFraction = (0.28 + 0.72 * ((avg - minD) / spanD)).toFloat().coerceIn(0.25f, 1f)
                        val barColor = metricComposeColor(selectedMetric, avg)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectDistrictOnMap(ds.district) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = ds.district.shortName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(102.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(cs.surfaceContainerHighest)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(barFraction)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(barColor)
                                )
                            }
                            val suffix = selectedMetric.markerSuffix.ifEmpty { " ${selectedMetric.unit}" }
                            Text(
                                text = "${formatNum(avg, selectedMetric.minDecimals)}$suffix",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = barColor,
                                maxLines = 1,
                                modifier = Modifier.widthIn(min = 44.dp)
                            )
                        }
                    }
                }
            }
        }

        // 5) AIR QUALITY & RAINFALL (LANUK NRW — grouped cleanly below the metric-driven cards)
        if (nearestOnlineAq != null || rainStation != null) {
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
                            Icon(
                                imageVector = Icons.Default.Air,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            val aqRainTitle = when {
                                nearestOnlineAq != null && rainStation != null -> "Luftqualität & Niederschlag"
                                rainStation != null -> "Niederschlag"
                                else -> "Luftqualität"
                            }
                            Text(
                                text = aqRainTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        SubtleNrwPill()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (nearestOnlineAq != null) {
                            val lqiCol = lqiComposeColor(nearestOnlineAq.lqi)
                            val lqiTxt = lqiDisplayLabel(nearestOnlineAq.lqi, nearestOnlineAq.lqiText)
                            val subMetrics = buildList {
                                nearestOnlineAq.latestReadings[LanuvMetricType.NO2]?.let { add("NO₂ ${it.displayText}") }
                                nearestOnlineAq.latestReadings[LanuvMetricType.PM10]?.let { add("PM10 ${it.displayText}") }
                                nearestOnlineAq.latestReadings[LanuvMetricType.O3]?.let { add("O₃ ${it.displayText}") }
                            }.take(2).joinToString(" · ")

                            Surface(
                                onClick = { onSelectAirQualityStation(nearestOnlineAq) },
                                shape = RoundedCornerShape(14.dp),
                                color = cs.surfaceContainerHigh,
                                border = BorderStroke(1.dp, lqiCol.copy(alpha = 0.35f)),
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Air,
                                            contentDescription = null,
                                            tint = lqiCol,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Luftqualität",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = lqiTxt,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = lqiCol,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = subMetrics.ifEmpty { "Stufe ${nearestOnlineAq.lqi ?: "–"} / 5" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = nearestOnlineAq.name.removePrefix("Aachen-").removePrefix("Aachen "),
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (rainStation != null) {
                            val rainNow = rainStation.latestReadings[LanuvMetricType.RAIN]?.rawValue ?: 0.0
                            val rain24 = rainStation.rain24hSum ?: 0.0
                            val isWet = rainNow >= 0.1 || rain24 >= 0.2
                            val rainAccent = Color(0xFF1E88E5)
                            Surface(
                                onClick = { onSelectAirQualityStation(rainStation) },
                                shape = RoundedCornerShape(14.dp),
                                color = cs.surfaceContainerHigh,
                                border = BorderStroke(1.dp, (if (isWet) rainAccent else cs.outlineVariant).copy(alpha = 0.4f)),
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WaterDrop,
                                            contentDescription = null,
                                            tint = if (isWet) rainAccent else cs.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Niederschlag",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = if (rainNow >= 0.1) "${formatNum(rainNow, 1)} mm/h" else "Trocken",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isWet) rainAccent else cs.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "24h: ${formatNum(rain24, 1)} mm",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = rainStation.name.removePrefix("Aachen-").removePrefix("Aachen "),
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6) POLLENFLUG & UV-INDEX (DWD Open Data)
        if (dwdHealth != null && (dwdHealth.pollen != null || dwdHealth.uv != null)) {
            DwdPollenUvOverviewCard(health = dwdHealth)
        }
    }
}

@Composable
private fun DwdAlertsOverviewCard(
    alerts: List<DwdAlert>,
    onOpenDetails: () -> Unit,
    onDismissAlert: (DwdAlert) -> Unit
) {
    val top = alerts.firstOrNull() ?: return
    val topAccent = DwdAlertsApi.severityColor(top.severity)
    val cs = MaterialTheme.colorScheme

    Surface(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(20.dp),
        color = topAccent.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, topAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Amtliche Wetterwarnung",
                    tint = topAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (alerts.size == 1) "Amtliche Wetterwarnung (DWD)" else "Amtliche Wetterwarnungen (DWD)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Details anzeigen",
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            alerts.forEach { alert ->
                val accent = DwdAlertsApi.severityColor(alert.severity)
                val range = DwdAlertsApi.formatIsoRange(alert.onsetIso, alert.expiresIso)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cs.surfaceContainerLow.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accent)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = alert.headlineDe,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = listOfNotNull(
                                    DwdAlertsApi.severityLabelDe(alert.severity),
                                    range.takeIf { it.isNotBlank() }
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onDismissAlert(alert) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VisibilityOff,
                                contentDescription = "Warnung ignorieren",
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
