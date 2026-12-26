package com.taskflow.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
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
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDCDAD2),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F2EC),
    surfaceContainer = Color(0xFFECEBE5),
    surfaceContainerHigh = Color(0xFFE6E5DE),
    surfaceContainerHighest = Color(0xFFE0DFD7),
    outlineVariant = Color(0xFFC9CBC2),
    secondaryContainer = Color(0xFFF3DCD0),
    onSecondaryContainer = Color(0xFF5F3120),
    tertiary = Color(0xFF5B7263),
    tertiaryContainer = Color(0xFFDDE8E0),
    onTertiaryContainer = Color(0xFF2E4236),)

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
    surfaceBright = Color(0xFF364139),
    surfaceDim = Night,
    surfaceContainerLowest = Color(0xFF111613),
    surfaceContainerLow = Color(0xFF1E2621),
    surfaceContainer = Color(0xFF252E28),
    surfaceContainerHigh = Color(0xFF303832),
    surfaceContainerHighest = Color(0xFF3A443D),
    outlineVariant = Color(0xFF3E4941),
    secondaryContainer = Color(0xFF5C3A2C),
    onSecondaryContainer = Color(0xFFF5D8CB),
    tertiary = Color(0xFFA9C4B5),
    tertiaryContainer = Color(0xFF33473B),
    onTertiaryContainer = Color(0xFFD7E8DC),)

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
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD6DEE5),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F6F9),
    surfaceContainer = Color(0xFFE8EEF2),
    surfaceContainerHigh = Color(0xFFE1E8EE),
    surfaceContainerHighest = Color(0xFFD9E2E9),
    outlineVariant = Color(0xFFC3CED6),
    secondaryContainer = Color(0xFFF0DCCF),
    onSecondaryContainer = Color(0xFF5C3524),
    tertiary = Color(0xFF5F7A72),
    tertiaryContainer = Color(0xFFDCEAE4),
    onTertiaryContainer = Color(0xFF2C443B),)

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
    surfaceBright = Color(0xFF2E3E4A),
    surfaceDim = BlueNight,
    surfaceContainerLowest = Color(0xFF0B1117),
    surfaceContainerLow = Color(0xFF151E26),
    surfaceContainer = Color(0xFF1C2731),
    surfaceContainerHigh = Color(0xFF26333D),
    surfaceContainerHighest = Color(0xFF31404C),
    outlineVariant = Color(0xFF3D4B56),
    secondaryContainer = Color(0xFF59392A),
    onSecondaryContainer = Color(0xFFF2D7C7),
    tertiary = Color(0xFF9FBFB2),
    tertiaryContainer = Color(0xFF2C4239),
    onTertiaryContainer = Color(0xFFD9EADF),)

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
    surfaceBright = Color(0xFF20262D),
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color.Black,
    surfaceContainer = Color(0xFF101317),
    surfaceContainerHigh = Color(0xFF1A1F25),
    surfaceContainerHighest = Color(0xFF252A30),
    outlineVariant = Color(0xFF343B44),
    secondaryContainer = Color(0xFF1D3D5C),
    onSecondaryContainer = Color(0xFFD7E9FF),
    tertiary = Color(0xFF9ACBFF),
    tertiaryContainer = Color(0xFF14324D),
    onTertiaryContainer = Color(0xFFD7E9FF),)


/**
 * Pastel identity for projects: a project's name hashes deterministically to
 * one of six container/content pairs, so the same project wears the same
 * colour in Projects, Search and on task-card category chips, across
 * launches and devices. Pastel is for projects only; priority and overdue
 * keep their own signal colours.
 */
data class ProjectColors(val container: Color, val content: Color)

private val ProjectPastelsLight = listOf(
    ProjectColors(Color(0xFFDCEBF7), Color(0xFF2F5D7C)), // blue
    ProjectColors(Color(0xFFDCEBDD), Color(0xFF35604A)), // green
    ProjectColors(Color(0xFFF6E7C8), Color(0xFF7A5518)), // amber
    ProjectColors(Color(0xFFF7DEDD), Color(0xFF8A3D42)), // rose
    ProjectColors(Color(0xFFE6DEF5), Color(0xFF58407E)), // violet
    ProjectColors(Color(0xFFD3ECEA), Color(0xFF27635F)), // teal
)

private val ProjectPastelsDark = listOf(
    ProjectColors(Color(0xFF24465E), Color(0xFFB9D9EF)),
    ProjectColors(Color(0xFF2C4A38), Color(0xFFBFE3C8)),
    ProjectColors(Color(0xFF54431F), Color(0xFFF0D9A0)),
    ProjectColors(Color(0xFF59343A), Color(0xFFF3C2C6)),
    ProjectColors(Color(0xFF44365E), Color(0xFFD8C9F2)),
    ProjectColors(Color(0xFF234B49), Color(0xFFAEE0DA)),
)

// AMOLED: same hues, containers pulled toward black so they sit on pitch black.
private val ProjectPastelsAmoled = listOf(
    ProjectColors(Color(0xFF1B3448), Color(0xFFA9CFEC)),
    ProjectColors(Color(0xFF21382A), Color(0xFFAFD9BA)),
    ProjectColors(Color(0xFF403218), Color(0xFFE8CC8F)),
    ProjectColors(Color(0xFF45272C), Color(0xFFEDB3B8)),
    ProjectColors(Color(0xFF342A4A), Color(0xFFCCBCEC)),
    ProjectColors(Color(0xFF1B3836), Color(0xFF9FD3CC)),
)

fun projectColors(name: String, background: Color): ProjectColors {
    val palette = when {
        background == Color.Black -> ProjectPastelsAmoled
        background.luminance() < 0.5f -> ProjectPastelsDark
        else -> ProjectPastelsLight
    }
    val index = Math.floorMod(name.trim().lowercase().hashCode(), palette.size)
    return palette[index]
}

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
