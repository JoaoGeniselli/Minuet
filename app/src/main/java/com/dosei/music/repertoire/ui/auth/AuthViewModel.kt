package com.dosei.music.repertoire.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosei.music.repertoire.domain.model.AuthError
import com.dosei.music.repertoire.domain.usecase.auth.ObserveAuthStateUseCase
import com.dosei.music.repertoire.domain.usecase.auth.SendPasswordResetUseCase
import com.dosei.music.repertoire.domain.usecase.auth.SignInUseCase
import com.dosei.music.repertoire.domain.usecase.auth.SignOutUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LoginMessage { INVALID_CREDENTIALS, NETWORK_ERROR, UNKNOWN_ERROR, EMAIL_REQUIRED, RESET_SENT }

sealed interface AuthUiState {
    data object Loading : AuthUiState
    data class SignedOut(
        val email: String = "",
        val password: String = "",
        val isBusy: Boolean = false,
        val message: LoginMessage? = null,
    ) : AuthUiState {
        val canSignIn: Boolean get() = !isBusy && email.isNotBlank() && password.isNotEmpty()
    }
    data object SignedIn : AuthUiState
}

sealed interface AuthUiEvent {
    data class EmailChanged(val email: String) : AuthUiEvent
    data class PasswordChanged(val password: String) : AuthUiEvent
    data object SignIn : AuthUiEvent
    data object ForgotPassword : AuthUiEvent
    data object SignOut : AuthUiEvent
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    observeAuthState: ObserveAuthStateUseCase,
    private val signIn: SignInUseCase,
    private val sendPasswordReset: SendPasswordResetUseCase,
    private val signOut: SignOutUseCase,
) : ViewModel() {

    private val form = MutableStateFlow(AuthUiState.SignedOut())

    val uiState: StateFlow<AuthUiState> = combine(
        // The form is forgotten once signed in, so the next sign-out starts from a clean screen.
        observeAuthState().onEach { signedIn -> if (signedIn) form.value = AuthUiState.SignedOut() },
        form,
    ) { signedIn, signedOut -> if (signedIn) AuthUiState.SignedIn else signedOut }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AuthUiState.Loading)

    fun onEvent(event: AuthUiEvent) {
        when (event) {
            is AuthUiEvent.EmailChanged -> form.update { it.copy(email = event.email, message = null) }
            is AuthUiEvent.PasswordChanged -> form.update { it.copy(password = event.password, message = null) }
            AuthUiEvent.SignIn -> submit()
            AuthUiEvent.ForgotPassword -> resetPassword()
            AuthUiEvent.SignOut -> signOut()
        }
    }

    private fun submit() {
        val current = form.value
        if (!current.canSignIn) return
        form.value = current.copy(isBusy = true, message = null)
        viewModelScope.launch {
            signIn(current.email, current.password).onFailure(::showError)
        }
    }

    private fun resetPassword() {
        val current = form.value
        if (current.isBusy) return
        if (current.email.isBlank()) {
            form.value = current.copy(message = LoginMessage.EMAIL_REQUIRED)
            return
        }
        form.value = current.copy(isBusy = true, message = null)
        viewModelScope.launch {
            sendPasswordReset(current.email)
                .onSuccess { form.update { it.copy(isBusy = false, message = LoginMessage.RESET_SENT) } }
                .onFailure(::showError)
        }
    }

    private fun showError(error: Throwable) {
        val message = when (error) {
            is AuthError.InvalidCredentials -> LoginMessage.INVALID_CREDENTIALS
            is AuthError.Network -> LoginMessage.NETWORK_ERROR
            else -> LoginMessage.UNKNOWN_ERROR
        }
        form.update { it.copy(isBusy = false, message = message) }
    }
}
