package com.dhafer.repraid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * One look for everybody: no light mode and no wallpaper colors.
 * Only the accent changes, with the hero the player picks.
 */
@Composable
fun RepRaidTheme(
    heroColors: HeroColors = MaleHeroColors,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = heroColors.light,
        onPrimary = Ink,
        secondary = heroColors.base,
        onSecondary = Paper,
        tertiary = Critical,
        onTertiary = Ink,
        background = Ink,
        onBackground = Paper,
        surface = Ink,
        onSurface = Paper,
        onSurfaceVariant = Muted,
        error = BossRed,
        onError = Ink,
    )

    CompositionLocalProvider(LocalHeroColors provides heroColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
