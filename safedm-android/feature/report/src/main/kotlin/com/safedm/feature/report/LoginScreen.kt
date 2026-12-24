package com.safedm.feature.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.safedm.core.designsystem.component.BottomActionBar
import com.safedm.core.designsystem.component.ButtonVariant
import com.safedm.core.designsystem.component.DisplayTitle
import com.safedm.core.designsystem.component.InfoNote
import com.safedm.core.designsystem.component.LogoVariant
import com.safedm.core.designsystem.component.SafeDmButton
import com.safedm.core.designsystem.component.SafeDmLogo
import com.safedm.core.designsystem.component.SafeDmTextField
import com.safedm.core.designsystem.component.SafeDmTopBar
import com.safedm.core.designsystem.component.TopBarNavigation
import com.safedm.core.designsystem.icon.SafeDmIcons
import com.safedm.core.designsystem.theme.SafeDmTheme
import com.safedm.core.designsystem.token.SpacingTokens
import com.safedm.core.designsystem.token.Tone
import com.safedm.core.domain.AuthResult

private val UsernamePattern = Regex("^[A-Za-z0-9_]{3,64}$")

@Composable
internal fun LoginRoute(onClose: () -> Unit, onSignedIn: () -> Unit, viewModel: LoginViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnSignedIn by rememberUpdatedState(onSignedIn)
    LaunchedEffect(viewModel) { viewModel.signedIn.collect { latestOnSignedIn() } }
    LoginScreen(state, onClose, viewModel::submit, viewModel::toggleMode, viewModel::clearError)
}

/** Compte facultatif : identifiant SafeDM, ou e-mail quand la connexion Firebase est configurée. */
@Composable
internal fun LoginScreen(
    state: LoginUiState,
    onClose: () -> Unit,
    onSubmit: (identifier: String, password: String) -> Unit,
    onToggleMode: () -> Unit,
    onEdit: () -> Unit,
) {
    val c = SafeDmTheme.colors
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    val idTrimmed = identifier.trim()
    val idValid = when {
        state.creating -> UsernamePattern.matches(idTrimmed)
        state.emailAllowed && '@' in idTrimmed -> idTrimmed.length >= 5
        else -> idTrimmed.length >= 3
    }
    val passwordValid = if (state.creating) password.length >= 8 else password.isNotEmpty()
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        showErrors = true
        keyboard?.hide()
        if (idValid && passwordValid) onSubmit(idTrimmed, password)
    }
    Column(Modifier.fillMaxSize().background(c.background).imePadding()) {
        SafeDmTopBar("", Modifier.statusBarsPadding(), navigation = TopBarNavigation.Close, navigationLabel = stringResource(R.string.login_close), onNavigate = onClose)
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SpacingTokens.screen),
            verticalArrangement = Arrangement.spacedBy(SpacingTokens.lg),
        ) {
            SafeDmLogo(variant = LogoVariant.Icon, height = 64.dp, decorative = true)
            DisplayTitle(stringResource(if (state.creating) R.string.register_title else R.string.login_title), style = SafeDmTheme.type.headline)
            Text(stringResource(R.string.login_body), style = SafeDmTheme.type.body, color = c.textBody)
            // Au-dessus des champs : reste visible quand le clavier est ouvert.
            state.error?.let { InfoNote(stringResource(it.messageRes()), icon = SafeDmIcons.Info, tone = Tone.Caution) }
            SafeDmTextField(
                identifier,
                {
                    identifier = it
                    onEdit()
                },
                stringResource(if (state.emailAllowed && !state.creating) R.string.login_identifier_or_email else R.string.login_identifier),
                leadingIcon = SafeDmIcons.User,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (state.emailAllowed && !state.creating) KeyboardType.Email else KeyboardType.Ascii,
                    imeAction = ImeAction.Next,
                    autoCorrectEnabled = false,
                ),
                error = if (showErrors && !idValid) stringResource(if (state.creating) R.string.register_identifier_rule else R.string.login_identifier_invalid) else null,
            )
            SafeDmTextField(
                password,
                {
                    password = it
                    onEdit()
                },
                stringResource(R.string.login_password),
                leadingIcon = SafeDmIcons.Lock,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                visualTransformation = PasswordVisualTransformation(),
                error = if (showErrors && !passwordValid && state.creating) stringResource(R.string.register_password_rule) else null,
            )
        }
        BottomActionBar {
            SafeDmButton(stringResource(if (state.creating) R.string.register_submit else R.string.login_submit), submit, loading = state.loading)
            SafeDmButton(stringResource(if (state.creating) R.string.register_have_account else R.string.login_create), onToggleMode, variant = ButtonVariant.Text)
        }
    }
}

private fun AuthResult.messageRes() = when (this) {
    AuthResult.InvalidCredentials -> R.string.auth_error_credentials
    AuthResult.NameTaken -> R.string.auth_error_taken
    AuthResult.InvalidName -> R.string.register_identifier_rule
    AuthResult.RateLimited -> R.string.auth_error_rate
    AuthResult.Offline -> R.string.auth_error_offline
    AuthResult.ServerError, AuthResult.Success -> R.string.auth_error_server
}

@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun LoginPreview() = SafeDmTheme { LoginScreen(LoginUiState(error = AuthResult.InvalidCredentials), {}, { _, _ -> }, {}, {}) }
