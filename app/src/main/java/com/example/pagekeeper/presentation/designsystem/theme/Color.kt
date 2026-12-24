package com.example.pagekeeper.presentation.designsystem.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val InkPrimary = Color(0xFF2C2926)
val InkSecondary = Color(0xFF706C61)
val PaperMain = Color(0xFFFDFCF8)
val SandCard = Color(0xFFE4CDA8)
val ParchmentActive = Color(0xFFF1EBDF)
val BronzePrimary = Color(0xFF8C7851)
val DividerWarm = Color(0xFFE1DDD0)
val FinishedGreen = Color(0xFF14AF62)
val AlertRed = Color(0xFFDC362E)
val WhiteSurface = Color(0xFFFFFFFF)

@Immutable
data class PageKeeperColors(
    val textPrimary: Color = InkPrimary,
    val textSecondary: Color = InkSecondary,
    val bgMain: Color = PaperMain,
    val bgCard: Color = SandCard,
    val bgActive: Color = ParchmentActive,
    val tabletBlockBg: Color = ParchmentActive,
    val primary: Color = BronzePrimary,
    val icons: Color = InkSecondary,
    val divider: Color = DividerWarm,
    val stateFinished: Color = FinishedGreen,
    val stateAlert: Color = AlertRed,
)

val LocalPageKeeperColors = staticCompositionLocalOf { PageKeeperColors() }

internal val PageKeeperLightColorScheme = lightColorScheme(
    primary = BronzePrimary,
    onPrimary = PaperMain,
    primaryContainer = SandCard,
    onPrimaryContainer = InkPrimary,
    secondary = ParchmentActive,
    onSecondary = InkPrimary,
    secondaryContainer = ParchmentActive,
    onSecondaryContainer = InkPrimary,
    background = PaperMain,
    onBackground = InkPrimary,
    surface = PaperMain,
    onSurface = InkPrimary,
    surfaceVariant = ParchmentActive,
    onSurfaceVariant = InkSecondary,
    outline = DividerWarm,
    outlineVariant = DividerWarm,
    error = AlertRed,
    onError = WhiteSurface,
)
