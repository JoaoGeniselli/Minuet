package com.dosei.music.repertoire.domain.usecase.song

import com.dosei.music.repertoire.domain.repository.SongRepository
import javax.inject.Inject

class UpdateTonalAdjustmentUseCase @Inject constructor(
    private val repository: SongRepository,
) {
    suspend operator fun invoke(id: String, tonalAdjustment: Int) =
        repository.updateTonalAdjustment(id, tonalAdjustment)
}
