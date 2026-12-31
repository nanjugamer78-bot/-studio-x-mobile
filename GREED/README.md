# GREED — Android AI Assistant

GREED is being developed as a native Android personal assistant. You do **not** need Android Studio, a computer, or to compile source code yourself. The project is built on GitHub Actions and published as an APK artifact.

## Current working baseline

- Native Kotlin + Jetpack Compose Android app.
- Chat screen with a local demo mode.
- Android speech recognition for voice input.
- Android Text-to-Speech for spoken replies.
- Optional private AI backend.
- Device settings for backend URL and GREED access token.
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

The app works in Demo mode without a backend. Real AI replies require the optional service in [server/README.md](server/README.md) to be deployed and configured. Provider credentials must remain on the server, never inside the APK or public repository. Backend hosting and provider accounts may have costs; have a trusted adult manage any account or billing.

## Development

The source is maintained in this repository and the APK is built in GitHub Actions. See [the Actions workflow](../.github/workflows/greed-android.yml), [dependency notes](docs/DEPENDENCIES.md), [privacy notes](PRIVACY.md), [security policy](SECURITY.md), and [roadmap](docs/ROADMAP.md).

## Project structure

- `android/` — native Android application.
- `server/` — optional Node.js backend.
- `docs/` — dependency, roadmap, and troubleshooting notes.
- `.github/workflows/greed-android.yml` — cloud APK build.

## License

MIT — see [LICENSE](LICENSE).
