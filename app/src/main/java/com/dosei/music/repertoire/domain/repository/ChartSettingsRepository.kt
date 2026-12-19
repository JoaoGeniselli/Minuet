package com.dosei.music.repertoire.domain.repository

import kotlinx.coroutines.flow.Flow

interface ChartSettingsRepository {
    fun getZoom(): Flow<Int>
    suspend fun setZoom(percent: Int)
}
