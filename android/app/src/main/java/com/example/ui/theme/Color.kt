package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// =============================================================================
// TOVI Official Forest Calm Palette (Primary — Dark)
// Single source of truth for app UI and Android home-screen widgets.
// =============================================================================
val DeepForest = Color(0xFF17211B)        // Primary dark background
val ForestSurfaceLow = Color(0xFF1C2720)  // Quiet card layer
val ForestSurface = Color(0xFF202D25)     // Resting tonal surface
val ForestSurfaceHigh = Color(0xFF27362D) // Raised pill / control track
val ForestSurfaceTop = Color(0xFF2F4035)  // Interactive focus layer

val Sage = Color(0xFF526B59)              // Primary controls & selected surfaces
val SageSoft = Color(0xFF627E6A)          // Subtle emphasis
val SageDeep = Color(0xFF2B3D31)          // Tonal selected tint

val MutedMist = Color(0xFFD5DDD6)         // Primary light text (~11.6:1 on DeepForest)
val MistOnPrimary = Color(0xFFEBF0EC)     // High-contrast light text on Sage (~5.1:1)
val MistSecondary = Color(0xFFA6B4A8)     // Secondary text (>=5.8:1 on ForestSurface)
val MistQuiet = Color(0xFF8C9B8F)         // Quiet labels (>=4.7:1 on ForestSurface)

val Ember = Color(0xFFD87945)             // Rare important actions & highlights
val EmberContainer = Color(0xFF3E261B)    // Restrained warm tint
val OnEmberDark = Color(0xFF1B100A)       // High-contrast dark ink on Ember (~5.8:1)
val OnEmberContainerDark = Color(0xFFF0C6AE)

val SoftBotanical = Color(0xFF83C99D)     // Positive states & gentle accents (official logo)
val OnSoftBotanical = Color(0xFF102016)   // High-contrast dark ink on SoftBotanical (~8.8:1)
val BotanicalTintDark = Color(0xFF1F3829) // Subtle positive pill tint

val ForestOutline = Color(0xFF314237)
val ForestOutlineVariant = Color(0xFF28352D)
val ForestChartTrack = Color(0xFF25322A)
val ForestError = Color(0xFFE08B7B)
val ForestOnError = Color(0xFF24100C)
val ForestGlassBacking = Color(0xDB1A251E)
val ForestNavGlass = Color(0xEC16201A)

// =============================================================================
// TOVI Botanical Light Palette (Alternative — Warm natural paper; never harsh white)
// =============================================================================
val ParchmentBg = Color(0xFFEDEAE0)       // Warm natural paper base
val ParchmentLow = Color(0xFFE7E3D8)      // Quiet card surface
val ParchmentSurface = Color(0xFFE2DDD1)  // Resting card layer
val ParchmentHigh = Color(0xFFD8D3C5)     // Track / raised control
val ParchmentTop = Color(0xFFCEC8B9)      // Active border / divider
val ParchmentLowest = Color(0xFFF1EEE6)   // Subtle bright paper plane

val LightSage = Sage                      // Same brand Sage anchor (#526B59)
val LightOnPrimary = Color(0xFFF3F1EA)    // High-contrast light ink on Sage (~5.4:1)
val LightSageContainer = Color(0xFFD1DDD4)

val LightInk = DeepForest                 // Deep Forest ink (~13.7:1 on ParchmentBg)
val LightInkMuted = Color(0xFF47564B)     // Secondary ink (>=5.8:1 on ParchmentSurface)
val LightInkQuiet = Color(0xFF56635A)     // Quiet labels (>=4.6:1 on ParchmentSurface)

val LightEmber = Color(0xFFC26430)
val LightOnEmber = Color(0xFF1B100A)      // High-contrast dark ink on LightEmber (~4.7:1)
val LightEmberContainer = Color(0xFFF0DDD0)
val OnEmberContainerLight = Color(0xFF431E0C)

val LightBotanical = Color(0xFF2C6947)    // WCAG AA botanical positive on parchment & containers
val LightOnBotanical = Color(0xFFF2F6F3)  // High-contrast light ink on LightBotanical (~6.1:1)
val LightBotanicalContainer = Color(0xFFE1EEE5) // Soft sage pill tint (>=5.2:1 with LightBotanical)
val OnLightBotanicalContainer = Color(0xFF173123)

val ParchmentOutline = Color(0xFFC2BDB0)
val ParchmentOutlineVariant = Color(0xFFD0CBBF)
val ParchmentChartTrack = Color(0xFFD6D1C4)
val LightError = Color(0xFFA94635)
val LightOnError = Color(0xFFF8F0EE)
val ParchmentGlassBacking = Color(0xE0F2EFE7)
val ParchmentNavGlass = Color(0xF0EFECE4)

// Dark scrim ink shared by photo-backed hero surfaces in BOTH themes
val HeroScrimTop = Color(0x6617211B)
val HeroScrimBottom = Color(0xEB17211B)
val HeroPillBackdrop = Color(0xA617211B)
val HeroOutline = Color(0x73D5DDD6)

val ForestCalmColorScheme = darkColorScheme(
    primary = Sage,
    onPrimary = MistOnPrimary,
    primaryContainer = SageDeep,
    onPrimaryContainer = MutedMist,
    secondary = SoftBotanical,
    onSecondary = OnSoftBotanical,
    secondaryContainer = BotanicalTintDark,
    onSecondaryContainer = SoftBotanical,
    tertiary = Ember,
    onTertiary = OnEmberDark,
    tertiaryContainer = EmberContainer,
    onTertiaryContainer = OnEmberContainerDark,
    background = DeepForest,
    onBackground = MutedMist,
    surface = ForestSurfaceLow,
    onSurface = MutedMist,
    surfaceVariant = ForestSurface,
    onSurfaceVariant = MistSecondary,
    surfaceContainerLowest = DeepForest,
    surfaceContainerLow = ForestSurfaceLow,
    surfaceContainer = ForestSurface,
    surfaceContainerHigh = ForestSurfaceHigh,
    surfaceContainerHighest = ForestSurfaceTop,
    outline = ForestOutline,
    outlineVariant = ForestOutlineVariant,
    error = ForestError,
    onError = ForestOnError
)

val BotanicalLightColorScheme = lightColorScheme(
    primary = LightSage,
    onPrimary = LightOnPrimary,
    primaryContainer = LightSageContainer,
    onPrimaryContainer = LightInk,
    secondary = LightBotanical,
    onSecondary = LightOnBotanical,
    secondaryContainer = LightBotanicalContainer,
    onSecondaryContainer = OnLightBotanicalContainer,
    tertiary = LightEmber,
    onTertiary = LightOnEmber,
    tertiaryContainer = LightEmberContainer,
    onTertiaryContainer = OnEmberContainerLight,
    background = ParchmentBg,
    onBackground = LightInk,
    surface = ParchmentLow,
    onSurface = LightInk,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = ParchmentLowest,
    surfaceContainerLow = ParchmentLow,
    surfaceContainer = ParchmentSurface,
    surfaceContainerHigh = ParchmentHigh,
    surfaceContainerHighest = ParchmentTop,
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutlineVariant,
    error = LightError,
    onError = LightOnError
)
