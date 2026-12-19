package com.dosei.music.repertoire.domain.usecase.settings

import com.dosei.music.repertoire.domain.repository.ChartSettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetChartZoomUseCase @Inject constructor(
    private val repository: ChartSettingsRepository,
) {
    operator fun invoke(): Flow<Int> = repository.getZoom()
}
