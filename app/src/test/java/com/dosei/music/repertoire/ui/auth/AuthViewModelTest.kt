package com.dosei.music.repertoire.ui.auth

import com.dosei.music.repertoire.domain.model.AuthError
import com.dosei.music.repertoire.domain.usecase.auth.ObserveAuthStateUseCase
import com.dosei.music.repertoire.domain.usecase.auth.SendPasswordResetUseCase
import com.dosei.music.repertoire.domain.usecase.auth.SignInUseCase
import com.dosei.music.repertoire.domain.usecase.auth.SignOutUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val observeAuthState: ObserveAuthStateUseCase = mockk()
    private val signIn: SignInUseCase = mockk()
    private val sendPasswordReset: SendPasswordResetUseCase = mockk()
    private val signOut: SignOutUseCase = mockk(relaxed = true)
    private val isSignedIn = MutableStateFlow(false)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { observeAuthState() } returns isSignedIn
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel() = AuthViewModel(observeAuthState, signIn, sendPasswordReset, signOut)

    @Test
    fun `is loading until the auth state is known`() = runTest {
        every { observeAuthState() } returns emptyFlow()

        assertEquals(AuthUiState.Loading, viewModel().uiState.value)
    }

    @Test
    fun `follows the auth state`() = runTest {
        val viewModel = viewModel()
        assertEquals(AuthUiState.SignedOut(), viewModel.uiState.value)

        isSignedIn.value = true

        assertEquals(AuthUiState.SignedIn, viewModel.uiState.value)
    }

    private fun filledViewModel() = viewModel().apply {
        onEvent(AuthUiEvent.EmailChanged("ana@exemplo.com"))
        onEvent(AuthUiEvent.PasswordChanged("senha"))
    }

    private fun AuthViewModel.form() = uiState.value as AuthUiState.SignedOut

    @Test
    fun `does not sign in with an empty form`() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(AuthUiEvent.SignIn)

        assertEquals(AuthUiState.SignedOut(), viewModel.uiState.value)
        coVerify(exactly = 0) { signIn(any(), any()) }
    }

    @Test
    fun `is busy while signing in and ignores a second submit`() = runTest {
        coEvery { signIn(any(), any()) } coAnswers { awaitCancellation() }
        val viewModel = filledViewModel()

        viewModel.onEvent(AuthUiEvent.SignIn)
        viewModel.onEvent(AuthUiEvent.SignIn)

        assertEquals(true, viewModel.form().isBusy)
        coVerify(exactly = 1) { signIn("ana@exemplo.com", "senha") }
    }

    @Test
    fun `shows why signing in failed and clears it on typing`() = runTest {
        coEvery { signIn(any(), any()) } returns Result.failure(AuthError.InvalidCredentials())
        val viewModel = filledViewModel()

        viewModel.onEvent(AuthUiEvent.SignIn)
        assertEquals(LoginMessage.INVALID_CREDENTIALS, viewModel.form().message)
        assertEquals(false, viewModel.form().isBusy)

        viewModel.onEvent(AuthUiEvent.PasswordChanged("outra"))
        assertEquals(null, viewModel.form().message)
    }

    @Test
    fun `asks for the e-mail before resetting the password`() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(AuthUiEvent.ForgotPassword)

        assertEquals(LoginMessage.EMAIL_REQUIRED, viewModel.form().message)
    }

    @Test
    fun `confirms the password reset`() = runTest {
        coEvery { sendPasswordReset("ana@exemplo.com") } returns Result.success(Unit)
        val viewModel = filledViewModel()

        viewModel.onEvent(AuthUiEvent.ForgotPassword)

        assertEquals(LoginMessage.RESET_SENT, viewModel.form().message)
    }

    @Test
    fun `shows a network error on password reset`() = runTest {
        coEvery { sendPasswordReset(any()) } returns Result.failure(AuthError.Network())
        val viewModel = filledViewModel()

        viewModel.onEvent(AuthUiEvent.ForgotPassword)

        assertEquals(LoginMessage.NETWORK_ERROR, viewModel.form().message)
    }

    @Test
    fun `returns to a clean login screen after signing in and out`() = runTest {
        coEvery { signIn(any(), any()) } answers {
            isSignedIn.value = true
            Result.success(Unit)
        }
        val viewModel = filledViewModel()

        viewModel.onEvent(AuthUiEvent.SignIn)
        assertEquals(AuthUiState.SignedIn, viewModel.uiState.value)
        isSignedIn.value = false

        assertEquals(AuthUiState.SignedOut(), viewModel.uiState.value)
    }

    @Test
    fun `signs out`() = runTest {
        viewModel().onEvent(AuthUiEvent.SignOut)

        verify { signOut() }
    }
}
