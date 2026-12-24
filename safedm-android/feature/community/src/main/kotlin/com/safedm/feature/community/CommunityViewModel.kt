package com.safedm.feature.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.CommunityRepository
import com.safedm.core.domain.CommunityTrend
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.safedm.core.domain.TrendsResult
import javax.inject.Inject

sealed interface CommunityUiState {
    data object Loading : CommunityUiState
    data class Content(val trends: List<CommunityTrend>) : CommunityUiState
    data object Offline : CommunityUiState
    data object Failed : CommunityUiState
}

@HiltViewModel
class CommunityViewModel @Inject constructor(private val community: CommunityRepository) : ViewModel() {
    private val _state = MutableStateFlow<CommunityUiState>(CommunityUiState.Loading)
    val state: StateFlow<CommunityUiState> = _state.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    init { load(initial = true) }

    fun refresh() = load(initial = false)

    private fun load(initial: Boolean) {
        if (_refreshing.value) return
        viewModelScope.launch {
            if (!initial) _refreshing.value = true
            val result = community.trends()
            // Une actualisation ratée garde les tendances déjà affichées.
            val keep = _state.value is CommunityUiState.Content && result !is TrendsResult.Ready
            if (!keep) {
                _state.value = when (result) {
                    is TrendsResult.Ready -> CommunityUiState.Content(result.trends)
                    TrendsResult.Offline -> CommunityUiState.Offline
                    TrendsResult.Failed -> CommunityUiState.Failed
                }
            }
            _refreshing.value = false
        }
    }
}
