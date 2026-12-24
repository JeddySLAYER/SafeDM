package com.safedm.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.Tone

/** Ce qui termine une ligne de réglage. */
sealed interface SettingTrailing {
    data object Chevron : SettingTrailing
    data class Value(val text: String) : SettingTrailing
    data class Toggle(val checked: Boolean, val onCheckedChange: (Boolean) -> Unit) : SettingTrailing
    data object None : SettingTrailing
}

/**
 * Ligne de réglage. Un interrupteur rend toute la ligne cliquable (une seule cible pour TalkBack).
 * [danger] colore le titre en rouge (« Effacer l'historique »).
 */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailing: SettingTrailing = SettingTrailing.Chevron,
    danger: Boolean = false,
    showRule: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val c = SafeDmTheme.colors
    val toggle = trailing as? SettingTrailing.Toggle
    val rowModifier = if (toggle != null) {
        modifier.toggleable(value = toggle.checked, role = Role.Switch, onValueChange = toggle.onCheckedChange)
    } else {
        modifier
    }
    RuleRow(
        title = title,
        text = subtitle,
        icon = icon,
        tone = if (danger) Tone.Critical else Tone.Neutral,
        showRule = showRule,
        modifier = rowModifier,
        onClick = if (toggle == null) onClick else null,
    ) {
        when (trailing) {
            SettingTrailing.Chevron -> Icon(
                SafeDmIcons.ChevronRight,
                contentDescription = null,
                tint = c.textSecondary,
                modifier = Modifier.size(SizeTokens.iconSmall),
            )
            is SettingTrailing.Value -> Text(trailing.text, style = SafeDmTheme.type.body, color = c.textSecondary)
            is SettingTrailing.Toggle -> Switch(
                checked = trailing.checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = c.actionPrimary),
            )
            SettingTrailing.None -> Unit
        }
    }
}
