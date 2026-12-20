package com.dosei.music.repertoire.ui.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun LoginScreen(
    uiState: AuthUiState.SignedOut,
    onEvent: (AuthUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LoginContent(
        uiState = uiState,
        onEmailChange = { onEvent(AuthUiEvent.EmailChanged(it)) },
        onPasswordChange = { onEvent(AuthUiEvent.PasswordChanged(it)) },
        onSignInClick = { onEvent(AuthUiEvent.SignIn) },
        onForgotPasswordClick = { onEvent(AuthUiEvent.ForgotPassword) },
        modifier = modifier,
    )
}
