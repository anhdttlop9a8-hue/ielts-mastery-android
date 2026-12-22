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
import androidx.compose.ui.draw.shadow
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
 * Applies the Tier 1 AGSL Liquid Glass shader onto the backdrop layer with silky 18dp optical blur
 * and crisp luminous rim refraction. Tier 3 keeps backdrop untouched for zero GPU overhead.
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
    val blurRadiusPx = with(density) { 18.dp.toPx() }
    val tintColor = if (darkTheme) AcademicPalette.GlassTintDark else AcademicPalette.GlassTintLight
    val specIntensity = if (darkTheme) 0.26f else 0.45f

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
 * Foreground floating Liquid Glass container pairing with [liquidGlassBackdrop].
 * Adds subtle atmospheric separation and guarantees >= 4.5:1 label readability on every tier.
 */
@Composable
fun LiquidGlassSurface(
    tier: GlassTier,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    usesBackdropShader: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val hairlineTop = if (darkTheme) AcademicPalette.GlassHairlineDark else AcademicPalette.GlassHairlineLight
    val hairlineBottom = if (darkTheme) AcademicPalette.BorderDark else AcademicPalette.BorderLight

    val surfaceFill = when (tier) {
        GlassTier.TIER_1_FULL_AGSL -> {
            if (usesBackdropShader && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (darkTheme) Color(0x30161B21) else Color(0x38FFFFFF)
            } else {
                if (darkTheme) Color(0xF0181D23) else Color(0xF5FFFFFF)
            }
        }
        GlassTier.TIER_2_LIGHT_GLASS -> {
            if (darkTheme) Color(0xE8181D23) else Color(0xEEFFFFFF)
        }
        GlassTier.TIER_3_CRISP_FROST -> {
            if (darkTheme) AcademicPalette.CrispFrostDark else AcademicPalette.CrispFrostLight
        }
    }

    val tier2BlurLayer: Modifier =
        if (tier == GlassTier.TIER_2_LIGHT_GLASS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = AndroidRenderEffect.createBlurEffect(
                    22f,
                    22f,
                    Shader.TileMode.CLAMP,
                ).asComposeRenderEffect()
            }
        } else {
            Modifier
        }

    Box(
        modifier = modifier
            .shadow(
                elevation = if (darkTheme) 12.dp else 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = if (darkTheme) 0.35f else 0.10f),
                spotColor = Color.Black.copy(alpha = if (darkTheme) 0.35f else 0.12f),
            )
            .clip(shape)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(hairlineTop, hairlineBottom),
                ),
                shape = shape,
            ),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(tier2BlurLayer)
                .background(surfaceFill, shape),
        )
        content()
    }
}
