<div align="center">

<img src="ios-companion/pwa/icons/icon.svg" width="88" height="88" alt="Gemini Chat Bubble Logo" />

# Gemini Chat Bubble

**Turn Google Gemini into an instant floating chat bubble on Android & a one-tap Soft UI companion on iPhone.**  
*Biến Google Gemini thành bong bóng chat nổi trên mọi ứng dụng Android & trợ lý chạm nhanh siêu gọn trên iPhone.*

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)](android-bubble/)
[![Android](https://img.shields.io/badge/Android-API%2026%2B%20Overlay-3DDC84?logo=android&logoColor=white)](android-bubble/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2B%20XML-4285F4?logo=jetpackcompose&logoColor=white)](android-bubble/)
[![iOS Companion](https://img.shields.io/badge/iOS-PWA%20%2B%20Shortcuts-000000?logo=apple&logoColor=white)](ios-companion/)
[![Gemini API](https://img.shields.io/badge/Google%20Gemini-2.5%20Flash-8E75B2?logo=googlegemini&logoColor=white)](https://aistudio.google.com/apikey)
[![BYOK](https://img.shields.io/badge/Privacy-BYOK%20%7C%20Zero%20Backend-16A34A)](#)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

[**🇻🇳 Tiếng Việt**](#-tiếng-việt) · [**🇬🇧 English**](#-english) · [**📸 Demo**](#-demo--screenshots) · [**🏗 How It Works**](#-how-it-works--sơ-đồ-hoạt-động)

</div>

---

## 📸 Demo & Screenshots

> **Placeholder — Chèn ảnh / GIF demo của bạn tại [`docs/assets/`](docs/assets/README.md):**  
> Copy ảnh chụp màn hình hoặc GIF quay màn hình vào thư mục `docs/assets/` theo đúng tên file bên dưới rồi xóa dấu comment `<!-- ... -->` để hiển thị trực tiếp trên GitHub.

| 🤖 Android Floating Bubble (GIF) | 🤖 Android Mini Chat Card | 🍎 iPhone Soft UI PWA (GIF) | 🍎 iPhone Settings & Shortcuts |
| :---: | :---: | :---: | :---: |
| *Kéo thả, hít cạnh, mờ 0.6s, thả vào `✕`* | *Dán Clipboard, trả lời gọn, Copy* | *Giao diện Neumorphism + 3 nút nhanh* | *Nhập key `localStorage` & chọn model* |
| `docs/assets/android-bubble-demo.gif` | `docs/assets/android-minichat.png` | `docs/assets/ios-pwa-demo.gif` | `docs/assets/ios-settings.png` |

<!--
Uncomment this table after placing your media files inside docs/assets/:

| Android Floating Bubble | Android Mini Chat | iPhone Soft UI PWA | iPhone Settings |
| :---: | :---: | :---: | :---: |
| <img src="docs/assets/android-bubble-demo.gif" width="210" alt="Android Bubble Demo" /> | <img src="docs/assets/android-minichat.png" width="210" alt="Android Mini Chat" /> | <img src="docs/assets/ios-pwa-demo.gif" width="210" alt="iOS PWA Demo" /> | <img src="docs/assets/ios-settings.png" width="210" alt="iOS Settings" /> |
-->

---

## 🏗 How It Works / Sơ đồ hoạt động

All requests go **directly from your phone to Google's Gemini REST API** (`generativelanguage.googleapis.com`) using your own API key — **zero intermediary backend, zero telemetry**.

```mermaid
flowchart TD
    SP["shared-prompts/ (Bubble System Prompt + Quick Actions)"]

    subgraph Android["🤖 Android (android-bubble)"]
        AUI["MainActivity (Jetpack Compose Onboarding)"]
        AKS["ApiKeyStore (Android Keystore AES-256-GCM)"]
        BS["BubbleService (ForegroundService specialUse)"]
        FB["FloatingBubble (Drag + Edge Snap + 3s Idle Fade + Dismiss X)"]
        MC["MiniChatWindow (Clipboard Paste + MarkdownLite + Copy)"]
        AGC["GeminiClient (OkHttp)"]

        AUI --> AKS
        AUI -->|"Start / Stop"| BS
        BS --> FB
        FB -->|"Tap"| MC
        MC --> AGC
        AKS --> AGC
    end

    subgraph iOS["🍎 iPhone / iOS (ios-companion)"]
        TRIG["AssistiveTouch / Back Tap / Action Button / Share Sheet"]
        SC["Apple Shortcuts (?q=...&action=translate|summarize|explain)"]
        PWA["Soft UI Bubble PWA (Add to Home Screen + Offline Shell)"]
        LS["Browser localStorage (GEMINI_API_KEY + GEMINI_MODEL)"]

        TRIG --> SC
        SC -->|"Open URL"| PWA
        LS --> PWA
    end

    API["☁️ Google Gemini REST API (/v1beta/models/{model}:generateContent)"]

    SP -.->|"Embedded / Synced"| MC
    SP -.->|"GitHub Pages Build + Fallback"| PWA
    AGC -->|"HTTPS + x-goog-api-key"| API
    PWA -->|"fetch + x-goog-api-key"| API
```

---

## 🇻🇳 Tiếng Việt

**`gemini-chat-bubble`** là dự án mã nguồn mở giúp bạn gọi **Gemini** tức thì ngay khi đang lướt web, đọc tài liệu hay nhắn tin trên cả **Android** và **iPhone**.

### ✨ Tính năng nổi bật

- **🤖 Android (`android-bubble`) — Bong bóng nổi thật sự như Messenger:**
  - Nổi đè lên mọi ứng dụng (`SYSTEM_ALERT_WINDOW` + `ForegroundService` chuẩn Android 14/15/16).
  - **Kéo thả mượt mà**, tự động **hít vào cạnh trái/phải** khi thả tay và nhớ vị trí cũ.
  - **Tự giảm độ mờ (`opacity 0.6`)** sau 3 giây không chạm để không che nội dung đang đọc.
  - **Thẻ Mini Chat nổi:** Ô nhập nhanh, nút **Dán từ Clipboard**, câu trả lời cuộn gọn định dạng Markdown, nút **Copy** và nút xóa hội thoại.
  - **Kéo xuống dấu `✕`** ở đáy màn hình (có rung phản hồi) để tắt nhanh bong bóng.
- **🍎 iPhone / iOS (`ios-companion`) — Soft UI PWA + Apple Shortcuts:**
  - Thiết kế **Soft UI / Neumorphism** hiện đại (hỗ trợ Sáng/Tối tự động, nền chuyển động nhẹ, tối ưu `safe-area` & bàn phím cho iPhone X trở lên).
  - **3 nút thao tác nhanh:** **Dịch nhanh**, **Tóm tắt**, **Giải thích ngắn** — tự động lấy chữ từ ô nhập hoặc đọc thẳng từ Clipboard.
  - Mỗi câu trả lời đều có nút **Copy** và nút **Mở rộng chi tiết** (~350 từ) khi cần đào sâu.
  - Kết hợp **Apple Shortcuts** để mở nhanh bằng **AssistiveTouch** (nút tròn nổi của iOS), **Gõ mặt lưng (Back Tap)**, **Action Button** hoặc **Share Sheet**.
- **🧠 Shared Prompts (`shared-prompts`):** System Prompt tối ưu riêng cho khung chat nhỏ (≤ 120 từ, vào thẳng câu trả lời ở dòng đầu, 3–5 ý gạch đầu dòng, in đậm từ khóa).
- **🔒 An toàn tuyệt đối (BYOK):** Không hardcode key, không qua server trung gian.

### ⚖️ Vì sao Android và iOS có kiến trúc khác nhau?

Apple khóa chặt sandbox trên iOS và **không cho phép ứng dụng bên thứ ba vẽ cửa sổ nổi (`UIWindow`) đè lên app khác**. Vì vậy:
- Trên **Android**, dự án cung cấp ứng dụng Kotlin gốc với bong bóng nổi 100% trên mọi màn hình.
- Trên **iPhone**, dự án kết hợp **PWA siêu gọn** (thêm vào Màn hình chính chạy toàn màn hình độc lập) với **Apple Shortcuts + AssistiveTouch / Back Tap**, mang lại trải nghiệm chạm-hỏi-ngay mà không cần máy Mac, không cần Xcode hay tài khoản Apple Developer trả phí.

| Hạng mục | 🤖 Android (`android-bubble`) | 🍎 iPhone (`ios-companion`) |
|---|---|---|
| **Bong bóng nổi đè lên app khác** | ✅ Có (`SYSTEM_ALERT_WINDOW` + `WindowManager`) | ❌ iOS chặn ở cấp hệ điều hành |
| **Cách gọi nhanh từ mọi nơi** | Chạm bong bóng nổi luôn nằm ở mép màn hình | AssistiveTouch, Back Tap (gõ lưng), Action Button, Share Sheet |
| **Xử lý văn bản vừa copy** | Bấm nút **Dán** ngay trong thẻ Mini Chat | Bấm **Dịch nhanh / Tóm tắt / Giải thích ngắn** hoặc chạy Shortcut |
| **Nơi lưu `GEMINI_API_KEY`** | Mã hóa phần cứng **Android Keystore (`AES-256-GCM`)** | `localStorage` của Safari/PWA trên máy bạn |
| **Cài đặt** | File `.apk` hoặc build bằng Android Studio | GitHub Pages + *Add to Home Screen* + Apple Shortcuts |

### 🔑 Bước chuẩn bị chung: Lấy Gemini API Key miễn phí

1. Truy cập **[Google AI Studio](https://aistudio.google.com/apikey)** và đăng nhập tài khoản Google.
2. Nhấn **Create API key** → sao chép chuỗi key.
3. *(Khuyên dùng)* Vào [Google Cloud Console Credentials](https://console.cloud.google.com/apis/credentials) để giới hạn key chỉ dùng cho *Generative Language API*.

> [!CAUTION]
> **Nguyên tắc bảo mật:** Tuyệt đối **KHÔNG** dán API key vào mã nguồn, commit Git, Issues hay ảnh chụp màn hình. Nếu lỡ lộ key, hãy xóa và tạo key mới ngay tại Google AI Studio.

### 🤖 Hướng dẫn cài đặt từng bước cho Android (Build & Cài APK)

**Yêu cầu:** Máy Android 8.0 trở lên (API 26+). Để tự build cần **Android Studio** (hoặc JDK 17+).

1. **Tải mã nguồn và build APK:**
   - **Cách A — Dùng Android Studio (Dễ nhất):**
     1. Mở Android Studio → chọn **Open** → trỏ vào thư mục [`android-bubble/`](android-bubble/).
     2. Đợi Gradle đồng bộ xong, cắm điện thoại Android (bật *USB Debugging*) hoặc mở máy ảo → nhấn **Run ▶**.
   - **Cách B — Build file APK bằng dòng lệnh (Gradle Wrapper có sẵn):**
     ```bash
     cd android-bubble
     # Trên macOS / Linux:
     ./gradlew assembleDebug
     # Trên Windows PowerShell:
     .\gradlew.bat assembleDebug
     ```
     File APK sau khi build nằm tại: `android-bubble/app/build/outputs/apk/debug/app-debug.apk`. Chép file này sang điện thoại để cài hoặc chạy `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
2. **Thiết lập lần đầu trong ứng dụng:**
   1. Dán `GEMINI_API_KEY` vào ô nhập → bấm **Kiểm tra** (xác nhận kết nối `gemini-2.5-flash` thành công) → bấm **Lưu**.
   2. Bấm **Mở cài đặt cấp quyền** → tìm **Gemini Chat Bubble** → bật **Cho phép hiển thị trên ứng dụng khác** rồi bấm Quay lại.
      - *Lưu ý máy Xiaomi (MIUI/HyperOS), Oppo (ColorOS), Vivo:* Nếu thu nhỏ app mà bong bóng bị ẩn, hãy vào *Thông tin ứng dụng › Quyền khác* và bật thêm **Hiển thị cửa sổ bật lên khi chạy nền** (Pop-up windows in background).
   3. Bấm **Bật Bong bóng** → bong bóng Gemini sẽ xuất hiện ngay ở cạnh màn hình!

### 🍎 Hướng dẫn cài đặt từng bước cho iPhone (PWA + Add to Home Screen + Shortcuts)

Không cần máy Mac hay cáp nối — bạn có thể host miễn phí ngay trên **GitHub Pages** của chính repo này:

1. **Bước 1 — Bật GitHub Pages (1 phút):**
   1. Push repo này lên tài khoản GitHub của bạn (nhánh `main`).
   2. Trên GitHub, vào **Settings › Pages**.
   3. Tại mục **Build and deployment › Source**, chọn **GitHub Actions**.
   4. Workflow [`.github/workflows/deploy-pwa.yml`](.github/workflows/deploy-pwa.yml) sẽ tự động chạy và xuất bản trang web tại `https://<username>.github.io/gemini-chat-bubble/`.
2. **Bước 2 — Thêm vào Màn hình chính (Add to Home Screen):**
   1. Mở đường dẫn `https://<username>.github.io/gemini-chat-bubble/` bằng **Safari** trên iPhone.
   2. Nhấn biểu tượng **Chia sẻ (Share)** ở thanh dưới cùng → cuộn xuống chọn **Thêm vào Màn hình chính (Add to Home Screen)** → nhấn **Thêm (Add)**.
   3. Mở ứng dụng **Gemini Bubble** vừa xuất hiện trên màn hình chính → chạm nút **⚙** (góc trên phải) → dán `GEMINI_API_KEY`, chọn model `gemini-2.5-flash`, bấm **Kiểm tra key** → **Lưu**.
3. **Bước 3 — Tạo Phím tắt (Shortcuts) để gọi nhanh như bong bóng:**
   - Mở app **Phím tắt (Shortcuts)** trên iPhone → tạo phím tắt **Ask Gemini Bubble** gồm tác vụ **Mở URL (`Open URLs`)** trỏ tới `https://<username>.github.io/gemini-chat-bubble/`.
   - **Gán vào nút kích hoạt nhanh (chọn 1 hoặc nhiều cách):**
     - **AssistiveTouch (giống bong bóng nổi nhất):** *Cài đặt › Trợ năng › Cảm ứng › AssistiveTouch › Chạm hai lần* → chọn `Ask Gemini Bubble`.
     - **Gõ mặt lưng (Back Tap):** *Cài đặt › Trợ năng › Cảm ứng › Chạm vào mặt lưng › Chạm hai lần* → chọn `Ask Gemini Bubble`.
     - **Action Button (iPhone 15 Pro+ / 16+):** *Cài đặt › Nút Tác vụ › Phím tắt* → chọn `Ask Gemini Bubble`.
   - Xem đầy đủ 4 công thức phím tắt (gửi thẳng Clipboard `?q=...`, tóm tắt từ Share Sheet `?action=summarize&q=...`) tại **[`ios-companion/shortcuts/README.vi.md`](ios-companion/shortcuts/README.vi.md)**.

---

## 🇬🇧 English

**`gemini-chat-bubble`** is an open-source monorepo that turns **Google Gemini** into a true system-wide floating chat head on **Android** and an instant Soft UI companion on **iPhone**.

### ✨ Key Features

- **🤖 Android (`android-bubble`) — True Floating Overlay:**
  - Draws over any app via `SYSTEM_ALERT_WINDOW` + Android 14+ `specialUse` `ForegroundService`.
  - **Free drag & snap-to-edge physics** with position memory and orientation handling.
  - **Auto-dimming (`0.6` opacity)** after 3 seconds idle so it never blocks what you are reading.
  - **Expandable Mini Chat Card:** Prompt input, one-tap **Paste from Clipboard**, compact scrollable Markdown response (`MarkdownLite`), **Copy**, and conversation reset.
  - **Drag-to-`✕` Dismiss Target** at the bottom of the screen with haptic feedback to stop the service quickly.
- **🍎 iPhone / iOS (`ios-companion`) — Soft UI PWA + Apple Shortcuts:**
  - Modern **Soft UI / Neumorphism** portrait interface with automatic Light/Dark mode, subtle ambient blobs, `visualViewport` keyboard tracking, and iPhone X+ safe-area insets.
  - **3 Quick-Action Pills:** **Translate**, **Summarize**, and **Quick Explain** — automatically reading from the input field or clipboard.
  - Every reply features **Copy** + **Expand details** (~350-word breakdown) buttons and custom accessible modals (zero native `alert()`/`confirm()`).
  - Pairs with **Apple Shortcuts** for instant launch via **AssistiveTouch**, **Back Tap**, **Action Button**, or **Share Sheet**.
- **🧠 Shared Prompts (`shared-prompts`):** Single source of truth for ultra-concise answers (~120 words max, 1-line direct lead, 3–5 scannable bullets).
- **🔒 Bring Your Own Key (BYOK):** Zero hardcoded secrets, zero middleman server.

### ⚖️ Android vs. iOS Technical Comparison

| Capability | 🤖 Android (`android-bubble`) | 🍎 iPhone (`ios-companion`) |
|---|---|---|
| **True System Overlay** | ✅ Yes (`SYSTEM_ALERT_WINDOW` + `WindowManager`) | ❌ Blocked by iOS app sandbox |
| **Global Quick Trigger** | Always-on edge bubble | AssistiveTouch, Back Tap, Action Button, Share Sheet |
| **Clipboard Workflow** | Tap **Paste** inside the focused Mini Chat card | Tap **Translate / Summarize / Explain** or run Shortcut |
| **API Key Storage** | Hardware-backed **Android Keystore (`AES-256-GCM`)** | Browser `localStorage` (sent only to Google Gemini API) |
| **Distribution** | Debug/Release `.apk` or Android Studio | GitHub Pages + *Add to Home Screen* + Apple Shortcuts |

### 🤖 Step-by-Step Setup: Android

**Requirements:** Android 8.0+ (API 26+). Building from source requires **Android Studio** or JDK 17+.

1. **Build & Install the APK:**
   - **Option A — Android Studio:** Open [`android-bubble/`](android-bubble/) in Android Studio, let Gradle sync, select your device/emulator, and click **Run ▶**.
   - **Option B — Command Line (Gradle Wrapper included):**
     ```bash
     cd android-bubble
     ./gradlew assembleDebug        # macOS / Linux
     .\gradlew.bat assembleDebug    # Windows PowerShell
     ```
     Install the output APK located at `android-bubble/app/build/outputs/apk/debug/app-debug.apk` (via `adb install -r ...` or file transfer).
2. **First-Run Configuration:**
   1. Get a free API key from **[Google AI Studio](https://aistudio.google.com/apikey)**.
   2. Paste your `GEMINI_API_KEY` in the app → tap **Verify** → tap **Save**.
   3. Tap **Open Permission Settings** → enable **Allow display over other apps** for *Gemini Chat Bubble* (on Xiaomi/MIUI, Oppo/ColorOS, or Vivo, also allow *Background pop-up windows* in App Info).
   4. Tap **Start Bubble** to launch the floating chat head!

### 🍎 Step-by-Step Setup: iPhone (iOS)

1. **Deploy PWA to GitHub Pages:**
   - Push this repo to GitHub → go to **Settings › Pages** → set **Source** to **GitHub Actions**.
   - [`.github/workflows/deploy-pwa.yml`](.github/workflows/deploy-pwa.yml) will automatically publish `ios-companion/pwa/` to `https://<username>.github.io/gemini-chat-bubble/`.
2. **Add to Home Screen:**
   - Open your GitHub Pages URL in **Safari** on iPhone → tap **Share › Add to Home Screen**.
   - Launch **Gemini Bubble** from your Home Screen → tap **⚙** → paste your `GEMINI_API_KEY`, select `gemini-2.5-flash` (or another model), tap **Test key**, and hit **Save**.
3. **Bind Apple Shortcuts:**
   - Follow **[`ios-companion/shortcuts/README.md`](ios-companion/shortcuts/README.md)** to create shortcuts for **AssistiveTouch** (the closest native floating bubble on iPhone), **Back Tap**, **Action Button**, Clipboard (`?q=...`), and **Share Sheet** (`?action=summarize&q=...`).

---

## 📁 Repository Structure

```text
gemini-chat-bubble/
├── android-bubble/        # Kotlin + Jetpack Compose (onboarding) + WindowManager Views (floating bubble)
├── ios-companion/
│   ├── pwa/               # Soft UI / Neumorphism PWA (HTML, CSS, JS, manifest.json, Service Worker, icons)
│   └── shortcuts/         # Step-by-step Apple Shortcuts recipes (EN & VI)
├── shared-prompts/        # Bubble-optimized system prompts & quick-action templates (prompts.json)
├── docs/
│   ├── assets/            # Drop demo GIFs & screenshots here
│   ├── ARCHITECTURE.md    # Detailed architecture & design rationale
│   └── ROADMAP.md         # Phased development roadmap
├── .github/workflows/     # Automated GitHub Pages PWA deploy & Android Debug APK CI
├── .gitattributes
├── .gitignore
├── CONTRIBUTING.md
├── SECURITY.md
├── LICENSE                # MIT License
└── README.md
```

## 🗺️ Roadmap, Security & License

- **Roadmap:** See [`docs/ROADMAP.md`](docs/ROADMAP.md) (Phase 4 plans SSE streaming, Android `PROCESS_TEXT` *"Ask Gemini"* text selection menu, and `MediaProjection` screen context).
- **Contributing & Security:** Read [`CONTRIBUTING.md`](CONTRIBUTING.md) and [`SECURITY.md`](SECURITY.md).
- **License:** Distributed under the **[MIT License](LICENSE)**.
