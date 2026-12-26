# Kerala Calendar

Standalone offline Android calendar app (2019–2027) with Malayalam Kollavarsham dates, moon phase symbols, official Kerala Government public holidays, Sundays and Second Saturdays markings, daily diary with local photos/files/location, and offline reminders.

## Download the APK from GitHub

GitHub only stores source code, so this repository includes an automated GitHub Actions workflow (`.github/workflows/build-apk.yml`) that compiles the installable APK for you.

1. Open your repository on GitHub and go to the **Actions** tab.
2. Click the latest **Build Debug APK** run (or click **Run workflow** to start one manually) and wait a few minutes for it to finish.
3. Download the APK from either:
   - **Releases** page on your repo → download **`Kerala-Calendar-<version>.apk`** directly (ready to install on Android), **or**
   - Bottom of the Actions run page → **Artifacts** → **`app-debug-apk`** (zip containing `app-debug.apk`).

## Installing & Updating Notes

- **Debug APK prompts:** CI builds an unsigned-by-Play debug APK (`debuggable="true"`), so Android/Play Protect will show standard sideload warnings on install. Minimum supported OS is Android 7.0 (`minSdk = 24`).
- **One-time reinstall when switching signing keys:** If you previously installed an older APK signed with a different key, Android will reject an update with *"App not installed as package conflicts with an existing package."* Back up your diaries and reminders (using the app's On-Device JSON backup), uninstall the old app once, and install the latest release. All subsequent builds signed with the same persistent `DEBUG_KEYSTORE_B64` secret will update in place.

## GitHub Actions Secrets (Settings → Secrets and variables → Actions)

| Secret | Required? | Purpose |
| --- | --- | --- |
| `DEBUG_KEYSTORE_B64` | Recommended | Base64-encoded `debug.keystore` (`storepass`/`keypass` `android`, alias `androiddebugkey`) so every CI build uses the exact same signature for in-place updates. |
| `DEBUG_KEYSTORE_SHA256` | Optional | Expected SHA-256 certificate fingerprint (with or without colons). CI fails fast if the keystore doesn't match. |
| `GOOGLE_SERVICES_JSON` | Optional | Full **file contents** (not a file path) of Firebase `google-services.json` for `com.aistudio.keralacalendar.mrbkdl`. Required for Google Sign-In & Cloud Backup. |
| `GOOGLE_SERVICES_JSON_B64` | Optional | Base64-encoded alternative to `GOOGLE_SERVICES_JSON`. |

If `GOOGLE_SERVICES_JSON` is omitted or invalid, the app still builds and runs cleanly in **offline-only mode** (calendar, diary, reminders, and local JSON backup work without Google Sign-In). Register the release's **SHA-1** and **SHA-256** fingerprints (printed in the release notes and workflow summary) in your Firebase Console Android app settings for Google Sign-In to succeed.

