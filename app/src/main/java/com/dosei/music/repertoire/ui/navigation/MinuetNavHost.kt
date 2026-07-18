package com.dosei.music.repertoire.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.dosei.music.repertoire.ui.setlist.SetListFormScreen
import com.dosei.music.repertoire.ui.setlist.SetListListScreen
import com.dosei.music.repertoire.ui.song.SongFormScreen
import com.dosei.music.repertoire.ui.song.SongListScreen

@Composable
fun MinuetNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(navController = navController, startDestination = Routes.Songs, modifier = modifier) {
        composable<Routes.Songs> {
            SongListScreen(
                onSongClick = { id -> navController.navigate(Routes.EditSong(id)) },
                onAddSongClick = { navController.navigate(Routes.AddSong) },
            )
        }
        composable<Routes.SetLists> {
            SetListListScreen(
                onSetListClick = { id -> navController.navigate(Routes.EditSetList(id)) },
                onAddSetListClick = { navController.navigate(Routes.AddSetList) },
            )
        }
        composable<Routes.EditSong> {
            SongFormScreen(onBack = { navController.popBackStack() })
        }
        composable<Routes.AddSong> {
            SongFormScreen(onBack = { navController.popBackStack() })
        }
        composable<Routes.EditSetList> {
            SetListFormScreen(onBack = { navController.popBackStack() })
        }
        composable<Routes.AddSetList> {
            SetListFormScreen(onBack = { navController.popBackStack() })
        }
    }
}
