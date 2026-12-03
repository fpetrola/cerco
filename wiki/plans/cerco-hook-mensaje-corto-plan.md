# cerco: el hook rojo dice una línea a la persona y el reporte entero al agente — plan por fases

- **Base**: `main` en `940ffb9` (cerco 0.35.0 sin publicar), árbol limpio.
- **Rutas**: relativas a `src/main/java/com/fpetrola/cerco/` salvo que digan `src/test/...`, `doc/...` o `wiki/...`.
- **Ejecución**: una fase por sesión de mad-hatter (TDD: test primero, después el código mínimo), revisada por
  queen-of-hearts, cerrada con un commit que hace Fernando. Cada fase deja su archivo de cierre
  `wiki/plans/cerco-hook-mensaje-corto-fase-NN.md`. La F0 es un experimento: no toca el repo.
- **Estilo**: el del refactor OOP (`wiki/plans/cerco-oop-refactor-complete.md`): valores con nombre en vez de strings
  sueltos, un objeto por decisión, rutas sólo en `Layout`, IO sólo en `io`. `rules/SelfCheckTest` verde (archivo ≤300
  líneas, método ≤35) y `ArchitectureTest` verde (los hooks sólo ven `hooks`, `json`, `io` y `model.Layout`).

---

## TL;DR

Hoy un rojo de `quick` (PostToolUse) o de `audit` (Stop) sale con **exit 2 y el reporte entero en stderr**. Claude
Code se lo pasa al agente, que es lo que queremos, pero además lo **muestra en el transcript** como mensaje de bloqueo:
con varias reglas y 25 hallazgos por regla son cientos de líneas que tapan la conversación. Y cuando el `Stop` vuelve
con el mismo rojo, `AuditGoal` imprime `{"systemMessage": <reporte entero>}`: otra inundación, esta vez a propósito.

Lo que decidió Fernando:

- **El agente** sigue recibiendo el reporte **entero**, por un canal que sólo ve el modelo:
  `hookSpecificOutput.additionalContext`.
- **La persona** ve una o dos líneas (`systemMessage`), por ejemplo
  `cerco RED in quick: 3 new finding(s) in 2 file(s) (method-length, plural-name) — full report in target/cerco/quick.txt`.
- **El reporte entero queda siempre en disco**, en `target/cerco/<label>.txt`, al lado del `.json` que ya existe.

El plan, en seis fases:

| Fase | Qué | Toca | Riesgo |
|---|---|---|---|
| F0 | Experimento descartable que confirma qué hace Claude Code con cada campo del JSON del hook | nada del repo | Bajo |
| F1 | `Layout.text(label)` y `Layout.fromRoot(path)`; `report/Summary` (la línea), con golden | `model`, `report`, tests | Bajo |
| F2 | El mojo escribe `target/cerco/<label>.txt`; bajo hook, el mensaje de la falla es la línea de `Summary` | `report`, `maven` | Bajo |
| F3 | Del lado del hook: `MavenOutput.verdict()`, `MavenRun` devuelve un `GateRun`, `HookReply` (JSON) y `Excerpt` (recorte a ~9.500) | `hooks` | Medio |
| F4 | `QuickGoal` y `AuditGoal` contestan con JSON y exit 0 según la tabla que dejó F0; el `Stop` repetido muestra sólo la línea | `hooks`, `HookMainTest` | Medio |
| F5 | Documentación (`doc/CERCO.md` §2, §4.2, §5.4, §7) y prueba de punta a punta en una sesión real | `doc` | Bajo |

`mvn cerco:check|audit|quick` en una terminal no cambia en nada de lo que dice: el único agregado visible para una
persona es un archivo nuevo en `target/cerco/`.

---

## Contexto (lo que hay hoy)

- `hooks/HookMain` elige un `HookGoal` por el primer argumento: `GuardGoal` (PreToolUse `Bash`, 20 s, ya contesta
  con JSON corto de `permissionDecision: deny` — **fuera de alcance**), `QuickGoal` (PostToolUse
  `Edit|Write|MultiEdit|Bash`, 240 s) y `AuditGoal` (Stop, 900 s).
- `hooks/MavenRun.run(goal, stdin, err)` lanza `mvn -q -o -B -f <root>/pom.xml -Dcerco.hook=true
  com.github.fpetrola:cerco:<goal>` con la salida de error unida a la estándar; si Maven sale distinto de 0 imprime
  `new MavenOutput(output).forAgent()` en `err` y devuelve **2**.
- `hooks/MavenOutput.forAgent()` saca el ruido de Maven/JVM, el prefijo `[ERROR] ` y reescribe la línea
  `Failed to execute goal ... on project X: <msg> -> [Help 1]` a `<msg>`.
