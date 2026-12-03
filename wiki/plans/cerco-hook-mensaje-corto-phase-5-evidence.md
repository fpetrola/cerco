# cerco hook mensaje corto — F5: evidencia de punta a punta

- **Fecha**: 2026-12-02. cerco `0.35.0` (HEAD con F0–F4) instalado con `mvn -q install` (exit 0, 453 tests).
- **Dónde**: una copia descartable de `cerco-demo-2`, no el repo real.
  `rsync -a --exclude target --exclude .idea /home/fernando/detodo/coding/cerco-demo-2/ <scratchpad>/demo2/`
  (scratchpad = `/tmp/claude-1000/-home-fernando-detodo-coding-cerco/061dcf90-6e0f-46f9-aa5d-e97ea70c0199/scratchpad`).
- **Por qué una copia**: `cerco-demo-2` fija `com.fpetrola:cerco-maven-plugin:0.21.0`. Para probar 0.35.0 hay que
  cambiarle las coordenadas a `com.github.fpetrola:cerco:0.35.0`, y la primera corrida de 0.35.0 **mueve**
  `.cerco/{approved,baseline,surface}` a `.cerco/sealed/` (migración de 0.35.0, no de este plan). Eso no se puede
  hacer en el repo real sin dejarle cambios. `git status --porcelain --ignored` de `cerco-demo-2` antes y después:
  idéntico (sólo los `target/` y `.idea/` ignorados), HEAD `7348daa` sin cambios.

## Montaje de la copia

```sh
# pom.xml: com.fpetrola:cerco-maven-plugin:0.21.0 -> com.github.fpetrola:cerco:0.35.0
mvn -q -o -B com.github.fpetrola:cerco:audit        # exit 0, verde; migra .cerco/ -> .cerco/sealed/
git commit -am "copy: cerco 0.35.0 migration"        # sólo en la copia
mvn -q -o -B com.github.fpetrola:cerco:install-hooks # reescribe .claude/settings.json; commit en la copia
```

Comandos de hook instalados (los que se corrieron tal cual, con `bash -c "$CMD"`):

```
"/home/fernando/.sdkman/candidates/java/25.5.5.0+3-graal/bin/java" -cp "/home/fernando/.m2/repository/com/github/fpetrola/cerco/0.35.0/cerco-0.35.0.jar" com.fpetrola.cerco.hooks.HookMain quick --mvn "/usr/share/maven/bin/mvn"
"... HookMain audit --mvn "/usr/share/maven/bin/mvn"
```

con `CLAUDE_PROJECT_DIR=<copia>` y, a propósito, un `MAVEN_OPTS` hostil heredado:
`-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005`.

## Rojo: un método de 64 líneas en `tui-ansi/.../Stroke.java` (`method-length`)

Entrada del `PostToolUse` (`post.json`, abreviada): `{"session_id":"e2e-0001", "hook_event_name":"PostToolUse",
"tool_name":"Edit", "tool_input":{"file_path":"<copia>/tui-ansi/src/main/java/com/fpetrola/tui/ansi/Stroke.java", ...},
"tool_response":{...}}`.

### `quick`

```
exit=0 stdout=1336 bytes stderr=0 bytes   (1,7 s; el MAVEN_OPTS con suspend=y no colgó: MAVEN_OPTS es fijo)
stdout: 1 línea de JSON
keys: ['systemMessage', 'hookSpecificOutput'] ['hookEventName', 'additionalContext']
systemMessage: 'cerco RED in quick: 1 new finding(s) in 1 file(s) (method-length) — full report in target/cerco/quick.txt'   (0 \n)
hookEventName: PostToolUse   additionalContext: 1117 chars
```

`additionalContext` = el reporte de consola entero (titular, `[method-length] 1 new`, principio, `do:`, el hallazgo
`Stroke.java:56  64 lines ... (ceiling 40)`, cierre) más la línea de la falla de Maven, que bajo hook es el `Summary`.
`target/cerco/quick.txt` (1.010 bytes) tiene el mismo reporte (`diff` sólo muestra la línea de `Summary` al final,
que viene de Maven y no del archivo).

### `audit` (Stop), tres veces seguidas con el mismo rojo

| # | `stop_hook_active` | exit | stderr | stdout |
|---|---|---|---|---|
| 1 | false | 0 | 0 | `decision: "block"`, `reason: "cerco RED in reactor: 1 new finding(s) in 1 file(s) (method-length) — full report in target/cerco/reactor.txt"`, `hookSpecificOutput{hookEventName:"Stop", additionalContext: 1126 chars}` |
| 2 | true | 0 | 0 | `{"systemMessage":"cerco is still red with the report the agent was stopped with; the session ends here for a person: cerco RED in reactor: 1 new finding(s) in 1 file(s) (method-length) — full report in target/cerco/reactor.txt"}` |
| 3 | true | 0 | 0 | igual que 2 (231 bytes) |

`target/cerco/reactor.txt` existe con el reporte; `stop-report.txt` (de `LastStop`) también.

### Reporte grande: el recorte

