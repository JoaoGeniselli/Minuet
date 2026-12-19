package com.dosei.music.repertoire.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.dosei.music.repertoire.ui.setlist.SetListFormScreen
import com.dosei.music.repertoire.ui.setlist.SetListListScreen
import com.dosei.music.repertoire.ui.song.SongFormScreen
import com.dosei.music.repertoire.ui.song.SongListScreen
import com.dosei.music.repertoire.ui.song.SongViewScreen

@Composable
fun MinuetNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(navController = navController, startDestination = Routes.Songs, modifier = modifier) {
        composable<Routes.Songs> {
            SongListScreen(
                onSongClick = { id -> navController.navigate(Routes.ViewSong(id)) },
                onAddSongClick = { navController.navigate(Routes.AddSong) },
            )
        }
        composable<Routes.SetLists> {
            SetListListScreen(
                onSetListClick = { id -> navController.navigate(Routes.EditSetList(id)) },
                onAddSetListClick = { navController.navigate(Routes.AddSetList) },
            )
        }
        composable<Routes.ViewSong> { entry ->
            val id = entry.toRoute<Routes.ViewSong>().id
            SongViewScreen(
                onBack = { navController.popBackStack() },
                onEditClick = { navController.navigate(Routes.EditSong(id)) },
            )
        }
        composable<Routes.EditSong> {
            SongFormScreen(
                onBack = { navController.popBackStack() },
                // The view screen below would show a song that no longer exists.
                onDeleted = { navController.popBackStack<Routes.Songs>(inclusive = false) },
            )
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
