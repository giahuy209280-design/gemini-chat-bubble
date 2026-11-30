# Architecture Overview

`gemini-chat-bubble` keeps all user credentials on-device and talks directly to the Gemini REST API (`generativelanguage.googleapis.com`) without any intermediary server.

```mermaid
flowchart TD
    SP["shared-prompts/ (system-prompt + prompts.json)"]

    subgraph Android["Android (android-bubble)"]
        AUI["MainActivity + SetupScreen (Jetpack Compose)"]
        AKS["ApiKeyStore (Android Keystore AES-256-GCM)"]
        BS["BubbleService (ForegroundService specialUse)"]
        FB["FloatingBubble + DismissZone (Drag / Snap / Idle Fade / X)"]
        MC["MiniChatWindow + MarkdownLite (WindowManager XML Overlay)"]
        AGC["GeminiClient (OkHttp)"]

        AUI --> AKS
        AUI -->|"Start / Stop"| BS
        BS --> FB
        FB -->|"Tap"| MC
        MC --> AGC
        AKS --> AGC
    end

    subgraph iOS["iOS (ios-companion)"]
        SC["Apple Shortcuts (AssistiveTouch / Back Tap / Action Button / Share Sheet)"]
        PWA["Soft UI Bubble PWA (HTML / CSS / JS + Service Worker)"]
        LS["Browser localStorage (GEMINI_API_KEY + GEMINI_MODEL)"]

        SC -->|"Open URL (?q=...&action=...)"| PWA
        LS --> PWA
    end

    API["Google Gemini REST API (/v1beta/models/{model}:generateContent)"]

    SP -.->|"Synced copy"| MC
    SP -.->|"CI copy + Embedded fallback"| PWA
    AGC -->|"HTTPS + x-goog-api-key"| API
    PWA -->|"fetch + x-goog-api-key"| API
```

## Key Design Decisions

1. **Android Overlay Uses Classic Views / XML, Settings Use Compose:**
   `BubbleService` is a `Service` rather than an `Activity`. Hosting Jetpack Compose inside a `WindowManager` overlay requires custom `LifecycleOwner`, `ViewModelStoreOwner`, and `SavedStateRegistryOwner` wiring and careful `Recomposer` cleanup. Using classic Android Views + XML (`overlay_bubble.xml`, `overlay_dismiss_zone.xml`, `overlay_mini_chat.xml`) inside the service keeps the overlay lightweight and reliable, while `MainActivity` uses modern Jetpack Compose + Material 3.
2. **iOS Uses Shortcuts + Soft UI PWA Instead of Overlay:**
   iOS blocks third-party overlays across apps. Combining Apple Shortcuts (AssistiveTouch, Back Tap, Action Button, Share Sheet) with a compact standalone Soft UI PWA gives instant one-tap access without needing a Mac, Xcode, or paid Apple Developer account.
3. **Direct Client-to-Gemini Calls:**
   Both platforms call `generativelanguage.googleapis.com` directly using the `x-goog-api-key` header and `system_instruction` payload field.
