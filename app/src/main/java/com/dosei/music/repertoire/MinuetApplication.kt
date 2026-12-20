package com.dosei.music.repertoire

import android.app.Application
import com.dosei.music.repertoire.data.remote.SetListRemoteDataSource
import com.dosei.music.repertoire.data.remote.SongRemoteDataSource
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MinuetApplication : Application() {

    // Created with the app: they start listening at once, which fills the offline cache.
    @Inject lateinit var songDataSource: SongRemoteDataSource

    @Inject lateinit var setListDataSource: SetListRemoteDataSource
}
