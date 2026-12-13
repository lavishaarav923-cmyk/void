# THE VOID — Lost Together (starter prototype)

A responsive browser-game starter for 3–10 players. Everything runs as a single Netlify project: the browser UI in `frontend/` is published as static files, and the multiplayer backend in `../netlify/server/index.mjs` (Netlify Server, Node.js) provides room WebSockets, chat broadcast and WebRTC signaling relay on the same domain at `/ws`. Browser voice uses WebRTC (microphone permission requires HTTPS except localhost).

## Important prototype notes
- The UI and story are playable as a lobby/demo, with a shared room code and live text chat.
- The server enforces a 10-player room limit, shares the live roster, broadcasts chat/events, and relays WebRTC signaling.
- The game connects to the backend automatically on the same site (`wss://<your-site>/ws`); players no longer enter a backend address.
- Rooms are held in the server's memory, so a room is reset when the server restarts or is redeployed.
- This is an MVP scaffold, not a finished commercial game. Voice uses a peer-to-peer mesh and may fail on restrictive networks until a TURN relay is configured. A production build should add persistent player IDs, reconnection, moderation/reporting, rate limits, authentication, TURN servers and a database.

## Run locally
You need Node.js 24+ and the Netlify CLI. From the repository root:

```bash
npm install
npm run build:static   # copies the UI into dist/
netlify dev
```
Open the local URL in each player's browser and use the same room code. Test with 3+ devices/tabs.

## Deployment
Push to the connected GitHub repository; Netlify builds the static UI and starts the server automatically. `netlify.toml` at the repository root holds the build settings.

## Voice chat production requirements
WebRTC voice is browser-to-browser. For reliable connections across mobile networks, school Wi-Fi and strict NATs, add a TURN relay service (for example, a managed TURN provider) and configure its credentials securely on the backend. Do not expose permanent TURN credentials in public frontend code. Ask every player for consent before enabling their microphone; provide mute/deafen and report controls.
