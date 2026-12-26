#!/usr/bin/env bash
# Local Android preview. Never distribute build/ or its signing material.
set -euo pipefail
umask 077
cd "$(dirname "$0")"

studio="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
if [[ -z "${JAVA_HOME:-}" && -x "$studio/bin/javac" ]]; then
    export JAVA_HOME="$studio"
fi
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi

default_sdk="$HOME/Android/Sdk"
if [[ "$(uname -s)" == Darwin ]]; then default_sdk="$HOME/Library/Android/sdk"; fi
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$default_sdk}}"
platform="$sdk/platforms/android-35/android.jar"
tools="$sdk/build-tools/${BUILD_TOOLS_VERSION:-35.0.0}"
if [[ ! -f "$platform" || ! -x "$tools/aapt2" ]]; then
    echo 'Set ANDROID_HOME to an SDK with platform android-35 and Build Tools 35.0.0 (or set BUILD_TOOLS_VERSION).' >&2
    exit 1
fi
for tool in javac jar keytool zip openssl; do
    command -v "$tool" >/dev/null || { echo "Missing $tool. Use JDK 17 or 21, zip and OpenSSL." >&2; exit 1; }
done

mkdir -p build
tmp="$(mktemp -d build/work.XXXXXXXX)"
trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/classes" "$tmp/dex" "$tmp/gen"
"$tools/aapt2" compile --dir res -o "$tmp/resources.zip"
"$tools/aapt2" link --manifest AndroidManifest.xml -I "$platform" \
    --java "$tmp/gen" -o "$tmp/base.apk" "$tmp/resources.zip"
sources=()
while IFS= read -r -d '' path; do sources+=("$path"); done < <(find src "$tmp/gen" -name '*.java' -print0)
javac -source 8 -target 8 -Xlint:-options -encoding UTF-8 \
    -bootclasspath "$platform:$tools/core-lambda-stubs.jar" -d "$tmp/classes" "${sources[@]}"
jar cf "$tmp/classes.jar" -C "$tmp/classes" .
"$tools/d8" --debug --min-api 29 --lib "$platform" --output "$tmp/dex" "$tmp/classes.jar"
zip -qj "$tmp/base.apk" "$tmp"/dex/*.dex
"$tools/zipalign" -f 4 "$tmp/base.apk" "$tmp/aligned.apk"

# Reuse a private preview key so local upgrades can preserve app data.
signing=build/.signing
if [[ ! -d "$signing" ]]; then
    mkdir "$tmp/key"
    openssl rand -hex 32 > "$tmp/key/pass"
    keytool -genkeypair -keystore "$tmp/key/preview.p12" -storetype PKCS12 \
        -storepass:file "$tmp/key/pass" -alias still -keyalg RSA -keysize 2048 \
        -validity 3650 -dname "CN=Still Local Preview"
    mv "$tmp/key" "$signing"
fi
"$tools/apksigner" sign --ks "$signing/preview.p12" --ks-pass "file:$signing/pass" \
    --ks-key-alias still --v4-signing-enabled false --out "$tmp/signed.apk" "$tmp/aligned.apk"
"$tools/apksigner" verify --verbose "$tmp/signed.apk"
"$tools/zipalign" -c 4 "$tmp/signed.apk"
mv "$tmp/signed.apk" build/Still-preview.apk
echo "Created $PWD/build/Still-preview.apk"
