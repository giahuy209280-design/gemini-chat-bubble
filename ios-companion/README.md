# iOS Companion (`ios-companion`)

## Why iOS Works Differently from Android

Unlike Android (`SYSTEM_ALERT_WINDOW`), iOS strictly isolates third-party apps inside a sandbox and blocks drawing floating windows (`UIWindow`) over other apps.

To deliver a fast, one-tap "chat bubble" experience on iPhone without needing a Mac, Xcode, or sideloading, `ios-companion` combines two built-in iOS capabilities:

1. **Quick Bubble PWA ([`pwa/`](pwa/))**: A Soft UI / Neumorphism Progressive Web App optimized for portrait iPhone X and newer (`100dvh`, `visualViewport` keyboard tracking, `env(safe-area-inset-*)`).
2. **Apple Shortcuts Recipes ([`shortcuts/`](shortcuts/))**: Step-by-step trigger recipes for **Back Tap**, **Action Button**, **AssistiveTouch** (iOS's native floating dot!), **Clipboard**, and **Share Sheet**.

## PWA Features

- **Neumorphic Portrait UI**: Light & dark themes (`prefers-color-scheme`), subtle animated ambient background blobs (`prefers-reduced-motion` respected), and touch-friendly controls.
- **Settings Bottom-Sheet**: Configure your own `GEMINI_API_KEY`, pick from `gemini-2.5-flash` (default), `gemini-2.5-flash-lite`, `gemini-2.5-pro`, `gemini-flash-latest`, or enter a custom model, switch UI/prompt language (`vi` / `en`), and verify your key inline.
- **3 Quick Actions**: **Dịch nhanh** (`translate`), **Tóm tắt** (`summarize`), and **Giải thích ngắn** (`explain`) automatically read from the input box or clipboard (`navigator.clipboard.readText()`).
- **Bubble-Optimized Replies**: Applies `/shared-prompts` system prompt, renders safe Markdown, and includes **Copy** + **Mở rộng chi tiết** (*Expand details*) buttons on each answer.
- **Custom Modals**: Replaces native browser `alert()` / `confirm()` with accessible neumorphic dialogs.

## `localStorage` Keys

- `GEMINI_API_KEY` — Your Gemini API key (sent only in the `x-goog-api-key` header to `https://generativelanguage.googleapis.com`).
- `GEMINI_MODEL` — Selected model name (default `gemini-2.5-flash`).
- `GEMINI_BUBBLE_LANG` — Interface & system prompt language (`vi` or `en`).

## Local Testing

Run a local HTTP server inside `ios-companion/pwa/`:

```bash
python -m http.server 8080
# or
npx serve -l 8080
```

Then open `http://localhost:8080` in your browser.

> [!NOTE]
> Clipboard reading (`navigator.clipboard.readText()`) and Service Workers require **HTTPS** or `localhost`. To test directly on an iPhone, deploy to **GitHub Pages** over HTTPS.

## Deploying to GitHub Pages

1. Push this repository to GitHub (default branch `main`).
2. Open your repository **Settings › Pages**.
3. Under **Build and deployment › Source**, choose **GitHub Actions**.
4. The workflow [`.github/workflows/deploy-pwa.yml`](../.github/workflows/deploy-pwa.yml) copies `shared-prompts/prompts.json` into the PWA bundle and publishes `ios-companion/pwa/` automatically.
5. On your iPhone, open the GitHub Pages URL in **Safari**, tap **Share › Add to Home Screen**, and enter your API key in **⚙ Settings**.

## Security Model

- Your Gemini API key is saved **only in `localStorage`** on your iPhone.
- Requests go directly from your device to `https://generativelanguage.googleapis.com`.
- Never share a Shortcut that contains an embedded API key.
