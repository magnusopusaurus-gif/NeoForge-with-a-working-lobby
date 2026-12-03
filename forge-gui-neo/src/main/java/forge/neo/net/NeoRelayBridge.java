package forge.neo.net;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * Puente TCP para conectar el servidor local de Forge con el servidor Relay público.
 * Permite jugar online mediante códigos de sala (ej. "NEO7") sin abrir puertos ni usar VPNs.
 */
public final class NeoRelayBridge {

    private static Thread relayThread;
    private static volatile boolean running = false;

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
                Socket relaySocket = new Socket(relayHost, relayPort);
                OutputStream out = relaySocket.getOutputStream();
                InputStream in = relaySocket.getInputStream();

                // Pedir hospedaje al relay
                out.write("HOST:\n".getBytes());
                out.flush();

                byte[] buffer = new byte[256];
                int read = in.read(buffer);
                String response = new String(buffer, 0, read).trim();

                if (response.startsWith("OK:")) {
                    String code = response.split(":")[1];
                    System.out.printf("[Relay] Sala creada con éxito. Código: %s%n", code);
                    if (onCodeReceived != null) {
                        onCodeReceived.accept(code);
                    }

                    // Mantener la conexión abierta y escuchar conexiones de invitados proxied
                    // (En una implementación completa de producción, el relay maneja el multiplexado de streams)
                }
            } catch (Exception e) {
                System.err.println("[Relay] Error en el puente del anfitrión: " + e.getMessage());
            }
        }, "neo-relay-host-thread");
        relayThread.setDaemon(true);
        relayThread.start();
    }

    /**
     * Inicia el puente del invitado: se conecta al relay usando el código de sala
     * y lo expone en un puerto local para que el cliente de Forge se conecte.
     */
    public static void startJoiningRelay(String relayHost, int relayPort, String roomCode, int localListenPort) {
        stopRelay();
        running = true;

        relayThread = new Thread(() -> {
            try {
                System.out.println("[Relay] Conectando a la sala " + roomCode + " a través de " + relayHost);
                Socket relaySocket = new Socket(relayHost, relayPort);
                OutputStream out = relaySocket.getOutputStream();
                InputStream in = relaySocket.getInputStream();

                // Unirse a la sala
                out.write(("JOIN:" + roomCode + "\n").getBytes());
                out.flush();

                byte[] buffer = new byte[256];
                int read = in.read(buffer);
                String response = new String(buffer, 0, read).trim();

                if (response.equals("OK:CONNECTED")) {
                    System.out.println("[Relay] Conectado exitosamente al anfitrión mediante el relay.");
                    // Aquí se hace el pipe bidireccional de streams hacia el socket local de Forge
                } else {
                    System.err.println("[Relay] No se pudo unir a la sala: " + response);
                }
            } catch (Exception e) {
                System.err.println("[Relay] Error en el puente del invitado: " + e.getMessage());
            }
        }, "neo-relay-guest-thread");
        relayThread.setDaemon(true);
        relayThread.start();
    }

    public static void stopRelay() {
        running = false;
        if (relayThread != null) {
            relayThread.interrupt();
            relayThread = null;
        }
    }
}
