package com.dosei.music.repertoire.domain.repository

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun isSignedIn(): Flow<Boolean>
    /** Failures carry an [com.dosei.music.repertoire.domain.model.AuthError]. */
    suspend fun signIn(email: String, password: String): Result<Unit>
    suspend fun sendPasswordReset(email: String): Result<Unit>
    fun signOut()
}
