package com.shixu.pickwords.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.shixu.pickwords.model.ColorStyle

val Forest = Color(0xFF2E5B4E)
val ForestDeep = Color(0xFF17392E)
val MossLight = Color(0xFFD7E8DF)
val Clay = Color(0xFF7C5D3B)
val ClayLight = Color(0xFFF3E2CB)
val InkBlue = Color(0xFF4C6177)
val Paper = Color(0xFFF8F6F0)
val PaperWarm = Color(0xFFF2F0E8)
val Ink = Color(0xFF1B1C19)
val DarkForest = Color(0xFFA9D3C3)
val DarkBackground = Color(0xFF111815)

val LightColors = lightColorScheme(
    primary = Forest,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = MossLight,
    onPrimaryContainer = Color(0xFF102E25),
    secondary = Clay,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = ClayLight,
    onSecondaryContainer = Color(0xFF2F210F),
    tertiary = InkBlue,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDCE5EF),
    onTertiaryContainer = Color(0xFF101F2C),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE1E3DA),
    onSurfaceVariant = Color(0xFF44483F),
    outline = Color(0xFF74786E),
    outlineVariant = Color(0xFFC5C9BE),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = Color(0xFF30312D),
    inverseOnSurface = Color(0xFFF2F1EA),
    inversePrimary = DarkForest,
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF8F6F0),
    surfaceDim = Color(0xFFD9D8D1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F1EA),
    surfaceContainer = Color(0xFFECEAE3),
    surfaceContainerHigh = Color(0xFFE6E5DD),
    surfaceContainerHighest = Color(0xFFE0DFD7)
)

val DarkColors = darkColorScheme(
    primary = DarkForest,
    onPrimary = Color(0xFF10382B),
    primaryContainer = Color(0xFF254E41),
    onPrimaryContainer = Color(0xFFC7EADD),
    secondary = Color(0xFFE0C29F),
    onSecondary = Color(0xFF412F18),
    secondaryContainer = Color(0xFF5A4228),
    onSecondaryContainer = Color(0xFFF6E0C4),
    tertiary = Color(0xFFB3C8DE),
    onTertiary = Color(0xFF1F3245),
    tertiaryContainer = Color(0xFF33495F),
    onTertiaryContainer = Color(0xFFD3E4F7),
    background = DarkBackground,
    onBackground = Color(0xFFE2E4DE),
    surface = DarkBackground,
    onSurface = Color(0xFFE2E4DE),
    surfaceVariant = Color(0xFF414942),
    onSurfaceVariant = Color(0xFFC1C9C0),
    outline = Color(0xFF8A938A),
    outlineVariant = Color(0xFF414942),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFE2E4DE),
    inverseOnSurface = Color(0xFF2E312D),
    inversePrimary = Forest,
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF36413A),
    surfaceDim = Color(0xFF111815),
    surfaceContainerLowest = Color(0xFF0C120F),
    surfaceContainerLow = Color(0xFF18211C),
    surfaceContainer = Color(0xFF1C2621),
    surfaceContainerHigh = Color(0xFF27312C),
    surfaceContainerHighest = Color(0xFF313C36)
)

private data class Accents(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color
)

private data class MonetPalette(
    val light: Accents,
    val dark: Accents,
    val lightBackground: Color,
    val darkBackground: Color
)

private fun accents(
    primary: Long, primaryContainer: Long, onPrimaryContainer: Long,
    secondary: Long, secondaryContainer: Long, onSecondaryContainer: Long,
    tertiary: Long, tertiaryContainer: Long, onTertiaryContainer: Long
): Accents = Accents(
    primary = Color(primary),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer)
)

private fun darkAccents(
    primary: Long, onPrimary: Long, primaryContainer: Long, onPrimaryContainer: Long,
    secondary: Long, onSecondary: Long, secondaryContainer: Long, onSecondaryContainer: Long,
    tertiary: Long, onTertiary: Long, tertiaryContainer: Long, onTertiaryContainer: Long
): Accents = Accents(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary),
    onTertiary = Color(onTertiary),
    tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer)
)

