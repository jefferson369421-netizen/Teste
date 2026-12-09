package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.domain.entities.ThemePalette

data class PaletteSeed(
    val primaryDark: Color,
    val onPrimaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val primaryLight: Color,
    val onPrimaryLight: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val tertiaryAccent: Color,
)

object PaletteSeeds {
    val IndigoTech = PaletteSeed(
        primaryDark = Color(0xFF38BDF8),
        onPrimaryDark = Color(0xFF04243A),
        primaryContainerDark = Color(0xFF0C4A6E),
        onPrimaryContainerDark = Color(0xFFE0F2FE),
        primaryLight = Color(0xFF0284C7),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFE0F2FE),
        onPrimaryContainerLight = Color(0xFF0C4A6E),
        tertiaryAccent = Color(0xFF818CF8),
    )

    val Ocean = PaletteSeed(
        primaryDark = Color(0xFF60A5FA),
        onPrimaryDark = Color(0xFF062047),
        primaryContainerDark = Color(0xFF1E3A8A),
        onPrimaryContainerDark = Color(0xFFDBEAFE),
        primaryLight = Color(0xFF1D4ED8),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFDBEAFE),
        onPrimaryContainerLight = Color(0xFF1E3A8A),
        tertiaryAccent = Color(0xFF38BDF8),
    )

    val Emerald = PaletteSeed(
        primaryDark = Color(0xFF34D399),
        onPrimaryDark = Color(0xFF022C22),
        primaryContainerDark = Color(0xFF065F46),
        onPrimaryContainerDark = Color(0xFFD1FAE5),
        primaryLight = Color(0xFF059669),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFD1FAE5),
        onPrimaryContainerLight = Color(0xFF064E3B),
        tertiaryAccent = Color(0xFF2DD4BF),
    )

    val Amber = PaletteSeed(
        primaryDark = Color(0xFFFBBF24),
        onPrimaryDark = Color(0xFF3E2400),
        primaryContainerDark = Color(0xFF78350F),
        onPrimaryContainerDark = Color(0xFFFEF3C7),
        primaryLight = Color(0xFFD97706),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFEF3C7),
        onPrimaryContainerLight = Color(0xFF78350F),
        tertiaryAccent = Color(0xFFFB923C),
    )

    val Crimson = PaletteSeed(
        primaryDark = Color(0xFFFB7185),
        onPrimaryDark = Color(0xFF4C0519),
        primaryContainerDark = Color(0xFF881337),
        onPrimaryContainerDark = Color(0xFFFFE4E6),
        primaryLight = Color(0xFFE11D48),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFFE4E6),
        onPrimaryContainerLight = Color(0xFF881337),
        tertiaryAccent = Color(0xFFF43F5E),
    )

    val Amethyst = PaletteSeed(
        primaryDark = Color(0xFFC084FC),
        onPrimaryDark = Color(0xFF2E1065),
        primaryContainerDark = Color(0xFF581C87),
        onPrimaryContainerDark = Color(0xFFF3E8FF),
        primaryLight = Color(0xFF7C3AED),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFEDE9FE),
        onPrimaryContainerLight = Color(0xFF4C1D95),
        tertiaryAccent = Color(0xFFA855F7),
    )

    val Graphite = PaletteSeed(
        primaryDark = Color(0xFF94A3B8),
        onPrimaryDark = Color(0xFF0F172A),
        primaryContainerDark = Color(0xFF334155),
        onPrimaryContainerDark = Color(0xFFF1F5F9),
        primaryLight = Color(0xFF475569),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFE2E8F0),
        onPrimaryContainerLight = Color(0xFF1E293B),
        tertiaryAccent = Color(0xFF64748B),
    )

    val Turquoise = PaletteSeed(
        primaryDark = Color(0xFF2DD4BF),
        onPrimaryDark = Color(0xFF042F2E),
        primaryContainerDark = Color(0xFF115E59),
        onPrimaryContainerDark = Color(0xFFCCFBF1),
        primaryLight = Color(0xFF0D9488),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFCCFBF1),
        onPrimaryContainerLight = Color(0xFF134E4A),
        tertiaryAccent = Color(0xFF06B6D4),
    )

    val Orange = PaletteSeed(
        primaryDark = Color(0xFFFB923C),
        onPrimaryDark = Color(0xFF431407),
        primaryContainerDark = Color(0xFF7C2D12),
        onPrimaryContainerDark = Color(0xFFFFEDD5),
        primaryLight = Color(0xFFEA580C),
        onPrimaryLight = Color(0xFFFFFFFF),
        primaryContainerLight = Color(0xFFFFEDD5),
        onPrimaryContainerLight = Color(0xFF7C2D12),
        tertiaryAccent = Color(0xFFF59E0B),
    )

    fun forPalette(palette: ThemePalette): PaletteSeed = when (palette) {
        ThemePalette.INDIGO_TECH -> IndigoTech
        ThemePalette.OCEAN -> Ocean
        ThemePalette.EMERALD -> Emerald
        ThemePalette.AMBER -> Amber
        ThemePalette.CRIMSON -> Crimson
        ThemePalette.AMETHYST -> Amethyst
        ThemePalette.GRAPHITE -> Graphite
        ThemePalette.TURQUOISE -> Turquoise
        ThemePalette.ORANGE -> Orange
    }
}

// Superfícies Base — Modo Escuro
val DarkBg = Color(0xFF0B1120)
val DarkSurface = Color(0xFF111827)
val DarkSurfaceVariant = Color(0xFF1E293B)
val DarkOutline = Color(0xFF334155)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)

// Superfícies Base — Modo Claro Premium
val LightBg = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE2E8F0)
val LightOutline = Color(0xFFCBD5E1)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)

