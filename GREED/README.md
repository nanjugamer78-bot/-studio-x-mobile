# GREED — Android AI Assistant

GREED is a fresh Android assistant project built with Kotlin and Jetpack Compose.

## Included in this first version
- Chat screen with a local demo mode.
- Android speech recognition for voice input.
- Android Text-to-Speech for spoken replies.
- Optional private backend for AI responses.
- Settings for backend URL and app access token.
- GitHub Actions workflow that builds and uploads a debug APK.

This is a starter version, not a finished commercial assistant.

## Build using only your Android phone
1. Open this repository on GitHub.
2. Select branch `greed/android-from-scratch`.
3. Open **Actions** and choose **Build GREED Android**.
4. Select **Run workflow**.
5. When it finishes, open the run and download the `GREED-debug-apk` artifact.
6. Extract the ZIP and install the APK on your Android device.

The workflow creates the Gradle Wrapper on GitHub's hosted runner, so Android Studio is not needed on your phone.

## AI connection
GREED works in Demo mode immediately. To connect real AI responses, deploy the optional service in [server/README.md](server/README.md), then enter its HTTPS base URL and GREED access token in the app's Settings. Never put a provider API key in the app or in GitHub source files. A trusted adult should manage any provider account or billing.

## Project structure
- `android/` — native Android application.
- `server/` — optional Node.js backend.
- `docs/` — dependency, privacy, and troubleshooting notes.
- `.github/workflows/greed-android.yml` — cloud build workflow.

See [DEPENDENCIES](docs/DEPENDENCIES.md), [PRIVACY](PRIVACY.md), and [SECURITY](SECURITY.md).

## License
MIT — see [LICENSE](LICENSE).
