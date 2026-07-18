package com.dosei.music.repertoire.ui.song

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dosei.music.repertoire.R
import com.dosei.music.repertoire.ui.theme.MinuetTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongFormContent(
    uiState: SongFormUiState,
    onEvent: (SongFormUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val isEditing = (uiState as? SongFormUiState.Editing)?.form?.isEditing == true

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (isEditing) R.string.str_song_form_title_edit else R.string.str_song_form_title_new,
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.str_nav_back),
                        )
                    }
                },
                actions = {
                    if (isEditing) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.str_song_form_delete_action),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        when (uiState) {
            is SongFormUiState.Loading -> LoadingState(innerPadding)
            is SongFormUiState.NotFound -> NotFoundState(innerPadding)
            is SongFormUiState.Editing -> SongFormFields(innerPadding, uiState.form, onEvent)
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.str_song_form_delete_confirm_title)) },
            text = { Text(stringResource(R.string.str_song_form_delete_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onEvent(SongFormUiEvent.Delete)
                    },
                ) {
                    Text(stringResource(R.string.str_song_form_delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.str_song_form_delete_cancel_action))
                }
            },
        )
    }
}

@Composable
private fun LoadingState(padding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun NotFoundState(padding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.str_song_form_not_found),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SongFormFields(padding: PaddingValues, form: SongFormState, onEvent: (SongFormUiEvent) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = form.title,
            onValueChange = { onEvent(SongFormUiEvent.TitleChanged(it)) },
            label = { Text(stringResource(R.string.str_song_form_field_title)) },
            isError = form.titleError,
            supportingText = {
                if (form.titleError) {
                    Text(stringResource(R.string.str_song_form_title_required_error))
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.artist,
            onValueChange = { onEvent(SongFormUiEvent.ArtistChanged(it)) },
            label = { Text(stringResource(R.string.str_song_form_field_artist)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.tagsText,
            onValueChange = { onEvent(SongFormUiEvent.TagsChanged(it)) },
            label = { Text(stringResource(R.string.str_song_form_field_tags)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.key,
            onValueChange = { onEvent(SongFormUiEvent.KeyChanged(it)) },
            label = { Text(stringResource(R.string.str_song_form_field_key)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TonalAdjustmentField(
            value = form.tonalAdjustment,
            onValueChange = { onEvent(SongFormUiEvent.TonalAdjustmentChanged(it)) },
        )
        OutlinedTextField(
            value = form.bpmText,
            onValueChange = { onEvent(SongFormUiEvent.BpmChanged(it)) },
            label = { Text(stringResource(R.string.str_song_form_field_bpm)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.notes,
            onValueChange = { onEvent(SongFormUiEvent.NotesChanged(it)) },
            label = { Text(stringResource(R.string.str_song_form_field_notes)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = form.content,
            onValueChange = { onEvent(SongFormUiEvent.ContentChanged(it)) },
            label = { Text(stringResource(R.string.str_song_form_field_content)) },
            minLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onEvent(SongFormUiEvent.Save) },
            enabled = !form.isSaving,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.str_song_form_save_action))
        }
    }
}

@Composable
private fun TonalAdjustmentField(value: Int, onValueChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.str_song_form_field_tonal_adjustment),
            style = MaterialTheme.typography.bodyLarge,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onValueChange(value - 1) }) {
                Icon(imageVector = Icons.Default.Remove, contentDescription = null)
            }
            Text(text = value.toString(), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { onValueChange(value + 1) }) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
            }
        }
    }
}

private val sampleFormState = SongFormState(
    title = "Águas de Março",
    artist = "Elis Regina",
    tagsText = "MPB, Bossa Nova",
    key = "Bm",
    tonalAdjustment = 1,
    bpmText = "120",
    notes = "Tocar com violão",
    content = "Bm E7\nÉ pau, é pedra...",
    isEditing = true,
)

@Preview(showBackground = true)
@Composable
private fun SongFormContentNewPreview() {
    MinuetTheme {
        SongFormContent(
            uiState = SongFormUiState.Editing(SongFormState()),
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SongFormContentEditPreview() {
    MinuetTheme {
        SongFormContent(
            uiState = SongFormUiState.Editing(sampleFormState),
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SongFormContentLoadingPreview() {
    MinuetTheme {
        SongFormContent(
            uiState = SongFormUiState.Loading,
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SongFormContentNotFoundPreview() {
    MinuetTheme {
        SongFormContent(
            uiState = SongFormUiState.NotFound,
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SongFormContentValidationErrorPreview() {
    MinuetTheme {
        SongFormContent(
            uiState = SongFormUiState.Editing(sampleFormState.copy(title = "", titleError = true)),
            onEvent = {},
            onBack = {},
        )
    }
}
