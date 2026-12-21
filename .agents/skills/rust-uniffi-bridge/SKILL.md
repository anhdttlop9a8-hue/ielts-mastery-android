---
name: rust-uniffi-bridge
description: >-
  Use when defining or updating Rust-to-Kotlin UniFFI bindings in rust/ielts_core,
  configuring cargo-ndk cross-compilation for arm64-v8a and armeabi-v7a, setting up
  JNA/ProGuard rules in Android, or debugging native JNI/ABI crashes.
---

# Rust–Kotlin UniFFI Bridge Skill

Follow this runbook whenever changing the FFI surface between `rust/ielts_core` and `android/`.

## 1. Crate Structure (`rust/ielts_core`)

Use proc-macro UniFFI (single source of truth in Rust, zero manual UDL drift):
- `Cargo.toml`:
  - `[lib]`: `name = "ielts_core"`, `crate-type = ["cdylib", "rlib"]` (`rlib` enables `cargo test` and CLI tools; `cdylib` produces `libielts_core.so`).
  - Dependencies: `uniffi = { version = "0.28", features = ["cli"] }` (pin exact minor version consistently between library and bindgen).
  - Binary target `src/bin/uniffi-bindgen.rs`:
    ```rust
    fn main() {
        uniffi::uniffi_bindgen_main()
    }
    ```
- `src/lib.rs`:
  - Call `uniffi::setup_scaffolding!();` once at crate root.
  - Annotate exported functions with `#[uniffi::export]`, data structs with `#[derive(uniffi::Record)]`, enums with `#[derive(uniffi::Enum)]`, and stateful handles (SQLite DB, FSRS engine) with `#[derive(uniffi::Object)]`.
  - Keep FFI boundaries coarse-grained (pass structured records or JSON strings rather than chatty per-field calls).
  - Never panic across FFI: return `Result<T, CoreError>` where `CoreError` derives `thiserror::Error` and `uniffi::Error`. Never name a `uniffi::Error` variant field `message` (use `detail` or `reason`) so it does not collide with Kotlin `Throwable.message`.

## 2. Cross-Compilation (`cargo-ndk`) & Kotlin Bindings Generation

Run in GitHub Actions CI (or any Linux/macOS host with Android NDK installed):

```bash
# 1. Build shared library into Android jniLibs (run from rust/ielts_core so cargo-ndk finds Cargo.toml)
cd rust/ielts_core
# Fast dev / primary device (Redmi arm64-v8a):
cargo ndk -t arm64-v8a --platform 29 -o ../../android/app/src/main/jniLibs build --release --lib

# Production release (both ABIs):
cargo ndk -t arm64-v8a -t armeabi-v7a --platform 29 -o ../../android/app/src/main/jniLibs build --release --lib

# 2. Generate Kotlin bindings directly from the compiled library
cargo run --features bindgen-cli --bin uniffi-bindgen -- \
  generate --library ../../android/app/src/main/jniLibs/arm64-v8a/libielts_core.so \
  --language kotlin \
  --out-dir ../../android/app/src/main/uniffi-generated
```

## 3. Android Gradle & R8/ProGuard Requirements

1. Add JNA AAR (MUST include `@aar` so `libjnidispatch.so` is packaged into the APK!):
   ```kotlin
   implementation("net.java.dev.jna:jna:5.15.0@aar")
   ```
2. Add keep rules in `android/app/proguard-rules.pro` so R8 release minification never breaks FFI:
   ```proguard
   -keep class com.sun.jna.** { *; }
   -keep class * implements com.sun.jna.** { *; }
   -keep class uniffi.ielts_core.** { *; }
   -dontwarn java.awt.**
   ```
3. Never commit generated `.so` binaries to Git (add `android/app/src/main/jniLibs/**/*.so` to `.gitignore`); let CI compile them fresh per commit/release.

## 4. ABI & Runtime Verification Checklist

- [ ] `cargo test --manifest-path rust/ielts_core/Cargo.toml` passes locally before pushing.
- [ ] APK inspection (`unzip -l app-release.apk | grep lib/`) confirms both `lib/arm64-v8a/libielts_core.so` and `lib/arm64-v8a/libjnidispatch.so` exist.
- [ ] On device (`rish`), install APK, launch activity, trigger the Rust call, and verify `logcat` shows zero `UnsatisfiedLinkError`, `NoClassDefFoundError`, or `SIGSEGV`.
