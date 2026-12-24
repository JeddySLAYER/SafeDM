package com.safedm.feature.verify

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTextField
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import kotlinx.coroutines.launch

private val UrlPattern = Regex("""(https?://\S+|\b[\w-]+(\.[\w-]+)+/\S*)""", RegexOption.IGNORE_CASE)

/** Compte les liens repérés dans le texte collé (indice affiché sous le champ). */
internal fun countLinks(text: String): Int = UrlPattern.findAll(text).count()

@Composable
internal fun VerifySheetRoute(
    prefill: String,
    onDismiss: () -> Unit,
    onCheck: (String) -> Unit,
    onScanQr: () -> Unit,
    onPickFile: (() -> Unit)?,
) {
    var text by rememberSaveable { mutableStateOf(prefill) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    VerifySheet(
        text = text,
        onTextChange = { text = it },
        onPaste = {
            scope.launch {
                clipboard.getClipEntry()?.clipData?.getItemAt(0)?.text?.toString()?.let { text = it }
            }
        },
        onDismiss = onDismiss,
        onCheck = { onCheck(text) },
        onScanQr = onScanQr,
        onPickFile = onPickFile,
    )
}

/** Feuille de vérification : un champ, une action principale, deux alternatives. */
@Composable
internal fun VerifySheet(
    text: String,
    onTextChange: (String) -> Unit,
    onPaste: () -> Unit,
    onDismiss: () -> Unit,
    onCheck: () -> Unit,
    onScanQr: () -> Unit,
    onPickFile: (() -> Unit)?,
) {
    val c = SafeDmTheme.colors
    val links = remember(text) { countLinks(text) }
    val sheetLabel = stringResource(R.string.verify_sheet_label)
    Box(
        Modifier
            .fillMaxSize()
            .background(c.scrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.surface, ShapeTokens.sheet)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .semantics { paneTitle = sheetLabel }
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = SpacingTokens.screen, vertical = SpacingTokens.md),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.lg),
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(32.dp)
                    .height(4.dp)
                    .background(c.rule, ShapeTokens.pill),
            )
            DisplayTitle(stringResource(R.string.verify_title), style = SafeDmTheme.type.headline)
            SafeDmTextField(
                value = text,
                onValueChange = onTextChange,
                label = stringResource(R.string.verify_field_label),
                placeholder = stringResource(R.string.verify_field_placeholder),
                singleLine = false,
                minLines = 4,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (links > 0) {
                    Icon(SafeDmIcons.Link, null, Modifier.size(SizeTokens.iconTiny), tint = c.textBody)
                    Text(
                        pluralStringResource(R.plurals.verify_links_found, links, links),
                        Modifier.padding(start = SpacingTokens.xs),
                        style = SafeDmTheme.type.caption,
                        color = c.textBody,
                    )
                }
                Box(Modifier.weight(1f))
                SafeDmButton(stringResource(R.string.verify_paste), onPaste, variant = ButtonVariant.Tonal, leadingIcon = SafeDmIcons.Paste, fullWidth = false, small = true)
            }
            SafeDmButton(stringResource(R.string.verify_action), onCheck, enabled = text.isNotBlank())
            Row(horizontalArrangement = Arrangement.spacedBy(SpacingTokens.sm)) {
                SafeDmButton(stringResource(R.string.verify_scan_qr), onScanQr, Modifier.weight(1f), variant = ButtonVariant.Tonal, leadingIcon = SafeDmIcons.QrCode, small = true)
                onPickFile?.let { SafeDmButton(stringResource(R.string.verify_file), it, Modifier.weight(1f), variant = ButtonVariant.Tonal, leadingIcon = SafeDmIcons.File, small = true) }
            }
            InfoNote(stringResource(R.string.verify_local_note), icon = SafeDmIcons.Lock, plain = true)
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun VerifySheetPreview() = SafeDmTheme {
    VerifySheet("Félicitations ! Vous avez gagné 500 000 FCFA. Réclamez avant ce soir : bit.ly/gain-tg", {}, {}, {}, {}, {}, {})
}
