package com.dosei.music.repertoire.domain.usecase.auth

import com.dosei.music.repertoire.domain.repository.AuthRepository
import javax.inject.Inject

class SendPasswordResetUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(email: String): Result<Unit> = repository.sendPasswordReset(email.trim())
}
