package com.dosei.music.repertoire.domain.usecase.auth

import com.dosei.music.repertoire.domain.repository.AuthRepository
import javax.inject.Inject

class SignInUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    suspend operator fun invoke(email: String, password: String): Result<Unit> = repository.signIn(email.trim(), password)
}
