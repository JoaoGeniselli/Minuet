package com.dosei.music.repertoire.ui.concert

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** @param onNext receives the first song, or `null` when the set-list has none. */
@Composable
fun ConcertCoverScreen(
    onClose: () -> Unit,
    onPrevious: () -> Unit,
    onNext: (String?) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConcertViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ConcertCoverContent(
        uiState = uiState,
        onClose = onClose,
        onPrevious = onPrevious,
        onNext = { (uiState as? ConcertUiState.Success)?.let { onNext(it.nextSongId(null)) } },
        modifier = modifier,
    )
}
