#!/usr/bin/env bash
# بناء APK كامل من المصدر: يولّد سجل التحديث من CHANGELOG.md، يجمع، يوقّع، ويتحقق.
# الاستخدام: ./tools/build.sh 2.0.8 35
set -euo pipefail

VER="${1:?version name, e.g. 2.0.8}"
CODE="${2:?version code, e.g. 35}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BT="${BT:-/tmp/bt35/android-15}"
AJ="${AJ:-/tmp/p35c/android-35/android.jar}"
export JAVA_HOME="${JAVA_HOME:-/workspace/jdk/jdk-17.0.21.1+2}"
export PATH="$JAVA_HOME/bin:$PATH"

cd "$ROOT"

# 1) سجل التحديث من CHANGELOG.md — لازم قبل أي بناء
python3 tools/gen_changelog.py

# 2) رقم الإصدار
sed -i "s/android:versionCode=\"[0-9]*\"/android:versionCode=\"$CODE\"/; s/android:versionName=\"[^\"]*\"/android:versionName=\"$VER\"/" AndroidManifest.xml

# 3) بناء
rm -rf build && mkdir -p build/classes build/out
"$BT/aapt2" compile --dir res -o build/res.zip
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$AJ" -d build/classes $(find src -name '*.java')
"$BT/d8" --lib "$AJ" --min-api 21 --output build/out $(find build/classes -name '*.class')
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml -A assets build/res.zip --min-sdk-version 21 --target-sdk-version 35
python3 - <<'PY'
import zipfile
zin = zipfile.ZipFile('build/base.apk')
zout = zipfile.ZipFile('build/unsigned.apk', 'w', zipfile.ZIP_DEFLATED)
for it in zin.infolist():
    zout.writestr(it, zin.read(it.filename))
zout.write('build/out/classes.dex', 'classes.dex')
zout.close(); zin.close()
PY
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
"$BT/apksigner" sign --ks ks.jks --ks-pass pass:android123 --key-pass pass:android123 \
  --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
  --min-sdk-version 21 --out "clinics-$VER.apk" build/aligned.apk

ls -l "clinics-$VER.apk"
sha256sum "clinics-$VER.apk"
