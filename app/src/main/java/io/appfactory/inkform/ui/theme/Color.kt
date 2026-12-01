package io.appfactory.inkform.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Light Mode — "Warm Vellum Folio"
val VellumPaperBackground = Color(0xFFFBF9F4)
val CottonStationerySurface = Color(0xFFF4F0E6)
val CrispFolioCard = Color(0xFFFFFFFF)
val DeskTrayContainer = Color(0xFFEFEAD9)
val PressedSealContainer = Color(0xFFE4DEC8)

val PrussianInkPrimary = Color(0xFF1D3557)
val PrussianInkOnPrimary = Color(0xFFFFFFFF)
val InkWashContainer = Color(0xFFD7E2F1)
val InkWashOnContainer = Color(0xFF0E1F38)

val ArchivalVerdigrisSecondary = Color(0xFF2B5B4E)
val ArchivalVerdigrisOnSecondary = Color(0xFFFFFFFF)
val VerdigrisWashContainer = Color(0xFFD4EBE3)
val VerdigrisWashOnContainer = Color(0xFF0E2B22)

val BrassNibTertiary = Color(0xFFB5832A)
val BrassInkTextLight = Color(0xFF855910)
val BrassNibOnTertiary = Color(0xFFFFFFFF)
val BrassHighlightContainer = Color(0xFFF7E8C8)
val BrassHighlightOnContainer = Color(0xFF3D2703)

@Composable
fun highContrastBrassInk(): Color = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
    WarmLampBrassTertiary
} else {
    BrassInkTextLight
}

@Composable
fun adaptInkColorForSurface(argbHex: Long): Color {
    val isDarkBg = MaterialTheme.colorScheme.background.luminance() < 0.5f
    return when {
        !isDarkBg && argbHex == 0xFFB5832AL -> BrassInkTextLight
        !isDarkBg -> Color(argbHex)
        argbHex == 0xFF1D3557L -> LuminousPrussianPrimary
        argbHex == 0xFF161B22L -> IvoryInkOnSurface
        argbHex == 0xFF8B1E24L -> DarkCrimsonError
        argbHex == 0xFFB5832AL -> WarmLampBrassTertiary
        argbHex == 0xFF2B5B4EL -> LuminousVerdigrisSecondary
        else -> Color(argbHex)
    }
}

val WaxSealError = Color(0xFFB42318)
val WaxSealOnError = Color(0xFFFFFFFF)
val WaxSealErrorContainer = Color(0xFFFEE4E2)
val WaxSealOnErrorContainer = Color(0xFF55160C)

val DraftingLeadOutline = Color(0xFF8C8474)
val VellumRuleOutlineVariant = Color(0xFFDBD3C2)
val FountainInkOnSurface = Color(0xFF161B22)
val GraphiteAnnotationOnSurfaceVariant = Color(0xFF4E5561)

// Dark Mode — "Drafting Slate & Brass Lamp"
val DraftingSlateBackground = Color(0xFF12161D)
val MidnightFolioSurface = Color(0xFF171C24)
val SlateCardSurfaceLow = Color(0xFF1D2430)
val SlateTrayContainer = Color(0xFF232B39)
val SlatePressedContainer = Color(0xFF2C3647)

val LuminousPrussianPrimary = Color(0xFF8EB4E6)
val LuminousPrussianOnPrimary = Color(0xFF0A1D36)
val DarkInkWashContainer = Color(0xFF1B365D)
val DarkInkWashOnContainer = Color(0xFFDCE8FA)

val LuminousVerdigrisSecondary = Color(0xFF6EE7B7)
val LuminousVerdigrisOnSecondary = Color(0xFF062E22)
val DarkVerdigrisContainer = Color(0xFF133A2E)
val DarkVerdigrisOnContainer = Color(0xFFC7F9E5)

