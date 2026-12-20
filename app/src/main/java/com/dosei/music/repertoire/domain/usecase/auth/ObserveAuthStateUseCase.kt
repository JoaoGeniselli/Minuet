package com.dosei.music.repertoire.domain.usecase.auth

import com.dosei.music.repertoire.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveAuthStateUseCase @Inject constructor(
    private val repository: AuthRepository,
) {
    operator fun invoke(): Flow<Boolean> = repository.isSignedIn()
}
