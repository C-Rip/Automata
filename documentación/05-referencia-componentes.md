# Referencia de componentes

Diccionario de cada archivo relevante de Automata: **qué hace**, **por qué existe** y **detalles útiles** para quien lee el código.

---

## Raíz del proyecto

### `run.sh`

Script Bash de arranque.

- Verifica e instala dependencias del sistema (`default-jdk`, `xdotool`, `xdg-utils`, `x11-utils`).
- Compila con `javac -d out` todos los `.java` bajo `src/`.
- Ejecuta `java -cp out automata.AutomataApp "$@"` (reenvia args como `--v1`/`--v2`).

**Por qué existe:** un solo comando para compilar y correr sin Maven/Gradle.

### `README.md`

Guía técnica breve en la raíz del proyecto (requisitos, versiones v1/v2, ejecución).

### `documentación/`

Guía de aprendizaje ampliada para quien lee el código por primera vez. Empieza por [README.md](README.md) de esta carpeta.

---

## `automata.AutomataApp`

**Qué hace:** punto de entrada. Muestra menu de versiones o parsea `--v1`/`--v2`/`--help`, y delega en el runner correspondiente.

| Paso | Código / componente |
|------|---------------------|
| Args | `VersionMenu.parseArgs(args)` |
| Menu | `VersionMenu.prompt()` si no hay args |
| v1 | `AutomataV1Runner.run()` |
| v2 | `AutomataV2Runner.run()` |

---

## `automata.VersionMenu`

**Qué hace:** menu interactivo y parseo de argumentos CLI.

- Opciones: `1` (v1), `2` (v2), `q` (salir).
- Args: `--v1`, `--v2`, `--help`.

---

## `automata.LaunchCoordinator` y `LaunchSession`

**Qué hace:** secuencia compartida de arranque (extraida del antiguo `AutomataApp`).

| Paso | Componente |
|------|------------|
| Perfil | `ChromiumProfileDiscovery` → `ProfileSelector` → `CdpConfig` |
| Navegador | `DefaultBrowserLauncher.openDefaultWindowWithTabs` |
| Espera CDP | `waitForCdp` (20 intentos × 500 ms) |

Devuelve `LaunchSession(browserName, urls, debugPort, selectedProfile)`.

---

## `automata.v1.AutomataV1Runner`

**Qué hace:** orquestacion v1 (comportamiento original intacto).

`LaunchCoordinator` → `CdpTabReader` + `TabMonitor.runForever()`.

---

## `automata.v2.AutomataV2Runner`

**Qué hace:** orquestacion v2 multi-pestaña.

`LaunchCoordinator` → `CdpTabReader.readAllTabs()` + `MultiTabMonitor.runForever()`.

---

## Paquete `automata.core`

### `Site.java` (enum)

Valores: `WHATSAPP`, `DISCORD`, `YOUTUBE`, `UNKNOWN`.

Identificador de negocio para logs y comparaciones. No guarda URLs ni títulos.

### `TabContext.java` (record)

Campos:

| Campo | Tipo | Significado |
|-------|------|-------------|
| `site` | `Site` | Sitio clasificado |
| `windowTitle` | `String` | Título de pestaña/ventana |
| `windowClass` | `String` | Clase WM o `"cdp"` |
| `url` | `String` | URL si CDP la proporciona |
| `browserWindow` | `boolean` | ¿Parece navegador? |
| `detectedAt` | `Instant` | Momento de detección |
| `targetId` | `String` | ID CDP (v2; vacio en v1/X11) |
| `focused` | `boolean` | Si la pestaña tiene foco (v2) |

Constructores auxiliares sin URL ni targetId delegan defaults (`""`, `false`).

### `TabEvent.java` (enum)

Valores v2: `OPEN`, `CLOSE`, `ACTIVE`, `BACKGROUND`.

---

## Paquete `automata.matching`

### `SiteMatcher.java`

**Métodos principales:**

- `match(url, title, windowClass)` → `TabContext`
- `classify(url, title)` → `Site`
- `isBrowserWindow(windowClass)` → `boolean`

**Reglas URL (fragmentos):**

- WhatsApp: `web.whatsapp.com`, `whatsapp.com`
- Discord: `discord.com`, `discordapp.com`
- YouTube: `youtube.com`, `youtu.be`

