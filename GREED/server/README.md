# GREED backend

This optional Node.js service connects GREED to NVIDIA NIM while keeping the NVIDIA API key off the Android device.

## Requirements
- Node.js 20 or newer.
- A backend host with private environment-variable settings.
- An NVIDIA NIM API key from NVIDIA's API catalog.
- A long random GREED access token for the Android app.

## Configure
1. Copy `.env.example` to `.env` for local development.
2. Set `NVIDIA_API_KEY`, `NVIDIA_MODEL`, and a long random `GREED_ACCESS_TOKEN`.
3. Keep `NVIDIA_BASE_URL` as `https://integrate.api.nvidia.com/v1` unless your NVIDIA deployment provides a different OpenAI-compatible base URL.
4. Run `npm install`, then `npm start`.
5. Check `GET /health`.
6. In GREED Settings, enter the server's HTTPS base URL and matching GREED access token.

For deployment, set variables in the host's private environment dashboard. Never put the NVIDIA key in the Android app, source files, GitHub commits, screenshots, or public issue reports. If a key has been exposed, revoke it and create a replacement before deployment. The service requires the GREED access token and applies basic per-IP rate limiting.

## API
- `GET /health` — health check; reports the configured provider name, not provider credentials.
- `POST /api/chat` — requires `Authorization: Bearer <GREED_ACCESS_TOKEN>` and JSON `{"message":"..."}`; returns `{"reply":"..."}`.

The service calls NVIDIA NIM's OpenAI-compatible `/chat/completions` endpoint. The default model is `meta/llama-3.3-70b-instruct`; change `NVIDIA_MODEL` to another model enabled for your NVIDIA account if needed. Messages are sent to NVIDIA for inference. Do not send sensitive personal information.
