# Telega for Android

Telega is an unofficial Android messaging client based on the open-source Telegram Android client, with Telega-specific features and branding. The installed application ID is `org.telega.messenger`.

Internal Java classes still use the upstream `org.telegram.*` namespace. Those names identify source classes and must not be globally renamed independently of their source packages.

## Android APK builds

Stable Telega uses the universal `assembleAfatRelease` variant, package `org.telega.messenger`, and asset `Telega.apk`. Beta is a separate, opt-in build and uses `org.telega.messenger.beta`.

- [GitHub Releases](https://github.com/kirovo389-creator/Telega/releases)
- [APK workflow](https://github.com/kirovo389-creator/Telega/actions/workflows/build-apk.yml)
- [Stable release and push prerequisites](docs/telega-modernization.md)

## Configuring Telega

We welcome all developers to use our API and source code to create applications on our platform.
There are several things we require from **all developers** for the moment.

1. [**Obtain your own api_id**](https://core.telegram.org/api/obtaining_api_id) for your application.
2. Please **do not** use the name Telegram for your app — or make sure your users understand that it is unofficial.
3. Kindly **do not** use our standard logo (white paper plane in a blue circle) as your app's logo.
3. Please study our [**security guidelines**](https://core.telegram.org/mtproto/security_guidelines) and take good care of your users' data and privacy.
4. Please remember to publish **your** code too in order to comply with the licences.

### API, Protocol documentation

Telegram API manuals: https://core.telegram.org/api

MTproto protocol manuals: https://core.telegram.org/mtproto

### Compilation Guide

**Note**: In order to support [reproducible builds](https://core.telegram.org/reproducible-builds), this repo contains dummy release.keystore,  google-services.json and filled variables inside BuildVars.java. Before publishing your own APKs please make sure to replace all these files with your own.

You will require Android Studio 2025.1.4, Android NDK 27.2.12479018 and Android SDK 36.

1. Clone the Telegram source code with its submodules:
   ```bash
   git clone --recursive --shallow-submodules https://github.com/kirovo389-creator/Telega.git Telega
   ```
   In case you forgot the `--recursive` flag, change to the `Telegram` directory and run:
   ```bash
   git submodule init && git submodule update --init --recursive --depth=1
   ```
2. Copy your release.keystore into TMessagesProj/config
3. Fill out RELEASE_KEY_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_STORE_PASSWORD in gradle.properties to access your  release.keystore
4.  Go to https://console.firebase.google.com/ and register Android apps for `org.telega.messenger`, `org.telega.messenger.beta`, and `org.telega.messenger.web`, enable Firebase Messaging, and place the generated `google-services.json` in `TMessagesProj`.
5. Open the project in the Studio (note that it should be opened, NOT imported).
6. Fill out values in TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java – there’s a link for each of the variables showing where and which data to obtain.
7. You are ready to compile Telegram.

### Localization

We moved all translations to https://translations.telegram.org/en/android/. Please use it.

### On-device translation

Telega includes optional automatic incoming-message translation and reply translation using Google ML Kit's on-device language models. Enable chat translation from the translation control in a conversation. The first translation for a language pair downloads the required model; an internet connection is needed for that download. Once installed, translation runs on the device. If a language is unsupported or a model cannot be downloaded, the original message remains unchanged.
