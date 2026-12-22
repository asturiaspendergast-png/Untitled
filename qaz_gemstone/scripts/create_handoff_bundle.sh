#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "=== QAZ GEMSTONE Handoff Bundle Generator (Roadmap 110, 111) ==="

# 1. Fail closed if workspace preflight fails
bash scripts/release_preflight.sh

# 2. Refresh asset contact sheet
python3 scripts/generate_asset_contact_sheet.py

VERSION_CODE=$(sed -nE 's/^[[:space:]]*versionCode[[:space:]]*=[[:space:]]*([0-9]+).*/\1/p' app/build.gradle.kts | head -n 1)
VERSION_NAME=$(sed -nE 's/^[[:space:]]*versionName[[:space:]]*=[[:space:]]*"([^"]+)".*/\1/p' app/build.gradle.kts | head -n 1)

OUT_ROOT="${1:-$ROOT_DIR/build/handoff}"
STAGE_DIR="$OUT_ROOT/qaz-gemstone-v${VERSION_NAME}-vc${VERSION_CODE}-handoff"
BUNDLE_ZIP="$OUT_ROOT/qaz-gemstone-v${VERSION_NAME}-vc${VERSION_CODE}-handoff.zip"

rm -rf "$STAGE_DIR" "$BUNDLE_ZIP"
mkdir -p "$STAGE_DIR/docs"

# 3. Copy authoritative docs, catalog JSON, notices, and contact sheet
cp -a README.md THIRD_PARTY_NOTICES.md "$STAGE_DIR/"
cp -a \
  docs/MASTER_PLAN.md \
  docs/AI_ARCHITECTURE_MAP.md \
  docs/CHANGELOG.md \
  docs/RELEASE_MANIFEST.md \
  docs/MIGRATION_GUIDE.md \
  docs/BUILD_AND_CI_GUIDE.md \
  docs/KNOWN_ISSUES_AND_RECOVERY.md \
  docs/GALAXY_A53_ACCEPTANCE_CHECKLIST.md \
  docs/HISTORICAL_BACKLOG_MAPPING.md \
  docs/QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md \
  docs/QAZ_GEMSTONE_PHASE7_DESKTOP_MODE_IMPLEMENTATION_BRIEF.md \
  docs/QAZ_TERMINOLOGY_REGISTRY.md \
  docs/ASSET_PROVENANCE_REGISTER.md \
  docs/QAZ_GEMSTONE_STARTER_MODEL_CATALOG.json \
  docs/ASSET_CONTACT_SHEET.html \
  "$STAGE_DIR/docs/"

# Also mirror catalog JSON at root of handoff bundle for convenience
cp -a app/src/main/assets/qaz_starter_model_catalog.json "$STAGE_DIR/qaz_starter_model_catalog.json"

# 4. Generate SOURCE_AUDIT.csv/md, BUILD_VERIFICATION_EVIDENCE.md, IMPLEMENTATION_PROMPT_HANDOFF.md, DOCX, PDF
python3 scripts/handoff_doc_builder.py "$STAGE_DIR"

# 5. Build clean ZIP archive and audit contents strictly (fail on any weight or private key)
(cd "$OUT_ROOT" && zip -qr "$(basename "$BUNDLE_ZIP")" "$(basename "$STAGE_DIR")")

LEAK_CHECK=$(unzip -Z1 "$BUNDLE_ZIP" | grep -iE '\.(gguf|ggml|onnx|tflite|safetensors|pte|jks|keystore|p12|pem|key)$|(^|/)\.env($|/)|my-upload-key' || true)
if [ -n "$LEAK_CHECK" ]; then
  echo "[FAIL] Handoff archive contains prohibited model weight or signing/secret material:"
  echo "$LEAK_CHECK"
  rm -f "$BUNDLE_ZIP"
  exit 1
fi

SHA=$(sha256sum "$BUNDLE_ZIP" | awk '{print $1}')
echo "[PASS] Created clean handoff bundle: $BUNDLE_ZIP"
echo "[PASS] Archive SHA-256: $SHA"
