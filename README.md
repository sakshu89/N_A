# A_N — Local AI Engine

A_N is a local-first AI engine with three build targets:

| Platform | Artifact | Runtime |
|----------|----------|---------|
| Android  | `.apk`   | Android 7.0+ (API 24+) |
| Windows  | `.exe`   | Windows 10/11 (bundled JRE 17) |
| Linux    | `.deb`   | Debian/Ubuntu x86_64 (bundled JRE 17) |

The Android app contains the full engine architecture (Brain, model manager,
tools, memory, skills, security, automation, vision, voice, Compose UI).
The Windows and Linux builds are native desktop shells packaged with
`jpackage`; they provide the desktop UI and local command engine. Android-only
capabilities (screen control, app automation, accessibility, MediaProjection)
run only in the APK.

## Download

Builds are produced automatically by GitHub Actions:

- **Releases:** https://github.com/sakshu89/N_A/releases
- **Actions artifacts:** https://github.com/sakshu89/N_A/actions

Install:

```bash
# Android
adb install A_N-android.apk

# Linux (Debian/Ubuntu)
sudo dpkg -i A_N-linux-1.0.0.deb

# Windows
# Run A_N-1.0.0.exe and follow the installer
```

## Repository layout

```
A_N/
├── app/                  Android application (Kotlin + Jetpack Compose)
├── desktop/              Desktop application (Kotlin + Swing, JVM 17)
├── .github/workflows/    CI that builds .apk, .deb and .exe
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew / gradlew.bat
```

## Requirements

- **JDK 17** (CI uses Temurin 17)
- **Android SDK** 33 (for the APK)
- **Gradle Wrapper** included (Gradle 7.6.3, no separate install)
- **Kotlin** 1.8.22
- **Android Gradle Plugin** 7.4.2

Linux packaging also needs `fakeroot`; Windows packaging needs the WiX Toolset
(both are installed automatically in CI).

## Build

### Android APK

```bash
./gradlew :app:assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

### Linux .deb

```bash
./gradlew :desktop:jar
mkdir -p dist
jpackage --type deb --name a-n --app-version 1.0.0 \
  --vendor "A_N" --description "A_N Local AI Engine" \
  --input desktop/build/libs --main-jar desktop.jar \
  --main-class ai.antigem.an.desktop.MainKt \
  --dest dist --linux-shortcut
```

### Windows .exe

```bat
gradlew.bat :desktop:jar
jpackage --type exe --name A_N --app-version 1.0.0 ^
  --vendor "A_N" --description "A_N Local AI Engine" ^
  --input desktop\build\libs --main-jar desktop.jar ^
  --main-class ai.antigem.an.desktop.MainKt ^
  --dest dist --win-shortcut --win-menu
```

## Android engine architecture

```
A_N
├── Main Brain (reasoning, planning, routing)
├── Model Manager (hardware detection, registry, loading)
├── Tool Registry (dynamic tool discovery and execution)
├── Needle (action/tool specialist)
├── Vision/OCR Engine (screen understanding)
├── Voice Engine (STT/TTS interfaces)
├── Memory Engine (short/working/long-term/episodic/skill)
├── Skill Engine (discovery, checksums, sandbox testing)
├── Web Research Engine (skill/model/tool discovery)
├── Automation Engine (retry, rollback, emergency stop)
├── Security/Permission Broker (checksums, permissions, audit)
├── Acceleration Manager (CPU/GPU/NPU detection)
├── Provider Abstraction (local + optional cloud)
└── UI (Jetpack Compose, AMOLED theme)
```

## Desktop shell

The desktop module is intentionally small and dependency-free:

- Dark AMOLED-style Swing UI
- Local command engine: `help`, `system`, `models`, `tools`, `version`, `echo`
- Real runtime details (OS, architecture, cores, memory)
- No cloud calls and no bundled model files

Free-form inference needs a model runtime that is not bundled in this desktop
build; the shell reports that honestly instead of pretending to run a model.

## Notes

- Core Android functionality works without paid APIs.
- No API keys are hard-coded.
- Low-memory protection is implemented in the Android UI layer.
- The Android UI follows the supplied AMOLED/neon reference design.