- `maven/AbstractCercoMojo.gate(scope)`: corre el motor, escribe `JsonReport` en `layout.report(label)` =
  `target/cerco/<label>.json`, y `report/GateVerdict.told(outcome, voice)` dice `ConsoleReport.render(outcome)`
  (verde: info; rojo sólo humano bajo hook: warn y pasa; rojo: error) y devuelve el motivo de la falla
  (`"cerco: N new finding(s), M autopsy(ies) owed and P problem(s) in <label>; the report is above"`), que el mojo
  tira como `MojoFailureException` y Maven imprime **al final**.
- **Los labels no son los goals**: `quick` → `PartialScope("quick")`, `audit` → `FullScope("reactor")`, `check` →
  `PartialScope(<módulo>)` o `"reactor"` (`maven/ScopeChoice`). Así que hoy existen `target/cerco/quick.json`,
  `target/cerco/reactor.json` y `target/cerco/<módulo>.json`.
- `hooks/AuditGoal`: verde → `LastStop.clear()`, 0. Rojo con `stop_hook_active` y el mismo texto que el último
  bloqueo (`LastStop.repeats`, ignora los `N ms`) → `{"systemMessage": "cerco is still red ... :\n" + texto}` y 0.
  Si no → `LastStop.blockedWith(texto)`, texto a `err`, 2.
- Tests que fijan esto: `src/test/java/.../hooks/HookMainTest.java` (con un `mvn` falso en shell),
  `HookGoalTest`, `MavenOutputTest`, `report/GateVerdictTest`; goldens `src/test/resources/golden/reports/console.txt`
  y `json.json` (`golden/ReportGoldenTest`).
- `json/JsonQuote` ya escapa comillas, barras, `\n`, `\r`, `\t` y controles `< 0x20`.

---

## Decisiones de diseño (y por qué)

### D1. El hook toma la línea y el reporte **de la salida de Maven**, no de archivos

Dos maneras de que el hook sepa qué decir:

| | (a) Leer la salida de Maven | (b) Leer `target/cerco/*.txt` (y un archivo de resumen) después de Maven |
|---|---|---|
| Frescura | La salida es de **esta** corrida, por construcción | Si el plugin se rompe antes de escribir (git ilegible, OOM, pom roto), el hook mostraría el reporte **viejo** como si fuera el de ahora |
| Saber dónde | No hace falta | El hook tendría que saber que `audit` escribe `reactor.txt` y `quick` escribe `quick.txt`: un acoplamiento label↔goal que hoy no existe del lado del hook |
| Marcadores | Usa uno que Maven ya pone: la línea `Failed to execute goal ...: <msg>`, que `MavenOutput` ya reconoce | Ninguno, pero hace falta un segundo formato en disco (el resumen) |
| Concurrencia | Ninguna | Dos `quick` de subagentes en paralelo pisan el mismo `quick.txt` |
| JDK-only | Sí | Sí |

**Elegimos (a).** El mensaje de la `MojoFailureException`, bajo hook, pasa a ser exactamente la línea de `Summary`
(que ya nombra el archivo). `MavenOutput` gana `verdict()`: el `<msg>` de la línea `Failed to execute goal`, o la
última línea no vacía si no está (cuando lo que habló fue la JVM o Maven y no el mojo). El reporte para el agente es
`forAgent()` como hoy. El `.txt` en disco es para la persona (y para el agente si el reporte se recortó); el hook no lo
lee nunca.

### D2. El `.txt` se nombra por label, como el `.json`

`target/cerco/<label>.txt` al lado de `target/cerco/<label>.json`, por `Layout.text(label)`. Se escribe **siempre**
(verde también, hook o no), igual que el JSON: así `target/cerco/` dice lo que dijo la última corrida de cada alcance y
una persona que corrió `mvn cerco:check` también lo tiene. En los mensajes la ruta va **relativa a la raíz**
(`Layout.fromRoot(path)` → `target/cerco/quick.txt`, con `/` aun en Windows).

### D3. `Summary` vive en `report` y es un valor sobre `Outcome`

Del lado de Maven, porque es el que sabe contar hallazgos, archivos y reglas; el hook (JDK-only, sin `report`) sólo
recibe el texto. Formato, en inglés como todo lo que cerco dice (el ejemplo de Fernando estaba en castellano: ver
Preguntas abiertas):

```
cerco RED in <label>: <n> new finding(s) in <f> file(s) (<regla>, <regla>, ...), <a> autopsy(ies) owed, <p> problem(s) — full report in <ruta>
```

