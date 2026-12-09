# Per-user account linking requirements

## GitHub account

- Every installation is connected by its current device owner to their own GitHub account.
- Prefer GitHub OAuth Device Flow for public repositories and a least-privilege fine-grained PAT only when private-repository access is needed.
- Never ship a shared developer token or embed a client secret in the APK.
- Keep credentials encrypted with Android Keystore, redact them from logs, and provide an explicit disconnect/revoke action.
- Display the authenticated GitHub username and the granted scopes before the user relies on repository monitoring.

## ChatGPT account: supported integration boundary

The app currently supports a transparent, user-controlled handoff: prepare a prompt, copy/share it, open the ChatGPT app or website, and let the user send it. This is not ChatGPT account authentication and must never be labelled as a connected ChatGPT account.

OpenAI's published "Sign in with ChatGPT" feature is currently available to supported partner applications and selected integrations. A third-party Android app cannot assume that it may implement a generally available ChatGPT OAuth flow. The integration requires OpenAI partner eligibility/approval and the applicable developer integration instructions.

When OpenAI approves this application and provides the supported integration contract:
1. Add a dedicated "Connect ChatGPT" authorization flow using only the official documented endpoints and scopes.
2. Show the identity and permissions the user is authorizing; never request or store the user's ChatGPT password.
3. Keep each user's authorization separate and encrypted at rest; support disconnect/revocation and token expiry.
4. Do not infer Plus/Pro status or access conversations/memory from identity sign-in alone. Request separate permissions only if officially supported and explicitly approved by the user.
5. Do not fall back silently to API billing or a developer-owned API key.

Until that approval and contract exist, show the account as "Not connected — manual ChatGPT handoff available". Do not display a fake connected badge or collect ChatGPT credentials.

## API-key alternative (not equivalent to ChatGPT account linking)

An OpenAI API key is not a ChatGPT login and API billing is separate from ChatGPT subscription billing. OpenAI advises against embedding API keys in mobile applications. If API-powered features are later requested, use a properly secured backend proxy with per-user credentials, consent, quotas, and abuse controls; never put a shared key in the APK. This alternative must be clearly labelled as OpenAI API, not ChatGPT account connection.

## Built-in runtime requirement

All executable app code and dependencies must be packaged at build time. Account linking may use HTTPS authorization/API requests at runtime, but must not download executable libraries, scripts, plugins, or application code. Network authentication is not runtime code loading.
