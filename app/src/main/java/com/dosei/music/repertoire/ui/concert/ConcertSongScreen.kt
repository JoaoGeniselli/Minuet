package com.dosei.music.repertoire.ui.concert

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dosei.music.repertoire.R
import com.dosei.music.repertoire.ui.song.SongViewScreen

/**
 * The song view as a slide of a presentation.
 *
 * @param onNext receives the following song, or `null` after the last one.
 */
@Composable
fun ConcertSongScreen(
    songId: String,
    onClose: () -> Unit,
    onEditClick: () -> Unit,
    onPrevious: () -> Unit,
    onNext: (String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConcertViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val label = (uiState as? ConcertUiState.Success)?.songLabels?.get(songId)
    SongViewScreen(
        subtitle = label?.let { stringResource(R.string.str_song_label_format, it) },
        onBack = onClose,
        onEditClick = onEditClick,
        closesPresentation = true,
        chartModifier = Modifier.pageTurn(
            onPrevious = onPrevious,
            onNext = { (uiState as? ConcertUiState.Success)?.let { onNext(it.nextSongId(songId)) } },
        ),
        modifier = modifier,
    )
}
