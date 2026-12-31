package com.dhafer.repraid.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.sound.withTapSound

/** A slab that leans to the right. [slant] is how far the top edge is pushed over. */
class SlantedShape(private val slant: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val shift = with(density) { slant.toPx() }
        return Outline.Generic(
            Path().apply {
                moveTo(shift, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width - shift, size.height)
                lineTo(0f, size.height)
                close()
            },
        )
    }
}

/** The main button of a screen, normally in the hero's light color. */
@Composable
fun SlantedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onPrimary,
    border: BorderStroke? = null,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
) {
    Button(
        onClick = withTapSound(onClick),
        shape = SlantedShape(slant = 17.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = textColor),
        border = border,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
        modifier = modifier.heightIn(min = 52.dp),
    ) {
        if (icon != null) {
            // The text next to it already says what the button does.
            Icon(painter = icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(text = text, style = style)
    }
}

/**
 * A band across the screen that climbs to the right.
 * The numbers are where its edges touch the left and right sides, as a part of the height.
 */
fun DrawScope.slash(
    color: Color,
    leftTop: Float,
    leftBottom: Float,
    rightTop: Float = leftTop - size.width * 0.4f / size.height,
    rightBottom: Float = leftBottom - size.width * 0.4f / size.height,
) {
    val path = Path().apply {
        moveTo(0f, size.height * leftTop)
        lineTo(size.width, size.height * rightTop)
        lineTo(size.width, size.height * rightBottom)
        lineTo(0f, size.height * leftBottom)
        close()
    }
    drawPath(path, color)
}
