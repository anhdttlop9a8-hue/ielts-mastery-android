package com.ieltsmastery.app.ui.glass

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassTierResolverTest {
    private val eightGb = 8L * 1024L * 1024L * 1024L
    private val fourGb = 4L * 1024L * 1024L * 1024L

    @Test
    fun selectsTier1OnApi33PlusWithSufficientRam() {
        val tier = GlassTierResolver.resolve(
            sdkInt = 37,
            totalRamBytes = eightGb,
            isLowRamDevice = false,
            isPowerSaveMode = false,
        )
        assertEquals(GlassTier.TIER_1_FULL_AGSL, tier)
    }

    @Test
    fun downgradesToTier2OnApi31OrLowRam() {
        val api31Tier = GlassTierResolver.resolve(
            sdkInt = 31,
            totalRamBytes = eightGb,
            isLowRamDevice = false,
            isPowerSaveMode = false,
        )
        val lowRamTier = GlassTierResolver.resolve(
            sdkInt = 35,
            totalRamBytes = fourGb,
            isLowRamDevice = false,
            isPowerSaveMode = false,
        )
        assertEquals(GlassTier.TIER_2_LIGHT_GLASS, api31Tier)
        assertEquals(GlassTier.TIER_2_LIGHT_GLASS, lowRamTier)
    }

    @Test
    fun downgradesToTier3OnApi29OrPowerSaveMode() {
        val api29Tier = GlassTierResolver.resolve(
            sdkInt = 29,
            totalRamBytes = eightGb,
            isLowRamDevice = false,
            isPowerSaveMode = false,
        )
        val batterySaverTier = GlassTierResolver.resolve(
            sdkInt = 37,
            totalRamBytes = eightGb,
            isLowRamDevice = false,
            isPowerSaveMode = true,
        )
        assertEquals(GlassTier.TIER_3_CRISP_FROST, api29Tier)
        assertEquals(GlassTier.TIER_3_CRISP_FROST, batterySaverTier)
    }
}
