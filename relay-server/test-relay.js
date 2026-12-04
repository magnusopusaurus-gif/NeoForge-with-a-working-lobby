const net = require('net');

const PORT = 7777;

function test() {
    console.log('[Test] Connecting Host...');
    const host = net.createConnection({ port: PORT }, () => {
        host.write('HOST:\n');
    });

    host.on('data', (data) => {
        const msg = data.toString().trim();
        console.log('[Test] Host received:', msg);
        if (msg.startsWith('OK:')) {
            const code = msg.split(':')[1];
            console.log(`[Test] Got room code: ${code}. Connecting Guest...`);

            const guest = net.createConnection({ port: PORT }, () => {
                guest.write(`JOIN:${code}\n`);
            });

            guest.on('data', (gData) => {
                console.log('[Test] Guest received:', gData.toString().trim());
                // Clean up
                guest.end();
                host.end();
                process.exit(0);
            });
        }
    });
}

setTimeout(test, 500);
