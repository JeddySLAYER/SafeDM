package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.safedm.core.designsystem.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SizeTokens

enum class TopBarNavigation { Back, Close, None }

/**
 * Barre supérieure des écrans enfants (M3 small) : flèche à gauche, titre à gauche.
 * Transparente par défaut pour se poser sur un champ coloré.
 */
@Composable
fun SafeDmTopBar(
    title: String,
    modifier: Modifier = Modifier,
    navigation: TopBarNavigation = TopBarNavigation.Back,
    navigationLabel: String = stringResource(if (navigation == TopBarNavigation.Close) R.string.ds_close else R.string.ds_back),
    onNavigate: () -> Unit = {},
    containerColor: Color = Color.Transparent,
    contentColor: Color = LocalFieldContentColor.current ?: SafeDmTheme.colors.textPrimary,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
            .height(SizeTokens.topBarHeight)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (navigation != TopBarNavigation.None) {
            IconButton(onClick = onNavigate, colors = IconButtonDefaults.iconButtonColors(contentColor = contentColor)) {
                Icon(
                    if (navigation == TopBarNavigation.Close) SafeDmIcons.Close else SafeDmIcons.ArrowBack,
                    contentDescription = navigationLabel,
                )
            }
        }
        Text(
            title,
            modifier = Modifier
                .weight(1f)
                .padding(start = if (navigation == TopBarNavigation.None) 16.dp else 0.dp)
                .semantics { heading() },
            style = SafeDmTheme.type.topBar,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            CompositionLocalProvider(LocalContentColor provides contentColor) { actions() }
        }
    }
}
