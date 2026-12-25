package com.taskflow.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taskflow.app.core.preferences.ColorTheme

private val Ink = Color(0xFF202822)
private val Moss = Color(0xFF476856)
private val MossDeep = Color(0xFF284538)
private val Paper = Color(0xFFF7F6F2)
private val Card = Color(0xFFFFFFFF)
private val Night = Color(0xFF171D19)
private val NightCard = Color(0xFF222A25)
private val Sage = Color(0xFFDCE8DD)
private val Clay = Color(0xFFB9684E)
private val Ocean = Color(0xFF335C78)
private val OceanDeep = Color(0xFF1D3D52)
private val Sky = Color(0xFFCBDCE8)
private val BlueNight = Color(0xFF101820)
private val BlueNightCard = Color(0xFF1A242C)

private val GreenLightColors = lightColorScheme(
    primary = Moss,
    onPrimary = Color.White,
    primaryContainer = Sage,
    onPrimaryContainer = MossDeep,
    secondary = Clay,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Color(0xFFECEBE5),
    onSurfaceVariant = Color(0xFF6D746E),
    outline = Color(0xFFD8D9D2),
    error = Color(0xFFB83F36),
)

private val GreenDarkColors = darkColorScheme(
    primary = Color(0xFFA8C9B0),
    onPrimary = Color(0xFF173321),
    primaryContainer = Color(0xFF334D3C),
    onPrimaryContainer = Color(0xFFD9EDDC),
    secondary = Color(0xFFE7A58C),
    background = Night,
    onBackground = Color(0xFFE7EAE5),
    surface = NightCard,
    onSurface = Color(0xFFE7EAE5),
    surfaceVariant = Color(0xFF303832),
    onSurfaceVariant = Color(0xFFB7BFB8),
    outline = Color(0xFF465149),
    error = Color(0xFFFFB4AB),
)

private val BlueLightColors = lightColorScheme(
    primary = Ocean,
    onPrimary = Color.White,
    primaryContainer = Sky,
    onPrimaryContainer = OceanDeep,
    secondary = Color(0xFFAA674A),
    background = Color(0xFFEEF2F5),
    onBackground = Ink,
    surface = Color(0xFFF7FAFC),
    onSurface = Ink,
    surfaceVariant = Color(0xFFDDE5EB),
    onSurfaceVariant = Color(0xFF52616D),
    outline = Color(0xFFBECAD2),
    error = Color(0xFFB83F36),
)

private val BlueDarkColors = darkColorScheme(
    primary = Color(0xFF88BAD8),
    onPrimary = Color(0xFF102634),
    primaryContainer = Color(0xFF25485C),
    onPrimaryContainer = Color(0xFFD8EBF5),
    secondary = Color(0xFFE6A88D),
    background = BlueNight,
    onBackground = Color(0xFFE7EAEC),
    surface = BlueNightCard,
    onSurface = Color(0xFFE7EAEC),
    surfaceVariant = Color(0xFF26333D),
    onSurfaceVariant = Color(0xFFC1CBD1),
    outline = Color(0xFF52616C),
    error = Color(0xFFFFB4AB),
)

private val AmoledColors = darkColorScheme(
    primary = Color(0xFF82BFFF),
    onPrimary = Color(0xFF071B2E),
    primaryContainer = Color(0xFF163A59),
    onPrimaryContainer = Color(0xFFD7E9FF),
    secondary = Color(0xFF9ACBFF),
    background = Color.Black,
    onBackground = Color(0xFFF2F5F8),
    surface = Color(0xFF15181C),
    onSurface = Color(0xFFF2F5F8),
    surfaceVariant = Color(0xFF252A30),
    onSurfaceVariant = Color(0xFFD0D5DB),
    outline = Color(0xFF626A74),
    error = Color(0xFFFFB4AB),
)

/**
 * Type scale matched to the sizes and weights the UI already used, so adopting
 * these styles does not visibly shift the design. Letter spacing is kept tight
 * on headings and neutral elsewhere, mirroring the previous hardcoded values.
 */
private val TaskflowTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-1).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp,
    ),
)

/** Corner radii already in use across cards, chips, fields and sheets. */
private val TaskflowShapes = Shapes(
    extraSmall = RoundedCornerShape(7.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

internal fun taskflowColorScheme(
    colorTheme: ColorTheme,
    darkTheme: Boolean,
) = when (colorTheme) {
    ColorTheme.GREEN -> if (darkTheme) GreenDarkColors else GreenLightColors
    ColorTheme.BLUE -> if (darkTheme) BlueDarkColors else BlueLightColors
    ColorTheme.AMOLED_BLACK -> AmoledColors
}

@Composable
fun TaskflowTheme(
    colorTheme: ColorTheme,
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colors = taskflowColorScheme(colorTheme = colorTheme, darkTheme = darkTheme)
    MaterialTheme(
        colorScheme = colors,
        typography = TaskflowTypography,
        shapes = TaskflowShapes,
        content = content,
    )
}
