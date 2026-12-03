# NeoForge Matchmaking & Relay System

To solve connection issues between mobile players (behind CGNAT/mobile data) and PC hosts without requiring port forwarding or VPNs (like Tailscale), this branch (`feature/relay-matchmaking`) introduces a lightweight **Matchmaking & TCP Relay Server**.

## Architecture

```
[ PC Host (NeoForge) ] ---- (TCP / Netty) ----> [ Relay Server (Public IP) ] <---- (TCP / Netty) ---- [ Android Guest (NeoForge) ]
```

1. **Host** creates a room. The relay server assigns a short room code (e.g., `NEO7`).
2. **Guest** enters code `NEO7`.
3. **Relay Server** bridges the TCP streams between Host and Guest transparently. Forge's existing Netty netcode runs unchanged over the proxied socket.

---

## Components

1. **Relay Server (`relay-server/`)**: Node.js TCP socket broker that matches host rooms to guest connections.
2. **Client Integration (`forge-gui-neo`)**: `NeoOnline` updated to connect to the relay broker using a room code instead of raw IP:port.
