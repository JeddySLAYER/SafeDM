package com.safedm.feature.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.safedm.core.domain.AuthRepository
import com.safedm.core.domain.AuthResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    /** Faux : connexion. Vrai : création de compte. */
    val creating: Boolean = false,
    val emailAllowed: Boolean = false,
    val loading: Boolean = false,
    val error: AuthResult? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginUiState(emailAllowed = auth.emailSignInAvailable))
    val state: StateFlow<LoginUiState> = _state.asStateFlow()
    private val done = Channel<Unit>(Channel.BUFFERED)
    val signedIn = done.receiveAsFlow()

    fun toggleMode() = _state.update { it.copy(creating = !it.creating, error = null) }

    fun clearError() = _state.update { it.copy(error = null) }

    fun submit(identifier: String, password: String) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val result = if (_state.value.creating) auth.register(identifier, password) else auth.signIn(identifier, password)
            _state.update { it.copy(loading = false, error = result.takeUnless { r -> r == AuthResult.Success }) }
            if (result == AuthResult.Success) done.send(Unit)
        }
    }
}
