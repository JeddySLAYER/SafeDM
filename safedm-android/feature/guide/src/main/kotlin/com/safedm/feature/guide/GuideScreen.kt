package com.safedm.feature.guide

import com.safedm.core.ui.bottomBarInset
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.HeroField
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.ScreenTitle
import com.safedm.core.designsystem.component.SectionHeader
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.ShapeTokens
import com.safedm.core.designsystem.token.SizeTokens
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import androidx.compose.ui.draw.clip

internal val LessonIcon.vector: ImageVector
    get() = when (this) {
        LessonIcon.MONEY -> SafeDmIcons.Money
        LessonIcon.CONTEST -> SafeDmIcons.Sparkle
        LessonIcon.PERSON -> SafeDmIcons.User
        LessonIcon.LINK -> SafeDmIcons.Link
    }

@Composable
internal fun GuideRoute(onPlay: () -> Unit, onOpenLesson: (String) -> Unit, viewModel: GuideViewModel = hiltViewModel()) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    GuideScreen(streakDays = progress.streakDays, doneLessons = progress.doneLessons, onPlay = onPlay, onOpenLesson = onOpenLesson)
}

/** Guide : l'entraînement d'abord (la pratique bat les conseils), puis les pièges courants. */
@Composable
internal fun GuideScreen(streakDays: Int, doneLessons: Set<String>, onPlay: () -> Unit, onOpenLesson: (String) -> Unit) {
    val c = SafeDmTheme.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(c.background)
            .bottomBarInset()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenTitle(stringResource(R.string.guide_title))
        HeroField(
            Modifier
                .padding(horizontal = SpacingTokens.screen)
                .clip(ShapeTokens.panel),
            contentPadding = PaddingValues(SpacingTokens.xl),
            verticalSpacing = SpacingTokens.md,
        ) {
            DisplayTitle(stringResource(R.string.guide_challenge_title), style = SafeDmTheme.type.title)
            Text(stringResource(R.string.guide_challenge_body), style = SafeDmTheme.type.body, color = c.textPrimary)
            SafeDmButton(stringResource(R.string.guide_challenge_play), onPlay, variant = ButtonVariant.Ink, leadingIcon = SafeDmIcons.Play)
            if (streakDays > 0) {
                Text(pluralStringResource(R.plurals.guide_streak, streakDays, streakDays), style = SafeDmTheme.type.labelSmall, color = c.textPrimary)
            }
        }
        Column(Modifier.padding(horizontal = SpacingTokens.screen, vertical = SpacingTokens.lg)) {
            SectionHeader(stringResource(R.string.guide_traps))
            GuideContent.lessons.forEachIndexed { i, lesson ->
                RuleRow(
                    lesson.title,
                    text = lesson.meta,
                    icon = lesson.icon.vector,
                    showRule = i > 0,
                    onClick = { onOpenLesson(lesson.id) },
                ) {
                    if (lesson.id in doneLessons) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(SafeDmIcons.Check, null, Modifier.size(SizeTokens.iconTiny), tint = c.severity.safe.badge)
                            Text(stringResource(R.string.guide_done), style = SafeDmTheme.type.caption, color = c.severity.safe.badge)
                        }
                    } else {
                        Icon(SafeDmIcons.ChevronRight, null, Modifier.size(SizeTokens.iconSmall), tint = c.textSecondary)
                    }
                }
            }
            Spacer(Modifier.height(SpacingTokens.md))
            RuleRow(
                stringResource(R.string.guide_scammed_title),
                text = stringResource(R.string.guide_scammed_text),
                icon = SafeDmIcons.Help,
                tone = Tone.Critical,
                onClick = { onOpenLesson("scammed") },
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun GuidePreview() = SafeDmTheme { GuideScreen(4, setOf("mobile-money"), {}, {}) }
