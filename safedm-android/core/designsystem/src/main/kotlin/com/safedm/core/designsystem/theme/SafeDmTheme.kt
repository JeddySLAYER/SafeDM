package com.safedm.core.designsystem.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.safedm.core.designsystem.token.LightSafeDmColors
import com.safedm.core.designsystem.token.SafeDmColors
import com.safedm.core.designsystem.token.SafeDmTypography
import com.safedm.core.designsystem.token.ShapeTokens

val LocalSafeDmColors = staticCompositionLocalOf<SafeDmColors> { error("SafeDmTheme absent") }
val LocalSafeDmTypography = staticCompositionLocalOf { SafeDmTypography() }

/** Accès aux rôles : `SafeDmTheme.colors.textPrimary`, `SafeDmTheme.type.display`. */
object SafeDmTheme {
    val colors: SafeDmColors
        @Composable @ReadOnlyComposable get() = LocalSafeDmColors.current
    val type: SafeDmTypography
        @Composable @ReadOnlyComposable get() = LocalSafeDmTypography.current
}

/**
 * Thème racine. Les composants Material 3 standards (Switch, TextField, Checkbox…)
 * héritent de la marque via [toMaterialColorScheme]. Pas de thème sombre en v1 (DESIGN.md).
 */
@Composable
fun SafeDmTheme(content: @Composable () -> Unit) {
    val colors = LightSafeDmColors
    val type = SafeDmTypography()
    CompositionLocalProvider(
        LocalSafeDmColors provides colors,
        LocalSafeDmTypography provides type,
    ) {
        MaterialTheme(
            colorScheme = colors.toMaterialColorScheme(),
            typography = type.toMaterialTypography(),
            shapes = Shapes(
                extraSmall = ShapeTokens.small,
                small = ShapeTokens.medium,
                medium = ShapeTokens.field,
                large = ShapeTokens.card,
                extraLarge = ShapeTokens.panel,
            ),
        ) {
            CompositionLocalProvider(LocalIndication provides ripple(), content = content)
        }
    }
}

/** Niveau 3 : projection des rôles SafeDM sur le schéma Material 3. */
internal fun SafeDmColors.toMaterialColorScheme(): ColorScheme = lightColorScheme(
    primary = actionPrimary,
    onPrimary = onActionPrimary,
    primaryContainer = fieldHero,
    onPrimaryContainer = textPrimary,
    secondary = actionInk,
    onSecondary = onActionInk,
    secondaryContainer = selectionIndicator,
    onSecondaryContainer = textPrimary,
    tertiary = actionPrimary,
    onTertiary = onActionPrimary,
    background = background,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = surfaceMist,
    onSurfaceVariant = textBody,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surfaceMist,
    surfaceContainerHigh = surfaceMist,
    surfaceContainerHighest = fieldHero,
    surfaceTint = surface,
    outline = textSecondary,
    outlineVariant = rule,
    error = severity.critical.badge,
    onError = severity.critical.onBadge,
    errorContainer = severity.critical.field,
    onErrorContainer = severity.critical.onField,
    scrim = scrim,
)

internal fun SafeDmTypography.toMaterialTypography(): Typography = Typography(
    displayLarge = displayLarge,
    displayMedium = display,
    displaySmall = display,
    headlineLarge = headline,
    headlineMedium = headline,
    headlineSmall = title,
    titleLarge = topBar,
    titleMedium = section,
    titleSmall = itemTitle,
    bodyLarge = bodyLarge,
    bodyMedium = body,
    bodySmall = caption,
    labelLarge = label,
    labelMedium = labelSmall,
    labelSmall = badge,
)
