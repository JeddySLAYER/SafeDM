package com.safedm.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import com.safedm.core.designsystem.token.SizeTokens
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme

/**
 * Les mêmes 4 destinations que [SafeDmNavigationBar], sur le côté : tablettes, pliables et paysage
 * (largeur ≥ 600 dp). Filet vertical à droite, comme le filet au-dessus de la barre du bas.
 */
@Composable
fun SafeDmNavigationRail(items: List<NavDestinationItem>, modifier: Modifier = Modifier) {
    val c = SafeDmTheme.colors
    Row(modifier.fillMaxHeight()) {
        NavigationRail(containerColor = c.surface, contentColor = c.textSecondary) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                items.forEach { item ->
                    NavigationRailItem(
                        selected = item.selected,
                        onClick = item.onClick,
                        icon = {
                            if (item.badgeCount > 0) {
                                BadgedBox(badge = {
                                    Badge(containerColor = c.severity.critical.badge, contentColor = c.severity.critical.onBadge) {
                                        Text(if (item.badgeCount > 99) "99+" else item.badgeCount.toString())
                                    }
                                }) { Icon(item.icon, contentDescription = null) }
                            } else {
                                Icon(item.icon, contentDescription = null)
                            }
                        },
                        label = {
                            Text(
                                item.label,
                                style = SafeDmTheme.type.navLabel.copy(fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium),
                            )
                        },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = c.textPrimary,
                            selectedTextColor = c.textPrimary,
                            indicatorColor = c.selectionIndicator,
                            unselectedIconColor = c.textSecondary,
                            unselectedTextColor = c.textSecondary,
                        ),
                    )
                }
            }
        }
        VerticalDivider(thickness = SizeTokens.ruleWidth, color = c.rule)
    }
}
