# Glosario de conceptos Java (Automata)

Términos que aparecen en el código de Automata, de básicos a avanzados.

---

## Fundamentos

### Clase (`class`)

Plantilla con datos y métodos. `AutomataApp` es la clase principal; `TabMonitor` gestiona el bucle de observación.

### Método `public static void main(String[] args)`

Punto de entrada: la JVM ejecuta `AutomataApp.main` al arrancar la aplicación.

### Paquete (`package`)

Organiza clases en carpetas lógicas. Ejemplo: `package automata.browser;` → archivo en `src/automata/browser/`.

### Import

Incluye clases de otros paquetes:

```java
import automata.monitor.TabMonitor;
```

---

## Tipos usados en Automata

### `String` y `String[]`

Texto y arrays de texto. `SiteTabs.DEFAULT_V1` es un `String[]` con las tres URLs por defecto.

### `enum`

Constantes con nombre. `Site` define `WHATSAPP`, `DISCORD`, `YOUTUBE`, `UNKNOWN`.

### `record` (Java 16+)

Clase compacta e inmutable con getters automáticos (`site()`, `url()`, etc.):

- `TabContext` — contexto de una pestaña detectada
- `CdpTarget` — pestaña vista por CDP
- `ChromiumUserProfile` — perfil de navegador
- `BrowserLauncher.LaunchResult` — resultado de abrir el navegador

### `List<T>`

Lista ordenada. `ChromiumProfileDiscovery` devuelve `List<ChromiumUserProfile>`.

### `Optional<T>`

Valor que puede estar ausente sin usar `null`:

```java
Optional<TabContext> ctx = tabReader.readActiveTab();
if (ctx.isEmpty()) return;
```

---

## Orientación a objetos

### Interfaz (`interface`)

Contrato de métodos. Implementaciones distintas, mismo uso:

| Interfaz | Implementación principal | Para qué |
|----------|-------------------------|----------|
| `TabReader` | `CdpTabReader` | Leer pestaña activa |
| `BrowserLauncher` | `DefaultBrowserLauncher` | Abrir navegador con URLs |

**Por qué:** `TabMonitor` no sabe si lee vía CDP o X11; solo llama a `readActiveTab()`.

### `implements` y `@Override`

La clase concreta cumple el contrato y marca métodos que sobrescriben la interfaz.

### Clase `final` con constructor privado

Impide instanciar utilidades estáticas: `SiteTabs`, `CdpConfig`, `CdpJsonParser`. Solo métodos y constantes.

---

## APIs de Java en Automata

### `ProcessBuilder`

Ejecuta programas externos (`google-chrome`, `xdg-settings`, `xdotool`). Automata lanza el navegador y consulta el navegador por defecto del sistema.

### `HttpClient` (Java 11+)

Cliente HTTP para CDP: `GET http://127.0.0.1:9222/json/list` devuelve JSON con pestañas abiertas.

### `WebSocket`

Canal bidireccional. `CdpFocusChecker` abre un WebSocket a una pestaña y ejecuta `document.hasFocus()` para saber si está enfocada.

### `Path`, `Files`

API moderna de archivos (`java.nio.file`). Lee perfiles en `~/.config/google-chrome`, crea el directorio del perfil dedicado, etc.

### `Instant`, `DateTimeFormatter`

Marca de tiempo en `TabContext.detectedAt()` y formato `HH:mm:ss` en los logs.

### `Thread.sleep` e `InterruptedException`

Pausas controladas: esperar CDP, intervalo de poll (500 ms). Si interrumpen el hilo, se restaura el flag con `Thread.currentThread().interrupt()`.

### `Runtime.addShutdownHook`

Mensaje al cerrar con Ctrl+C: `[Automata] Monitor detenido.`

### `System.out` / `System.err`

Salida estándar (logs) y errores (fallos de CDP, perfil, etc.).

---

## Patrones en el código

### Separación por capas

| Paquete | Responsabilidad |
|---------|-----------------|
| `core` | Datos puros (`Site`, `TabContext`) |
| `matching` | Traducir URL/título → `Site` |
| `browser` | Abrir navegador, perfiles, CDP config |
| `monitor` | Bucle y formato de log |
| `platform.cdp` | HTTP/WebSocket con Chrome |
| `platform.linux` | X11, Wayland (alternativa/futuro) |

### Inyección por constructor

```java
public TabMonitor(TabReader tabReader, String detectionMode) {
    this.tabReader = tabReader;
}
```

Las dependencias entran desde fuera; facilita cambiar implementaciones.

### Polling

Consultar repetidamente cada 500 ms si cambió la pestaña activa. Simple; no es event-driven.

---

## Conceptos del entorno (no Java, pero necesarios)

### CDP (Chrome DevTools Protocol)

Protocolo de depuración de Chromium. Con `--remote-debugging-port=9222`, Chrome expone pestañas, URLs y WebSockets en localhost.

### Wayland vs X11

Protocolos de ventanas en Linux. Wayland restringe herramientas como `xdotool`; Automata usa CDP en Wayland. El código incluye `X11TabReader` como camino alternativo.

### Perfil de navegador

Carpeta con cookies y sesiones. Automata puede usar tu perfil habitual o uno dedicado en `~/.local/share/automata/chrome-profile`.

---

## Errores frecuentes al leer el código

| Confusión | Aclaración |
|-----------|------------|
| `record` vs `class` | `record` es para datos inmutables; la lógica va en otras clases |
| `Optional.get()` sin comprobar | Usa `isEmpty()` antes |
| Paquete vs carpeta | Deben coincidir: `automata.core` → `src/automata/core/` |
| CDP vs DevTools del navegador | Mismo protocolo; Automata habla por HTTP local, no abre F12 |

---

## Siguiente paso

[03-funcionamiento.md](03-funcionamiento.md) — recorrido línea a línea del arranque.
