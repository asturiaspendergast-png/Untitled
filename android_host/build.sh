#!/usr/bin/env bash
# Build vera-host.apk without Gradle.
#
# Every step is a command you can read: aapt2 links resources, kotlinc compiles
# against android.jar, d8 dexes, zipalign aligns, apksigner signs with a debug
# key generated per build (so no keystore is committed). Gradle can replace this
# later; it does not have to be trusted first.
set -euo pipefail

here=$(cd "$(dirname "$0")" && pwd)
repo=$(cd "$here/.." && pwd)
out="$repo/build/android"
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/android-sdk}}"
build_tools="$sdk/build-tools/34.0.0"
android_jar="$sdk/platforms/android-34/android.jar"
kotlinc="${KOTLINC:-$HOME/tools/kotlinc/bin/kotlinc}"
stdlib="$(dirname "$kotlinc")/../lib/kotlin-stdlib.jar"

die() { echo "build: $*" >&2; exit 1; }

[ -n "${JAVA_HOME:-}" ] || die "JAVA_HOME is not set"
[ -x "$JAVA_HOME/bin/keytool" ] || die "no keytool under JAVA_HOME=$JAVA_HOME"
# d8 and apksigner are shell wrappers that call bare `java`, so it must be on PATH.
export PATH="$JAVA_HOME/bin:$PATH"
[ -x "$kotlinc" ] || die "no kotlinc at $kotlinc (set KOTLINC=...)"
[ -f "$stdlib" ] || die "no kotlin-stdlib.jar beside $kotlinc"
[ -f "$android_jar" ] || die "no android.jar — install 'platforms;android-34' (looked in $android_jar)"
for tool in aapt2 d8 zipalign apksigner; do
  [ -x "$build_tools/$tool" ] || die "no $tool in $build_tools"
done

rm -rf "$out"
mkdir -p "$out/classes" "$out/dex" "$out/res" "$out/gen"

echo "1/6 aapt2 compile"
"$build_tools/aapt2" compile --dir "$here/android/res" -o "$out/res/compiled.zip"

echo "2/6 kotlinc (shared + app, against android.jar)"
# d8 8.2 ships with build-tools 34 and cannot parse Kotlin 2.0 metadata; writing
# 1.9 metadata keeps the dexer quiet without changing behaviour or the bytecode.
"$kotlinc" -classpath "$android_jar" -jvm-target 1.8 -Xmetadata-version=1.9.0 -d "$out/classes" \
  "$here/src/main/kotlin" "$here/src/android/kotlin" 2>&1 | sed 's/^/    /'

echo "3/6 aapt2 link"
"$build_tools/aapt2" link \
  -o "$out/unaligned.apk" \
  -I "$android_jar" \
  --manifest "$here/android/AndroidManifest.xml" \
  --min-sdk-version 21 \
  --target-sdk-version 34 \
  --java "$out/gen" \
  "$out/res/compiled.zip"

echo "4/6 d8"
# d8 takes class files, not a directory, as program input.
mapfile -t class_files < <(find "$out/classes" -name '*.class')
[ "${#class_files[@]}" -gt 0 ] || die "kotlinc produced no classes"
"$build_tools/d8" --lib "$android_jar" --min-api 21 --output "$out/dex" \
  "${class_files[@]}" "$stdlib" 2>"$out/d8.log"
if [ -s "$out/d8.log" ]; then
  echo "    d8 notes: $(wc -l < "$out/d8.log") lines (Kotlin 2.0 metadata; dex written)"
fi
cp "$out/dex/classes.dex" "$out/classes.dex"
( cd "$out" && zip -q -j unaligned.apk classes.dex )

echo "5/6 zipalign"
"$build_tools/zipalign" -f -p 4 "$out/unaligned.apk" "$out/aligned.apk"

echo "6/6 apksigner (fresh debug key, not committed)"
"$JAVA_HOME/bin/keytool" -genkeypair -v \
  -keystore "$out/debug.keystore" \
  -storepass android -keypass android \
  -alias verahost -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Vera Host Debug, OU=Build, O=Vera, C=AU" >/dev/null 2>&1
"$build_tools/apksigner" sign \
  --ks "$out/debug.keystore" --ks-pass pass:android --key-pass pass:android \
  --out "$out/vera-host.apk" "$out/aligned.apk"

"$build_tools/apksigner" verify --print-certs "$out/vera-host.apk" | sed 's/^/    /'
echo "built $out/vera-host.apk ($(stat -c%s "$out/vera-host.apk") bytes)"
