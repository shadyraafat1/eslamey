package com.example.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// --- YOUTH THEME: Deep Emerald Green & Champagne Gold ---
val EmeraldDeep = Color(0xFF0E4D3B)
val EmeraldMidnight = Color(0xFF071A15)
val EmeraldSurfaceDark = Color(0xFF0D2620)
val EmeraldContainerDark = Color(0xFF14382F)
val EmeraldSoftLight = Color(0xFFD9EFE7)
val GoldChampagne = Color(0xFFD4AF37)
val GoldLight = Color(0xFFF3DFA2)
val GoldDeep = Color(0xFF9E7B1C)
val IvoryBackground = Color(0xFFF6F8F6)
val IvorySurface = Color(0xFFFFFFFF)
val IvoryVariant = Color(0xFFEAF0ED)

val YouthLightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoftLight,
    onPrimaryContainer = Color(0xFF06291F),
    secondary = GoldDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBF1D3),
    onSecondaryContainer = Color(0xFF3E2D00),
    tertiary = Color(0xFF2B6B5A),
    onTertiary = Color.White,
    background = IvoryBackground,
    onBackground = Color(0xFF10211C),
    surface = IvorySurface,
    onSurface = Color(0xFF10211C),
    surfaceVariant = IvoryVariant,
    onSurfaceVariant = Color(0xFF425952),
    outline = Color(0xFFBFD0C9),
    error = Color(0xFFB83B3B),
    onError = Color.White
)

val YouthDarkColorScheme = darkColorScheme(
    primary = GoldChampagne,
    onPrimary = Color(0xFF1F1700),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = Color(0xFFD9F2E9),
    secondary = Color(0xFF56B898),
    onSecondary = Color(0xFF00241A),
    secondaryContainer = Color(0xFF1A4338),
    onSecondaryContainer = GoldLight,
    tertiary = GoldLight,
    onTertiary = Color(0xFF2A2000),
    background = EmeraldMidnight,
    onBackground = Color(0xFFECF4F1),
    surface = EmeraldSurfaceDark,
    onSurface = Color(0xFFECF4F1),
    surfaceVariant = Color(0xFF15342C),
    onSurfaceVariant = Color(0xFFADC4BC),
    outline = Color(0xFF2D5549),
    error = Color(0xFFF28B82),
    onError = Color(0xFF420808)
)

// --- GIRL THEME: Warm Pastel Luxury (Dusty Rose, Silk Ivory, Champagne Peach) ---
val RoseDusty = Color(0xFF9F5B6D)
val RoseSoftContainer = Color(0xFFFCE8EE)
val PeachChampagne = Color(0xFFD99F82)
val GirlIvoryBg = Color(0xFFFDF8F6)
val GirlNightBg = Color(0xFF191115)
val GirlNightSurface = Color(0xFF261A20)

val GirlLightColorScheme = lightColorScheme(
    primary = RoseDusty,
    onPrimary = Color.White,
    primaryContainer = RoseSoftContainer,
    onPrimaryContainer = Color(0xFF441825),
    secondary = Color(0xFFB57B5E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF8E6DC),
    onSecondaryContainer = Color(0xFF432312),
    tertiary = Color(0xFF6B8E7E),
    onTertiary = Color.White,
    background = GirlIvoryBg,
    onBackground = Color(0xFF2D1E23),
    surface = Color.White,
    onSurface = Color(0xFF2D1E23),
    surfaceVariant = Color(0xFFF4E9E6),
    onSurfaceVariant = Color(0xFF6D555D),
    outline = Color(0xFFDEC9CE),
    error = Color(0xFFBA424E),
    onError = Color.White
)

val GirlDarkColorScheme = darkColorScheme(
    primary = Color(0xFFEBAFC0),
    onPrimary = Color(0xFF461926),
    primaryContainer = Color(0xFF532836),
    onPrimaryContainer = Color(0xFFFFDCE6),
    secondary = PeachChampagne,
    onSecondary = Color(0xFF3E2010),
    secondaryContainer = Color(0xFF4A2E24),
    onSecondaryContainer = Color(0xFFFCE5D8),
    tertiary = Color(0xFF9AC5B2),
    onTertiary = Color(0xFF123025),
    background = GirlNightBg,
    onBackground = Color(0xFFF9ECF0),
    surface = GirlNightSurface,
    onSurface = Color(0xFFF9ECF0),
    surfaceVariant = Color(0xFF35242C),
    onSurfaceVariant = Color(0xFFD3B9C2),
    outline = Color(0xFF5B414B),
    error = Color(0xFFF499A3),
    onError = Color(0xFF470D14)
)

// --- KIDS THEME: Joyful Storybook Palette (Sky Teal, Leafy Green, Sunshine Amber) ---
val KidsTeal = Color(0xFF0D9488)
val KidsAmber = Color(0xFFF59E0B)
val KidsLeaf = Color(0xFF16A34A)
val KidsCreamBg = Color(0xFFFFFDF5)
val KidsNightBg = Color(0xFF0E1B24)
val KidsNightSurface = Color(0xFF162835)

val KidsLightColorScheme = lightColorScheme(
    primary = KidsTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFFD97706),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = KidsLeaf,
    onTertiary = Color.White,
    background = KidsCreamBg,
    onBackground = Color(0xFF152935),
    surface = Color.White,
    onSurface = Color(0xFF152935),
    surfaceVariant = Color(0xFFEAF5F2),
    onSurfaceVariant = Color(0xFF3F616B),
    outline = Color(0xFFBAE2DC),
    error = Color(0xFFDC2626),
    onError = Color.White
)

val KidsDarkColorScheme = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFFCD34D),
    onSecondary = Color(0xFF422006),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF052E16),
    background = KidsNightBg,
    onBackground = Color(0xFFEDF7FA),
    surface = KidsNightSurface,
    onSurface = Color(0xFFEDF7FA),
    surfaceVariant = Color(0xFF1F3647),
    onSurfaceVariant = Color(0xFFA7C7D4),
    outline = Color(0xFF33566B),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

// Semantic Accent Colors
val StatusOnTimeGreen = Color(0xFF1B8A5A)
val StatusLateAmber = Color(0xFFD98A1C)
val StatusMakeupBlue = Color(0xFF2F6FA8)
val EmergencyCrimson = Color(0xFFC0392B)
val EmergencyCrimsonDark = Color(0xFF8E241A)
