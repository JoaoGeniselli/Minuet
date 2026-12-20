package com.dosei.music.repertoire.data.repository

import com.dosei.music.repertoire.domain.model.AuthError
import com.dosei.music.repertoire.domain.repository.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

class AuthRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
) : AuthRepository {

    override fun isSignedIn(): Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser != null) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun signIn(email: String, password: String): Result<Unit> = request {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = request {
        auth.sendPasswordResetEmail(email).await()
    }

    override fun signOut() = auth.signOut()

    private suspend fun request(block: suspend () -> Unit): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error.toAuthError())
    }

    private fun Exception.toAuthError(): AuthError = when (this) {
        is FirebaseNetworkException -> AuthError.Network()
        // Wrong password, unknown, disabled or malformed e-mail.
        is FirebaseAuthInvalidCredentialsException, is FirebaseAuthInvalidUserException -> AuthError.InvalidCredentials()
        else -> AuthError.Unknown()
    }
}
