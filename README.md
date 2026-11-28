# A_N — Local AI Engine for Android

A_N is an advanced autonomous, modular, local-first AI engine for Android.
It runs entirely on-device without requiring paid APIs.

## Features

- **Main Brain**: Local LLM with reasoning, planning, and tool calling
- **Model Manager**: Autonomous hardware detection, model download, and optimization
- **Tool Registry**: Universal dynamic tool system with 15+ built-in tools
- **Needle**: Action/tool specialist for structured execution
- **Vision/OCR**: Screen understanding and text recognition
- **Voice Engine**: STT and TTS with local models
- **Memory Engine**: Short-term, working, long-term, episodic, and skill memory
- **Skill Engine**: Autonomous skill discovery, installation, and sandbox testing
- **Web Discovery**: Search for skills, models, and tools from trusted sources
- **Security Broker**: Checksum verification, permission analysis, audit logs
- **Automation Engine**: Task execution with retry, rollback, and emergency stop
- **Acceleration Manager**: CPU/GPU/NPU detection and backend benchmarking

## Building the Android APK (Linux & Windows)

A_N is an **Android application**, so the runnable artifact is an `.apk`.
Linux and Windows are supported as build machines (see below); they produce the
same Android APK. Native `.deb` / `.exe` desktop builds are not produced by this
Android project.

### Prerequisites

- **Android Studio** Hedgehog (2023.1.1) or later
- **JDK 17** or later
- **Android SDK** 33 (API level 33)
- **Kotlin** 1.8.20 (included via Gradle)
- **Android Gradle Plugin** 7.4.2

### Windows

1. Install [Android Studio](https://developer.android.com/studio)
2. Clone this repository:
   ```cmd
   git clone <repo-url> A_N
   cd A_N
   ```
3. Open the project in Android Studio
4. Sync Gradle (File → Sync Project with Gradle Files)
5. Run on device/emulator: Run → Run 'app'

### Linux

1. Install Android Studio or Android SDK command-line tools
2. Clone this repository:
   ```bash
   git clone <repo-url> A_N
   cd A_N
   ```
3. Build from command line:
   ```bash
   ./gradlew assembleDebug
   ```
4. Install on device:
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### Gradle Wrapper

This project includes the Gradle Wrapper, so you don't need to install Gradle separately.
The wrapper will automatically download Gradle 7.6.3 on first build.

### Building from Command Line

```bash
# Debug build
./gradlew assembleDebug

# Release build (requires keystore configuration)
./gradlew assembleRelease

# Run tests
./gradlew test

# Clean build
./gradlew clean
```

### Project Structure

```
A_N/
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/ai/antigem/A_N/
│   │   │   │   ├── brain/          # Brain + Acceleration
│   │   │   │   ├── model/          # Model Registry + Manager
│   │   │   │   ├── tool/           # Tool Registry + Standard Tools
│   │   │   │   ├── needle/         # Needle Action Engine
│   │   │   │   ├── vision/         # Vision/OCR Manager
│   │   │   │   ├── voice/          # Voice/STT/TTS Manager
│   │   │   │   ├── memory/         # Memory Engine
│   │   │   │   ├── skill/          # Skill Manager
│   │   │   │   ├── security/       # Security Broker
│   │   │   │   ├── automation/     # Automation Engine
│   │   │   │   ├── provider/       # AI Provider Abstraction
│   │   │   │   ├── web/            # Web Discovery
│   │   │   │   └── ui/             # Compose UI
│   │   │   ├── res/                # Resources
│   │   │   └── AndroidManifest.xml
│   │   └── test/                   # Unit Tests
│   ├── build.gradle.kts
│   └── proguard-rules.pro
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── gradlew / gradlew.bat
```

### Architecture

```
A_N
├── Main Brain (reasoning, planning, routing)
├── Model Manager (hardware detection, download, benchmarking)
├── Tool Registry (dynamic tool discovery and execution)
├── Needle (action/tool specialist)
├── Vision/OCR Engine (screen understanding)
├── Voice Engine (STT/TTS)
├── Memory Engine (short/working/long-term/episodic/skill)
├── Skill Engine (autonomous skill discovery and installation)
├── Web Research Engine (skill/model/tool discovery)
├── Automation Engine (task execution with recovery)
├── Security/Permission Broker (checksums, permissions, audit)
├── Acceleration Manager (CPU/GPU/NPU detection)
├── Provider Abstraction (local + optional cloud)
└── UI (Jetpack Compose, AMOLED theme)
```

### License

This project is provided as-is for educational and development purposes.

### Notes

- Core functionality works **without paid APIs** — all models run locally
- UI design based on uploaded reference image (AMOLED black, glass panels, neon effects)
- The app requires Android 7.0 (API 24) or later
- GPU acceleration is used when beneficial; CPU is default for specialists
- Low-memory protection keeps the app usable on constrained devices