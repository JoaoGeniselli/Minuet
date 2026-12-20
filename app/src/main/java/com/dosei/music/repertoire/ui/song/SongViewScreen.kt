package com.dosei.music.repertoire.ui.song

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SongViewScreen(
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    closesPresentation: Boolean = false,
    chartModifier: Modifier = Modifier,
    subtitle: String? = null,
    viewModel: SongViewViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        viewModel.onEvent(SongViewUiEvent.Flush)
    }

    SongViewContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onEditClick = {
            viewModel.onEvent(SongViewUiEvent.Flush)
            onEditClick()
        },
        modifier = modifier,
        closesPresentation = closesPresentation,
        chartModifier = chartModifier,
        subtitle = subtitle,
    )
}