private val WaterLilies = MonetPalette(
    light = accents(
        0xFF2F5D62, 0xFFCDE8E4, 0xFF0E3335,
        0xFF5F6F53, 0xFFE3EAD5, 0xFF252F1F,
        0xFF5D5C92, 0xFFE5E3F8, 0xFF29264D
    ),
    dark = darkAccents(
        0xFFA7D3CD, 0xFF0D3A3B, 0xFF245A5E, 0xFFC4EDE8,
        0xFFBCC8AE, 0xFF26321C, 0xFF46543B, 0xFFE6F0D9,
        0xFFC5C2EB, 0xFF2B2850, 0xFF474573, 0xFFE7E4FF
    ),
    lightBackground = Color(0xFFF5F7F2),
    darkBackground = Color(0xFF0F1514)
)

private val Iris = MonetPalette(
    light = accents(
        0xFF5F4B8B, 0xFFE9DFF8, 0xFF2E2149,
        0xFF7A5566, 0xFFF4DEE4, 0xFF351E28,
        0xFF4E6C86, 0xFFDAE7F2, 0xFF182C3A
    ),
    dark = darkAccents(
        0xFFD0C0F0, 0xFF332654, 0xFF4A3A70, 0xFFEDE2FF,
        0xFFE4C0D0, 0xFF3E2431, 0xFF6A4053, 0xFFFFE0EC,
        0xFFB8D0E5, 0xFF203443, 0xFF38556A, 0xFFD6E8F7
    ),
    lightBackground = Color(0xFFFAF6F8),
    darkBackground = Color(0xFF151116)
)

private val Poppy = MonetPalette(
    light = accents(
        0xFFA5442D, 0xFFF9DCCF, 0xFF3D0F05,
        0xFF6B6B3B, 0xFFECEBC5, 0xFF2B2D11,
        0xFF386D78, 0xFFD3EBEF, 0xFF102F35
    ),
    dark = darkAccents(
        0xFFF2B6A2, 0xFF4E180D, 0xFF7C3A26, 0xFFFFDBCF,
        0xFFD4CE9B, 0xFF333316, 0xFF51502D, 0xFFF2EDC3,
        0xFFA9D0D8, 0xFF0F343A, 0xFF2F5058, 0xFFCEEBF1
    ),
    lightBackground = Color(0xFFFBF5EE),
    darkBackground = Color(0xFF181110)
)

private val Haystacks = MonetPalette(
    light = accents(
        0xFF8A601F, 0xFFF6E4BF, 0xFF2E1F07,
        0xFF5D6B50, 0xFFE2EACB, 0xFF222A1A,
        0xFF48677A, 0xFFD7E5EE, 0xFF14272F
    ),
    dark = darkAccents(
        0xFFE8C27E, 0xFF452E06, 0xFF60461B, 0xFFFFE3AE,
        0xFFC2D1A8, 0xFF2A341E, 0xFF445139, 0xFFDEEACB,
        0xFFAECBDD, 0xFF17313E, 0xFF374F5D, 0xFFD2E7F3
    ),
    lightBackground = Color(0xFFF9F5EA),
    darkBackground = Color(0xFF16130D)
)

private fun blend(base: Color, target: Color, amount: Float): Color =
    Color(ColorUtils.blendARGB(base.toArgb(), target.toArgb(), amount))

