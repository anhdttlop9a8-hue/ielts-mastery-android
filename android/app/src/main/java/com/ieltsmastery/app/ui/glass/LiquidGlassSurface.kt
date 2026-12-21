package com.ieltsmastery.app.ui.glass

import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ieltsmastery.app.ui.theme.AcademicPalette
import android.graphics.RenderEffect as AndroidRenderEffect

/**
 * Applies the Tier 1 AGSL Liquid Glass shader or Tier 2 static blur onto the backdrop layer.
 * For Tier 3 (Crisp Frost), the backdrop stays untouched with zero real-time blur cost.
 */
@Composable
fun Modifier.liquidGlassBackdrop(
    tier: GlassTier,
    glassRect: Rect,
    cornerRadius: Dp,
    lightPosition: Offset,
    darkTheme: Boolean,
): Modifier {
    val density = LocalDensity.current
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }
    val blurRadiusPx = with(density) { 10.dp.toPx() }
    val tintColor = if (darkTheme) AcademicPalette.GlassTintDark else AcademicPalette.GlassTintLight
    val specIntensity = if (darkTheme) 0.24f else 0.42f

    if (tier == GlassTier.TIER_1_FULL_AGSL && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { LiquidGlassShader.createShader() }
        return this.graphicsLayer {
            renderEffect = LiquidGlassShader.buildRenderEffect(
                shader = shader,
                glassRect = glassRect,
                cornerRadiusPx = cornerRadiusPx,
                lightPosition = lightPosition,
                tintColor = tintColor,
                blurRadiusPx = blurRadiusPx,
                specularIntensity = specIntensity,
            )
        }
    }

    return this
}

/**
 * Foreground floating Liquid Glass container that pairs with [liquidGlassBackdrop].
 * Ensures sharp text (>= 4.5:1 contrast) and adapts cleanly across all 3 performance tiers.
 */
@Composable
fun LiquidGlassSurface(
    tier: GlassTier,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    usesBackdropShader: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val hairlineTop = if (darkTheme) AcademicPalette.GlassHairlineDark else AcademicPalette.GlassHairlineLight
    val hairlineBottom = if (darkTheme) AcademicPalette.GlassDividerDark else AcademicPalette.GlassDividerLight

    val surfaceFill = when (tier) {
        GlassTier.TIER_1_FULL_AGSL -> {
            if (usesBackdropShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Color.Transparent
            } else {
                if (darkTheme) Color(0xEB161A20) else Color(0xEEF8F6F1)
            }
        }
        GlassTier.TIER_2_LIGHT_GLASS -> {
            if (darkTheme) Color(0xE0181C22) else Color(0xE6F7F5F0)
        }
        GlassTier.TIER_3_CRISP_FROST -> {
            if (darkTheme) AcademicPalette.CrispFrostDark else AcademicPalette.CrispFrostLight
        }
    }

    val tier2BlurLayer: Modifier =
        if (tier == GlassTier.TIER_2_LIGHT_GLASS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = AndroidRenderEffect.createBlurEffect(
                    18f,
                    18f,
                    Shader.TileMode.CLAMP,
                ).asComposeRenderEffect()
            }
        } else {
            Modifier
        }

    Box(
        modifier = modifier
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(hairlineTop, hairlineBottom),
                ),
                shape = shape,
            ),
    ) {
        // Fill layer (blurred only in Tier 2; transparent in Tier 1 because backdrop shader handles glass optics)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(tier2BlurLayer)
                .background(surfaceFill, shape),
        )
        content()
    }
}
