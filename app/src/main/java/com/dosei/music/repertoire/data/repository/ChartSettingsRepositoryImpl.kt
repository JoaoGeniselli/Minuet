package com.dosei.music.repertoire.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import com.dosei.music.repertoire.domain.model.DEFAULT_CHART_ZOOM
import com.dosei.music.repertoire.domain.repository.ChartSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

class ChartSettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : ChartSettingsRepository {

    override fun getZoom(): Flow<Int> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { it[ZOOM] ?: DEFAULT_CHART_ZOOM }

    override suspend fun setZoom(percent: Int) {
        dataStore.edit { it[ZOOM] = percent }
    }

    private companion object {
        val ZOOM = intPreferencesKey("chart_zoom_percent")
    }
}
