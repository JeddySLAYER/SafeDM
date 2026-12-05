package com.safedm.core.designsystem.token

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/** Espacements (multiples de 4). Marges d'écran : [screen]. */
@Immutable
object SpacingTokens {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    val huge = 40.dp
    val screen = 20.dp
}

/** Rayons. Cartes « brume » à 28, grands panneaux et feuilles à 32. */
@Immutable
object ShapeTokens {
    val pill = CircleShape
    val small = RoundedCornerShape(10.dp)
    val medium = RoundedCornerShape(14.dp)
    val field = RoundedCornerShape(24.dp)
    val card = RoundedCornerShape(28.dp)
    val panel = RoundedCornerShape(32.dp)
    val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
}

/** Tailles récurrentes. Toute cible tactile fait au moins [minTouch]. */
@Immutable
object SizeTokens {
    val minTouch = 48.dp
    val buttonHeight = 52.dp
    val buttonHeightSmall = 44.dp
    val icon = 24.dp
    val iconSmall = 20.dp
    val iconTiny = 16.dp
    val topBarHeight = 64.dp
    val navBarHeight = 80.dp
    val navIndicatorWidth = 64.dp
    val navIndicatorHeight = 32.dp
    val ruleWidth = 1.dp
    val focusWidth = 2.dp
    val outlineWidth = 1.5.dp
}

/** Une seule ombre : objet de travail flottant (boîte Vérifier) et feuilles. */
@Immutable
object ElevationTokens {
    val floatingBlur = 20.dp
    val floatingOffsetY = 6.dp
}

/** Mouvement : 150–250 ms, easing standard M3. « Supprimer les animations » est respecté par Compose. */
@Immutable
object MotionTokens {
    const val SHORT = 150
    const val MEDIUM = 200
    const val LONG = 250
    val Standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

/** Opacités d'état Material 3. */
@Immutable
object StateTokens {
    const val PRESSED = 0.08f
    const val DISABLED = 0.38f
}
