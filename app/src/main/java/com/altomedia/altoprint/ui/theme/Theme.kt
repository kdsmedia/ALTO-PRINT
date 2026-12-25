package com.altomedia.altoprint.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val BrandBlue = Color(0xFF1259C3)
val BrandCyan = Color(0xFF00A7C4)
val BrandDeep = Color(0xFF05121F)

val ActionBlue = Color(0xFF2F6FE4)
val AccentCyan = Color(0xFF4CC9F0)
val ConnectedGreen = Color(0xFF57D9A3)
val CardNavy = Color(0xFF0A1B2E)
val CardNavyDeep = Color(0xFF071726)

private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E7FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = Color(0xFF007F96),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFB9ECF7),
    onSecondaryContainer = Color(0xFF001F26),
    tertiary = Color(0xFF6B4EFF),
    onTertiary = Color.White,
    background = Color(0xFFF1F5FB),
    onBackground = Color(0xFF0C1A2B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0C1A2B),
    surfaceVariant = Color(0xFFE2EAF6),
    onSurfaceVariant = Color(0xFF44576E),
    outline = Color(0xFF9AAFC8),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7CC7F7),
    onPrimary = Color(0xFF04202F),
    primaryContainer = Color(0xFF123A5A),
    onPrimaryContainer = Color(0xFFD6F1FF),
    secondary = ConnectedGreen,
    onSecondary = Color(0xFF052018),
    secondaryContainer = Color(0xFF0F3B2C),
    onSecondaryContainer = Color(0xFFB6F7DB),
    tertiary = Color(0xFFC0B3FF),
    onTertiary = Color(0xFF2A1A6E),
    background = BrandDeep,
    onBackground = Color(0xFFE5EFFC),
    surface = CardNavy,
    onSurface = Color(0xFFE5EFFC),
    surfaceVariant = Color(0xFF102840),
    onSurfaceVariant = Color(0xFFA9C0D8),
    outline = Color(0xFF27445F),
    error = Color(0xFFFF9B95),
    onError = Color(0xFF3B0503),
    errorContainer = Color(0xFF4A1210)
)

private val AltoprintTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp, lineHeight = 29.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp, lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp, lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp
    )
)

private val AltoprintShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AltoprintTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AltoprintTypography,
        shapes = AltoprintShapes,
        content = content
    )
}
