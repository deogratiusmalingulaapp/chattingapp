package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class LoveChatExtendedColors(
    val headerBackground: Color,
    val headerContent: Color,
    val incomingBubble: Color,
    val outgoingBubble: Color,
    val bubbleTextIncoming: Color,
    val bubbleTextOutgoing: Color,
    val accentPink: Color,
    val softContainer: Color,
    val dividerRose: Color,
    val isDark: Boolean
)

val LocalLoveChatColors = staticCompositionLocalOf {
    LoveChatExtendedColors(
        headerBackground = DeepRomanticRed,
        headerContent = Color.White,
        incomingBubble = Color.White,
        outgoingBubble = OutgoingBubbleRomantic,
        bubbleTextIncoming = BubbleTextDark,
        bubbleTextOutgoing = BubbleTextDark,
        accentPink = RosePink,
        softContainer = BlushPink,
        dividerRose = Color(0xFFF3D6DF),
        isDark = false
    )
}

val LoveChatShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LoveChatTheme(
    themePreset: AppThemePreset = AppThemePreset.ROMANTIC_RED,
    customPrimaryColor: Color? = null,
    customAccentColor: Color? = null,
    followSystemDark: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = themePreset.isDark || (followSystemDark && systemDark)

    val primary = if (themePreset == AppThemePreset.CUSTOM && customPrimaryColor != null) {
        customPrimaryColor
    } else {
        themePreset.primaryColor
    }

    val accent = if (themePreset == AppThemePreset.CUSTOM && customAccentColor != null) {
        customAccentColor
    } else {
        themePreset.accentColor
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = primary,
            onPrimaryContainer = Color(0xFFFFD9E2),
            secondary = SoftPink,
            onSecondary = Color(0xFF3E001D),
            secondaryContainer = Color(0xFF4A1828),
            onSecondaryContainer = Color(0xFFFFD9E2),
            tertiary = RosePink,
            background = DarkCharcoal,
            onBackground = Color(0xFFF7E9EE),
            surface = DarkSurface,
            onSurface = Color(0xFFF7E9EE),
            surfaceVariant = DarkSurfaceElevated,
            onSurfaceVariant = Color(0xFFD5B9C3),
            outline = Color(0xFF5D3B47),
            error = Color(0xFFFF6B81),
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = BlushPink,
            onPrimaryContainer = CrimsonDark,
            secondary = accent,
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFFFD9E4),
            onSecondaryContainer = CrimsonDark,
            tertiary = Burgundy,
            background = themePreset.backgroundColor,
            onBackground = BubbleTextDark,
            surface = themePreset.surfaceColor,
            onSurface = BubbleTextDark,
            surfaceVariant = Color(0xFFFAE6EC),
            onSurfaceVariant = BubbleTextMuted,
            outline = Color(0xFFE7C4CF),
            error = StatusErrorRed,
            onError = Color.White
        )
    }

    val extended = if (useDark) {
        LoveChatExtendedColors(
            headerBackground = primary,
            headerContent = Color.White,
            incomingBubble = DarkSurfaceElevated,
            outgoingBubble = Color(0xFF6D112E),
            bubbleTextIncoming = Color(0xFFF7E9EE),
            bubbleTextOutgoing = Color.White,
            accentPink = accent,
            softContainer = Color(0xFF361D26),
            dividerRose = Color(0xFF452833),
            isDark = true
        )
    } else {
        LoveChatExtendedColors(
            headerBackground = primary,
            headerContent = Color.White,
            incomingBubble = themePreset.incomingBubbleColor,
            outgoingBubble = themePreset.outgoingBubbleColor,
            bubbleTextIncoming = BubbleTextDark,
            bubbleTextOutgoing = BubbleTextDark,
            accentPink = accent,
            softContainer = BlushPink,
            dividerRose = Color(0xFFF3D5DF),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalLoveChatColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LoveChatTypography,
            shapes = LoveChatShapes,
            content = content
        )
    }
}
