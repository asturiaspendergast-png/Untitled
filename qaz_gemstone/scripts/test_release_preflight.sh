#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "=== QAZ GEMSTONE Preflight Fixture Self-Test (Roadmap 034) ==="

# 1. Valid archive must pass (allow local container .env if present in live workspace)
QAZ_ALLOW_LOCAL_ENV=1 bash "$ROOT_DIR/scripts/release_preflight.sh" >/dev/null
echo "[PASS] Fixture 0: Valid workspace archive passed."

TMP_FIXTURE="$(mktemp -d)"
trap 'rm -rf "$TMP_FIXTURE"' EXIT

copy_repo_skeleton() {
  local dst="$1"
  rm -rf "$dst"
  mkdir -p "$dst"
  cp -a "$ROOT_DIR/metadata.json" "$ROOT_DIR/README.md" "$ROOT_DIR/THIRD_PARTY_NOTICES.md" \
    "$ROOT_DIR/settings.gradle.kts" "$ROOT_DIR/build.gradle.kts" "$ROOT_DIR/gradlew" "$ROOT_DIR/gradlew.bat" "$dst/"
  cp -a "$ROOT_DIR/config" "$ROOT_DIR/docs" "$ROOT_DIR/scripts" "$ROOT_DIR/gradle" "$ROOT_DIR/.github" "$dst/"
  mkdir -p "$dst/app/src/main/assets"
  cp -a "$ROOT_DIR/app/build.gradle.kts" "$dst/app/"
  cp -a "$ROOT_DIR/app/src/main/AndroidManifest.xml" "$dst/app/src/main/"
  cp -a "$ROOT_DIR/app/src/main/res" "$dst/app/src/main/"
  cp -a "$ROOT_DIR/app/src/main/assets/qaz_starter_model_catalog.json" "$dst/app/src/main/assets/"
}

expect_fail() {
  local label="$1"
  local dir="$2"
  if env -u QAZ_ALLOW_LOCAL_ENV bash "$dir/scripts/release_preflight.sh" >/dev/null 2>&1; then
    echo "[FAIL] Preflight unexpectedly PASSED for negative fixture: $label"
    exit 1
  fi
  echo "[PASS] Negative fixture rejected as expected: $label"
}

# Fixture 1: Missing required document
copy_repo_skeleton "$TMP_FIXTURE/missing_doc"
rm -f "$TMP_FIXTURE/missing_doc/docs/MASTER_PLAN.md"
expect_fail "missing docs/MASTER_PLAN.md" "$TMP_FIXTURE/missing_doc"

# Fixture 2: Prohibited model weight binary
copy_repo_skeleton "$TMP_FIXTURE/model_binary"
: > "$TMP_FIXTURE/model_binary/app/smollm2-test.gguf"
expect_fail "committed .gguf weight binary" "$TMP_FIXTURE/model_binary"

# Fixture 3: Private .env file present
copy_repo_skeleton "$TMP_FIXTURE/env_present"
echo "SECRET=1" > "$TMP_FIXTURE/env_present/.env"
expect_fail "private .env committed in archive" "$TMP_FIXTURE/env_present"

# Fixture 4: Prohibited Termux string in source
copy_repo_skeleton "$TMP_FIXTURE/termux_ref"
mkdir -p "$TMP_FIXTURE/termux_ref/app/src/main/java/com/example"
echo 'package com.example; import com.termux.shared.Test;' > "$TMP_FIXTURE/termux_ref/app/src/main/java/com/example/Bad.kt"
expect_fail "prohibited com.termux reference" "$TMP_FIXTURE/termux_ref"

# Fixture 5: Gradle version bump without synced manifest
copy_repo_skeleton "$TMP_FIXTURE/version_drift"
sed -i -E 's/versionCode = [0-9]+/versionCode = 99/' "$TMP_FIXTURE/version_drift/app/build.gradle.kts"
expect_fail "Gradle versionCode drift vs RELEASE_MANIFEST" "$TMP_FIXTURE/version_drift"

# Fixture 6: Catalog parity drift between docs/ and app/src/main/assets/
copy_repo_skeleton "$TMP_FIXTURE/catalog_drift"
echo '{"drift":true}' > "$TMP_FIXTURE/catalog_drift/app/src/main/assets/qaz_starter_model_catalog.json"
expect_fail "Starter catalog drift between docs and bundled assets" "$TMP_FIXTURE/catalog_drift"

# Fixture 7: Unapproved third-party brand literal in UI string (Addendum Phase 7 — Roadmap 119)
copy_repo_skeleton "$TMP_FIXTURE/brand_leak"
mkdir -p "$TMP_FIXTURE/brand_leak/app/src/main/java/com/example"
echo 'package com.example; val badLabel = "PS Vita Official Theme"' > "$TMP_FIXTURE/brand_leak/app/src/main/java/com/example/BrandLeak.kt"
expect_fail "unapproved third-party brand literal in production Kotlin source" "$TMP_FIXTURE/brand_leak"

# Fixture 8: VersionCode downgrade below observed Play Console baseline 24 (Qphase 00 / Q0.005, Q0.014)
copy_repo_skeleton "$TMP_FIXTURE/code_downgrade"
sed -i -E 's/android\.versionCode=[0-9]+/android.versionCode=23/' "$TMP_FIXTURE/code_downgrade/config/qaz-version.properties"
sed -i -E 's/versionCode = [0-9]+/versionCode = 23/' "$TMP_FIXTURE/code_downgrade/app/build.gradle.kts"
expect_fail "versionCode downgrade to 23 below Play Console baseline 24" "$TMP_FIXTURE/code_downgrade"

# Fixture 9: Malformed canonical version properties (Q0.014)
copy_repo_skeleton "$TMP_FIXTURE/malformed_props"
sed -i -E 's/beta\.releaseOrdinal=[0-9]+/beta.releaseOrdinal=not_an_int/' "$TMP_FIXTURE/malformed_props/config/qaz-version.properties"
expect_fail "malformed beta.releaseOrdinal in config/qaz-version.properties" "$TMP_FIXTURE/malformed_props"

echo "=== QAZ GEMSTONE Preflight Fixture Self-Test: ALL 10 FIXTURES PASSED ==="
