#!/bin/bash
# Build RidoMusic.apk: Java native, nol WebView. Mesin streaming
# ExoPlayer AndroidX Media3 1.4.1 + modul HLS (v7.0: playlist HLS
# langsung dari server, lagu bunyi dalam hitungan detik; v6.0
# ExoPlayer karena server mengirim AAC ADTS mentah berlabel
# audio/mp4 yang gagal diputar MediaPlayer).
# Library diunduh resmi dari Google Maven + Maven Central ke libs/
# kalau belum ada; daftar versi persis ada di fungsi fetch_libs.
set -euo pipefail
cd "$(dirname "$0")"
# Butuh JDK 17+ dan Android SDK (build-tools 34.0.0, platform android-34).
# Atur JAVA_HOME dan ANDROID_HOME/ANDROID_SDK_ROOT bila perlu.
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
if [ -n "${JAVA_HOME:-}" ]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
OUT="${OUT:-$PWD/RidoMusic.apk}"
KS="$PWD/ridomusic.keystore"
# Sandi keystore dari file izin 600 di luar repo, atau lingkungan.
# Sengaja tidak ditulis di script ini dan tidak pernah dicetak.
PASS_FILE="$HOME/.config/ridomusic/keystore.pass"
if [ -z "${RIDOMUSIC_KS_PASS:-}" ] && [ -f "$PASS_FILE" ]; then
  RIDOMUSIC_KS_PASS="$(cat "$PASS_FILE")"
fi
if [ -z "${RIDOMUSIC_KS_PASS:-}" ]; then
  mkdir -p "$(dirname "$PASS_FILE")"
  RIDOMUSIC_KS_PASS="$(head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 24)"
  printf '%s' "$RIDOMUSIC_KS_PASS" > "$PASS_FILE"
  chmod 600 "$PASS_FILE"
  echo "sandi keystore baru dibuat di $PASS_FILE (tidak dicetak)"
fi
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
mkdir -p "$(dirname "$OUT")"

# Keystore khusus aplikasi ini, dibuat sekali lalu dipakai terus supaya versi
# berikutnya bisa dipasang di atas versi lama tanpa hapus dulu.
# WAJIB dipertahankan: hilang keystore = update tidak bisa menimpa instalasi lama.
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -alias ridomusic -keyalg RSA -keysize 2048 \
    -validity 10000 -dname "CN=Rido, O=Project Pterodactyl Free, C=ID" \
    -storepass "$RIDOMUSIC_KS_PASS" -keypass "$RIDOMUSIC_KS_PASS" >/dev/null 2>&1
  chmod 600 "$KS"
  echo "keystore baru dibuat: $KS"
fi

# --- library ExoPlayer Media3 1.4.1 + dependensinya ---
fetch_libs() {
  mkdir -p libs
  local G=https://dl.google.com/dl/android/maven2
  local M=https://repo1.maven.org/maven2
  local V=1.4.1
  for a in media3-exoplayer media3-exoplayer-hls media3-common media3-datasource \
           media3-extractor media3-decoder media3-container media3-database; do
    [ -f "libs/$a-$V.aar" ] || curl -fsSL -o "libs/$a-$V.aar" \
      "$G/androidx/media3/$a/$V/$a-$V.aar"
  done
  dl() { [ -f "libs/$1" ] || curl -fsSL -o "libs/$1" "$2"; }
  dl annotation-1.3.0.jar $G/androidx/annotation/annotation/1.3.0/annotation-1.3.0.jar
  dl annotation-experimental-1.3.1.aar $G/androidx/annotation/annotation-experimental/1.3.1/annotation-experimental-1.3.1.aar
  dl collection-1.2.0.jar $G/androidx/collection/collection/1.2.0/collection-1.2.0.jar
  dl core-1.8.0.aar $G/androidx/core/core/1.8.0/core-1.8.0.aar
  dl exifinterface-1.3.6.aar $G/androidx/exifinterface/exifinterface/1.3.6/exifinterface-1.3.6.aar
  dl versionedparcelable-1.1.1.aar $G/androidx/versionedparcelable/versionedparcelable/1.1.1/versionedparcelable-1.1.1.aar
  dl concurrent-futures-1.0.0.jar $G/androidx/concurrent/concurrent-futures/1.0.0/concurrent-futures-1.0.0.jar
  dl lifecycle-runtime-2.3.1.aar $G/androidx/lifecycle/lifecycle-runtime/2.3.1/lifecycle-runtime-2.3.1.aar
  dl lifecycle-common-2.3.1.jar $G/androidx/lifecycle/lifecycle-common/2.3.1/lifecycle-common-2.3.1.jar
  dl core-common-2.1.0.jar $G/androidx/arch/core/core-common/2.1.0/core-common-2.1.0.jar
  dl core-runtime-2.1.0.aar $G/androidx/arch/core/core-runtime/2.1.0/core-runtime-2.1.0.aar
  dl guava-33.0.0-android.jar $M/com/google/guava/guava/33.0.0-android/guava-33.0.0-android.jar
  dl failureaccess-1.0.2.jar $M/com/google/guava/failureaccess/1.0.2/failureaccess-1.0.2.jar
  dl listenablefuture-9999.jar $M/com/google/guava/listenablefuture/9999.0-empty-to-avoid-conflict-with-guava/listenablefuture-9999.0-empty-to-avoid-conflict-with-guava.jar
  dl jsr305-3.0.2.jar $M/com/google/code/findbugs/jsr305/3.0.2/jsr305-3.0.2.jar
  dl checker-qual-3.42.0.jar $M/org/checkerframework/checker-qual/3.42.0/checker-qual-3.42.0.jar
  dl error_prone_annotations-2.23.0.jar $M/com/google/errorprone/error_prone_annotations/2.23.0/error_prone_annotations-2.23.0.jar
  dl j2objc-annotations-3.0.0.jar $M/com/google/j2objc/j2objc-annotations/3.0.0/j2objc-annotations-3.0.0.jar
}
fetch_libs

