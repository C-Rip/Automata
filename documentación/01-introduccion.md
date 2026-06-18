# Introducción a Automata

## Propósito

Automata automatiza la **apertura** de un conjunto fijo de sitios web en el navegador y **monitoriza** qué pestaña tienes activa. Está pensado para Linux con entorno de escritorio Wayland (aunque incluye código para X11).

Casos de uso típicos:

- Tener WhatsApp Web, Discord y YouTube abiertos en una sola ventana con un solo comando.
- Saber en terminal cuándo cambias de pestaña, con identificación del sitio (WHATSAPP, DISCORD, YOUTUBE).
- Aprender cómo estructurar un proyecto Java pequeño pero real: paquetes, interfaces, integración con procesos externos.

## Qué hace y qué no hace

| Sí hace | No hace (v1) |
|---------|----------------|
| Abre ventana con 3 URLs | Enviar mensajes ni simular clics |
| Detecta pestaña activa vía CDP | Monitorizar pestañas en segundo plano |
| Clasifica sitio por URL y título | Controlar Firefox con la misma fiabilidad que Chromium |
| Permite elegir perfil de Chrome | Funcionar sin navegador Chromium |

## Requisitos

- **Java JDK 17+** (probado con OpenJDK 21).
- **Navegador Chromium** (Google Chrome, Brave, Edge, etc.) como navegador por defecto recomendado.
- **Linux** con entorno gráfico.
- Dependencias que verifica `run.sh`: `javac`, `java`, `xdotool`, `xdg-settings`, `xdg-open`, `xprop`.

En Wayland, Automata **no depende** de `xdotool` para leer pestañas; usa CDP. Esas herramientas siguen en `run.sh` por compatibilidad y código X11 presente en el repositorio.

## Perfiles de navegador y CDP

Chrome guarda sesiones en carpetas llamadas **perfiles** (por ejemplo `~/.config/google-chrome/Default`). Automata:

1. Descubre los perfiles del navegador por defecto.
2. Ofrece también un **perfil dedicado** en `~/.local/share/automata/chrome-profile`.
3. Te pide elegir uno al iniciar.

**Importante:** desde Chrome 136+, la depuración remota (CDP) puede estar bloqueada en perfiles habituales. El perfil dedicado de Automata evita ese problema. Si CDP falla, cierra todas las ventanas de Chrome lanzadas por Automata y vuelve a ejecutar `./run.sh` eligiendo el perfil recomendado.

## Flujo general

```mermaid
flowchart TD
    A[./run.sh] --> B[Verifica e instala dependencias]
    B --> C[Compila src/**/*.java → out/]
    C --> D[AutomataApp.main]
    D --> E[ChromiumProfileDiscovery]
    E --> F[ProfileSelector: usuario elige perfil]
    F --> G[DefaultBrowserLauncher abre ventana + CDP]
    G --> H[waitForCdp: espera puerto activo]
    H --> I[CdpTabReader + TabMonitor]
    I --> J[Bucle cada 500 ms]
    J --> K{¿Cambió pestaña o título?}
    K -->|Sí| L[Imprime línea en terminal]
    K -->|No| J
    L --> J
```

## Salida en terminal

Banner al iniciar el monitor:

```
=== Automata v1 - Monitor de pestañas ===
Navegador: Google Chrome
Modo deteccion: CDP (Chrome DevTools Protocol)
CDP puerto: 9222
Perfil: Automata (perfil dedicado CDP)  [...]
URLs abiertas:
  - https://web.whatsapp.com
  - https://discord.com/app
  - https://www.youtube.com
Intervalo de poll: 500 ms
Presiona Ctrl+C para detener.
```

Log de cambios:

```
[14:30:01] ACTIVE | WHATSAPP | url=https://web.whatsapp.com/ | title=WhatsApp
[14:30:05] ACTIVE | DISCORD  | url=https://discord.com/channels/... | title=general - Discord
[14:30:10] ACTIVE | YOUTUBE  | url=https://www.youtube.com/ | title=YouTube
```

Si la ventana activa no es un navegador, verás el sufijo `(non_browser)`. Si es navegador pero no reconoce el sitio, `(browser_unknown_site)`.

## Limitaciones de la versión 1

- Solo la pestaña **enfocada**, no todas las del navegador.
- Identificación basada en URL y título; sitios fuera de WhatsApp/Discord/YouTube quedan como `UNKNOWN`.
- Si el navegador se lanza sin puerto CDP, el programa termina con error (no hay monitorización en Wayland sin CDP).
- Solo se monitoriza el Chrome/Chromium con CDP activo en el puerto detectado (9222–9232).

## Siguiente paso

Continúa con [02-glosario-java.md](02-glosario-java.md) para el vocabulario Java del proyecto, o con [03-funcionamiento.md](03-funcionamiento.md) si ya conoces lo básico.
