---
name: liquid-glass-ui
description: >-
  Use when designing, implementing, or reviewing Jetpack Compose Liquid Glass surfaces,
  AGSL RuntimeShaders, 3-tier Adaptive Performance Tiering, Spring physics motion,
  Android Haptics, or UI contrast/anti-plastic quality gates in this project.
---

# Liquid Glass UI & AGSL Shader Skill

Follow this runbook whenever building or editing visual components in `android/`.

## 1. Material Layer Check (Mandatory Before Coding)

- Is this component **floating chrome** (Bottom Bar, Draggable Bottom Sheet, Dialog, Toast, Mini Player, floating action card)?
  - **YES** → Use `LiquidGlassSurface` with 3-tier Adaptive Performance Tiering.
  - **NO** (Reading passage, Writing canvas, long study notes) → Use **Academic Paper Canvas** (`#FAF9F6` light / `#121417` dark, text `#1A1A1A` / `#ECEEF0`, `line-height: 1.7`). Never blur behind long text.

## 2. Adaptive Performance Tiering Detection

Implement deterministic tier detection in `ui/glass/GlassTier.kt`:

```kotlin
enum class GlassTier {
    TIER_1_FULL_AGSL,   // API 33+ & non-low-RAM (> 6GB) & not Power Save Mode
    TIER_2_LIGHT_GLASS, // API 31-32, OR API 33+ with RAM <= 6GB
    TIER_3_CRISP_FROST  // API 29-30, OR Power Save Mode active
}
```

Check conditions at runtime:
1. `PowerManager.isPowerSaveMode` → immediately downgrade to `TIER_3_CRISP_FROST`.
2. `Build.VERSION.SDK_INT < Build.VERSION_CODES.S` (API 29–30) → `TIER_3_CRISP_FROST`.
3. `Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU` (API 31–32) or `ActivityManager.MemoryInfo.totalMem <= 6L * 1024 * 1024 * 1024` → `TIER_2_LIGHT_GLASS`.
4. Otherwise (API 33+ with > 6GB RAM, e.g. Redmi Android 17 Adreno) → `TIER_1_FULL_AGSL`.

## 3. AGSL `RuntimeShader` Guidelines (Tier 1, API 33+)

Every Tier 1 Liquid Glass surface MUST combine three physical optical cues — never a flat translucent box:
1. **Dynamic Tinting & Multi-layer Softness:** Sample the backdrop / tinted depth field so underlying paper tone subtly carries through while preserving contrast.
2. **Subtle Edge Refraction:** Compute signed distance (`sdRoundedBox`) to the rounded container edge; apply a smooth refractive warp only within the rim band (`~8–16dp`) so the center stays optically clean for text legibility.
3. **Dynamic Specular Rim Highlight:** Modulate a crisp directional top-left / interaction-responsive specular highlight (`uLightPos` driven by scroll/drag offset or touch point) along the bezel edge.

Implementation checklist:
- Guard all `RuntimeShader` and `RenderEffect.createRuntimeShaderEffect` calls with `@RequiresApi(Build.VERSION_CODES.TIRAMISU)`.
- Memoize `RuntimeShader` instances via `remember` — never recompile AGSL source on recomposition frames.
- Update shader uniforms (`uResolution`, `uCornerRadius`, `uLightPos`, `uTintColor`) inside `drawWithCache` / `graphicsLayer` lambdas to avoid recomposition churn.

## 4. Fallback Specs (Tier 2 & Tier 3)

- **Tier 2 (`API 31–32` or `<= 6GB RAM`):** Use `RenderEffect.createBlurEffect(...)` (static radius) + translucent academic tint + crisp `1.dp` top-lit specular gradient border (`Brush.linearGradient`). No per-frame refraction uniforms.
- **Tier 3 (`API 29–30` or Battery Saver):** No real-time blur. Use a calibrated high-opacity frosted surface (`~0.90–0.94f` alpha over paper tokens) + `1.dp` hairline border so contrast stays `>= 4.5:1`.

## 5. Motion, Haptics & Anti-Plastic QA Gate

Before marking any UI task complete, verify every item:
- [ ] Zero default purple-blue gradients; only Deep Emerald `#1F5E4B` / Oxford Navy `#1D3557` + semantic colors.
- [ ] Zero heavy dark drop shadows; depth comes from refraction, subtle tinting, and hairline specular rims.
- [ ] All interactive transitions use `spring(dampingRatio = ..., stiffness = ...)` (no `LinearEasing` on UI chrome).
- [ ] Numbers, scores, and countdowns set `fontFeatureSettings = "tnum"`.
- [ ] Haptics wired via `View.performHapticFeedback` (`CONFIRM`, `CLOCK_TICK`, `SEGMENT_FREQUENT_TICK` with API guards).
- [ ] Contrast verified `>= 4.5:1` for primary text on both light (`#FAF9F6`) and dark (`#121417`) canvases.
- [ ] On device (`rish`), run `dumpsys gfxinfo <package>` after scrolling/interacting to confirm janky frames stay minimal and 90th/95th percentile frame time meets `<= 8.3ms` (120Hz) or `<= 16ms` (60Hz).
