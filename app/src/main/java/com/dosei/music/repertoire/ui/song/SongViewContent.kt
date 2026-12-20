package com.dosei.music.repertoire.ui.song

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dosei.music.repertoire.R
import com.dosei.music.repertoire.domain.model.ChordChart
import com.dosei.music.repertoire.domain.model.DEFAULT_CHART_ZOOM
import com.dosei.music.repertoire.domain.model.MAX_CHART_ZOOM
import com.dosei.music.repertoire.domain.model.MAX_TONAL_ADJUSTMENT
import com.dosei.music.repertoire.domain.model.MIN_CHART_ZOOM
import com.dosei.music.repertoire.ui.theme.MinuetTheme

private const val BASE_FONT_SIZE = 14f
private const val LINE_HEIGHT_RATIO = 1.35f
private val ChartPadding = 16.dp
private val ColumnGap = 24.dp

// Lets the last lines scroll above the floating action button.
private val FabClearance = 88.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongViewContent(
    uiState: SongViewUiState,
    onEvent: (SongViewUiEvent) -> Unit,
    onBack: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
    closesPresentation: Boolean = false,
    chartModifier: Modifier = Modifier,
    subtitle: String? = null,
) {
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val success = uiState as? SongViewUiState.Success

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(success?.title.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        if (closesPresentation) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.str_concert_close_action),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.str_nav_back),
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (success != null) {
                FloatingActionButton(onClick = { showSettings = true }) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.str_song_view_settings_action),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .then(chartModifier),
        ) {
            when (uiState) {
                SongViewUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                SongViewUiState.NotFound -> Text(
                    text = stringResource(R.string.str_song_form_not_found),
                    modifier = Modifier.align(Alignment.Center),
                )
                is SongViewUiState.Success -> Chart(uiState.chart, uiState.zoomPercent)
            }
        }
    }

    if (showSettings && success != null) {
        // No scrim, so the chart stays readable while it changes.
        ModalBottomSheet(onDismissRequest = { showSettings = false }, scrimColor = Color.Transparent) {
            ChartSettings(
                state = success,
                onEvent = onEvent,
                onEditClick = {
                    showSettings = false
                    onEditClick()
                },
            )
        }
    }
}

@Composable
private fun Chart(chart: ChordChart, zoomPercent: Int, modifier: Modifier = Modifier) {
    val chordStyle = SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    val text = remember(chart, chordStyle) {
        buildAnnotatedString {
            append(chart.text)
            chart.chordRanges.forEach { addStyle(chordStyle, it.first, it.last + 1) }
        }
    }
    val fontSize = BASE_FONT_SIZE * zoomPercent / DEFAULT_CHART_ZOOM
    val style = MaterialTheme.typography.bodyMedium.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = fontSize.sp,
        lineHeight = (fontSize * LINE_HEIGHT_RATIO).sp,
        letterSpacing = 0.sp,
    )
    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val size = remember(text, style) { textMeasurer.measure(text, style, softWrap = false).size }
        val splitAt = with(LocalDensity.current) {
            val useTwoColumns = shouldUseTwoColumns(
                textWidth = size.width,
                textHeight = size.height,
                width = constraints.maxWidth - (ChartPadding * 2).roundToPx(),
                height = constraints.maxHeight - (ChartPadding * 2).roundToPx(),
                gap = ColumnGap.roundToPx(),
            )
            if (useTwoColumns) secondColumnStart(chart) else null
        }
        val scrollModifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())

        if (splitAt == null) {
            Box(modifier = scrollModifier.horizontalScroll(rememberScrollState())) {
                ChartText(text, style, Modifier.padding(ChartPadding).padding(bottom = FabClearance))
            }
        } else {
            Row(
                modifier = scrollModifier.padding(ChartPadding).padding(bottom = FabClearance),
                horizontalArrangement = Arrangement.spacedBy(ColumnGap),
            ) {
                // The line break before the split point belongs to neither column.
                ChartText(text.subSequence(0, splitAt - 1), style, Modifier.weight(1f))
                ChartText(text.subSequence(splitAt, text.length), style, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ChartText(text: AnnotatedString, style: TextStyle, modifier: Modifier = Modifier) {
    Text(text = text, style = style, softWrap = false, modifier = modifier)
}

@Composable
private fun ChartSettings(
    state: SongViewUiState.Success,
    onEvent: (SongViewUiEvent) -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Stepper(
            label = stringResource(R.string.str_song_view_key_label),
            value = stringResource(
                R.string.str_song_view_key_value,
                state.chart.currentKey ?: "-",
                state.tonalAdjustment,
            ),
            decreaseDescription = stringResource(R.string.str_song_view_key_down_action),
            increaseDescription = stringResource(R.string.str_song_view_key_up_action),
            canDecrease = state.tonalAdjustment > -MAX_TONAL_ADJUSTMENT,
            canIncrease = state.tonalAdjustment < MAX_TONAL_ADJUSTMENT,
            onDecrease = { onEvent(SongViewUiEvent.TransposeDown) },
            onIncrease = { onEvent(SongViewUiEvent.TransposeUp) },
        )
        Stepper(
            label = stringResource(R.string.str_song_view_zoom_label),
            value = stringResource(R.string.str_song_view_zoom_value, state.zoomPercent),
            decreaseDescription = stringResource(R.string.str_song_view_zoom_out_action),
            increaseDescription = stringResource(R.string.str_song_view_zoom_in_action),
            canDecrease = state.zoomPercent > MIN_CHART_ZOOM,
            canIncrease = state.zoomPercent < MAX_CHART_ZOOM,
            onDecrease = { onEvent(SongViewUiEvent.ZoomOut) },
            onIncrease = { onEvent(SongViewUiEvent.ZoomIn) },
        )
        OutlinedButton(onClick = onEditClick, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.str_song_view_edit_action))
        }
    }
}

@Composable
private fun Stepper(
    label: String,
    value: String,
    decreaseDescription: String,
    increaseDescription: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        FilledTonalIconButton(onClick = onDecrease, enabled = canDecrease) {
            Icon(imageVector = Icons.Default.Remove, contentDescription = decreaseDescription)
        }
        Box(modifier = Modifier.widthIn(min = 96.dp), contentAlignment = Alignment.Center) {
            Text(text = value, style = MaterialTheme.typography.titleMedium)
        }
        FilledTonalIconButton(onClick = onIncrease, enabled = canIncrease) {
            Icon(imageVector = Icons.Default.Add, contentDescription = increaseDescription)
        }
    }
}

private val sampleState = SongViewUiState.Success(
    title = "Por Que Ele Vive",
    chart = ChordChart(
        text = "     D7  G\nDeus enviou",
        chordRanges = listOf(5..6, 9..9),
        currentKey = "C",
    ),
    tonalAdjustment = 0,
    zoomPercent = DEFAULT_CHART_ZOOM,
)

@Preview(showBackground = true)
@Composable
private fun SongViewContentPreview() {
    MinuetTheme {
        SongViewContent(uiState = sampleState, onEvent = {}, onBack = {}, onEditClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun SongViewContentPresentationPreview() {
    MinuetTheme {
        SongViewContent(
            uiState = sampleState,
            onEvent = {},
            onBack = {},
            onEditClick = {},
            closesPresentation = true,
            subtitle = "[Entrada]",
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ChartSettingsPreview() {
    MinuetTheme {
        ChartSettings(state = sampleState, onEvent = {}, onEditClick = {})
    }
}
