package com.safedm.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.AuthRepository
import com.safedm.core.domain.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LaunchState {
    data object Loading : LaunchState
    data class Ready(val onboardingDone: Boolean) : LaunchState
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val prefs: UserPreferencesRepository,
    auth: AuthRepository,
) : ViewModel() {
    init {
        viewModelScope.launch { auth.reconcileSession() }
    }

    val launch: StateFlow<LaunchState> = prefs.preferences
        .map { LaunchState.Ready(it.onboardingDone) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, LaunchState.Loading)

    fun finishOnboarding(then: () -> Unit) {
        viewModelScope.launch {
            prefs.setOnboardingDone(true)
            then()
        }
    }
}
