package com.example.spendcheck.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Which bottom-taskbar destination is currently on screen, for highlighting - null (e.g. the Add/Edit screen) highlights nothing. */
enum class BottomTab { HOME, CHARTS, SETTINGS }

/**
 * The app's persistent bottom navigation bar - hosted once at the [com.example.spendcheck.ui.nav.SpendCheckNavGraph]
 * level (not per-screen) so it stays put across List/Charts/Settings instead of disappearing
 * and reappearing on every navigation. The "Add transaction" button is raised in the middle
 * as the primary action. The trailing icon is a placeholder for a future feature and is
 * intentionally disabled.
 *
 * [navigationBarsPadding] is required here (rather than relying on Scaffold's own inset
 * handling) because this bar is plain Surface+Row, not Material3's BottomAppBar - without it,
 * the bar (and the FAB inside it) sit underneath the system gesture/nav bar on edge-to-edge
 * devices.
 */
@Composable
fun BottomTaskBar(
    activeTab: BottomTab?,
    onHomeClick: () -> Unit,
    onChartsClick: () -> Unit,
    onAddClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onHomeClick) {
                Icon(
                    Icons.Default.Home,
                    contentDescription = "Home",
                    tint = if (activeTab == BottomTab.HOME) activeColor else inactiveColor
                )
            }
            IconButton(onClick = onChartsClick) {
                Icon(
                    Icons.Default.BarChart,
                    contentDescription = "Charts",
                    tint = if (activeTab == BottomTab.CHARTS) activeColor else inactiveColor
                )
            }
            FloatingActionButton(
                onClick = onAddClick,
                shape = CircleShape,
                modifier = Modifier.size(48.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add transaction")
            }
            IconButton(onClick = onSettingsClick) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = if (activeTab == BottomTab.SETTINGS) activeColor else inactiveColor
                )
            }
            IconButton(
                onClick = {},
                enabled = false,
                colors = IconButtonDefaults.iconButtonColors(
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                )
            ) {
                Icon(Icons.Default.MoreHoriz, contentDescription = "More (coming soon)")
            }
        }
    }
}