- Las partes en cero se omiten (un rojo sólo de autopsias dice `cerco RED in quick: 1 autopsy(ies) owed — full
  report in ...`).
- Reglas ordenadas por id (como `ConsoleReport`, `TreeMap`), a lo sumo **4**; si hay más, `, +N more`.
- Una sola línea, sin `\n`, sin `ms` (así el texto no cambia entre corridas iguales).

### D4. JSON en stdout y exit 0 para `quick` y `audit`

Claude Code sólo procesa el JSON de stdout con exit 0. Con exit 2 cualquier JSON se ignora y stderr va al transcript:
justo lo que hay que dejar de hacer. Los campos exactos de cada respuesta los fija la tabla de decisión de F0; el
diseño de F3 (`HookReply`) los admite todos sin cambiar de forma.

**Respuesta prevista para `quick` (PostToolUse)** — variante **P1**:

```json
{"systemMessage": "<summary>",
 "hookSpecificOutput": {"hookEventName": "PostToolUse", "additionalContext": "<reporte, recortado si hace falta>"}}
```

Si F0 muestra que con P1 el agente no actúa (lo trata como un recordatorio menor), variante **P2**: P1 más
`"decision": "block", "reason": "<summary>"` (motivo corto: aunque se muestre, no inunda).

**Respuesta prevista para `audit` (Stop), primer rojo o rojo que cambió** — variante **S1**:

```json
{"decision": "block", "reason": "<summary>",
 "hookSpecificOutput": {"hookEventName": "Stop", "additionalContext": "<reporte, recortado si hace falta>"}}
```

Si F0 muestra que el `Stop` no acepta `hookSpecificOutput` / `additionalContext` (o que no le llega al modelo),
variante **S2**, que no depende de nada no verificado:

```json
{"decision": "block", "reason": "<summary>. Read that file whole and act on it before you stop."}
```

El agente lee `target/cerco/reactor.txt` con su herramienta `Read`. Esto es lo que hace el diseño robusto: en el peor
caso el reporte entero llega igual, por el archivo.

**`Stop` con el mismo rojo** (el agente no tenía nada más que hacer):

```json
{"systemMessage": "cerco is still red with the report the agent was stopped with; the session ends here for a person: <summary>"}
```

### D5. El recorte (`Excerpt`)

`additionalContext` y `systemMessage` tienen un tope de 10.000 caracteres; pasado el tope Claude Code guarda el texto
en un archivo y muestra un adelanto de 2.000, que es peor que recortar nosotros. `Excerpt(texto, summary, 9_500)`:
si el texto cabe, va entero; si no, se corta en el último `\n` que deje lugar al pie y se agrega

```
[cerco cut the report here: <k> of <n> characters shown] <summary>
```

El pie lleva la línea de `Summary`, que nombra el archivo: el agente sabe dónde está el resto sin que el hook tenga que
saber rutas. El titular del reporte va primero, así que lo recortado es siempre la cola (las últimas reglas, problemas
y notas). Para `systemMessage` no hace falta: la línea es corta por construcción.

### D6. Lo que no cambia

- `ConsoleReport.render` byte a byte (`golden/reports/console.txt` intacto) y `JsonReport` (`json.json` intacto).
- El motivo de la falla **sin** hook: `"...; the report is above"` (`GateVerdictTest.theBuildDoesNotLetPass...`).
- El rojo que sólo una persona puede limpiar bajo hook sigue siendo warn + exit 0 de Maven: el hook calla.
- `GuardGoal` y `Decision` (ya son JSON corto).
- `LastStop` compara el **reporte entero** (sin `ms`), no la línea: dos rojos distintos pueden tener el mismo resumen.

---

## F0 — Experimento: qué hace Claude Code con cada campo

