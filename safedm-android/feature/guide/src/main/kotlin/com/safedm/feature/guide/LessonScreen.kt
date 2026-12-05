package com.safedm.feature.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.ChatBubble
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.RuleRow
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.SectionHeader
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.ui.icon

@Composable
internal fun LessonRoute(lessonId: String, onBack: () -> Unit, onPractice: () -> Unit) {
    val lesson = GuideContent.lessons.firstOrNull { it.id == lessonId } ?: GuideContent.lessons.first()
    LessonScreen(lesson, onBack, onPractice)
}

/** Une leçon courte : le piège, un exemple réel, les signes, puis l'entraînement. */
@Composable
internal fun LessonScreen(lesson: Lesson, onBack: () -> Unit, onPractice: () -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        SafeDmTopBar(stringResource(R.string.guide_title), Modifier.statusBarsPadding(), onNavigate = onBack)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.lg),
        ) {
            Text(stringResource(R.string.lesson_read_time, lesson.minutes), style = SafeDmTheme.type.caption, color = c.textSecondary)
            DisplayTitle(lesson.title + ".", style = SafeDmTheme.type.headline)
            if (lesson.intro.isNotEmpty()) Text(lesson.intro, style = SafeDmTheme.type.bodyLarge.copy(lineHeight = SafeDmTheme.type.headline.lineHeight * 0.8f), color = c.textBody)
            if (lesson.example.isNotEmpty()) ChatBubble(lesson.example)
            if (lesson.signs.isNotEmpty()) {
                Column {
                    SectionHeader(stringResource(R.string.lesson_signs))
                    lesson.signs.forEachIndexed { i, s -> RuleRow(s.title, text = s.text, icon = s.kind.icon, showRule = i > 0) }
                }
            }
        }
        BottomActionBar { SafeDmButton(stringResource(R.string.lesson_practice), onPractice, variant = ButtonVariant.Ink, leadingIcon = SafeDmIcons.Play) }
    }
}

@Preview(widthDp = 390, heightDp = 1000)
@Composable
private fun LessonPreview() = SafeDmTheme { LessonScreen(GuideContent.lessons.first(), {}, {}) }
