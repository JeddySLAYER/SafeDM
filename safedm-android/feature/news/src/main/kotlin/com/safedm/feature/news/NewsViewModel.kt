package com.safedm.feature.news

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.safedm.core.domain.NewsRepository
import com.safedm.core.domain.NewsSync
import com.safedm.core.model.Bulletin
import com.safedm.feature.news.navigation.NewsDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class NewsProblem { OFFLINE, SERVER }

data class NewsUiState(val loading: Boolean = true, val items: List<Bulletin> = emptyList())

@HiltViewModel
class NewsViewModel @Inject constructor(private val news: NewsRepository) : ViewModel() {
    val state: StateFlow<NewsUiState> = news.observe()
        .map { NewsUiState(loading = false, items = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NewsUiState())

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /** Dernière synchronisation ratée, et pourquoi : la liste gardée sur le téléphone reste affichée. */
    private val _problem = MutableStateFlow<NewsProblem?>(null)
    val problem: StateFlow<NewsProblem?> = _problem.asStateFlow()

    init { refresh() }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            _problem.value = when (news.refresh()) {
                is NewsSync.Done -> null
                NewsSync.Offline -> NewsProblem.OFFLINE
                NewsSync.Failed -> NewsProblem.SERVER
            }
            _refreshing.value = false
        }
    }
}

@HiltViewModel
class NewsDetailViewModel @Inject constructor(savedState: SavedStateHandle, private val news: NewsRepository) : ViewModel() {
    private val id = savedState.toRoute<NewsDetailRoute>().bulletinId

    /** Absent : pas encore synchronisé (ouvert depuis une notification) ou retiré par l'équipe. */
    val bulletin: StateFlow<Bulletin?> = news.observe(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { news.markRead(id) }
    }
}
