package com.safedm.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.safedm.core.designsystem.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.StateTokens

enum class ButtonVariant {
    /** Action sûre recommandée : bleu plein. */
    Primary,

    /** Alternative forte sur champ ciel ou écran calme : encre pleine. */
    Ink,

    /** Action secondaire : contour encre. */
    Outline,

    /** Action secondaire douce : aplat ciel. */
    Tonal,

    /** Échappatoire discrète (« Ouvrir quand même ») : lien. */
    Text,

    /** Action destructrice confirmée (« Tout effacer »). */
    Danger,
}

/**
 * Bouton SafeDM. Pilule de 52 dp, pleine largeur par défaut.
 * [loading] garde le libellé pour TalkBack et bloque les clics.
 */
@Composable
fun SafeDmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    fullWidth: Boolean = true,
    small: Boolean = false,
) {
    val colors = buttonColors(variant)
    val border = if (variant == ButtonVariant.Outline) {
        BorderStroke(SizeTokens.outlineWidth, if (enabled) SafeDmTheme.colors.actionInk else SafeDmTheme.colors.textDisabled)
    } else {
        null
    }
    val loadingLabel = stringResource(R.string.ds_loading)
    Button(
        onClick = { if (!loading) onClick() },
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = if (small) SizeTokens.buttonHeightSmall else SizeTokens.buttonHeight)
            .semantics { if (loading) stateDescription = loadingLabel },
        enabled = enabled,
        shape = ShapeTokens.pill,
        colors = colors,
        border = border,
        contentPadding = PaddingValues(horizontal = if (small) SpacingTokens.lg else SpacingTokens.xl),
        elevation = null,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            when {
                loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(SizeTokens.iconSmall),
                        color = colors.contentColor,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(SpacingTokens.sm))
                }
                leadingIcon != null -> {
                    Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(SizeTokens.iconSmall))
                    Spacer(Modifier.width(SpacingTokens.sm))
                }
            }
            // Deux lignes au plus : à grande taille de police, le libellé passe à la ligne au lieu d'être coupé.
            Text(
                text,
                style = if (small) SafeDmTheme.type.labelSmall else SafeDmTheme.type.label,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun buttonColors(variant: ButtonVariant): ButtonColors {
    val c = SafeDmTheme.colors
    val (container, content) = when (variant) {
        ButtonVariant.Primary -> c.actionPrimary to c.onActionPrimary
        ButtonVariant.Ink -> c.actionInk to c.onActionInk
        ButtonVariant.Outline -> c.surface to c.actionInk
        ButtonVariant.Tonal -> c.actionTonal to c.onActionTonal
        ButtonVariant.Text -> Color.Transparent to c.textLink
        ButtonVariant.Danger -> c.actionDanger to c.onActionDanger
    }
    return ButtonDefaults.buttonColors(
        containerColor = container,
        contentColor = content,
        disabledContainerColor = if (container == Color.Transparent) container else container.copy(alpha = StateTokens.DISABLED),
        disabledContentColor = content.copy(alpha = if (container == Color.Transparent) StateTokens.DISABLED else 1f),
    )
}
