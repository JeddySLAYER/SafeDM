package com.safedm.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.domain.LegalDocument
import com.safedm.core.domain.LegalRepository
import com.safedm.feature.settings.navigation.LegalRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LegalUiState {
    data object Loading : LegalUiState
    data class Loaded(val document: LegalDocument) : LegalUiState
    data object Unavailable : LegalUiState
}

@HiltViewModel
class LegalViewModel @Inject constructor(savedState: SavedStateHandle, private val legal: LegalRepository) : ViewModel() {
    private val slug = savedState.toRoute<LegalRoute>().slug
    private val _state = MutableStateFlow<LegalUiState>(LegalUiState.Loading)
    val state: StateFlow<LegalUiState> = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = LegalUiState.Loading
        viewModelScope.launch { _state.value = legal.document(slug)?.let(LegalUiState::Loaded) ?: LegalUiState.Unavailable }
    }
}

@Composable
internal fun LegalRoute(onBack: () -> Unit, viewModel: LegalViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LegalScreen(state, onBack, viewModel::load)
}

/** Conditions ou confidentialité, servies par le serveur pour rester à jour sans nouvelle version. */
@Composable
internal fun LegalScreen(state: LegalUiState, onBack: () -> Unit, onRetry: () -> Unit) {
    val c = SafeDmTheme.colors
    Column(Modifier.fillMaxSize().background(c.background)) {
        SafeDmTopBar("", Modifier.statusBarsPadding(), onNavigate = onBack)
        when (state) {
            LegalUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = c.textPrimary)
            }
            LegalUiState.Unavailable -> Column(
                Modifier.padding(SpacingTokens.screen),
                verticalArrangement = Arrangement.spacedBy(SpacingTokens.md),
            ) {
                InfoNote(stringResource(R.string.legal_unavailable), icon = SafeDmIcons.Wifi, tone = Tone.Caution)
                SafeDmButton(stringResource(R.string.legal_retry), onRetry, variant = ButtonVariant.Outline)
            }
            is LegalUiState.Loaded -> Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = SpacingTokens.screen)
                    .navigationBarsPadding()
                    .padding(bottom = SpacingTokens.xxl),
                verticalArrangement = Arrangement.spacedBy(SpacingTokens.lg),
            ) {
                DisplayTitle(state.document.title, style = SafeDmTheme.type.headline)
                Text(state.document.body, style = SafeDmTheme.type.body, color = c.textBody)
                Text(stringResource(R.string.legal_version, state.document.version), style = SafeDmTheme.type.caption, color = c.textSecondary)
            }
        }
    }
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun LegalPreview() = SafeDmTheme {
    LegalScreen(LegalUiState.Loaded(LegalDocument("privacy", "Confidentialité", "Le texte de vos messages reste sur votre téléphone.", 1)), {}, {})
}
