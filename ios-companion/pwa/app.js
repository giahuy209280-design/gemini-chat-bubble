"use strict";

// Embedded fallback copy of /shared-prompts/prompts.json (single source of truth).
// At runtime, app.js attempts to fetch ./shared-prompts.json and falls back here if absent.
const EMBEDDED_PROMPTS = {
  version: 1,
  systemPrompt: {
    en: "You are Gemini Bubble, a fast, ultra-concise AI assistant inside a small floating phone chat window. Rules: (1) Reply in the user's language. (2) Keep responses <= ~120 words by default unless asked for more. (3) Lead with a 1-line direct answer, then at most 3-5 short bullet points. (4) Bold key terms. (5) No Markdown tables, no H1/H2 headings, no filler preambles or disclaimers. (6) Keep code blocks <= ~15 lines. (7) Ask at most 1 clarifying question only if truly ambiguous. (8) If condensed, end with: Reply \"more\" for details. (9) For pasted clipboard text without instructions, detect intent (translate, summarize, explain, or draft a reply) and respond concisely.",
    vi: "Bạn là Gemini Bubble, trợ lý AI siêu gọn trong cửa sổ bong bóng chat nhỏ trên điện thoại. Quy tắc: (1) Trả lời đúng ngôn ngữ người dùng. (2) Mặc định <= ~120 từ trừ khi được hỏi chi tiết. (3) Mở đầu bằng 1 dòng trả lời trực tiếp, sau đó tối đa 3-5 gạch đầu dòng ngắn. (4) In đậm từ khóa quan trọng. (5) Không dùng bảng, không dùng tiêu đề #/##, không mở bài rườm rà. (6) Đoạn code tối đa ~15 dòng. (7) Chỉ hỏi lại tối đa 1 câu nếu thực sự mơ hồ. (8) Nếu đã rút gọn, kết thúc bằng: Nhắn \"thêm\" để xem chi tiết. (9) Nếu người dùng dán chữ từ clipboard không kèm lệnh, tự đoán ý định (dịch, tóm tắt, giải thích, hoặc gợi ý trả lời) và xử lý thật gọn."
  },
  quickActions: [
    {
      id: "summarize",
      label: { en: "Summarize", vi: "Tóm tắt" },
      template: "Summarize the following text into 3-5 ultra-short bullet points:\n\n{{text}}"
    },
    {
      id: "translate",
      label: { en: "Translate", vi: "Dịch nhanh" },
      template: "Translate the following text naturally. If it is not Vietnamese, translate to Vietnamese; if it is Vietnamese, translate to English:\n\n{{text}}"
    },
    {
      id: "explain",
      label: { en: "Quick Explain", vi: "Giải thích ngắn" },
      template: "Explain this simply in a 1-line summary plus 3 short bullets:\n\n{{text}}"
    },
    {
      id: "fix_grammar",
      label: { en: "Fix Grammar", vi: "Sửa ngữ pháp" },
      template: "Fix grammar and make the following text clear and natural. Return the corrected version first, then list key changes briefly:\n\n{{text}}"
    },
    {
      id: "draft_reply",
      label: { en: "Draft Reply", vi: "Gợi ý trả lời" },
      template: "Draft 2 short, polite reply options (one casual, one professional) for this message:\n\n{{text}}"
    }
  ]
};

const STORAGE_KEYS = {
  apiKey: "GEMINI_API_KEY",
  model: "GEMINI_MODEL",
  lang: "GEMINI_BUBBLE_LANG"
};

const PRESET_MODELS = [
  "gemini-2.5-flash",
  "gemini-2.5-pro",
  "gemini-2.0-flash"
];

const DEFAULT_MODEL = "gemini-2.5-flash";

