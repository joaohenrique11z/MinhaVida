package com.joao.minhavida.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val LimeAccent = Color(0xFFA3E635)
val LimeDark = Color(0xFF84CC16)
val BgDark = Color(0xFF0E1116)
val SurfaceDark = Color(0xFF161B22)
val SurfaceVariantDark = Color(0xFF21262D)
val GreenPositive = Color(0xFF22C55E)
val RedNegative = Color(0xFFEF4444)
val OrangeWarning = Color(0xFFF59E0B)
val LilacSim = Color(0xFFA855F7)

private val DarkColors = darkColorScheme(
    primary = LimeAccent,
    onPrimary = Color(0xFF0A0E04),
    secondary = LimeDark,
    background = BgDark,
    surface = SurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onBackground = Color(0xFFF0F6FC),
    onSurface = Color(0xFFF0F6FC),
    onSurfaceVariant = Color(0xFF8B949E),
    error = RedNegative
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF65A30D),
    onPrimary = Color.White,
    secondary = LimeDark,
    background = Color(0xFFF6F8FA),
    surface = Color.White,
    surfaceVariant = Color(0xFFEAECEF),
    error = RedNegative
)

@Composable
fun MinhaVidaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
