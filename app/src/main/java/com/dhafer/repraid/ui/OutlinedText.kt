package com.dhafer.repraid.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.Paper

/** Poster lettering: a thick ink stroke with the filled text on top. */
@Composable
fun OutlinedText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Paper,
    outlineColor: Color = Ink,
    outlineWidth: Dp = 6.dp,
) {
    // The stroke is centered on the letter's edge, so half of it hides under the fill.
    val strokeWidth = with(LocalDensity.current) { (outlineWidth * 2).toPx() }

    Box(modifier) {
        // A wide stroke leaves specks inside small holes, like the one in "e". Thinner strokes fill them.
        for (part in listOf(1f, 0.66f, 0.33f)) {
            Text(
                text = text,
                color = outlineColor,
                style = style.copy(
                    drawStyle = Stroke(width = strokeWidth * part, join = StrokeJoin.Round),
                ),
                // Screen readers should say the text once.
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Text(text = text, color = color, style = style)
    }
}

/** A text size that ignores the phone's font setting. For numbers that are huge already, where bigger wouldn't fit. */
@Composable
fun Dp.asTextSize(): TextUnit = with(LocalDensity.current) { toSp() }
