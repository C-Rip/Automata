# Automata

Aplicacion Java que abre una ventana nueva del navegador por defecto con WhatsApp Web, Discord y YouTube, y monitoriza pestañas imprimiendo cambios en terminal.

Incluye **dos versiones** conservadas en el mismo repositorio para estudio: v1 (pestaña activa) y v2 (multi-pestaña con eventos en background).

## Documentacion para aprendizaje

Si quieres entender el codigo, la arquitectura y los conceptos Java usados en el proyecto, lee la carpeta **[documentacion/](documentación/README.md)**. Esta pensada como guia para cualquier persona nueva en el repositorio.

## Requisitos

- Java JDK 17+ (probado con OpenJDK 21)
- Navegador Chromium (Google Chrome, Brave, Edge, etc.) como navegador por defecto recomendado en Wayland
- `xdotool` y `x11-utils` (solo para modo X11; en Wayland se usa CDP)

`run.sh` verifica estas dependencias al inicio y, si faltan en sistemas Debian/Ubuntu, las instala con `apt-get` (pedira `sudo`).

## Deteccion en Wayland vs X11

En **Wayland**, Automata lanza Chrome con CDP. Al iniciar, detecta los perfiles del navegador por defecto y te permite elegir cual usar. Tambien ofrece un perfil dedicado de Automata (`~/.local/share/automata/chrome-profile`), recomendado porque Chrome 136+ puede bloquear CDP en perfiles habituales.

Si Chrome ya esta abierto sin CDP, cierra todas sus ventanas y ejecuta `./run.sh` de nuevo.

Importante: solo se monitorizan pestañas del Chrome con CDP activo (puerto 9222+).

Instalacion manual alternativa:

```bash
sudo apt install xdotool xdg-utils default-jdk
```

## Ejecucion

```bash
cd Automata
chmod +x run.sh
./run.sh
```

Al arrancar aparece un **menu de versiones**. Tambien puedes elegir directamente:

```bash
./run.sh --v1    # pestaña activa (comportamiento original)
./run.sh --v2    # multi-pestaña ACTIVE/BACKGROUND/OPEN/CLOSE
./run.sh --help
```

## Versiones

| | v1 | v2 |
|--|----|----|
| Pestañas | Solo la activa | Conocidas (WhatsApp, Discord, YouTube) |
| Eventos | `ACTIVE` | `OPEN`, `CLOSE`, `ACTIVE`, `BACKGROUND` |
| Clases monitor | `TabMonitor` | `MultiTabMonitor` |
| Runner | `automata.v1.AutomataV1Runner` | `automata.v2.AutomataV2Runner` |

El codigo de v1 permanece intacto para comparar con v2 durante el aprendizaje.

## Comportamiento (comun a v1 y v2)

1. Detecta el navegador por defecto del sistema.
2. Lista los perfiles Chromium detectados y permite elegir uno (Enter = primera opcion).
3. Abre una ventana nueva con 3 pestañas en este orden:
   - https://web.whatsapp.com
   - https://discord.com/app
   - https://www.youtube.com
4. Espera a que CDP responda y entra en modo monitor (poll cada 500 ms).
5. Finaliza con `Ctrl+C`.

## Formato de log v1

```
[14:30:01] ACTIVE | WHATSAPP | url=https://web.whatsapp.com | title=WhatsApp
[14:30:05] ACTIVE | DISCORD  | url=https://discord.com/... | title=general - Discord
[14:30:10] ACTIVE | YOUTUBE  | url=https://www.youtube.com | title=YouTube
```

## Formato de log v2

```
[14:30:01] ACTIVE     | WHATSAPP | url=... | title=WhatsApp
[14:30:08] BACKGROUND | DISCORD  | url=... | title=(2) general - Discord
[14:30:12] ACTIVE     | YOUTUBE  | url=... | title=Video - YouTube
[14:30:20] CLOSE      | YOUTUBE  | url=... | title=YouTube
```

Si la ventana activa no es un navegador, se marca `(non_browser)`.

## Estructura

```
Automata/
├── documentación/       ← Guia de aprendizaje del proyecto
├── run.sh
├── README.md
└── src/automata/
    ├── AutomataApp.java      ← Menu y router de versiones
    ├── VersionMenu.java
    ├── LaunchCoordinator.java
    ├── v1/AutomataV1Runner.java
    ├── v2/AutomataV2Runner.java
    ├── core/
    ├── matching/
    ├── browser/
    ├── monitor/
    │   ├── TabMonitor.java       ← v1 (sin cambios)
    │   └── MultiTabMonitor.java  ← v2
    └── platform/
        ├── cdp/
        └── linux/
```

## Limitaciones

### v1

- Solo detecta la pestaña **actualmente enfocada**.
- La identificacion se basa en URL y titulo via CDP.

### v2

- Solo monitoriza sitios conocidos (`WHATSAPP`, `DISCORD`, `YOUTUBE`); pestañas `UNKNOWN` se ignoran.
- Solo metadatos CDP (url/titulo); no lee el DOM ni contadores de no leidos.
- Chrome puede retrasar actualizaciones de titulo en pestañas en background.

## Compilacion manual

```bash
mkdir -p out
find src -name '*.java' -print0 | xargs -0 javac -d out
java -cp out automata.AutomataApp
java -cp out automata.AutomataApp --v2
```
