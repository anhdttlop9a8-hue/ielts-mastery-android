---
description: Permanent architectural, visual, security, and quality guardrails for IELTS Mastery Android (Kotlin Compose + AGSL + Rust Core via UniFFI).
---

# IELTS Mastery Android — Permanent Project Guardrails (`AGENTS.md`)

These rules apply permanently across the entire repository. Follow them without exception.

## 1. Architecture Boundary Lock (Strict Separation)

| Layer | Directory | Ownership |
| :--- | :--- | :--- |
| **Rust Core (`ielts_core`)** | `rust/ielts_core/` | ALL core domain & compute logic: FSRS-5 scheduling, offline-first SQLite persistence, IELTS 0.0–9.0 band calculation & half-band rounding, Smart Error Log, Content Pack SHA-256 verification & QA validation, A4 print-ready HTML5/CSS3 exam generation, audio VAD processing. Exposed to Kotlin exclusively through `UniFFI`. |
| **Android Native UI** | `android/` | ALL UI, Jetpack Compose screens, AGSL `RuntimeShader`, 3-tier fallback surfaces, Spring animations, Haptic Feedback, Navigation, Focus Mode, `Media3 ExoPlayer`, `AudioRecord`/`Oboe`, `CameraX` + `ML Kit OCR`, `PrintManager` + WebView `PrintDocumentAdapter`, `Credential Manager`, `WorkManager` + `PackageInstaller` auto-updater. |

- **NEVER** re-implement IELTS scoring, band rounding, FSRS scheduling, or Content Pack validation inside Kotlin.
- **NEVER** pull Android UI/framework concepts into `ielts_core`.
- Keep the APK shell lightweight (`< 40 MB`). Heavy stage curricula, Opus audio, and practice packs live in downloadable `.pack` Content Packs.

## 2. Visual Design Guardrails (Anti-"Plastic" UI Policy)

### Strictly Forbidden
- Default AI purple-to-blue gradients.
- Heavy, muddy drop shadows.
- Opaque/cloudy fake glassmorphism lacking physical light depth.
- Glass blur surfaces placed behind long-form Reading passages or Writing editors.
- Fake/non-functional placeholder controls (`"Coming soon"`, disabled stub tabs).
- Rigid linear easing on interactive UI transitions.

### Two Mandatory Material Layers
1. **Layer 1 — Liquid Glass (Floating Chrome Only):**
   - Applies to: Floating Bottom Bar, Draggable Question Bottom Sheet, Dialogs, Toasts, Mini Audio Player, and floating control cards.
   - Must obey 3-tier Adaptive Performance Tiering (see `.agents/skills/liquid-glass-ui/SKILL.md`):
     - **Tier 1 (API 33+ & capable GPU):** Full AGSL `RuntimeShader` (multi-layer dynamic tinting + edge refraction + dynamic specular highlight). Target `<= 8.3ms` (120fps) or `<= 16ms` (60fps).
     - **Tier 2 (API 31–32 or RAM `<= 6GB`):** Static `RenderEffect` blur + crisp 1px specular border, no dynamic refraction. Target `<= 16ms`.
     - **Tier 3 (API 29–30 or Battery Saver):** High-contrast calibrated translucent frost, real-time blur disabled. Target `<= 16ms`.
2. **Layer 2 — Academic Paper Canvas (Long-Form Reading & Writing):**
   - Light mode background `#FAF9F6`, text `#1A1A1A`.
   - Dark mode background `#121417`, text `#ECEEF0`.
   - Reading body line-height: `1.7`.

### Locked Color & Typography Tokens
- **Primary Academic Accent:** Deep Emerald `#1F5E4B` (alternate Oxford Navy `#1D3557`).
- **Semantic Colors:** Correct `#15803D`, Wrong `#B91C1C`, Highlights `#FEF08A` / `#BAE6FD` / `#FBCFE8`.
- **Typography:** Reading passages use `Newsreader` or `Literata`; UI chrome, scores, and countdown timers use `Inter` / `Plus Jakarta Sans` with `tnum` (`tabular-nums`) enabled.
- **Contrast Gate:** Text contrast ratio MUST be `>= 4.5:1` across all tiers and themes.
- **Motion & Haptics:** Spring physics (`Spring.DampingRatio*` / `Spring.Stiffness*`) + synchronized Android Haptic Feedback (`CONFIRM`, `CLOCK_TICK`, `SEGMENT_FREQUENT_TICK`).
- **Focus Mode:** All timed tests MUST hide the floating navigation bar.

## 3. Security Guardrails (Zero-Leak Policy)

- **NEVER** hardcode AI, LLM, TTS, Supabase service-role, or any secret API keys in Kotlin, Rust, XML, `BuildConfig`, or committed Gradle properties.
- **NEVER** commit Android release keystores (`.jks` / `.keystore`) or signing passwords; store them strictly in GitHub Actions Secrets.
- Default AI/TTS mode for this project is **BYOK + Offline Free**: user-provided API keys and OAuth tokens MUST be encrypted with **Android Keystore**.
- In-app APK updates MUST verify a 100% **SHA-256** digest match against `latest.json` / `checksums.sha256` before invoking `PackageInstaller`.

## 4. Content & Pedagogical Integrity

- Every Reading answer MUST include an exact substring `evidence_quote` present verbatim in the passage, verified programmatically in `ielts_core`.
- Every TFNG / YNNG question MUST include a `logic_proof` proving direct contradiction vs. absent information.
- Writing AI grading MUST enforce strict JSON output (4 criteria `0.0–9.0` in `0.5` steps, official rounded overall, `error_spans`, and at most 3 `band_upgrades` at Band 7.0 and 8.0).

## 5. Build, CI & Device Verification

- **Primary Test Device:** Redmi `25102RKBEC` (Android 17 / API 37 / `arm64-v8a` / Adreno GPU — Tier 1 Full Liquid Glass).
- **CI Pipeline:** Full Android NDK (`cargo-ndk`) + UniFFI binding generation + Gradle APK build/signing runs in **GitHub Actions** (`ubuntu-latest`).
- **Local Verification:** On this Android ARM64 host, run native `cargo check` / `cargo test` for `ielts_core` and install CI-built APKs via `rish` (`pm install -r`). Never claim a build or test passes without real output.
