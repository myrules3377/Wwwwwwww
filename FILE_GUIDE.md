# File-by-file summary

- `settings.gradle.kts` — names the Gradle project, configures plugin/dependency repositories, and includes `:app`.
- `build.gradle.kts` — declares Android, Kotlin Android, and Kotlin Compose plugin versions.
- `gradle.properties` — JVM memory and Android/Kotlin build flags.
- `gradlew` — POSIX wrapper entry script.
- `gradlew.bat` — Windows wrapper entry script.
- `gradle/wrapper/gradle-wrapper.properties` — pins Gradle 8.9 and its SHA-256.
- `gradle/wrapper/gradle-wrapper.jar` — bootstrap JAR used by both wrapper entry scripts.
- `gradle/wrapper/GradleWrapperMain.java` — auditable Java source for the included bootstrap entry point; CI replaces the bootstrap with the official Gradle-generated wrapper before building.
- `app/build.gradle.kts` — Android app ID, namespace, SDK, Java/Kotlin, Compose settings, and dependencies.
- `app/src/main/AndroidManifest.xml` — permissions and launcher activity.
- `app/src/main/java/com/smartaihub/app/MainActivity.kt` — Compose UI, navigation, voice input, TTS, tasks, tools, permissions, history, and settings.
- `app/src/main/java/com/smartaihub/app/HubApi.kt` — OkHttp backend calls, URL persistence, health check, chat payload, and errors.
- `.github/workflows/nova-apk.yml` — CI workflow that builds and uploads the debug APK.
- `backend/server.js` — optional Express backend implementing health and chat endpoints.
- `backend/package.json` — backend Node dependencies and scripts.
- `backend/.env.example` — example server-side model configuration, without a real secret.
