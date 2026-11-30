# Hướng dẫn tạo Apple Shortcuts (Tiếng Việt)

[English](README.md)

> [!NOTE]
> Apple yêu cầu file `.shortcut` phải được ký số từ iOS/macOS, nên repo cung cấp công thức từng bước chuẩn xác thay vì file `.shortcut` chưa ký.
>
> `// TODO: Bổ sung link chia sẻ iCloud chính thức sau khi test hoàn chỉnh trên iOS.`

Thay `https://<username>.github.io/gemini-chat-bubble/` bằng đường dẫn GitHub Pages PWA của bạn.

---

## 1. Phím tắt "Ask Gemini Bubble" (Mở nhanh bong bóng chat)

1. Mở ứng dụng **Phím tắt (Shortcuts)** → nhấn **+** → đặt tên `Ask Gemini Bubble`.
2. Thêm tác vụ: **Mở URL (Open URLs)**.
3. Nhập URL: `https://<username>.github.io/gemini-chat-bubble/`

### Gán vào nút kích hoạt nhanh
- **AssistiveTouch (giống bong bóng nổi nhất trên iPhone):** *Cài đặt › Trợ năng › Cảm ứng › AssistiveTouch › Chạm một lần (hoặc Chạm hai lần)* → chọn **Ask Gemini Bubble**.
- **Chạm vào mặt lưng (Back Tap):** *Cài đặt › Trợ năng › Cảm ứng › Chạm vào mặt lưng › Chạm hai lần (hoặc Ba lần)* → chọn **Ask Gemini Bubble**.
- **Nút Tác vụ (Action Button trên iPhone 15 Pro trở lên):** *Cài đặt › Nút Tác vụ › Phím tắt* → chọn **Ask Gemini Bubble**.

---

## 2. Phím tắt "Send Clipboard to Gemini" (Gửi chữ vừa copy)

Copy một đoạn chat trong Zalo, Messenger, Safari… rồi gõ mặt lưng để Gemini giải thích hoặc dịch ngay.

1. Tạo phím tắt mới tên `Send Clipboard to Gemini`.
2. Thêm tác vụ **Lấy bảng nhớ tạm (Get Clipboard)**.
3. Thêm **Mã hóa URL (URL Encode)** (đầu vào: `Bảng nhớ tạm`).
4. Thêm **Văn bản (Text)**:
   `https://<username>.github.io/gemini-chat-bubble/?q=[Văn bản đã mã hóa URL]`
5. Thêm **Mở URL (Open URLs)** (đầu vào: `Văn bản`).

---

## 3. Dùng từ Menu Chia sẻ (`action=summarize`)

Bôi đen văn bản ở bất kỳ app nào → bấm **Chia sẻ (Share)** → tóm tắt ngay bằng Gemini.

1. Tạo phím tắt mới tên `Summarize with Gemini`.
2. Nhấn biểu tượng chữ **i** ở dưới → bật **Hiển thị trong Bảng chia sẻ (Show in Share Sheet)**.
3. Ở dòng đầu, chọn nhận **Văn bản (Text)** và **Văn bản đa dạng thức (Rich Text)**.
4. Thêm **Mã hóa URL (URL Encode)** (đầu vào: `Đầu vào phím tắt`).
5. Thêm **Văn bản (Text)**:
   `https://<username>.github.io/gemini-chat-bubble/?action=summarize&q=[Văn bản đã mã hóa URL]`
   *(Các giá trị `action` được hỗ trợ: `translate`, `summarize`, `explain`.)*
6. Thêm **Mở URL (Open URLs)** (đầu vào: `Văn bản`).

---

## 4. Tùy chọn: Gọi Gemini API trực tiếp (Không cần mở trình duyệt)

Hiển thị câu trả lời của Gemini ngay bằng pop-up của iOS.

1. Thêm **Hỏi đầu vào (Ask for Input)** hoặc **Lấy bảng nhớ tạm**.
2. Thêm **Lấy nội dung của URL (Get Contents of URL)**:
   - **URL:** `https://generativelanguage.googleapis.com/v1beta/models/gemini-flash-latest:generateContent`
   - **Phương thức:** `POST`
   - **Tiêu đề (Headers):**
     - `Content-Type`: `application/json`
     - `x-goog-api-key`: `YOUR_API_KEY`
   - **Nội dung yêu cầu (JSON):** truyền `contents` → `parts` → `text`.
3. Lấy giá trị `candidates[1].content.parts[1].text` bằng **Lấy giá trị từ điển (Get Dictionary Value)** rồi dùng **Hiển thị kết quả (Show Result)**.

> [!CAUTION]
> **Cảnh báo bảo mật:** Phím tắt tùy chọn này lưu trực tiếp API key của bạn bên trong phím tắt. **TUYỆT ĐỐI KHÔNG** chia sẻ link iCloud của phím tắt này cho người khác!
