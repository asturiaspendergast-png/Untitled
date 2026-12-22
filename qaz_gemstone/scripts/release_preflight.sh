#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "=== QAZ GEMSTONE Release Preflight & Policy Validator ==="

# 1. Dynamic Gradle Identity & Version Truth Check (Roadmap 001, 002, 009, 010)
APP_GRADLE="app/build.gradle.kts"
if [ ! -f "$APP_GRADLE" ]; then
  echo "[FAIL] Missing $APP_GRADLE"
  exit 1
fi

APP_ID=$(sed -nE 's/^[[:space:]]*applicationId[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/p' "$APP_GRADLE" | head -n 1)
APP_NAMESPACE=$(sed -nE 's/^[[:space:]]*namespace[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/p' "$APP_GRADLE" | head -n 1)
VERSION_CODE=$(sed -nE 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*([0-9]+).*/\1/p' "$APP_GRADLE" | head -n 1)
VERSION_NAME=$(sed -nE 's/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/p' "$APP_GRADLE" | head -n 1)

if [ "$APP_ID" != "com.aistudio.qazgemstone.kxmpzq" ]; then
  echo "[FAIL] Unexpected applicationId '$APP_ID' in $APP_GRADLE (expected com.aistudio.qazgemstone.kxmpzq)"
  exit 1
fi
if [ "$APP_NAMESPACE" != "com.example" ]; then
  echo "[FAIL] Unexpected namespace '$APP_NAMESPACE' in $APP_GRADLE (expected com.example)"
  exit 1
fi
if [ -z "$VERSION_CODE" ] || ! [[ "$VERSION_CODE" =~ ^[0-9]+$ ]] || [ "$VERSION_CODE" -lt 1 ]; then
  echo "[FAIL] Invalid or missing versionCode in $APP_GRADLE: '$VERSION_CODE'"
  exit 1
fi
if [ -z "$VERSION_NAME" ]; then
  echo "[FAIL] Missing versionName in $APP_GRADLE"
  exit 1
fi
echo "[PASS] Gradle identity & version: package=$APP_ID, namespace=$APP_NAMESPACE, versionName=$VERSION_NAME, versionCode=$VERSION_CODE"

# Verify release manifest and build guide match Gradle version truth
if ! grep -q "$VERSION_NAME" docs/RELEASE_MANIFEST.md || ! grep -q "$VERSION_CODE" docs/RELEASE_MANIFEST.md; then
  echo "[FAIL] docs/RELEASE_MANIFEST.md does not match Gradle version ($VERSION_NAME / $VERSION_CODE)!"
  exit 1
fi
if ! grep -q "$VERSION_NAME" docs/BUILD_AND_CI_GUIDE.md || ! grep -q "$VERSION_CODE" docs/BUILD_AND_CI_GUIDE.md; then
  echo "[FAIL] docs/BUILD_AND_CI_GUIDE.md does not match Gradle version ($VERSION_NAME / $VERSION_CODE)!"
  exit 1
fi
echo "[PASS] Release manifest and build guide synchronized with Gradle v$VERSION_NAME (vc$VERSION_CODE)."

# 2. Absolute No-Termux / No-tmux Check in build config, manifest & runtime imports/exec
if grep -rnI -E 'com\.termux|termux-app|termux-shared|import .*tmux|exec\(.*tmux' app/src/main/ build.gradle.kts app/build.gradle.kts gradle/libs.versions.toml; then
  echo "[FAIL] Prohibited Termux/tmux dependency or binding found in active build or runtime source!"
  exit 1
fi
echo "[PASS] Zero Termux/tmux dependencies, imports, or runtime bindings."

# 3. Manifest Least-Privilege Check
MANIFEST="app/src/main/AndroidManifest.xml"
for banned in READ_EXTERNAL_STORAGE WRITE_EXTERNAL_STORAGE MANAGE_EXTERNAL_STORAGE READ_MEDIA_IMAGES READ_MEDIA_VIDEO QUERY_ALL_PACKAGES SYSTEM_ALERT_WINDOW REQUEST_INSTALL_PACKAGES BIND_ACCESSIBILITY_SERVICE READ_SMS READ_CALL_LOG; do
  if grep -q "$banned" "$MANIFEST"; then
    echo "[FAIL] Prohibited or broad permission detected in $MANIFEST: $banned"
    exit 1
  fi
done
echo "[PASS] AndroidManifest.xml strictly honors least-privilege permissions."

# 4. Secret & Prohibited Archive Payload Scan (Roadmap 018)
if [ -f ".env" ] && [ "${QAZ_ALLOW_LOCAL_ENV:-0}" != "1" ]; then
  echo "[FAIL] Private .env detected in workspace! Exclude .env from source archives (or set QAZ_ALLOW_LOCAL_ENV=1 for local dev only)."
  exit 1
fi
if grep -rnI -E 'AIza[0-9A-Za-z\-_]{35}|-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----' app/src/main/ docs/ scripts/ 2>/dev/null; then
  echo "[FAIL] Potential hardcoded secret or private key material detected in production source or docs!"
  exit 1
fi
PROHIBITED_ASSETS=$(find app docs scripts -type f \( -iname '*.gguf' -o -iname '*.ggml' -o -iname '*.onnx' -o -iname '*.tflite' -o -iname '*.safetensors' -o -iname '*.pte' -o -iname '*.jks' \) 2>/dev/null || true)
if [ -n "$PROHIBITED_ASSETS" ]; then
  echo "[FAIL] Prohibited model weights or release keystore file found in source tree:"
  echo "$PROHIBITED_ASSETS"
  exit 1
fi
echo "[PASS] Secret & prohibited archive payload scan clean across app/, docs/, and scripts/."

# 5. Wrapper, CI & Required Docs / Historical Archive Completeness Check
if [ ! -x "gradlew" ]; then
  echo "[FAIL] gradlew is missing executable permission!"
  exit 1
fi
if [ ! -f "gradlew.bat" ]; then
  echo "[FAIL] Missing gradlew.bat Windows wrapper!"
  exit 1
fi

for req in \
  "metadata.json" \
  "README.md" \
  "THIRD_PARTY_NOTICES.md" \
  "settings.gradle.kts" \
  "build.gradle.kts" \
  "app/build.gradle.kts" \
  "gradle/libs.versions.toml" \
  "app/src/main/AndroidManifest.xml" \
  "app/src/main/assets/qaz_starter_model_catalog.json" \
  "docs/MASTER_PLAN.md" \
  "docs/AI_ARCHITECTURE_MAP.md" \
  "docs/QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md" \
  "docs/QAZ_GEMSTONE_PHASE7_DESKTOP_MODE_IMPLEMENTATION_BRIEF.md" \
  "docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json" \
  "docs/QAZ_TERMINOLOGY_REGISTRY.md" \
  "docs/ASSET_PROVENANCE_REGISTER.md" \
  "docs/RELEASE_MANIFEST.md" \
  "docs/MIGRATION_GUIDE.md" \
  "docs/HISTORICAL_BACKLOG_MAPPING.md" \
  "docs/KNOWN_ISSUES_AND_RECOVERY.md" \
  "docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md" \
  "docs/ASSET_CONTACT_SHEET.html" \
  "docs/CHANGELOG.md" \
  "docs/BUILD_AND_CI_GUIDE.md" \
  "docs/old_version_records/README.md" \
  "docs/old_version_records/v16.0_vc16/QAZ_GEMSTONE_500_UPGRADE_ROADMAP_v16.0.md" \
  "docs/old_version_records/v16.0_vc16/FUTURE_UPGRADES_500_v7.0_archive.md" \
  "config/qaz-version.properties" \
  "scripts/release_preflight.sh" \
  "scripts/validate_beta_release.py" \
  "scripts/check_branding_assets.py" \
  "scripts/generate_asset_contact_sheet.py" \
  "scripts/handoff_doc_builder.py" \
  "scripts/create_handoff_bundle.sh" \
  ".github/workflows/ci.yml"
do
  if [ ! -f "$req" ]; then
    echo "[FAIL] Missing required source archive artifact: $req"
    exit 1
  fi
done

if ! cmp -s "docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json" "app/src/main/assets/qaz_starter_model_catalog.json"; then
  echo "[FAIL] Catalog mismatch between docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json and app/src/main/assets/qaz_starter_model_catalog.json!"
  exit 1
fi
echo "[PASS] Wrappers, required v17 docs, catalog parity, historical archive, CI workflow, and scripts verified."

# 6. Canonical Beta_Version 1.0 Consistency Validator (Phase 9A — Roadmap 170)
python3 scripts/validate_beta_release.py

# 7. Branding Hygiene & Asset Provenance Lint (Addendum Phase 7 — Roadmap 113-119)
python3 scripts/check_branding_assets.py

echo "=== QAZ GEMSTONE Preflight Summary: ALL SOFTWARE GATES PASS ==="
