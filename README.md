# LIMA AI — Advanced JARVIS Android Assistant

LIMA AI is a native Kotlin & Jetpack Compose Android AI assistant inspired by JARVIS, featuring a full-body 3D particle female humanoid hologram, multilingual voice recognition & TTS (Bengali, Hindi, English), Gemini AI reasoning via Firebase AI Logic + App Check, and user-authorized Android Accessibility automation.

---

## Core Features

1. **JARVIS 3D Particle Hologram UI (`HomeHudScreen` & `LimaHologramCanvas`)**
   - Full-body female humanoid robot rendered with ~2,000+ 3D-projected glowing dots in neon cyan, purple, pink, and electric blue.
   - Live breathing animation, blinking animated eyes, lip-synced reactive mouth, chest arc-reactor pulse, rotating JARVIS orbital HUD rings, and interactive 3D drag orbit.
   - Live clock & date, battery level, charging state, network link, volume/flashlight telemetry, and voice waveform visualization.

2. **Multilingual Voice Core (`VoiceAndTtsManager`)**
   - Natural Speech-to-Text (`SpeechRecognizer`) & Text-to-Speech (`TextToSpeech`) supporting **Bengali (`bn-BD`)**, **Hindi (`hi-IN`)**, and **English (`en-US`)**.
   - Supports continuous conversation mode, foreground wake-word filtering (`"Lima"` / `"লিমা"` / `"लीमा"`), speech interruption, and clear live microphone status.

3. **Gemini AI Brain (`LimaAiRepository` & `AppCheckHelper`)**
   - Powered by **Firebase AI Logic** (`gemini-4-hydrogen` with `ThinkingLevel.LOW` and automatic failover to `gemini-3.5-flash-lite` with `ThinkingLevel.MINIMAL`).
   - Zero hardcoded API keys; secured via Firebase App Check (`DebugAppCheckProviderFactory` in debug builds and `RecaptchaAppCheckProviderFactory` in release builds).
   - Structured JSON command interpretation (`Schema.obj`) plus streaming multi-turn chat (`generateContentStream`).

4. **User-Authorized Phone Control (`LimaAccessibilityService`, `DeviceController`, `LimaNotificationListenerService`)**
   - Open YouTube, search YouTube, open Chrome, Settings, Camera, Gallery, or any installed app (`<queries>` intent discovery without broad `QUERY_ALL_PACKAGES`).
   - Adjust media volume, control media playback, and toggle camera flashlight where hardware supports it.
   - Accessibility automation (Home, Back, Recents, Scroll, Tap element, Enter text, Read screen text) with strict protections blocking lock screens, password fields, permission dialogs, and banking/payment screens.
   - Explicit confirmation dialog before sensitive actions and a persistent **EMERGENCY STOP** button in the top HUD bar.

5. **Private On-Device Storage (`LimaDatabase` & `SettingsDataStore`)**
   - Conversation history and AI Memory vault stored privately on-device via Room + DataStore with instant toggle and wipe controls.

---

## Installation & Setup

1. Open the project folder in **Android Studio (Ladybug / Meerkat or newer)** with JDK 17+.
2. Ensure `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` are present (automatically provisioned for Firebase AI Logic & App Check).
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
