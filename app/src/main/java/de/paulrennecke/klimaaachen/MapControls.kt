package de.paulrennecke.klimaaachen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MapHeader(
    metric: MapMetric,
    average: String?,
    onMetricChange: (MapMetric) -> Unit,
    onInfo: () -> Unit,
    onSettings: () -> Unit,
    showLegend: Boolean,
    modifier: Modifier = Modifier,
    legend: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.widthIn(max = 480.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.surface,
        shadowElevation = 4.dp
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).background(colors.primaryContainer, MaterialShapes.Cookie9Sided.toShape()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.WbSunny, null, tint = colors.onPrimaryContainer)
                }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (average == null) metric.label else "${metric.label} · Ø $average",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary
                    )
                }
                IconButton(onClick = onInfo, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.Outlined.Info, "Informationen & Klimanetz")
                }
                FilledTonalIconButton(onClick = onSettings, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.Default.Settings, "Einstellungen")
                }
            }
            BoxWithConstraints {
                val showLabels = maxWidth >= 304.dp * LocalDensity.current.fontScale
                ConnectedChoices(MapMetric.entries, metric, onMetricChange, Modifier.fillMaxWidth()) { item ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(item.icon, if (showLabels) null else item.label)
                        if (showLabels) Text(item.shortLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            AnimatedVisibility(visible = showLegend) { legend() }
        }
    }
}

@Composable
internal fun MapLocationToolbar(
    editing: Boolean,
    showLegend: Boolean,
    onLegendChange: (Boolean) -> Unit,
    onPin: () -> Unit,
    onLocate: () -> Unit,
    modifier: Modifier = Modifier
) {
    VerticalFloatingToolbar(expanded = true, modifier = modifier) {
        if (!editing) {
            FilledTonalIconToggleButton(
                checked = showLegend,
                onCheckedChange = onLegendChange,
                shapes = IconButtonDefaults.toggleableShapes()
            ) {
                Icon(Icons.Default.Layers, "Farbskala und Farbverlauf")
            }
            IconButton(onClick = onPin) {
                Icon(Icons.Default.LocationOn, "Manuellen Standort verschieben")
            }
        }
        IconButton(onClick = onLocate) {
            Icon(Icons.Default.GpsFixed, "Meine Position", tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal fun StationActions(
    lastRefreshMs: Long,
    refreshing: Boolean,
    onStations: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val time = remember(lastRefreshMs) {
        if (lastRefreshMs > 0) SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date(lastRefreshMs)) else null
    }
    BoxWithConstraints(modifier) {
        val compact = maxWidth < 270.dp * LocalDensity.current.fontScale
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ExtendedFloatingActionButton(
                onClick = onStations,
                expanded = !compact,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = { Icon(Icons.Default.Search, "Stationsliste & Suche") },
                text = { Text("Stationen") }
            )
            Surface(
                onClick = onRefresh,
                enabled = !refreshing,
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 3.dp
            ) {
                Row(
                    Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (refreshing) {
                        LoadingIndicator(Modifier.size(24.dp).semantics { contentDescription = "Aktualisiere" })
                    } else {
                        Icon(Icons.Default.Refresh, "Daten aktualisieren", tint = MaterialTheme.colorScheme.primary)
                    }
                    if (time != null) {
                        Text(if (compact) time else "Stand $time", style = MaterialTheme.typography.labelLarge)
                    } else if (!compact) {
                        Text(if (refreshing) "Laden …" else "Aktualisieren", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
