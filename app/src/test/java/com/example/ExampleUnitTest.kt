package com.example

import com.example.data.local.ChatWallpaperPreset
import com.example.data.repository.PhoneNormalizer
import com.example.ui.theme.AppThemePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun phoneNormalizer_matchesFormattedNumbers() {
        assertEquals("+255712345678", PhoneNormalizer.canonicalKey("+255 712-345-678"))
        assertTrue(PhoneNormalizer.numbersMatch("+255 712 345 678", "+255712345678"))
        assertFalse(PhoneNormalizer.numbersMatch("MPESA", "TIGO"))
    }

    @Test
    fun presets_resolveSafely() {
        assertEquals(AppThemePreset.ROMANTIC_RED, AppThemePreset.fromId("UNKNOWN"))
        assertEquals(AppThemePreset.DARK_MODE, AppThemePreset.fromId("DARK_MODE"))
        assertEquals(ChatWallpaperPreset.CRIMSON_SILK, ChatWallpaperPreset.fromId("CRIMSON_SILK"))
    }
}
