# Security Policy

## API Key Handling

`gemini-chat-bubble` uses a **Bring Your Own Key (BYOK)** model:

- **No hardcoded keys** exist anywhere in this repository.
- **No intermediary backend** is used; requests go directly from the user's device to `https://generativelanguage.googleapis.com`.
- **Android** encrypts the user's API key with **Android Keystore (AES/GCM)** before storing it in private `SharedPreferences`.
- **iOS PWA** stores the user's API key only in browser `localStorage`.

> [!CAUTION]
> **Never post your Gemini API key in GitHub Issues, Pull Requests, Discussions, or screenshots.**
> If a key is accidentally exposed, immediately revoke it in [Google AI Studio](https://aistudio.google.com/apikey) and generate a new one.

## Reporting a Vulnerability

If you discover a security issue (e.g., key leakage, XSS in the PWA, insecure intent handling on Android):

1. **Do not** open a public issue with exploit details.
2. Open a private GitHub Security Advisory (if enabled on the repository) or contact the maintainers privately with reproduction steps.
