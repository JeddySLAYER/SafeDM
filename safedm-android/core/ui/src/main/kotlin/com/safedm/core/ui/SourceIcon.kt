package com.safedm.core.ui

import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.safedm.core.designsystem.component.SourceAvatar
import com.safedm.core.model.MessageSource

/**
 * Icône réelle de l'application source quand elle est installée ([packageName] non nul),
 * sinon l'initiale sur disque teinté. Décoratif : le nom de la source est lu ailleurs.
 */
@Composable
fun SourceIcon(source: MessageSource, packageName: String?, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val icon: ImageBitmap? = remember(packageName, px) {
        packageName?.let {
            try {
                context.packageManager.getApplicationIcon(it).toBitmap(px, px).asImageBitmap()
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
        }
    }
    if (icon != null) {
        Image(icon, contentDescription = null, modifier = modifier.size(size).clearAndSetSemantics {})
    } else {
        SourceAvatar(source.initial, source.tone, modifier, size)
    }
}
