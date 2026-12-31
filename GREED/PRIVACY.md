# Privacy notes

- Demo mode does not send chat messages to a server.
- When a backend URL is configured, chat text is sent to that server and then to the AI provider configured by the server operator.
- The backend access token is stored in the app's private preferences. It is not an AI provider key.
- Speech recognition is provided by Android; availability and processing depend on the device and its configured service.
- Text-to-Speech uses the Android system service.
- This starter does not include analytics, advertising SDKs, contacts, location, or background recording.
- Avoid entering passwords, addresses, financial details, or other sensitive information.

You can disconnect the backend by clearing the URL and token in Settings.
