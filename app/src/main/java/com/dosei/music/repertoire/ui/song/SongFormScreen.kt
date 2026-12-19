package com.dosei.music.repertoire.ui.song

import android.content.ClipboardManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collect

@Composable
fun SongFormScreen(
    onBack: () -> Unit,
    onDeleted: () -> Unit = onBack,
    modifier: Modifier = Modifier,
    viewModel: SongFormViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                SongFormUiEffect.NavigateBack -> onBack()
                SongFormUiEffect.Deleted -> onDeleted()
            }
        }
    }

    val context = LocalContext.current
    val clipboard = remember(context) { context.getSystemService(ClipboardManager::class.java) }
    val isWindowFocused = LocalWindowInfo.current.isWindowFocused
    var canPaste by remember { mutableStateOf(false) }

    // The clipboard is only readable with window focus. Checking the description does not read its content.
    LaunchedEffect(isWindowFocused) {
        if (isWindowFocused) {
            canPaste = clipboard.primaryClipDescription?.hasMimeType("text/*") == true
        }
    }

    SongFormContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        canPaste = canPaste,
        onPasteClick = {
            val text = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
            if (!text.isNullOrBlank()) {
                viewModel.onEvent(SongFormUiEvent.ContentPasted(text))
            }
        },
        modifier = modifier,
    )
}