// Cores Semânticas Universais (Conferência)
val SemanticSuccessDark = Color(0xFF22C55E)
val SemanticSuccessContainerDark = Color(0xFF14532D)
val SemanticOnSuccessContainerDark = Color(0xFFDCFCE7)
val SemanticSuccessLight = Color(0xFF16A34A)
val SemanticSuccessContainerLight = Color(0xFFDCFCE7)
val SemanticOnSuccessContainerLight = Color(0xFF14532D)

val SemanticCriticalDark = Color(0xFFEF4444)
val SemanticCriticalContainerDark = Color(0xFF7F1D1D)
val SemanticOnCriticalContainerDark = Color(0xFFFEE2E2)
val SemanticCriticalLight = Color(0xFFDC2626)
val SemanticCriticalContainerLight = Color(0xFFFEE2E2)
val SemanticOnCriticalContainerLight = Color(0xFF7F1D1D)

val SemanticWarningDark = Color(0xFFF59E0B)
val SemanticWarningContainerDark = Color(0xFF78350F)
val SemanticOnWarningContainerDark = Color(0xFFFEF3C7)
val SemanticWarningLight = Color(0xFFD97706)
val SemanticWarningContainerLight = Color(0xFFFEF3C7)
val SemanticOnWarningContainerLight = Color(0xFF78350F)

data class ButtonColorSeed(
    val containerDark: Color,
    val onContainerDark: Color,
    val containerLight: Color,
    val onContainerLight: Color,
    val tonalContainerDark: Color,
    val onTonalContainerDark: Color,
    val tonalContainerLight: Color,
    val onTonalContainerLight: Color,
)

object ButtonColorPalette {
    val Green = ButtonColorSeed(
        containerDark = Color(0xFF16A34A),
        onContainerDark = Color(0xFFFFFFFF),
        containerLight = Color(0xFF15803D),
        onContainerLight = Color(0xFFFFFFFF),
        tonalContainerDark = Color(0xFF14532D),
        onTonalContainerDark = Color(0xFFDCFCE7),
        tonalContainerLight = Color(0xFFDCFCE7),
        onTonalContainerLight = Color(0xFF14532D),
    )
    val Blue = ButtonColorSeed(
        containerDark = Color(0xFF2563EB),
        onContainerDark = Color(0xFFFFFFFF),
        containerLight = Color(0xFF1D4ED8),
        onContainerLight = Color(0xFFFFFFFF),
        tonalContainerDark = Color(0xFF1E3A8A),
        onTonalContainerDark = Color(0xFFDBEAFE),
        tonalContainerLight = Color(0xFFDBEAFE),
        onTonalContainerLight = Color(0xFF1E3A8A),
    )
    val Indigo = ButtonColorSeed(
        containerDark = Color(0xFF4F46E5),
        onContainerDark = Color(0xFFFFFFFF),
        containerLight = Color(0xFF4338CA),
        onContainerLight = Color(0xFFFFFFFF),
        tonalContainerDark = Color(0xFF312E81),
        onTonalContainerDark = Color(0xFFE0E7FF),
        tonalContainerLight = Color(0xFFE0E7FF),
        onTonalContainerLight = Color(0xFF312E81),
    )
    val Teal = ButtonColorSeed(
        containerDark = Color(0xFF0D9488),
        onContainerDark = Color(0xFFFFFFFF),
        containerLight = Color(0xFF0F766E),
        onContainerLight = Color(0xFFFFFFFF),
        tonalContainerDark = Color(0xFF134E4A),
        onTonalContainerDark = Color(0xFFCCFBF1),
        tonalContainerLight = Color(0xFFCCFBF1),
        onTonalContainerLight = Color(0xFF134E4A),
    )
    val Amber = ButtonColorSeed(
        containerDark = Color(0xFFD97706),
        onContainerDark = Color(0xFFFFFFFF),
        containerLight = Color(0xFFB45309),
        onContainerLight = Color(0xFFFFFFFF),
        tonalContainerDark = Color(0xFF78350F),
        onTonalContainerDark = Color(0xFFFEF3C7),
        tonalContainerLight = Color(0xFFFEF3C7),
        onTonalContainerLight = Color(0xFF78350F),
    )
    val Orange = ButtonColorSeed(
        containerDark = Color(0xFFEA580C),
        onContainerDark = Color(0xFFFFFFFF),
        containerLight = Color(0xFFC2410C),
        onContainerLight = Color(0xFFFFFFFF),
        tonalContainerDark = Color(0xFF7C2D12),
        onTonalContainerDark = Color(0xFFFFEDD5),
        tonalContainerLight = Color(0xFFFFEDD5),
        onTonalContainerLight = Color(0xFF7C2D12),
    )
    val Purple = ButtonColorSeed(
        containerDark = Color(0xFF7C3AED),
        onContainerDark = Color(0xFFFFFFFF),
        containerLight = Color(0xFF6D28D9),
        onContainerLight = Color(0xFFFFFFFF),
        tonalContainerDark = Color(0xFF4C1D95),
        onTonalContainerDark = Color(0xFFEDE9FE),
        tonalContainerLight = Color(0xFFEDE9FE),
        onTonalContainerLight = Color(0xFF4C1D95),
    )
    val Crimson = ButtonColorSeed(
        containerDark = Color(0xFFE11D48),
        onContainerDark = Color(0xFFFFFFFF),
        containerLight = Color(0xFFBE123C),
        onContainerLight = Color(0xFFFFFFFF),
        tonalContainerDark = Color(0xFF881337),
        onTonalContainerDark = Color(0xFFFFE4E6),
        tonalContainerLight = Color(0xFFFFE4E6),
        onTonalContainerLight = Color(0xFF881337),
    )
}

