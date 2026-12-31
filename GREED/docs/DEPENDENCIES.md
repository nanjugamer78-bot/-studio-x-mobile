# GREED dependencies and plugins

This is a deliberately small, reviewed dependency set—not a bundle of arbitrary GitHub plugins.

## Gradle plugins
- Android Gradle Plugin 8.7.3 — packages the Android app.
- Kotlin Android 2.0.21 — Kotlin language support.
- Kotlin Compose compiler plugin 2.0.21 — compiles Compose UI.

## Android libraries
- Compose BOM 2025.02.00 — aligns Compose versions.
- Activity Compose 1.10.1 — activity integration.
- AndroidX Core KTX 1.15.0 — Android compatibility helpers.
- Compose UI and Material 3 — user interface.
- Lifecycle Runtime KTX 2.8.7 — lifecycle helpers.
- Kotlin Coroutines Android 1.10.1 — background work.
- OkHttp 4.12.0 — HTTPS requests to the optional backend.
- JUnit 4.13.2 — unit test framework.

## Backend packages
- Express 4.21.2 — HTTP API.
- Helmet 8.0.0 — common HTTP security headers.
- express-rate-limit 7.5.0 — basic request throttling.
- dotenv 16.4.7 — local environment configuration.

Versions are pinned for reproducible builds. Check official release notes, compatibility, license, maintenance activity, and security advisories before upgrading. Do not install a plugin simply because it appears in a GitHub search result.
