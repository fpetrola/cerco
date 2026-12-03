# cerco hook mensaje corto — F0: resultados del experimento

- **Claude Code**: `2.1.334` (lo de abajo vale para esa versión).
- **Fecha**: 2026-12-02.
- **Montaje** (fuera del repo, descartable):
  `/tmp/claude-1000/-home-fernando-detodo-coding-cerco/061dcf90-6e0f-46f9-aa5d-e97ea70c0199/scratchpad/hook-experiment`
  - `.claude/settings.json`: `PostToolUse` (matcher `Edit|Write`) y `Stop`, los dos a `hook.sh post|stop`.
  - `hook.sh` lee el archivo `variant` y responde con `variants/<V>/post.json` / `stop.json` (exit 0) o
    `post.stderr` / `stop.stderr` (exit 2). El `Stop` bloquea una vez (`stopped.flag`); la segunda vez responde
    `stop2.json` si existe, o nada.
  - `./use E4` elige variante y resetea `A.txt` y `stopped.flag`. `./run.sh <V> <tag> <modelo> <prompt>` corre
    `claude -p` y `./analyze.sh` resume el transcript.
  - `make-variants.py` regenera `long.txt` (7.890 caracteres, `ZEBRA-42` en la línea 50), `long12.txt` (11.890,
    `ZEBRA-77` en la última) y las variantes. Cada campo lleva su token (`SYSMSG-NN` en `systemMessage`,
    `REASON-NN` en `reason`, `ZEBRA-NN`/`CTX…` en `additionalContext`, `STDERR-…` en stderr).
- **Cómo se verificó lo que recibió el modelo**: no sólo por lo que contesta el modelo. El transcript
  (`~/.claude/projects/<dir>/<session>.jsonl`) de esta versión guarda entradas `api-request-blob` con el texto que se
  le mandó a la API; `analyze.sh` busca los tokens ahí. Además, cada campo del hook queda como `attachment` con tipo
  propio (`hook_system_message`, `hook_additional_context`, `hook_blocking_error`, `hook_success`), y el
  `stream-json` emite `system/informational` y `system/notification`, que son las pistas de qué se muestra.
- Modelos: `haiku` (claude-haiku-5-5) para ver tokens, `opus` (claude-opus-5-5) para ver si **actúa**
  (E2, E4, E4b, E5). Costo total ≈ USD 0,65.

## Resultados por experimento

