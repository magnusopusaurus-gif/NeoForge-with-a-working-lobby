# NeoForge Relay & Matchmaking Server

This is the public TCP relay server that enables zero-config multiplayer for NeoForge using short room codes (e.g., `NEO7`), bypassing CGNAT and port forwarding.

## Deployment

### Deploy to Render / Railway / Fly.io
1. Push this folder (or repository) to GitHub.
2. Create a new Web Service or Node service on [Render](https://render.com) or [Railway](https://railway.app).
3. Set the start command to `npm start` and port to `7777` (or let it use `process.env.PORT`).
4. Note your public URL (e.g., `neoforge-relay.onrender.com`).

### Client Configuration
In NeoForge, configure the relay host property when launching:
```bash
java -Dneoforge.relay.host=your-relay-domain.com -jar neo.jar ui
```
