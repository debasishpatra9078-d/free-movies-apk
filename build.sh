#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK_DIR="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="${SDK_DIR}/build-tools/35.0.0"
PLATFORM_JAR="${SDK_DIR}/platforms/android-35/android.jar"

OUT_DIR="${PROJECT_DIR}/build"
DIST_DIR="${PROJECT_DIR}/dist"
KEYSTORE_DIR="${PROJECT_DIR}/keystore"
KEYSTORE="${KEYSTORE_DIR}/free-movies-release.jks"
KEY_ALIAS="${KEY_ALIAS:-freemovies}"
KEY_PASS="${KEY_PASS:?Set KEY_PASS environment variable before running build.sh}"

rm -rf "${OUT_DIR}"
mkdir -p "${OUT_DIR}/compiled_res" "${OUT_DIR}/gen" "${OUT_DIR}/classes" "${OUT_DIR}/dex" "${DIST_DIR}" "${KEYSTORE_DIR}"

echo "[1/6] Compiling resources with aapt2..."
"${BUILD_TOOLS}/aapt2" compile --dir "${PROJECT_DIR}/res" -o "${OUT_DIR}/compiled_res/res.zip"

echo "[2/6] Linking resources and generating R.java..."
"${BUILD_TOOLS}/aapt2" link \
  -o "${OUT_DIR}/unsigned.apk" \
  -I "${PLATFORM_JAR}" \
  --manifest "${PROJECT_DIR}/AndroidManifest.xml" \
  --java "${OUT_DIR}/gen" \
  "${OUT_DIR}/compiled_res/res.zip" \
  --auto-add-overlay

echo "[3/6] Compiling Java sources..."
javac -source 1.8 -target 1.8 \
  -Xlint:-options \
  -encoding UTF-8 \
  -bootclasspath "${PLATFORM_JAR}:${BUILD_TOOLS}/core-lambda-stubs.jar" \
  -classpath "${PLATFORM_JAR}" \
  -d "${OUT_DIR}/classes" \
  "${OUT_DIR}/gen/com/freemovies/app/R.java" \
  "${PROJECT_DIR}/src/com/freemovies/app/"*.java

echo "[4/6] Converting bytecode to DEX with d8..."
"${BUILD_TOOLS}/d8" \
  --lib "${PLATFORM_JAR}" \
  --min-api 24 \
  --output "${OUT_DIR}/dex" \
  $(find "${OUT_DIR}/classes" -name '*.class')

echo "[5/6] Adding classes.dex and aligning APK..."
zip -q -j -u "${OUT_DIR}/unsigned.apk" "${OUT_DIR}/dex/classes.dex"
"${BUILD_TOOLS}/zipalign" -f -p 4 "${OUT_DIR}/unsigned.apk" "${OUT_DIR}/aligned.apk"

echo "[6/6] Signing APK..."
if [[ ! -f "${KEYSTORE}" ]]; then
  keytool -genkeypair -noprompt \
    -keystore "${KEYSTORE}" \
    -alias "${KEY_ALIAS}" \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -storepass "${KEY_PASS}" \
    -keypass "${KEY_PASS}" \
    -dname "CN=Free Movies, OU=App, O=Free Movies, L=Local, ST=Local, C=IN"
fi

"${BUILD_TOOLS}/apksigner" sign \
  --ks "${KEYSTORE}" \
  --ks-key-alias "${KEY_ALIAS}" \
  --ks-pass "pass:${KEY_PASS}" \
  --key-pass "pass:${KEY_PASS}" \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "${DIST_DIR}/free-movies.apk" \
  "${OUT_DIR}/aligned.apk"

echo "Done! Signed APK: ${DIST_DIR}/free-movies.apk"
ls -lh "${DIST_DIR}/free-movies.apk"
