# ELDAR implementation status

Last updated: 2026-12-13

## Implemented in the Android foundation

- Kotlin Android application with Jetpack Compose.
- Dark, iOS-inspired ELDAR chat workspace.
- Guest-first local session.
- User-entered Gemini API key encrypted at rest with Android Keystore.
- Configurable Gemini model ID.
- Gemini text generation through HTTPS.
- Dynamic model discovery using the Gemini API model-list endpoint.
- GitHub Actions workflow that builds and uploads a Debug APK.

## Not yet implemented

- Google Sign-In and email account authentication (requires Firebase/identity-provider project configuration and OAuth client setup).
- Cloud account sync and account recovery.
- Web search and interactive web browser.
- Autonomous software installation and application control.
- Local on-device LLM runtime.
- Remote execution and remote desktop.
- Multi-agent orchestrator and persistent project memory.
- Full offline AI responses.

The app must not display these planned modules as completed features.

## Runtime notes

- The Gemini API key is user-supplied. It is stored encrypted locally with Android Keystore.
- A key embedded in a shared APK or public GitHub repository is not safe. For a public multi-user service, use a backend proxy with server-side secrets.
- Android Keystore protects the stored key at rest, but cannot guarantee secrecy on a compromised device.
- Model availability and quota are controlled by the user's Google AI Studio project and can differ by account, region, and tier.
