package com.ieltsmastery.app.ui.glass

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect

/**
 * AGSL RuntimeShader implementing physical Liquid Glass over an underlying Academic Paper backdrop:
 * 1. Leaves pixels outside the floating rounded panel 100% razor-sharp.
 * 2. Applies subtle optical edge refraction + micro chromatic dispersion strictly within the bezel rim.
 * 3. Applies a fast 12-tap circular soft blur + dynamic academic paper tinting preserving >= 4.5:1 contrast.
 * 4. Adds a directional specular rim highlight driven by live touch/drag light position.
 */
object LiquidGlassShader {
    private const val AGSL_SOURCE = """
        uniform shader backdrop;
        uniform float4 uGlassRect;
        uniform float uCornerRadius;
        uniform float2 uLightPos;
        uniform float4 uTintColor;
        uniform float uBlurRadius;
        uniform float uRimSpecIntensity;

        float sdRoundedBox(float2 p, float2 halfSize, float radius) {
            float2 q = abs(p) - halfSize + float2(radius);
            return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - radius;
        }

        half4 main(float2 fragCoord) {
            if (uGlassRect.z <= uGlassRect.x || uGlassRect.w <= uGlassRect.y) {
                return backdrop.eval(fragCoord);
            }

            float2 center = 0.5 * (uGlassRect.xy + uGlassRect.zw);
            float2 halfSize = 0.5 * (uGlassRect.zw - uGlassRect.xy);
            float r = min(uCornerRadius, min(halfSize.x, halfSize.y));
            float2 local = fragCoord - center;
            float sdf = sdRoundedBox(local, halfSize, r);

            if (sdf > 1.5) {
                return backdrop.eval(fragCoord);
            }

            float mask = 1.0 - smoothstep(-1.0, 1.0, sdf);
            float insideDepth = max(-sdf, 0.0);

            // Compute optical surface normal via finite difference of rounded-box SDF
            float eps = 1.5;
            float gx = sdRoundedBox(local + float2(eps, 0.0), halfSize, r)
                     - sdRoundedBox(local - float2(eps, 0.0), halfSize, r);
            float gy = sdRoundedBox(local + float2(0.0, eps), halfSize, r)
                     - sdRoundedBox(local - float2(0.0, eps), halfSize, r);
            float2 normal2D = normalize(float2(gx, gy) + float2(1e-5, 0.0));

            // Edge refraction localized to the outer glass bezel (keeps center text clean)
            float rimWidth = max(r * 0.85, 22.0);
            float rimFactor = 1.0 - smoothstep(0.0, rimWidth, insideDepth);
            float refractStrength = rimFactor * rimFactor * 14.0;
            float2 refracted = fragCoord - normal2D * refractStrength;

            // 12-tap multi-layer circular blur on refracted backdrop
            float b1 = uBlurRadius * 0.55;
            float b2 = uBlurRadius;
            float4 acc = float4(backdrop.eval(refracted)) * 2.0;

            acc += float4(backdrop.eval(refracted + float2( b1,  0.0)));
            acc += float4(backdrop.eval(refracted + float2(-b1,  0.0)));
            acc += float4(backdrop.eval(refracted + float2( 0.0,  b1)));
            acc += float4(backdrop.eval(refracted + float2( 0.0, -b1)));

            acc += float4(backdrop.eval(refracted + float2( b2 * 0.866,  b2 * 0.500)));
            acc += float4(backdrop.eval(refracted + float2(-b2 * 0.866,  b2 * 0.500)));
            acc += float4(backdrop.eval(refracted + float2( b2 * 0.866, -b2 * 0.500)));
            acc += float4(backdrop.eval(refracted + float2(-b2 * 0.866, -b2 * 0.500)));
            acc += float4(backdrop.eval(refracted + float2( b2 * 0.500,  b2 * 0.866)));
            acc += float4(backdrop.eval(refracted + float2(-b2 * 0.500,  b2 * 0.866)));
            acc += float4(backdrop.eval(refracted + float2( b2 * 0.500, -b2 * 0.866)));
            acc += float4(backdrop.eval(refracted + float2(-b2 * 0.500, -b2 * 0.866)));

            float3 glassRgb = (acc / 14.0).rgb;

            // Subtle chromatic rim dispersion strictly at bezel edge
            float disp = rimFactor * 2.2;
            float rShift = float4(backdrop.eval(refracted + normal2D * disp)).r;
            float bShift = float4(backdrop.eval(refracted - normal2D * disp)).b;
            glassRgb.r = mix(glassRgb.r, rShift, rimFactor * 0.25);
            glassRgb.b = mix(glassRgb.b, bShift, rimFactor * 0.25);

            // Calibrated academic tint preserving >= 4.5:1 foreground contrast
            glassRgb = mix(glassRgb, uTintColor.rgb, uTintColor.a);

            // Dynamic specular rim highlight tracking user interaction light position
            float2 lightDir = normalize(uLightPos - fragCoord + float2(1e-5, -1.0));
            float bevelBand = smoothstep(5.5, 0.0, insideDepth);
            float directional = clamp(dot(-normal2D, lightDir), 0.0, 1.0);
            float topRim = clamp(-normal2D.y * 0.65 + 0.35, 0.0, 1.0);
            float spec = bevelBand * (0.28 * topRim + 0.72 * pow(directional, 2.0)) * uRimSpecIntensity;
            glassRgb += float3(spec);

            // Subtle inner shadow ring at bottom bezel for depth without heavy drop shadow
            float bottomDepth = bevelBand * clamp(normal2D.y, 0.0, 1.0) * 0.08;
            glassRgb -= float3(bottomDepth);

            float4 original = float4(backdrop.eval(fragCoord));
            float3 finalRgb = mix(original.rgb, clamp(glassRgb, 0.0, 1.0), mask);
            return half4(half3(finalRgb), half(original.a));
        }
    """

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun createShader(): RuntimeShader = RuntimeShader(AGSL_SOURCE)

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun buildRenderEffect(
        shader: RuntimeShader,
        glassRect: Rect,
        cornerRadiusPx: Float,
        lightPosition: Offset,
        tintColor: Color,
        blurRadiusPx: Float,
        specularIntensity: Float,
    ): RenderEffect {
        shader.setFloatUniform(
            "uGlassRect",
            glassRect.left,
            glassRect.top,
            glassRect.right,
            glassRect.bottom,
        )
        shader.setFloatUniform("uCornerRadius", cornerRadiusPx)
        shader.setFloatUniform("uLightPos", lightPosition.x, lightPosition.y)
        shader.setFloatUniform(
            "uTintColor",
            tintColor.red,
            tintColor.green,
            tintColor.blue,
            tintColor.alpha,
        )
        shader.setFloatUniform("uBlurRadius", blurRadiusPx)
        shader.setFloatUniform("uRimSpecIntensity", specularIntensity)

        return AndroidRenderEffect.createRuntimeShaderEffect(shader, "backdrop")
            .asComposeRenderEffect()
    }
}
