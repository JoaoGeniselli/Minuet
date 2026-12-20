package com.dosei.music.repertoire.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.dosei.music.repertoire.ui.concert.ConcertCoverScreen
import com.dosei.music.repertoire.ui.concert.ConcertFinishedScreen
import com.dosei.music.repertoire.ui.concert.ConcertSongScreen
import com.dosei.music.repertoire.ui.setlist.SetListFormScreen
import com.dosei.music.repertoire.ui.setlist.SetListListScreen
import com.dosei.music.repertoire.ui.song.SongFormScreen
import com.dosei.music.repertoire.ui.song.SongListScreen
import com.dosei.music.repertoire.ui.song.SongViewScreen

@Composable
fun MinuetNavHost(
    navController: NavHostController,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    NavHost(navController = navController, startDestination = Routes.Songs, modifier = modifier) {
        composable<Routes.Songs> {
            SongListScreen(
                onSongClick = { id -> navController.navigate(Routes.ViewSong(id)) },
                onAddSongClick = { navController.navigate(Routes.AddSong) },
                onSignOut = onSignOut,
            )
        }
        composable<Routes.SetLists> {
            SetListListScreen(
                onSetListClick = { id -> navController.navigate(Routes.ConcertCover(id)) },
                onEditSetListClick = { id -> navController.navigate(Routes.EditSetList(id)) },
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
                // The screen below would show a song that no longer exists.
                onDeleted = {
                    if (navController.previousBackStackEntry?.destination?.hasRoute<Routes.ConcertSong>() == true) {
                        navController.popBackStack<Routes.ConcertSong>(inclusive = true)
                    } else {
                        navController.popBackStack<Routes.Songs>(inclusive = false)
                    }
                },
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
        concertGraph(navController)
    }
}

private fun NavGraphBuilder.concertGraph(navController: NavHostController) {
    val close: () -> Unit = { navController.popBackStack<Routes.SetLists>(inclusive = false) }
    val showSong: (setListId: String, songId: String?) -> Unit = { setListId, songId ->
        navController.navigate(if (songId == null) Routes.ConcertFinished else Routes.ConcertSong(setListId, songId))
    }

    slide<Routes.ConcertCover> { entry ->
        val setListId = entry.toRoute<Routes.ConcertCover>().setListId
        val owner = LocalLifecycleOwner.current
        ConcertCoverScreen(
            onClose = close,
            onPrevious = dropUnlessResumed { navController.popBackStack() },
            onNext = { songId -> if (owner.isResumed()) showSong(setListId, songId) },
        )
    }
    slide<Routes.ConcertSong> { entry ->
        val route = entry.toRoute<Routes.ConcertSong>()
        val owner = LocalLifecycleOwner.current
        ConcertSongScreen(
            songId = route.id,
            onClose = close,
            onEditClick = { navController.navigate(Routes.EditSong(route.id)) },
            onPrevious = dropUnlessResumed { navController.popBackStack() },
            onNext = { songId -> if (owner.isResumed()) showSong(route.setListId, songId) },
        )
    }
    slide<Routes.ConcertFinished> {
        ConcertFinishedScreen(
            onPrevious = dropUnlessResumed { navController.popBackStack() },
            onRestart = close,
        )
    }
}

// Taps that arrive while the screen is already changing are ignored.
private fun LifecycleOwner.isResumed(): Boolean = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)

/** A destination shown and left without animation, like a slide. */
private inline fun <reified T : Routes> NavGraphBuilder.slide(
    noinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T>(
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) { entry -> content(entry) }
}
