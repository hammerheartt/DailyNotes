package com.example.dailynotes.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.dailynotes.R
import com.example.dailynotes.data.BlockTab

/** The flat bar at the bottom: Daily, General and Settings. */
@Composable
fun BottomBar(
    selectedTab: BlockTab?,
    isSettingsOpen: Boolean,
    onSelectTab: (BlockTab) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        RowLine()
        // navigationBarsPadding: stay above Android's own buttons.
        Row(modifier = Modifier.navigationBarsPadding().height(52.dp)) {
            for (tab in BlockTab.entries) {
                val icon = when (tab) {
                    BlockTab.DAILY -> R.drawable.ic_daily
                    BlockTab.GENERAL -> R.drawable.ic_general
                }
                BarButton(icon, tab.label, isSelected = tab == selectedTab) { onSelectTab(tab) }
            }
            BarButton(R.drawable.ic_settings, "Settings", isSettingsOpen, onOpenSettings)
        }
    }
}

/** RowScope: it is always inside a Row, so it can use weight. All buttons get the same width. */
@Composable
private fun RowScope.BarButton(
    @DrawableRes icon: Int,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val color = if (isSelected) colors.onBackground else colors.onSurfaceVariant

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            // No ripple, the color changes at once.
            .selectable(
                selected = isSelected,
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}
