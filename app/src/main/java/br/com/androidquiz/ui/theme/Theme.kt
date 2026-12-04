package br.com.androidquiz.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.androidquiz.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

object QuizSemanticColors {
    val successLight = Color(0xFF0E7A55)
    val successContainerLight = Color(0xFFD7F5E8)
    val successDark = Color(0xFF4ADEA8)
    val successContainerDark = Color(0xFF0A3D2C)

    val warningLight = Color(0xFFB45309)
    val warningContainerLight = Color(0xFFFEF3C7)
    val warningDark = Color(0xFFFBBF24)
    val warningContainerDark = Color(0xFF452806)

    val favoriteGold = Color(0xFFE09F1F)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF0D4F5C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC8EBF2),
    onPrimaryContainer = Color(0xFF04262D),
    secondary = Color(0xFF0E7A55),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD0F4E4),
    onSecondaryContainer = Color(0xFF052E1E),
    tertiary = Color(0xFF3F5E78),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCE8F4),
    onTertiaryContainer = Color(0xFF162B3D),
    error = Color(0xFFBA2D2F),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFCE4E4),
    onErrorContainer = Color(0xFF4A0C0E),
    background = Color(0xFFF6F9FA),
    onBackground = Color(0xFF111C20),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111C20),
    surfaceVariant = Color(0xFFE7EFF2),
    onSurfaceVariant = Color(0xFF415259),
    outline = Color(0xFF72858C),
    outlineVariant = Color(0xFFC7D5DA)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6AD0E3),
    onPrimary = Color(0xFF02313A),
    primaryContainer = Color(0xFF0E4956),
    onPrimaryContainer = Color(0xFFC8EBF2),
    secondary = Color(0xFF5CE0B0),
    onSecondary = Color(0xFF023824),
    secondaryContainer = Color(0xFF0C5239),
    onSecondaryContainer = Color(0xFFD0F4E4),
    tertiary = Color(0xFF9AC0E0),
    onTertiary = Color(0xFF12283A),
    tertiaryContainer = Color(0xFF2B4358),
    onTertiaryContainer = Color(0xFFDCE8F4),
    error = Color(0xFFFF8A87),
    onError = Color(0xFF5C0C0E),
    errorContainer = Color(0xFF7A1C1E),
    onErrorContainer = Color(0xFFFCE4E4),
    background = Color(0xFF0C1417),
    onBackground = Color(0xFFE4ECEF),
    surface = Color(0xFF131D21),
    onSurface = Color(0xFFE4ECEF),
    surfaceVariant = Color(0xFF202D33),
    onSurfaceVariant = Color(0xFFB5C4CA),
    outline = Color(0xFF7D9097),
    outlineVariant = Color(0xFF33434A)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun AndroidQuizTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