private fun monetLight(palette: MonetPalette): ColorScheme {
    val background = palette.lightBackground
    val onSurface = Color(0xFF1C1B17)
    return lightColorScheme(
        primary = palette.light.primary,
        onPrimary = palette.light.onPrimary,
        primaryContainer = palette.light.primaryContainer,
        onPrimaryContainer = palette.light.onPrimaryContainer,
        secondary = palette.light.secondary,
        onSecondary = palette.light.onSecondary,
        secondaryContainer = palette.light.secondaryContainer,
        onSecondaryContainer = palette.light.onSecondaryContainer,
        tertiary = palette.light.tertiary,
        onTertiary = palette.light.onTertiary,
        tertiaryContainer = palette.light.tertiaryContainer,
        onTertiaryContainer = palette.light.onTertiaryContainer,
        background = background,
        onBackground = onSurface,
        surface = background,
        onSurface = onSurface,
        surfaceVariant = blend(background, Color(0xFF25231F), 0.075f),
        onSurfaceVariant = Color(0xFF4D4B44),
        outline = Color(0xFF79766E),
        outlineVariant = blend(background, Color(0xFF25231F), 0.15f),
        error = Color(0xFFB3261E),
        onError = Color.White,
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        inverseSurface = Color(0xFF30312D),
        inverseOnSurface = Color(0xFFF2F1EA),
        inversePrimary = palette.dark.primary,
        scrim = Color.Black,
        surfaceBright = blend(background, Color.White, 0.55f),
        surfaceDim = blend(background, Color.Black, 0.11f),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = blend(background, Color.White, 0.42f),
        surfaceContainer = blend(background, Color.White, 0.14f),
        surfaceContainerHigh = blend(background, Color(0xFF25231F), 0.06f),
        surfaceContainerHighest = blend(background, Color(0xFF25231F), 0.10f)
    )
}

private fun monetDark(palette: MonetPalette): ColorScheme {
    val background = palette.darkBackground
    val onSurface = Color(0xFFE7E3DC)
    return darkColorScheme(
        primary = palette.dark.primary,
        onPrimary = palette.dark.onPrimary,
        primaryContainer = palette.dark.primaryContainer,
        onPrimaryContainer = palette.dark.onPrimaryContainer,
        secondary = palette.dark.secondary,
        onSecondary = palette.dark.onSecondary,
        secondaryContainer = palette.dark.secondaryContainer,
        onSecondaryContainer = palette.dark.onSecondaryContainer,
        tertiary = palette.dark.tertiary,
        onTertiary = palette.dark.onTertiary,
        tertiaryContainer = palette.dark.tertiaryContainer,
        onTertiaryContainer = palette.dark.onTertiaryContainer,
        background = background,
        onBackground = onSurface,
        surface = background,
        onSurface = onSurface,
        surfaceVariant = blend(background, Color.White, 0.09f),
        onSurfaceVariant = Color(0xFFC8C4BB),
        outline = Color(0xFF938F87),
        outlineVariant = blend(background, Color.White, 0.18f),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        inverseSurface = Color(0xFFE7E3DC),
        inverseOnSurface = Color(0xFF302E2A),
        inversePrimary = palette.light.primary,
        scrim = Color.Black,
        surfaceBright = blend(background, Color.White, 0.24f),
        surfaceDim = blend(background, Color.Black, 0.16f),
        surfaceContainerLowest = blend(background, Color.Black, 0.30f),
        surfaceContainerLow = blend(background, Color.White, 0.045f),
        surfaceContainer = blend(background, Color.White, 0.075f),
        surfaceContainerHigh = blend(background, Color.White, 0.11f),
        surfaceContainerHighest = blend(background, Color.White, 0.16f)
    )
}

fun colorSchemeFor(style: ColorStyle, darkTheme: Boolean): ColorScheme {
    val palette = when (style) {
        ColorStyle.FOREST -> null
        ColorStyle.MONET_WATER_LILIES -> WaterLilies
        ColorStyle.MONET_IRIS -> Iris
        ColorStyle.MONET_POPPY -> Poppy
        ColorStyle.MONET_HAYSTACKS -> Haystacks
    }
    if (palette == null) return if (darkTheme) DarkColors else LightColors
    return if (darkTheme) monetDark(palette) else monetLight(palette)
}
