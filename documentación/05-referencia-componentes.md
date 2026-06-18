# Referencia de componentes

Diccionario de cada archivo relevante de Automata: **qué hace**, **por qué existe** y **detalles útiles** para quien lee el código.

---

## Raíz del proyecto

### `run.sh`

Script Bash de arranque.

- Verifica e instala dependencias del sistema (`default-jdk`, `xdotool`, `xdg-utils`, `x11-utils`).
- Compila con `javac -d out` todos los `.java` bajo `src/`.
- Ejecuta `java -cp out automata.AutomataApp`.

**Por qué existe:** un solo comando para compilar y correr sin Maven/Gradle.

### `README.md`

Guía técnica breve en la raíz del proyecto (requisitos, ejecución, limitaciones v1).

### `documentación/`

Guía de aprendizaje ampliada para quien lee el código por primera vez. Empieza por [README.md](README.md) de esta carpeta.

---

## `automata.AutomataApp`

**Qué hace:** orquesta el programa completo.

| Paso | Código / componente |
|------|---------------------|
| URLs | `SiteTabs.DEFAULT_V1` |
| Perfil | `ChromiumProfileDiscovery` → `ProfileSelector` → `CdpConfig.setSelectedProfile` |
| Navegador | `DefaultBrowserLauncher.openDefaultWindowWithTabs` |
| Espera CDP | `waitForCdp` con `CdpHttpClient.isReady()` |
| Monitor | `CdpTabReader` + `TabMonitor.runForever()` |

**Constantes:** `CDP_READY_ATTEMPTS = 20`, `CDP_READY_DELAY_MS = 500`.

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

Constructor auxiliar sin URL (cadena vacía por defecto) para lectores X11.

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

Centraliza URLs para no repetirlas en `AutomataApp` y el banner.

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

### `TabMonitor.java`

- `POLL_INTERVAL_MS = 500`
- `printBanner(...)`: información inicial en terminal
- `runForever()`: bucle + `shutdownHook`
- `shouldLog(...)`: compara con `lastContext`
- `printContext(...)`: formato `[HH:mm:ss] ACTIVE | SITE | ...`

Sufijos especiales: `(non_browser)`, `(browser_unknown_site)`.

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

Implementa `TabReader`:

1. Lista targets HTTP.
2. Busca el que tiene foco (`CdpFocusChecker`).
3. Fallback: primer target de la lista.
4. `SiteMatcher.match` con clase `"cdp"`.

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

**Nota:** no está conectado en `AutomataApp` en v1; código preparado para X11.

---

## Tabla resumen rápida

| Archivo | Una línea |
|---------|-----------|
| `AutomataApp` | Main: perfil → navegador → CDP → monitor |
| `Site` | Enum de sitios |
| `TabContext` | Dato de una lectura |
| `SiteMatcher` | URL/título → Site |
| `SiteTabs` | URLs por defecto |
| `BrowserLauncher` | Interfaz abrir navegador |
| `DefaultBrowserLauncher` | Lanza Chrome con CDP |
| `BrowserProfiles` | Mapa navegadores Linux |
| `CdpConfig` | Puertos y perfil activo |
| `ChromiumProfileDiscovery` | Lista perfiles en disco |
| `ChromiumUserProfile` | Un perfil |
| `ProfileSelector` | Menú consola |
| `TabReader` | Interfaz leer pestaña |
| `TabMonitor` | Bucle y logs |
| `CdpHttpClient` | HTTP a CDP |
| `CdpJsonParser` | JSON → targets |
| `CdpTarget` | Pestaña CDP |
| `CdpTabReader` | TabReader vía CDP |
| `CdpFocusChecker` | Foco vía WebSocket |
| `WaylandSupport` | Detecta Wayland |
| `LinuxActiveWindowReader` | Ventana activa X11 |
| `X11TabReader` | TabReader vía X11 |

---

## Volver al índice

[README.md](README.md)
