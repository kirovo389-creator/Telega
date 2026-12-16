# Telega: settings, local extensions and stable Android release

## References and decisions

- [exteraGram](https://github.com/exteraSquad/exteraGram): settings and plugin management UX, not a copied Python runtime.
- [AyuGram Android](https://github.com/AyuGram/AyuGram4A): reference for explicit local customization; this project does not modify account entitlements or payment state.
- [Forkgram](https://github.com/Forkgram/TelegramAndroid) and [Mercurygram](https://github.com/Mercurygram/Mercurygram): practical controls, grouped settings and privacy-minded defaults.
- [Nekogram](https://github.com/Nekogram/Nekogram): baseline profiles are a reference for a future cold-start benchmark, not evidence that Telega starts faster.
- VexGram's Android source was not verified. A public Doxgram candidate mirrored AyuGram's README, so it was not treated as an authoritative source of new capabilities.
- The new icon is a native vector with standard, round, adaptive and themed variants. The new hub uses local settings search. The motion work stops decorative snow frames and sensor work when animation is disabled or the effect is hidden; it does not claim whole-app performance gains.

## Release prerequisites

Stable package: `org.telega.messenger`; variant: `:TMessagesProj_App:assembleAfatRelease`. The built artifact is `Telega.apk`; never substitute the `.beta` package.

Only the main push pipeline publishes. Manual builds produce artifacts only, and the two old publication workflows are retired. Signing runs without a repository write token; publishing runs in a separate job after checking the APK digest.

The old public build 58 uses the signing certificate associated with the checked-in sample keystore. Treat that key as public. Do not sign a new public stable build with it. An unrelated private signing key will normally not update an existing installation signed by the public key. Decide and communicate a migration plan before publication; do not silently uninstall anything.

The maintainer must provision a private key through the GitHub Actions environment `telega-release`, limited to protected `main`, using secrets (`TELEGA_KEYSTORE_BASE64`, `TELEGA_STORE_PASSWORD`, `TELEGA_KEY_PASSWORD`, `TELEGA_KEY_ALIAS`) and pin its normalized SHA-256 certificate under the environment variable `TELEGA_STABLE_CERT_SHA256`. Do not put keys or passwords in source control or chat.

Existing Firebase entries for Telega are copies of upstream entries. A copied package name is not a registration. Obtain the actual Android app configuration for `org.telega.messenger` in an authorized Firebase project and configure authorization on the sender side. Store the Android config in Actions as `TELEGA_GOOGLE_SERVICES_BASE64`. A valid config file alone does not demonstrate that Telegram or the authorized push sender can deliver to its tokens. See the [Firebase registration guide](https://firebase.google.com/docs/android/setup) and [Telegram push API](https://core.telegram.org/api/push-updates).

## Acceptance checks before announcing a stable release

1. Confirm push success on a physical GMS Android device with notification permission on. Lock the screen and leave the app in the background without force-stopping; receive a friend DM, bot message with Anti-Bot off, unmuted channel post, and group mention. Confirm muted notifications are still muted. Android force-stop is not the same as the screen being locked.
2. Smoke-test Telega settings and search in light/dark mode and Russian/English. Verify icon masks, animation disabled, local style off/on across app restart and the official Stars screen without buying anything.
3. Exercise plugin import, explicit enable/disable, all supported local actions, removal, and rejection of invalid capabilities and oversized manifests.
4. Verify package ID, version code, minimum SDK, supported ABIs, signature fingerprint, and APK SHA-256. Install a release candidate and test launch; verify both clean install and the approved upgrade/migration path. Check the actual GitHub release asset digest before calling the release complete.
