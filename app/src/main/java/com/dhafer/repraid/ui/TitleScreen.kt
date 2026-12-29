package com.dhafer.repraid.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.ui.theme.BossRed
import com.dhafer.repraid.ui.theme.FemaleHeroColors
import com.dhafer.repraid.ui.theme.HeroColors
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme

@Composable
fun TitleScreen(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        PosterBackground()
        OutlinedText(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 28.dp, top = 56.dp),
        )
    }
}

/** Hero color on top, boss red below, cut by diagonal slashes. */
@Composable
private fun PosterBackground(modifier: Modifier = Modifier) {
    val hero: HeroColors = LocalHeroColors.current
    Canvas(modifier.fillMaxSize()) {
        drawRect(hero.base)
        slash(hero.light, leftTop = 0.27f, leftBottom = 0.44f)
        slash(Paper, leftTop = 0.44f, leftBottom = 0.60f)
        slash(Ink, leftTop = 0.72f, leftBottom = 1.5f)
        slash(BossRed, leftTop = 0.74f, leftBottom = 0.89f)
    }
}

/**
 * A band across the screen that climbs to the right.
 * [leftTop] and [leftBottom] are where it touches the left edge, as a part of the height.
 */
private fun DrawScope.slash(color: Color, leftTop: Float, leftBottom: Float) {
    val climb = size.width * 0.4f
    val path = Path().apply {
        moveTo(0f, size.height * leftTop)
        lineTo(size.width, size.height * leftTop - climb)
        lineTo(size.width, size.height * leftBottom - climb)
        lineTo(0f, size.height * leftBottom)
        close()
    }
    drawPath(path, color)
}

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun TitleScreenPreview() {
    RepRaidTheme { TitleScreen() }
}

@Preview(widthDp = 411, heightDp = 891)
@Composable
private fun TitleScreenFemalePreview() {
    RepRaidTheme(heroColors = FemaleHeroColors) { TitleScreen() }
}
