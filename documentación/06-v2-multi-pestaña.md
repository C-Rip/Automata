# v2 multi-pestaña

Automata v2 monitoriza **todas las pestañas conocidas** expuestas por CDP, no solo la activa. Detecta cambios en background y eventos de ciclo de vida (apertura/cierre).

Para comparar con v1, lee [03-funcionamiento.md](03-funcionamiento.md) y el codigo intacto de `TabMonitor.java`.

---

## Comparativa v1 vs v2

| | v1 | v2 |
|--|----|----|
| Pestañas | Solo activa | WhatsApp, Discord, YouTube (filtro `Site != UNKNOWN`) |
| Eventos | `ACTIVE` | `OPEN`, `CLOSE`, `ACTIVE`, `BACKGROUND` |
| CDP | HTTP + WS foco (1 pestaña) | HTTP lista + WS foco (N pestañas filtradas) |
| Clases monitor | `TabMonitor` | `MultiTabMonitor` |
| Reader | `TabReader.readActiveTab()` | `MultiTabReader.readAllTabs()` |
| Runner | `AutomataV1Runner` | `AutomataV2Runner` |

El codigo v1 no se elimina: convive en el mismo repo para estudio.

---

## Flujo desde el menu

1. `AutomataApp.main` muestra `VersionMenu` o parsea `--v2`.
2. `AutomataV2Runner.run()` llama a `LaunchCoordinator.launchAndWaitForCdp()` (compartido con v1).
3. Crea `CdpTabReader` (implementa `MultiTabReader`) y `MultiTabMonitor`.
4. `MultiTabMonitor.runForever()` hace poll cada 500 ms.

---

## Como `readAllTabs()` obtiene las pestañas

Archivo: `src/automata/platform/cdp/CdpTabReader.java`

1. **`CdpHttpClient.listPageTargets()`** — GET a `/json/list` (una sola llamada HTTP).
2. Por cada `CdpTarget`:
   - `CdpFocusChecker.hasFocus(target)` via WebSocket + `document.hasFocus()`.
   - `SiteMatcher.match(url, title, "cdp")` para clasificar el sitio.
   - Filtrar: descartar `Site.UNKNOWN`.
   - Construir `TabContext` con `targetId` y `focused`.
3. Devolver `List<TabContext>`.

**Nota de rendimiento:** con 3 pestañas conocidas, hasta 3 WebSockets por ciclo (500 ms) es aceptable en v2 intermedia. Una v3 futura podria cachear foco o mantener sesiones WebSocket persistentes.

---

## Logica de diff en `MultiTabMonitor`

Estado interno: `Map<String, TabContext> lastByTargetId` keyed por `targetId` CDP.

Cada poll:

1. `current = readAllTabs()` indexado por `targetId`.
2. **Primera iteracion:** log `OPEN` o `ACTIVE` para cada pestaña conocida.
3. **CLOSE:** `targetId` en last pero no en current.
4. **OPEN:** `targetId` en current pero no en last.
5. **ACTIVE / BACKGROUND:** mismo `targetId`, cambio en `focused`, url o titulo:
   - `focused == true` → evento `ACTIVE`
   - `focused == false` → evento `BACKGROUND`

---

## Formato de log v2

```
[14:30:01] ACTIVE     | WHATSAPP | url=https://web.whatsapp.com | title=WhatsApp
[14:30:08] BACKGROUND | DISCORD  | url=https://discord.com/... | title=(2) general - Discord
[14:30:12] ACTIVE     | YOUTUBE  | url=... | title=Video - YouTube
[14:30:20] CLOSE      | YOUTUBE  | url=... | title=YouTube
```

---

## Diagrama de secuencia (monitor v2)

```mermaid
sequenceDiagram
    participant TM as MultiTabMonitor
    participant TR as CdpTabReader
    participant HTTP as CdpHttpClient
    participant WS as CdpFocusChecker
    participant SM as SiteMatcher

    loop cada 500 ms
        TM->>TR: readAllTabs()
        TR->>HTTP: listPageTargets()
        HTTP-->>TR: List CdpTarget
        loop por cada target conocido
            TR->>WS: hasFocus(target)
            WS-->>TR: true/false
            TR->>SM: match(url, title, cdp)
            SM-->>TR: TabContext base
        end
        TR-->>TM: List TabContext
        TM->>TM: diff vs lastByTargetId
        alt cambio detectado
            TM->>TM: printContext(OPEN/CLOSE/ACTIVE/BACKGROUND)
        end
    end
```

---

## Modelo ampliado: `TabContext` y `TabEvent`

`TabContext` incluye campos adicionales para v2:

| Campo | Uso v2 |
|-------|--------|
| `targetId` | Identificador CDP estable mientras la pestaña existe |
| `focused` | Si la pestaña tiene foco en Chrome |

Constructores auxiliares sin esos campos delegan a `targetId=""` y `focused=false` para compatibilidad con v1.

`TabEvent` enum: `OPEN`, `CLOSE`, `ACTIVE`, `BACKGROUND`.

---

## Limitaciones v2 intermedia

- Solo metadatos CDP (url/titulo); no DOM ni contadores de no leidos.
- Chrome puede retrasar actualizacion de titulo en background.
- Solo sitios clasificados por `SiteMatcher`; pestañas desconocidas se ignoran.
- X11 no soportado en v2 (CDP obligatorio, igual que v1 en Wayland).

---

## Siguiente paso

Compara con [04-arquitectura.md](04-arquitectura.md) para ver como encajan los paquetes `v1/`, `v2/` y las capas compartidas.
