#!/bin/sh
# Builds AppTimer.apk without Gradle (Ubuntu: aapt apksigner zipalign dalvik-exchange android-sdk-platform-23 zip).
set -e
cd "$(dirname "$0")"
JAR=${ANDROID_JAR:-/usr/lib/android-sdk/platforms/android-23/android.jar}
rm -rf build && mkdir -p build/classes build/test

javac -d build/test app/src/main/java/com/example/apptimer/UsageCalculator.java test/UsageCalculatorTest.java
java -cp build/test UsageCalculatorTest

aapt2 compile --dir app/src/main/res -o build/res.zip
aapt2 link -I "$JAR" --manifest app/src/main/AndroidManifest.xml \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 3 --version-name 1.2 \
  -o build/unsigned.apk build/res.zip
javac --release 8 -classpath "$JAR" -d build/classes app/src/main/java/com/example/apptimer/*.java
dalvik-exchange --dex --output=build/classes.dex build/classes
(cd build && zip -q unsigned.apk classes.dex)
zipalign -f 4 build/unsigned.apk build/aligned.apk
[ -f debug.keystore ] || keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias key -keyalg RSA -keysize 2048 -validity 10000 -dname CN=AppTimer
apksigner sign --ks debug.keystore --ks-pass pass:android --out build/AppTimer.apk build/aligned.apk
apksigner verify build/AppTimer.apk && echo "Built build/AppTimer.apk"
