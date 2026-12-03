/**
 * NeoForge Relay & Matchmaking Server
 * 
 * Allows hosts and guests to connect via room codes, bypassing CGNAT and port forwarding.
 */

const net = require('net');

const PORT = process.env.PORT || 7777;
const rooms = new Map(); // code -> { hostSocket, guests: [] }

const server = net.createServer((socket) => {
    let assignedCode = null;
    let role = null; // 'HOST' or 'GUEST'

    socket.on('data', (data) => {
        const text = data.toString().trim();

        if (!role) {
            if (text.startsWith('HOST:')) {
                role = 'HOST';
                assignedCode = text.split(':')[1] || generateCode();
                rooms.set(assignedCode, { hostSocket: socket, guests: [] });
                console.log(`[Relay] Room created: ${assignedCode}`);
                socket.write(`OK:${assignedCode}\n`);
                return;
            } else if (text.startsWith('JOIN:')) {
                const code = text.split(':')[1]?.trim();
                const room = rooms.get(code);
                if (!room) {
                    socket.write('ERR:ROOM_NOT_FOUND\n');
                    socket.end();
                    return;
                }
                role = 'GUEST';
                assignedCode = code;
                room.guests.push(socket);
                console.log(`[Relay] Guest joined room: ${code}`);
                socket.write('OK:CONNECTED\n');

                // Pipe host and guest socket
                bridgeSockets(room.hostSocket, socket);
                return;
            }
        }
    });

    socket.on('close', () => {
        if (role === 'HOST' && assignedCode) {
            console.log(`[Relay] Host closed room: ${assignedCode}`);
            const room = rooms.get(assignedCode);
            if (room) {
                room.guests.forEach(g => g.end());
                rooms.delete(assignedCode);
            }
        }
    });

    socket.on('error', (err) => {
        // Handle socket error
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
}

server.listen(PORT, () => {
    console.log(`[NeoForge Relay] Matchmaking & Relay server listening on port ${PORT}`);
});
