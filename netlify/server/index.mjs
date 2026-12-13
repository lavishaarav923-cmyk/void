// THE VOID — multiplayer backend (Netlify Server).
// Port of the original Java/Spring Boot RoomSocketHandler: room WebSockets,
// live roster, chat/event broadcast and WebRTC signaling relay.
// Static files (the game UI) are served by Netlify; this server only owns /ws and /health.
import { upgradeWebSocket, getWebSockets, onShutdown } from "@netlify/server";
import { randomUUID } from "node:crypto";

const MAX_PLAYERS = 10;
const OPEN = 1;

/** room code -> Map<sessionId, { socket, profile }> */
const rooms = new Map();
/** sessionId -> room code */
const roomOf = new Map();

const str = (v, fallback) => (typeof v === "string" && v.length ? v : fallback);

function send(socket, obj) {
  try {
    if (socket.readyState === OPEN) socket.send(JSON.stringify(obj));
  } catch {
    // ignore send failures on closing sockets
  }
}

function broadcast(room, obj, exceptId = null) {
  const members = rooms.get(room);
  if (!members) return;
  for (const [id, m] of members) if (id !== exceptId) send(m.socket, obj);
}

function leave(id) {
  const room = roomOf.get(id);
  if (!room) return;
  roomOf.delete(id);
  const members = rooms.get(room);
  if (!members) return;
  const gone = members.get(id);
  members.delete(id);
  if (gone) broadcast(room, { type: "player_left", id, name: gone.profile.name });
  broadcast(room, { type: "count", count: members.size });
  if (members.size === 0) rooms.delete(room);
}

function handleMessage(id, socket, raw) {
  let n;
  try {
    n = JSON.parse(raw);
  } catch {
    return;
  }
  if (!n || typeof n !== "object") return;
  const type = str(n.type, "");

  if (type === "join") {
    let room = str(n.room, "VOID").toUpperCase().replace(/[^A-Z0-9]/g, "").slice(0, 16);
    if (!room) room = "VOID";
    leave(id);
    const members = rooms.get(room) ?? new Map();
    if (members.size >= MAX_PLAYERS) {
      send(socket, { type: "error", message: "This room is full (maximum 10 players)." });
      return;
    }
    rooms.set(room, members);
    const profile = {
      id,
      name: str(n.name, "Explorer").slice(0, 18),
      gender: str(n.gender, "Prefer not to say").slice(0, 32),
      colour: /^#[0-9a-fA-F]{3,8}$/.test(n.colour) ? n.colour : "#69d9ff",
    };
    const existing = [...members.values()].map((m) => m.profile);
    roomOf.set(id, room);
    members.set(id, { socket, profile });
    send(socket, { type: "joined", room, id, roster: existing });
    broadcast(room, { type: "player_joined", player: profile }, id);
    broadcast(room, { type: "system", message: `${profile.name} entered The Void.` }, id);
    broadcast(room, { type: "count", count: members.size });
    return;
  }

  const room = roomOf.get(id);
  if (!room) return;
  const members = rooms.get(room);
  const me = members?.get(id);
  if (!me) return;

  if (type === "signal") {
    const target = members.get(str(n.target, ""));
    if (target) send(target.socket, { ...n, from: id });
  } else if (type === "chat") {
    const message = str(n.message, "").slice(0, 300);
    if (message) broadcast(room, { type: "chat", name: me.profile.name, message }, id);
  } else if (type === "event") {
    broadcast(room, { type: "event", event: str(n.event, "").slice(0, 300) });
  }
}

onShutdown(async ({ drained }) => {
  for (const s of getWebSockets()) s.close(1012, "Server restarting");
  await drained;
});

export default async (req) => {
  const url = new URL(req.url);

  if (url.pathname === "/health") {
    return Response.json({ status: "ok", app: "The Void", rooms: rooms.size });
  }

  if (req.headers.get("upgrade")?.toLowerCase() !== "websocket") {
    return new Response("Connect with a WebSocket client", { status: 426 });
  }

  const { socket, response } = upgradeWebSocket(req, { idleTimeout: 30 });
  const id = randomUUID();
  socket.onmessage = (e) => handleMessage(id, socket, typeof e.data === "string" ? e.data : String(e.data));
  socket.onclose = () => leave(id);
  socket.onerror = () => leave(id);
  return response;
};

export const config = {
  path: ["/ws", "/health"],
};
