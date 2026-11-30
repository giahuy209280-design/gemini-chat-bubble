# Roadmap

Phased development plan for `gemini-chat-bubble`.

## Phase 0: Monorepo Skeleton
- [x] Create monorepo directory layout (`android-bubble`, `ios-companion`, `shared-prompts`, `docs`).
- [x] Add bilingual `README.md`, `LICENSE`, `.gitignore`, `CONTRIBUTING.md`, `SECURITY.md`.
- [x] Author bubble-optimized system prompts and `prompts.json`.
- [x] Scaffold Android project (`SYSTEM_ALERT_WINDOW`, `BubbleService`, `WindowManager` overlay views, Compose settings).
- [x] Scaffold iOS Companion PWA & Apple Shortcuts recipes.
- [x] Add GitHub Actions workflows (GitHub Pages deploy & Android CI skeleton).

## Phase 1: Shared Prompts + Working PWA Chat
- [ ] Add build/sync script to sync `shared-prompts/prompts.json` into Android & PWA automatically (GitHub Pages deploy workflow already copies `shared-prompts.json` for PWA).
- [x] Complete Markdown rendering (bold, lists, short code blocks) in PWA chat bubbles.
- [ ] Add conversation history persistence (optional toggle in `localStorage`) and "Clear Chat" flow.
- [x] Add quick-action pill bar in PWA UI (`translate`, `summarize`, `explain` with clipboard fallback).
- [x] Generate PNG icons (`180x180`, `192x192`, `512x512`, `maskable-512`) for iOS `apple-touch-icon` and PWA manifest.

## Phase 2: iOS Shortcuts Recipes & Distribution
- [ ] Test & verify Shortcuts on iOS 17/18+ (Back Tap, Action Button, AssistiveTouch, Share Sheet).
- [ ] Create and publish verified iCloud Shortcut share links in `ios-companion/shortcuts/`.
- [ ] Document screenshots / GIF walkthroughs for Vietnamese & English setup guides.

## Phase 3: Android Floating Bubble & Gemini Client
- [x] Generate and commit Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`).
- [x] Implement full `ApiKeyStore` using Android Keystore AES/GCM encryption + `SharedPreferences`.
- [x] Implement full `GeminiClient` request/response parsing, error handling, and model selector.
- [x] Polish `BubbleTouchHandler` / `FloatingBubble` / `DismissZone` (snap-to-edge animation, 3s idle fade to 0.6, drag-to-✕ dismiss target, orientation change handling).
- [x] Wire `MiniChatWindow` send/receive flow, clipboard paste, copy answer, Markdown rendering, and keyboard focus management.

## Phase 4: Power Features & Release Automation
- [ ] **Streaming responses** (`streamGenerateContent` SSE) on both Android and PWA.
- [ ] **Android `PROCESS_TEXT` integration**: highlight text in any app → tap *"Ask Gemini"*.
- [ ] **Android Screen Context (`MediaProjection`)**: capture current screen or crop region → send to Gemini multimodal API.
- [ ] **Voice input / Gemini Live** quick toggle inside the bubble.
- [ ] **GitHub Actions CI**: automated debug/release APK builds attached to GitHub Releases.