# Ekstrak AAR: classes.jar buat classpath/d8, res/ buat digabung aapt2.
# R.class bawaan library dibuang; R digenerate ulang aapt2 lewat
# --extra-packages supaya ID resource-nya cocok dengan APK final.
mkdir -p "$WORK/aar" "$WORK/libjars"
LIB_CP=""
RES_ZIPS=()
for aar in libs/*.aar; do
  name="$(basename "$aar" .aar)"
  mkdir -p "$WORK/aar/$name"
  unzip -q -o "$aar" -d "$WORK/aar/$name"
  cp "$WORK/aar/$name/classes.jar" "$WORK/libjars/$name.jar"
  zip -q -d "$WORK/libjars/$name.jar" '*/R.class' '*/R$*.class' >/dev/null 2>&1 || true
  LIB_CP="$LIB_CP:$WORK/libjars/$name.jar"
  if [ -d "$WORK/aar/$name/res" ]; then
    "$BT/aapt2" compile --dir "$WORK/aar/$name/res" -o "$WORK/res-$name.zip"
    RES_ZIPS+=("$WORK/res-$name.zip")
  fi
done
for jar in libs/*.jar; do
  name="$(basename "$jar" .jar)"
  cp "$jar" "$WORK/libjars/$name.jar"
  zip -q -d "$WORK/libjars/$name.jar" '*/R.class' '*/R$*.class' >/dev/null 2>&1 || true
  LIB_CP="$LIB_CP:$WORK/libjars/$name.jar"
done
EXTRA_PKGS="androidx.media3.exoplayer:androidx.media3.exoplayer.hls:androidx.media3.common:androidx.media3.datasource:androidx.media3.extractor:androidx.media3.decoder:androidx.media3.container:androidx.media3.database:androidx.core:androidx.annotation.experimental:androidx.lifecycle.runtime:androidx.versionedparcelable:androidx.exifinterface:androidx.arch.core"

python3 make-icon.py
# v10.0: artwork original resolusi tinggi + font display lengkap
# dibuat ulang prosedural. Tanpa aurora/pelangi/partikel.
python3 generate-assets.py
"$BT/aapt2" compile --dir res -o "$WORK/res.zip"
mkdir -p "$WORK/gen"
"$BT/aapt2" link -o "$WORK/unsigned.apk" -I "$ANDROID_JAR" \
  --manifest AndroidManifest.xml --java "$WORK/gen" \
  --extra-packages "$EXTRA_PKGS" -A assets "$WORK/res.zip" "${RES_ZIPS[@]}"

mkdir -p "$WORK/classes"
javac -encoding UTF-8 -source 17 -target 17 -cp "$ANDROID_JAR$LIB_CP" -d "$WORK/classes" \
  $(find "$WORK/gen" -name 'R.java') \
  $(find src -name '*.java' | sort)
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 --output "$WORK" \
  $(find "$WORK/classes" -name '*.class') "$WORK"/libjars/*.jar

(cd "$WORK" && zip -q unsigned.apk classes*.dex)
"$BT/zipalign" -f 4 "$WORK/unsigned.apk" "$WORK/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-key-alias ridomusic \
  --ks-pass "pass:$RIDOMUSIC_KS_PASS" --key-pass "pass:$RIDOMUSIC_KS_PASS" \
  --out "$OUT" "$WORK/aligned.apk"

echo "=== apksigner verify ==="
"$BT/apksigner" verify --verbose "$OUT" | head -12
echo "=== aapt2 dump badging ==="
"$BT/aapt2" dump badging "$OUT" | grep -E "^(package|sdkVersion|targetSdkVersion|application-label|uses-permission|launchable-activity):" || true
echo "=== isi APK ==="
unzip -l "$OUT"
"$BT/dexdump" "$OUT" > "$WORK/dexdump.txt" 2>/dev/null || true
if grep -qi "android/webkit" "$WORK/dexdump.txt"; then
  echo "PERINGATAN: ada referensi webkit di dex"
else
  echo "dex bersih: tidak ada android/webkit (bukan WebView)"
fi
if grep -q "Landroidx/media3/exoplayer/ExoPlayer;" "$WORK/dexdump.txt"; then
  echo "dex berisi ExoPlayer Media3"
else
  echo "PERINGATAN: ExoPlayer tidak ketemu di dex"
fi
if grep -q "Landroidx/media3/exoplayer/hls/HlsMediaSource;" "$WORK/dexdump.txt"; then
  echo "dex berisi HlsMediaSource Media3"
else
  echo "PERINGATAN: HlsMediaSource tidak ketemu di dex"
fi
ls -lh "$OUT"
