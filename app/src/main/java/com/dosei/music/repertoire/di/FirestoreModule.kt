package com.dosei.music.repertoire.di

import com.dosei.music.repertoire.data.remote.FirestoreSetListDataSource
import com.dosei.music.repertoire.data.remote.FirestoreSongDataSource
import com.dosei.music.repertoire.data.remote.SetListRemoteDataSource
import com.dosei.music.repertoire.data.remote.SongRemoteDataSource
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class FirestoreModule {

    @Binds
    abstract fun bindSongRemoteDataSource(impl: FirestoreSongDataSource): SongRemoteDataSource

    @Binds
    abstract fun bindSetListRemoteDataSource(impl: FirestoreSetListDataSource): SetListRemoteDataSource

    companion object {

        /** The on-disk cache is the app's offline storage, so nothing is evicted from it. */
        @Provides
        @Singleton
        fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance().apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(
                    PersistentCacheSettings.newBuilder()
                        .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                        .build(),
                )
                .build()
        }
    }
}
