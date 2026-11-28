# A_N — Private Local AI Assistant

A_N is a **local-first** AI assistant. Nothing you type is sent to a cloud
service: chat, screen reading, OCR and voice run on your own device.

Three build targets, exactly three artifacts:

| Platform | Artifact | Runtime |
|----------|----------|---------|
| Android  | `.apk`   | Android 7.0+ (API 24+) |
| Windows  | `.exe`   | Windows 10/11 (bundled JRE 17) |
| Linux    | `.deb`   | Debian/Ubuntu x86_64 (bundled JRE 17) |

No macOS build. No paid APIs. No accounts. No hard-coded single "demo" model.

---

## Android app

The app name is **Linux Assistant**; the internal identifier is `A_N`.

### What works out of the box

| Capability | How it really works | Needs |
|---|---|---|
| **Chat** | On-device LLM through **MediaPipe LLM Inference** (`com.google.mediapipe:tasks-genai:0.10.24`), streaming token by token, multi-turn, on CPU. UI never blocks; **Stop** cancels generation; the model is unloaded under memory pressure. | One-time model download |
| **Vision / OCR** | **ML Kit text recognition** (`com.google.mlkit:text-recognition:16.0.0`), fully offline; pick any image from your phone. | Nothing (bundled) |
| **Read screen** | A real `AccessibilityService` reads the text of the current window. | Enable device control once |
| **Screenshot** | `AccessibilityService.takeScreenshot` (Android 11+); saved as a PNG; graceful message when unsupported. | Enable device control once |
| **Tap / swipe / type** | Real gesture dispatch (`dispatchGesture`, `ACTION_SET_TEXT`) through the accessibility service. | Enable device control once |
| **Voice in** | Android system `SpeechRecognizer`; partial results; honest errors. | `RECORD_AUDIO` + a voice input service |
| **Voice out** | Android `TextToSpeech`; toggle in **More**; Markdown stripped before speaking. | A system TTS voice |

Nothing is simulated: if a component is missing or a permission is off, the app
says exactly what is missing instead of pretending to succeed.

### The chat model

A single model is downloaded once into app-private storage and then everything
is offline:

- **Qwen2.5 0.5B Instruct**, int8, LiteRT/MediaPipe `.task` format
- **546,660,344 bytes** (~520 MB), **Apache-2.0**
- Source: `https://huggingface.co/litert-community/Qwen2.5-0.5B-Instruct`
- No login or token required

**Install it from inside the app**: Home → *Set up the AI model*, or the **AI**
tab. The installer shows real progress, speed, **cancel**, **resume** (HTTP
Range), verifies the size, stores it under
`files/models/qwen2.5-0.5b-instruct-q8.task`, and can **delete** it to reclaim
space. About **900 MB free RAM** is required to load it. Wi-Fi is recommended;
a dropped connection resumes where it stopped.

### The other components (and what to install)

See the **AI** tab in the app; it always shows live state, not a guess:

| Component | Kind | Action needed |
|---|---|---|
| Qwen2.5 0.5B chat model | download | Tap **Install** (~520 MB) |
| Text recognition (OCR) | bundled | nothing |
| Speech input | system | grant microphone; install an offline language pack in Android settings |
| Speech output | system | install a voice in Android *Text-to-speech* settings |

### Device control

Android only allows screen reading and taps in other apps through an
accessibility service. **Tools → Enable device control** opens Android's
accessibility settings; enable **A_N device control**. Nothing happens in other
apps until you ask A_N to act. You can turn it off at any time.

### Mobile UI

Bottom navigation: **Home · Chat · AI · Tools · More**, plus a **Vision**
screen. On wide windows a side rail replaces the bottom bar. Nothing is a
squeezed desktop layout. Real system data is shown (memory, storage, battery,
model storage); no fake metrics. No chain-of-thought is exposed.

### Adaptive display & smoothness

All three targets render smoothly on any device. No hard-coded 60Hz.

**Android:** `AdaptiveDisplay` requests the highest refresh mode the panel
supports (60/90/120Hz…) via `WindowManager.LayoutParams.preferredRefreshRate`,
re-applied on resume and on configuration change (rotation, split-screen,
folding). Compose layout adapts to width; re-composition is reduced by only
emitting changed state.

**Windows + Linux:** shared Kotlin/JVM `AdaptiveDisplay` — responsive sizing
from real screen bounds + work area, HiDPI density scaling, double-buffered
painting, renders in sync with the panel's reported refresh rate. On desktop
OSes the OS owns the monitor's refresh; the app reads it and paints smoothly
and never claims to change the mode.

### Privacy

No analytics, no accounts, no API keys, no cloud inference. The only network use
is the one-time model download and any *web search* tool you explicitly invoke.

---

## Desktop (Windows `.exe`, Linux `.deb`)

Same mobile-style single-column UI (Home / Chat / AI / More) as Android, built
with Kotlin + Swing + `jpackage`.

Desktop has no bundled LLM runtime. Instead it detects a **local model server on
127.0.0.1**:

1. **Ollama** on `127.0.0.1:11434`, or
2. **LM Studio** (or any OpenAI-compatible server) on `127.0.0.1:1234`

One-time setup (nothing is uploaded anywhere):

```bash
# Ollama (https://ollama.com/download), then:
ollama pull qwen2.5:0.5b     # or any model you prefer
ollama serve                 # usually starts automatically
```

then tap **Recheck** in the **AI** tab. Streaming chat, stop, and conversation
history work against the local server. If no server answers, the app says so and
shows the one-line install command instead of inventing an answer.

**Android-only** capabilities (accessibility, screen control, app automation,
OCR of your screen, voice) are **not** present on desktop and are never faked.

---

## Building

Requires **JDK 17**, **Android SDK 33** (for the APK), Git. The Gradle wrapper
(Gradle 7.6.3) is included. Kotlin 1.8.22, AGP 7.4.2, Compose 1.4.0 +
Compose compiler 1.4.8, Material3 1.1.0.

```bash
# Android APK (single Ubuntu job in CI to save time)
./gradlew :app:assembleDebug

# Desktop (.deb on Linux, .exe on Windows)
./gradlew :desktop:packageDeb        # Linux
.\gradlew.bat :desktop:packageExe    # Windows

# Desktop run for development
./gradlew :desktop:run
```

GitHub Actions (`.github/workflows/build.yml`) builds the Android APK **once on
Ubuntu**, the Linux `.deb`, and the Windows `.exe`, and uploads exactly three
artifacts: `A_N-android-apk`, `A_N-linux-deb`, `A_N-windows-exe`.

### Repository layout

```
A_N/
├── app/                  Android application (Kotlin + Jetpack Compose)
│   └── src/main/java/ai/antigem/A_N/
│       ├── deps/         ModelCatalog + DependencyManager (real installer)
│       ├── llm/          LocalLlmEngine (MediaPipe on-device LLM)
│       ├── vision/       OcrEngine (ML Kit offline OCR)
│       ├── voice/        AndroidVoice (system STT + TTS)
│       ├── service/      ANAccessibilityService (device control)
│       ├── tool/         Tool registry + standard tools
│       ├── ui/screens/   ANApp + Home/Chat/Models/Tools/Vision/Settings
│       └── ui/viewmodel/ MainViewModel
├── desktop/              Desktop app (Kotlin + Swing, JVM 17)
├── .github/workflows/    CI producing .apk, .deb, .exe
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew / gradlew.bat
```

## Verify

```bash
adb install -r A_N-android.apk
# open the app -> AI tab -> Install AI model -> ask a question
```
