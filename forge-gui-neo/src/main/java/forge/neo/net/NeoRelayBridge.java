package forge.neo.net;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * Puente TCP robusto para conectar el servidor local de Forge con el servidor Relay público.
 * Permite jugar online mediante códigos de sala (ej. "NEO7") sin abrir puertos ni usar VPNs.
 */
public final class NeoRelayBridge {

    private static Thread relayThread;
    private static ServerSocket localServer;
    private static volatile boolean running = false;

    // Servidor relay público por defecto (configurable por propiedad -Dneoforge.relay.host=...)
    public static final String DEFAULT_RELAY_HOST = System.getProperty("neoforge.relay.host", "relay.neoforge.dokkodolabs.com");
    public static final int DEFAULT_RELAY_PORT = Integer.getInteger("neoforge.relay.port", 7777);

    private NeoRelayBridge() {
    }

    /**
     * Inicia el puente del anfitrión: se conecta al relay, obtiene un código de sala
     * y reenvía el tráfico entre el relay y el servidor local de Forge.
     */
    public static void startHostingRelay(String relayHost, int relayPort, int localForgePort, Consumer<String> onCodeReceived) {
        stopRelay();
        running = true;

        relayThread = new Thread(() -> {
            try {
                System.out.printf("[Relay Host] Conectando al relay en %s:%d...%n", relayHost, relayPort);
                Socket relaySocket = new Socket(relayHost, relayPort);
                OutputStream out = relaySocket.getOutputStream();
                InputStream in = relaySocket.getInputStream();

                out.write("HOST:\n".getBytes());
                out.flush();

                byte[] buffer = new byte[256];
                int read = in.read(buffer);
                if (read <= 0) {
                    throw new RuntimeException("No se recibió respuesta del servidor relay.");
                }
                String response = new String(buffer, 0, read).trim();

                if (response.startsWith("OK:")) {
                    String code = response.split(":")[1];
                    System.out.printf("[Relay Host] Sala creada con éxito. Código: %s%n", code);
                    if (onCodeReceived != null) {
                        onCodeReceived.accept(code);
                    }

                    // Esperar a que el invitado conecte a través del relay y entablar el túnel hacia Forge local
                    while (running && !relaySocket.isClosed()) {
                        // Si el relay recibe un invitado, comienza a fluir tráfico por relaySocket.
                        // Conectamos relaySocket con el servidor local de Forge.
                        try {
                            Socket localSocket = new Socket("127.0.0.1", localForgePort);
                            System.out.println("[Relay Host] ¡Invitado conectado! Estableciendo túnel con Forge local...");
                            pipe(relaySocket, localSocket);
                            break;
                        } catch (Exception ex) {
                            // Si aún no hay invitado o hubo reintento, esperamos un poco
                            Thread.sleep(500);
                        }
                    }
                } else {
                    System.err.println("[Relay Host] Error del relay: " + response);
                }
            } catch (Exception e) {
                System.err.println("[Relay Host] Error en el puente del anfitrión: " + e.getMessage());
            }
        }, "neo-relay-host-thread");
        relayThread.setDaemon(true);
        relayThread.start();
    }

    /**
     * Inicia el puente del invitado: levanta un puerto local y, cuando Forge se conecta,
     * se conecta al relay usando el código de sala.
     */
    public static void startJoiningRelay(String relayHost, int relayPort, String roomCode, int localListenPort, Runnable onConnected) {
        stopRelay();
        running = true;

        relayThread = new Thread(() -> {
            try {
                localServer = new ServerSocket(localListenPort);
                System.out.printf("[Relay Guest] Escuchando en puerto local %d para Forge...%n", localListenPort);

                while (running) {
                    Socket localClient = localServer.accept();
                    System.out.println("[Relay Guest] Forge cliente conectado localmente. Conectando al relay...");
                    
                    Socket relaySocket = new Socket(relayHost, relayPort);
                    OutputStream out = relaySocket.getOutputStream();
                    InputStream in = relaySocket.getInputStream();

                    out.write(("JOIN:" + roomCode.trim().toUpperCase() + "\n").getBytes());
                    out.flush();

                    byte[] buffer = new byte[256];
                    int read = in.read(buffer);
                    String response = new String(buffer, 0, read).trim();

                    if ("OK:CONNECTED".equals(response)) {
                        System.out.println("[Relay Guest] ¡Conectado al anfitrión a través del relay!");
                        if (onConnected != null) {
                            onConnected.run();
                        }
                        pipe(localClient, relaySocket);
                        break;
                    } else {
                        System.err.println("[Relay Guest] Error al unirse a la sala: " + response);
                        localClient.close();
                        relaySocket.close();
                    }
                }
            } catch (Exception e) {
                if (running) {
                    System.err.println("[Relay Guest] Error en el puente del invitado: " + e.getMessage());
                }
            }
        }, "neo-relay-guest-thread");
        relayThread.setDaemon(true);
        relayThread.start();
    }

    private static void pipe(Socket socketA, Socket socketB) {
        Thread t1 = new Thread(() -> {
            try {
                InputStream in = socketA.getInputStream();
                OutputStream out = socketB.getOutputStream();
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) != -1) {
                    out.write(buf, 0, len);
                    out.flush();
                }
            } catch (Exception ignored) {
            } finally {
                closeSafely(socketA);
                closeSafely(socketB);
            }
        }, "neo-relay-pipe-1");

        Thread t2 = new Thread(() -> {
            try {
                InputStream in = socketB.getInputStream();
                OutputStream out = socketA.getOutputStream();
                byte[] buf = new byte[8192];
                int len;
                while ((len = in.read(buf)) != -1) {
                    out.write(buf, 0, len);
                    out.flush();
                }
            } catch (Exception ignored) {
            } finally {
                closeSafely(socketA);
                closeSafely(socketB);
            }
        }, "neo-relay-pipe-2");

        t1.setDaemon(true);
        t2.setDaemon(true);
        t1.start();
        t2.start();

        try {
            t1.join();
            t2.join();
        } catch (InterruptedException ignored) {
        }
    }

    public static void stopRelay() {
        running = false;
        if (localServer != null) {
            try {
                localServer.close();
            } catch (Exception ignored) {}
            localServer = null;
        }
        if (relayThread != null) {
            relayThread.interrupt();
            relayThread = null;
        }
    }
}
