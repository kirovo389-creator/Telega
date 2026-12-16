#!/usr/bin/env bash
# Builds only the no-FCM preview in the CI checkout.
set -euo pipefail
umask 077
: "${ANDROID_HOME:?}" "${RUNNER_TEMP:?}" "${GITHUB_RUN_NUMBER:?}" "${GITHUB_SHA:?}"
[[ "$GITHUB_RUN_NUMBER" =~ ^[0-9]+$ ]]
version=$((110000000 + GITHUB_RUN_NUMBER))
(( version < 210000000 ))
version_code=$((version * 10 + 9))
key_path=TMessagesProj/config/release.keystore
if [[ -n "${TELEGAPREVIEW_KEYSTORE:-}${TELEGAPREVIEW_PASSWORD:-}${TELEGAPREVIEW_ALIAS:-}" ]]; then
  : "${TELEGAPREVIEW_KEYSTORE:?}" "${TELEGAPREVIEW_PASSWORD:?}" "${TELEGAPREVIEW_ALIAS:?}"
  printf '%s' "$TELEGAPREVIEW_KEYSTORE" | base64 --decode > "$key_path"
  export ORG_GRADLE_PROJECT_RELEASE_STORE_PASSWORD="$TELEGAPREVIEW_PASSWORD"
  export ORG_GRADLE_PROJECT_RELEASE_KEY_PASSWORD="$TELEGAPREVIEW_PASSWORD"
  export ORG_GRADLE_PROJECT_RELEASE_KEY_ALIAS="$TELEGAPREVIEW_ALIAS"
  signing_note='Использован настроенный ключ предрелизов. Установка поверх возможна только при совпадающей подписи.'
else
  pass="$(openssl rand -hex 24)"
  echo "::add-mask::$pass"
  export ORG_GRADLE_PROJECT_RELEASE_STORE_PASSWORD="$pass"
  export ORG_GRADLE_PROJECT_RELEASE_KEY_PASSWORD="$pass"
  export ORG_GRADLE_PROJECT_RELEASE_KEY_ALIAS=telega-preview
  rm -f "$key_path"
  keytool -genkeypair -alias telega-preview -keyalg RSA -keysize 3072 -validity 3650 \
    -storetype PKCS12 -keystore "$key_path" -storepass:env ORG_GRADLE_PROJECT_RELEASE_STORE_PASSWORD \
    -dname 'CN=Telega Preview'
  signing_note='Использован одноразовый ключ этого запуска. Только чистая установка: APK не обновит старую Telega или предыдущий предрелиз поверх.'
fi
unset TELEGAPREVIEW_KEYSTORE TELEGAPREVIEW_PASSWORD TELEGAPREVIEW_ALIAS pass
chmod 600 "$key_path"
keytool -exportcert -alias "$ORG_GRADLE_PROJECT_RELEASE_KEY_ALIAS" -keystore "$key_path" \
  -storepass:env ORG_GRADLE_PROJECT_RELEASE_STORE_PASSWORD -file "$RUNNER_TEMP/telega-preview.der"
cert="$(sha256sum "$RUNNER_TEMP/telega-preview.der" | cut -d' ' -f1)"
[[ "$cert" != a08d7dc323ddf71ef3201944397e0d3cce7d40847263e11f328b68bbe19229ab ]]
sed -i -e '/^RELEASE_.*=/d' -e "s/^APP_VERSION_CODE=.*/APP_VERSION_CODE=$version/" gradle.properties
grep -qx 'APP_PACKAGE=org.telega.messenger' gradle.properties
# No Huawei module is included in this branch.
if rg -n 'apply plugin:.*(agconnect|agcp)|id\(.+(agconnect|agcp)' --glob '*gradle*'; then
  echo '::error::Unexpected Huawei plugin application'; exit 1
