# Automata v1

Aplicacion Java que abre una ventana nueva del navegador por defecto con WhatsApp Web, Discord y YouTube, y monitoriza la pestaña activa imprimiendo cambios en terminal.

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

## Comportamiento

1. Detecta el navegador por defecto del sistema.
2. Lista los perfiles Chromium detectados y permite elegir uno (Enter = primera opcion).
3. Abre una ventana nueva con 3 pestañas en este orden:
   - https://web.whatsapp.com
   - https://discord.com/app
   - https://www.youtube.com
3. Espera 4 segundos y entra en modo monitor (poll cada 500 ms).
4. Imprime en terminal solo cuando cambia la pestaña/ventana activa.
5. Finaliza con `Ctrl+C`.

## Formato de log

```
[14:30:01] ACTIVE | WHATSAPP | class=Google-chrome | title=WhatsApp
[14:30:05] ACTIVE | DISCORD  | class=Google-chrome | title=general | Servidor - Discord
[14:30:10] ACTIVE | YOUTUBE  | class=Google-chrome | title=YouTube
```

Si la ventana activa no es un navegador, se marca `(non_browser)`.

## Estructura

```
Automata/
├── documentación/       ← Guia de aprendizaje del proyecto
├── run.sh
├── README.md
└── src/automata/
    ├── AutomataApp.java
    ├── core/
    ├── matching/
    ├── browser/
    │   ├── BrowserProfiles.java
    │   ├── ChromiumProfileDiscovery.java
    │   ├── ChromiumUserProfile.java
    │   ├── ProfileSelector.java
    ├── platform/linux/
    └── monitor/
```

## Limitaciones v1

- Solo detecta la pestaña **actualmente enfocada**, no el estado de todas las pestañas en background.
- La identificacion se basa en el titulo de ventana (sin URL directa).
- Si el navegador por defecto no soporta ventana nueva con multiples URLs, se usa fallback con `xdg-open` (una sola pestaña).

## Compilacion manual

```bash
mkdir -p out
find src -name '*.java' -print0 | xargs -0 javac -d out
java -cp out automata.AutomataApp
```
