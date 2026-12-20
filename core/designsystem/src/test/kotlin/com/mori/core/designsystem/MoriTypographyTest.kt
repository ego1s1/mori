package com.mori.core.designsystem

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class MoriTypographyTest {

    @Test
    fun verifiesL1ToL4TypographyTokens() {
        // L1: Top bar title (28sp / 28sp, wght 900)
        assertEquals(28.sp, ScreenTitleSize)
        assertEquals(28.sp, ScreenTitleLineHeight)
        assertEquals(28.sp, TopBarTitleStyle.fontSize)
        assertEquals(28.sp, TopBarTitleStyle.lineHeight)
        assertEquals(FontWeight.Black, TopBarTitleStyle.fontWeight)

        // L2: titleLarge (22sp / 28sp, emphasized wght 700)
        assertEquals(22.sp, MoriTypography.titleLarge.fontSize)
        assertEquals(28.sp, MoriTypography.titleLarge.lineHeight)
        assertEquals(22.sp, MoriEmphasized.titleLarge.fontSize)
        assertEquals(28.sp, MoriEmphasized.titleLarge.lineHeight)
        assertEquals(FontWeight.Bold, MoriEmphasized.titleLarge.fontWeight)

        // L3: titleMedium (16sp / 24sp)
        assertEquals(16.sp, MoriTypography.titleMedium.fontSize)
        assertEquals(24.sp, MoriTypography.titleMedium.lineHeight)
        assertEquals(16.sp, MoriEmphasized.titleMedium.fontSize)
        assertEquals(24.sp, MoriEmphasized.titleMedium.lineHeight)

        // L4: bodyLarge (16sp / 24sp)
        assertEquals(16.sp, MoriTypography.bodyLarge.fontSize)
        assertEquals(24.sp, MoriTypography.bodyLarge.lineHeight)
        assertEquals(16.sp, MoriEmphasized.bodyLarge.fontSize)
        assertEquals(24.sp, MoriEmphasized.bodyLarge.lineHeight)
        assertEquals(FontWeight.SemiBold, MoriEmphasized.bodyLarge.fontWeight)

        // Emphasized displaySmall
        assertEquals(FontWeight.Bold, MoriEmphasized.displaySmall.fontWeight)
    }

    @Test
    fun appFontsProvidesAllNamedDisplayRoles() {
        val fonts = appFonts(darkTheme = false)
        val darkFonts = appFonts(darkTheme = true)

        assertNotNull(fonts.topBarTitle)
        assertNotNull(fonts.annotatedString)
        assertNotNull(fonts.displayFlex)
        assertNotNull(fonts.displayFlexMedium)
        assertNotNull(fonts.displayUnit)
        assertNotNull(fonts.displaySoft)

        assertNotNull(darkFonts.topBarTitle)
        assertNotNull(darkFonts.annotatedString)
        assertNotNull(darkFonts.displayFlex)
        assertNotNull(darkFonts.displayFlexMedium)
        assertNotNull(darkFonts.displayUnit)
        assertNotNull(darkFonts.displaySoft)
    }
}
