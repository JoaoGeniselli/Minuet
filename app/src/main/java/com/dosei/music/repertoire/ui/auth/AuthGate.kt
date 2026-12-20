package com.dosei.music.repertoire.ui.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dosei.music.repertoire.ui.theme.MinuetTheme

/** Shows [content] only to a signed-in user, and the login screen to everyone else. */
@Composable
fun AuthGate(
    modifier: Modifier = Modifier,
    viewModel: AuthViewModel = hiltViewModel(),
    content: @Composable (onSignOut: () -> Unit) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    when (val state = uiState) {
        AuthUiState.Loading -> LoadingContent(modifier)
        is AuthUiState.SignedOut -> LoginScreen(uiState = state, onEvent = viewModel::onEvent, modifier = modifier)
        AuthUiState.SignedIn -> content { viewModel.onEvent(AuthUiEvent.SignOut) }
    }
}

@Composable
private fun LoadingContent(modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxSize()) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    }
}

@Preview
@Composable
private fun LoadingContentPreview() {
    MinuetTheme {
        LoadingContent()
    }
}
