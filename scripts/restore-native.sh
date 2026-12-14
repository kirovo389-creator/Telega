#!/usr/bin/env bash
# Build 54, commit 9e1800ca. Never use an unverified "latest" binary.
set -euo pipefail
out=${1:?expected empty output directory}
fingerprint=$(git rev-parse HEAD:TMessagesProj/jni HEAD:TMessagesProj/build.gradle HEAD:TMessagesProj_App/build.gradle HEAD:build.gradle HEAD:gradle/wrapper/gradle-wrapper.properties HEAD:gradle.properties | sha256sum | cut -d' ' -f1)
[[ "$fingerprint" == "b584923c0f6a76bf2a8f99dcc945700921ce8dd0892b5a43de758adc896b9d97" ]] || exit 1
archive=$(mktemp)
trap 'rm -f "$archive"' EXIT
curl -fsSL --retry 2 --max-time 100 -o "$archive" https://github.com/kirovo389-creator/Telega/releases/download/telega-build-54/Telega.apk
echo "b9c4992586b41b52c5e5e9f84f56e2a64b92ae83d8823c07c96355530f4396a2  $archive" | sha256sum --check
mkdir "$out"
for abi in arm64-v8a armeabi-v7a x86 x86_64; do
    mkdir "$out/$abi"
    unzip -p "$archive" "lib/$abi/libtmessages.49.so" > "$out/$abi/libtmessages.49.so"
    test -s "$out/$abi/libtmessages.49.so"
done
