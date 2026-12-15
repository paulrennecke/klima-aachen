package de.paulrennecke.klimaaachen

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun KlimaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme(
            primary = Color(0xFF80D5C8), onPrimary = Color(0xFF003731),
            primaryContainer = Color(0xFF005048), onPrimaryContainer = Color(0xFF9CF2E4),
            secondary = Color(0xFFB1CCC5), onSecondary = Color(0xFF1D3530),
            secondaryContainer = Color(0xFF344B46), onSecondaryContainer = Color(0xFFCDE8E1),
            tertiary = Color(0xFFA8C9EC), onTertiary = Color(0xFF10324F),
            tertiaryContainer = Color(0xFF2A4966), onTertiaryContainer = Color(0xFFD0E4FF),
            surface = Color(0xFF0F1514), onSurface = Color(0xFFDEE4E1),
            surfaceContainerLow = Color(0xFF171D1C), surfaceContainer = Color(0xFF1B211F),
            surfaceContainerHigh = Color(0xFF252B29), surfaceContainerHighest = Color(0xFF303634),
            onSurfaceVariant = Color(0xFFBEC9C5), outlineVariant = Color(0xFF3F4946)
        )
        else -> lightColorScheme(
            primary = Color(0xFF006B60), onPrimary = Color.White,
            primaryContainer = Color(0xFF9CF2E4), onPrimaryContainer = Color(0xFF005048),
            secondary = Color(0xFF4B635D), onSecondary = Color.White,
            secondaryContainer = Color(0xFFCDE8E1), onSecondaryContainer = Color(0xFF344B46),
            tertiary = Color(0xFF42617F), onTertiary = Color.White,
            tertiaryContainer = Color(0xFFD0E4FF), onTertiaryContainer = Color(0xFF2A4966),
            surface = Color(0xFFF4FBF8), onSurface = Color(0xFF161D1B),
            surfaceContainerLow = Color(0xFFEEF5F2), surfaceContainer = Color(0xFFE9EFEC),
            surfaceContainerHigh = Color(0xFFE3EAE6), surfaceContainerHighest = Color(0xFFDDE4E1),
            onSurfaceVariant = Color(0xFF3F4946), outlineVariant = Color(0xFFBEC9C5)
        )
    }
    MaterialExpressiveTheme(colorScheme = scheme, content = content)
}

/** A single-choice group. Each option keeps its position while its shape changes. */
@Composable
internal fun <T> ConnectedChoices(
    options: List<T>,
    selection: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (T) -> Unit
) {
    Row(
        modifier = modifier.selectableGroup().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, option ->
            val active = option == selection
            ToggleButton(
                checked = active,
                onCheckedChange = { onSelect(option) },
                modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = 48.dp)
                    .semantics {
                        role = Role.RadioButton
                        selected = active
                    },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                colors = ToggleButtonDefaults.colors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkedContainerColor = MaterialTheme.colorScheme.primary,
                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
            ) {
                label(option)
            }
        }
    }
}
