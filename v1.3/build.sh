#!/bin/bash
set -eu
root="$(cd "$(dirname "$0")/.." && pwd)"
sdk="${ANDROID_HOME}/platforms/android-34/android.jar"
export PATH="$ANDROID_HOME/build-tools/34.0.0:$PATH"
work=$(mktemp -d)
cd "$work"
java -jar "$APKTOOL_JAR" d -r "$root/Shadow_v1.2 (1).apk" -o src
python3 "$root/v1.3/patch.py"
java -jar "$APKTOOL_JAR" b src -o rebuilt.apk
mkdir classes dex
javac --release 8 -cp "$sdk" -d classes "$root"/v1.3/*.java "$root/app/src/main/java/com/kankan/globaltraveling/LocationDrift.java"
rm classes/com/kankan/globaltraveling/MainActivity.class
d8 --min-api 26 --lib "$sdk" --output dex classes/com/kankan/globaltraveling/*.class
python3 - "$root/Shadow_v1.2 (1).apk" "$root/v1.3/address.js" <<'PY'
import zipfile,sys
with zipfile.ZipFile(sys.argv[1]) as orig,zipfile.ZipFile('rebuilt.apk') as patch,zipfile.ZipFile('raw.apk','w') as out:
    for f in orig.infolist():
        k=f.filename
        if k.startswith('META-INF/') and k.upper().endswith(('.MF','.RSA','.DSA','.EC','.SF')): continue
        data=(patch if k in ('AndroidManifest.xml','classes3.dex') else orig).read(k)
        if k=="assets/map.html":
            assert data.count(b"</body>")==1
            data=data.replace(b"</body>", b"<script>"+open(sys.argv[2],"rb").read()+b"</script></body>")
        out.writestr(k,data,compress_type=f.compress_type)
    out.write('dex/classes.dex','classes4.dex',compress_type=zipfile.ZIP_DEFLATED)
PY
zipalign -f 4 raw.apk aligned.apk
apksigner sign --ks "$HOME/.android/debug.keystore" --ks-pass pass:android --out final.apk aligned.apk
apksigner verify --verbose final.apk
aapt dump badging final.apk | head -1
cp final.apk "${OUTPUT_APK:-$root/Shadow_v1.3.apk}"
