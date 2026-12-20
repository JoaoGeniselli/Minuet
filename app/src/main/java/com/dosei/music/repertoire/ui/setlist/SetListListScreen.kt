package com.dosei.music.repertoire.ui.setlist

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dosei.music.repertoire.R

@Composable
fun SetListListScreen(
    onSetListClick: (String) -> Unit,
    onEditSetListClick: (String) -> Unit,
    onAddSetListClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SetListListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // Survives the activity being recreated while the system file picker is open.
    var pendingSetListId by rememberSaveable { mutableStateOf<String?>(null) }
    val createPdf = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        val setListId = pendingSetListId
        if (uri != null && setListId != null) {
            viewModel.onEvent(SetListListUiEvent.ExportPdf(setListId, uri.toString()))
        }
        pendingSetListId = null
    }

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            val message = when (effect) {
                SetListListUiEffect.PdfSaved -> R.string.str_setlist_list_export_success
                SetListListUiEffect.PdfFailed -> R.string.str_setlist_list_export_error
            }
            snackbarHostState.showSnackbar(context.getString(message))
        }
    }

    SetListListContent(
        uiState = uiState,
        onSetListClick = onSetListClick,
        onEditSetListClick = onEditSetListClick,
        onExportSetListClick = { setList ->
            pendingSetListId = setList.id
            createPdf.launch("${setList.title.replace('/', '-')}.pdf")
        },
        onAddSetListClick = onAddSetListClick,
        onRetry = { viewModel.onEvent(SetListListUiEvent.Retry) },
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}