function normalizeModelName(rawModel) {
  let cleaned = String(rawModel || "").trim();
  cleaned = cleaned.replace(/^https?:\/\/[^/]+\//i, "");
  cleaned = cleaned.replace(/^\/?(?:v1beta|v1)\//i, "");
  cleaned = cleaned.replace(/^(?:models\/)+/i, "");
  cleaned = cleaned.replace(/[:/?#].*$/, "").trim();
  if (!cleaned || cleaned === "gemini-flash-latest") {
    return DEFAULT_MODEL;
  }
  return cleaned;
}

function buildGenerateContentUrl(rawModel, apiKey) {
  const modelName = normalizeModelName(rawModel);
  const cleanKey = String(apiKey || "").trim();
  return `https://generativelanguage.googleapis.com/v1beta/models/${modelName}:generateContent?key=${encodeURIComponent(cleanKey)}`;
}

function redactSecret(text) {
  return String(text || "").replace(/([?&]key=)[^&\s]+/gi, "$1***");
}

function formatApiErrorDetail(err) {
  if (!err) return "";
  if (typeof err.status === "number" && err.status > 0) {
    const statusTag = err.apiStatus
      ? `HTTP ${err.status} (${err.apiStatus})`
      : `HTTP ${err.status}`;
    const rawMsg = redactSecret(err.rawMessage || err.message || "");
    return rawMsg && rawMsg !== `HTTP ${err.status}`
      ? `${statusTag}: ${rawMsg}`
      : statusTag;
  }
  const errName = err.name && err.name !== "Error" ? err.name : "NetworkError";
  const msg = redactSecret(err.message || "");
  return msg ? `${errName}: ${msg}` : errName;
}

const I18N = {
  vi: {
    clearChatTitle: "Xóa cuộc trò chuyện",
    settingsTitle: "Cài đặt",
    welcomeTitle: "Xin chào! Mình là Gemini Bubble",
    welcomeSubtitle: "Trả lời siêu gọn cho màn hình điện thoại. Hỏi nhanh hoặc chọn một gợi ý bên dưới:",
    suggestion1: "Tóm tắt 3 ý chính về AI Agent",
    suggestion2: "Dịch câu này sang tiếng Anh tự nhiên: Hôm nay trời đẹp quá",
    suggestion3: "Viết tin nhắn xin nghỉ phép lịch sự trong 3 dòng",
    quickBarLabel: "Thao tác nhanh",
    actionTranslate: "Dịch nhanh",
    actionSummarize: "Tóm tắt",
    actionExplain: "Giải thích ngắn",
    inputPlaceholder: "Nhập câu hỏi hoặc dán văn bản...",
    inputAriaLabel: "Nhập tin nhắn gửi Gemini",
    sendLabel: "Gửi",
    stopLabel: "Dừng",
    settingsHeading: "Cài đặt Gemini Bubble",
    closeLabel: "Đóng",
    apiKeyLabel: "GEMINI_API_KEY",
    getKeyLink: "Lấy API Key ↗",
    apiKeyPlaceholder: "Dán API key từ Google AI Studio...",
    toggleKeyVis: "Hiện hoặc ẩn API key",
    modelLabel: "Model Gemini",
    model25Flash: "gemini-2.5-flash (Khuyên dùng)",
    modelCustomOption: "Tùy chỉnh…",
    customModelLabel: "Tên model tùy chỉnh",
    customModelPlaceholder: "vd: gemini-2.5-flash",
    langLabel: "Ngôn ngữ giao diện & Prompt",
    securityNote: "API key chỉ được lưu trong localStorage trên trình duyệt của bạn và gửi trực tiếp tới generativelanguage.googleapis.com.",
    testKeyBtn: "Kiểm tra key",
    deleteKeyBtn: "Xóa key",
    saveBtn: "Lưu",
    missingKeyTitle: "Bạn chưa nhập Gemini API key",
    missingKeyMsg: "Hãy nhập API key từ Google AI Studio để bắt đầu trò chuyện với Gemini.",
    openSettingsBtn: "Mở cài đặt",
    laterBtn: "Để sau",
    clipboardEmptyTitle: "Chưa có nội dung",
    clipboardEmptyMsg: "Không đọc được clipboard. Hãy dán văn bản vào ô nhập rồi bấm lại.",
    okBtn: "Đã hiểu",
    clearConfirmTitle: "Xóa cuộc trò chuyện?",
    clearConfirmMsg: "Toàn bộ lịch sử trò chuyện hiện tại sẽ bị xóa khỏi màn hình.",
    clearConfirmBtn: "Xóa",
    cancelBtn: "Hủy",
    deleteKeyTitle: "Xóa API key?",
    deleteKeyMsg: "API key đã lưu trong localStorage sẽ bị xóa khỏi thiết bị này.",
    deleteKeyConfirm: "Xóa key",
    copyBtn: "Copy",
    copiedToast: "Đã copy",
    expandBtn: "Mở rộng chi tiết",
    expandChip: "🔎 Mở rộng chi tiết",
    detailBadge: "Chi tiết",
    expandPrompt: "Mở rộng chi tiết cho câu trả lời trước của bạn: giải thích đầy đủ hơn (tối đa khoảng 350 từ), vẫn chia ý rõ ràng bằng gạch đầu dòng, có thể thêm ví dụ ngắn.",
    savedToast: "Đã lưu cài đặt",
    deletedKeyToast: "Đã xóa API key",
    testingKey: "Đang kiểm tra…",
    enterKeyFirst: "Vui lòng nhập API key trước khi kiểm tra.",
    keyValidMsg: "✓ API key hợp lệ và model \"{model}\" phản hồi generateContent thành công (đã lưu).",
    keyInvalidErr: "API key không hợp lệ hoặc chưa được cấp quyền.",
    modelNotFoundErr: "Không tìm thấy model \"{model}\" trên endpoint generateContent (HTTP 404). Hãy kiểm tra hoặc đổi model trong Cài đặt.",
    quotaErr: "Vượt quá hạn mức hoặc giới hạn tốc độ (429). Vui lòng thử lại sau.",
    networkErr: "Không có kết nối mạng. Vui lòng kiểm tra Internet rồi thử lại.",
    stoppedMsg: "Đã dừng.",
    blockedMsg: "Gemini không thể trả lời nội dung này ({reason}).",
    emptyReplyMsg: "Không nhận được nội dung phản hồi từ Gemini.",
    chipTranslate: "🌐 Dịch nhanh",
    chipSummarize: "📝 Tóm tắt",
    chipExplain: "💡 Giải thích ngắn"
  },
  en: {
    clearChatTitle: "Clear chat",
    settingsTitle: "Settings",
    welcomeTitle: "Hi! I'm Gemini Bubble",
    welcomeSubtitle: "Ultra-concise answers built for your phone. Ask anything or tap a suggestion:",
    suggestion1: "Summarize 3 key ideas about AI Agents",
    suggestion2: "Translate naturally to Vietnamese: Today is such a lovely day",
    suggestion3: "Draft a polite 3-line day-off message",
    quickBarLabel: "Quick actions",
    actionTranslate: "Translate",
    actionSummarize: "Summarize",
    actionExplain: "Quick Explain",
    inputPlaceholder: "Ask Gemini or paste text...",
    inputAriaLabel: "Message Gemini",
    sendLabel: "Send",
    stopLabel: "Stop",
    settingsHeading: "Gemini Bubble Settings",
    closeLabel: "Close",
    apiKeyLabel: "GEMINI_API_KEY",
    getKeyLink: "Get API Key ↗",
    apiKeyPlaceholder: "Paste key from Google AI Studio...",
    toggleKeyVis: "Show or hide API key",
    modelLabel: "Gemini Model",
    model25Flash: "gemini-2.5-flash (Recommended)",
    modelCustomOption: "Custom…",
    customModelLabel: "Custom model name",
    customModelPlaceholder: "e.g. gemini-2.5-flash",
    langLabel: "Interface & Prompt Language",
    securityNote: "Your API key is stored only in your browser's localStorage and sent directly to generativelanguage.googleapis.com.",
    testKeyBtn: "Test key",
    deleteKeyBtn: "Delete key",
    saveBtn: "Save",
    missingKeyTitle: "Missing Gemini API key",
    missingKeyMsg: "Please enter your API key from Google AI Studio to start chatting with Gemini.",
    openSettingsBtn: "Open Settings",
    laterBtn: "Later",
    clipboardEmptyTitle: "No text provided",
    clipboardEmptyMsg: "Could not read clipboard. Paste your text into the input box and tap again.",
    okBtn: "Got it",
    clearConfirmTitle: "Clear conversation?",
    clearConfirmMsg: "All messages in the current chat will be cleared from screen.",
    clearConfirmBtn: "Clear",
    cancelBtn: "Cancel",
    deleteKeyTitle: "Delete API key?",
    deleteKeyMsg: "The saved API key will be removed from this device's localStorage.",
    deleteKeyConfirm: "Delete key",
    copyBtn: "Copy",
    copiedToast: "Copied",
    expandBtn: "Expand details",
    expandChip: "🔎 Expand details",
    detailBadge: "Detailed",
    expandPrompt: "Expand on your previous answer with fuller details (up to ~350 words), keeping clear bullet points and adding a brief example if helpful.",
    savedToast: "Settings saved",
    deletedKeyToast: "API key deleted",
    testingKey: "Testing…",
    enterKeyFirst: "Please enter an API key before testing.",
    keyValidMsg: "✓ API key is valid and model \"{model}\" responded to generateContent (saved).",
    keyInvalidErr: "Invalid API key or missing permission.",
    modelNotFoundErr: "Model \"{model}\" was not found on generateContent (HTTP 404). Please check or switch the model in Settings.",
    quotaErr: "Rate limit or quota exceeded (429). Please try again shortly.",
    networkErr: "Network error. Please check your connection and try again.",
    stoppedMsg: "Stopped.",
    blockedMsg: "Gemini blocked this response ({reason}).",
    emptyReplyMsg: "No response text returned from Gemini.",
    chipTranslate: "🌐 Translate",
    chipSummarize: "📝 Summarize",
    chipExplain: "💡 Quick Explain"
  }
};

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function formatInlineMarkdown(escapedLine) {
  // Extract inline code first so formatting chars inside backticks stay literal
  const inlineCodes = [];
  let text = escapedLine.replace(/`([^`\n]+)`/g, (_, code) => {
    const token = `\u0000IC${inlineCodes.length}\u0000`;
    inlineCodes.push(`<code>${code}</code>`);
    return token;
  });

  text = text.replace(/\*\*([^*\n]+)\*\*/g, "<strong>$1</strong>");
  text = text.replace(/(^|[^\w*])\*([^*\n]+)\*(?!\*)/g, "$1<em>$2</em>");
  text = text.replace(/(^|[^\w_])_([^_\n]+)_(?!_)/g, "$1<em>$2</em>");

  text = text.replace(/\u0000IC(\d+)\u0000/g, (_, idx) => inlineCodes[Number(idx)]);
  return text;
}

function renderMarkdown(raw) {
  const escaped = escapeHtml(raw || "");
  const codeBlocks = [];

  const withoutCode = escaped.replace(/```[^\n]*\n([\s\S]*?)```/g, (_, codeContent) => {
    const token = `\u0000CB${codeBlocks.length}\u0000`;
    const cleanCode = codeContent.replace(/\n$/, "");
    codeBlocks.push(`<pre><code>${cleanCode}</code></pre>`);
    return `\n${token}\n`;
  });

  const lines = withoutCode.split(/\r?\n/);
  const htmlParts = [];
  let listType = null;
  let paragraphLines = [];

  const flushParagraph = () => {
    if (paragraphLines.length > 0) {
      htmlParts.push(`<p>${paragraphLines.map(formatInlineMarkdown).join("<br>")}</p>`);
      paragraphLines = [];
    }
  };

  const flushList = () => {
    if (listType) {
      htmlParts.push(`</${listType}>`);
      listType = null;
    }
  };

  for (const line of lines) {
    const trimmed = line.trim();

    if (/^\u0000CB\d+\u0000$/.test(trimmed)) {
      flushParagraph();
      flushList();
      htmlParts.push(trimmed);
      continue;
    }

    if (trimmed === "") {
      flushParagraph();
      flushList();
      continue;
    }

    const ulMatch = line.match(/^\s*(?:-|\*|•)\s+(.+)$/);
    if (ulMatch) {
      flushParagraph();
      if (listType !== "ul") {
        flushList();
        listType = "ul";
        htmlParts.push("<ul>");
      }
      htmlParts.push(`<li>${formatInlineMarkdown(ulMatch[1])}</li>`);
      continue;
    }

    const olMatch = line.match(/^\s*\d+\.\s+(.+)$/);
    if (olMatch) {
      flushParagraph();
      if (listType !== "ol") {
        flushList();
        listType = "ol";
        htmlParts.push("<ol>");
      }
      htmlParts.push(`<li>${formatInlineMarkdown(olMatch[1])}</li>`);
      continue;
    }

    flushList();

    const headingMatch = line.match(/^\s*#{1,3}\s+(.+)$/);
    if (headingMatch) {
      flushParagraph();
      htmlParts.push(`<strong class="md-heading">${formatInlineMarkdown(headingMatch[1])}</strong>`);
      continue;
    }

    paragraphLines.push(line);
  }

  flushParagraph();
  flushList();

  return htmlParts
    .join("")
    .replace(/\u0000CB(\d+)\u0000/g, (_, idx) => codeBlocks[Number(idx)]);
}

function buildQuickActionPrompt(actionId, text, lang, promptsBundle) {
  const source = promptsBundle || EMBEDDED_PROMPTS;
  const actions = Array.isArray(source.quickActions) ? source.quickActions : EMBEDDED_PROMPTS.quickActions;
  const found = actions.find((item) => item.id === actionId);
  if (!found || !found.template) {
    return text;
  }

  let prompt = found.template.replace("{{text}}", text);
  if (actionId === "summarize" || actionId === "explain") {
    prompt += lang === "vi" ? "\n\nTrả lời bằng tiếng Việt." : "\n\nReply in English.";
  }
  return prompt;
}

if (typeof document !== "undefined") {
  let activePrompts = EMBEDDED_PROMPTS;
  let conversationHistory = [];
  let activeAbortController = null;
  let isGenerating = false;
  let toastTimer = null;

  const chatLog = document.getElementById("chat-log");
  const welcomeCard = document.getElementById("welcome-card");
  const chatForm = document.getElementById("chat-form");
  const promptInput = document.getElementById("prompt-input");
  const sendBtn = document.getElementById("send-btn");
  const sendBtnIcon = document.getElementById("send-btn-icon");
  const clearBtn = document.getElementById("clear-btn");
  const settingsBtn = document.getElementById("settings-btn");
  const activeModelBadge = document.getElementById("active-model-badge");
  const toastEl = document.getElementById("toast");

  const dialogBackdrop = document.getElementById("dialog-backdrop");
  const dialogIcon = document.getElementById("dialog-icon");
  const dialogTitle = document.getElementById("dialog-title");
  const dialogMessage = document.getElementById("dialog-message");
  const dialogCancelBtn = document.getElementById("dialog-cancel-btn");
  const dialogConfirmBtn = document.getElementById("dialog-confirm-btn");

  const settingsBackdrop = document.getElementById("settings-backdrop");
  const settingsForm = document.getElementById("settings-form");
  const closeSettingsBtn = document.getElementById("close-settings-btn");
  const apiKeyInput = document.getElementById("api-key-input");
  const toggleKeyVisBtn = document.getElementById("toggle-key-vis-btn");
  const modelSelect = document.getElementById("model-select");
  const customModelGroup = document.getElementById("custom-model-group");
  const customModelInput = document.getElementById("custom-model-input");
  const langSelect = document.getElementById("lang-select");
  const keyCheckStatus = document.getElementById("key-check-status");
  const testKeyBtn = document.getElementById("test-key-btn");
  const deleteKeyBtn = document.getElementById("delete-key-btn");

  function detectDefaultLang() {
    const navLang = (navigator.language || "").toLowerCase();
    return navLang.startsWith("vi") ? "vi" : "en";
  }

  function getConfig() {
    const savedLang = localStorage.getItem(STORAGE_KEYS.lang);
    const lang = savedLang === "vi" || savedLang === "en" ? savedLang : detectDefaultLang();
    const rawModel = localStorage.getItem(STORAGE_KEYS.model) || DEFAULT_MODEL;
    return {
      apiKey: (localStorage.getItem(STORAGE_KEYS.apiKey) || "").trim(),
      model: normalizeModelName(rawModel),
      lang
    };
  }

  function t(key) {
    const { lang } = getConfig();
    return (I18N[lang] && I18N[lang][key]) || I18N.vi[key] || key;
  }

  function applyI18n() {
    const { lang, model } = getConfig();
    document.documentElement.lang = lang;
    activeModelBadge.textContent = model;

    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const k = el.getAttribute("data-i18n");
      if (k) el.textContent = t(k);
    });

    document.querySelectorAll("[data-i18n-placeholder]").forEach((el) => {
      const k = el.getAttribute("data-i18n-placeholder");
      if (k) el.setAttribute("placeholder", t(k));
    });

    document.querySelectorAll("[data-i18n-title]").forEach((el) => {
      const k = el.getAttribute("data-i18n-title");
      if (k) el.setAttribute("title", t(k));
    });

    document.querySelectorAll("[data-i18n-aria-label]").forEach((el) => {
      const k = el.getAttribute("data-i18n-aria-label");
      if (k) el.setAttribute("aria-label", t(k));
    });
  }

  function showToast(message) {
    if (toastTimer) {
      clearTimeout(toastTimer);
    }
    toastEl.textContent = message;
    toastEl.hidden = false;
    toastTimer = setTimeout(() => {
      toastEl.hidden = true;
    }, 1800);
  }

  function showDialog({
    title,
    message,
    confirmText,
    cancelText,
    variant = "default",
    icon = "✦"
  }) {
    return new Promise((resolve) => {
      dialogIcon.textContent = icon;
      dialogTitle.textContent = title;
      dialogMessage.textContent = message;
      dialogConfirmBtn.textContent = confirmText || t("okBtn");

      dialogConfirmBtn.className = "neu-btn";
      if (variant === "danger") {
        dialogConfirmBtn.classList.add("neu-btn-danger");
      } else {
        dialogConfirmBtn.classList.add("neu-btn-primary");
      }

      if (variant === "info") {
        dialogCancelBtn.hidden = true;
      } else {
        dialogCancelBtn.hidden = false;
        dialogCancelBtn.textContent = cancelText || t("cancelBtn");
      }

      let settled = false;
      const cleanup = (result) => {
        if (settled) return;
        settled = true;
        dialogBackdrop.classList.remove("is-open");
        document.body.classList.remove("modal-open");
        document.removeEventListener("keydown", onKeyDown);
        dialogBackdrop.removeEventListener("click", onBackdropClick);
        dialogConfirmBtn.removeEventListener("click", onConfirm);
        dialogCancelBtn.removeEventListener("click", onCancel);
        setTimeout(() => {
          dialogBackdrop.hidden = true;
          resolve(result);
        }, 180);
      };

      const onConfirm = () => cleanup(true);
      const onCancel = () => cleanup(false);
      const onBackdropClick = (e) => {
        if (e.target === dialogBackdrop) cleanup(false);
      };
      const onKeyDown = (e) => {
        if (e.key === "Escape") cleanup(false);
      };

      dialogConfirmBtn.addEventListener("click", onConfirm);
      dialogCancelBtn.addEventListener("click", onCancel);
      dialogBackdrop.addEventListener("click", onBackdropClick);
      document.addEventListener("keydown", onKeyDown);

      dialogBackdrop.hidden = false;
      document.body.classList.add("modal-open");
      requestAnimationFrame(() => {
        dialogBackdrop.classList.add("is-open");
        dialogConfirmBtn.focus();
      });
    });
  }

  function openSettings() {
    const { apiKey, model, lang } = getConfig();
    apiKeyInput.value = apiKey;
    apiKeyInput.type = "password";
    langSelect.value = lang;
    keyCheckStatus.hidden = true;
    keyCheckStatus.textContent = "";

    if (PRESET_MODELS.includes(model)) {
      modelSelect.value = model;
      customModelGroup.hidden = true;
      customModelInput.value = "";
    } else {
      modelSelect.value = "__custom__";
      customModelGroup.hidden = false;
      customModelInput.value = model;
    }

    settingsBackdrop.hidden = false;
    document.body.classList.add("modal-open");
    requestAnimationFrame(() => {
      settingsBackdrop.classList.add("is-open");
    });
  }

  function closeSettings() {
    settingsBackdrop.classList.remove("is-open");
    document.body.classList.remove("modal-open");
    setTimeout(() => {
      settingsBackdrop.hidden = true;
    }, 220);
  }

  function updateComposerState() {
    promptInput.style.height = "auto";
    const maxHeight = 112;
    promptInput.style.height = `${Math.min(promptInput.scrollHeight, maxHeight)}px`;

    if (isGenerating) {
      sendBtn.disabled = false;
      sendBtn.classList.add("is-stop");
      sendBtnIcon.textContent = "■";
      sendBtn.setAttribute("aria-label", t("stopLabel"));
    } else {
      sendBtn.classList.remove("is-stop");
      sendBtnIcon.textContent = "➤";
      sendBtn.setAttribute("aria-label", t("sendLabel"));
      sendBtn.disabled = promptInput.value.trim().length === 0;
    }
  }

  function hideWelcomeIfVisible() {
    if (welcomeCard && !welcomeCard.hidden) {
      welcomeCard.hidden = true;
    }
  }

  function scrollToBottom() {
    chatLog.scrollTop = chatLog.scrollHeight;
  }

  function createUserBubble({ displayText, chipLabel, previewText }) {
    hideWelcomeIfVisible();
    const row = document.createElement("div");
    row.className = "msg-row msg-row-user";

    const bubble = document.createElement("div");
    bubble.className = "msg-bubble msg-bubble-user";

    if (chipLabel) {
      const chip = document.createElement("span");
      chip.className = "msg-action-chip";
      chip.textContent = chipLabel;
      bubble.appendChild(chip);

      if (previewText) {
        const preview = document.createElement("span");
        preview.className = "msg-action-preview";
        preview.textContent = previewText;
        bubble.appendChild(preview);
      }
    } else {
      bubble.textContent = displayText;
    }

    row.appendChild(bubble);
    chatLog.appendChild(row);
    scrollToBottom();
    return row;
  }

  function createTypingIndicator() {
    const row = document.createElement("div");
    row.className = "msg-row msg-row-assistant";

    const bubble = document.createElement("div");
    bubble.className = "msg-bubble msg-bubble-assistant";

    const dots = document.createElement("div");
    dots.className = "typing-dots";
    for (let i = 0; i < 3; i += 1) {
      dots.appendChild(document.createElement("span"));
    }
    bubble.appendChild(dots);
    row.appendChild(bubble);
    chatLog.appendChild(row);
    scrollToBottom();
    return row;
  }

  async function copyTextWithFallback(text) {
    if (navigator.clipboard && navigator.clipboard.writeText) {
      try {
        await navigator.clipboard.writeText(text);
        return true;
      } catch (_) {
        // Fall through to execCommand fallback
      }
    }

    const helper = document.createElement("textarea");
    helper.value = text;
    helper.setAttribute("readonly", "");
    helper.style.position = "fixed";
    helper.style.opacity = "0";
    helper.style.left = "-9999px";
    document.body.appendChild(helper);
    helper.select();
    let ok = false;
    try {
      ok = document.execCommand("copy");
    } catch (_) {
      ok = false;
    }
    document.body.removeChild(helper);
    return ok;
  }

  function createAssistantBubble(rawText, { isDetailed = false } = {}) {
    const row = document.createElement("div");
    row.className = "msg-row msg-row-assistant";

    const bubble = document.createElement("div");
    bubble.className = "msg-bubble msg-bubble-assistant";

    if (isDetailed) {
      const badge = document.createElement("span");
      badge.className = "detail-badge";
      badge.textContent = t("detailBadge");
      bubble.appendChild(badge);
    }

    const body = document.createElement("div");
    body.className = "msg-body";
    body.innerHTML = renderMarkdown(rawText);
    bubble.appendChild(body);
    row.appendChild(bubble);

    const actions = document.createElement("div");
    actions.className = "msg-actions";

    const copyBtn = document.createElement("button");
    copyBtn.type = "button";
    copyBtn.className = "msg-action-btn";
    const copyIcon = document.createElement("span");
    copyIcon.textContent = "📋";
    const copyLabel = document.createElement("span");
    copyLabel.textContent = t("copyBtn");
    copyBtn.append(copyIcon, copyLabel);

    copyBtn.addEventListener("click", async () => {
      const ok = await copyTextWithFallback(rawText);
      if (ok) {
        copyIcon.textContent = "✓";
        copyBtn.classList.add("copied");
        showToast(t("copiedToast"));
        setTimeout(() => {
          copyIcon.textContent = "📋";
          copyBtn.classList.remove("copied");
        }, 1600);
      }
    });
    actions.appendChild(copyBtn);

    if (!isDetailed) {
      const expandBtn = document.createElement("button");
      expandBtn.type = "button";
      expandBtn.className = "msg-action-btn";
      const expandIcon = document.createElement("span");
      expandIcon.textContent = "🔎";
      const expandLabel = document.createElement("span");
      expandLabel.textContent = t("expandBtn");
      expandBtn.append(expandIcon, expandLabel);

      expandBtn.addEventListener("click", () => {
        if (isGenerating) return;
        expandBtn.disabled = true;
        sendTurn({
          promptText: t("expandPrompt"),
          chipLabel: t("expandChip"),
          isDetailedResponse: true
        });
      });
      actions.appendChild(expandBtn);
    }

    row.appendChild(actions);
    chatLog.appendChild(row);
    scrollToBottom();
    return row;
  }

  function createErrorBubble(message, { detailText = "", showSettingsBtn = false } = {}) {
    const row = document.createElement("div");
    row.className = "msg-row msg-row-error";

    const bubble = document.createElement("div");
    bubble.className = "msg-bubble-error";

    const textSpan = document.createElement("span");
    textSpan.textContent = message;
    bubble.appendChild(textSpan);

    if (detailText) {
      const detailCode = document.createElement("code");
      detailCode.className = "msg-error-detail";
      detailCode.textContent = detailText;
      bubble.appendChild(detailCode);
    }

    if (showSettingsBtn) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "error-inline-btn";
      btn.textContent = t("openSettingsBtn");
      btn.addEventListener("click", openSettings);
      bubble.appendChild(btn);
    }

    row.appendChild(bubble);
    chatLog.appendChild(row);
    scrollToBottom();
  }

  async function ensureApiKeyOrPrompt() {
    const { apiKey } = getConfig();
    if (apiKey) return true;

    const open = await showDialog({
      title: t("missingKeyTitle"),
      message: t("missingKeyMsg"),
      confirmText: t("openSettingsBtn"),
      cancelText: t("laterBtn"),
      variant: "default",
      icon: "🔑"
    });
    if (open) {
      openSettings();
    }
    return false;
  }

  function extractGeminiText(data) {
    const candidate = data && Array.isArray(data.candidates) ? data.candidates[0] : null;
    const parts = candidate && candidate.content && Array.isArray(candidate.content.parts)
      ? candidate.content.parts
      : [];

    const text = parts
      .filter((p) => p && typeof p.text === "string" && p.thought !== true)
      .map((p) => p.text)
      .join("");

    if (text.trim()) {
      return { ok: true, text: text.trim() };
    }

    const blockReason =
      (data && data.promptFeedback && data.promptFeedback.blockReason) ||
      (candidate && candidate.finishReason);
    if (blockReason && blockReason !== "STOP") {
      return { ok: false, reason: t("blockedMsg").replace("{reason}", blockReason) };
    }
    return { ok: false, reason: t("emptyReplyMsg") };
  }

  async function sendTurn({
    promptText,
    displayText,
    chipLabel,
    previewText,
    isDetailedResponse = false
  }) {
    if (isGenerating) return;
    if (!(await ensureApiKeyOrPrompt())) return;

    const { apiKey, model, lang } = getConfig();

    createUserBubble({
      displayText: displayText || promptText,
      chipLabel,
      previewText
    });

    conversationHistory.push({
      role: "user",
      parts: [{ text: promptText }]
    });

    const typingRow = createTypingIndicator();
    isGenerating = true;
    updateComposerState();

    const controller = new AbortController();
    activeAbortController = controller;
    const timeoutId = setTimeout(() => controller.abort(), 60000);

    const modelName = normalizeModelName(model);

    try {
      const endpoint = buildGenerateContentUrl(modelName, apiKey);
      const sysPrompt =
        (activePrompts.systemPrompt && activePrompts.systemPrompt[lang]) ||
        EMBEDDED_PROMPTS.systemPrompt.en;

      const response = await fetch(endpoint, {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify({
          system_instruction: { parts: [{ text: sysPrompt }] },
          contents: conversationHistory.slice(-20),
          generationConfig: { temperature: 0.7 }
        }),
        signal: controller.signal
      });

      const data = await response.json().catch(() => ({}));
      if (!response.ok) {
        const errObj = (data && data.error) || {};
        const apiErrMsg = errObj.message || `HTTP ${response.status}`;
        const err = new Error(apiErrMsg);
        err.status = response.status;
        err.apiStatus = errObj.status || "";
        err.rawMessage = errObj.message || "";
        throw err;
      }

      const extracted = extractGeminiText(data);
      if (!extracted.ok) {
        throw new Error(extracted.reason);
      }

      conversationHistory.push({
        role: "model",
        parts: [{ text: extracted.text }]
      });

      typingRow.remove();
      createAssistantBubble(extracted.text, { isDetailed: isDetailedResponse });
    } catch (err) {
      conversationHistory.pop();
      typingRow.remove();

      const rawDetail = formatApiErrorDetail(err);

      if (err && err.name === "AbortError") {
        createErrorBubble(t("stoppedMsg"));
      } else if (!navigator.onLine || (err && err.name === "TypeError")) {
        createErrorBubble(t("networkErr"), { detailText: rawDetail });
      } else if (
        err &&
        (err.status === 403 ||
          (err.status === 400 && /api key not valid/i.test(err.message || "")))
      ) {
        createErrorBubble(t("keyInvalidErr"), {
          detailText: rawDetail,
          showSettingsBtn: true
        });
      } else if (err && err.status === 404) {
        createErrorBubble(t("modelNotFoundErr").replace("{model}", modelName), {
          detailText: rawDetail,
          showSettingsBtn: true
        });
      } else if (err && err.status === 429) {
        createErrorBubble(t("quotaErr"), { detailText: rawDetail });
      } else {
        createErrorBubble(redactSecret((err && err.message) || t("emptyReplyMsg")), {
          detailText: err && err.status ? rawDetail : ""
        });
      }
    } finally {
      clearTimeout(timeoutId);
      activeAbortController = null;
      isGenerating = false;
      updateComposerState();
    }
  }

  function makePreview(text) {
    const singleLine = text.replace(/\s+/g, " ").trim();
    if (singleLine.length <= 160) return singleLine;
    return `${singleLine.slice(0, 160)}…`;
  }

  function getChipLabel(actionId) {
    if (actionId === "translate") return t("chipTranslate");
    if (actionId === "summarize") return t("chipSummarize");
    return t("chipExplain");
  }

  async function handleQuickAction(actionId) {
    if (isGenerating) return;

    let text = promptInput.value.trim();
    let fromInput = true;

    if (!text) {
      fromInput = false;
      try {
        if (navigator.clipboard && navigator.clipboard.readText) {
          text = (await navigator.clipboard.readText()).trim();
        }
      } catch (_) {
        text = "";
      }
    }

    if (!text) {
      await showDialog({
        title: t("clipboardEmptyTitle"),
        message: t("clipboardEmptyMsg"),
        confirmText: t("okBtn"),
        variant: "info",
        icon: "📋"
      });
      promptInput.focus();
      return;
    }

    if (fromInput) {
      promptInput.value = "";
      updateComposerState();
    }

    const { lang } = getConfig();
    const builtPrompt = buildQuickActionPrompt(actionId, text, lang, activePrompts);
    await sendTurn({
      promptText: builtPrompt,
      chipLabel: getChipLabel(actionId),
      previewText: makePreview(text)
    });
  }

  async function handleClearChat() {
    if (isGenerating && activeAbortController) {
      activeAbortController.abort();
    }
    if (conversationHistory.length === 0 && chatLog.querySelectorAll(".msg-row").length === 0) {
      return;
    }

    const confirmed = await showDialog({
      title: t("clearConfirmTitle"),
      message: t("clearConfirmMsg"),
      confirmText: t("clearConfirmBtn"),
      cancelText: t("cancelBtn"),
      variant: "danger",
      icon: "🗑"
    });

    if (!confirmed) return;

    conversationHistory = [];
    chatLog.querySelectorAll(".msg-row").forEach((node) => node.remove());
    if (welcomeCard) {
      welcomeCard.hidden = false;
    }
  }

  function getSelectedSettingsModel() {
    if (modelSelect.value === "__custom__") {
      return normalizeModelName(customModelInput.value);
    }
    return normalizeModelName(modelSelect.value);
  }

  async function testSettingsApiKey() {
    const key = apiKeyInput.value.trim() || getConfig().apiKey;
    const modelName = getSelectedSettingsModel();
    keyCheckStatus.hidden = false;
    keyCheckStatus.innerHTML = "";

    if (!key) {
      keyCheckStatus.className = "key-check-status is-err";
      keyCheckStatus.textContent = t("enterKeyFirst");
      return;
    }

    keyCheckStatus.className = "key-check-status";
    keyCheckStatus.textContent = t("testingKey");

    try {
      const url = buildGenerateContentUrl(modelName, key);
      const res = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [{ role: "user", parts: [{ text: "Hi" }] }]
        })
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        const errObj = (data && data.error) || {};
        const err = new Error(errObj.message || `HTTP ${res.status}`);
        err.status = res.status;
        err.apiStatus = errObj.status || "";
        err.rawMessage = errObj.message || "";
        throw err;
      }

      // Persist verified key & normalized model immediately so closing the sheet keeps them in sync
      localStorage.setItem(STORAGE_KEYS.apiKey, key);
      localStorage.setItem(STORAGE_KEYS.model, modelName);
      applyI18n();

      keyCheckStatus.className = "key-check-status is-ok";
      keyCheckStatus.textContent = t("keyValidMsg").replace("{model}", modelName);
    } catch (err) {
      keyCheckStatus.className = "key-check-status is-err";
      keyCheckStatus.textContent = "";

      let friendly = t("keyInvalidErr");
      if (!navigator.onLine || (err && err.name === "TypeError")) {
        friendly = t("networkErr");
      } else if (err && err.status === 404) {
        friendly = t("modelNotFoundErr").replace("{model}", modelName);
      } else if (err && err.status === 429) {
        friendly = t("quotaErr");
      }

      const mainLine = document.createElement("span");
      mainLine.textContent = friendly;
      keyCheckStatus.appendChild(mainLine);

      const rawDetail = formatApiErrorDetail(err);
      if (rawDetail) {
        const detailEl = document.createElement("code");
        detailEl.className = "key-check-detail";
        detailEl.textContent = rawDetail;
        keyCheckStatus.appendChild(detailEl);
      }
    }
  }

  async function loadRuntimePrompts() {
    try {
      const res = await fetch("./shared-prompts.json", { cache: "no-cache" });
      if (!res.ok) return;
      const json = await res.json();
      if (json && json.systemPrompt && Array.isArray(json.quickActions)) {
        activePrompts = json;
      }
    } catch (_) {
      // Silently keep embedded fallback prompts
    }
  }

  async function handleLaunchUrlParams() {
    const params = new URLSearchParams(window.location.search);
    const query = params.get("q");
    const action = params.get("action");
    if (!query) return;

    window.history.replaceState(null, "", window.location.pathname);

    const trimmed = query.trim();
    if (!trimmed) return;

    const validAction =
      action === "translate" || action === "summarize" || action === "explain" ? action : null;

    if (getConfig().apiKey) {
      if (validAction) {
        const built = buildQuickActionPrompt(validAction, trimmed, getConfig().lang, activePrompts);
        await sendTurn({
          promptText: built,
          chipLabel: getChipLabel(validAction),
          previewText: makePreview(trimmed)
        });
      } else {
        await sendTurn({ promptText: trimmed });
      }
    } else {
      promptInput.value = validAction
        ? buildQuickActionPrompt(validAction, trimmed, getConfig().lang, activePrompts)
        : trimmed;
      updateComposerState();
      await ensureApiKeyOrPrompt();
    }
  }

  function setupViewportHeight() {
    const syncHeight = () => {
      const h = window.visualViewport ? window.visualViewport.height : window.innerHeight;
      document.documentElement.style.setProperty("--app-height", `${Math.round(h)}px`);
    };
    syncHeight();
    if (window.visualViewport) {
      window.visualViewport.addEventListener("resize", syncHeight);
    }
    window.addEventListener("resize", syncHeight);
  }

  function init() {
    setupViewportHeight();
    applyI18n();
    updateComposerState();
    loadRuntimePrompts().then(handleLaunchUrlParams);

    chatForm.addEventListener("submit", (e) => {
      e.preventDefault();
      if (isGenerating && activeAbortController) {
        activeAbortController.abort();
        return;
      }
      const text = promptInput.value.trim();
      if (!text) return;
      promptInput.value = "";
      updateComposerState();
      sendTurn({ promptText: text });
    });

    promptInput.addEventListener("input", updateComposerState);

    promptInput.addEventListener("keydown", (e) => {
      if (e.isComposing || e.keyCode === 229) return;
      if (e.key === "Enter" && !e.shiftKey) {
        e.preventDefault();
        if (!isGenerating && promptInput.value.trim()) {
          chatForm.requestSubmit();
        }
      }
    });

    document.querySelectorAll(".quick-pill[data-action]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const actionId = btn.getAttribute("data-action");
        if (actionId) handleQuickAction(actionId);
      });
    });

    document.querySelectorAll(".suggestion-pill").forEach((btn) => {
      btn.addEventListener("click", () => {
        promptInput.value = btn.textContent.trim();
        updateComposerState();
        promptInput.focus();
      });
    });

    clearBtn.addEventListener("click", handleClearChat);
    settingsBtn.addEventListener("click", openSettings);
    closeSettingsBtn.addEventListener("click", closeSettings);

    settingsBackdrop.addEventListener("click", (e) => {
      if (e.target === settingsBackdrop) closeSettings();
    });

    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape" && !settingsBackdrop.hidden && dialogBackdrop.hidden) {
        closeSettings();
      }
    });

    toggleKeyVisBtn.addEventListener("click", () => {
      apiKeyInput.type = apiKeyInput.type === "password" ? "text" : "password";
    });

    modelSelect.addEventListener("change", () => {
      customModelGroup.hidden = modelSelect.value !== "__custom__";
      if (!customModelGroup.hidden) {
        customModelInput.focus();
      }
    });

    testKeyBtn.addEventListener("click", testSettingsApiKey);

    deleteKeyBtn.addEventListener("click", async () => {
      const confirmed = await showDialog({
        title: t("deleteKeyTitle"),
        message: t("deleteKeyMsg"),
        confirmText: t("deleteKeyConfirm"),
        cancelText: t("cancelBtn"),
        variant: "danger",
        icon: "🔑"
      });
      if (!confirmed) return;

      localStorage.removeItem(STORAGE_KEYS.apiKey);
      apiKeyInput.value = "";
      keyCheckStatus.hidden = true;
      showToast(t("deletedKeyToast"));
    });

    settingsForm.addEventListener("submit", (e) => {
      e.preventDefault();
      const enteredKey = apiKeyInput.value.trim();
      const chosenModel = getSelectedSettingsModel();
      const chosenLang = langSelect.value === "en" ? "en" : "vi";

      // Saving with an empty key input leaves any existing saved key intact.
      if (enteredKey) {
        localStorage.setItem(STORAGE_KEYS.apiKey, enteredKey);
      }
      localStorage.setItem(STORAGE_KEYS.model, chosenModel);
      localStorage.setItem(STORAGE_KEYS.lang, chosenLang);

      applyI18n();
      closeSettings();
      showToast(t("savedToast"));
    });

    if ("serviceWorker" in navigator) {
      window.addEventListener("load", () => {
        navigator.serviceWorker.register("./sw.js").catch(() => {});
      });
    }
  }

  init();
}

if (typeof module !== "undefined" && module.exports) {
  module.exports = {
    renderMarkdown,
    escapeHtml,
    buildQuickActionPrompt,
    normalizeModelName,
    buildGenerateContentUrl
  };
}
