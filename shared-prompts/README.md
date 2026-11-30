# Shared Prompts

This directory is the **single source of truth** for the system prompts and quick-action templates used across `gemini-chat-bubble`.

## Files

- `system-prompt.en.md` — English system prompt optimized for a compact mobile chat bubble.
- `system-prompt.vi.md` — Vietnamese system prompt optimized for a compact mobile chat bubble.
- `prompts.json` — Machine-readable bundle (`version`, `systemPrompt`, `quickActions`) consumed or mirrored by clients.

## Sync Notice

- `android-bubble` (`data/SystemPrompt.kt`) holds an embedded copy of these prompts.
- `ios-companion/pwa` (`app.js`) fetches `./shared-prompts.json` at runtime (copied from `shared-prompts/prompts.json` by `.github/workflows/deploy-pwa.yml`) and falls back to its embedded copy when opened locally without a build step.

> [!IMPORTANT]
> Whenever you edit files in `shared-prompts/`, keep the embedded copies in `android-bubble` and `ios-companion/pwa` (`EMBEDDED_PROMPTS` in `app.js`) in sync.
>
> `// TODO: Add a local build/sync script (e.g., scripts/sync-prompts.mjs or Gradle task) to automatically update Android resources and embedded fallbacks.`
