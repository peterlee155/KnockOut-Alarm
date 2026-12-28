package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = BoxingRed,
    onPrimary = Color.White,
    primaryContainer = BoxingRedDark,
    onPrimaryContainer = BoxingWhite,
    secondary = ChampionshipGold,
    onSecondary = Color.Black,
    secondaryContainer = ChampionshipGoldDark,
    onSecondaryContainer = Color.White,
    tertiary = BoxingGreen,
    onTertiary = Color.Black,
    background = ArenaBackground,
    onBackground = BoxingWhite,
    surface = ArenaSurface,
    onSurface = BoxingWhite,
    surfaceVariant = ArenaSurfaceVariant,
    onSurfaceVariant = BoxingMuted,
    outline = BoxingCardBorder,
    outlineVariant = BoxingHairline
)

val KnockoutShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KnockoutAlarmTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        shapes = KnockoutShapes,
        content = content
    )
}