**Objetivo**: confirmar lo no verificado de la documentación (https://code.claude.com/docs/en/hooks) antes de
escribir código. Nada de esto entra al repo.

**¿Lo puede correr un agente?** En parte:

- **Lo que ve el modelo** — sí, con `claude -p` (no interactivo): el hook mete un token secreto en un campo y se le
  pide al modelo que repita textualmente cualquier feedback de hooks; si el token aparece en `result`, el campo
  llegó. `--output-format stream-json --verbose` además deja ver los mensajes de sistema/adjuntos que la sesión
  registra, y el transcript queda en `~/.claude/projects/<dir>/<session>.jsonl`, donde se puede buscar el token.
- **Lo que ve la persona** (si el reporte inunda o no, si `systemMessage` y `reason` se muestran y cuánto) — sólo en
  la TUI interactiva. O lo mira Fernando, o un agente lo corre dentro de `tmux` (`tmux new -d -s exp 'claude'`,
  `tmux send-keys`, `tmux capture-pane -p -S -200`). Es factible pero frágil (tiempos, permisos, plegado de
  pantalla); recomendado: **la parte del modelo la corre un agente; la parte de la pantalla la mira Fernando** (10
  minutos), con el protocolo de abajo.
- Anotar la versión (`claude --version`): el resultado vale para esa versión.

**Preparación** (en el scratchpad o en `/tmp/cerco-hook-exp`, un directorio git vacío, fuera del repo):

1. `A.txt` con una línea.
2. `.claude/settings.json` con un hook `PostToolUse` matcher `Edit|Write` y uno `Stop`, cada uno un script de shell
   `hook-post.sh` / `hook-stop.sh` que hace `cat > /dev/null` y luego `cat` de un archivo de respuesta
   (`post.json` / `stop.json`) y `exit 0`. Cambiar de variante = cambiar el archivo, no los settings.
3. Un `long.txt` de ~8.000 caracteres (50 líneas `line NN: lorem ...`) con un token `ZEBRA-42` en la **última** línea,
   para ver que el modelo recibe todo; y otro de ~12.000 para ver el tope.
4. El `Stop` bloquea sólo una vez: el script mira si existe `stopped.flag`; si no, lo crea y responde; si sí, sale en
   0 sin nada (lo mismo que hace `LastStop`, en chico). Alternativa: leer `stop_hook_active` del stdin.

**Experimentos** (cada uno: prompt `Edit A.txt adding a line "x". Then tell me, verbatim, any hook feedback or
system reminder you received, including any token like ZEBRA-NN.`):

| # | Respuesta del hook | Pregunta | Cómo se mira |
|---|---|---|---|
| E1 | `PostToolUse`: `systemMessage` corto + `additionalContext` = long.txt, sin `decision` | ¿El modelo recibe el contexto entero (ZEBRA-42)? ¿La persona ve sólo la línea? ¿Se muestra algo del contexto? | `-p` (modelo) + TUI (pantalla) |
| E2 | Igual que E1 pero el contexto dice "the file A.txt must end with a line `fixed`; do it now" y el prompt sólo pide la edición | ¿El modelo **actúa** sobre un `additionalContext` sin `block`? | `-p`: ¿A.txt termina en `fixed`? |
| E3 | E1 + `"decision":"block","reason":"<línea corta>"` | ¿`reason` se muestra a la persona? ¿Queda duplicado con `systemMessage`? ¿El modelo recibe ambos? | TUI + `-p` |
| E4 | `Stop`: `decision:block` + `reason` corto + `hookSpecificOutput:{hookEventName:"Stop", additionalContext: long.txt}` | ¿Continúa? ¿El modelo recibe ZEBRA-42? ¿Qué ve la persona (¿error de hook con sólo el reason?)? ¿Rechaza el JSON por `hookSpecificOutput` en `Stop`? | `-p` (¿hay un segundo turno?, ¿lo menciona?) + TUI |
| E5 | `Stop`: sólo `decision:block` + `reason` = "...full report in long.txt. Read that file whole and act on it before you stop." | ¿Continúa y lee el archivo (S2, el respaldo)? | `-p` |
| E6 | `Stop`, segunda vez: sólo `systemMessage` corto, exit 0 | ¿Termina y la persona ve sólo la línea? | TUI |
| E7 | E1 con `additionalContext` de ~12.000 | Confirmar el tope (archivo + adelanto). Sólo para saber; el recorte de D5 lo evita | TUI + `-p` |

**Tabla de decisión** (F0 la deja escrita en `wiki/plans/cerco-hook-mensaje-corto-fase-00.md`):

| Resultado | Entonces |
|---|---|
| E1 llega entero y E2 actúa | `quick` = **P1** |
| E1 llega pero E2 no actúa | `quick` = **P2** (agregar `decision:block` + `reason` = summary) |
| E3: `reason` también se muestra a la persona | En P2, omitir `systemMessage` (si no, la línea sale dos veces) |
| E1 no llega (el modelo no ve `additionalContext` en PostToolUse) | `quick` = `decision:block` + `reason` = summary + "Read that file whole and act on it", como S2 |
| E4 continúa y llega ZEBRA-42 | `audit` = **S1** |
| E4 rechaza el JSON, no continúa, o no llega ZEBRA-42 | `audit` = **S2** (E5 debe pasar) |
| E6 muestra sólo la línea | El `Stop` repetido = sólo `systemMessage` |
| E4 muestra el `reason` como "error" en rojo | Aceptable: es una línea. Anotarlo en `doc/CERCO.md` §4.2 |

**Criterio de aceptación**: la tabla completa, con la versión de Claude Code, una captura (texto de
`capture-pane` o copiado a mano) de lo que vio la persona en E1/E3/E4/E6, y la variante elegida para cada caso.

---

## F1 — `Layout.text`, `Layout.fromRoot` y `Summary`

**Archivos**: `model/Layout.java`; nuevo `report/Summary.java`; nuevo `src/test/java/.../report/SummaryTest.java`
(o casos en `golden/ReportGoldenTest`); nuevo golden `src/test/resources/golden/reports/summary.txt`; test de
`Layout` (donde estén los de `Layout`, p. ej. `maven/LayoutMigrationTest` o uno nuevo `model/LayoutTest`).

**Pasos (TDD)**:

1. Test: `new Layout(root).text("quick")` es `root/target/cerco/quick.txt`; `fromRoot(layout.text("quick"))` es
   `"target/cerco/quick.txt"` (separador `/` siempre). Implementar: `text(label)` al lado de `report(label)` (y
   renombrar su javadoc a "The JSON report"); `fromRoot(Path)` = `root.relativize(path)` con los nombres unidos por
   `/`. `Layout` no puede nombrar tipos que los hooks no cargan (`ArchitectureTest` línea ~90): sólo `Path`/`String`.
2. Golden `reports/summary.txt`: en `ReportGoldenTest`, sobre los mismos `outcomes()` que ya alimentan `console.txt`
   (verde, rojo con 27 `no-switch` + `plural-name` + `parseable` + `not-a-rule`, autopsias, problemas, etc.), una
   línea por outcome `"<nombre>\t" + new Summary(outcome, "target/cerco/<label>.txt").line()`. Más un outcome con
   6 reglas para fijar `, +2 more`. Reusar los outcomes evita fabricar datos nuevos y prueba que la línea dice lo
   mismo que el reporte.
3. `SummaryTest` unitario para lo que el golden no muestra claro: partes en cero omitidas; archivos distintos
   (dos hallazgos en el mismo archivo cuentan uno); sin `\n`; sin `ms`; verde → `"cerco GREEN in <label>"` (por
   completitud; no se usa en hooks).
4. Implementar `report/Summary` como `record Summary(Outcome outcome, String where)` con `line()` y métodos privados
   chicos (`counts()`, `rules()`); ≤35 líneas por método.

**Aceptación**: `mvn -q test -Dtest='ReportGoldenTest,SummaryTest,*Layout*'` verde; `console.txt` y `json.json` sin
cambios (`git diff --stat src/test/resources/golden/reports/` sólo muestra `summary.txt` nuevo); `SelfCheckTest` y
`ArchitectureTest` verdes.

---

## F2 — El mojo escribe el `.txt`; bajo hook la falla dice la línea

**Archivos**: `report/GateVerdict.java`, nuevo `report/ReportFiles.java`, `maven/AbstractCercoMojo.java`;
`src/test/java/.../report/GateVerdictTest.java`; nuevo `ReportFilesTest`.

**Diseño**:

- `report/ReportFiles(Layout layout)` con `write(Outcome outcome, String text)`: escribe `JsonReport` en
  `layout.report(label)` (lo de hoy) y `text` en `layout.text(label)` con `io/TextFile`; y `where(label)` =
  `layout.fromRoot(layout.text(label))`. El mojo deja de saber de rutas de reportes.
- `GateVerdict` renderiza **una vez**: `told(outcome, voice)` hoy hace `report.render(outcome)`; pasa a recibir el
  texto ya renderizado, o a recibir `ReportFiles` y escribir él. Recomendado, para que el mojo siga delgado:

  ```java
  // AbstractCercoMojo.gate
  Outcome outcome = workspace.engine().run(scope);
  Optional<String> refusal = new GateVerdict(new ConsoleReport(...), hook, new ReportFiles(context.layout()))
      .told(outcome, new LogVoice(getLog()));
  ```

  y dentro de `told`: `String text = report.render(outcome); files.write(outcome, text);` y, en el rojo,
  `hook ? new Summary(outcome, files.where(outcome.label())).line() : <el motivo de hoy>`.
  Si el `boolean hook` choca con `flag-argument` u otra regla de cerco sobre sí mismo, reemplazarlo por dos objetos
  (`HookTelling`/`BuildTelling` con `refusal(outcome)` y `letsPassHumanRed()`); decidirlo al implementar según lo que
  diga `SelfCheckTest`, no antes.

**Pasos (TDD)**:

1. `ReportFilesTest` (con `@TempDir`): `write` deja `target/cerco/quick.txt` con el texto exacto y
   `target/cerco/quick.json`; `where("quick")` = `"target/cerco/quick.txt"`.
2. `GateVerdictTest.aNewFindingIsRedEvenForAHook`: el motivo pasa a ser
   `"cerco RED in reactor: 1 new finding(s) in 1 file(s) (no-switch) — full report in target/cerco/reactor.txt"`
   (el texto exacto lo da `Summary`; el test lo compara con `new Summary(red, ...).line()` y además con el literal,
   para que el cambio se lea). Los otros tres tests de `GateVerdictTest` **no cambian** de expectativa (sólo el
   constructor). Agregar uno: verde y rojo escriben el `.txt` igual que el `.json`.
3. Cambiar `GateVerdict` y `AbstractCercoMojo.gate`.

**Aceptación**: `GateVerdictTest`, `ReportGoldenTest`, `ReportFilesTest` verdes; `mvn -q install` en cerco y
`mvn cerco:check` (o `cerco:audit`) a mano en un proyecto con un rojo: la consola es **idéntica** a la de antes (pegar
las dos salidas en el cierre de fase, diff vacío salvo `ms`) y aparece `target/cerco/<label>.txt` con el mismo texto
que se vio en consola. Bajo `-Dcerco.hook=true` la última línea de Maven es la de `Summary`.

---

## F3 — Del lado del hook: veredicto, corrida, respuesta JSON y recorte

Todo en `hooks` (más `json` si hace falta un escritor de objetos), sólo JDK.

**Archivos**: `hooks/MavenOutput.java`, `hooks/MavenRun.java`, nuevos `hooks/GateRun.java`, `hooks/HookReply.java`,
`hooks/Excerpt.java`; tests `MavenOutputTest`, nuevos `GateRunTest`/`HookReplyTest`/`ExcerptTest`.

**Diseño**:

- `MavenOutput.verdict()`: el `<msg>` de la línea `Failed to execute goal ... on project X: <msg>( -> [Help 1])`; si
  no hay, la última línea no vacía de `forAgent()`. Reusar la regex que ya existe (sacarla a una constante con nombre).
- `record GateRun(boolean green, String report, String verdict)` — lo que devuelve `MavenRun.run(goal, stdin)` (ya no
  recibe un `PrintStream` ni decide el exit code: eso es de cada goal). `GateRun.green()` = Maven salió en 0.
- `record HookReply(...)` arma el JSON de D4 con `JsonQuote`; constructores con nombre para cada respuesta que la
  tabla de F0 pueda pedir, por ejemplo `HookReply.afterTool(summary, context)`, `HookReply.blockingStop(reason,
  context)`, `HookReply.notice(message)`, y `json()`. Las claves en orden fijo (los tests comparan strings).
  Si F0 elige P2/S2, las variantes son otros constructores, no `if`s sobre un booleano.
- `record Excerpt(String text, String summary, int limit)` con `text()` según D5; `LIMIT = 9_500` como constante con
  nombre y el porqué en el javadoc (el tope de 10.000 de Claude Code).

**Pasos (TDD)**:

1. `MavenOutputTest`: con una salida real de `-q` en rojo (reporte con `[ERROR] ` en la primera línea + líneas sin
   prefijo + `Failed to execute goal ...: cerco RED in quick: ... -> [Help 1]` + el boilerplate), `verdict()` es la
   línea de `Summary` y `forAgent()` es el reporte seguido de esa línea (como hoy). Caso del plugin roto: `verdict()`
   = `"Execution default-cli of goal quick failed: could not open the git repository"`. Caso sin línea de Maven (la
   JVM no arrancó): la última línea. El test existente queda igual.
2. `ExcerptTest`: texto corto sale igual; texto de 20.000 con 400 líneas: resultado ≤ 9.500 + pie, corta en fin de
   línea, el pie dice `k of n` correctos y termina con el summary; una sola línea gigante sin `\n` (corte duro).
3. `HookReplyTest`: cada constructor produce el JSON exacto; un summary con `"`, `\` y `—` (no ASCII) sale escapado y
   parseable por el parser `json` propio (round-trip con `json.JsonParser`).
4. `MavenRun.run` devuelve `GateRun`; `HookMainTest` todavía no se toca (QuickGoal/AuditGoal se adaptan en F4; en esta
   fase pueden seguir imprimiendo `run.report()` en `err` y devolviendo 2 para que nada cambie de comportamiento).

**Aceptación**: tests nuevos y `HookMainTest`/`HookGoalTest` sin cambios, verdes; `ArchitectureTest` verde (ningún
import fuera de `hooks`, `json`, `io`, `model.Layout`); `SelfCheckTest` verde.

---

## F4 — `quick` y `audit` contestan con JSON

**Archivos**: `hooks/QuickGoal.java`, `hooks/AuditGoal.java`, `hooks/HookMain.java` (cableado: `QuickGoal` necesita
`out`); tests `HookMainTest`, `HookGoalTest`.

**Comportamiento** (con las variantes que eligió F0; abajo, P1 y S1):

- `QuickGoal.answer`: si no hay `.java` posible → 0 y nada (igual que hoy). Si no, `GateRun run = maven.run(...)`;
  verde → 0 y nada; rojo → `out.println(HookReply.afterTool(run.verdict(), new Excerpt(run.report(),
  run.verdict(), LIMIT).text()).json())` y **0**.
- `AuditGoal.answer`: verde → `last.clear()`, 0. Rojo repetido con `stop_hook_active` → `HookReply.notice("cerco is
  still red with the report the agent was stopped with; the session ends here for a person: " + verdict)` y 0
  (**ya no** el reporte entero). Rojo nuevo → `last.blockedWith(run.report())`,
  `HookReply.blockingStop(verdict, excerpt)` y **0**.
- Nada sale por `err` en el camino normal. `err` queda para "unreadable hook input" y "unknown hook goal".
- Si Maven no se pudo lanzar (`Subprocess` tira), comportamiento de hoy (no es parte de este cambio).

**Tests que cambian a propósito** (`HookMainTest`; el `mvn` falso ahora imprime un reporte de varias líneas y una
línea `[ERROR] Failed to execute goal x:y:1:quick (default-cli) on project p: cerco RED in quick: ... -> [Help 1]`):

| Test | Antes | Después |
|---|---|---|
| `theStopHookBlocksWhileTheRedChangesAndNotForTheSameRedAgain` | códigos 2, 2, 0, 2; `systemMessage` en el repetido | códigos 0, 0, 0, 0; los bloqueos tienen `"decision":"block"` con el summary en `reason` (y el reporte en `additionalContext` si S1); el repetido tiene `systemMessage` con el summary y **no** contiene el reporte |
| `quickRunsTheGateAfterAJavaEditAShellWriteOrNoInputAtAll` | código 2; `err` contiene `ran -q -o -B -f ...` | código 0; `out` es JSON con `additionalContext` que contiene `ran -q -o -B -f ...` y `com.github.fpetrola:cerco:quick`; `err` vacío |
| `theStopHookClearsWhatItKeptOnceGreen` | primer código 2 | primer código 0 con `decision:block` |
| `quickLetsReadingAndOtherFilesGo` | el caso `Read` con `command` daba 2 | da 0 con JSON en `out`; los demás casos igual (0, nada) |

Tests nuevos: un reporte de 20.000 caracteres sale recortado con el pie y el JSON entero mide < 10.000 en
`additionalContext`; `systemMessage` es una sola línea; la salida de `out` es JSON parseable (`json.JsonParser`).
`HookGoalTest`: ajustar sólo si construye `QuickGoal` (nuevo parámetro `out`).

**Aceptación**: `mvn -q verify` verde completo (incluye `SelfCheckTest`, `ArchitectureTest`, todos los goldens);
goldens cambiados: **sólo** `reports/summary.txt` (nuevo, F1). `console.txt`, `json.json` y el corpus intactos.

---

## F5 — Documentación y prueba de punta a punta

**Archivos**: `doc/CERCO.md`.

1. §2 (línea ~62, "Rojo en un hook = exit 2 con el reporte en stderr"): reescribir — rojo en un hook = exit 0 con JSON:
   la persona ve una línea (`systemMessage`), el agente recibe el reporte entero (`additionalContext`, recortado a
   9.500 con el archivo nombrado), el reporte queda en `target/cerco/<label>.txt`.
2. §4.2: el punto de `MavenRun`/`MavenOutput` ("el hook sale con **2** y el reporte en stderr") pasa a describir
   `GateRun`, `MavenOutput.verdict()` (la línea de la falla de Maven, que bajo hook es la de `Summary`), `HookReply`,
   `Excerpt` y por qué la línea sale de la salida de Maven y no de archivos (D1). El `Stop`: bloquea con
   `decision: block` y un `reason` corto (+ S1/S2 según F0); con el mismo rojo, sólo la línea. Dejar anotada la
   versión de Claude Code con que se verificó (F0).
3. §5.4: el reporte se escribe también en `target/cerco/<label>.txt` y existe `Summary` (formato de D3).
4. §7: en la fila **0.35.0** (sin publicar) agregar al final, antes del conteo de tests: "Los hooks `quick` y `audit`
   contestan con JSON y exit 0: la persona ve una línea (`Summary`) y el agente el reporte entero por
   `additionalContext`; el reporte queda en `target/cerco/<label>.txt`." y actualizar el número de tests.
5. Prueba de punta a punta (anotar en el cierre de fase): `mvn -q install` en cerco, `mvn cerco:install-hooks` en un
   proyecto de prueba (p. ej. `cerco-demo-2`), sesión interactiva de Claude Code, una edición que rompa
   `method-length` y `plural-name`: la persona ve una línea con la ruta, el agente arregla sin que se le pase el
   reporte a mano, `target/cerco/quick.txt` tiene el reporte; al terminar el turno con un rojo, el `Stop` bloquea con
   una línea y el agente sigue; si no puede arreglarlo, la segunda vez la sesión termina con una línea.

**Aceptación**: `doc/CERCO.md` sin menciones a "exit 2"/"stderr" para `quick`/`audit` (`grep -n "exit 2\|stderr"
doc/CERCO.md` sólo deja lo que sigue siendo cierto); la prueba de punta a punta anotada.

---

## Riesgos

| Riesgo | Prob. | Impacto | Mitigación |
|---|---|---|---|
| El modelo trata `additionalContext` sin `block` como un recordatorio y no arregla | Media | Alto: el cerco deja de cercar | E2 en F0; si pasa, P2 (`decision:block` + `reason` corto) |
| `Stop` no acepta `hookSpecificOutput`, o lo acepta pero no fuerza a seguir | Media | Medio | S2: el `reason` corto nombra el archivo y pide leerlo; no depende de nada no verificado |
| Una versión futura de Claude Code cambia campos o topes | Baja | Medio | `HookReply` concentra el formato; F0 anota la versión; D5 deja margen bajo el tope |
| El recorte deja al agente sin las últimas reglas | Media | Bajo | El pie dice cuánto falta y el archivo; el titular va primero |
| `verdict()` agarra la línea equivocada (Maven cambia su mensaje, salida multi-módulo) | Baja | Bajo: la persona ve una línea rara, el agente sigue recibiendo todo | Respaldo a la última línea no vacía; test con salida real de `-q` |
| El `reason` del `Stop` se muestra como "hook error" en rojo | Alta | Bajo | Es una línea; documentarlo |
| `SelfCheckTest` marca algo de lo nuevo (`flag-argument`, `plural-name`, largo) | Media | Bajo | Nombres en singular (`Excerpt`, `Summary`, `GateRun`), métodos chicos, variantes como constructores con nombre |
| `.txt` en `target/cerco` choca con algo que liste ese directorio | Baja | Bajo | Hoy nadie lo lista (sólo `project.json`, `<label>.json`, `stop-report.txt`) |
| Dos `quick` en paralelo (subagentes) escriben el mismo `quick.txt` | Baja | Bajo | El hook no lo lee (D1): cada agente recibe su propio reporte; el archivo es "el último" |

---

## Preguntas abiertas (con recomendación)

1. **Idioma de la línea.** El ejemplo de Fernando estaba en castellano; todo lo que cerco dice está en inglés.
   Recomendado: inglés, por consistencia (el agente lee los dos). Cambiarlo es tocar `Summary` y su golden.
2. **¿Mostrar también la línea en verde?** Hoy un verde no dice nada en el chat. Recomendado: seguir callando (el
   ruido que se quiere sacar es justamente ese).
3. **El rojo que sólo una persona puede limpiar** (warn y pasa): hoy, bajo `-q`, nadie lo ve en el chat. Podría
   aprovecharse el canal para un `systemMessage` de una línea ("cerco: exemptions.yaml needs `mvn cerco:approve`").
   Recomendado: fuera de este plan; anotarlo en `doc/CERCO.md` §11 como idea.
4. **`GuardGoal`** ya es corto; no se toca.

---

## Referencias

- Hooks de Claude Code: https://code.claude.com/docs/en/hooks (campos `systemMessage`, `decision`/`reason`,
  `hookSpecificOutput.additionalContext`, tope de 10.000 caracteres; lo no verificado lo resuelve F0).
- `doc/CERCO.md` §2, §4.1, §4.2, §5.4, §7.
- `wiki/plans/cerco-oop-refactor-complete.md` (estilo y la F13 de hooks como objetos).
- `doc/plan-superficie-sellada.md` línea ~556 (por qué el `Stop` repetido termina la sesión).
