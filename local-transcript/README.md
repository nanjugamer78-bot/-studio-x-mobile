# Studio X local transcript engine (Android / Termux)

This local helper fetches YouTube creator captions and YouTube auto-generated captions in the language selected by Studio X. It downloads subtitle data only; it does not download the video or its audio. Successful transcripts are cached in a local SQLite database so repeat requests for the same video/language/track do not fetch again.

## Install on Android

1. Install Termux from F-Droid (not the outdated Play Store build).
2. Open Termux and run:

```sh
pkg update -y
pkg install python -y
pip install -r requirements.txt
python server.py
```

If you downloaded this repository in Termux, first `cd` into its folder. Keep Termux running while using Studio X.

## Test the local engine

Open these addresses in Android Chrome:

- `http://127.0.0.1:8765/health`
- `http://127.0.0.1:8765/languages?url=https%3A%2F%2Fyoutu.be%2FB3Ij81KBLMc`

The language response lists creator-uploaded tracks and YouTube auto-generated tracks separately. The transcript endpoint accepts `url`, `lang`, and `type=best|creator|auto`.

## Important limitations

- This runs on your own phone and does not use a shared transcript API quota. It is not literally unlimited: YouTube can rate-limit or block extraction, and your phone must stay on with Termux running.
- Only caption tracks YouTube makes available can be fetched. This helper does not create new AI speech recognition captions when YouTube has none.
- The public Studio X site must be configured to call this local helper. A browser may block local-network requests depending on Chrome security settings; the Studio X interface needs to show a clear connection/test status.
