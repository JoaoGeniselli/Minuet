package com.dosei.music.repertoire.ui.setlist

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dosei.music.repertoire.R
import com.dosei.music.repertoire.domain.model.SetList
import com.dosei.music.repertoire.ui.theme.MinuetTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetListListContent(
    uiState: SetListListUiState,
    onSetListClick: (String) -> Unit,
    onEditSetListClick: (String) -> Unit,
    onAddSetListClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onExportSetListClick: (SetList) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.str_setlists_title)) })
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddSetListClick) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.str_setlist_list_add_action),
                )
            }
        },
    ) { innerPadding ->
        when (uiState) {
            is SetListListUiState.Loading -> LoadingState(innerPadding)
            is SetListListUiState.Error -> ErrorState(innerPadding, onRetry)
            is SetListListUiState.Success -> if (uiState.setLists.isEmpty()) {
                EmptyState(innerPadding)
            } else {
                SetListList(innerPadding, uiState, onSetListClick, onEditSetListClick, onExportSetListClick)
            }
        }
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
private fun EmptyState(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.str_setlist_list_empty_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.str_setlist_list_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ErrorState(padding: PaddingValues, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.str_setlist_list_error_message),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text(stringResource(R.string.str_setlist_list_error_retry))
        }
    }
}

@Composable
private fun SetListList(
    padding: PaddingValues,
    state: SetListListUiState.Success,
    onSetListClick: (String) -> Unit,
    onEditSetListClick: (String) -> Unit,
    onExportSetListClick: (SetList) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = padding,
    ) {
        items(state.setLists, key = { it.id }) { setList ->
            SetListListItem(
                setList = setList,
                onClick = { onSetListClick(setList.id) },
                onEditClick = { onEditSetListClick(setList.id) },
                onExportClick = { onExportSetListClick(setList) },
                isExporting = state.exportingSetListId == setList.id,
                canExport = state.exportingSetListId == null && setList.orderedSongIds.isNotEmpty(),
            )
        }
    }
}

@Composable
fun SetListListItem(
    setList: SetList,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    onExportClick: () -> Unit = {},
    isExporting: Boolean = false,
    canExport: Boolean = true,
) {
    ListItem(
        modifier = modifier.clickable(onClick = onClick),
        headlineContent = { Text(setList.title) },
        supportingContent = {
            if (setList.tags.isNotEmpty()) {
                Text(setList.tags.joinToString(", "))
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.str_setlist_list_item_songs_count_format,
                        setList.orderedSongIds.size,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                IconButton(onClick = onExportClick, enabled = canExport) {
                    if (isExporting) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = stringResource(R.string.str_setlist_list_export_action),
                        )
                    }
                }
                IconButton(onClick = onEditClick) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.str_setlist_list_edit_action),
                    )
                }
            }
        },
    )
}

private val sampleSetLists = listOf(
    SetList(
        id = "1",
        title = "Show de sábado",
        tags = listOf("acústico"),
        createdAt = 0L,
        orderedSongIds = listOf("1", "2", "3"),
    ),
    SetList(
        id = "2",
        title = "Ensaio",
        tags = emptyList(),
        createdAt = 0L,
        orderedSongIds = emptyList(),
    ),
)

@Preview(showBackground = true)
@Composable
private fun SetListListContentLoadingPreview() {
    MinuetTheme {
        SetListListContent(
            uiState = SetListListUiState.Loading,
            onSetListClick = {},
            onEditSetListClick = {},
            onAddSetListClick = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SetListListContentSuccessPreview() {
    MinuetTheme {
        SetListListContent(
            uiState = SetListListUiState.Success(sampleSetLists),
            onSetListClick = {},
            onEditSetListClick = {},
            onAddSetListClick = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SetListListContentEmptyPreview() {
    MinuetTheme {
        SetListListContent(
            uiState = SetListListUiState.Success(emptyList()),
            onSetListClick = {},
            onEditSetListClick = {},
            onAddSetListClick = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SetListListContentErrorPreview() {
    MinuetTheme {
        SetListListContent(
            uiState = SetListListUiState.Error("network error"),
            onSetListClick = {},
            onEditSetListClick = {},
            onAddSetListClick = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SetListListItemPreview() {
    MinuetTheme {
        SetListListItem(setList = sampleSetLists.first(), onClick = {}, onEditClick = {})
    }
}
