package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

@Immutable
data class ToviExtendedColors(
    val isDark: Boolean,
    val sageAccent: Color,
    val softBotanical: Color,
    val onSoftBotanical: Color,
    val softBotanicalContainer: Color,
    val emberAccent: Color,
    val onEmberAccent: Color,
    val subtleBorder: Color,
    val hairline: Color,
    val heroScrimStart: Color,
    val heroScrimEnd: Color,
    val quietText: Color,
    val chartTrack: Color,
    val glassSurface: Color,
    val navTranslucent: Color,
    val specularHighlight: Color,
    val glassRimStart: Color,
    val glassRimEnd: Color,
    val shadowTint: Color
)

val ForestExtendedColors = ToviExtendedColors(
    isDark = true,
    sageAccent = Sage,
    softBotanical = SoftBotanical,
    onSoftBotanical = OnSoftBotanical,
    softBotanicalContainer = BotanicalTintDark,
    emberAccent = Ember,
    onEmberAccent = OnEmberDark,
    subtleBorder = ForestOutlineVariant,
    hairline = MutedMist.copy(alpha = 0.12f),
    heroScrimStart = HeroScrimBottom,
    heroScrimEnd = HeroScrimTop,
    quietText = MistQuiet,
    chartTrack = ForestChartTrack,
    glassSurface = ForestGlassBacking,
    navTranslucent = ForestNavGlass,
    specularHighlight = MutedMist.copy(alpha = 0.14f),
    glassRimStart = MutedMist.copy(alpha = 0.26f),
    glassRimEnd = SoftBotanical.copy(alpha = 0.08f),
    shadowTint = DeepForest.copy(alpha = 0.72f)
)

val BotanicalExtendedColors = ToviExtendedColors(
    isDark = false,
    sageAccent = LightSage,
    softBotanical = LightBotanical,
    onSoftBotanical = LightOnBotanical,
    softBotanicalContainer = LightBotanicalContainer,
    emberAccent = LightEmber,
    onEmberAccent = LightOnEmber,
    subtleBorder = ParchmentOutlineVariant,
    hairline = DeepForest.copy(alpha = 0.10f),
    heroScrimStart = HeroScrimBottom,
    heroScrimEnd = HeroScrimTop,
    quietText = LightInkQuiet,
    chartTrack = ParchmentChartTrack,
    glassSurface = ParchmentGlassBacking,
    navTranslucent = ParchmentNavGlass,
    specularHighlight = ParchmentLowest.copy(alpha = 0.42f),
    glassRimStart = ParchmentLowest.copy(alpha = 0.60f),
    glassRimEnd = DeepForest.copy(alpha = 0.12f),
    shadowTint = DeepForest.copy(alpha = 0.18f)
)

val LocalToviColors = staticCompositionLocalOf { ForestExtendedColors }

val ToviShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

object ToviTheme {
    val colors: ToviExtendedColors
        @Composable get() = LocalToviColors.current
}

@Composable
fun ToviTheme(
    themeMode: ThemeMode = ThemeMode.FOREST_CALM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.FOREST_CALM -> true
        ThemeMode.BOTANICAL_LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDark) ForestCalmColorScheme else BotanicalLightColorScheme
    val extendedColors = if (useDark) ForestExtendedColors else BotanicalExtendedColors

    CompositionLocalProvider(LocalToviColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ToviTypography,
            shapes = ToviShapes,
            content = content
        )
    }
}