val WarmLampBrassTertiary = Color(0xFFE5B45B)
val WarmLampBrassOnTertiary = Color(0xFF3A2503)
val DarkBrassContainer = Color(0xFF4A3309)
val DarkBrassOnContainer = Color(0xFFFCE8BC)

val DarkCrimsonError = Color(0xFFF87171)
val DarkCrimsonOnError = Color(0xFF450A0A)
val DarkCrimsonErrorContainer = Color(0xFF4C1111)
val DarkCrimsonOnErrorContainer = Color(0xFFFFDAD8)

val SlateOutline = Color(0xFF667080)
val SlateRuleOutlineVariant = Color(0xFF2B3342)
val IvoryInkOnSurface = Color(0xFFF2EFE9)
val SlateAnnotationOnSurfaceVariant = Color(0xFFB7BFC9)

val InkFormLightColorScheme =
    lightColorScheme(
        primary = PrussianInkPrimary,
        onPrimary = PrussianInkOnPrimary,
        primaryContainer = InkWashContainer,
        onPrimaryContainer = InkWashOnContainer,
        secondary = ArchivalVerdigrisSecondary,
        onSecondary = ArchivalVerdigrisOnSecondary,
        secondaryContainer = VerdigrisWashContainer,
        onSecondaryContainer = VerdigrisWashOnContainer,
        tertiary = BrassNibTertiary,
        onTertiary = BrassNibOnTertiary,
        tertiaryContainer = BrassHighlightContainer,
        onTertiaryContainer = BrassHighlightOnContainer,
        error = WaxSealError,
        onError = WaxSealOnError,
        errorContainer = WaxSealErrorContainer,
        onErrorContainer = WaxSealOnErrorContainer,
        background = VellumPaperBackground,
        onBackground = FountainInkOnSurface,
        surface = CottonStationerySurface,
        onSurface = FountainInkOnSurface,
        surfaceVariant = DeskTrayContainer,
        onSurfaceVariant = GraphiteAnnotationOnSurfaceVariant,
        surfaceContainerLowest = CrispFolioCard,
        surfaceContainerLow = CrispFolioCard,
        surfaceContainer = DeskTrayContainer,
        surfaceContainerHigh = PressedSealContainer,
        surfaceContainerHighest = Color(0xFFD9D1B9),
        outline = DraftingLeadOutline,
        outlineVariant = VellumRuleOutlineVariant,
    )

val InkFormDarkColorScheme =
    darkColorScheme(
        primary = LuminousPrussianPrimary,
        onPrimary = LuminousPrussianOnPrimary,
        primaryContainer = DarkInkWashContainer,
        onPrimaryContainer = DarkInkWashOnContainer,
        secondary = LuminousVerdigrisSecondary,
        onSecondary = LuminousVerdigrisOnSecondary,
        secondaryContainer = DarkVerdigrisContainer,
        onSecondaryContainer = DarkVerdigrisOnContainer,
        tertiary = WarmLampBrassTertiary,
        onTertiary = WarmLampBrassOnTertiary,
        tertiaryContainer = DarkBrassContainer,
        onTertiaryContainer = DarkBrassOnContainer,
        error = DarkCrimsonError,
        onError = DarkCrimsonOnError,
        errorContainer = DarkCrimsonErrorContainer,
        onErrorContainer = DarkCrimsonOnErrorContainer,
        background = DraftingSlateBackground,
        onBackground = IvoryInkOnSurface,
        surface = MidnightFolioSurface,
        onSurface = IvoryInkOnSurface,
        surfaceVariant = SlateTrayContainer,
        onSurfaceVariant = SlateAnnotationOnSurfaceVariant,
        surfaceContainerLowest = Color(0xFF0E1117),
        surfaceContainerLow = SlateCardSurfaceLow,
        surfaceContainer = SlateTrayContainer,
        surfaceContainerHigh = SlatePressedContainer,
        surfaceContainerHighest = Color(0xFF354155),
        outline = SlateOutline,
        outlineVariant = SlateRuleOutlineVariant,
    )
