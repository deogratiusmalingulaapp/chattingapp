package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Romantic Core Brand Palette
val DeepRomanticRed = Color(0xFF9B0A2B)
val CrimsonDark = Color(0xFF6A041D)
val RosePink = Color(0xFFE91E63)
val SoftPink = Color(0xFFF48FB1)
val BlushPink = Color(0xFFFCE4EC)
val LightRose = Color(0xFFFFF0F4)
val Burgundy = Color(0xFF7B0D2C)
val WarmWhite = Color(0xFFFFFBFC)
val SoftCream = Color(0xFFFFF6F8)
val DarkCharcoal = Color(0xFF1A1115)
val DarkSurface = Color(0xFF28191F)
val DarkSurfaceElevated = Color(0xFF362129)

// Bubble Defaults
val IncomingBubbleLight = Color(0xFFFFFFFF)
val OutgoingBubbleRomantic = Color(0xFFF8BBD0)
val OutgoingBubbleCrimson = Color(0xFF9B0A2B)
val BubbleTextDark = Color(0xFF2B141C)
val BubbleTextMuted = Color(0xFF7A5663)

// Status Colors
val StatusDeliveredBlue = Color(0xFF1E88E5)
val StatusSentMuted = Color(0xFF7A5663)
val StatusErrorRed = Color(0xFFD32F2F)
val UnreadBadgeRed = Color(0xFFC2185B)

enum class AppThemePreset(
    val id: String,
    val label: String,
    val primaryColor: Color,
    val accentColor: Color,
    val backgroundColor: Color,
    val surfaceColor: Color,
    val outgoingBubbleColor: Color,
    val incomingBubbleColor: Color,
    val isDark: Boolean = false
) {
    ROMANTIC_RED(
        id = "ROMANTIC_RED",
        label = "Romantic Red",
        primaryColor = Color(0xFF9B0A2B),
        accentColor = Color(0xFFE91E63),
        backgroundColor = Color(0xFFFFF5F7),
        surfaceColor = Color(0xFFFFFFFF),
        outgoingBubbleColor = Color(0xFFF8BBD0),
        incomingBubbleColor = Color(0xFFFFFFFF)
    ),
    ROSE_PINK(
        id = "ROSE_PINK",
        label = "Rose Pink",
        primaryColor = Color(0xFFD81B60),
        accentColor = Color(0xFFFF4081),
        backgroundColor = Color(0xFFFFF0F5),
        surfaceColor = Color(0xFFFFFFFF),
        outgoingBubbleColor = Color(0xFFF48FB1),
        incomingBubbleColor = Color(0xFFFFFFFF)
    ),
    BURGUNDY(
        id = "BURGUNDY",
        label = "Burgundy",
        primaryColor = Color(0xFF6A041D),
        accentColor = Color(0xFFC2185B),
        backgroundColor = Color(0xFFFDF2F4),
        surfaceColor = Color(0xFFFFFFFF),
        outgoingBubbleColor = Color(0xFFF3C6D3),
        incomingBubbleColor = Color(0xFFFFFFFF)
    ),
    SOFT_PINK(
        id = "SOFT_PINK",
        label = "Soft Pink",
        primaryColor = Color(0xFFEC407A),
        accentColor = Color(0xFFF06292),
        backgroundColor = Color(0xFFFFF8FA),
        surfaceColor = Color(0xFFFFFFFF),
        outgoingBubbleColor = Color(0xFFFCE4EC),
        incomingBubbleColor = Color(0xFFFFFFFF)
    ),
    CLASSIC_WHITE(
        id = "CLASSIC_WHITE",
        label = "Classic White",
        primaryColor = Color(0xFFB71C1C),
        accentColor = Color(0xFFE91E63),
        backgroundColor = Color(0xFFFFFFFF),
        surfaceColor = Color(0xFFFAFAFA),
        outgoingBubbleColor = Color(0xFFFFEBEE),
        incomingBubbleColor = Color(0xFFF5F5F5)
    ),
    DARK_MODE(
        id = "DARK_MODE",
        label = "Dark Mode",
        primaryColor = Color(0xFF9B0A2B),
        accentColor = Color(0xFFFF5C8D),
        backgroundColor = Color(0xFF160E12),
        surfaceColor = Color(0xFF24161C),
        outgoingBubbleColor = Color(0xFF6D112E),
        incomingBubbleColor = Color(0xFF2D1D24),
        isDark = true
    ),
    CUSTOM(
        id = "CUSTOM",
        label = "Custom Theme",
        primaryColor = Color(0xFF9B0A2B),
        accentColor = Color(0xFFE91E63),
        backgroundColor = Color(0xFFFFF5F7),
        surfaceColor = Color(0xFFFFFFFF),
        outgoingBubbleColor = Color(0xFFF8BBD0),
        incomingBubbleColor = Color(0xFFFFFFFF)
    );

    companion object {
        fun fromId(id: String?): AppThemePreset =
            entries.firstOrNull { it.id == id } ?: ROMANTIC_RED
    }
}