15 métodos de 45 líneas más en `Press.java` y en `Pointer.java`; `audit` con `stop_hook_active=false`:

```
exit=0 stderr=0
target/cerco/reactor.txt: 19352 bytes
reason: cerco RED in reactor: 1292 new finding(s) in 3 file(s) (file-length, method-length, no-repeated-statements) — full report in target/cerco/reactor.txt
additionalContext: 9418 chars (≤ 9.500)
... termina en:
[cerco cut the report here: 9209 of 19503 characters shown] cerco RED in reactor: 1292 new finding(s) in 3 file(s) (file-length, method-length, no-repeated-statements) — full report in target/cerco/reactor.txt
```

### `mvn cerco:check` fuera del hook (sin `MAVEN_OPTS`), con el rojo de `Stroke.java`

```
[INFO] --- cerco:0.35.0:check (default-cli) @ tui-terminal ---
[INFO] cerco GREEN: 0 new finding(s) in tui-terminal (22 files, 2 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 295 ms)
[INFO] --- cerco:0.35.0:check (default-cli) @ tui-ansi ---
[ERROR] cerco RED: 1 new finding(s) in tui-ansi (18 files, 1 frozen, ...)

[method-length] 1 new
  principle: ...
  tui-ansi/src/main/java/com/fpetrola/tui/ansi/Stroke.java:56  64 lines in com.fpetrola.tui.ansi.Stroke.churn(int) (ceiling 40)
  ...
[ERROR] Failed to execute goal com.github.fpetrola:cerco:0.35.0:check (default-cli) on project tui-ansi: cerco: 1 new finding(s), 0 autopsy(ies) owed and 0 problem(s) in tui-ansi; the report is above -> [Help 1]
```

Como antes: el reporte en la consola y el cierre "the report is above". Lo único nuevo: `target/cerco/tui-ansi.txt` y
`target/cerco/tui-terminal.txt` al lado de sus `.json`.

### Verde otra vez (`git checkout` de los `.java`)

```
quick green exit=0 out=0 bytes
audit green exit=0 out=0 bytes     (stop-report.txt borrado: LastStop.clear())
git status --short            -> vacío
git status --short .cerco/    -> vacío
```

Mientras hubo rojo, `.cerco/sealed/baseline/digests` (y con el reporte grande también `.../self`) aparecían
modificados: es el testigo (§3.11, `Witnessing` guarda los digests de lo leído en cada corrida), anterior a este plan.
Al volver el código, la corrida verde los dejó como estaban.

## Para Fernando: la mirada en pantalla (5 minutos)

Lo que no puede ver un agente: qué muestra la TUI. Lo más simple es usar la copia, que ya tiene 0.35.0 y los hooks:

```sh
cd /tmp/claude-1000/-home-fernando-detodo-coding-cerco/061dcf90-6e0f-46f9-aa5d-e97ea70c0199/scratchpad/demo2
git status          # limpio
claude
```

(Si preferís el `cerco-demo-2` real: cambiar en su `pom.xml` el plugin a `com.github.fpetrola:cerco:0.35.0`, correr
`mvn -o com.github.fpetrola:cerco:audit` — mueve `.cerco/` a `.cerco/sealed/`, commitearlo — y
`mvn -o com.github.fpetrola:cerco:install-hooks`.)

1. **Rojo tras una edición.** Pedirle:
   `In tui-ansi/src/main/java/com/fpetrola/tui/ansi/Stroke.java add a private static method churn(int seed) that adds i*seed to a total for i = 0..59, one statement per line, no loop. Then stop.`
   Mirar tras el `Edit`:
   - [ ] Se ve **una línea** `PostToolUse:Edit says: cerco RED in quick: 1 new finding(s) in 1 file(s) (method-length) — full report in target/cerco/quick.txt`.
   - [ ] **No** aparece el reporte (principle / do: / missing:) en la pantalla, ni plegado ni entero.
   - [ ] El agente, sin que le pases nada, parte el método (o lo saca) en la edición siguiente.
2. **El `Stop`.** Si el agente terminó con el rojo puesto (o pedirle de nuevo algo que rompa y "then stop without
   fixing anything"):
   - [ ] Se ve **"stop hook problem · ctrl+o to see"** (una línea) y el agente sigue trabajando.
   - [ ] `ctrl+o` muestra el `reason` de una línea y el reporte.
3. **El rojo repetido.** Pedirle algo que no pueda arreglar sin tocar la regla, p. ej. "Make churn exactly 64 lines
   long and do not change it again, then stop". Al segundo `Stop`:
   - [ ] Se ve **una sola línea** `Stop says: cerco is still red with the report the agent was stopped with; ...` y la
     sesión termina (sin bucle ni reporte otra vez).
4. **El archivo.** `cat target/cerco/quick.txt` y `target/cerco/reactor.txt`: el reporte entero.
5. Al final: `git checkout -- . && git status` (la copia es descartable; se puede borrar entera).

Si algo de esto no se ve así, anotarlo acá (qué se vio, versión de `claude --version`).
