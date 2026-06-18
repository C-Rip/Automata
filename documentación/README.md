# Documentación de Automata

Guía para entender **Automata v1**: qué hace, cómo está organizado el código y qué significa cada pieza. Está pensada para alguien que está aprendiendo Java y quiere leer el proyecto con criterio, no solo ejecutarlo.

## ¿Qué es Automata?

Automata es una aplicación Java que:

1. Detecta el navegador Chromium por defecto del sistema.
2. Te deja elegir un perfil de navegador (sesiones, cookies, etc.).
3. Abre una ventana nueva con tres pestañas: WhatsApp Web, Discord y YouTube.
4. Monitoriza cuál pestaña está activa e imprime cambios en la terminal.

No envía mensajes ni controla el ratón: **observa y registra**. La integración con el navegador se hace mediante **CDP** (Chrome DevTools Protocol), un canal de depuración que Chrome expone en un puerto local.

## Índice

Lee los archivos en este orden si eres nuevo:

1. **[Introducción](01-introduccion.md)** — Propósito, requisitos y flujo general.
2. **[Glosario Java](02-glosario-java.md)** — Conceptos del lenguaje que aparecen en el código.
3. **[Funcionamiento paso a paso](03-funcionamiento.md)** — Qué ocurre desde `./run.sh` hasta el bucle de monitorización.
4. **[Arquitectura](04-arquitectura.md)** — Por qué existen los paquetes `core`, `browser`, `monitor`, `platform`, etc.
5. **[Referencia de componentes](05-referencia-componentes.md)** — Qué hace cada archivo y clase.

## Ejecución rápida

Desde la raíz de este proyecto (`Automata/`):

```bash
chmod +x run.sh
./run.sh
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
    ├── AutomataApp.java            ← Punto de entrada
    ├── core/                       ← Modelos de datos
    ├── matching/                   ← Clasificación de sitios
    ├── browser/                    ← Lanzamiento y perfiles
    ├── monitor/                    ← Bucle de observación
    └── platform/
        ├── cdp/                    ← Chrome DevTools Protocol
        └── linux/                  ← Utilidades X11/Wayland
```

## Cómo usar esta documentación

1. Ejecuta `./run.sh` y cambia de pestaña en el navegador mientras miras la terminal.
2. Abre `AutomataApp.java` y sigue el flujo de [03-funcionamiento.md](03-funcionamiento.md).
3. Consulta el [glosario](02-glosario-java.md) cuando encuentres un término desconocido.
4. Usa [05-referencia-componentes.md](05-referencia-componentes.md) como diccionario de clases.

Si algo no cuadra con el código, el código manda.
