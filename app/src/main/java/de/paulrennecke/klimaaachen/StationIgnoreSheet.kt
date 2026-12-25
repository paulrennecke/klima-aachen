package de.paulrennecke.klimaaachen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale

internal data class IgnoreCandidate(
    val name: String,
    val sourceLabel: String,
    val sourceDeactivated: Boolean = false
)

/**
 * Lets the user disable whole stations or single measurements (e.g. for sensors with obviously wrong readings).
 * Ignored data is hidden from map, lists, overview, widgets and notifications.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun StationIgnoreSheet(
    candidates: List<IgnoreCandidate>,
    focusName: String?,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var tick by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var expandedName by remember { mutableStateOf(focusName) }
    var sourceFilter by remember { mutableStateOf<String?>(null) }
    var onlyIgnored by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    // Reading the tick re-evaluates ignore state after each change
    val ignoredTotal = tick.let { StationIgnores.ignoredCount() }
    fun changed() {
        tick++
        onChanged()
    }

    // Active-source candidates for the regular view & source pills
    val activeCandidates = remember(candidates) { candidates.filterNot { it.sourceDeactivated } }
    val sourceLabels = remember(activeCandidates) { activeCandidates.map { it.sourceLabel }.distinct() }
    val ignoredStationsCount = remember(candidates, tick) {
        candidates.count { StationIgnores.isStationIgnored(it.name) || StationIgnores.ignoredMetrics(it.name).isNotEmpty() }
    }
    val filtered = remember(candidates, activeCandidates, query, sourceFilter, onlyIgnored, tick) {
        val q = query.trim().lowercase(Locale.GERMANY)
        val base = if (onlyIgnored) {
            // In "Ausgeblendete", include ignored stations from deactivated sources too so users can see & manage them
            candidates.filter {
                StationIgnores.isStationIgnored(it.name) || StationIgnores.ignoredMetrics(it.name).isNotEmpty()
            }
        } else {
            activeCandidates
        }
        base
            .filter { sourceFilter == null || it.sourceLabel == sourceFilter }
            .filter { q.isEmpty() || it.name.lowercase(Locale.GERMANY).contains(q) || it.sourceLabel.lowercase(Locale.GERMANY).contains(q) }
            .sortedWith(compareBy({ it.sourceDeactivated }, { it.sourceLabel }, { it.name }))
    }

    LaunchedEffect(focusName) {
        val idx = filtered.indexOfFirst { it.name == focusName }
        if (idx >= 0) listState.scrollToItem(idx)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Stationen & Werte ignorieren",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (ignoredTotal > 0) {
                    TextButton(onClick = {
                        StationIgnores.clearAll(context)
                        changed()
                    }) { Text("Alle zurücksetzen") }
                }
            }
            Text(
                text = "Ignorierte Stationen bzw. einzelne Messwerte werden in Karte, Listen, „Mein Aachen“, Widgets und Warnungen nicht berücksichtigt – z. B. bei offensichtlich falschen Sensorwerten.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )

            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Station suchen …") },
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // "Alle" selects all active sources (resets sourceFilter & exits onlyIgnored)
                val allSelected = sourceFilter == null && !onlyIgnored
                val allBg = if (allSelected) cs.primaryContainer else Color.Transparent
                val allFg = if (allSelected) cs.onPrimaryContainer else cs.primary
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(CircleShape)
                        .background(allBg)
                        .border(1.5.dp, cs.primary, CircleShape)
                        .clickable {
                            sourceFilter = null
                            onlyIgnored = false
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = "Alle Quellen auswählen",
                        tint = allFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Alle (${activeCandidates.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = allFg,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                IgnoreFilterPill(
                    icon = Icons.Default.VisibilityOff,
                    label = if (ignoredStationsCount > 0) "Ausgeblendete ($ignoredStationsCount)" else "Ausgeblendete",
                    selected = onlyIgnored,
                    onClick = {
                        onlyIgnored = !onlyIgnored
                        if (onlyIgnored) sourceFilter = null
                    }
                )
                Box(Modifier.width(1.dp).height(22.dp).background(cs.outlineVariant))
                StationSourceFilter.entries.filter { it != StationSourceFilter.ALL && it.label in sourceLabels }.forEach { source ->
                    IgnoreFilterPill(
                        icon = source.icon,
                        label = "${source.label} (${activeCandidates.count { it.sourceLabel == source.label }})",
                        selected = sourceFilter == source.label,
                        onClick = { sourceFilter = if (sourceFilter == source.label) null else source.label }
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.name }) { cand ->
                    val stationIgnored = tick.let { StationIgnores.isStationIgnored(cand.name) }
                    val ignoredMetrics = tick.let { StationIgnores.ignoredMetrics(cand.name) }
                    val expanded = expandedName == cand.name
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            cand.sourceDeactivated -> cs.surfaceContainerHighest.copy(alpha = 0.72f)
                            stationIgnored -> cs.errorContainer.copy(alpha = 0.45f)
                            ignoredMetrics.isNotEmpty() -> cs.primaryContainer.copy(alpha = 0.40f)
                            else -> cs.surfaceContainer
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = cand.name,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (cand.sourceDeactivated) cs.onSurfaceVariant else cs.onSurface
                                        )
                                        if (cand.sourceDeactivated) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = cs.outlineVariant.copy(alpha = 0.65f)
                                            ) {
                                                Text(
                                                    text = "Quelle deaktiviert",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = cs.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(cand.sourceLabel)
                                            if (stationIgnored) append(" · Station ignoriert")
                                            else if (ignoredMetrics.isNotEmpty()) append(" · ${ignoredMetrics.size} Wert(e) ignoriert")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = when {
                                            cand.sourceDeactivated -> cs.onSurfaceVariant
                                            stationIgnored -> cs.error
                                            ignoredMetrics.isNotEmpty() -> cs.primary
                                            else -> cs.onSurfaceVariant
                                        }
                                    )
                                }
                                Switch(
                                    checked = stationIgnored,
                                    onCheckedChange = {
                                        StationIgnores.setStationIgnored(context, cand.name, it)
                                        changed()
                                    }
                                )
                                IconButton(
                                    onClick = { expandedName = if (expanded) null else cand.name },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (expanded) "Einzelne Werte einklappen" else "Einzelne Werte ausblenden"
                                    )
                                }
                            }
                            if (expanded) {
                                Text(
                                    text = "Einzelne Messwerte ignorieren:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    MapMetric.entries.forEach { metric ->
                                        FilterChip(
                                            selected = metric.name in ignoredMetrics || stationIgnored,
                                            enabled = !stationIgnored,
                                            onClick = {
                                                StationIgnores.setMetricIgnored(
                                                    context,
                                                    cand.name,
                                                    metric.name,
                                                    metric.name !in ignoredMetrics
                                                )
                                                changed()
                                            },
                                            label = { Text(metric.shortLabel) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Same pill style as the source strip of the station list. */
@Composable
private fun IgnoreFilterPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val fg = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant
    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(if (selected) 16.dp else 11.dp))
            .background(if (selected) cs.primaryContainer else cs.surfaceContainerHighest)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(imageVector = icon, contentDescription = if (label.isEmpty()) "Nur ignorierte anzeigen" else null, tint = fg, modifier = Modifier.size(15.dp))
        if (label.isNotEmpty()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}