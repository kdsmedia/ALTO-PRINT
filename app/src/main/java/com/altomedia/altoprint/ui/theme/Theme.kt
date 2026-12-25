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

val BrandBlue = Color(0xFF2F6BEA)
val BrandCyan = Color(0xFF4DA3FF)
val BrandDeep = Color(0xFF090D14)

val ActionBlue = Color(0xFF2F6BEA)
val AccentCyan = Color(0xFF4DA3FF)
val ConnectedGreen = Color(0xFF35D07F)
val CardNavy = Color(0xFF141922)
val CardNavyDeep = Color(0xFF10151D)

val AppInk = Color(0xFF090D14)
val AppCard = Color(0xFF141922)
val AppCardRaised = Color(0xFF1A202B)
val AppCardTop = Color(0xFF1B2432)
val AppCardBottom = Color(0xFF0F141C)
val AppBorder = Color(0xFF252C38)
val AppBorderSoft = Color(0xFF303A49)
val AppShadow = Color(0xFF03060B)
val AppText = Color(0xFFF2F5FA)
val AppTextMuted = Color(0xFF8E98A8)
val AppTextDim = Color(0xFF626C7C)
val AppBlue = Color(0xFF2F6BEA)
val AppGreen = Color(0xFF35D07F)
val AppRed = Color(0xFFFF5D62)
val AppYellow = Color(0xFFF0B94C)

private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF092A5E),
    secondary = Color(0xFF0B7A8C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC7F1F7),
    onSecondaryContainer = Color(0xFF002028),
    tertiary = Color(0xFF6B4EFF),
    onTertiary = Color.White,
    background = Color(0xFFF3F5F9),
    onBackground = Color(0xFF101217),
    surface = Color.White,
    onSurface = Color(0xFF101217),
    surfaceVariant = Color(0xFFE9ECF2),
    onSurfaceVariant = Color(0xFF525A67),
    outline = Color(0xFFB9C0CB),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6)
)

private val DarkColors = darkColorScheme(
    primary = AppBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1C2C4A),
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = AppGreen,
    onSecondary = Color(0xFF04140C),
    secondaryContainer = Color(0xFF123326),
    onSecondaryContainer = Color(0xFFB8F5D5),
    tertiary = Color(0xFFB7A6FF),
    onTertiary = Color(0xFF201456),
    background = AppInk,
    onBackground = AppText,
    surface = AppCard,
    onSurface = AppText,
    surfaceVariant = AppCardRaised,
    onSurfaceVariant = AppTextMuted,
    outline = AppBorder,
    error = AppRed,
    onError = Color(0xFF2B090A),
    errorContainer = Color(0xFF3A1415)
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
        fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 19.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp, lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 11.sp, lineHeight = 15.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 12.5.sp, lineHeight = 17.sp, letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 0.2.sp
    )
)

private val AltoprintShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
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
