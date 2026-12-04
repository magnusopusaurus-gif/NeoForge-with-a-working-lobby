/**
 * NeoForge Relay & Matchmaking Server
 * 
 * Allows hosts and guests to connect via room codes, bypassing CGNAT and port forwarding.
 * Supports 1v1 TCP stream bridging between host and guest.
 */

const net = require('net');

const PORT = process.env.PORT || 7777;
const rooms = new Map(); // code -> { hostSocket, guestSocket }

const server = net.createServer((socket) => {
    let assignedCode = null;
    let role = null; // 'HOST' or 'GUEST'

    socket.on('data', (data) => {
        const text = data.toString().trim();

        if (!role) {
            if (text.startsWith('HOST:')) {
                role = 'HOST';
                assignedCode = text.split(':')[1]?.trim() || generateCode();
                if (rooms.has(assignedCode)) {
                    socket.write('ERR:ROOM_EXISTS\n');
                    socket.end();
                    return;
                }
                rooms.set(assignedCode, { hostSocket: socket, guestSocket: null });
                console.log(`[Relay] Room created: ${assignedCode}`);
                socket.write(`OK:${assignedCode}\n`);
                return;
            } else if (text.startsWith('JOIN:')) {
                const code = text.split(':')[1]?.trim();
                const room = rooms.get(code);
                if (!room || !room.hostSocket || room.hostSocket.destroyed) {
                    socket.write('ERR:ROOM_NOT_FOUND\n');
                    socket.end();
                    return;
                }
                if (room.guestSocket && !room.guestSocket.destroyed) {
                    socket.write('ERR:ROOM_FULL\n');
                    socket.end();
                    return;
                }
                role = 'GUEST';
                assignedCode = code;
                room.guestSocket = socket;
                console.log(`[Relay] Guest joined room: ${code}`);
                socket.write('OK:CONNECTED\n');

                // Bridge host and guest sockets bidirectionally
                bridgeSockets(room.hostSocket, socket);
                return;
            }
        }
    });

    socket.on('close', () => {
        if (assignedCode) {
            const room = rooms.get(assignedCode);
            if (room) {
                if (role === 'HOST') {
                    console.log(`[Relay] Host closed room: ${assignedCode}`);
                    if (room.guestSocket && !room.guestSocket.destroyed) {
                        room.guestSocket.end();
                    }
                    rooms.delete(assignedCode);
                } else if (role === 'GUEST') {
                    console.log(`[Relay] Guest left room: ${assignedCode}`);
                    room.guestSocket = null;
                }
            }
        }
    });

    socket.on('error', (err) => {
        // Suppress socket error noise
    });
});

function generateCode() {
    const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
    let code = '';
    for (let i = 0; i < 4; i++) {
        code += chars[Math.floor(Math.random() * chars.length)];
    }
    return rooms.has(code) ? generateCode() : code;
}

function bridgeSockets(socketA, socketB) {
    socketA.on('data', (chunk) => {
        if (!socketB.destroyed) socketB.write(chunk);
    });
    socketB.on('data', (chunk) => {
        if (!socketA.destroyed) socketA.write(chunk);
    });
    socketA.on('close', () => {
        if (!socketB.destroyed) socketB.end();
    });
    socketB.on('close', () => {
        if (!socketA.destroyed) socketA.end();
    });
    socketA.on('error', () => {
        if (!socketB.destroyed) socketB.destroy();
    });
    socketB.on('error', () => {
        if (!socketA.destroyed) socketA.destroy();
    });
}

server.listen(PORT, () => {
    console.log(`[NeoForge Relay] Matchmaking & Relay server listening on port ${PORT}`);
});
