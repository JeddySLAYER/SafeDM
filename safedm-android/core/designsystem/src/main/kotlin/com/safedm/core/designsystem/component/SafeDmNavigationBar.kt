package com.safedm.core.designsystem.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme

/** Une destination de premier niveau. [badgeCount] > 0 affiche une pastille (alertes non lues). */
data class NavDestinationItem(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit,
    val badgeCount: Int = 0,
)

/** Barre à 4 destinations (Accueil · Alertes · Guide · Réglages), indicateur ciel, filet au-dessus. */
@Composable
fun SafeDmNavigationBar(items: List<NavDestinationItem>, modifier: Modifier = Modifier) {
    val c = SafeDmTheme.colors
    Column(modifier) {
        Rule()
        NavigationBar(containerColor = c.surface, contentColor = c.textSecondary, tonalElevation = 0.dp) {
            items.forEach { item ->
                NavigationBarItem(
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
                            style = SafeDmTheme.type.navLabel.copy(
                                fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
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
}
