# LIMA AI — Advanced JARVIS Android Assistant

LIMA AI is a native Kotlin & Jetpack Compose Android AI assistant inspired by JARVIS, featuring a full-body 3D particle female humanoid hologram, live animated HUD theme switching, multilingual voice recognition & TTS (Bengali, Hindi, English), direct Gemini API reasoning (without Firebase App Check), and user-authorized Android Accessibility automation.

---

## Core Features

1. **JARVIS 3D Particle Hologram UI (`HomeHudScreen` & `LimaHologramCanvas`)**
   - Full-body female humanoid robot rendered with ~2,000+ 3D-projected glowing dots.
   - Live breathing animation, blinking animated eyes, lip-synced reactive mouth, chest arc-reactor pulse, rotating JARVIS orbital HUD rings, and interactive 3D drag orbit.
   - Smooth spring-damped voice waveform animation, live clock & date, battery level, charging state, network link, and volume/flashlight telemetry.

2. **Smooth HUD Theme Engine (`Theme.kt` & `SettingsScreen`)**
   - 5 futuristic presets: **JARVIS Cyan**, **Cyber Rose**, **Quantum Emerald**, **Stark Mark**, and **Solaris Violet**.
   - Smooth animated color transitions (`animateColorAsState`) across every screen, card, navigation bar, waveform, and 3D hologram particle layer.
   - One-tap quick theme cycle button in the top HUD bar or full selector in **Settings > HUD Theme Matrix**.

3. **Multilingual Voice Core (`VoiceAndTtsManager`)**
   - Natural Speech-to-Text (`SpeechRecognizer`) & Text-to-Speech (`TextToSpeech`) supporting **Bengali (`bn-BD`)**, **Hindi (`hi-IN`)**, and **English (`en-US`)**.
   - Supports continuous conversation mode, foreground wake-word filtering (`"Lima"` / `"লিমা"` / `"लीमा"`), speech interruption, and clear live microphone status.

4. **Direct Gemini AI Brain (`LimaAiRepository`)**
   - Connects directly to the Gemini Developer API (`generativelanguage.googleapis.com`) using `OkHttp` (zero Firebase App Check dependency).
   - Uses `gemini-2.5-flash` with automatic failover to `gemini-2.5-flash-lite` for structured JSON command planning and SSE streaming multi-turn chat.
   - Reads `GEMINI_API_KEY` from AI Studio **Secrets** (`BuildConfig.GEMINI_API_KEY`) or an optional user-provided key in **Settings > Gemini AI Engine**.

5. **User-Authorized Phone Control (`LimaAccessibilityService`, `DeviceController`, `LimaNotificationListenerService`)**
   - Open YouTube, search YouTube, open Chrome, Settings, Camera, Gallery, or any installed app (`<queries>` intent discovery without broad `QUERY_ALL_PACKAGES`).
   - Adjust media volume, control media playback, and toggle camera flashlight where hardware supports it.
   - Accessibility automation (Home, Back, Recents, Scroll, Tap element, Enter text, Read screen text) with strict protections blocking lock screens, password fields, permission dialogs, and banking/payment screens.
   - Explicit confirmation dialog before sensitive actions and a persistent **EMERGENCY STOP** button in the top HUD bar.

6. **Private On-Device Storage (`LimaDatabase` & `SettingsDataStore`)**
   - Conversation history, AI Memory vault, and active theme/API preferences stored privately on-device via Room + DataStore with instant toggle and wipe controls.

---

## Installation & Setup

1. Open the project folder in **Android Studio (Ladybug / Meerkat or newer)** with JDK 17+.
2. Set `GEMINI_API_KEY` in the **Secrets panel in AI Studio** (or enter your Gemini API key inside **Settings > Gemini AI Engine** in the app). Never hardcode keys in source code or use `local.properties`.
3. Sync Gradle and install onto an Android 8.0+ (API 26+) device or emulator.
4. On first launch:
   - Grant **Microphone** permission only when activating Voice Assistant.
   - Optionally enable **LIMA AI Device Automation** in **Settings > Accessibility** to unlock screen navigation, scrolling, tapping, typing, and screen reading.
   - Optionally enable **LIMA AI Notification Bridge** in **Settings > Notification Access** to summarize active notifications.

---

## Building APKs

### Debug APK
Run from Android Studio (**Build > Build Bundle(s) / APK(s) > Build APK(s)**) or via CLI:

```bash
gradle :app:assembleDebug
```

Output path:
`app/build/outputs/apk/debug/app-debug.apk`

### Release APK
Configure signing credentials (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) in your environment for the `release` signing config in `app/build.gradle.kts`, then run:

```bash
gradle :app:assembleRelease
```

Output path:
`app/build/outputs/apk/release/app-release.apk`
