package com.dosei.music.repertoire.ui.setlist

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SetListListScreen(
    onSetListClick: (String) -> Unit,
    onEditSetListClick: (String) -> Unit,
    onAddSetListClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SetListListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SetListListContent(
        uiState = uiState,
        onSetListClick = onSetListClick,
        onEditSetListClick = onEditSetListClick,
        onAddSetListClick = onAddSetListClick,
        onRetry = { viewModel.onEvent(SetListListUiEvent.Retry) },
        modifier = modifier,
    )
}
