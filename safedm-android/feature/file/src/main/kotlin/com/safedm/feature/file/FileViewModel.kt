package com.safedm.feature.file

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.safedm.core.domain.FileInspection
import com.safedm.core.domain.FileInspector
import com.safedm.core.domain.FileReport
import com.safedm.core.domain.FileReputationRepository
import com.safedm.core.domain.UserPreferencesRepository
import com.safedm.core.ui.OnlineCheckState
import com.safedm.core.ui.toCheckState
import com.safedm.feature.file.navigation.FileRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

internal sealed interface FileUiState {
    data object Loading : FileUiState
    data class Done(val report: FileReport) : FileUiState
    data object Unreadable : FileUiState
    data class TooLarge(val limitBytes: Long) : FileUiState
}

@HiltViewModel
internal class FileViewModel @Inject constructor(
    savedState: SavedStateHandle,
    inspector: FileInspector,
    private val reputation: FileReputationRepository,
    prefs: UserPreferencesRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<FileUiState>(FileUiState.Loading)
    val state: StateFlow<FileUiState> = _state
    private val _online = MutableStateFlow<OnlineCheckState>(OnlineCheckState.Idle)
    val online: StateFlow<OnlineCheckState> = _online

    init {
        val uri = savedState.toRoute<FileRoute>().uri
        viewModelScope.launch {
            _state.value = when (val r = inspector.inspect(uri)) {
                is FileInspection.Done -> FileUiState.Done(r.report)
                FileInspection.Unreadable -> FileUiState.Unreadable
                is FileInspection.TooLarge -> FileUiState.TooLarge(r.limitBytes)
            }
            if (prefs.preferences.first().onlineCheck) checkOnline()
        }
    }

    /** Envoie l'empreinte (jamais le fichier), sur demande ou si « Vérification en ligne » est activée. */
    fun checkOnline() {
        val report = (_state.value as? FileUiState.Done)?.report ?: return
        if (_online.value == OnlineCheckState.Checking) return
        _online.value = OnlineCheckState.Checking
        viewModelScope.launch { _online.value = reputation.check(report.sha256, report.sizeBytes).toCheckState() }
    }
}
