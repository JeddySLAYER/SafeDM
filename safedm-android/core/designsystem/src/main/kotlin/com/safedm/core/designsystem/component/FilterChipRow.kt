package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens

data class FilterChipItem(
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
    val count: Int? = null,
)

/** Filtres en puces : actif = encre pleine, inactif = brume. Défile horizontalement. */
@Composable
fun FilterChipRow(
    items: List<FilterChipItem>,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = SpacingTokens.screen),
) {
    val c = SafeDmTheme.colors
    Row(
        modifier
            .horizontalScroll(rememberScrollState())
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm),
    ) {
        items.forEach { item ->
            Row(
                Modifier
                    .heightIn(min = SizeTokens.minTouch)
                    .clip(ShapeTokens.pill)
                    .background(if (item.selected) c.actionInk else c.surfaceMist)
                    .selectable(selected = item.selected, role = Role.Tab, onClick = item.onClick)
                    .padding(horizontal = SpacingTokens.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val fg = if (item.selected) c.onActionInk else c.textPrimary
                Text(item.label, style = SafeDmTheme.type.labelSmall, color = fg)
                if (item.count != null) {
                    Text(item.count.toString(), style = SafeDmTheme.type.labelSmall, color = fg.copy(alpha = 0.72f))
                }
            }
        }
    }
}
