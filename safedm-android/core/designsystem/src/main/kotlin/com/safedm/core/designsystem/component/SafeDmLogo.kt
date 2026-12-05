package com.safedm.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.R

enum class LogoVariant {
    /** Loupe + « SafeDM » : Bienvenue, Accueil. */
    Full,

    /** Loupe seule : démarrage, connexion, notification, bas des Réglages. */
    Icon,

    /** « SafeDM » seul : sous l'icône au démarrage. */
    Wordmark,
}

/**
 * Logo SafeDM. Toujours sur fond blanc ou clair (DESIGN.md) ; jamais sur un écran de verdict.
 * [decorative] = true quand le nom de l'app est déjà lu à côté.
 */
@Composable
fun SafeDmLogo(
    modifier: Modifier = Modifier,
    variant: LogoVariant = LogoVariant.Full,
    height: Dp = 28.dp,
    decorative: Boolean = false,
) {
    val res = when (variant) {
        LogoVariant.Full -> R.drawable.brand_logo_full
        LogoVariant.Icon -> R.drawable.brand_icon
        LogoVariant.Wordmark -> R.drawable.brand_wordmark
    }
    Image(
        painter = painterResource(res),
        contentDescription = if (decorative) null else stringResource(R.string.ds_logo),
        modifier = modifier.height(height),
    )
}
