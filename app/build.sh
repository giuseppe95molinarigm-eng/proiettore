#!/bin/bash
# Compila home-semplice.apk su Ubuntu/Debian.
# Richiede: default-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java
set -euo pipefail
cd "$(dirname "$0")"
JAR=/usr/lib/android-sdk/platforms/android-23/android.jar
KEY="${KEYSTORE:-$HOME/.proiettore.keystore}"
B=$(mktemp -d); trap 'rm -rf "$B"' EXIT
mkdir "$B/classes"
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storepass android -keypass android \
  -alias home -keyalg RSA -keysize 2048 -validity 10000 -dname CN=HomeSemplice
javac -nowarn -encoding UTF-8 -source 8 -target 8 -bootclasspath "$JAR" -d "$B/classes" \
  src/it/proiettore/home/*.java
dalvik-exchange --dex --min-sdk-version=21 --output="$B/classes.dex" "$B/classes"
aapt package -f -M AndroidManifest.xml -S res -I "$JAR" -F "$B/raw.apk"
(cd "$B" && aapt add raw.apk classes.dex >/dev/null)
zipalign -f 4 "$B/raw.apk" "$B/aligned.apk"
apksigner sign --ks "$KEY" --ks-pass pass:android --min-sdk-version 21 \
  --out ../home-semplice.apk "$B/aligned.apk"
rm -f ../home-semplice.apk.idsig
