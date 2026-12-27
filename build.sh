#!/usr/bin/env bash
# Reproducible no-Gradle build for FeiyuNetProxy.
set -euo pipefail
cd "$(dirname "$0")"

ANDROID_JAR="${ANDROID_JAR:?set ANDROID_JAR to platform-35 android.jar}"
PLATFORM23_JAR="${PLATFORM23_JAR:?set PLATFORM23_JAR to platform-23 android.jar}"
BUILD_TOOLS="${BUILD_TOOLS:?set BUILD_TOOLS to Android build-tools dir}"
AAPT="${AAPT:-aapt}"
ZIPALIGN="${ZIPALIGN:-zipalign}"
APKSIGNER="${APKSIGNER:-apksigner}"
KEYSTORE="${KEYSTORE:-debug.keystore}"
KEY_ALIAS="${KEY_ALIAS:-androiddebugkey}"
KEYSTORE_PASS="${KEYSTORE_PASS:-android}"
KEY_PASS="${KEY_PASS:-android}"

if [ ! -f "$KEYSTORE" ]; then
  echo "missing keystore: $KEYSTORE" >&2
  exit 1
fi
if [ -f "$BUILD_TOOLS/lib/d8.jar" ]; then
  D8=(java -cp "$BUILD_TOOLS/lib/d8.jar" com.android.tools.r8.D8)
elif [ -x "$BUILD_TOOLS/d8" ]; then
  D8=("$BUILD_TOOLS/d8")
else
  echo "d8 not found under $BUILD_TOOLS" >&2
  exit 1
fi

python3 tools/i18n_audit.py --strict >/tmp/i18n_audit.log || { cat /tmp/i18n_audit.log; echo "i18n audit failed: 请给新增文案补英文"; exit 1; }
VERSION=$(sed -n 's/.*android:versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml | head -1)
rm -rf build
mkdir -p build/classes build/dex build/gen build/apk

cp CHANGELOG.md assets/changelog.md
cp CHANGELOG_EN.md assets/changelog_en.md
"$AAPT" package -f -S res -M AndroidManifest.xml -A assets -I "$PLATFORM23_JAR" -J build/gen -F build/base.apk
javac -source 8 -target 8 -classpath "$ANDROID_JAR" -d build/classes \
  $(find build/gen -name '*.java') src/com/feiyu/netproxy/*.java
"${D8[@]}" --release --min-api 23 --lib "$ANDROID_JAR" --output build/dex \
  $(find build/classes -name '*.class')

cp build/base.apk build/apk/unsigned.apk
python3 - <<'PY'
import zipfile
with zipfile.ZipFile('build/apk/unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as z:
    z.write('build/dex/classes.dex', 'classes.dex')
PY
"$ZIPALIGN" -f 4 build/apk/unsigned.apk build/apk/aligned.apk
"$APKSIGNER" sign --ks "$KEYSTORE" --ks-pass "pass:$KEYSTORE_PASS" --key-pass "pass:$KEY_PASS" \
  --out "build/FeiyuNetProxy-${VERSION}.apk" build/apk/aligned.apk
"$APKSIGNER" verify "build/FeiyuNetProxy-${VERSION}.apk"

if [ -n "${OLD_KEYSTORE:-}" ]; then
  OLD_KEY_ALIAS="${OLD_KEY_ALIAS:-androiddebugkey}"
  OLD_KEYSTORE_PASS="${OLD_KEYSTORE_PASS:-android}"
  OLD_KEY_PASS="${OLD_KEY_PASS:-android}"
  "$APKSIGNER" sign --ks "$OLD_KEYSTORE" --ks-pass "pass:$OLD_KEYSTORE_PASS" --key-pass "pass:$OLD_KEY_PASS" \
    --out "build/FeiyuNetProxy-${VERSION}-oldkey.apk" build/apk/aligned.apk
  "$APKSIGNER" verify "build/FeiyuNetProxy-${VERSION}-oldkey.apk"
fi
echo "built ${VERSION}"
ls -lh build/FeiyuNetProxy-"${VERSION}"*.apk
