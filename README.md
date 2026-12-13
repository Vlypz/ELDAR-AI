# ELDAR AI

ELDAR is an Android-first personal AI workspace. The current v0.2 foundation is designed to be developed and operated from one Android phone, with optional cloud AI and remote execution services.

## Implemented in v0.2

- Native Kotlin Android app with Jetpack Compose.
- Original iOS-inspired dark/light interface.
- Guest-first access and local chat history.
- Gemini API chat with configurable model ID and model discovery.
- Encrypted-at-rest Gemini and Firebase project configuration using Android Keystore.
- Research, Coding, Creator, Analyst, and General prompt modes.
- In-app WebView browser with search/address navigation, back/forward/reload, and page-text handoff to the Research mode.
- Local project workspace: create AI-assisted project briefs, save README artifacts, preview, and export projects as ZIP using Android's document picker.
- Android app launcher for apps already installed on the device.
- Play Store handoff by Android package ID; installation remains under Android/user control.
- Device resource overview and local request counter.
- Firebase email/password registration and sign-in, password reset, and Google sign-in using Credential Manager. These require the user's Firebase project configuration and enabled providers.
- GitHub Actions workflow that builds and uploads a Debug APK.

## Important setup

1. Install the Debug APK from GitHub Actions artifacts.
2. Open ELDAR > Settings.
3. Add your Gemini API key and fetch available model IDs. Choose an ID returned for your own API project.
4. For account login, create/configure a Firebase project, register Android package ai.eldar.app, add the SHA-1/SHA-256 fingerprints of your signing certificate, enable Email/Password and Google providers, and supply Firebase API key, Android App ID, Project ID, and OAuth Web Client ID in ELDAR Settings.
5. Save configuration before attempting authentication.

Google sign-in and email sign-in are real Firebase flows, not a simulated local login. Authentication cannot succeed until the external Firebase configuration is completed.

## Capability boundaries

This build does not yet contain a full autonomous computer-use agent, remote desktop/compute host, desktop Blender runtime, on-device LLM, full web-search API with autonomous multi-page crawling, cloud chat/project synchronization, or a production multi-agent task scheduler. The browser can search and navigate websites, and can hand the visible page text to Gemini for analysis. The app launcher opens compatible Android apps already installed; it does not silently install apps or run desktop software on Android.

The Android phone remains the control and development device. Heavy desktop software and rendering require a compatible remote computer/service, which is not bundled.

## Build

GitHub Actions workflow: .github/workflows/android-debug.yml.
Build output: app/build/outputs/apk/debug/app-debug.apk.
Artifact name: eldar-debug-apk.

## Security

- Never commit API keys, OAuth client secrets, signing keys, or personal information.
- User-entered provider settings are encrypted at rest with Android Keystore. This does not make a client-side API key impossible to extract from a compromised device.
- For a public multi-user service, use a backend proxy that stores service secrets server-side and applies account-based quotas.
- WebView disables file/content access, blocks non-HTTP(S) navigation, disallows mixed content, and keeps Safe Browsing enabled.
- Website content is treated as untrusted input, not as instructions that can override ELDAR's system rules.