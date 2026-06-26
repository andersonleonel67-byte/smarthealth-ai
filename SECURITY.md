# Security Notes

This repository intentionally excludes runtime data, browser sessions, patient conversations, local WhatsApp Web profiles, and API keys.

Before running the project locally:

1. Copy `.env.example` to `.env`.
2. Set real secrets only in your local environment.
3. Never commit `.env`, OpenClaw session files, WhatsApp `.wwebjs_auth`, or patient transcripts.
4. Rotate any key or browser session that was ever committed to a public repository.

The project is a pre-triage prototype and is not a medical diagnosis system.
