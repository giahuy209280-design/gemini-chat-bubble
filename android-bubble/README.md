# Android Bubble (`android-bubble`)

True floating Gemini chat bubble for Android 8.0+ (API 26+) using `SYSTEM_ALERT_WINDOW`, a `specialUse` `ForegroundService`, and `WindowManager`.

## Features

- **Smooth Overlay Onboarding (`SetupScreen`):** Guided step-by-step instructions to grant `SYSTEM_ALERT_WINDOW`, notification permission (Android 13+), API key input/verification, and model selection (`gemini-2.5-flash` default).
- **Floating Bubble (`FloatingBubble`):** Drag freely around the screen, snaps smoothly to the left or right screen edge on release, and dims automatically to `0.6` opacity after 3 seconds of inactivity.
- **Drag-to-Dismiss (`DismissZone`):** Dragging shows a bottom gradient target (`✕`); dropping the bubble inside triggers haptic feedback, shrinks the bubble, and stops the service cleanly.
- **Mini Chat Card (`MiniChatWindow`):** Expandable floating card with input field, **Paste from Clipboard** button, compact scrollable Markdown answer (`MarkdownLite`), **Copy** button, and conversation clear.
- **Direct Gemini REST API (`GeminiClient`):** Calls `generativelanguage.googleapis.com` directly using `x-goog-api-key`, encrypted locally via Android Keystore (`AES-256-GCM`) + `SharedPreferences`.

## Architecture

- **In-app UI (Jetpack Compose + Material 3):** `MainActivity`, `ui/SetupScreen.kt`, `ui/theme/Theme.kt`.
- **Floating Overlay (Classic Views + XML):** `BubbleService`, `FloatingBubble`, `BubbleTouchHandler`, `DismissZone`, `MiniChatWindow`, `MarkdownLite`, `ScreenUtils`. Using classic Views via `WindowManager` avoids `ComposeView` lifecycle complexity inside a `Service`.
- **Data Layer:** `ApiKeyStore`, `SettingsStore`, `SystemPrompt`, `ChatTurn`, `GeminiClient`, `ErrorMessages`.

## Permissions Explained

| Permission | Purpose |
|---|---|
| `INTERNET` | Call `generativelanguage.googleapis.com` directly from device. |
| `SYSTEM_ALERT_WINDOW` | Draw the floating bubble, dismiss zone, and mini chat card over other apps. |
| `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE` | Keep the bubble service alive reliably on Android 14+ (API 34+). |
| `POST_NOTIFICATIONS` | Show the persistent foreground notification with quick *Open Chat* / *Stop* actions on Android 13+. |

## Build & Install

Requirements: **AGP 9.3.3**, **Gradle 9.6.0** (wrapper included), **JDK 17+** (or Android Studio's bundled JDK), **compileSdk 36**.

1. **Android Studio:** Open `android-bubble/` in Android Studio, let Gradle sync, and click **Run**.
2. **Command line (Gradle Wrapper):**
   ```bash
   cd android-bubble
   ./gradlew assembleDebug
   ```
   On Windows PowerShell:
   ```powershell
   cd android-bubble
   .\gradlew.bat assembleDebug
   ```
   The debug APK is generated at:
   `android-bubble/app/build/outputs/apk/debug/app-debug.apk`
3. **Install via ADB:**
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
   Or copy `app-debug.apk` to your Android phone and install it (enable *Install unknown apps*).

## Notes on OEMs & Clipboard

- **Xiaomi (MIUI/HyperOS), Oppo (ColorOS), Vivo:** Some OEMs block background pop-up windows even after `SYSTEM_ALERT_WINDOW` is granted. If the bubble disappears when switching apps, open *App Info › Other permissions* and enable **Display pop-up windows while running in the background** / **Autostart**.
- **Android 10+ Clipboard Restriction:** Android only allows an app to read the clipboard while one of its windows has input focus. That is why the **Paste** button lives inside the focused `MiniChatWindow` card.
