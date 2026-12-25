#!/bin/bash
# Builds CamGuard.apk. Needs: aapt apksigner zipalign dalvik-exchange libandroid-23-java and a JDK (apt install ...)
set -e; cd "$(dirname "$0")"; JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
rm -rf out; mkdir -p out/classes
javac -nowarn --release 8 -encoding UTF-8 -cp "$JAR" -d out/classes $(find src -name '*.java')
dalvik-exchange --dex --min-sdk-version=23 --output=out/classes.dex out/classes
aapt package -f -M AndroidManifest.xml -S res -I "$JAR" -F out/raw.apk
(cd out && aapt add raw.apk classes.dex >/dev/null)
zipalign -f 4 out/raw.apk out/aligned.apk
KEY=${KEYSTORE:-$HOME/camguard.jks}
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storepass camguard -alias cam -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=CamGuard" 
apksigner sign --ks "$KEY" --ks-pass pass:camguard --out CamGuard.apk out/aligned.apk
apksigner verify --print-certs CamGuard.apk | head -2; ls -l CamGuard.apk
