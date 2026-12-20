package com.dosei.music.repertoire.ui.setlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dosei.music.repertoire.R
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.ui.theme.MinuetTheme
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetListFormContent(
    uiState: SetListFormUiState,
    onEvent: (SetListFormUiEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    val isEditing = (uiState as? SetListFormUiState.Editing)?.form?.isEditing == true

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (isEditing) R.string.str_setlist_form_title_edit else R.string.str_setlist_form_title_new,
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
                                contentDescription = stringResource(R.string.str_setlist_form_delete_action),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        when (uiState) {
            is SetListFormUiState.Loading -> LoadingState(innerPadding)
            is SetListFormUiState.NotFound -> NotFoundState(innerPadding)
            is SetListFormUiState.Editing -> SetListFormFields(innerPadding, uiState.form, onEvent)
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.str_setlist_form_delete_confirm_title)) },
            text = { Text(stringResource(R.string.str_setlist_form_delete_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onEvent(SetListFormUiEvent.Delete)
                    },
                ) {
                    Text(stringResource(R.string.str_setlist_form_delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.str_setlist_form_delete_cancel_action))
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
            text = stringResource(R.string.str_setlist_form_not_found),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun SetListFormFields(padding: PaddingValues, form: SetListFormState, onEvent: (SetListFormUiEvent) -> Unit) {
    val songsById = remember(form.availableSongs) { form.availableSongs.associateBy { it.id } }
    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        // Lazy list indices also count the form fields above the songs, so identify the songs by their keys.
        onEvent(SetListFormUiEvent.MoveSong(from.key as String, to.key as String))
    }

    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = form.title,
                onValueChange = { onEvent(SetListFormUiEvent.TitleChanged(it)) },
                label = { Text(stringResource(R.string.str_setlist_form_field_title)) },
                isError = form.titleError,
                supportingText = {
                    if (form.titleError) {
                        Text(stringResource(R.string.str_setlist_form_title_required_error))
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            OutlinedTextField(
                value = form.tagsText,
                onValueChange = { onEvent(SetListFormUiEvent.TagsChanged(it)) },
                label = { Text(stringResource(R.string.str_setlist_form_field_tags)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text(
                text = stringResource(R.string.str_setlist_form_songs_section_title),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        if (form.orderedSongIds.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.str_setlist_form_songs_empty_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(form.orderedSongIds, key = { it }) { songId ->
                ReorderableItem(reorderableState, key = songId) { isDragging ->
                    val song = songsById[songId]
                    SetListSongRow(
                        title = song?.title.orEmpty(),
                        artist = song?.artist.orEmpty(),
                        label = form.songLabels[songId],
                        onLabelClick = { onEvent(SetListFormUiEvent.ShowLabelEditor(songId)) },
                        isDragging = isDragging,
                        onRemove = { onEvent(SetListFormUiEvent.RemoveSong(songId)) },
                        dragHandleModifier = Modifier.longPressDraggableHandle(),
                    )
                }
            }
        }
        item {
            OutlinedButton(
                onClick = { onEvent(SetListFormUiEvent.ShowSongPicker) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.str_setlist_form_add_songs_action))
            }
        }
        item {
            Button(
                onClick = { onEvent(SetListFormUiEvent.Save) },
                enabled = !form.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.str_setlist_form_save_action))
            }
        }
    }

    if (form.isSongPickerVisible) {
        SongPickerSheet(form = form, onEvent = onEvent)
    }

    form.labelEditorSongId?.let { songId ->
        LabelDialog(
            initialLabel = form.songLabels[songId].orEmpty(),
            suggestions = form.labelSuggestions,
            onConfirm = { onEvent(SetListFormUiEvent.SetLabel(songId, it)) },
            onDismiss = { onEvent(SetListFormUiEvent.DismissLabelEditor) },
        )
    }
}

@Composable
private fun SetListSongRow(
    title: String,
    artist: String,
    label: String?,
    onLabelClick: () -> Unit,
    isDragging: Boolean,
    onRemove: () -> Unit,
    dragHandleModifier: Modifier,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        tonalElevation = if (isDragging) 4.dp else 0.dp,
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.DragHandle,
                contentDescription = null,
                modifier = dragHandleModifier.padding(12.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label?.let { stringResource(R.string.str_song_label_format, it) }
                        ?: stringResource(R.string.str_setlist_form_add_label_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clickable(onClick = onLabelClick)
                        .padding(vertical = 4.dp),
                )
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (artist.isNotBlank()) {
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.str_setlist_form_remove_song_action),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LabelDialog(
    initialLabel: String,
    suggestions: List<String>,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var label by rememberSaveable { mutableStateOf(initialLabel) }

    AlertDialog(
        modifier = modifier,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.str_setlist_form_label_dialog_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.str_setlist_form_field_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { onConfirm(label) }),
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    suggestions.forEach { suggestion ->
                        SuggestionChip(onClick = { onConfirm(suggestion) }, label = { Text(suggestion) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(label) }) {
                Text(stringResource(R.string.str_setlist_form_save_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.str_setlist_form_delete_cancel_action))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongPickerSheet(form: SetListFormState, onEvent: (SetListFormUiEvent) -> Unit) {
    ModalBottomSheet(onDismissRequest = { onEvent(SetListFormUiEvent.DismissSongPicker) }) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = stringResource(R.string.str_setlist_form_picker_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                items(form.availableSongs, key = { it.id }) { song ->
                    val alreadyAdded = song.id in form.orderedSongIds
                    val checked = alreadyAdded || form.pickerSelectedIds.contains(song.id)
                    ListItem(
                        modifier = Modifier.clickable(enabled = !alreadyAdded) {
                            onEvent(SetListFormUiEvent.TogglePickerSong(song.id))
                        },
                        headlineContent = { Text(song.title) },
                        supportingContent = { Text(song.artist) },
                        leadingContent = {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onEvent(SetListFormUiEvent.TogglePickerSong(song.id)) },
                                enabled = !alreadyAdded,
                            )
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = { onEvent(SetListFormUiEvent.ConfirmSongPicker) },
                enabled = form.pickerSelectedIds.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.str_setlist_form_picker_confirm_action))
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private val sampleSongs = listOf(
    Song(
        id = "1",
        createdAt = 0L,
        title = "Águas de Março",
        artist = "Elis Regina",
        key = "Bm",
        tonalAdjustment = 0,
        content = "",
    ),
    Song(
        id = "2",
        createdAt = 0L,
        title = "Garota de Ipanema",
        artist = "Tom Jobim",
        key = null,
        tonalAdjustment = 0,
        content = "",
    ),
)

private val sampleFormState = SetListFormState(
    title = "Show de sábado",
    tagsText = "acústico",
    orderedSongIds = listOf("1", "2"),
    availableSongs = sampleSongs,
    songLabels = mapOf("1" to "Entrada"),
    isEditing = true,
)

@Preview(showBackground = true)
@Composable
private fun SetListFormContentNewPreview() {
    MinuetTheme {
        SetListFormContent(
            uiState = SetListFormUiState.Editing(SetListFormState(availableSongs = sampleSongs)),
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SetListFormContentEditPreview() {
    MinuetTheme {
        SetListFormContent(
            uiState = SetListFormUiState.Editing(sampleFormState),
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SetListFormContentLoadingPreview() {
    MinuetTheme {
        SetListFormContent(
            uiState = SetListFormUiState.Loading,
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SetListFormContentNotFoundPreview() {
    MinuetTheme {
        SetListFormContent(
            uiState = SetListFormUiState.NotFound,
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SetListFormContentValidationErrorPreview() {
    MinuetTheme {
        SetListFormContent(
            uiState = SetListFormUiState.Editing(sampleFormState.copy(title = "", titleError = true)),
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SetListFormContentPickerOpenPreview() {
    MinuetTheme {
        SetListFormContent(
            uiState = SetListFormUiState.Editing(
                sampleFormState.copy(isSongPickerVisible = true, pickerSelectedIds = setOf("1")),
            ),
            onEvent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LabelDialogPreview() {
    MinuetTheme {
        LabelDialog(
            initialLabel = "Entrada",
            suggestions = listOf("Ato Penitencial", "Entrada", "Salmo do dia"),
            onConfirm = {},
            onDismiss = {},
        )
    }
}
