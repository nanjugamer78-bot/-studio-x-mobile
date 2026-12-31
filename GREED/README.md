# GREED — Android AI Assistant

GREED is being developed as a native Android personal assistant. You do **not** need Android Studio, a computer, or to compile source code yourself. The project is built on GitHub Actions and published as an APK artifact.

## Current working baseline

- Native Kotlin + Jetpack Compose Android app.
- Chat screen with a local demo mode.
- Android speech recognition for voice input.
- Android Text-to-Speech for spoken replies.
- Direct NVIDIA NIM chat connection from the Android app.
- NVIDIA API key encrypted on-device with an Android Keystore AES-GCM key.
- Configurable NVIDIA model in Settings.
- GitHub Actions build workflow.

This baseline is not yet the complete real-time assistant. Streaming voice, camera understanding, persistent chat history, MCP tool execution, and deeper Android integrations remain development milestones. Do not assume a feature is available until it is implemented and tested.

## Install GREED using only an Android phone

1. Open the [latest GREED Android build](https://github.com/nanjugamer78-bot/-studio-x-mobile/actions/workflows/greed-android.yml).
2. Open the newest successful workflow run on the `main` branch.
3. Scroll to **Artifacts** and download `GREED-debug-apk`.
4. Open the downloaded ZIP in your Android file manager and extract it.
5. Tap `android-debug.apk` and follow Android's installation prompt.
6. Launch **GREED**.

You do not need to clone the repository or run Gradle commands.

## AI backend

The Android app can connect directly to NVIDIA NIM over HTTPS; no Node.js server, Termux, or cloud backend is required for this mode. Open GREED → Settings, enter your NVIDIA API key, choose a supported model (default: `meta/llama-3.3-70b-instruct`), and save. The key is encrypted before it is stored in app-private preferences using an AES-GCM key held by Android Keystore. The key is still used by the app process and sent to NVIDIA with each request, so this is not equivalent to server-side secret storage; use a dedicated key, keep the device locked, and revoke the key if the device is lost. Never commit a real key to GitHub. NVIDIA account usage and model availability are subject to NVIDIA's current terms and limits. The optional Node.js backend remains available for a future server-hosted mode.

## Development

The source is maintained in this repository and the APK is built in GitHub Actions. See [the Actions workflow](../.github/workflows/greed-android.yml), [dependency notes](docs/DEPENDENCIES.md), [privacy notes](PRIVACY.md), [security policy](SECURITY.md), and [roadmap](docs/ROADMAP.md).

## Project structure

- `android/` — native Android application.
- `server/` — optional Node.js backend (not needed for direct Android mode).
- `docs/` — dependency, roadmap, and troubleshooting notes.
- `.github/workflows/greed-android.yml` — cloud APK build.

## License

MIT — see [LICENSE](LICENSE).
