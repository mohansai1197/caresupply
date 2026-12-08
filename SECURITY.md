# Local credentials and safe development

This repository contains a source-only portfolio demonstration with fictional seed data.

- Never commit `.env`, `.data/`, database dumps, private keys, logs, screenshots, or real customer records.
- `.env.example` contains blank configuration fields. Set unique local passwords before running Docker Compose.
- `scripts/local-db.sh` generates local credentials under the ignored `.data/` directory.
- AI uses an optional local Ollama endpoint. No hosted AI API credentials are included.
- Fixed passwords in integration tests are disposable test fixtures, not application login credentials.
- Keep local development ports bound to localhost. Review authentication, deployment, and secrets before any public deployment.

If credentials are accidentally committed, revoke or rotate them immediately; deleting a file does not remove Git history.
