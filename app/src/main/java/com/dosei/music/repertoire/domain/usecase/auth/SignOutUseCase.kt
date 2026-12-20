package com.dosei.music.repertoire.domain.usecase.auth

import com.dosei.music.repertoire.domain.repository.AuthRepository
import javax.inject.Inject

class SignOutUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    operator fun invoke() = repository.signOut()
}
