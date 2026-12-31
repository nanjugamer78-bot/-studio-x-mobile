# Security policy

Do not publish secrets, access tokens, API keys, personal data, or private logs in GitHub issues.

- Keep provider API keys only in private backend environment variables.
- Use a separate GREED access token to protect the mobile endpoint.
- Use HTTPS for deployed backend URLs.
- Rotate any token that may have been exposed.
- Never commit `.env` files.

For a security concern, contact the repository owner privately rather than opening a public issue containing secrets.
