# ELDAR AI

Android-first personal AI workspace. This repository starts as an empty repository; this initial foundation is intentionally small and buildable before deeper modules are added.

## Current foundation

- Native Android application using Kotlin and Jetpack Compose.
- iOS-inspired visual language (original ELDAR identity; not an Apple UI copy).
- Guest-first entry flow.
- Settings for a user-provided Gemini API key and model ID.
- Local encrypted credential storage where Android Keystore is available.
- Gemini REST chat adapter with explicit error handling and configurable model ID.
- GitHub Actions workflow for Android Debug APK builds.

## Planned architecture (not all implemented yet)

Adaptive Interface, Internet Intelligence (search + browser), Autonomous Software Operator, local/offline AI, multi-agent orchestration, Google/email authentication, cloud sync, and remote execution are planned modules. Their presence in documentation does not imply they are already implemented.

## Build

The GitHub Actions workflow builds app-debug.apk with JDK 17 and Android Gradle Plugin. The workflow is the canonical build path. A local Gradle installation and Android SDK are required for local builds.

## Credentials and account setup

Never commit API keys, OAuth client secrets, google-services.json, signing keys, or user data. Configure credentials through the app's secure settings or GitHub Actions secrets as applicable. Google and email sign-in require a separately configured identity provider; guest mode remains available without an account.

## Model IDs

The app keeps the Gemini model ID configurable rather than hardcoding an unverified name. Use a model ID currently listed in Google AI Studio / Gemini API documentation for the account and region in use.