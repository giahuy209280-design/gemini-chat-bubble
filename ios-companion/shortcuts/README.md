# Apple Shortcuts Recipes (English)

[Tiếng Việt](README.vi.md)

> [!NOTE]
> Apple requires `.shortcut` files to be cryptographically signed on iOS/macOS, so we provide exact action-by-action recipes below instead of raw `.shortcut` binaries.
>
> `// TODO: Publish verified iCloud Shortcut share links here once tested on iOS.`

Replace `https://<username>.github.io/gemini-chat-bubble/` with your deployed GitHub Pages PWA URL.

---

## 1. "Ask Gemini Bubble" (Instant Launcher)

Launches the compact PWA from anywhere on your iPhone.

1. Open the **Shortcuts** app → tap **+** → name it `Ask Gemini Bubble`.
2. Add action: **Open URLs** (`Safari`).
3. Set URL to: `https://<username>.github.io/gemini-chat-bubble/`

### Bind to a Quick Trigger
- **AssistiveTouch (closest to a floating bubble):** *Settings › Accessibility › Touch › AssistiveTouch › Single-Tap (or Double-Tap)* → select **Ask Gemini Bubble**.
- **Back Tap:** *Settings › Accessibility › Touch › Back Tap › Double Tap (or Triple Tap)* → select **Ask Gemini Bubble**.
- **Action Button (iPhone 15 Pro+ / 16+):** *Settings › Action Button › Shortcut* → select **Ask Gemini Bubble**.

---

## 2. "Send Clipboard to Gemini"

Copy any text in Zalo, Messenger, Safari, or Mail, then double-tap the back of your phone to ask Gemini immediately.

1. Create a new Shortcut named `Send Clipboard to Gemini`.
2. Add **Get Clipboard**.
3. Add **URL Encode** (input: `Clipboard`).
4. Add **Text**:
   `https://<username>.github.io/gemini-chat-bubble/?q=[URL Encoded Text]`
5. Add **Open URLs** (input: `Text`).

---

## 3. Share Sheet Summarize (`action=summarize`)

Highlight text or share a snippet from any app directly into Gemini Bubble.

1. Create a new Shortcut named `Summarize with Gemini`.
2. Tap the **i** icon at the bottom → enable **Show in Share Sheet**.
3. At the top, set **Receive** to **Text** (and **Rich Text**) from Share Sheet.
4. Add **URL Encode** (input: `Shortcut Input`).
5. Add **Text**:
   `https://<username>.github.io/gemini-chat-bubble/?action=summarize&q=[URL Encoded Text]`
   *(Supported `action` values: `translate`, `summarize`, `explain`.)*
6. Add **Open URLs** (input: `Text`).

---

## 4. Optional: Direct API Shortcut (No Browser Needed)

Calls Gemini directly inside iOS and shows a native pop-up alert.

1. Add **Ask for Input** (Text) — or **Get Clipboard**.
2. Add **Get Contents of URL**:
   - **URL:** `https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent`
   - **Method:** `POST`
   - **Headers:**
     - `Content-Type`: `application/json`
     - `x-goog-api-key`: `YOUR_API_KEY`
   - **Request Body (JSON):** build `contents` → array of object `{ parts: [ { text: Provided Input } ] }`.
3. Parse `candidates[1].content.parts[1].text` with **Get Dictionary Value** and show via **Show Result**.

> [!CAUTION]
> **Security Warning:** This optional recipe stores your Gemini API key directly inside the Shortcut. **NEVER** share or export an iCloud link of a Shortcut that contains your API key!