**Reglas título:** misma lógica por palabra clave en minúsculas.

**Clases de navegador conocidas:** Firefox, Chrome, Chromium, Brave, Edge, etc.

---

## Paquete `automata.browser`

### `SiteTabs.java`

Clase `final` no instanciable. Expone:

```java
public static final String[] DEFAULT_V1 = {
    "https://web.whatsapp.com",
    "https://discord.com/app",
    "https://www.youtube.com"
};
```

Centraliza URLs para no repetirlas en `LaunchCoordinator` y los banners.

### `BrowserLauncher.java` (interface)

```java
LaunchResult openDefaultWindowWithTabs(String[] urls);
```

**`LaunchResult` (record interno):** `success`, `browserName`, `message`, `debugPort`. Método `hasDebugPort()` si `debugPort > 0`.

### `DefaultBrowserLauncher.java`

Implementación principal. Responsabilidades:

1. Reutilizar instancia Chrome con CDP ya activo.
2. Leer navegador por defecto (`xdg-settings`).
3. Resolver `.desktop` → línea `Exec=` → binario.
4. Montar comando con flags de perfil y depuración remota.
5. `ProcessBuilder.start()` y comprobar que el proceso sigue vivo.

Métodos privados destacados: `buildCommand`, `appendChromiumDebugFlags`, `appendAutomataProfileFlags`, `resolveExecFromDesktopFile`.

### `BrowserProfiles.java`

Mapas estáticos:

- `DESKTOP_PROFILES`: id `.desktop` → nombre, tipo (FIREFOX/CHROMIUM), ejecutables posibles.
- `USER_DATA_RELATIVE_DIRS`: id → ruta relativa al home (p. ej. `.config/google-chrome`).

Métodos: `profileForDesktopId`, `userDataDirForDesktopId`.

### `CdpConfig.java`

Configuración CDP y perfil activo (estado `static`).

| Miembro | Uso |
|---------|-----|
| `DEFAULT_DEBUG_PORT` / `MAX_DEBUG_PORT` | Rango 9222–9232 |
| `setSelectedProfile` / `selectedProfile` | Perfil elegido al inicio |
| `activeUserDataDir` / `activeProfileDirectory` | Flags `--user-data-dir` y `--profile-directory` |
| `automataChromeUserDataDir` | Perfil dedicado Automata |
| `resolveFreeDebugPort` | Primer puerto libre con `ServerSocket` |
| `ensureProfileDir` | Crea directorio del perfil dedicado si aplica |

### `ChromiumProfileDiscovery.java`

- `discoverForDefaultBrowser()`: perfiles del navegador por defecto + perfil Automata.
- `discoverInUserDataDir(Path)`: subcarpetas con archivo `Preferences`.
- `readProfileNamesFromLocalState`: lee nombres legibles del JSON `Local State`.
- `automataDedicatedProfile()`: perfil recomendado para CDP.

Filtra carpetas de sistema (`ShaderCache`, `Guest Profile`, etc.).

### `ChromiumUserProfile.java` (record)

`userDataDir`, `profileDirectory`, `displayName`, `dedicatedAutomataProfile`.

`summaryLine()` formatea línea para menú y logs.

### `ProfileSelector.java`

Menú interactivo en consola. Enter = opción 1. Avisa si eliges perfil no dedicado (riesgo Chrome 136+).

---

## Paquete `automata.monitor`

### `TabReader.java` (interface)

Un método: `Optional<TabContext> readActiveTab()`.

Contrato que desacopla el monitor de CDP/X11.

### `TabMonitor.java` (v1, sin cambios)

- `POLL_INTERVAL_MS = 500`
- `printBanner(...)`: información inicial en terminal
- `runForever()`: bucle + `shutdownHook`
- `shouldLog(...)`: compara con `lastContext`
- `printContext(...)`: formato `[HH:mm:ss] ACTIVE | SITE | ...`

Sufijos especiales: `(non_browser)`, `(browser_unknown_site)`.

### `MultiTabReader.java` (interface, v2)

Un método: `List<TabContext> readAllTabs()`.

Contrato para lectura multi-pestaña. Implementado por `CdpTabReader`.

### `MultiTabMonitor.java` (v2)

