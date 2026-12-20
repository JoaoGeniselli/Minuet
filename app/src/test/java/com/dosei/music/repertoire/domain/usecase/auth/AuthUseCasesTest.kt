package com.dosei.music.repertoire.domain.usecase.auth

import com.dosei.music.repertoire.domain.repository.AuthRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthUseCasesTest {

    private val repository: AuthRepository = mockk(relaxUnitFun = true)

    @Test
    fun `observes the auth state`() = runTest {
        every { repository.isSignedIn() } returns flowOf(true)

        assertEquals(listOf(true), ObserveAuthStateUseCase(repository)().toList())
    }

    @Test
    fun `signs in with a trimmed e-mail and the password as typed`() = runTest {
        coEvery { repository.signIn("ana@exemplo.com", " senha ") } returns Result.success(Unit)

        val result = SignInUseCase(repository)(" ana@exemplo.com ", " senha ")

        assertEquals(Result.success(Unit), result)
    }

    @Test
    fun `sends the password reset to a trimmed e-mail`() = runTest {
        coEvery { repository.sendPasswordReset("ana@exemplo.com") } returns Result.success(Unit)

        val result = SendPasswordResetUseCase(repository)("ana@exemplo.com ")

        assertEquals(Result.success(Unit), result)
    }

    @Test
    fun `signs out`() {
        SignOutUseCase(repository)()

        verify { repository.signOut() }
    }
}