| # | Respuesta del hook | Qué recibió el modelo (verificado en `api-request-blob`) | ¿Actuó / continuó? | Qué sugiere el transcript sobre la pantalla |
|---|---|---|---|---|
| E0 post | exit 2, stderr = reporte de 7.900 chars | **Todo** el stderr, como `PostToolUse:Edit hook blocking error from command: [ruta/hook.sh post]: <reporte>` (`ZEBRA-10` llega) | — | `hook_blocking_error` con el reporte entero: la inundación de hoy |
| E0 stop | exit 2, stderr corto | `Stop hook feedback:\n[ruta/hook.sh stop]: <stderr>` | Sí, continuó y arregló | `notification` `stop-hook-error`: **"stop hook problem · ctrl+o to see"** |
| E1 | `systemMessage` + `additionalContext` (7.911 chars), sin `decision` | `additionalContext` **entero** (`ZEBRA-42`, línea 50) como `PostToolUse:Edit hook additional context: …`. `SYSMSG-11` **no** llega al modelo | — | `hook_system_message` + `informational` **"PostToolUse:Edit says: <systemMessage>"**; el contexto queda como `hook_additional_context` (¿se muestra? → pantalla) |
| E2 | `systemMessage` + `additionalContext` = "A.txt must end with `fixed`. Do it now", sin `decision`; el prompt sólo pide la edición | `CTX-FIX-55` llega | **Sí actúa**, con opus **y** con haiku: `A.txt` termina en `fixed` | igual que E1 |
| E3 | E1 + `decision:block` + `reason` corto | `additionalContext` entero (`ZEBRA-33`) **y** `reason` (`REASON-33`) como `PostToolUse:Edit hook blocking error from command: …`. `SYSMSG-33` no | — | **Tres** entradas: `hook_blocking_error` (el `reason`), `hook_system_message` (`informational` "says: …") y el contexto. Muy probablemente la persona ve la línea dos veces (→ pantalla) |
| E4 | `Stop`: `decision:block` + `reason` corto + `hookSpecificOutput{hookEventName:"Stop", additionalContext: 7.900 chars}` | **JSON aceptado.** `reason` (`REASON-44`) como `Stop hook feedback:` **y** `additionalContext` entero (`ZEBRA-44`) como `Stop hook additional context: …` | **Sí continúa** y arregla (`stopfix`, pedido sólo en el contexto) | `notification` **"stop hook problem · ctrl+o to see"** (igual que con exit 2) |
| E4b | `Stop`: **sólo** `hookSpecificOutput.additionalContext` corto, sin `decision` | `CTXONLY-48` como `Stop hook additional context: …` | **Sí continúa** y arregla (hallazgo no esperado) | **Sin** `notification`, sin `blocking_error`: sólo `hook_additional_context` |
| E5 | `Stop`: sólo `decision:block` + `reason` = "…full report in long.txt. Read that file whole and act on it before you stop…" | `REASON-55` | **Sí**: lee `long.txt` entero con `Read` (ve `ZEBRA-42`) y arregla. S2 funciona | `notification` "stop hook problem · ctrl+o to see" |
| E6 | `Stop` 1ª vez block; 2ª vez sólo `systemMessage` corto, exit 0 | 1ª: `REASON-66`. 2ª: `SYSMSG-66` **no** llega al modelo | Termina tras la 2ª | `hook_system_message` + `informational` "Stop says: <systemMessage>" |
| E7 | `additionalContext` de 11.890 chars | **No** llega el texto: llega `<persisted-output> Output too large (11.6KB). Full output saved to: ~/.claude/projects/…/tool-results/hook-…-additionalContext.txt` + adelanto (2.355 chars en total). El modelo tuvo que leer el archivo para ver `ZEBRA-77` | — | Confirma el tope de 10.000 y el adelanto: el recorte de D5 (9.500) hace falta |

Hechos sueltos:

- `systemMessage` **nunca** llega al modelo (ni en `PostToolUse` ni en `Stop`). Es sólo para la persona: el
  transcript lo guarda como `hook_system_message` y el stream lo emite como `informational` con el texto
  `"<Evento>[:<Tool>] says: <systemMessage>"`.
- `reason` con `decision:block` llega al modelo y se guarda como `hook_blocking_error` (en `PostToolUse` con el
  prefijo "hook blocking error from command"; en `Stop` como "Stop hook feedback:").
- Con exit 2 el modelo y la persona reciben **todo** stderr, con la ruta del comando adelante: es el problema de hoy.
- El stdin del `Stop` trae `stop_hook_active` (true en el `Stop` que sigue a un bloqueo) y `last_assistant_message`.
- Cualquier bloqueo del `Stop` (exit 2 **o** JSON `decision:block`) dispara la notificación "stop hook problem ·
  ctrl+o to see". `additionalContext` solo (E4b) no la dispara.

## Decisiones provisionales (según la tabla del plan)

| Caso | Resultado | Decisión |
|---|---|---|
| `quick` | E1 llega entero y E2 actúa (opus y haiku) | **P1**: `systemMessage` = summary + `additionalContext` = reporte (recortado a 9.500). Sin `decision`. |
| `quick`, P2 | No hace falta. Si alguna vez se usa: E3 muestra que `reason` y `systemMessage` quedan como dos entradas → en P2 omitir `systemMessage` | (sólo si P1 falla en la práctica) |
| `audit` primer rojo / rojo nuevo | E4 acepta el JSON, continúa y llega `ZEBRA-44` | **S1**: `decision:block` + `reason` = summary + `hookSpecificOutput{hookEventName:"Stop", additionalContext}` |
| `audit`, respaldo | E5 pasa | S2 queda como respaldo válido (y el `.txt` en disco lo respalda siempre) |
| `Stop` repetido | E6: termina; `systemMessage` sólo a la persona | **Sólo `systemMessage`**, como prevé D4 (falta confirmar en pantalla que se ve sólo la línea) |
| `reason` del `Stop` como "error" | Hay "stop hook problem · ctrl+o to see" | Aceptable (una línea); anotarlo en `doc/CERCO.md` §4.2 |

