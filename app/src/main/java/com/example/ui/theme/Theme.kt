package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val NoorDarkColorScheme = darkColorScheme(
    primary = LavenderPrimary,
    onPrimary = OnLavender,
    primaryContainer = LavenderContainer,
    onPrimaryContainer = LavenderGlow,
    secondary = LavenderGlow,
    onSecondary = CharcoalVoid,
    secondaryContainer = CharcoalSurfaceHighest,
    onSecondaryContainer = CrispOffWhite,
    tertiary = LavenderGlow,
    onTertiary = OnLavender,
    background = CharcoalVoid,
    onBackground = CrispOffWhite,
    surface = CharcoalSurface,
    onSurface = CrispOffWhite,
    surfaceVariant = CharcoalSurfaceHigh,
    onSurfaceVariant = CoolLavenderGray,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceHigh,
    surfaceContainerHigh = CharcoalSurfaceHighest,
    outline = CharcoalOutline,
    outlineVariant = CharcoalOutline.copy(alpha = 0.65f),
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFD8DC)
)

private val NoorLightColorScheme = lightColorScheme(
    primary = RoyalEmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = LightGoldContainer,
    onPrimaryContainer = Color(0xFF28195E),
    secondary = LightGoldAccent,
    onSecondary = Color.White,
    secondaryContainer = ParchmentSurfaceHighest,
    onSecondaryContainer = DarkInk,
    tertiary = LightGoldAccent,
    onTertiary = Color.White,
    background = ParchmentBackground,
    onBackground = DarkInk,
    surface = ParchmentSurface,
    onSurface = DarkInk,
    surfaceVariant = ParchmentSurfaceHigh,
    onSurfaceVariant = SlateInk,
    surfaceContainerLow = ParchmentSurface,
    surfaceContainer = ParchmentSurfaceHigh,
    surfaceContainerHigh = ParchmentSurfaceHighest,
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutline.copy(alpha = 0.65f),
    error = Color(0xFFB3261E),
    onError = Color.White
)

val NoorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NoorIslamTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NoorDarkColorScheme else NoorLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = NoorShapes,
            content = content
        )
    }
}
