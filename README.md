# StudyMate AI

StudyMate AI is an Android application built with Kotlin and Jetpack Compose. The Android module uses Room for local persistence and integrates libraries for Firebase services, Gemini AI, networking, and document/image presentation.

## Requirements

- Android Studio with the Android SDK required by the Gradle configuration (compile SDK 36.1).
- JDK 21.
- Git and an internet connection for the initial Gradle/dependency download.

The app's minimum Android SDK is 24.

## Build locally

Clone the repository and open it in Android Studio, or use the Gradle wrapper from the repository root.

```bash
git clone https://github.com/kabeesh395-oss/STUDY-MATE.git
cd STUDY-MATE
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

On Windows PowerShell, use `gradlew.bat` instead of `./gradlew`.

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Release signing

`./gradlew bundleRelease` builds an **unsigned** Android App Bundle by default. It is for build verification, not distribution. Release signing requires all four environment variables from your secure environment: `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`. Incomplete settings or a missing keystore fail the build rather than falling back to a debug certificate. Never store the keystore, passwords, or signing credentials in this repository.

## Local configuration

1. Copy `.env.example` to `.env`.
2. Replace the placeholder `GEMINI_API_KEY` with a key for your own development environment when using Gemini-backed functionality.
3. Keep `.env` and all real credentials out of Git.

The Android Gradle configuration allows builds to proceed when Firebase's Google Services configuration is absent. Firebase-backed runtime features may still require a matching `app/google-services.json` from your own Firebase project. Do not commit private credentials or service-account keys.

## Project layout

- `app/` — Android application source, resources, and tests.
- `gradle/` — Gradle wrapper and version catalog.
- `assets/` — project assets.
- `.github/workflows/android.yml` — Android unit-test and debug-APK CI workflow.
- `codemagic.yaml` — Codemagic build configuration.

## Continuous integration

The Android CI workflow runs:

- `./gradlew testDebugUnitTest --no-daemon --stacktrace`
- `./gradlew assembleDebug assembleDebugAndroidTest --stacktrace`
- Unsigned release bundle verification and rejection of incomplete signing settings.
- Real emulator regression journeys and screenshots.

See the [Android CI workflow](.github/workflows/android.yml) for the authoritative build steps. CI results do not replace testing the installed APK on a physical device.

## Smart Notes import

The Upload Notes screen reads UTF-8 TXT, DOCX body text and PPTX slide text locally on an IO dispatcher. PPTX follows the main presentation’s slide order, including slides moved after creation. It skips unlisted slide parts and rejects missing or repeated slide references. Slide-only archives without either presentation metadata file retain numeric ordering. Notes and metadata are excluded. Up to five files can be staged. Each file is limited to 20,000 characters, 1,500 ZIP entries, 16 MiB expanded data and 2 MiB per selected XML part. Unsupported, unreadable or oversized inputs require pasted text. Review the editable text before generating notes. Saved text uses its actual UTF-8 byte count. AI generation may send that text to the configured service.

For Smart Notes, choose an unlocked PDF (1–12 pages), photo or camera capture. Android 15+ reads embedded PDF text first. When a page has no embedded text or only a page number (such as “Page 1” or “2 of 5”), the app scans the whole page for lesson text. Scans and photos use the bundled Latin-script recognizer on the device. Use clear, upright images. Review omissions, formulas and any non-Latin text before saving. Each PDF or image is limited to 16 MiB and 20,000 characters. Camera input is appended directly to the editor. Text, not the original PDF or image, is saved. Legacy binary Office formats still require pasted text. This does not add Question Paper Bank analysis. Run `./gradlew testDebugUnitTest --tests '*StudyTextReaderTest'` for parser regressions.

## Isolated local workspace preview

The cloud account's verified UID selects a separate Room database; the device-only workspace uses its own database. Changing account cancels the previous study model and clears its UI state. Delayed Firestore operations remain bound to the account that opened the workspace, never whichever user signs in next.

**Upgrade boundary:** the former shared `studymate_db` is intentionally preserved untouched and is not automatically assigned to either a guest or a cloud account, because its records had no reliable owner. This preview has no legacy import/owner-assignment UI or complete cloud restoration yet; test clean-install accounts, and do not uninstall or reset an older installation containing important data. No old DB is deleted or copied by the isolation change.
