package de.paulrennecke.klimaaachen

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri

/** Subtitle shared by all station detail sheets: "District · 1,2 km entfernt · extras …". */
internal fun stationSubtitle(district: String?, distanceKm: Double, vararg extras: String?): String =
    buildList {
        if (!district.isNullOrBlank()) add(district)
        add("${formatNum(distanceKm, 1)} km entfernt")
        extras.forEach { if (!it.isNullOrBlank()) add(it) }
    }.joinToString(" · ")

/**
 * Header used by every station detail sheet so all sources look and behave the same:
 * name, subtitle, clickable source badge and (optional) pin toggle.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun StationDetailHeader(
    name: String,
    subtitle: String,
    sourceLabel: String,
    sourceUrl: String,
    pinned: Boolean? = null,
    onPinnedChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = name,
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
                                Intent(Intent.ACTION_VIEW, sourceUrl.toUri()).apply {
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
                            text = sourceLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurfaceVariant
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Quelle öffnen",
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                if (pinned != null) {
                    FilledTonalIconToggleButton(
                        checked = pinned,
                        onCheckedChange = onPinnedChange,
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
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant
        )
    }
}

internal data class StationTile(
    val icon: ImageVector,
    val label: String,
    val value: String,
    val sub: String? = null,
    val iconTint: Color? = null,
    val infoText: String? = null,
    val infoSourceLabel: String? = null,
    val infoSourceUrl: String? = null
)

/** Compact clickable info icon button used next to headings and metric labels to expand explanations. */
@Composable
internal fun InlineInfoIconButton(
    expanded: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(26.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (expanded) Icons.Default.Info else Icons.Outlined.Info,
            contentDescription = contentDescription,
            tint = if (expanded) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.78f),
            modifier = Modifier.size(16.dp)
        )
    }
}

/** Smoothly animated explanation card displayed when a user expands info for a metric or section. */
@Composable
internal fun ExpandableInfoBox(
    visible: Boolean,
    title: String,
    body: String,
    sourceLabel: String? = null,
    sourceUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = cs.secondaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSecondaryContainer
                    )
                }
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSecondaryContainer
                )
                if (!sourceLabel.isNullOrBlank() && !sourceUrl.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, sourceUrl.toUri()).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Mehr erfahren: $sourceLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Quelle öffnen",
                            tint = cs.primary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Source-specific extra measurements card (same chrome for METAR, SYNOP, rain, air quality …). */
@Composable
internal fun StationExtraCard(
    title: String,
    icon: ImageVector,
    badge: String? = null,
    footer: String? = null,
    infoText: String? = null,
    infoSourceLabel: String? = null,
    infoSourceUrl: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var showInfo by remember(title) { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerLow,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(icon, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (infoText != null) {
                        InlineInfoIconButton(
                            expanded = showInfo,
                            contentDescription = "Erklärung zu $title",
                            onClick = { showInfo = !showInfo }
                        )
                    }
                }
                if (badge != null) {
                    Surface(shape = CircleShape, color = cs.secondaryContainer) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (infoText != null) {
                ExpandableInfoBox(
                    visible = showInfo,
                    title = title,
                    body = infoText,
                    sourceLabel = infoSourceLabel,
                    sourceUrl = infoSourceUrl
                )
            }
            content()
            if (footer != null) {
                Text(
                    text = footer,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

/** Two tiles per row with icon, label, value, optional sub line, and optional expandable explanation. */
@Composable
internal fun StationTileGrid(tiles: List<StationTile>) {
    val cs = MaterialTheme.colorScheme
    var expandedLabel by remember(tiles) { mutableStateOf<String?>(null) }
    val expandedTile = tiles.firstOrNull { it.label == expandedLabel && !it.infoText.isNullOrBlank() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { tile ->
                    val hasInfo = !tile.infoText.isNullOrBlank()
                    val isExpanded = hasInfo && expandedLabel == tile.label
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cs.surfaceContainerHigh,
                        border = if (isExpanded) BorderStroke(1.dp, cs.primary.copy(alpha = 0.6f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (hasInfo) {
                                    Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            expandedLabel = if (isExpanded) null else tile.label
                                        }
                                } else Modifier
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = tile.icon,
                                    contentDescription = null,
                                    tint = tile.iconTint ?: cs.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tile.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (hasInfo) {
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.Info else Icons.Outlined.Info,
                                        contentDescription = "Erklärung zu ${tile.label}",
                                        tint = if (isExpanded) cs.primary else cs.onSurfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Text(
                                text = tile.value,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (tile.sub != null) {
                                Text(
                                    text = tile.sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        ExpandableInfoBox(
            visible = expandedTile != null,
            title = expandedTile?.label.orEmpty(),
            body = expandedTile?.infoText.orEmpty(),
            sourceLabel = expandedTile?.infoSourceLabel,
            sourceUrl = expandedTile?.infoSourceUrl
        )
    }
}

/** Provided by the host so every station sheet can offer "hide this station / values" at the end of its content. */
internal val LocalStationIgnoreAction = androidx.compose.runtime.staticCompositionLocalOf<((String) -> Unit)?> { null }

/** Provided by the host so station history charts pre-select the currently active global header metric. */
internal val LocalSelectedMapMetric = androidx.compose.runtime.staticCompositionLocalOf { MapMetric.TEMPERATURE }

/** Provides [onIgnore] and [selectedMetric] to the station sheet in [content]. */
@Composable
internal fun StationSheetWithIgnoreFooter(
    stationName: String,
    selectedMetric: MapMetric = MapMetric.TEMPERATURE,
    onIgnore: (String) -> Unit,
    content: @Composable () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        LocalStationIgnoreAction provides onIgnore,
        LocalSelectedMapMetric provides selectedMetric
    ) { content() }
}

/** Footer row at the very end of every station sheet: direct link to the exact source station (bottom-left) + hide option (bottom-right). */
@Composable
internal fun StationIgnoreFooter(
    stationName: String,
    originalDataUrl: String? = null
) {
    val context = LocalContext.current
    val onIgnore = LocalStationIgnoreAction.current
    if (originalDataUrl == null && onIgnore == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (originalDataUrl != null && onIgnore != null) {
            Arrangement.SpaceBetween
        } else if (originalDataUrl != null) {
            Arrangement.Start
        } else {
            Arrangement.End
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!originalDataUrl.isNullOrBlank()) {
            OutlinedButton(
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, originalDataUrl.toUri()).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                        )
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Originaldaten", style = MaterialTheme.typography.labelMedium)
            }
        }
        if (onIgnore != null) {
            FilledTonalButton(
                onClick = { onIgnore(stationName) },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (!originalDataUrl.isNullOrBlank()) "Ausblenden" else "Station / Werte ausblenden",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}