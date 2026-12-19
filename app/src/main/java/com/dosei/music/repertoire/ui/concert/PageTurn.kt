package com.dosei.music.repertoire.ui.concert

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

private const val EDGE_FRACTION = 0.25f

/**
 * A tap near the left edge goes back and one near the right edge goes forward.
 * Scrolling and clicks handled by children are not affected.
 */
fun Modifier.pageTurn(onPrevious: () -> Unit, onNext: () -> Unit): Modifier =
    pointerInput(onPrevious, onNext) {
        detectTapGestures { offset ->
            when {
                offset.x < size.width * EDGE_FRACTION -> onPrevious()
                offset.x > size.width * (1 - EDGE_FRACTION) -> onNext()
            }
        }
    }
