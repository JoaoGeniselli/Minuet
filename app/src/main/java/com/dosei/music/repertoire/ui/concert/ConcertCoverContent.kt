package com.dosei.music.repertoire.ui.concert

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dosei.music.repertoire.R
import com.dosei.music.repertoire.domain.model.Song
import com.dosei.music.repertoire.ui.theme.MinuetTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConcertCoverContent(
    uiState: ConcertUiState,
    onClose: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.str_concert_close_action),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .pageTurn(onPrevious, onNext),
        ) {
            when (uiState) {
                ConcertUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                ConcertUiState.NotFound -> Text(
                    text = stringResource(R.string.str_setlist_form_not_found),
                    modifier = Modifier.align(Alignment.Center),
                )
                is ConcertUiState.Success -> Cover(uiState.title, uiState.songs, uiState.songLabels)
            }
        }
    }
}

@Composable
private fun Cover(
    title: String,
    songs: List<Song>,
    songLabels: Map<String, String>,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = title,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            )
        }
        if (songs.isEmpty()) {
            item { Text(stringResource(R.string.str_setlist_form_songs_empty_message)) }
        }
        items(songs, key = { it.id }) { song ->
            val name = songLabels[song.id]
                ?.let { "${stringResource(R.string.str_song_label_format, it)} ${song.title}" }
                ?: song.title
            Text(
                text = stringResource(R.string.str_concert_cover_song_format, name),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConcertCoverContentPreview() {
    val songs = listOf("Por Que Ele Vive", "Águas de Março").mapIndexed { index, title ->
        Song("$index", 0L, title, "", "C", 0, "")
    }
    MinuetTheme {
        ConcertCoverContent(
            uiState = ConcertUiState.Success("Show de sábado", songs, mapOf("0" to "Entrada")),
            onClose = {},
            onPrevious = {},
            onNext = {},
        )
    }
}
