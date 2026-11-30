# Contributing to gemini-chat-bubble

Thank you for your interest in contributing!

## Guidelines

1. **Never commit API keys or secrets.** Always use placeholders like `YOUR_API_KEY` in docs and tests.
2. **Keep `shared-prompts/` as the single source of truth.** When updating system prompts or quick actions, update `shared-prompts/` first and sync the embedded copies in `android-bubble/` and `ios-companion/pwa/`.
3. **Scope your PRs cleanly.** Keep Android (`android-bubble/`), iOS/PWA (`ios-companion/`), and prompt updates separated or clearly documented.
4. **Test before opening a PR:**
   - Validate JSON files (`shared-prompts/prompts.json`, `ios-companion/pwa/manifest.json`).
   - Check JS syntax and PWA behavior in mobile viewport / Safari & Chrome.
   - Verify Android builds cleanly in Android Studio (or Gradle once the wrapper is added).

## Reporting Issues

- State your device model, OS version (Android/iOS), and steps to reproduce.
- Redact any personal data or API keys from logs and screenshots.
