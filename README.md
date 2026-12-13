# ELDAR AI

ELDAR is an Android-first personal AI workspace. This repository was initially empty; the current commit establishes a native Android foundation and a repeatable Debug APK build.

## Implemented

- Kotlin + Jetpack Compose Android app.
- Original dark, iOS-inspired ELDAR chat interface.
- Guest-first app entry.
- Gemini API key entry and encrypted local storage using Android Keystore.
- Configurable Gemini model ID.
- Gemini text chat over HTTPS.
- Dynamic text-model discovery from the Gemini API.
- GitHub Actions Debug APK workflow.

## Planned (not yet implemented)

Adaptive Dynamic Interface, web search, interactive browser, Autonomous Software Operator, local/offline AI, Google/email authentication, cloud sync, remote execution, and multi-agent orchestration remain future work. Documentation does not imply these modules are already available.

## Build

The workflow at .github/workflows/android-debug.yml runs Gradle 8.9 with JDK 17 and uploads the Debug APK as an Actions artifact named eldar-debug-apk.

## First run

1. Install the Debug APK.
2. Open ELDAR and tap SETTINGS.
3. Paste your own Gemini API key.
4. Keep the model ID as gemini-3.5-flash-lite or load the available model list and choose one available to your project.
5. Save and send a message.

The Gemini model catalogue changes. Do not assume that a model name seen in a video or chat is a valid API model ID. Check the model list available to your own API key.

## Security

Never commit API keys, OAuth client secrets, Firebase configuration, signing keys, or personal data. The API key entered in the app is encrypted in Android Keystore-backed storage. That protects it at rest on the device, but it does not make a client-side key suitable as a shared key for a public app. For a multi-user production service, route requests through a backend that stores its own secret.

## Account providers

Guest mode is implemented first. Google and email authentication need a configured identity provider (for example, a Firebase project, OAuth client IDs, and authorized package fingerprints) before they can be genuinely enabled. No fake sign-in flow is presented as working.
