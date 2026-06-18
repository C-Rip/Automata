# Funcionamiento paso a paso

Este documento describe qué ocurre desde que ejecutas `./run.sh` hasta que el monitor imprime cambios en terminal.

---

## Fase 0: `run.sh`

El script Bash no es Java, pero es la entrada habitual del proyecto.

1. **Verifica dependencias:** `javac`, `java`, `xdotool`, `xdg-settings`, `xdg-open`, `xprop`.
2. **Instala faltantes** en Debian/Ubuntu vía `apt-get` (pide `sudo`).
3. **Compila** todos los `.java` de `src/` hacia `out/`.
4. **Ejecuta** `java -cp out automata.AutomataApp`.

Compilación manual equivalente:

```bash
mkdir -p out
find src -name '*.java' -print0 | xargs -0 javac -d out
java -cp out automata.AutomataApp
```

---

## Fase 1: Arranque de `AutomataApp.main`

Archivo: `src/automata/AutomataApp.java`

### 1.1 URLs y matcher

```java
String[] urls = SiteTabs.DEFAULT_V1;
SiteMatcher siteMatcher = new SiteMatcher();
```

- `DEFAULT_V1` son las tres URLs fijas (WhatsApp, Discord, YouTube).
- `SiteMatcher` clasificará URL/título en `Site.WHATSAPP`, `DISCORD`, etc.

### 1.2 Descubrimiento y selección de perfil

```java
List<ChromiumUserProfile> profiles = ChromiumProfileDiscovery.discoverForDefaultBrowser();
ChromiumUserProfile selectedProfile = ProfileSelector.select(profiles);
CdpConfig.setSelectedProfile(selectedProfile);
```

- Lee el navegador por defecto con `xdg-settings get default-web-browser`.
- Lista carpetas de perfil en el directorio de datos del navegador (p. ej. `~/.config/google-chrome`).
- Añade el perfil dedicado de Automata si no estaba ya.
- Muestra menú numerado; Enter = opción 1.

### 1.3 Lanzamiento del navegador

```java
BrowserLauncher launcher = new DefaultBrowserLauncher();
LaunchResult launchResult = launcher.openDefaultWindowWithTabs(urls);
```

`DefaultBrowserLauncher` intenta en orden:

1. Si ya hay CDP activo (puerto 9222–9232), abrir ventana nueva en esa instancia.
2. Detectar `.desktop` del navegador por defecto.
3. Buscar ejecutable (`google-chrome`, `brave-browser`, …).
4. Construir comando con flags Chromium:
   - `--user-data-dir=...`
   - `--profile-directory=...`
   - `--remote-debugging-port=9222` (o siguiente libre)
   - `--remote-allow-origins=*`
   - `--new-window`
   - Las tres URLs

Si falla, termina con error (en Wayland ya no usa `xdg-open` como fallback).

### 1.4 Comprobación de CDP

```java
if (!launchResult.hasDebugPort()) { System.exit(1); }
if (!waitForCdp(launchResult.debugPort())) { System.exit(1); }
```

`waitForCdp` reintenta hasta 20 veces (500 ms entre intentos) llamando a `http://127.0.0.1:PUERTO/json/list`. Si Chrome 136+ bloquea CDP en el perfil elegido, aquí fallará.

### 1.5 Monitor

```java
TabReader tabReader = new CdpTabReader(launchResult.debugPort(), siteMatcher);
TabMonitor monitor = new TabMonitor(tabReader, "CDP (Chrome DevTools Protocol)");
monitor.printBanner(...);
monitor.runForever();
```

---

## Fase 2: Una iteración del monitor

Archivo: `src/automata/monitor/TabMonitor.java`

Cada **500 ms**:

1. `tabReader.readActiveTab()` → `Optional<TabContext>`.
2. Si está vacío, no hace nada.
3. Compara con `lastContext`: ¿cambió sitio, título, URL o si es ventana de navegador?
4. Si cambió, imprime una línea con hora, sitio, url/título.

El bucle termina con `Ctrl+C` (interrupción del hilo o cierre de JVM).

---

## Fase 3: Cómo `CdpTabReader` obtiene la pestaña activa

Archivo: `src/automata/platform/cdp/CdpTabReader.java`

1. **`CdpHttpClient.listPageTargets()`** — GET a `/json/list`, parsea JSON con `CdpJsonParser`.
2. Filtra entradas de tipo `"page"` (pestañas reales).
3. Para cada pestaña, **`CdpFocusChecker.hasFocus(target)`**:
   - Abre WebSocket a `webSocketDebuggerUrl`.
   - Envía `Runtime.evaluate` con `document.hasFocus()`.
   - Parsea `"value": true|false`.
4. Devuelve la primera pestaña con foco; si ninguna responde, la primera de la lista.
5. **`SiteMatcher.match(url, title, "cdp")`** construye el `TabContext`.

---

## Fase 4: Clasificación del sitio

Archivo: `src/automata/matching/SiteMatcher.java`

Orden de decisión:

1. **Por URL:** contiene `web.whatsapp.com`, `discord.com`, `youtube.com`, etc.
2. **Por título:** contiene "whatsapp", "discord", "youtube" (minúsculas).
3. Si nada coincide → `Site.UNKNOWN`.

También decide si la ventana es de navegador mirando la clase WM (`Google-chrome`, `Firefox`, …) o si la clase es `"cdp"` (caso CDP).

---

## Diagrama de secuencia (monitor)

```mermaid
sequenceDiagram
    participant TM as TabMonitor
    participant TR as CdpTabReader
    participant HTTP as CdpHttpClient
    participant WS as CdpFocusChecker
    participant SM as SiteMatcher

    loop cada 500 ms
        TM->>TR: readActiveTab()
        TR->>HTTP: listPageTargets()
        HTTP-->>TR: List CdpTarget
        loop por cada target
            TR->>WS: hasFocus(target)
            WS-->>TR: true/false
        end
        TR->>SM: match(url, title, "cdp")
        SM-->>TR: TabContext
        TR-->>TM: Optional TabContext
        alt cambió respecto a anterior
            TM->>TM: printContext()
        end
    end
```

---

## Constantes importantes

| Constante | Valor | Ubicación |
|-----------|-------|-----------|
| URLs por defecto | WhatsApp, Discord, YouTube | `SiteTabs.DEFAULT_V1` |
| Intervalo de poll | 500 ms | `TabMonitor.POLL_INTERVAL_MS` |
| Puerto CDP base | 9222 | `CdpConfig.DEFAULT_DEBUG_PORT` |
| Rango puertos CDP | 9222–9232 | `CdpConfig.MAX_DEBUG_PORT` |
| Reintentos CDP | 20 × 500 ms | `AutomataApp` |
| Perfil dedicado | `~/.local/share/automata/chrome-profile` | `CdpConfig` |

---

## Qué hacer si algo falla

| Síntoma | Causa probable | Acción |
|---------|----------------|--------|
| CDP no respondió | Chrome 136+ bloquea perfil habitual | Elegir perfil dedicado Automata |
| Error al abrir navegador | Ejecutable no encontrado | Comprobar navegador por defecto con `xdg-settings` |
| No imprime cambios | Pestaña sin foco o CDP en otra instancia | Cerrar Chrome y relanzar `./run.sh` |
| `(non_browser)` al cambiar a otra app | Comportamiento esperado | Solo registra ventanas fuera del navegador |

---

## Siguiente paso

[04-arquitectura.md](04-arquitectura.md) — por qué el código está repartido en esos paquetes.
