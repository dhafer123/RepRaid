package com.dhafer.repraid.levels

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.dhafer.repraid.R
import com.dhafer.repraid.ui.SlantedShape
import com.dhafer.repraid.ui.theme.Ink
import com.dhafer.repraid.ui.theme.LocalHeroColors
import com.dhafer.repraid.ui.theme.Paper
import com.dhafer.repraid.ui.theme.RepRaidTheme
import com.dhafer.repraid.ui.theme.Slate

/** The level of the legs or the arms, and a bar that fills up on the way to the next one. */
@Composable
fun LevelSlab(muscles: Muscles, level: Level, modifier: Modifier = Modifier) {
    val accent = LocalHeroColors.current.light
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .background(Ink, SlantedShape(slant = 14.dp))
            .semantics(mergeDescendants = true) {} // Read aloud as one.
            .padding(start = 20.dp, end = 24.dp, top = 6.dp, bottom = 10.dp),
    ) {
        Icon(
            painter = painterResource(muscles.icon),
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(28.dp),
        )
        Column {
            Text(text = stringResource(muscles.label), color = Paper, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.level, level.number),
                color = accent,
                style = MaterialTheme.typography.titleSmall,
            )
            val progress = stringResource(R.string.level_progress, level.xpInLevel, level.xpToNext)
            Spacer(
                Modifier
                    .padding(top = 4.dp)
                    .width(64.dp)
                    .height(5.dp)
                    .semantics { contentDescription = progress }
                    .background(Slate)
                    .drawBehind {
                        val part = level.xpInLevel.toFloat() / level.xpToNext
                        drawRect(accent, size = size.copy(width = size.width * part))
                    },
            )
        }
    }
}

@get:StringRes
val Muscles.label: Int
    get() = when (this) {
        Muscles.Legs -> R.string.muscles_legs
        Muscles.Arms -> R.string.muscles_arms
    }

@get:DrawableRes
private val Muscles.icon: Int
    get() = when (this) {
        Muscles.Legs -> R.drawable.ic_legs
        Muscles.Arms -> R.drawable.ic_arms
    }

@Preview
@Composable
private fun LevelSlabPreview() {
    RepRaidTheme { LevelSlab(Muscles.Legs, Level(xp = 760)) }
}
