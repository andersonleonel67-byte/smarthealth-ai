# SmartHealth AI

SmartHealth AI is an omnichannel medical pre-triage prototype. It connects a WhatsApp/OpenClaw intake agent, a Spring Boot clinical core, a PostgreSQL database, a clinical dashboard, and a WhatsApp notification sender.

> This is a pre-triage and workflow prototype. It is not a diagnosis system and must not replace professional medical evaluation.

## Structure

| Path | Purpose |
| --- | --- |
| `core-clinico/` | Spring Boot backend, triage orchestration, PostgreSQL persistence, Spring AI integration. |
| `frontend-clinico/` | Clinical dashboard and WebSocket alert server. |
| `whatsapp-sender/` | Node.js service that sends WhatsApp messages through `whatsapp-web.js`. |
| `whatsapp-triage/` | OpenClaw agent instructions and safe example auth profile. |
| `docker-compose.yml` | Local PostgreSQL for development. |
| `.env.example` | Environment template. Copy to `.env` locally and fill secrets there. |

## What Is Excluded

The repository intentionally does not include:

- `node_modules/`
- WhatsApp Web sessions: `.wwebjs_auth/`, `.wwebjs_cache/`
- OpenClaw runtime sessions and backups
- `.env` files
- API keys, patient transcripts, browser profiles, build outputs, logs, or database data

## Local Setup

1. Copy environment variables:

```bash
cp .env.example .env
```

2. Start PostgreSQL:

```bash
docker compose up -d postgres
```

3. Run the Spring backend:

```bash
cd core-clinico
./mvnw spring-boot:run
```

4. Run the clinical frontend/WebSocket service:

```bash
cd frontend-clinico
npm install
npm start
```

5. Run the WhatsApp sender:

```bash
cd whatsapp-sender
npm install
node server.js
```

The first run of `whatsapp-sender` will print a QR code for WhatsApp Web. That local session must stay private and must never be committed.

## Required Environment

Important variables:

- `OPENAI_API_KEY`
- `DATABASE_URL`
- `DATABASE_USERNAME`
- `DATABASE_PASSWORD`
- `OPENCLAW_SESSIONS_DIR`
- `WHATSAPP_SENDER_URL`
- `CORS_ORIGIN`

See `.env.example` for defaults.

## Security Reminder

If a real WhatsApp session, OpenAI key, DB password, or patient session file was ever pushed publicly, rotate it. Removing it in a normal commit is not enough because Git keeps history.
