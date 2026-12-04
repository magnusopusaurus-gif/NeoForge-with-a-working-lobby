# NeoForge — Lobby & TCP Relay Matchmaking Edition

Una interfaz moderna para **Magic: the Gathering**, sobre el motor de [Forge](https://github.com/Card-Forge/forge), mejorada con un **sistema de multijugador por códigos de sala (sin apertura de puertos ni VPNs)**.

---

## 🚀 ¿Qué hay de nuevo en esta versión? (Lobby & Relay Matchmaking)

Para solucionar los problemas clásicos de conexión multijugador (jugadores detrás de CGNAT, datos móviles o routers cerrados), hemos integrado un **Sistema de Relay TCP y Matchmaking por Códigos de Sala**:
1. **Crear Partida (Host):** Al hospedar una partida, el sistema obtiene automáticamente un **código de sala corto de 4 letras** (ej. `NEO7`).
2. **Unirse (Guest):** Los invitados (ya sea en PC o Android) solo necesitan introducir el código de sala en el menú online.
3. **Servidor Relay:** Un intermediario TCP ligero (`relay-server/`) que puentea el tráfico de forma transparente entre el anfitrión y el invitado sin alterar el netcode de Forge.

---

## 📥 Descargas y Pruebas para Testers

- **Paquete de Escritorio (Windows / Linux / macOS):** Descarga el archivo comprimido listo para usar en [`dist/neoforge-relay-lobby.zip`](dist/neoforge-relay-lobby.zip).
- **Versión Android (APK):** Puedes compilar el APK con soporte para el nuevo lobby usando el perfil móvil de Forge o descargarlo desde las releases del repositorio.

---

## 🛠️ Cómo montar el Servidor Relay (Para multijugador por Internet)

Para jugar a través de internet entre distintas redes (por ejemplo, PC en casa y Android con datos móviles), el servidor relay debe estar accesible públicamente:

### Opción A: Despliegue en la Nube Gratuito (Render / Railway / Fly.io)
1. Sube la carpeta `relay-server/` a un servicio cloud (como Render o Railway).
2. Usa el `Dockerfile` incluido en dicha carpeta. El servidor escuchará por defecto en el puerto `7777`.
3. Obtendrás una URL pública (ej. `neoforge-relay.onrender.com`).

### Opción B: Ejecución Local (Para pruebas en red local / túneles tipo ngrok)
- **En Linux / macOS:**
  ```bash
  cd relay-server
  ./start-relay.sh
  ```
- **En Windows:**
  Haz doble clic en `relay-server/start-relay.bat`.

---

## 🎮 Cómo Jugar Online con Códigos de Sala

1. Asegúrate de que el servidor relay está activo (por defecto configurado en `NeoRelayBridge.java`).
2. **Anfitrión:** Abre NeoForge -> *Partida Privada (Online)* -> *Crear Partida*. Comparte tu código de 4 letras con tu amigo.
3. **Invitado:** Abre NeoForge (PC o Android) -> *Partida Privada (Online)* -> Introduce el código de sala en el campo de unirse y pulsa *Conectar*.
4. ¡Disfruten de la partida sin preocuparse por el router ni por abrir puertos!
