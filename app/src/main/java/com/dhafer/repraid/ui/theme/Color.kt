package com.dhafer.repraid.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF07070F)
val Paper = Color(0xFFFFFFFF)
val BossRed = Color(0xFFFF3B4E)
val Critical = Color(0xFFFFD34D)
val Muted = Color(0xFFC9D3EA)

/** Behind what the player can't have yet, or didn't choose. */
val Slate = Color(0xFF30354F)

/** The health bar of a boss with a hard skin. White text has to stay readable on it. */
val Iron = Color(0xFF6B7288)

/** The three shades that change with the chosen hero. */
@Immutable
data class HeroColors(val base: Color, val light: Color, val dark: Color)

val MaleHeroColors = HeroColors(
    base = Color(0xFF0F86E0),
    light = Color(0xFF35B8FF),
    dark = Color(0xFF0A3F78),
)

val FemaleHeroColors = HeroColors(
    base = Color(0xFFC21FD6),
    light = Color(0xFFF08BFA),
    dark = Color(0xFF5A1A78),
)

/** Read it with `LocalHeroColors.current`. [RepRaidTheme] provides the value. */
val LocalHeroColors = staticCompositionLocalOf { MaleHeroColors }
