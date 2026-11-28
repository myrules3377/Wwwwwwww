# NOVA Personal AI — Android project

A Kotlin + Jetpack Compose Android starter project for **NOVA Personal AI**.

- Kotlin package / Android namespace: `com.smartaihub.app`
- Installed Android application ID: `com.nova.personalai`
- UI: Jetpack Compose + Material 3
- Build system: Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21
- Minimum Android version: API 26 (Android 8.0)
- Compile / target SDK: 35

> `namespace` and `applicationId` are intentionally different because the requested values are different. The source package and `MainActivity` remain `com.smartaihub.app`; Android installs the app as `com.nova.personalai`.

## Repository file guide

```text
NOVA-Personal-AI/
├── .github/workflows/nova-apk.yml
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/com/smartaihub/app/
│           ├── MainActivity.kt
│           └── HubApi.kt
├── backend/
│   ├── .env.example
│   ├── package.json
│   └── server.js
├── gradle/wrapper/
│   ├── GradleWrapperMain.java
│   ├── gradle-wrapper.jar
│   └── gradle-wrapper.properties
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
└── settings.gradle.kts
```

### Root Gradle files

| Path | What it contains / does |
|---|---|
| `settings.gradle.kts` | Project name, plugin repositories, dependency repositories, and `:app` module include. |
| `build.gradle.kts` | Version declarations for Android Gradle Plugin, Kotlin Android, and Kotlin Compose plugins (`apply false`). |
| `gradle.properties` | Gradle JVM memory, AndroidX, non-transitive R classes, and Kotlin style flags. |
| `gradlew` / `gradlew.bat` | POSIX and Windows entry scripts for the included Gradle bootstrap. |
| `gradle/wrapper/gradle-wrapper.properties` | Pins Gradle 8.9 and verifies its distribution SHA-256 before extraction. |
| `gradle/wrapper/gradle-wrapper.jar` | Small project bootstrap JAR exposing `org.gradle.wrapper.GradleWrapperMain`; it downloads and verifies the Gradle distribution from the URL in the properties file. `GradleWrapperMain.java` is included so the bootstrap can be audited. CI regenerates the canonical Gradle wrapper files using the official Gradle 8.9 distribution before its build. |

### Android application files

| Path | What it contains / does |
|---|---|
| `app/build.gradle.kts` | Application plugin, namespace/application ID, SDK levels, Java/Kotlin 17, Compose + BuildConfig, backend URL constant, and Compose/Navigation/Coroutines/OkHttp dependencies. |
| `app/src/main/AndroidManifest.xml` | Internet and microphone permissions, app label, cleartext setting for local development backend, launcher activity, and speech-recognition service query. |
| `app/src/main/java/com/smartaihub/app/MainActivity.kt` | Compose entry point, bottom navigation, Home, Chat, Tasks, Integrations/Tools catalogue, Permission Center, AI Studio, History, Settings, speech-recognition intent, and Android Text-to-Speech. |
| `app/src/main/java/com/smartaihub/app/HubApi.kt` | OkHttp + coroutines client for `/health` and `/api/chat`, saved backend URL, JSON payloads, and network error handling. |

### Backend files

| Path | What it contains / does |
|---|---|
| `backend/server.js` | Optional Node.js Express API server. Provides `/health` and `/api/chat`, selects an agent, and forwards chat requests to an OpenAI-compatible model endpoint. |
| `backend/package.json` | Node.js backend dependencies and start scripts. |
| `backend/.env.example` | Example local backend environment settings. Copy to `.env` and set your provider URL/model there. Never commit API keys. |

### CI file

` .github/workflows/nova-apk.yml ` runs on pushes to `main` / `master` and on manual `workflow_dispatch`. It sets Java 17 and Android SDK, provisions Gradle 8.9, regenerates the official wrapper, runs `./gradlew --no-daemon assembleDebug`, and uploads `Nova-APK`.

## Build the APK

### Android Studio / local computer

1. Open the repository root in Android Studio (not the `app` folder alone).
2. Use JDK 17.
3. Let Android Studio sync Gradle and install Android SDK Platform 35 if prompted.
4. Run:

   ```bash
   ./gradlew assembleDebug
   ```

   On Windows:

   ```bat
   gradlew.bat assembleDebug
   ```

5. Debug APK output:

   `app/build/outputs/apk/debug/app-debug.apk`

The first build downloads Gradle and Maven dependencies and therefore requires internet access.

### GitHub Actions

Upload/push this repository to GitHub, open **Actions**, select **NOVA Android APK**, and run **Run workflow**. When successful, open the workflow run and download the `Nova-APK` artifact.

## Configure the backend

1. On the computer that will host the backend, install Node.js 18 or newer.
2. In `backend/`, copy `.env.example` to `.env` and set `AI_BASE_URL`, `AI_MODEL`, and (only if needed) `AI_API_KEY`.
3. Run `npm install` and `npm start` from `backend/`.
4. In the Android app's **Settings**, set the backend base URL.
   - Android emulator talking to the same computer: `http://10.0.2.2:3000/`
   - Physical Android phone: use the computer's reachable LAN address, for example `http://192.168.1.10:3000/`, with both devices on the same trusted network.

The API key belongs only in the backend `.env` file. Do not add it to Kotlin code, `gradle.properties`, GitHub source, or the APK.

## Current feature boundaries

- Implemented in this starter: Compose navigation/screens, voice-to-text through Android's speech-recognition activity, text-to-speech playback, a configurable backend URL, HTTP health check, and backend chat request flow.
- Tasks and chat history are currently held in app memory for the active session; there is no database/persistent history yet.
- Integrations & Tools is a catalogue UI, not proof that the listed third-party accounts are connected.
- AI Studio is a provider overview; image/video generation providers are not wired up.
- **Live Android screen sharing / MediaProjection is not implemented in this starter.** The Permission Center says so explicitly. Screen capture would need a separate, visible, user-started MediaProjection flow with Android's system consent prompt and a stop control.
- The backend returns a setup message until an OpenAI-compatible model endpoint and model name are configured.

## Network security note

`android:usesCleartextTraffic="true"` is included because the requested development setup uses local `http://` backend URLs. For a public or production deployment, use HTTPS and turn cleartext traffic off. Keep provider secrets on the server.
