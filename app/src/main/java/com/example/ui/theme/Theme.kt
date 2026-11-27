package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

enum class KeyboardThemeStyle(
    val displayName: String,
    val description: String
) {
    INDIGO_GLOW("Indigo Glow", "Signature blue-purple studio keys"),
    CLASSIC_SLATE("Classic Slate", "Crisp high-contrast tactile keys"),
    CYBER_NEON("Cyber Neon", "Deep midnight keys with cyan glow"),
    SOFT_PASTEL("Soft Pastel", "Gentle lavender and sky surfaces")
}

data class KeyboardPalette(
    val boardBackground: Color,
    val keyBackground: Color,
    val specialKeyBackground: Color,
    val keyText: Color,
    val highlightBackground: Color,
    val highlightBorder: Color,
    val highlightText: Color,
    val pressedBackground: Color
)

fun resolveKeyboardPalette(style: KeyboardThemeStyle, isDark: Boolean): KeyboardPalette {
    return when (style) {
        KeyboardThemeStyle.INDIGO_GLOW -> if (isDark) {
            KeyboardPalette(
                boardBackground = Color(0xFF0F1326),
                keyBackground = Color(0xFF1D2442),
                specialKeyBackground = Color(0xFF282F59),
                keyText = Color(0xFFF3F4F6),
                highlightBackground = Color(0xFF4F46E5),
                highlightBorder = Color(0xFF22D3EE),
                highlightText = Color.White,
                pressedBackground = Color(0xFF3730A3)
            )
        } else {
            KeyboardPalette(
                boardBackground = Color(0xFFE7E9F7),
                keyBackground = Color(0xFFFFFFFF),
                specialKeyBackground = Color(0xFFD7DCF2),
                keyText = Color(0xFF1E1B4B),
                highlightBackground = Color(0xFF4F46E5),
                highlightBorder = Color(0xFF7C3AED),
                highlightText = Color.White,
                pressedBackground = Color(0xFFC7D2FE)
            )
        }

        KeyboardThemeStyle.CLASSIC_SLATE -> if (isDark) {
            KeyboardPalette(
                boardBackground = Color(0xFF111827),
                keyBackground = Color(0xFF1F2937),
                specialKeyBackground = Color(0xFF374151),
                keyText = Color(0xFFF9FAFB),
                highlightBackground = Color(0xFF3B82F6),
                highlightBorder = Color(0xFF93C5FD),
                highlightText = Color.White,
                pressedBackground = Color(0xFF4B5563)
            )
        } else {
            KeyboardPalette(
                boardBackground = Color(0xFFE5E7EB),
                keyBackground = Color(0xFFFFFFFF),
                specialKeyBackground = Color(0xFFD1D5DB),
                keyText = Color(0xFF111827),
                highlightBackground = Color(0xFF2563EB),
                highlightBorder = Color(0xFF1D4ED8),
                highlightText = Color.White,
                pressedBackground = Color(0xFFDBEAFE)
            )
        }

        KeyboardThemeStyle.CYBER_NEON -> KeyboardPalette(
            boardBackground = Color(0xFF070914),
            keyBackground = Color(0xFF11162B),
            specialKeyBackground = Color(0xFF1A1F3D),
            keyText = Color(0xFFE0F2FE),
            highlightBackground = Color(0xFF0891B2),
            highlightBorder = Color(0xFF22D3EE),
            highlightText = Color.White,
            pressedBackground = Color(0xFF164E63)
        )

        KeyboardThemeStyle.SOFT_PASTEL -> if (isDark) {
            KeyboardPalette(
                boardBackground = Color(0xFF1A172B),
                keyBackground = Color(0xFF282342),
                specialKeyBackground = Color(0xFF342D56),
                keyText = Color(0xFFEDE9FE),
                highlightBackground = Color(0xFF8B5CF6),
                highlightBorder = Color(0xFFC4B5FD),
                highlightText = Color.White,
                pressedBackground = Color(0xFF4C1D95)
            )
        } else {
            KeyboardPalette(
                boardBackground = Color(0xFFF3E8FF),
                keyBackground = Color(0xFFFFFFFF),
                specialKeyBackground = Color(0xFFE9D5FF),
                keyText = Color(0xFF3B0764),
                highlightBackground = Color(0xFF7C3AED),
                highlightBorder = Color(0xFF6D28D9),
                highlightText = Color.White,
                pressedBackground = Color(0xFFDDD6FE)
            )
        }
    }
}

private val DarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = Color(0xFF0F102B),
    primaryContainer = Color(0xFF2E2A6E),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = VioletSecondaryDark,
    onSecondary = Color(0xFF1E103D),
    secondaryContainer = Color(0xFF3B2170),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = CyanAccentLight,
    onTertiary = Color(0xFF042F38),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = CoralErrorDark,
    onError = Color(0xFF450A0A)
)

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = VioletSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = CyanAccent,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = CoralError,
    onError = Color.White
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TypingMasterTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
