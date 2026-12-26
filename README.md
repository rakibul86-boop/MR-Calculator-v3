# CalcX Pro (MR Calculator) V3.0

**CalcX Pro** (formerly **MR Calculator**, `versionName = "3.0"`, `versionCode = 3`) is an offline-first Android calculator built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room (v3 with non-destructive migration)**, **DataStore**, **Firebase Firestore**, and **Android Keystore + AES-256-GCM** encryption.

Package Name: `com.aistudio.mrcalculator.wuswdc` (preserved)

## What's New in V3.0
- **CalcX Pro Branding**: Updated app identity (`CalcX Pro`, keeping `MR Calculator` secondary branding) and bumped version to `3.0` (`versionCode = 3`).
- **Customizable Navigation Bar V3**: Switch between **Bottom Bar**, **Navigation Drawer**, and **Floating** glass pill bar in **Settings → Navigation**. Wide screens automatically use a `NavigationRail`.
- **Multilingual & RTL Support**: Full runtime localization with localized `Context` + RTL layout switching for **English (`en`)**, **Hindi (`hi`)**, **Bengali (`bn`)**, **Urdu (`ur`, RTL)**, and **Arabic (`ar`, RTL)** using Android string resources (`res/values-*/strings.xml`).
- **Download Center**: Displays live `PackageInfo` version, `Build.SUPPORTED_ABIS`, configured release SHA-256 copy tool, release notes, APK/source download links (safely warning when not yet configured by the admin), and live **GitHub Releases API** update checking with offline caching.
- **Ask a Question & Bug Report**: Built-in forms with explicit consent, anonymous toggle, optional device diagnostics toggle, zero-permission Android Photo Picker screenshot reference note, Room offline queue, and automatic Firestore sync to `/feedback_submissions`.
- **Upgraded About App Screen**: Complete app/device/storage details plus all quick actions and community/source/policy links backed safely by admin-configured HTTPS URLs.
- **Web Admin Control Panel V3 (`web-admin/`)**: Upgraded with **CalcX Pro V3** defaults plus:
  - **Links & Releases**: Configure all 19 optional HTTPS URLs, APK links, SHA-256 checksum, file size, and update check API endpoint.
  - **Feedback Inbox**: Triage, filter (`QUESTION`/`BUG_REPORT`, `OPEN`/`IN_PROGRESS`/`RESOLVED`), and delete submitted user reports.
  - **Database Management**: Live collection counts, searchable record inspector, JSON backup export, and safe deletion for mutable collections (private File Vault contents never touch Firestore).

## Core Features Preserved
1. **Basic Calculator** (`BigDecimal` exact engine, history, memory, editable expression, haptics/sound)
2. **Scientific Calculator & Math Lab** (trig, inverse, hyperbolic, logs, roots, factorial, fractions, complex, 2×2 matrix, 3D vector, stats, combinatorics, equation solvers, numerical derivative/integral, graph plotter)
3. **14-Category Unit & Live Currency Converter** (`open.er-api.com`, offline cached)
4. **11 MIUI-Inspired Special Tools** (BMI, Age, Date Diff, Discount, GST, Percent, Loan, EMI, Investment, Split Bill, Numeral System)
5. **Secure File Vault** (AES-256-GCM, PBKDF2-SHA256, Keystore envelope, recovery code, biometric prompt)
6. **Privacy-First SAF File Manager**
7. **Calculation History** (Room)
8. **White Liquid Glass UI** (Light/Dark/System + instant Liquid Glass ON/OFF toggle)

## Build, Tests & GitHub Releases
- Run Unit Tests: `./gradlew :app:testDebugUnitTest`
- Build Debug APK: `./gradlew :app:assembleDebug`
- **CI Workflow** (`.github/workflows/android-debug.yml`): Runs unit tests, builds the universal Debug APK, generates `SHA256SUMS.txt`, and uploads artifacts.
- **Release Workflow** (`.github/workflows/android-release.yml`): Triggered on `v*` tags or manual `workflow_dispatch`. Builds the universal Debug APK, builds a signed Release APK **only** when repository secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) are configured, packages a source ZIP + `SHA256SUMS.txt`, uploads artifacts, and publishes a GitHub Release.
- Pure Kotlin/Compose builds produce a **Universal APK** compatible with `arm64-v8a`, `armeabi-v7a`, `x86_64`, and `x86`. No fake renamed ABI splits are created.

See **`WEB_ADMIN_SETUP.md`** for Firebase Hosting & Admin setup details.
