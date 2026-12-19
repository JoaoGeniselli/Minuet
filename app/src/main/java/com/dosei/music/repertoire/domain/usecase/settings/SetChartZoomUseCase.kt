package com.dosei.music.repertoire.domain.usecase.settings

import com.dosei.music.repertoire.domain.repository.ChartSettingsRepository
import javax.inject.Inject

class SetChartZoomUseCase @Inject constructor(
    private val repository: ChartSettingsRepository,
) {
    suspend operator fun invoke(percent: Int) = repository.setZoom(percent)
}