fi
sed -i -e "/classpath 'com\.huawei\.agconnect:agcp:/d" -e "/maven { url 'https:\/\/developer\.huawei\.com\/repo\/' }/d" build.gradle
# Firebase resources belong to the application, not the Telegram-named library.
sed -i "/^apply plugin: 'com\.google\.gms\.google-services'$/d" TMessagesProj/build.gradle
python3 - <<'PY'
import json
from pathlib import Path
p = Path('TMessagesProj_App/build.gradle')
s = p.read_text()
a = s.index('        release {', s.index('    buildTypes {'))
b = s.index('\n        }', a)
t = s[a:b]
assert 'debuggable false' in t and 'minifyEnabled true' in t and 'shrinkResources true' in t
p.write_text(s[:a] + t.replace('minifyEnabled true', 'minifyEnabled false').replace('shrinkResources true', 'shrinkResources false') + s[b:])
placeholder = {
    'project_info': {'project_number':'000000000000', 'project_id':'telega-preview-no-fcm', 'storage_bucket':'telega-preview-no-fcm.invalid'},
    'client': [{
        'client_info': {'mobilesdk_app_id':'1:000000000000:android:0000000000000000000000',
                        'android_client_info':{'package_name':'org.telega.messenger'}},
        'api_key':[{'current_key':'AIza00000000000000000000000000000000000'}]
    }], 'configuration_version':'1'
}
Path('TMessagesProj_App/google-services.json').write_text(json.dumps(placeholder))
manifest = Path('TMessagesProj/src/main/AndroidManifest.xml')
s = manifest.read_text()
marker = '        <receiver android:name="org.telegram.ui.TelegaInstall$Result"'
assert s.count(marker) == 1 and 'firebase_messaging_auto_init_enabled' not in s
manifest.write_text(s.replace(marker, '        <meta-data android:name="firebase_messaging_auto_init_enabled" android:value="false" />\n'+marker, 1))
loader = Path('TMessagesProj/src/main/java/org/telegram/messenger/ApplicationLoader.java')
s = loader.read_text()
marker = '    private void initPushServices() {'
assert s.count(marker) == 1
loader.write_text(s.replace(marker, marker+'\n        if (true) return; // Preview has no authorized FCM sender.', 1))
PY
python3 scripts/telega_brand.py
bash ./gradlew --no-daemon --max-workers=3 --console=plain \
  '-Dorg.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=768m -Dfile.encoding=UTF-8' \
  -Pkotlin.compiler.execution.strategy=in-process :TMessagesProj_App:assembleAfatRelease
apk="$(find TMessagesProj_App/build/outputs/apk/afat/release -maxdepth 1 -type f -name '*.apk' -print -quit)"
test -s "$apk"
tools="$ANDROID_HOME/build-tools/36.0.0"
"$tools/aapt" dump badging "$apk" > "$RUNNER_TEMP/telega-preview-badging.txt"
grep -F "package: name='org.telega.messenger'" "$RUNNER_TEMP/telega-preview-badging.txt"
grep -F "versionCode='$version_code'" "$RUNNER_TEMP/telega-preview-badging.txt"
! grep -q '^application-debuggable$' "$RUNNER_TEMP/telega-preview-badging.txt"
for abi in arm64-v8a armeabi-v7a x86 x86_64; do unzip -tq "$apk" "lib/$abi/libtmessages.49.so"; done
"$tools/zipalign" -c 4 "$apk"
"$tools/apksigner" verify --verbose --print-certs "$apk" | tee "$RUNNER_TEMP/telega-preview-certs.txt"
grep -Fx "Signer #1 certificate SHA-256 digest: $cert" "$RUNNER_TEMP/telega-preview-certs.txt"
cp "$apk" Telega.apk
sha256sum Telega.apk > Telega.apk.sha256
{
  echo 'Предварительная сборка обычной Telega (не Beta, пакет org.telega.messenger). Фоновые FCM-пуши отключены.'
  echo
  echo "**Подпись.** $signing_note Не удаляйте старую установку, если нужны её локальные данные."
  echo
  echo "Коммит: $GITHUB_SHA · versionCode: $version_code"
  echo
  echo 'Проверены пакет, подпись, SHA-256 и четыре ABI. Запуск на телефоне не проверялся.'
} > preview-release.md
