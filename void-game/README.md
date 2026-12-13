# THE VOID — Lost Together (starter prototype)

A responsive browser-game starter for 3–10 players. Python Flask serves the browser UI; Java 17 + Spring Boot provides room WebSockets, chat broadcast and signaling relay. Browser voice uses WebRTC (microphone permission requires HTTPS except localhost).

## Important prototype notes
- The UI and story are playable as a lobby/demo, with a shared room code and live text chat.
- The Java server enforces a 10-player room limit, shares the live roster, broadcasts chat/events, and relays WebRTC signaling.
- This is an MVP scaffold, not a finished commercial game. Voice uses a peer-to-peer mesh and may fail on restrictive networks until a TURN relay is configured. A production build should add persistent player IDs, reconnection, moderation/reporting, rate limits, authentication, TURN servers and a database.
- The browser asks for the Java WebSocket URL when you join. Local default: `ws://localhost:8080/ws`. For HTTPS deployments use `wss://...`.

## Run locally
You need Java 17+, Maven, and Python 3.10+.

### Terminal 1 — Java backend
```bash
cd backend
mvn spring-boot:run
```
Backend listens on `http://localhost:8080` and WebSocket `/ws`.

### Terminal 2 — Python frontend
```bash
cd frontend
python -m venv .venv
# Windows: .venv\\Scripts\\activate
# macOS/Linux: source .venv/bin/activate
pip install -r requirements.txt
python app.py
```
Open `http://localhost:5000` in each player's browser. Use the same room code. Test with 3+ devices/tabs.

## Deployment (24/7)
Recommended beginner path: Render paid Web Services, one service for the Python frontend and one for the Java backend. Free Render web services sleep after 15 minutes idle, so free is not suitable for 24/7 availability. Paid Render services do not spin down. See https://render.com/docs/your-first-deploy and https://render.com/docs/free.

### Deploy Java backend
1. Push this project to a GitHub repository.
2. In Render, create **New → Web Service**, connect the repository, set Root Directory to `backend`, choose Docker runtime (uses `backend/Dockerfile`).
3. Choose a paid instance for always-on service. Note its public URL, e.g. `https://your-void-api.onrender.com`; WebSocket URL is `wss://your-void-api.onrender.com/ws`.

### Deploy Python frontend
1. Create another Render Web Service from the same repository; Root Directory `frontend`.
2. Runtime Python. Build command: `pip install -r requirements.txt`. Start command: `gunicorn app:app --bind 0.0.0.0:$PORT`.
3. Deploy. Share the frontend URL with players.
4. When joining, enter the Java backend WebSocket URL `wss://your-void-api.onrender.com/ws`.

## Voice chat production requirements
WebRTC voice is browser-to-browser. For reliable connections across mobile networks, school Wi-Fi and strict NATs, add a TURN relay service (for example, a managed TURN provider) and configure its credentials securely on the backend. Do not expose permanent TURN credentials in public frontend code. Ask every player for consent before enabling their microphone; provide mute/deafen and report controls.
