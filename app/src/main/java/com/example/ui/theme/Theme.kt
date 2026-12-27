package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.LogoBrandingEngine
import com.example.data.model.BrandingMode
import com.example.data.model.ThemeMode

enum class WindowWidthTier {
    COMPACT,  // < 600.dp (Mobile phones)
    MEDIUM,   // 600.dp .. 839.dp (Tablets, unfolded foldables)
    EXPANDED; // >= 840.dp (Large tablets, desktop ChromeOS)

    companion object {
        fun fromWidth(width: Dp): WindowWidthTier = when {
            width < 600.dp -> COMPACT
            width < 840.dp -> MEDIUM
            else -> EXPANDED
        }
    }
}

@Immutable
data class AdaptiveLayoutSpec(
    val tier: WindowWidthTier = WindowWidthTier.EXPANDED,
    val availableWidth: Dp = 1000.dp
) {
    val isCompact: Boolean get() = tier == WindowWidthTier.COMPACT
    val isMedium: Boolean get() = tier == WindowWidthTier.MEDIUM
    val isExpanded: Boolean get() = tier == WindowWidthTier.EXPANDED
    val supportsMultiColumn: Boolean get() = tier != WindowWidthTier.COMPACT
}

val LocalAdaptiveLayout = compositionLocalOf { AdaptiveLayoutSpec() }

@Immutable
data class ReplyPilotBrandTokens(
    val sidebarBackground: Color = ReplyPilotSidebarDark,
    val heroDeep: Color = ReplyPilotHeroDeep,
    val heroMid: Color = ReplyPilotHeroCharcoalMid,
    val primaryBrand: Color = ReplyPilotPrimaryGreen,
    val onPrimaryBrand: Color = Color.White,
    val accentSoft: Color = ReplyPilotLightGreen,
    val onAccentSoft: Color = ReplyPilotPrimaryGreen,
    val canvasBackground: Color = ReplyPilotCanvasLight,
    val subtleSurface: Color = ReplyPilotSubtleSurface,
    val tonalContainerHigh: Color = ReplyPilotSubtleSurfaceHigh,
    val charcoalSurface: Color = ReplyPilotHeroDeep,
    val charcoalElevated: Color = ReplyPilotHeroCharcoalMid,
    val onCharcoal: Color = Color.White,
    val onCharcoalMuted: Color = Color(0xFFA8B1BA),
    val cardBorder: Color = ReplyPilotBorderLight,
    val mutedText: Color = ReplyPilotTextMuted,
    val auraPrimary: Color = ReplyPilotPrimaryBright,
    val auraComplement: Color = ReplyPilotMintAccent,
    val heroHighlight: Color = ReplyPilotMintAccent,
    val chatCanvas: Color = ChatCanvasLight,
    val chatCanvasPattern: Color = ChatCanvasPatternLight,
    val chatBubbleIncoming: Color = ChatBubbleIncomingLight,
    val chatBubbleOutgoing: Color = ChatBubbleOutgoingLight,
    val chatBubbleNote: Color = ChatBubbleNoteLight,
    val chatReadTick: Color = ChatReadTickLight,
    val isCustomBrand: Boolean = false,
    val isDark: Boolean = false
)

val LocalBrandTokens = staticCompositionLocalOf { ReplyPilotBrandTokens() }

val ReplyPilotShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ReplyPilotTheme(
    brandingMode: BrandingMode = BrandingMode.DEFAULT,
    themeMode: ThemeMode = ThemeMode.LIGHT,
    primaryHex: String? = null,
    secondaryHex: String? = null,
    accentHex: String? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> systemDark
    }

    val useCustomPalette = brandingMode != BrandingMode.DEFAULT
    val brandPrimary = if (useCustomPalette) {
        LogoBrandingEngine.parseHexColor(primaryHex, ReplyPilotPrimaryGreen)
    } else {
        ReplyPilotPrimaryGreen
    }
    val brandSidebar = if (useCustomPalette) {
        LogoBrandingEngine.parseHexColor(secondaryHex, ReplyPilotSidebarDark)
    } else {
        ReplyPilotSidebarDark
    }
    val brandAccent = if (useCustomPalette) {
        LogoBrandingEngine.parseHexColor(accentHex, ReplyPilotLightGreen)
    } else {
        ReplyPilotLightGreen
    }
    val onBrandPrimary = LogoBrandingEngine.accessibleOnColor(brandPrimary)

    val atmosphere = LogoBrandingEngine.deriveAtmospherePalette(
        primary = brandPrimary,
        secondary = brandSidebar,
        isDark = useDark
    )

    val resolvedCanvasBg = if (useCustomPalette) {
        atmosphere.canvasBackground
    } else if (useDark) {
        ReplyPilotCanvasDark
    } else {
        ReplyPilotCanvasLight
    }
    val resolvedSubtleSurface = if (useCustomPalette) {
        atmosphere.subtleSurface
    } else if (useDark) {
        ReplyPilotCardElevatedDark
    } else {
        ReplyPilotSubtleSurface
    }
    val resolvedSurfaceVariant = if (useCustomPalette) {
        atmosphere.surfaceVariant
    } else if (useDark) {
        ReplyPilotCardElevatedDark
    } else {
        ReplyPilotSubtleSurface
    }
    val resolvedTonalHigh = if (useCustomPalette) {
        atmosphere.surfaceVariant
    } else if (useDark) {
        ReplyPilotCardHighestDark
    } else {
        ReplyPilotSubtleSurfaceHigh
    }
    val resolvedBorder = if (useCustomPalette) {
        atmosphere.cardBorder
    } else if (useDark) {
        ReplyPilotBorderDark
    } else {
        ReplyPilotBorderLight
    }
    val resolvedMutedText = if (useCustomPalette) {
        atmosphere.mutedText
    } else if (useDark) {
        ReplyPilotTextMutedDark
    } else {
        ReplyPilotTextMuted
    }
    val resolvedDarkCard = if (useCustomPalette) atmosphere.darkCardSurface else ReplyPilotCardDark
    val resolvedDarkElevated = if (useCustomPalette) atmosphere.darkElevatedSurface else ReplyPilotCardElevatedDark
    val resolvedAccentSoft = if (useDark) resolvedDarkElevated else brandAccent

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = brandPrimary,
            onPrimary = onBrandPrimary,
            primaryContainer = brandSidebar,
            onPrimaryContainer = ReplyPilotTextMainDark,
            secondary = brandPrimary.copy(alpha = 0.85f),
            onSecondary = Color.White,
            secondaryContainer = resolvedDarkElevated,
            onSecondaryContainer = ReplyPilotTextMainDark,
            tertiary = ReplyPilotMintAccent,
            onTertiary = ReplyPilotHeroDeep,
            background = resolvedCanvasBg,
            onBackground = ReplyPilotTextMainDark,
            surface = resolvedDarkCard,
            onSurface = ReplyPilotTextMainDark,
            surfaceVariant = resolvedDarkElevated,
            onSurfaceVariant = resolvedMutedText,
            surfaceContainerLowest = ReplyPilotCanvasDark,
            surfaceContainerLow = resolvedDarkCard,
            surfaceContainer = resolvedDarkElevated,
            surfaceContainerHigh = resolvedTonalHigh,
            surfaceContainerHighest = Color(0xFF333942),
            outline = resolvedBorder,
            outlineVariant = resolvedBorder.copy(alpha = 0.7f),
            error = Color(0xFFF87171),
            onError = Color(0xFF1F0505)
        )
    } else {
        lightColorScheme(
            primary = brandPrimary,
            onPrimary = onBrandPrimary,
            primaryContainer = brandAccent,
            onPrimaryContainer = ReplyPilotTextMain,
            secondary = brandSidebar,
            onSecondary = Color.White,
            secondaryContainer = brandAccent,
            onSecondaryContainer = ReplyPilotTextMain,
            tertiary = ReplyPilotPrimaryBright,
            onTertiary = Color.White,
            background = resolvedCanvasBg,
            onBackground = ReplyPilotTextMain,
            surface = ReplyPilotCardWhite,
            onSurface = ReplyPilotTextMain,
            surfaceVariant = resolvedSurfaceVariant,
            onSurfaceVariant = resolvedMutedText,
            surfaceContainerLowest = ReplyPilotCardWhite,
            surfaceContainerLow = ReplyPilotCanvasLight,
            surfaceContainer = resolvedSubtleSurface,
            surfaceContainerHigh = resolvedTonalHigh,
            surfaceContainerHighest = Color(0xFFDCDFE4),
            outline = resolvedBorder,
            outlineVariant = resolvedBorder.copy(alpha = 0.72f),
            error = StatusDanger,
            onError = Color.White
        )
    }

    val tokens = ReplyPilotBrandTokens(
        sidebarBackground = brandSidebar,
        heroDeep = if (useCustomPalette) atmosphere.heroDeep else ReplyPilotHeroDeep,
        heroMid = if (useCustomPalette) atmosphere.heroMid else ReplyPilotHeroCharcoalMid,
        primaryBrand = brandPrimary,
        onPrimaryBrand = onBrandPrimary,
        accentSoft = resolvedAccentSoft,
        onAccentSoft = if (useDark) (if (useCustomPalette) atmosphere.heroHighlight else ReplyPilotMintAccent) else brandPrimary,
        canvasBackground = resolvedCanvasBg,
        subtleSurface = resolvedSubtleSurface,
        tonalContainerHigh = resolvedTonalHigh,
        charcoalSurface = if (useCustomPalette) atmosphere.heroDeep else ReplyPilotHeroDeep,
        charcoalElevated = if (useCustomPalette) atmosphere.heroMid else ReplyPilotHeroCharcoalMid,
        onCharcoal = Color.White,
        onCharcoalMuted = Color(0xFFB4BDC6),
        cardBorder = resolvedBorder,
        mutedText = resolvedMutedText,
        auraPrimary = if (useCustomPalette) atmosphere.auraPrimary else ReplyPilotPrimaryBright,
        auraComplement = if (useCustomPalette) atmosphere.auraComplement else ReplyPilotMintAccent,
        heroHighlight = if (useCustomPalette) atmosphere.heroHighlight else ReplyPilotMintAccent,
        chatCanvas = if (useDark) ChatCanvasDark else ChatCanvasLight,
        chatCanvasPattern = if (useDark) ChatCanvasPatternDark else ChatCanvasPatternLight,
        chatBubbleIncoming = if (useDark) ChatBubbleIncomingDark else ChatBubbleIncomingLight,
        chatBubbleOutgoing = if (useDark) ChatBubbleOutgoingDark else ChatBubbleOutgoingLight,
        chatBubbleNote = if (useDark) ChatBubbleNoteDark else ChatBubbleNoteLight,
        chatReadTick = if (useDark) ChatReadTickDark else ChatReadTickLight,
        isCustomBrand = useCustomPalette,
        isDark = useDark
    )

    CompositionLocalProvider(LocalBrandTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ReplyPilotTypography,
            shapes = ReplyPilotShapes,
            content = content
        )
    }
}
