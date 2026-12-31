# Troubleshooting

## The build workflow does not appear
Open the repository's Actions tab. Confirm Actions are enabled and select branch `greed/android-from-scratch`.

## Dependency download or build failure
Open the failed workflow run and inspect the Gradle step. Retry once, then check the pinned versions against the official Android Gradle Plugin and Kotlin compatibility notes.

## The app cannot connect
Use the HTTPS base URL (not the `/api/chat` path), check that the backend is running, and verify the access token.

## Voice input does not work
Grant microphone permission when Android asks. Speech recognition depends on the device's installed speech service. You can still type messages.

## No AI answer appears
Without a backend URL, GREED intentionally uses Demo mode. The backend also needs its provider key and access token configured privately.