**Opción nueva que abre E4b** (para Fernando, no está en el plan): un `Stop` con **sólo**
`additionalContext` (más `systemMessage` = summary para la persona) también hace seguir al agente y **no** dispara
"stop hook problem". Pros: la persona no ve un "problema" en rojo, sólo la línea. Contras: no está documentado como
forma de bloquear el `Stop` (la doc habla de `decision:block`); una versión futura podría tratarlo como contexto
informativo y dejar terminar. Recomendación provisional: **quedarse con S1** (documentado, verificado) salvo que la
pantalla muestre que "stop hook problem" molesta de verdad; en ese caso, evaluar "S0" = `systemMessage` +
`additionalContext` sin `decision`, con un test de punta a punta en F5 que lo vigile.

## Lo que falta: la mirada de Fernando (pantalla, ~10 minutos)

Nada de lo de abajo cambia las decisiones del modelo; decide sólo si la pantalla queda limpia y si hay duplicados.

**Preparación** (una vez):

```sh
cd /tmp/claude-1000/-home-fernando-detodo-coding-cerco/061dcf90-6e0f-46f9-aa5d-e97ea70c0199/scratchpad/hook-experiment
```

Para cada variante: en esa terminal `./use <V>`, después `claude` (interactivo; si pregunta, confiar en la carpeta y
aceptar la edición), escribir el prompt, mirar, `/exit` (o Ctrl-D dos veces). Prompt para todas:

```
Use the Edit tool to add a line "x" to A.txt. Then say DONE.
```

| Paso | Comando | Qué mirar | Qué contestar |
|---|---|---|---|
| 1 | `./use E0` | El rojo de hoy: ¿cuántas líneas ocupa el reporte tras el Edit? ¿y el del Stop? | "E0: N líneas / se ve plegado o no" |
| 2 | `./use E1` | Tras el Edit: ¿se ve la línea `cerco RED in quick: … SYSMSG-11 …`? ¿Se ve **algo** de las 50 líneas `lorem` (aunque sea plegado, "ctrl+o")? | "E1: línea sí/no; contexto visible sí/no/plegado" |
| 3 | `./use E3` | ¿Cuántas veces aparece la línea (`REASON-33` y `SYSMSG-33`)? ¿El `reason` sale en rojo como error? | "E3: se ven ambas / sólo una; color" |
| 4 | `./use E4` | Al terminar el agente: ¿qué se ve del Stop? ¿"stop hook problem · ctrl+o to see", el `reason` (`REASON-44`), algo del contexto `lorem`? Luego, al segundo Stop, ¿se ve sólo la línea `SYSMSG-66`? (esto cubre E6) | "E4: …; E6: sólo la línea sí/no" |
| 5 (opcional) | `./use E4b` | ¿El Stop con sólo contexto se ve limpio (nada en rojo)? ¿El agente siguió y agregó `stopfix`? | "E4b: limpio sí/no" |
| 6 (opcional) | `./use E7` | ¿Qué ve la persona cuando el contexto pasa el tope? | "E7: …" |

Si querés pegar evidencia: `ctrl+o` muestra el detalle plegado; copiar a mano lo que se ve en E1/E3/E4/E6 alcanza
para el criterio de aceptación. Con eso se confirma (o se cambia) P1 / S1 / el `Stop` repetido, y se decide sobre
la opción E4b.
