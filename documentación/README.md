# Documentación de Automata

Guía para entender **Automata**: qué hace, cómo está organizado el código y qué significa cada pieza. Está pensada para alguien que está aprendiendo Java y quiere leer el proyecto con criterio, no solo ejecutarlo.

## ¿Qué es Automata?

Automata es una aplicación Java que:

1. Detecta el navegador Chromium por defecto del sistema.
2. Te deja elegir un perfil de navegador (sesiones, cookies, etc.).
3. Abre una ventana nueva con tres pestañas: WhatsApp Web, Discord y YouTube.
4. Monitoriza pestañas e imprime cambios en la terminal.

No envía mensajes ni controla el ratón: **observa y registra**. La integración con el navegador se hace mediante **CDP** (Chrome DevTools Protocol), un canal de depuración que Chrome expone en un puerto local.

Hay **dos versiones** en el mismo repositorio:

- **v1** — solo la pestaña activa (`TabMonitor`, logs `ACTIVE`).
- **v2** — multi-pestaña con eventos `OPEN`, `CLOSE`, `ACTIVE`, `BACKGROUND` en sitios conocidos (`MultiTabMonitor`).

El menú al arrancar (`VersionMenu`) permite elegir cuál ejecutar sin borrar el código de la otra.

## Índice

Lee los archivos en este orden si eres nuevo:

1. **[Introducción](01-introduccion.md)** — Propósito, requisitos y flujo general.
2. **[Glosario Java](02-glosario-java.md)** — Conceptos del lenguaje que aparecen en el código.
3. **[Funcionamiento paso a paso](03-funcionamiento.md)** — Qué ocurre desde `./run.sh` hasta el bucle de monitorización (v1).
4. **[Arquitectura](04-arquitectura.md)** — Por qué existen los paquetes `core`, `browser`, `monitor`, `platform`, `v1`, `v2`, etc.
5. **[Referencia de componentes](05-referencia-componentes.md)** — Qué hace cada archivo y clase.
6. **[v2 multi-pestaña](06-v2-multi-pestaña.md)** — Flujo v2, diff, filtro y comparativa con v1.

## Ejecución rápida

Desde la raíz de este proyecto (`Automata/`):

```bash
chmod +x run.sh
./run.sh          # menu interactivo
./run.sh --v1     # v1 directo
./run.sh --v2     # v2 directo
```

Detén el monitor con `Ctrl+C`.

## Estructura del proyecto

```
Automata/
├── documentación/                  ← Estás aquí (guía de aprendizaje)
├── run.sh                          ← Verifica deps, compila y ejecuta
├── README.md                       ← Guía técnica breve
├── out/                            ← Bytecode compilado (generado)
└── src/automata/
    ├── AutomataApp.java            ← Punto de entrada (menu + router)
    ├── VersionMenu.java
    ├── LaunchCoordinator.java
    ├── v1/AutomataV1Runner.java    ← Orquestacion v1
    ├── v2/AutomataV2Runner.java    ← Orquestacion v2
    ├── core/                       ← Modelos de datos
    ├── matching/                   ← Clasificación de sitios
    ├── browser/                    ← Lanzamiento y perfiles
    ├── monitor/                    ← Bucle de observación
    └── platform/
        ├── cdp/                    ← Chrome DevTools Protocol
        └── linux/                  ← Utilidades X11/Wayland
```

## Cómo usar esta documentación

1. Ejecuta `./run.sh`, elige v1 o v2, y cambia de pestaña mientras miras la terminal.
2. Abre `AutomataApp.java` y sigue el flujo de [03-funcionamiento.md](03-funcionamiento.md) (v1) o [06-v2-multi-pestaña.md](06-v2-multi-pestaña.md) (v2).
3. Consulta el [glosario](02-glosario-java.md) cuando encuentres un término desconocido.
4. Usa [05-referencia-componentes.md](05-referencia-componentes.md) como diccionario de clases.

Si algo no cuadra con el código, el código manda.
