package com.safedm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.designsystem.token.colors

/** Champ de saisie : libellé visible au-dessus (jamais seulement un placeholder), pilule. */
@Composable
fun SafeDmTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    placeholder: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minLines: Int = 1,
    error: String? = null,
) {
    val c = SafeDmTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
        Text(label, style = SafeDmTheme.type.labelSmall, color = c.textPrimary)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = SafeDmTheme.type.bodyLarge.copy(color = c.textPrimary),
            leadingIcon = leadingIcon?.let { { Icon(it, null, tint = c.textSecondary) } },
            placeholder = placeholder?.let { { Text(it, style = SafeDmTheme.type.bodyLarge, color = c.textSecondary) } },
            singleLine = singleLine,
            minLines = minLines,
            isError = error != null,
            supportingText = error?.let { { Text(it, color = c.severity.critical.badge) } },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            shape = if (singleLine) ShapeTokens.pill else ShapeTokens.field,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = c.focus,
                unfocusedBorderColor = c.textDisabled,
                cursorColor = c.actionPrimary,
            ),
        )
    }
}

/** Option exclusive dans une pilule brume (type d'arnaque). La pilule entière est la cible. */
@Composable
fun RadioOption(text: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier) {
    val c = SafeDmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(ShapeTokens.pill)
            .background(if (selected) c.fieldHero else c.surfaceMist)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = SpacingTokens.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.xs),
    ) {
        RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = c.actionPrimary, unselectedColor = c.textSecondary))
        Text(text, Modifier.padding(start = SpacingTokens.xs), style = SafeDmTheme.type.labelSmall, color = c.textPrimary)
    }
}

/**
 * Ligne à cocher (applications à protéger). [warning] s'affiche en ambre sous le titre
 * pour une protection partielle (« Android cache souvent le contenu »).
 */
@Composable
fun CheckRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    warning: String? = null,
    leading: (@Composable () -> Unit)? = null,
    showRule: Boolean = true,
) {
    val c = SafeDmTheme.colors
    Column(modifier.fillMaxWidth()) {
        if (showRule) Rule()
        Row(
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
                .heightIn(min = SizeTokens.minTouch)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = SafeDmTheme.type.itemTitle, color = c.textPrimary)
                if (subtitle != null) Text(subtitle, style = SafeDmTheme.type.bodySmall, color = c.textSecondary)
                if (warning != null) Text(warning, style = SafeDmTheme.type.bodySmall, color = c.severity.caution.badge)
            }
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(checkedColor = c.actionPrimary, uncheckedColor = c.textSecondary),
            )
        }
    }
}

/** Encadré d'information brume avec icône (« Modifiable à tout moment », astuce, rappel). */
@Composable
fun InfoNote(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    title: String? = null,
    tone: Tone = Tone.Neutral,
    plain: Boolean = false,
) {
    val c = SafeDmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .then(if (plain) Modifier else Modifier.background(c.surfaceMist, ShapeTokens.field).padding(SpacingTokens.lg)),
        horizontalArrangement = Arrangement.spacedBy(SpacingTokens.md),
        verticalAlignment = Alignment.Top,
    ) {
        if (icon != null) {
            Icon(
                icon,
                null,
                Modifier.padding(top = 1.dp).then(Modifier.heightIn(max = SizeTokens.iconSmall)),
                tint = if (tone == Tone.Neutral) c.textSecondary else tone.colors().badge,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SpacingTokens.xs)) {
            if (title != null) Text(title, style = SafeDmTheme.type.labelSmall, color = c.textPrimary)
            Text(text, style = SafeDmTheme.type.body, color = if (plain) c.textSecondary else c.textBody)
        }
    }
}
