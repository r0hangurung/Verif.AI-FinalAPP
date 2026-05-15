# Verif.AI Android App

Verif.AI is a native Android application for:
- Detecting whether text is AI-generated
- Humanizing AI-generated text
- Re-checking the rewritten text until it reaches a lower AI score target

The app is implemented with Java, Android Views/XML, and direct HTTP calls via OkHttp.

## What This Project Includes

- A single Android application module: `app`
- Two user flows in one screen:
  - AI Checker
  - AI Humanizer
- Navigation drawer to switch flows
- RapidAPI integrations for detection and humanization
- Local temporary storage for the most recently humanized text (SharedPreferences)

## Core Features

### 1) AI Checker

- Accepts user text input (minimum 50 characters)
- Calls AI detection API
- Displays:
  - AI percentage
  - Status label (`AI Detected` or `Likely Human`)
  - Gauge animation

### 2) AI Humanizer

- Accepts AI-like input text
- Calls humanizer API
- Displays rewritten output
- Immediately verifies rewritten output with detector API
- Automatically retries humanization up to 3 attempts if score is still above target

### 3) Auto-transfer Between Flows

- If humanization is successful (or reaches best attempt), output is stored
- Returning to AI Checker auto-populates the checker with stored text and score

## Tech Stack

- Language: Java 11 source/target compatibility
- UI: Android XML layouts + AppCompat/Material components
- Networking: OkHttp 4.12.0
- JSON parsing: Gson 2.10.1
- Build system: Gradle (Kotlin DSL)
- Android Gradle Plugin: 9.1.0
- Gradle Wrapper: 9.3.1

## Project Structure

```text
VerifAI-Project/
├─ app/
│  ├─ src/main/java/com/example/myapplication/
│  │  ├─ MainActivity.java
│  │  ├─ DetectorResponse.java
│  │  └─ HumanizerResponse.java
│  ├─ src/main/res/
│  │  ├─ layout/activity_main.xml
│  │  ├─ layout/nav_header.xml
│  │  ├─ menu/drawer_menu.xml
│  │  ├─ values/strings.xml
│  │  ├─ values/colors.xml
│  │  ├─ values/themes.xml
│  │  └─ drawable/*
│  └─ src/main/AndroidManifest.xml
├─ gradle/libs.versions.toml
├─ build.gradle.kts
├─ settings.gradle.kts
└─ gradlew
```

## API Integrations

The app uses two RapidAPI endpoints:

- Detector:
  - Host: `ai-content-detector-ai-gpt.p.rapidapi.com`
  - Path: `/api/detectText/`
- Humanizer:
  - Host: `best-ai-humanizer.p.rapidapi.com`
  - Path: `/aitohuman`

### Request/Response Handling

- Requests are JSON payloads with `text`
- Responses are parsed via Gson into:
  - `DetectorResponse`
  - `HumanizerResponse`
- Humanizer responses support multiple possible fields (`result`, `output`, `humanized_text`)

## Requirements

- Android Studio (recent stable) or Gradle CLI
- Android SDK with API 36 platform (project targets SDK 36)
- Internet connection (required for Gradle/toolchain downloads and API calls)

JDK setup is lighter than usual here:
- The Gradle wrapper is included for Windows (`gradlew.bat`) and macOS/Linux (`gradlew`)
- Gradle is configured to auto-provision a compatible JDK 17 toolchain when needed
- If `local.properties` is missing, Gradle tries to auto-detect the Android SDK from common Windows, macOS, and Linux locations, plus `ANDROID_SDK_ROOT` / `ANDROID_HOME`

## Setup

1. Clone the repository.
2. Make sure the Android SDK is installed.
3. Optionally set `ANDROID_SDK_ROOT` if your SDK is in a custom location.
4. Open the project in Android Studio or use the Gradle wrapper from the terminal.
5. Let Gradle sync complete and install API 36 if prompted.
6. Run on an emulator or physical device.

## Build and Run

### Debug build

```bash
./gradlew assembleDebug
```

Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

### Install debug build on connected device

```bash
./gradlew installDebug
```

Windows PowerShell:

```powershell
.\gradlew.bat installDebug
```

### Run unit tests

```bash
./gradlew testDebugUnitTest
```

Windows PowerShell:

```powershell
.\gradlew.bat testDebugUnitTest
```

### Run instrumented tests

```bash
./gradlew connectedDebugAndroidTest
```

Windows PowerShell:

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

## Important Configuration Notes

### 1) Android SDK path is local-machine specific

`local.properties` is still machine-specific, but the project now tries to generate it automatically when it is missing.

Auto-detection checks:
- `ANDROID_SDK_ROOT`
- `ANDROID_HOME`
- Windows default: `C:\Users\<your-user>\AppData\Local\Android\Sdk`
- macOS default: `/Users/<your-user>/Library/Android/sdk`
- Linux default: `/home/<your-user>/Android/Sdk`

If none of those exist, Android Studio can create `local.properties` for you or you can add it manually.

### 2) API Keys are currently hardcoded in app code

`MainActivity` currently includes direct RapidAPI keys.

For production or shared repositories, move secrets to a safer mechanism, such as:
- `local.properties` + `BuildConfig` fields
- environment-driven CI secret injection
- backend proxy/service layer

Also rotate keys if they were committed publicly.

## Behavior Details

- Humanizer verification target is 25% AI score.
- Maximum humanization attempts is 3.
- If score does not meet target, the app still keeps the best available rewritten text.
- SharedPreferences keys used:
  - `last_humanized_text`
  - `last_humanized_score`

## Permissions

From `AndroidManifest.xml`:
- `android.permission.INTERNET`

No camera, storage, or location permissions are requested.

## Current Test Status in Repo

- Includes default template tests:
  - `ExampleUnitTest`
  - `ExampleInstrumentedTest`
- No dedicated tests yet for network/API flows or UI state transitions.

## Recommended Next Improvements

- Move API keys out of source code
- Add repository/service layer to separate networking from UI
- Add loading/error/empty-state UI polish for all request paths
- Add retry/backoff and better API error mapping
- Add unit tests for response parsing and retry logic
- Add instrumentation tests for Checker/Humanizer flow
- Consider migrating to Kotlin + MVVM for maintainability

## License

No license file is currently present in the repository.
If this project will be shared publicly, add a license (for example, MIT or Apache-2.0).
