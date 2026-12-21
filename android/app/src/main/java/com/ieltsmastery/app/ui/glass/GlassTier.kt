package com.ieltsmastery.app.ui.glass

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager

enum class GlassTier(val shortLabel: String, val description: String) {
    TIER_1_FULL_AGSL(
        shortLabel = "Tier 1 · AGSL",
        description = "Full AGSL refraction + dynamic specular rim",
    ),
    TIER_2_LIGHT_GLASS(
        shortLabel = "Tier 2 · Light",
        description = "Static blur + 1px hairline border",
    ),
    TIER_3_CRISP_FROST(
        shortLabel = "Tier 3 · Frost",
        description = "High-contrast translucent frost, zero live blur",
    ),
}

object GlassTierResolver {
    private const val SIX_GIB_BYTES: Long = 6L * 1024L * 1024L * 1024L

    fun resolve(
        sdkInt: Int,
        totalRamBytes: Long,
        isLowRamDevice: Boolean,
        isPowerSaveMode: Boolean,
    ): GlassTier {
        if (isPowerSaveMode || sdkInt < Build.VERSION_CODES.S) {
            return GlassTier.TIER_3_CRISP_FROST
        }
        if (sdkInt < Build.VERSION_CODES.TIRAMISU || isLowRamDevice || totalRamBytes <= SIX_GIB_BYTES) {
            return GlassTier.TIER_2_LIGHT_GLASS
        }
        return GlassTier.TIER_1_FULL_AGSL
    }

    fun detect(context: Context): GlassTier {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memInfo)

        return resolve(
            sdkInt = Build.VERSION.SDK_INT,
            totalRamBytes = memInfo.totalMem,
            isLowRamDevice = activityManager?.isLowRamDevice ?: false,
            isPowerSaveMode = powerManager?.isPowerSaveMode ?: false,
        )
    }
}
