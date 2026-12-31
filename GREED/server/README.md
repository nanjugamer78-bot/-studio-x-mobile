# GREED backend

This optional Node.js service keeps the AI provider key off the Android device.

## Requirements
- Node.js 20 or newer.
- A backend host with private environment-variable settings.
- A trusted adult to manage any provider account or billing.

## Configure
1. Copy `.env.example` to `.env` for local development.
2. Set `OPENAI_API_KEY`, `OPENAI_MODEL`, and a long random `GREED_ACCESS_TOKEN`.
3. Run `npm install`, then `npm start`.
4. Check `GET /health`.
5. In GREED Settings, enter the server's HTTPS base URL and matching GREED access token.

For deployment, set variables in the host's private environment dashboard. Do not put secrets in source files, GitHub commits, screenshots, or public issue reports. The service requires the access token and applies basic per-IP rate limiting.

## API
- `GET /health` — health check.
- `POST /api/chat` — requires `Authorization: Bearer <GREED_ACCESS_TOKEN>` and JSON `{"message":"..." }`; returns `{"reply":"..." }`.

Messages are sent to the AI provider configured on the server. Do not send sensitive personal information.
