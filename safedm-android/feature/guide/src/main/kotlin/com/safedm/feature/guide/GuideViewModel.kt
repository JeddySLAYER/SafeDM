package com.safedm.feature.guide

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.GuideProgress
import com.safedm.core.domain.GuideProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
internal class GuideViewModel @Inject constructor(private val repository: GuideProgressRepository) : ViewModel() {
    val progress: StateFlow<GuideProgress> = repository.progress.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GuideProgress())

    fun lessonDone(id: String) {
        viewModelScope.launch { repository.markLessonDone(id) }
    }
}