- `POLL_INTERVAL_MS = 500`
- Estado: `Map<String, TabContext> lastByTargetId`
- Diff por ciclo: OPEN, CLOSE, ACTIVE, BACKGROUND
- Filtro aplicado en reader (solo sitios conocidos)
- `printContext(...)`: formato `[HH:mm:ss] EVENT | SITE | url=... | title=...`

---

## Paquete `automata.platform.cdp`

### `CdpHttpClient.java`

- `isReady()`: intenta `listPageTargets()`
- `listPageTargets()`: GET `/json/list`
- `findActivePort()`: escanea 9222–9232

Usa `java.net.http.HttpClient` con timeout 2 s.

### `CdpJsonParser.java`

Parsea array JSON de targets sin librería externa. Solo acepta objetos con `"type":"page"` y `webSocketDebuggerUrl` no vacío.

Patrones regex: `type`, `title`, `url`, `id`, `webSocketDebuggerUrl`.

### `CdpTarget.java` (record)

Datos de una pestaña CDP: `id`, `title`, `url`, `webSocketDebuggerUrl`.

### `CdpTabReader.java`

Implementa `TabReader` y `MultiTabReader`:

**v1 — `readActiveTab()`:**
1. Lista targets HTTP.
2. Busca el que tiene foco (`CdpFocusChecker`).
3. Fallback: primer target de la lista.
4. `SiteMatcher.match` con clase `"cdp"`.

**v2 — `readAllTabs()`:**
1. Lista targets HTTP (una llamada).
2. Por cada target: focus check + match + filtro `Site != UNKNOWN`.
3. Devuelve `TabContext` con `targetId` y `focused`.

### `CdpFocusChecker.java`

Abre WebSocket, envía:

```json
{"id":1,"method":"Runtime.evaluate","params":{"expression":"document.hasFocus()","returnByValue":true}}
```

Espera respuesta 2 s, parsea `"value": true|false`.

---

## Paquete `automata.platform.linux`

### `WaylandSupport.java`

`isWayland()` comprueba `XDG_SESSION_TYPE=wayland`.

### `LinuxActiveWindowReader.java`

Usa `xdotool getactivewindow`, `getwindowname`, `xprop WM_CLASS`.

Devuelve `WindowInfo(title, windowClass)`.

### `X11TabReader.java`

Implementa `TabReader` combinando `LinuxActiveWindowReader` + `SiteMatcher` (sin URL, solo título/clase).

**Nota:** no conectado en los runners v1/v2; codigo preparado para X11.

---

## Tabla resumen rápida

| Archivo | Una línea |
|---------|-----------|
| `AutomataApp` | Main: menu + router de versiones |
| `VersionMenu` | Menu interactivo y args CLI |
| `LaunchCoordinator` | Arranque compartido v1/v2 |
| `AutomataV1Runner` | Orquestacion v1 |
| `AutomataV2Runner` | Orquestacion v2 |
| `Site` | Enum de sitios |
| `TabContext` | Dato de una lectura |
| `TabEvent` | Enum eventos v2 |
| `SiteMatcher` | URL/título → Site |
| `SiteTabs` | URLs por defecto |
| `BrowserLauncher` | Interfaz abrir navegador |
| `DefaultBrowserLauncher` | Lanza Chrome con CDP |
| `BrowserProfiles` | Mapa navegadores Linux |
| `CdpConfig` | Puertos y perfil activo |
| `ChromiumProfileDiscovery` | Lista perfiles en disco |
| `ChromiumUserProfile` | Un perfil |
| `ProfileSelector` | Menú consola |
| `TabReader` | Interfaz leer pestaña (v1) |
| `MultiTabReader` | Interfaz leer todas las pestañas (v2) |
| `TabMonitor` | Bucle y logs v1 |
| `MultiTabMonitor` | Bucle diff multi-pestaña v2 |
| `CdpHttpClient` | HTTP a CDP |
| `CdpJsonParser` | JSON → targets |
| `CdpTarget` | Pestaña CDP |
| `CdpTabReader` | TabReader + MultiTabReader vía CDP |
| `CdpFocusChecker` | Foco vía WebSocket |
| `WaylandSupport` | Detecta Wayland |
| `LinuxActiveWindowReader` | Ventana activa X11 |
| `X11TabReader` | TabReader vía X11 |

---

## Volver al índice

[README.md](README.md)
