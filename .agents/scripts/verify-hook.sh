#!/usr/bin/env sh
# Antigravity Stop hook: runs Rust compile check and Kotlin ktlintCheck when available.
# Follows the strict camelCase protojson Stop contract (docs/hooks.md).
set -u

export PATH="/data/user/0/com.agy/files/usr/bin:$PATH"
export HOME="${HOME:-/data/user/0/com.agy/files}"

# Read stdin payload without external JSON parsers
PAYLOAD="$(cat 2>/dev/null || true)"

# Avoid infinite continuation loops and ignore non-normal terminations
case "$PAYLOAD" in
  *'"continuationActive":true'*|*'"continuationActive": true'*)
    printf '{}\n'
    exit 0
    ;;
esac

case "$PAYLOAD" in
  *'"terminationReason":"NO_TOOL_CALL"'*|*'"terminationReason": "NO_TOOL_CALL"'*)
    ;;
  "")
    ;;
  *)
    printf '{}\n'
    exit 0
    ;;
esac

SCRIPT_DIR="$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)"
REPO_ROOT="$(CDPATH= cd -- "$SCRIPT_DIR/../.." && pwd)"
ERRORS=""

NL='
'

# 1. Rust check (if crate exists and cargo is installed)
if [ -f "$REPO_ROOT/rust/ielts_core/Cargo.toml" ] && command -v cargo >/dev/null 2>&1; then
  RUST_CMD="cargo check --manifest-path \"$REPO_ROOT/rust/ielts_core/Cargo.toml\""
  if command -v rustup >/dev/null 2>&1 && rustup target list --installed 2>/dev/null | grep -q '^aarch64-linux-android$'; then
    RUST_CMD="cargo check --manifest-path \"$REPO_ROOT/rust/ielts_core/Cargo.toml\" --target aarch64-linux-android"
  fi
  RUST_OUT="$(sh -c "$RUST_CMD" 2>&1)"
  RUST_RC=$?
  if [ "$RUST_RC" -ne 0 ]; then
    SNIPPET="$(printf '%s' "$RUST_OUT" | tail -n 20)"
    ERRORS="${ERRORS}Rust check failed:${NL}${SNIPPET}${NL}"
  fi
fi

# 2. Kotlin ktlintCheck (if Gradle wrapper, Java, and Android SDK are available locally)
if [ -x "$REPO_ROOT/android/gradlew" ] && command -v java >/dev/null 2>&1 && [ -n "${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}" ]; then
  GRADLE_OUT="$(cd "$REPO_ROOT/android" && ./gradlew ktlintCheck --console=plain 2>&1)"
  GRADLE_RC=$?
  if [ "$GRADLE_RC" -ne 0 ]; then
    SNIPPET="$(printf '%s' "$GRADLE_OUT" | tail -n 20)"
    ERRORS="${ERRORS}Gradle ktlintCheck failed:${NL}${SNIPPET}${NL}"
  fi
fi

if [ -n "$ERRORS" ]; then
  ESCAPED="$(printf '%s' "$ERRORS" | awk '
    BEGIN { ORS="" }
    {
      gsub(/\\/, "\\\\")
      gsub(/"/, "\\\"")
      gsub(/\t/, "\\t")
      gsub(/\r/, "")
      if (NR > 1) printf "\\n"
      printf "%s", $0
    }
  ')"
  printf '{"decision":"continue","reason":"Fix compile/lint errors before stopping:\\n%s"}\n' "$ESCAPED"
  exit 0
fi

printf '{}\n'
exit 0
