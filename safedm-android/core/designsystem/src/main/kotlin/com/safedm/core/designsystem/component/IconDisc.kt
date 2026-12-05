package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.designsystem.token.colors

/** Tailles de disque des maquettes, avec la taille d'icône associée. */
enum class DiscSize(val disc: Dp, val icon: Dp) {
    Tiny(28.dp, 16.dp),
    Small(32.dp, 18.dp),
    Medium(40.dp, 20.dp),
    Large(48.dp, 24.dp),
    XLarge(64.dp, 32.dp),
    Hero(80.dp, 40.dp),
}

/** Icône encre sur disque pâle. Décorative par défaut ([contentDescription] = null). */
@Composable
fun IconDisc(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Neutral,
    size: DiscSize = DiscSize.Large,
    contentDescription: String? = null,
    container: Color? = null,
    content: Color? = null,
) {
    val colors = tone.colors()
    Box(
        modifier = modifier
            .size(size.disc)
            .background(container ?: colors.disc, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, Modifier.size(size.icon), tint = content ?: colors.onDisc)
    }
}
