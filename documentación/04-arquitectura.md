# Arquitectura de Automata

Automata está organizado en **capas** y **paquetes** para que cada parte tenga una responsabilidad clara. Esto facilita leer el código, cambiar una pieza sin romper el resto y aprender patrones habituales en Java.

---

## Vista de capas

```
┌─────────────────────────────────────────────────────────┐
│  AutomataApp (orquestación)                             │
│  Une browser + monitor + config                         │
└───────────────────────────┬─────────────────────────────┘
                            │
        ┌───────────────────┼───────────────────┐
        ▼                   ▼                   ▼
┌───────────────┐   ┌───────────────┐   ┌───────────────┐
│    browser    │   │    monitor    │   │   matching    │
│ Abrir Chrome  │   │ Bucle + logs  │   │ URL → Site    │
│ Perfiles CDP  │   │ TabReader ◄───┼───│ SiteMatcher   │
└───────┬───────┘   └───────┬───────┘   └───────┬───────┘
        │                   │                   │
        │                   │                   ▼
        │                   │           ┌───────────────┐
        │                   └──────────►│     core      │
        │                               │ Site, TabCtx  │
        ▼                               └───────────────┘
┌───────────────┐
│   platform    │
│ cdp / linux   │
│ Detalles OS   │
└───────────────┘
```

**Regla general:** las capas de arriba dependen de las de abajo, no al revés. `core` no conoce CDP ni Bash.

---

## Paquetes y responsabilidades

### `automata` (raíz)

| Archivo | Rol |
|---------|-----|
| `AutomataApp.java` | Punto de entrada: coordina perfil, lanzamiento, espera CDP y monitor. |

Es el **director de orquesta**: poco lógica de negocio, muchas llamadas a otros componentes.

---

### `automata.core`

Modelos de datos compartidos. Sin dependencias de red, procesos ni Linux.

| Tipo | Qué representa |
|------|------------------|
| `Site` (enum) | Sitio conocido: WHATSAPP, DISCORD, YOUTUBE, UNKNOWN |
| `TabContext` (record) | Instantánea: sitio, título, clase ventana, URL, si es navegador, cuándo se detectó |

**Por qué separarlo:** el monitor, el matcher y los readers hablan el mismo “idioma” sin acoplarse a CDP.

---

### `automata.matching`

| Clase | Rol |
|-------|-----|
| `SiteMatcher` | Convierte URL + título + clase de ventana en `TabContext` |

Lógica de negocio pura: cadenas, comparaciones, reglas de WhatsApp/Discord/YouTube. Fácil de ampliar con nuevos sitios.

---

### `automata.browser`

Todo lo relacionado con **abrir el navegador** y **configurar CDP/perfiles**.

| Clase | Rol |
|-------|-----|
| `SiteTabs` | Constantes de URLs |
| `BrowserLauncher` (interface) | Contrato: abrir ventana con pestañas |
| `DefaultBrowserLauncher` | Implementación: ProcessBuilder, flags Chrome |
| `BrowserProfiles` | Mapa navegador `.desktop` → ejecutables y rutas de datos |
| `CdpConfig` | Puerto debug, perfil activo, directorio dedicado |
| `ChromiumProfileDiscovery` | Escanea perfiles en disco |
| `ChromiumUserProfile` (record) | Un perfil concreto |
| `ProfileSelector` | Menú interactivo en consola |

**Por qué separarlo:** lanzar Chrome es complejo (desktop files, PATH, puertos). Aislarlo evita mezclarlo con el bucle del monitor.

---

### `automata.monitor`

| Clase | Rol |
|-------|-----|
| `TabReader` (interface) | `readActiveTab()` — abstrae CDP vs X11 |
| `TabMonitor` | Poll cada 500 ms, diff, formato de log |

**Por qué la interfaz `TabReader`:** en Wayland usas `CdpTabReader`; en X11 podrías usar `X11TabReader` sin reescribir `TabMonitor`.

---

### `automata.platform.cdp`

Integración con Chrome DevTools Protocol.

| Clase | Rol |
|-------|-----|
| `CdpHttpClient` | HTTP a `/json/list`, detectar puerto activo |
| `CdpJsonParser` | Parseo manual de JSON (sin librería externa) |
| `CdpTarget` (record) | id, title, url, webSocketDebuggerUrl |
| `CdpTabReader` | Implementa `TabReader` vía CDP |
| `CdpFocusChecker` | WebSocket + `document.hasFocus()` |

**Por qué `platform`:** código específico de Chromium/Linux; no pertenece al dominio genérico `core`.

---

### `automata.platform.linux`

Alternativa X11 y utilidades de sesión.

| Clase | Rol |
|-------|-----|
| `WaylandSupport` | `isWayland()` leyendo `XDG_SESSION_TYPE` |
| `LinuxActiveWindowReader` | `xdotool` + `xprop` → ventana activa |
| `X11TabReader` | Implementa `TabReader` vía X11 |

En la versión actual, `AutomataApp` usa directamente `CdpTabReader`. Estas clases quedan para evolución o entornos X11.

---

## Flujo de dependencias (simplificado)

```
AutomataApp
  → browser.* (launcher, perfiles, CdpConfig)
  → matching.SiteMatcher
  → monitor.TabMonitor
  → platform.cdp.CdpTabReader
       → CdpHttpClient, CdpFocusChecker, CdpJsonParser
       → matching.SiteMatcher
       → core.TabContext
```

`TabMonitor` solo conoce `TabReader`, no `CdpHttpClient`. Eso es **inversión de dependencias**: el monitor depende de una abstracción, no de CDP.

---

## Decisiones de diseño

### Records en lugar de clases verbosas

`TabContext` y `CdpTarget` son datos inmutables que se pasan entre capas. Un `record` reduce boilerplate y deja claro que no mutan.

### JSON parseado a mano

`CdpJsonParser` y partes de `ChromiumProfileDiscovery` usan expresiones regulares en lugar de Gson/Jackson.

**Ventaja:** cero dependencias Maven/Gradle; el proyecto compila con `javac` solo.

**Desventaja:** JSON muy anidado o malformado puede parsearse mal; aceptable para respuestas controladas de CDP.

### Configuración estática en `CdpConfig`

`setSelectedProfile` guarda el perfil elegido en un campo `static`.

**Ventaja:** `DefaultBrowserLauncher` puede leer el perfil sin pasarlo por todos los métodos.

**Desventaje:** estado global; en una app multihilo habría que sincronizar (aquí hay un solo hilo principal).

### Poll en lugar de eventos

`TabMonitor` pregunta cada 500 ms. No hay suscripción a eventos del SO ni WebSocket permanente por pestaña.

**Ventaja:** implementación simple y robusta.

**Desventaje:** latencia máxima ~500 ms y trabajo repetido aunque no cambie nada.

---

## Cómo ampliar el proyecto (ideas)

| Objetivo | Dónde tocar |
|----------|-------------|
| Nuevo sitio (p. ej. Gmail) | Añadir valor a `Site`, reglas en `SiteMatcher` |
| Más URLs al abrir | Modificar `SiteTabs.DEFAULT_V1` |
| Soporte X11 como principal | En `AutomataApp`, elegir `X11TabReader` si `!WaylandSupport.isWayland()` |
| Log a archivo | Extender `TabMonitor.printContext` |
| GUI | Nueva capa que consuma `TabReader` sin cambiar CDP |

---

## Siguiente paso

[05-referencia-componentes.md](05-referencia-componentes.md) — referencia archivo por archivo.
