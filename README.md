# KnockOut Alarm

A native Android alarm that uses on-device camera pose detection to count boxing punches or push-ups. The project was exported from Google AI Studio and uses Kotlin, Jetpack Compose, CameraX, ML Kit, Room and Gradle.

## Quick start

Requirements: JDK 17 (recommended), Android SDK Platform 36.1, Build Tools 36.0.0, Platform Tools and internet access for Gradle/Maven/Google dependencies. The included Gradle wrapper pins Gradle 9.3.1; Android Gradle Plugin is 9.1.1. Android devices must run API 24 or later; target SDK is 36.

1. Clone this repository and open the root in Android Studio, or run the commands below.
2. Set ANDROID_HOME to your Android SDK directory (or configure local.properties). Install the platform and build tools using the Android SDK Manager. Review/accept the Android SDK licenses as needed.
3. On Linux/macOS, run `bash scripts/setup.sh` to validate prerequisites and install the required SDK packages if sdkmanager is available.
4. Build and test:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

On Windows, run the same tasks with `gradlew.bat` instead of `./gradlew`. Android Studio can install the debug APK on a connected phone. Alternatively, after a successful build and with a trusted test device connected:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## AI coding agents

Read [AGENTS.md](AGENTS.md) first, then [architecture and boundaries](docs/ARCHITECTURE.md) and [release checklist](docs/ROADMAP.md). Use a Git branch; do not silently change application ID, database versions, billing, or production services. GitHub Actions runs static project checks, debug build, tests and lint; inspect the actual run before declaring a build successful.

## Optional AI Coach

Core alarm, local pose detection and local progress storage do not require a Gemini key. The existing direct Gemini integration is for **owner-only debug testing**. Copy .env.example to .env and set GEMINI_API_KEY, or set the environment variable in your local build environment. Do not share APKs built with a real debug key: it can be extracted. Release builds deliberately have no embedded Gemini credential. The AI Coach reports unavailable until a secure authenticated backend (with rate limits and abuse controls) is implemented. External AI model access, costs and output are not verified by the build.

## Release

Do **not** use the debug key for production. Supply your existing upload keystore through KEYSTORE_PATH, STORE_PASSWORD and KEY_PASSWORD in the local or trusted CI secret environment (alias: upload). The release signing key is never committed. Run `:app:bundleRelease` only when those credentials are configured. A successful build alone does not establish alarm reliability or Play approval: follow the device test checklist and resolve external service/billing gaps first.
