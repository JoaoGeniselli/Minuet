package com.dosei.music.repertoire.data.repository

import com.dosei.music.repertoire.domain.model.AuthError
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthRepositoryImplTest {

    private val auth: FirebaseAuth = mockk()
    private val repository = AuthRepositoryImpl(auth)

    private suspend fun signInFailingWith(error: Exception): Throwable? {
        every { auth.signInWithEmailAndPassword(any(), any()) } returns Tasks.forException<AuthResult>(error)
        return repository.signIn("ana@exemplo.com", "senha").exceptionOrNull()
    }

    @Test
    fun `maps rejected credentials and users`() = runTest {
        val wrongPassword = signInFailingWith(mockk<FirebaseAuthInvalidCredentialsException>())
        val disabledUser = signInFailingWith(mockk<FirebaseAuthInvalidUserException>())

        assertTrue(wrongPassword is AuthError.InvalidCredentials)
        assertTrue(disabledUser is AuthError.InvalidCredentials)
    }

    @Test
    fun `maps network and unexpected failures`() = runTest {
        assertTrue(signInFailingWith(mockk<FirebaseNetworkException>()) is AuthError.Network)
        assertTrue(signInFailingWith(IllegalStateException()) is AuthError.Unknown)
    }

    @Test
    fun `succeeds when the password reset is sent`() = runTest {
        every { auth.sendPasswordResetEmail("ana@exemplo.com") } returns Tasks.forResult<Void>(null)

        assertTrue(repository.sendPasswordReset("ana@exemplo.com").isSuccess)
    }
}
