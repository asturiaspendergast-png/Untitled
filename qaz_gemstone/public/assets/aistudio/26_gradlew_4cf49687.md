# Source file 26: `gradlew`

- **Project version:** 0.3.2-preview
- **Original relative path:** `gradlew`
- **Source type:** `bash`
- **Integrity note:** Code below is copied from the supplied v0.3.2-preview project archive without functional edits.

## Complete file contents

```bash
#!/usr/bin/env bash
# Script: gradlew
# Intended location: android/gradlew
# QAZ Gradle bootstrap: downloads the pinned official Gradle distribution and verifies the independently published, source-pinned SHA-256.
set -Eeuo pipefail

GRADLE_VERSION="9.5.0"
EXPECTED_SHA256="553c78f50dafcd54d65b9a444649057857469edf836431389695608536d6b746"
GRADLE_HOME_BASE="${GRADLE_USER_HOME:-${HOME}/.gradle}/qaz-distributions"
GRADLE_HOME="$GRADLE_HOME_BASE/gradle-$GRADLE_VERSION"
GRADLE_BIN="$GRADLE_HOME/bin/gradle"
DIST_URL="https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"

if [[ ! -x "$GRADLE_BIN" ]]; then
  for tool in curl unzip sha256sum; do
    command -v "$tool" >/dev/null 2>&1 || {
      echo "Missing required tool: $tool" >&2
      exit 10
    }
  done
  mkdir -p "$GRADLE_HOME_BASE"
  TMP_DIR="$(mktemp -d "$GRADLE_HOME_BASE/.gradle-$GRADLE_VERSION.XXXXXX")"
  cleanup() { rm -rf -- "$TMP_DIR"; }
  trap cleanup EXIT
  echo "Downloading official Gradle $GRADLE_VERSION distribution..."
  curl --fail --location --retry 3 --connect-timeout 20 \
    "$DIST_URL" -o "$TMP_DIR/gradle.zip"
  [[ "$EXPECTED_SHA256" =~ ^[a-fA-F0-9]{64}$ ]] || {
    echo "Pinned Gradle distribution checksum is malformed." >&2; exit 11;
  }
  printf '%s  %s\n' "$EXPECTED_SHA256" "$TMP_DIR/gradle.zip" | sha256sum --check --status || {
    echo "Pinned Gradle distribution SHA-256 verification failed." >&2; exit 12;
  }
  unzip -q "$TMP_DIR/gradle.zip" -d "$TMP_DIR"
  [[ -x "$TMP_DIR/gradle-$GRADLE_VERSION/bin/gradle" ]] || {
    echo "Gradle distribution did not contain the expected executable." >&2; exit 13;
  }
  rm -rf -- "$GRADLE_HOME"
  mv "$TMP_DIR/gradle-$GRADLE_VERSION" "$GRADLE_HOME"
  echo "Gradle $GRADLE_VERSION installed and checksum-verified at $GRADLE_HOME"
fi
exec "$GRADLE_BIN" "$@"
# End of script — complete and functional as a pinned-checksum Gradle bootstrap launcher.
```

---

**End of source file.** Preserve the original path when restoring this file into the Android project.
