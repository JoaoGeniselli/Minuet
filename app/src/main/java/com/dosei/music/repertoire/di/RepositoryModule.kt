package com.dosei.music.repertoire.di

import com.dosei.music.repertoire.data.repository.AuthRepositoryImpl
import com.dosei.music.repertoire.data.repository.ChartSettingsRepositoryImpl
import com.dosei.music.repertoire.data.repository.SetListRepositoryImpl
import com.dosei.music.repertoire.data.repository.SongRepositoryImpl
import com.dosei.music.repertoire.data.repository.SongbookRepositoryImpl
import com.dosei.music.repertoire.domain.repository.AuthRepository
import com.dosei.music.repertoire.domain.repository.ChartSettingsRepository
import com.dosei.music.repertoire.domain.repository.SetListRepository
import com.dosei.music.repertoire.domain.repository.SongRepository
import com.dosei.music.repertoire.domain.repository.SongbookRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSongRepository(impl: SongRepositoryImpl): SongRepository

    @Binds
    @Singleton
    abstract fun bindSetListRepository(impl: SetListRepositoryImpl): SetListRepository

    @Binds
    @Singleton
    abstract fun bindChartSettingsRepository(impl: ChartSettingsRepositoryImpl): ChartSettingsRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindSongbookRepository(impl: SongbookRepositoryImpl): SongbookRepository
}
