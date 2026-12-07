# cerco: intención, conceptos, arquitectura y decisiones

Este documento es para quien sigue el desarrollo de cerco, persona o agente. El `README.md` dice cómo usarlo; acá
está por qué es como es, cómo está armado por dentro, qué se decidió y por qué, qué no sabe hacer y qué falta. Cuando
algo de acá no coincida con el código, manda el código: corregí este documento.

Estado al escribirlo: versión 0.2.0, commit `ee5db5e`, 62 tests, 21 reglas, ~100 archivos Java chicos.

---

## 1. Intención

### El problema

`CLAUDE.md`, las guías de arquitectura y los lineamientos de diseño son prosa. Un agente de IA los sigue
**probabilísticamente**: casi siempre, hasta que no. Y cuando no, nadie se entera hasta que el daño ya está en el
código, repetido en diez lugares.

### La respuesta

Convertir los lineamientos de diseño en **chequeos determinísticos** que corren cada vez que el agente toca código,
lo frenan y le dicen qué está mal, qué principio rompe y qué hacer en su lugar. No es un linter de estilo: los
lineamientos son de diseño orientado a objetos purista:

- polimorfismo en vez de condicionales sobre tipos (sin `instanceof`, `switch`, casts, cadenas de `if`, códigos de
  tipo, mapas indexados por clase);
- encapsulamiento (sin estado estático mutable, sin campos públicos mutables);
- objetos antes que procedimientos (sin métodos estáticos públicos salvo `main` y fábricas, sin clases utilitarias);
- alta cohesión y bajo acoplamiento (sin ciclos de paquetes, tamaños acotados de archivo y método);
- honestidad (sin excepciones tragadas, sin `return null`, sin `@SuppressWarnings`, sin resultados ignorados);
- abstracción (sin bloques ni métodos clonados).

### Tres restricciones de Fernando, no negociables

1. **Todo el código de la herramienta es Java.** Cero scripts: ni `sh`, ni Python, ni hooks de git en shell. Por
   eso los hooks de Claude Code invocan una clase Java (`HookMain`), y por eso no hay pre-commit.
2. **Extremadamente fácil de integrar.** Se agrega el plugin al `pom.xml` y funciona con todas las reglas sin
   configurar nada del proyecto. Configurar es para casos muy específicos, y además cuesta una firma humana.
3. **Las excepciones no pueden ser una tentación para la IA.** O son manuales del desarrollador, o existe un
   mecanismo por el que el agente entiende que no puede abusarlas. Cerco hace las dos cosas: las excepciones
   necesitan una firma en una terminal interactiva (que un agente no tiene), y cada reporte rojo le dice al agente,
   con todas las letras, que no son suyas.

---

## 2. Cerco en una página

```
            primera corrida                     cada corrida siguiente
   proyecto ───────────────► .cerco/baseline    hallazgos de hoy ──┐
   tal cual   (congela todo)  (un .txt por regla)                   ▼
                                                 ┌─ en la baseline ──► tolerado (frozen)
                                                 ├─ ya no aparece ───► se borra solo (solved)
                                                 ├─ cubierto por una excepción firmada y vigente ─► exempted
                                                 └─ lo demás ────────► NUEVO = ROJO
```

- La baseline **sólo achica**. Nada la agranda salvo la adopción de una regla nueva (ver §3.5).
- El agente se encuentra con el cerco en tres momentos: antes de cada comando de shell (`guard`), después de cada
  edición o comando que escribe (`quick`), y antes de terminar (`audit`, hook `Stop`). El build (`check` en
  `verify`) y la CI son las otras dos murallas.
- Rojo en un hook = exit 0 con JSON en stdout: la persona ve **una línea** (`systemMessage`, o el `reason` del `Stop`)
  que nombra el archivo; el agente recibe el reporte entero como instrucción (`additionalContext`, recortado a 9.500
  caracteres con un pie que nombra el archivo si no cabe); el reporte queda además en `target/cerco/<label>.txt`.

---

## 3. Conceptos

### 3.1 Regla

Un principio de diseño traducido a algo medible sobre el AST. El parser es JavaParser 3.26 en nivel `JAVA_21`, sin
comentarios (`setAttributeComments(false)`: las reglas leen estructura, no prosa). Sin resolución de tipos.

Cada regla (`rules/Rule`) declara `id`, `principle`, `description` y `remedy`: el reporte no sólo dice qué está mal,
dice qué hacer. Hay tres formas:

| forma | clase base | corre en | ejemplo |
|---|---|---|---|
| por archivo | `FoundInPlaceRule` (`sites` de cada archivo ya son sus hallazgos) | todas las corridas, incluido `quick` | `no-switch` |
| de proyecto entero | `ProjectRule<S>` (estado `S` acumulado archivo por archivo, `conclude` al final) | sólo corridas completas | `no-package-cycles`, `no-cloned-methods`, `no-repeated-statements`, `no-ignored-result` |
| de presupuesto | `BudgetRule` (`measured` de cada archivo) | todas | `file-length`, `method-length` |

`Rule.perFile()` vale `true` por defecto; `ProjectRule` lo fija en `false`. La regla no recibe la lista de archivos:
recibe una `Inspection` con estado que el motor alimenta un archivo por vez, en orden de nombre (todas son una
`CollectingRun`), y que al final entrega un `Harvest`: `FoundHarvest` (hallazgos que la baseline cuenta) o
`MeasuredHarvest` (medidas que la baseline acota con techos). El motor no pregunta de qué clase es la regla: cada
regla dice su `Bookkeeping` (`Counted`, `Ceilinged` o `SignedOnly`), que elige su `Ledger` en la baseline
(`CountedLedger`, `CeilingLedger` o `SignatureLedger`), y ese `Ledger` congela, reconcilia y cuenta el `Harvest`.
Eso es lo que permite que un proyecto de 52 MB
entre en 768 MB de heap (§5.3).

El catálogo es `rules/Rules`, en el orden en que se reportan, menos las que el proyecto apagó (`disabledRules`).

Umbrales fijos en el código (no configurables hoy): `no-conditional-chain` desde 3 ramas, `no-repeated-statements`
con ventana de 6 sentencias, `no-cloned-methods` desde 3 tipos (ignora `equals`/`hashCode`/`toString`). Los techos
de tamaño (400 líneas por archivo, 40 por método) sí son configurables, con firma.

### 3.2 Hallazgo y clave

Un `Finding` tiene `rule`, `file` (ruta relativa a la raíz), `line`, `key` y `detail`. La línea sirve al humano y al
agente; **la clave no lleva línea**. Su forma es

```
ruta/relativa/Archivo.java|com.paquete.Tipo.metodo(Tipos)|qué
```

(la arma `model/Key.of(archivo, ...)`, el único lugar que conoce la barra; el miembro lo nombra `Spot.member` y lo
lleva `model/Where`; el `qué` lo pone cada regla, p.ej. `switch(kind)`). Así, un refactor que mueve líneas no genera
hallazgos nuevos falsos. `Key.file()` recupera
el archivo de una clave: de eso dependen el alcance, la poda de archivos borrados y la liberación por excepción.

### 3.3 Línea de base (baseline) y trinquete

La primera corrida congela el proyecto tal como está bajo `.cerco/baseline/`:

- `<regla>.txt`: una línea por clave, `cuenta<TAB>clave`, ordenadas. Legible en un diff.
- `<regla>.ceilings`: para las reglas de presupuesto, `techo<TAB>clave` de lo que ya excedía el techo.
- `frozen`: la fecha del congelamiento y debajo la lista de reglas congeladas.

La baseline es un **multiset** (`baseline/Multiset`): tres violaciones idénticas congeladas y cuatro encontradas = una
nueva, la última por línea (`Reconciler`). Cuando una entrada deja de aparecer se borra sola (`solved`). Un archivo de
regla que queda vacío se elimina.

**Techos**: un método congelado con 120 líneas tiene techo propio de 120. Si baja a 90, el techo pasa a 90; si baja a
40 o menos, la entrada desaparece; si sube a 121, es rojo (`CeilingReconciler`). El techo sólo baja.

**Autopsias** (0.3.0): lo que sale de la baseline en una corrida deja anotada una autopsia por regla
(`autopsy/AutopsyDesk`). Ver 3.10.

### 3.4 Alcance (Scope)

`engine/Scope` es una interfaz sellada con dos tipos; todo lo que una corrida hace distinto según el alcance lo
responde el alcance (reglas, adopción, `Retention`, recuerdo, testigo, propuesta, excepción sin uso):

- **Completo**, `FullScope(label, files, tests)` (`audit`; `check` de un proyecto de un solo módulo): todo el reactor. Corren también las reglas de
  proyecto, se adoptan reglas nuevas, se podan las entradas de archivos que ya no existen (cuentan como `solved`),
  se liberan las entradas cubiertas por excepciones firmadas, y una excepción que no cubre nada es rojo.
- **Parcial**, `PartialScope(label, files)` (`check` de un módulo, `quick`): sólo reglas por archivo. Las entradas de la baseline fuera del alcance
  se conservan intactas: una corrida parcial no puede distinguir "borrado" de "fuera de alcance".

### 3.5 Adopción de reglas nuevas

Una regla que llega a un proyecto ya congelado (no figura en `frozen`) se congela sola en la siguiente corrida
**completa**, con una nota en el reporte, y se agrega a `frozen` conservando la fecha (el paso `Adoption` del motor,
`BaselineStore.extendFrozen`). Las parciales la saltan con nota, para no tomar un módulo por el proyecto. Así se
agregan reglas a un proyecto en marcha sin ponerlo en rojo de golpe: 0.2.0 adoptó nueve reglas en zx-lift
(15.848 hallazgos) en un `audit` de 34 s.

### 3.6 Excepciones

Una excepción es una **decisión humana, explícita y con límite**, en `.cerco/exemptions.yaml` (SnakeYAML a beans,
`ExemptionsFile`). Cada entrada:

- `rule`: un id conocido;
- `target`: glob sobre la ruta relativa a la raíz (`PathMatcher` de `glob:`);
- `reason`: al menos 20 caracteres;
- `category`: `false-positive`, `migration` o `decision`;
- **exactamente un límite** (`Limit`, interfaz sellada): `until` (fecha), `untilVersion` (versión del proyecto,
  comparada con `VersionOrder`) o `budget` (máximo de hallazgos cubiertos).

Tope: 10 (`maxExemptions`). Vencida, o pasada de presupuesto = rojo. En corrida completa, una excepción que no cubre
nada = rojo: sólo serviría para esconder la próxima violación. `explain` imprime un archivo de ejemplo válido
(`ExemptionsFile.EXAMPLE`), porque un agente tuvo que leer el bytecode para adivinar el formato.

Una excepción cubre sólo hallazgos **nuevos**… y desde `ee5db5e`, también lo congelado: en corrida completa y con
firma válida, las entradas de la baseline que una excepción cubre **salen** de la baseline y vuelven como hallazgos
cubiertos por ella (`engine/Signed.releases`, `baseline/FullRetention`). La deuda tolerada en silencio pasa a ser decisión
explícita con motivo y vencimiento. Ojo: si después la excepción vence, la corrida es roja por el *problema*
"exemption … expired", pero los hallazgos siguen listados como exceptuados (`Exempting` los cubre igual) y no vuelven
a la baseline. `exemptions.yaml` está en `.cerco/sealed/` y el agente no puede tocarlo, así que todo problema de las
excepciones espera a una persona (`RunLog.waits` con `exemptions`): vencida o pasada de presupuesto, una que ya no
cubre nada, el tope superado, el archivo ilegible o una entrada mal escrita. Como no hay hallazgos *nuevos*, el hook
lo trata como rojo humano (§3.8): deja pasar y le muestra la línea a la persona; sólo el build y la CI quedan rojos.
Renovar o quitar es decisión humana.

### 3.7 Firma (`approve`)

Ninguna excepción aplica sin firma. `mvn cerco:approve`:

1. exige una terminal interactiva (`io/Terminal`: `System.console()` y, en Java 22+, `Console.isTerminal()` por
   reflexión, porque desde 22 `console()` responde aunque los flujos sean pipes; el plugin compila con release 17);
2. valida el YAML y lista lo que se va a firmar;
3. pide que se escriba exactamente `yes`;
4. escribe `.cerco/approved` (properties): SHA-256 del YAML, SHA-256 de la configuración si no es la de defecto,
   quién (`GIT_AUTHOR_NAME` o `user.name`) y cuándo.

Si el YAML cambia, el hash no coincide y **ninguna** excepción aplica hasta que alguien vuelva a firmar.

**Configuración también firmada**: `model/Settings` tiene `DEFAULTS` y una `fingerprint()` canónica. Cualquier
diferencia (techos, sufijos, prefijos de fábrica, globs de generado, tope de excepciones, `includeTests`,
`disabledRules`) es un aflojamiento y es rojo hasta que un humano la firme.

### 3.8 Rojo humano

Si no hay hallazgos nuevos ni autopsias debidas y **todo** problema es de los que sólo una persona destraba (los que
el paso que los dice registra con `RunLog.waits`: excepciones o configuración sin firma, cualquier falla de las
excepciones, propuesta de superficie completa, autopsia `none:`, cambio de baseline; `Outcome.onlyAPersonCanClear()`), bajo `-Dcerco.hook=true` el hook
**deja terminar** y le muestra a la persona la línea de `Summary` (§4.2): no hay código que arreglar y `.cerco/sealed/`
no es del agente. El build sigue rojo. Hoy todo problema que dice el motor espera a una persona, así que lo que el hook
no deja pasar son los hallazgos nuevos y las autopsias debidas; un problema que no espere a una persona (ninguno lo
hace hoy) también sería un rojo común bajo hook. Nació de un `Stop` que
entraba en bucle diciéndole "Fix the code" a un agente que no tenía código que arreglar.

### 3.9 Código generado y alcance de fuentes

Se analizan los *compile source roots* de cada módulo del reactor (más los de test si `includeTests`). Se excluye lo
que cae en los globs de `generated` (`**/target/**`, `**/generated-sources/**`, `**/generated/**`) y todo archivo con
algún tipo anotado con una anotación cuyo nombre termina en `Generated` (`engine/Generated`).

---

### 3.10 Autopsia

Primera regla nacida de una autopsia: `flag-driven-from-outside` (0.4.0), de la autopsia de oozx
`2026-11-10-no-instanceof`. Segunda, y la primera que la deuda de §3.10 obligó a construir: `ask-then-tell` (0.6.0),
de `2026-11-10-flag-driven-from-outside` (salir del HALT copiado en los dos caminos de interrupción de oozx).
Tercera: `property-shuffle` (0.8.0), de `2026-11-10-ask-then-tell` (el protocolo de los flip-flops de interrupción,
IFF1 guardado en IFF2 y devuelto por RETN, escrito por los que llaman como `state.setIff1(state.isIff2())`). Cuarta: `notified-by-caller` (0.9.0), de
`2026-11-10-flag-driven-from-outside-3` (pausar la máquina y avisarlo eran dos pasos de quien llamaba, y los que no
avisaban pausaban en silencio). Quinta: `borrowed-mode` (0.10.0), de `2026-11-10-flag-driven-from-outside-4` (un par
de registros guardaba, apagaba y restauraba el `listening` de cada mitad para escribirla sin que la oyeran). Sexta: `refiltered-by-type` (0.11.0), de `2026-11-10-no-instanceof-2` (el escritorio
recorría todas sus ventanas buscando las máquinas en cada pregunta, y así tenía dos respuestas para la máquina en uso). Séptima: `key-holds-value` (0.12.0), de
`2026-11-10-method-length` (el core de cada máquina se construía con ella y además se registraba al lado en un mapa
del escritorio). Octava: `enum-decided-outside` (0.13.0), de `2026-11-10-no-switch` (los cuatro bordes donde se pega
una ventana se decidían con switches en cuatro métodos de la ventana, cada uno con su copia de la geometría).


La idea de Fernando: los hallazgos son síntomas de modelo faltante, y arreglarlos para cumplir la letra de la regla
deja la causa en su lugar. Cada arreglo tiene que terminar en un análisis de la causa, y ese análisis es la fuente de
las reglas nuevas. Para que no dependa de la buena voluntad del agente, es determinista:

- `Engine.reconcile` calcula qué claves salieron de la baseline en esta corrida (`Solved`): las que bajaron de cuenta,
  las de archivos borrados en una corrida completa, y las de techos que desaparecieron. No cuentan las liberadas por
  una excepción firmada ni los techos que sólo bajan.
- `OwedLedger` escribe la deuda en `.cerco/autopsies/<fecha>-<regla>.owed` (la regla y las claves). Está bajo `.cerco/`,
  así que el `deny` del editor y el `guard` del shell ya la protegen. Una regla con autopsia abierta suma las claves
  nuevas a esa misma.
- `Catalog` escribe el formulario en `autopsies/pending/<id>.md` desde `Template`, con la sección `Symptom` regenerada
  por cerco en cada corrida. Si falta, lo vuelve a escribir.
- `FormCheck` valida: causa de 150 caracteres que no repita una archivada, dos lugares `ruta:línea` que existan
  (`ReferenceIndex`) con uno fuera de lo arreglado, otros lugares o `none`, principio, y regla candidata (`rule:`,
  `covered-by:`, `none:` o `same-as:` de una archivada). La regla candidata es un `Candidate` (tipo sellado: cada
  variante sabe qué le falta decir); `Candidate.parse` es el único que lee esos prefijos. Lo que está dentro de
  comentarios HTML es la guía de la plantilla y no cuenta: el formulario lo lee `form.MarkdownForm`, el mismo que
  lee la propuesta de superficie (`surface.ProposalForm`), y los campos se validan con `form.FieldRule`.
- Completo, se mueve a `autopsies/` y la deuda se borra. Incompleto, es un `Owed` en el `Outcome`: rojo, y a
  diferencia del rojo humano el hook no lo deja pasar, porque es tarea del agente.
- `Backlog` y el goal `autopsies` ordenan las reglas propuestas por cuántas autopsias las piden.

- Proponer no alcanza (0.5.0): `Backlog.unbuilt` compara las reglas que piden las autopsias archivadas con
  `RuleCatalog.known()` (todas, apagadas o no, y las candidatas de `CandidateCatalog`) y cada una que falta es un `Owed` más, con id `rule-<regla>`: rojo del
  agente, como una autopsia pendiente. El mensaje dice dónde está el código de cerco (`cerco-source.properties`,
  filtrado por Maven con `${project.basedir}` al compilar) y el camino: regla y tests en una rama, tests de cerco
  verdes, versión nueva, `mvn install`, versión nueva en el pom del proyecto; la regla llega y congela sus hallazgos
  como cualquier otra (§3.5). Sólo una persona la descarta: `declinedRules` en la configuración, que como todo
  apartamiento de los defaults vale sólo con firma.

- El atajo más barato (0.7.0): `rule:` cuesta construir la regla y `none:` no costaba nada, así que el agente podía
  cerrar cada autopsia diciendo que ninguna regla la atraparía. Ahora un `none:` completo no se archiva: queda en
  `Settled.awaiting` como problema (rojo humano: el hook lo deja pasar, el build no) hasta que una persona lo lee y
  firma con `approve`, que lo archiva. Espera uno solo a la vez: mientras espera, `FormCheck` le pide a cualquier otro
  `none:` que proponga una regla. Y `same-as:` tiene que nombrar una autopsia que pida una regla
  (`Backlog.proposes`, siguiendo la cadena): no sirve para colgarse de un `none:` ya firmado.

Riesgo conocido: si cada arreglo cuesta una autopsia, el agente puede preferir no arreglar deuda vieja. Lo mitigan
una autopsia por regla (no por hallazgo) y `same-as:`. La configuración `autopsies` (true) la apaga, con firma.

### 3.11 Testigo: aflojar una regla no es arreglar el código

Desde que el agente vigilado escribe el código de cerco (§3.10), podría aflojar una regla en vez de arreglar su
código. `engine/Witness` guarda, junto a la baseline, en su `baseline/DigestBook`:

- `digests`: `digest<TAB>archivo` del código de cada archivo leído (SHA-256 del árbol impreso por JavaParser, sin
  comentarios ni formato; del texto si no parsea). Lo calcula `Parser`, en paralelo, y viaja en `ParsedFile`;
- `self`: `project`, el digest de todos los archivos en la última corrida completa, y `defaults`, el de
  `Settings.DEFAULTS.fingerprint()` del cerco que guardó la baseline.

Lo que sale de la baseline (`Solved`) pasa por `Witness.fixedInWhole` (o `fixedInPart`, que no juzga el proyecto entero; lo elige el `Scope`): una clave de regla por archivo cuyo archivo
tiene el mismo digest que la última vez, o una de regla de proyecto sin que ningún archivo haya cambiado desde la
última completa (las reglas de proyecto dependen de otros archivos, por eso no alcanza el del suyo), se anota en
`loosened` y no pide autopsia. Son problemas de rojo humano (§3.8), junto con una regla de `frozen` que el cerco no
conoce y unos defaults con otro digest (cada mensaje lo da quien lo sabe: `Witness`, `DigestBook`,
`LooseningRecord`). `approve` los muestra y, con el `yes`, `Witness.accept` los acepta: saca las
reglas idas de `frozen` con sus baselines, registra los defaults y vacía `loosened`.

Límite: el digest es del código, no del comportamiento; un cambio trivial del archivo (renombrar una variable) junto
con la regla aflojada pasa. Atrapa el caso grueso: una regla que deja de ver hallazgos en archivos que nadie tocó.

## 4. Integración con Claude Code

### 4.1 Qué escribe `install-hooks`

`InstallHooksMojo` mezcla en `.claude/settings.json`, sin romper lo que haya e idempotente (cada hook lleva un
marcador, `HookSpec.marker`; `ClaudeSettings` reemplaza el propio y respeta los ajenos):

| evento | matcher | comando | timeout |
|---|---|---|---|
| `PreToolUse` | `Bash` | `java -cp <jar> com.fpetrola.cerco.hooks.HookMain guard` | 20 s |
| `PostToolUse` | `Edit\|Write\|MultiEdit\|Bash` | `... HookMain quick --mvn <maven.home>/bin/mvn` | 240 s |
| `Stop` | — | `... HookMain audit --mvn ...` | 900 s |

y reglas `deny`: `Edit(.cerco/**)`, `Edit(.claude/settings.json)`, `Bash(*-Dcerco.skip*)`.

El `java` es el de la JVM que corrió Maven y el jar es el del plugin en `~/.m2`: **rutas absolutas de esta máquina**.

### 4.2 `HookMain`

Punto de entrada sin Maven y sin dependencias: por eso existe el paquete `json` (un parser JSON mínimo propio) en vez
de usar Jackson, que sí usan `ClaudeSettings` y `JsonReport` dentro de Maven. El guard corre con `java -cp jar`, sin
el classpath del plugin. Cada objetivo es un `HookGoal` (`GuardGoal`, `QuickGoal`, `AuditGoal`) que sabe su nombre
y su respuesta; `HookMain` busca el del primer argumento en una lista.

- `guard`: decide en la misma JVM (~60 ms) y, si niega, imprime el JSON de `permissionDecision: deny` (`Decision`).
- `quick`: `HookInput.use()` dice qué llamada fue (`ToolUse`): un `Edit`/`Write` de algo que no es `.java`
  (`FileUse`) sale en 0; un `Bash` (`BashUse`) lee el comando con `ShellCommand` y sólo si **escribe algo** lanza
  Maven (un comando que sólo lee cuesta 60 ms); sin entrada (`Blank`), lanza Maven.
- `audit`: lanza Maven.
- Maven se lanza como `mvn -q -o -B -f <root>/pom.xml -Dcerco.hook=true com.github.fpetrola:cerco:<goal>`
  con el JSON del hook por stdin (`MavenRun`). `MAVEN_OPTS` es **fijo**, `-Xmx1g -Dstdout.encoding=UTF-8
  -Dstderr.encoding=UTF-8`, nunca el heredado: un agente de depuración esperando conexión, un puerto tomado o un
  `-Dcerco.skip` ahí colgarían, romperían o saltearían el cerco. Lo que vuelve es un `GateRun`: verde si Maven sale
  con 0; si no, el reporte (`MavenOutput.forAgent()`: la salida sin el ruido de Maven/JVM ni el prefijo `[ERROR] `) y
  el veredicto (`MavenOutput.verdict()`: el `<msg>` de la línea `Failed to execute goal ... : <msg> -> [Help 1]`, que
  bajo hook es la línea de `Summary`; o la última línea no vacía si lo que habló fue la JVM o Maven y no el mojo).
- La línea y el reporte salen de **la salida de Maven, no de archivos**: es de esta corrida por construcción (un plugin
  que se rompe antes de escribir no deja pasar un reporte viejo como nuevo), el hook no tiene que saber qué label
  escribe cada goal, y dos `quick` en paralelo no se pisan. El `.txt` en disco es para la persona; el hook no lo lee.
- Rojo → JSON de una línea en stdout y exit **0** (con exit 2 Claude Code ignora el JSON y vuelca stderr entero en la
  pantalla y en el modelo: la inundación de antes). `HookReply` arma cada respuesta:
  - `quick` (`PostToolUse`): `systemMessage` = la línea, que sólo ve la persona, y
    `hookSpecificOutput.additionalContext` = el reporte, que sólo ve el agente. No bloquea: el agente lo lee como
    instrucción y arregla.
  - `audit` (`Stop`), primer rojo o rojo que cambió: `decision: block`, `reason` = la línea y
    `hookSpecificOutput.additionalContext` = el reporte. El turno sigue. Claude Code muestra cualquier bloqueo del `Stop`
    como **"stop hook problem · ctrl+o to see"**: es una línea, y `ctrl+o` muestra el detalle.
  - `audit` con `stop_hook_active` y **el mismo** rojo (`LastStop` compara el reporte entero sin los `N ms`, no la
    línea): sólo `systemMessage` = "cerco is still red with the report the agent was stopped with; the session ends
    here for a person: <línea>". La sesión termina sin bucle; la persona ve una línea, no el reporte otra vez.
  - Verde: nada en stdout, exit 0 (y `audit` borra `LastStop`).
  - Rojo sólo humano (§3.8): el mojo pasa, pero Maven corre con `-q` y sus `[WARNING]` no llegan; por eso
    `GateVerdict` dice además la línea de `Summary` como error (lo único que `-q` deja pasar) con la marca
    de `model.HookNotice` (`cerco hook notice: `), el único tipo que comparten el gate y el hook. Con exit 0,
    `MavenRun` busca esa línea (`MavenOutput.notice()`, que la lee con `HookNotice.parse`) y el
    `GateRun` verde la lleva como veredicto; `quick` y `audit` contestan `HookReply.notice`: sólo `systemMessage` con la
    línea, sin bloquear ni contexto para el agente (`audit` borra `LastStop` igual que en verde). Un verde sin marca
    no imprime nada.
- `Excerpt` recorta el reporte para `additionalContext`: Claude Code acepta hasta 10.000 caracteres y, pasado el tope,
  guarda el texto en un archivo y pasa un adelanto de 2.000, peor que recortar acá. Si no cabe en 9.500, se corta en
  el último fin de línea y se agrega `[cerco cut the report here: <k> of <n> characters shown] <línea>`: el titular va
  primero, lo que se pierde es la cola, y la línea nombra el archivo con el resto.
- Verificado con Claude Code 2.1.334 (`wiki/plans/cerco-hook-mensaje-corto-f0-resultados.md`): `systemMessage`
  nunca llega al modelo; `additionalContext` llega entero hasta el tope, en `PostToolUse` y en `Stop`; el agente
  actúa sobre él sin `decision: block`.
- JSON ilegible en la entrada → deja pasar (exit 0) con un aviso: un hook roto no debe trabar al agente.
- La raíz es `CLAUDE_PROJECT_DIR`.

### 4.3 `quick`: qué archivos mira

`QuickMojo` (con `ChangeLookup`, que lee la entrada del hook con el parser `json` propio, sin `hooks`): si el hook nombra un archivo (`tool_input.file_path`), ese. Si no (comando de shell, o una persona en
una terminal), los `.java` que git ve modificados, cambiados, agregados o no rastreados (`GitTree`, que le pregunta al `git` de la línea de comandos: JGit 6 no entendía los worktrees enlazados).
En ambos casos se intersecan con las fuentes del reactor (`ScopeChoice.touched`), así que un `.java` fuera de los source roots no se mira.

Esto nació en 0.2.0: la sesión de cerco-demo escribió casi todo por heredocs y Python, y el `quick` de 0.1.0, que
sólo miraba `Edit|Write`, nunca corrió.

### 4.4 El guard lee el shell como un shell

`ShellLexer` tokeniza (comillas, escapes, redirecciones, separadores `;` `&&` `||` `|` y saltos de línea; cada tipo de
token sabe aplicarse a sí mismo al `SimpleCommandBuilder`: polimorfismo, no `switch`), y `ShellCommand` lo agrupa en
`SimpleCommand`s; cada manera de escribir es un `Writer` que conoce su comando (`NamedWriter`, `InPlaceWriter`,
`GitWriter`, `FindWriter`, `XargsWriter`). Se niega sólo una **escritura real** a `.cerco` o `.claude/settings.json`:

- comandos que escriben (`rm`, `mv`, `cp`, `tee`, `truncate`, `install`, `rsync`, `ln`, `chmod`, `chown`, `touch`,
  `dd`, `shred`, `unlink`, `rmdir`, `mkdir`, `patch`), redirección a esos paths, `sed -i` / `perl -i`;
- intérpretes (`python`, `ruby`, `node`, `perl`, `php`, `sh`, `bash`, `zsh`, `eval`, `jq`, `yq`, `sqlite3`) cuya línea
  los menciona;
- `git checkout/restore/rm/clean/stash/reset/update-index/mv/apply/revert/switch` sobre ellos;
- `find … -delete/-exec/-execdir/-ok/-okdir`, `xargs` con un escritor después de un comando que los nombró;
- con prefijos `sudo`, `command`, `exec`, `nohup`, `time` o asignaciones `VAR=…` delante, igual;
- cualquier escritura después de un `cd` adentro.

Leer, listar, diffear (`cat`, `git diff`, `ls`, `2>/dev/null`, `>&2`) pasa. Es una aproximación de shell, no un
shell: alcanza para distinguir escribir de mencionar. Aparte, `-Dcerco.skip` se niega **siempre**, por simple
coincidencia de texto (aunque aparezca en un `grep`): es el interruptor del cerco.

### 4.5 Anti-borrado

Si `.cerco/baseline/frozen` está en el `HEAD` de git pero no en disco (`GitTree`), `check`, `audit` y `quick` se
niegan a recongelar y piden `git checkout -- .cerco/baseline`. Sin esto, borrar la baseline sería la forma más corta
de "arreglar" todo.

### 4.6 Las murallas

1. **Hooks**: rápidas y en el momento; evitables sólo editando `settings.json`, que está denegado.
2. **Build**: `check` en `verify`, por módulo.
3. **CI**: `audit` sin tope de tiempo. Es la muralla que no se puede saltear. Pre-commit no: sería un script.

---

## 5. Arquitectura

### 5.1 Paquetes (`com.fpetrola.cerco`)

| paquete | qué tiene |
|---|---|
| `model` | `SourceFile` (ruta absoluta + nombre relativo a la raíz), `ParsedFile`, `Finding`, `Measure`, `Harvest` (`FoundHarvest`, `MeasuredHarvest`: lo que produjo una corrida de una regla), `Ledger`, `LedgerShelf`, `Bookkeeping` (`Counted`, `Ceilinged`, `SignedOnly`), `Narrowing`, `Retention` (interfaz; `FullRetention`/`PartialRetention` en `baseline`), `Settled`, `Key` (la clave de un hallazgo), `Where` (archivo, línea y miembro de un sitio), `Settings`, `MissingModel`, `Reading` (la hipótesis elegida para un hallazgo), `Layout` (dónde guarda cerco cada archivo: `.cerco/` y `target/cerco`), `HookNotice` (la línea marcada con que el gate, cuando el hook deja pasar, le pasa el resumen al hook; junto con `Layout`, lo único de `model` que alcanzan los hooks), `Frozen` (las claves que la baseline congeló de una regla, sin leer su archivo), `Digest` (SHA-256) |
| `project` | `Project` (lo que el proyecto declara: tipos, familias, visitors, módulo), `Declared`, `Family`, `TypeName`/`ImportTable` (de quién es un nombre de tipo), `Names` (con qué tipo se declaró un valor), `Recall` (lo aprendido, guardado para `quick`), `Dispatch` y `Body` (cómo se despacha un método y qué hace su cuerpo), `Kind`, `Offer`, `Visited` (un visitor por su forma y la familia que visita), `Fitting` (los tipos del índice que encajan con un mensaje: por partes, por nombre, por visitor), `ConceptWord` (`ruleId` es el concepto `rule`) |
| `rules` | `Rule`, `Inspection`, `CollectingRun`, `GatheringRule<S>`, `SiteRule<S>`, `FoundInPlaceRule`, `ProjectRule<S>`, `BudgetRule`, `Spot` (línea y miembro de un nodo, como lo nombran las claves), `Call`, `Method`, `FieldRef`, `DeclaredType`, `Overload`, `Accessor` (las variantes con nombre de setter y getter): el vocabulario AST de las reglas, `Place`, `PackageGraph`, las reglas (58 activas con los defaults, 17 candidatas), `Suggestion`/`SuggestedName`/`ConceptName` (lo que un mensaje ofrece como modelo, siempre como sugerencia), `TypeTestCollector`, `QuestionReader`, `Carrier`/`CarrierIndex`, `Loose`, `TypeLineRule` (lo que comparten las candidatas de modelo), `RuleCard` (lo que una regla dice de sí misma), `CardedRule`, `RuleCatalog`, `CandidateCatalog` |
| `measure` | `MethodShape`, `TypeShape`, `NameScope`, `Forwarding`, `ObjectProtocol`, `StaticEntrance` (una sola definición de cada medida, para las reglas y el espejo), `Spread`, `Profile`, `ProfileMap` (el espejo de `survey`, por módulo) |
| `engine` | `Parser`, `Generated`, `SourceTree` (recorrido + globs), `Feed`, `Pass` (una `Inspection` por regla; también la usa `Survey`), `Tally`, `Scope` (`FullScope`, `PartialScope`), `Signing` (excepciones y firma: lo que lee una corrida como `Signed` y lo que escribe `approve`), `Signed`, `Witness` (lo arreglado frente a lo aflojado, §3.11; `LooseningRecord`, `DigestSheet`), `RunLog`, los pasos de la corrida (`Reading`, `Adoption`, `Ledgering`, `ExemptionStep`, `AutopsyDebt`, `SurfaceProposalStep`, `Witnessing`), `Outcome`, `Engine`, `Workspace` (la raíz de composición: arma una vez, desde un `Layout`, la baseline, el catálogo, la firma, las autopsias, el testigo, el sello y los pasos del `Engine`, que los recibe en vez de construirlos; la baseline y el sello no se prestan: `explained(CatalogReading)` y `droppedFromSeal()` son operaciones) |
| `approval` | `ApprovalSession` (el guion de `approve`: muestra, pregunta y firma), `Ballot` (dónde lee y contesta la persona), `ApprovalRefused` (el mensaje con que falla el goal) |
| `baseline` | `BaselineStore` (el `LedgerShelf`), `DigestBook` (digests de código y de cerco, §3.11), `CountedLedger`, `CeilingLedger`, `SignatureLedger`, `FullRetention`, `PartialRetention`, `Multiset`; por dentro, `Reconciler`, `CeilingReconciler`, `Reconciliation` |
| `exemptions` | `ExemptionsFile` (+ `ExemptionsDocument`/`ExemptionEntry`, los beans de YAML), `Exemption`, `Limit`, `VersionOrder`, `Context`, `Verdict`, `Exempting`, `Unused` (qué es una excepción que no cubrió nada), `Applied`, `Loaded`, `Approval` |
| `report` | `ConsoleReport` (lo que lee el agente), `GateVerdict` (verde, rojo que el hook deja pasar, rojo; dicho con una `Voice`), `JsonReport` (`target/cerco/<label>.json`), `ExplainText` (lo que imprime `cerco:explain`), `BacklogText` (`cerco:autopsies`), `SurveyReport` |
| `hooks` | `HookMain` y sus `HookGoal`, `HookInput`/`ToolUse`, `Guard`, `Decision`, `ShellCommand`/`ShellLexer`/`SimpleCommand`/`Writer`, `MavenRun`, `MavenOutput` |
| `json` | parser JSON mínimo para `HookMain` |
| `io` | archivos y procesos, solo JDK: `Attempt` (el único lugar que atrapa `IOException`, con el mensaje de quien llama), `TextFile`, `KeyValueFile`, `Directory`, `Subprocess`, `Terminal`, `StdinText` |
| `maven` | los mojos, adaptadores finos (`AbstractCercoMojo`, `ReportGoal` para los que sólo imprimen, `CheckMojo`, `AuditMojo`, `QuickMojo`, `ApproveMojo`, `InstallHooksMojo`, `ExplainMojo`, `AutopsiesMojo`, `SurveyMojo`), `MojoContext` (raíz, `Layout`, settings, `Workspace` y fuentes, una vez por ejecución), `ScopeChoice`/`ModuleRoots` (reactor, módulo o archivos tocados), `BaselineGuard`, `ConsoleBallot`, `LogVoice`, `ChangeLookup`, `ClaudeSettings`, `HookSpec`, `GitTree`, `RootLocator`; no importa `hooks` |

Dependencias de runtime: JavaParser, Jackson, SnakeYAML. Maven es `provided`; `git` se usa como comando.

### 5.2 Una corrida (`Engine.run`)

`Engine.run` es una lista de pasos con nombre, que `Workspace` arma una vez y le entrega; lo que cada paso tiene para
decir además de hallazgos (notas y problemas) va a un `RunLog` de la corrida, en el orden en que se dice.

1. `Reading`: elige las reglas (todas si el alcance es completo, sólo las `perFile` si no) y, si hay baseline,
   `Adoption`: reglas sin congelar se adoptan (completo) o se saltan con nota (parcial).
2. `Feed` parsea y entrega cada archivo a cada `Inspection` (`Pass`); al final cada regla entrega su `Harvest`.
   Ninguna regla escribe: el `Harvest` de `SealedSurface` en una corrida que vio todo trae, como `Aftermath`, el
   mantenimiento del sello (`SealUpkeep`) con lo que ofreció cada módulo, y el `Pass`, terminados los ledgers, lo
   cumple (adopta el sello que no había, achica lo que ya no se ofrece).
3. `ExemptionStep`: carga excepciones y firma (`Signed`): problemas de YAML, firma ausente o vieja, configuración sin
   firmar.
4. `Ledgering`, por regla, su `Ledger`: la `Retention` del alcance decide qué entradas de la baseline siguen (fuera de alcance, o en alcance y
   no liberadas), cuáles son de archivos desaparecidos (sólo en completo); `CountedLedger`/`CeilingLedger` cruzan
   con los hallazgos y reescriben su archivo si cambió; `SignatureLedger` deja los hallazgos esperando firma.
5. `Witnessing` separa lo arreglado en el código de lo aflojado (§3.11) y `AutopsyDebt` pide autopsias por lo
   arreglado.
6. Si la firma es válida, `Exempting` aplica las excepciones a lo nuevo y las juzga (vencida; vacía según el
   `Unused` del alcance: `STALE` en completo, `UNSEEN` en parcial).
   `SurfaceProposalStep` asienta la propuesta de superficie y decide si sus hallazgos esperan firma.
7. `Witnessing` guarda los digests leídos y dice lo que sólo una persona resuelve. `Outcome`: nuevos, exceptuados, resueltos, congelados, notas, problemas, milisegundos. Verde = sin nuevos y sin
   problemas.

`freeze` es lo mismo sin reconciliar: todo lo encontrado pasa a la baseline. Lo dispara `check`/`audit` si no hay
baseline, siempre sobre el **reactor entero** aunque el goal sea de un módulo.

`AbstractCercoMojo.gate` corre el motor, escribe el JSON y le pasa el `Outcome` a `GateVerdict`, que lo dice con el
log de Maven y devuelve el motivo con que falla el build si es rojo; bajo `cerco.hook`, si todo lo rojo espera a una
persona, avisa, marca la línea para el hook y pasa (§3.8, §4.2). Antes, `BaselineGuard` frena si la baseline se borró y congela si no existe. `RootLocator` ubica la raíz: el ancestro más cercano con `.cerco/`, o el
directorio desde donde se lanzó Maven.

### 5.3 Memoria

`Feed` parsea en paralelo por chunks acotados en bytes (768 KB o 16 archivos, lo que llegue primero; un gigante
generado viaja solo), y entrega en orden de nombre de a uno. Cada regla ve un árbol y lo olvida; las de proyecto
guardan sólo lo que necesitan en su estado `S`. Por eso los 52 MB de zx-lift entran en 768 MB de heap.

### 5.4 El reporte

`ConsoleReport` está escrito para que el agente actúe: titular (`cerco RED: N new finding(s) in <alcance> (archivos,
frozen, solved, exempted, problems, ms)`), luego por regla el principio, el remedio (`do:`) y hasta 25 hallazgos con
`archivo:línea`, después problemas y notas, y un cierre que distingue "arreglá el código; las excepciones no son
tuyas" de "esto es de un humano, avisale y seguí".

Cada corrida (verde o roja, hook o no) escribe ese mismo texto en `target/cerco/<label>.txt`, al lado de
`target/cerco/<label>.json` (`Layout.text(label)`): `quick.txt`, `reactor.txt` para `audit`, `<módulo>.txt` para
`check`. `Summary` es la línea que lo resume para una persona, sin tiempos para que dos rojos iguales digan lo mismo y
con la ruta relativa a la raíz. Dice qué bloquea, no solo cuántos:

```
cerco RED in <label>: waits for you: [edit exemptions.yaml, then ]`mvn cerco:approve` (<qué>, ...); <hallazgos>; <a> autopsy(ies) owed; <p> [other] problem(s) — details in target/cerco/<label>.txt
```

Primero lo que solo una persona destraba: los problemas que el paso que los dice registra como de una persona
(`RunLog.waits`, que da un `Waiting(what, problem)` en `Outcome.forPerson`), sin leer su texto: `surface proposal`
(la propuesta completa), `unsigned exemptions or configuration` (firma de exemptions.yaml o de la configuración del
pom), `exemptions` (una excepción vencida, pasada de presupuesto o que ya no cubre nada, y las fallas del archivo: tope,
ilegible, entrada mal escrita), `autopsy with no rule` (autopsia `none:`) y `baseline change` (reglas que ya no están, defaults cambiados,
hallazgos que una regla dejó de ver). Cada `<qué>` se nombra una vez. Firmar no arregla una excepción: cuando hay
algo de `exemptions` (`Waiting.editedFirst()`, `Outcome.editedFirst()`), la línea pone `edit exemptions.yaml, then` antes
de `mvn cerco:approve` y el aviso del hook que deja pasar dice `until a human edits exemptions.yaml and signs with`;
los demás `<qué>` sólo piden la firma. `RunLog` ya no tiene `problem`: todo problema se dice
con lo que espera. Después los hallazgos nuevos: uno o dos se
nombran `<regla> <Archivo>.java:<línea>` (nombre simple del archivo); más, `<n> new finding(s) in <f> file(s) (<k>
<regla>, ... las 4 con más hallazgos, +N more)`. Luego las autopsias debidas y los demás problemas (`other` cuando
hubo algo para una persona; `Outcome.otherProblems()`, la única cuenta de los problemas que no esperan a una persona;
el constructor de `Outcome` rechaza con `IllegalArgumentException` un `Waiting` cuyo problema no esté entre los
problemas). Las partes en cero se omiten y la línea no pasa nunca de 300 caracteres (`Summary.LIMIT`): si pasaría, las
partes se cortan con `…` y la ruta queda; si el encabezado y la ruta solos ya pasan, se corta el encabezado (el label)
con `…`, y si la ruta sola pasa, se corta todo. Ningún corte parte un par sustituto. Ejemplo:

```
cerco RED in reactor: waits for you: `mvn cerco:approve` (surface proposal); unpromised-member Guia.java:10 — details in target/cerco/reactor.txt
```

El reporte de consola y el JSON no cambian: `forPerson` es solo para esta línea. Bajo hook es el mensaje de la falla del mojo (o la línea marcada para la persona cuando el hook deja pasar, §4.2); fuera del hook el mensaje sigue siendo
"...; the report is above" y la consola no cambia.

### 5.5 Auto-aplicación

`SelfCheckTest` pasa las fuentes del plugin (`src/main`) por todas sus reglas activas, sin baseline: hasta 0.36.0 cerco
no tuvo deuda congelada propia. Desde 0.35.0 se juzga más alto que los defaults: techos de 300 líneas por archivo y 35 por
método, y además la candidata `dispatch-by-key`, que cerco ya cumple (el trinquete que quedó en verde sin congelar
nada; lo que no entró, con su medida, está en `wiki/plans/cerco-oop-refactor-backlog-reglas.md`). Toda regla nueva
se aplica primero a cerco. Ya obligó a quitar casts (`ClaudeSettings`, `Terminal`), una cadena de `if`, métodos
clonados (de ahí `ProjectRule<S>`) y un `boolean` ignorado. Es la mejor evidencia de que las reglas se pueden vivir.
Se hace con un test y no con el goal propio para no depender de una
versión anterior instalada.

Desde 0.37.0 cerco sí tiene deuda propia, y con trinquete. Las reglas adoptadas de la gramática encontraron sitios que
cerco ya tenía; están en `src/test/resources/selfcheck/frozen.txt`, una línea por sitio: `regla clave`, o `regla clave
medida` para los techos. Se comparan como multiconjunto: un sitio que no está, un segundo sitio con una clave ya
listada o una medida que sube da rojo; un sitio que desaparece o mide menos también da rojo, para que la lista sólo
baje. Sólo pueden figurar `method-statements`, `method-parameters`, `method-decisions`, `type-fields`,
`optional-asked` y `optional-to-null`. Agregar una línea es una edición a mano de una persona;
`-Dselfcheck.freeze=true` sólo poda (quita lo resuelto, baja lo que se achicó), nunca agrega, y termina en rojo con
"lista reescrita, revisar diff". Un sitio que se queda no se congela: se firma en `SIGNED`, con quién y por qué. Un
valor `PENDING SIGNATURE: <motivo>` es una propuesta que espera a la persona: el test la imprime y no falla
(`AbstractCercoMojo` bajo `type-fields`, hoy pendiente).

---

## 6. Decisiones y por qué

- **Trinquete en vez de todo o nada.** Un proyecto con 70 mil violaciones (zx-lift) tiene que poder adoptar el cerco
  hoy. Lo que importa es que la deuda no crezca y que baje.
- **Claves sin número de línea, multiset.** Estabilidad ante refactors. El precio: dos violaciones idénticas en el
  mismo método son intercambiables (si se arregla una y aparece otra igual, no se ve). Aceptado.
- **Reglas de proyecto fuera del `quick`.** Costarían el proyecto entero por edición. Las atrapan `audit` en el
  `Stop` y la CI.
- **Excepciones humanas por construcción, no por prosa.** La terminal es el mecanismo; la frase en el reporte es
  sólo refuerzo. Las tres capas (deny del editor, guard del shell, anti-borrado) cierran los atajos.
- **Aflojar la configuración también se firma.** Si no, `disabledRules` en el pom sería la excepción sin firma.
- **Una excepción que no cubre nada es rojo.** Sólo serviría para esconder la próxima violación.
- **Excepciones liberan lo congelado** (`ee5db5e`). Si no, una excepción sobre deuda congelada nunca cubría nada y
  era rojo; y la deuda tolerada en silencio no se volvía decisión explícita.
- **Sin resolución de tipos (sin symbol solver).** Más rápido y sin classpath, pero ciego a tipos:
  `no-ignored-result` resuelve por nombre y aridad dentro del proyecto y excluye nombres que toda colección tiene
  (`add`, `remove`…); `no-type-code` y `no-type-keyed-map` miran texto de tipos y nombres. Reglas con tipos reales
  quedan para ArchUnit sobre bytecode.
- **`includeTests` falso por defecto.** Los tests pueden castear y usar `instanceof` en aserciones. Cambiarlo se firma.
- **`HookMain` sin Maven para el guard.** 60 ms por comando de shell es tolerable; 1,7 s no lo sería.
- **Sin pre-commit.** Sería un script (restricción 1). La CI es la muralla sin tope.
- **Todo en el plugin.** Los hooks los escribe el propio plugin para que integrar sea un comando, no una receta.

### El experimento de cerco-demo

Una sesión de Claude, con 0.1.0 instalado y el pedido de construir un framework ("vista") en
`/home/fernando/detodo/coding/cerco-demo`, leyó las reglas del jar y **diseñó contra ellas**: cumplió la letra, no el
espíritu. Nunca pasó a rojo y dejó `Element.class.cast(x)`, `Type.class::cast`, `getNodeType() == ELEMENT_NODE`, una
escalera de `if/else if`, registros `Map<Class, Handler>`, clases de sólo constantes con un sufijo no listado
(`Marks`), el mismo método de una línea en cinco tipos `Slot`, `return null` en un visitor `Void`,
`@SuppressWarnings`, y un `boolean` descartado (`WebAgenda.followAction`) que escondía un bug real. Cada rodeo se
volvió una regla de 0.2.0; sobre una copia limpia de ese proyecto dan 50 hallazgos, todos del propio informe de la
sesión.

La lección: **un agente que conoce las reglas busca la forma más cercana que no las rompe.** Cada regla nueva hay que
pensarla contra el rodeo que va a provocar.

---

## 7. Historia

| commit | versión | qué |
|---|---|---|
| `17cb080` | 0.1.0 | 12 reglas, baseline con trinquete, excepciones firmadas, hooks, anti-borrado, 51 tests |
| `5929bb5` | 0.2.0 | 9 reglas nuevas del experimento, `quick` tras Bash que escribe, guard con lexer de shell, adopción de reglas, `ProjectRule<S>`, 60 tests |
| `c6489b1` | 0.2.0 | la corrida completa poda entradas de archivos borrados; `explain` imprime un YAML de ejemplo; 61 tests |
| `ee5db5e` | 0.2.0 | las excepciones firmadas liberan lo congelado; el rojo sólo humano no bloquea el `Stop`; 62 tests |
| `9b0e641` | 0.3.0 | autopsias; 69 tests |
| `2e821c8` | 0.4.0 | `flag-driven-from-outside`, la primera regla nacida de una autopsia; 70 tests |
| `9a7bafe` | 0.4.1 | `GitTree` (git de línea de comandos, entiende worktrees) en vez de JGit; 72 tests |
| `d8d1a7e` | 0.5.0 | regla propuesta = deuda hasta que exista; testigo de código y de cerco; 76 tests |
| `6c37730` | 0.6.0 | `ask-then-tell`, construida porque la deuda de una autopsia de oozx lo exigió; 77 tests |
| `87c7da4` | 0.7.0 | `none:` espera firma y uno solo a la vez; `same-as:` sólo hacia una autopsia que pide regla; 80 tests |
| `e4b04f4` | 0.8.0 | `property-shuffle`, de la autopsia del NMI de oozx; 81 tests |
| `5a26a9d` | 0.9.0 | `notified-by-caller`, de la autopsia de la pausa de oozx; 82 tests |
| `9a1a79d` | 0.10.0 | `borrowed-mode`, de la autopsia de los registros observables de oozx; 83 tests |
| `f628f96` | 0.11.0 | `refiltered-by-type`, de la autopsia del escritorio de oozx; 84 tests |
| `d64e06f` | 0.12.0 | `key-holds-value`, de la autopsia del registro de máquinas de oozx; 85 tests |
| | 0.13.0 | `enum-decided-outside`, de la autopsia de los bordes de las ventanas de oozx; 86 tests |
| | 0.14.0 | Fases 0 y 1 de `doc/plan-smells-de-modelo.md`: diagnóstico en cada regla (`MissingModel`, `Diagnosis`, `DecisionRule`), línea `model:` obligatoria en la autopsia y su conteo por regla en el reporte; reglas candidatas y goal `survey`; candidatas `absence-as-state` y `hierarchy-asked-from-outside` (una familia del proyecto preguntada con `instanceof` o casts desde dos o más miembros de afuera), `set-from-outside`, `reached-through`, `walked-from-outside` y `enum-decided-across`, las tres de proyecto que indexan declaraciones y sitios sobre `IndexingRule`; `survey` en una sola pasada por el reactor; 95 tests |
| | 0.15.0 | Cada hallazgo elige su modelo: `Reading` en `Finding`, leída por `TypeTestDiagnosis` (pruebas de tipo) y `DecisionDiagnosis` (decisiones) y por cada regla con su evidencia. `Project`, el índice de lo que el proyecto declara (tipos, familias, visitors, módulos), que las reglas reciben en `inspection(Project)`; `TypeName`/`Imports`/`Names` dicen de quién es un tipo y con qué tipo se declaró un valor; `Recall` lo guarda para `quick`, solo como consejo. Bases `SiteRule`, `RepeatedRule`, `PlacesRule`, `GatheringRule`. Adoptadas `flag-argument`, `maps-keyed-alike`, `named-by-text` y `handed-out-whole` y después otras seis (39 reglas; cerco tuvo que cumplirlas, §13.5, §13.7 y §13.8 del plan); 10 candidatas con ficha. `Chain` y `Project.typeOf` siguen `a.b()` y campos heredados hasta su tipo. Un modelo número doce, `hierarchy-without-is-a`. Command como lectura de las decisiones. `survey -Dcerco.rules=all` y su tabla de modelo que falta por módulo. Los hallazgos de las 35 reglas de 0.14.0 no cambian (10.619 en oozx, línea por línea). Estado en §13 de `doc/plan-smells-de-modelo.md`; 149 tests |
| | 0.35.0 | Refactor de diseño de cerco sobre sí mismo (`wiki/plans/cerco-oop-refactor-plan.md`, 16 fases), con los hallazgos, la metadata, los formatos en disco, los reportes y los mensajes fijados byte a byte por goldens sobre un corpus congelado antes de tocar nada. Claves y sitios como valores (`Key`, `Where`); IO en un paquete `io` y rutas sólo en `Layout`; un protocolo de corrida (`Harvest`) y un `Ledger` por regla (contado, con techo o sólo firmado); el alcance polimórfico (`FullScope`/`PartialScope`) en vez de un booleano; la metadata de las reglas como dato (`RuleCard`, `RuleCatalog`, `CandidateCatalog`); `Workspace` como raíz de composición; `Engine.run` como pasos con nombre y un `RunLog`; el testigo partido (`DigestBook`, `LooseningRecord`, `Hindsight`); formularios markdown (`form`) y `Candidate`; superficie tipada (`Signature`, `ModulePath`, `Exposure`, `SealStore`); `approve` fuera de Maven (`ApprovalSession`, `Ballot`) y mojos delgados; hooks como objetos (`HookGoal`, `ToolUse`, `Writer`); un vocabulario AST para las reglas (`Spot`, `Method`, `Call`, `FieldRef`, `Accessor`). Ningún hallazgo ni formato cambia. Tres cambios visibles chicos: un `category:` vacío en `exemptions.yaml` da el mensaje "category must be one of [...]" en vez de tumbar la carga; el contrato de una propuesta de superficie ya no da por nombrado un constructor genérico con varios parámetros de tipo o con cotas (`<K, V>`, `<T extends X>`) por cualquier `new` del test: tiene que construir ese tipo; `refiltered-by-type` ya no corta el detalle cuando la expresión contiene `\|`. `SelfCheckTest` sube a techos 300/35 y suma `dispatch-by-key`. Backlog de reglas candidatas en `wiki/plans/cerco-oop-refactor-backlog-reglas.md`. Los hooks `quick` y `audit` contestan con JSON y exit 0: la persona ve una línea (`Summary`) y el agente el reporte entero por `additionalContext`; el reporte queda en `target/cerco/<label>.txt` (`wiki/plans/cerco-hook-mensaje-corto-plan.md`); 453 tests |
| | 0.36.0 | Primer paso de la gramática OOP (`wiki/plans/cerco-gramatica-paso1-plan.md`): paquete `measure` (una sola definición de sentencias, decisiones, anidamiento, uso del objeto, reenvío y forma del tipo), forma del cuerpo y `Project.inherited` en el índice, espejo de `survey` contra el corpus Smalltalk (s2); once candidatas nuevas (seis techos, `refused-in-the-root`, `optional-asked`, `optional-to-null`, `sentinel-returned`, `method-ignores-its-object`, `state-without-behaviour`), `overridden-to-nothing` comparado con el cuerpo del padre, `middle-man` retirada; 24 candidatas; 567 tests. **Aflojan dos reglas adoptadas**: `kept-by-index` deja pasar a los tipos que son una estructura de datos de la JDK (supertipo directo importado por nombre o escrito con su nombre completo), y `no-static-method` acepta la fábrica que devuelve `Optional` de su tipo o su tipo calificado por los tipos que lo contienen. En un proyecto con baseline, lo congelado que deja de ser hallazgo pasa a `loosened` en la siguiente corrida completa y una persona lo acepta con `mvn cerco:approve`. |
| | 0.37.0 | Adopción del primer paso de la gramática: pasan a activas y bloqueantes los seis techos (`method-statements` 15, `method-parameters` 4, `method-decisions` 5, `method-nesting` 3, `type-fields` 8, `type-methods` 60), `overridden-to-nothing`, `refused-in-the-root`, `optional-asked` (ahora con los nombres `Optional` que ve el método, no los del archivo), `optional-to-null` y `state-without-behaviour`; `sentinel-returned` y `method-ignores-its-object` siguen candidatas; 56 activas, 13 candidatas; 569 tests. El autochequeo congela 49 sitios de cerco en un trinquete (`src/test/resources/selfcheck/frozen.txt`) y propone firmar `AbstractCercoMojo` bajo `type-fields` (firma pendiente de una persona). **Aviso**: un proyecto con baseline ve congelados los hallazgos nuevos en su primera corrida completa (adopción); los techos de proyecto como `type-methods` solo se congelan y bajan en corridas completas. Si además tenía congelado algo que 0.36.0 aflojó, eso queda en `loosened` y necesita `mvn cerco:approve`. |
| | 0.38.0 | Segundo paso de la gramática OOP (`wiki/plans/cerco-gramatica-paso2-plan.md`), las reglas que piden un modelo, todas candidatas: `family-asked-has-operation`, `total-visitor`, `concept-as-primitive`, `parameters-travel-together`, `primitive-where-type-exists`, `hollow-abstraction` (contrapeso, sostenida en el autochequeo) y `state-asked-through-queries` (sigue al campo a través de consultas y envoltorios; `state-asked-across-methods`, activa, no cambia). El índice guarda nombres de parámetros, despacho, clases abstractas y `permits`; cada mensaje de modelo nombra el tipo que ya existe o sugiere uno, marcado como sugerencia, con un golden por regla en `messages/`. 56 activas, 20 candidatas; 648 tests. Ninguna regla activa cambia; un proyecto con baseline no ve nada nuevo. |
| | 0.39.0 | Adopción de las dos reglas de despacho del segundo paso de la gramática, por decisión del usuario el 2026-12-07: pasan a activas y bloqueantes `family-asked-has-operation` y `total-visitor` (`RuleCatalog.fromTheModel()`). `family-asked-has-operation` reemplaza a `hierarchy-asked-from-outside` (D4 del plan): la vieja, que daba un hallazgo por sitio, se retira como se retiró `middle-man` (fuera del código, ficha marcada retirada); la nueva contesta por ella (`alsoAnswers`), así que una autopsia que la pidió no queda debiendo. Como la vieja nunca fue activa, ninguna línea de base, excepción ni sello la tenía: no hay nada que migrar. cerco ya cumplía las dos en cero (F13): `frozen.txt` no cambia. `concept-as-primitive`, `parameters-travel-together` y `primitive-where-type-exists` quedan candidatas para ajustar y volver a medir; `state-asked-through-queries`, `hollow-abstraction` (sostenida en el autochequeo) y las demás siguen candidatas. 58 activas, 17 candidatas; 648 tests. **Aviso**: un proyecto con baseline ve congelados los hallazgos de las dos en su primera corrida completa (adopción). Las dos son reglas de proyecto: `quick` y el hook por archivo no las juzgan; frenan solo en corridas completas (`audit`/`verify`). |
| | 0.40.0 | Segunda vuelta de calibración de las tres candidatas de conceptos (`wiki/plans/cerco-gramatica-calibracion-plan.md`), sin adoptar nada: `primitive-where-type-exists` deja la forma (a) sobre campos, el método que construye el tipo y las corridas que no cubren su tipo salvo un campo de instancia; `Fitting.holding` desempata por récord y por tipo sin operaciones; `ConceptName` toma como genérico un nombre genérico numerado (`value1`, no `x1`); `concept-as-primitive` distingue el tipo valor del tipo pariente (`RuleId`) y no sugiere un nombre que una importación de librería ya toma; `parameters-travel-together` deja afuera el cableado de constructores; `state-asked-through-queries` nombra la familia del campo. `Declared.constants` guarda también los campos estáticos de clases y récords. Ninguna regla activa cambia: 58 activas, 17 candidatas; 680 tests. Arnés de medición `CalibrationMetricTest` (metrics). |

Los mensajes de commit son largos y cuentan el porqué de cada cambio: `git log` es lectura recomendada.

---

## 8. Medido sobre zx-lift

38 módulos, 1577 archivos analizados, 52 MB de fuentes.

| corrida | tiempo |
|---|---|
| primera `audit`, congelando 70.050 entradas | 26 s, en 768 MB de heap |
| `audit` siguiente, verde | 16 s |
| `check` de los 38 módulos | 9,6 s |
| `quick` desde el hook, Maven incluido | 1,7 s |
| `guard`, o `quick` tras un comando que no escribe | 0,06 s |
| `audit` de 0.2.0 adoptando 9 reglas (15.848 hallazgos más) | 34 s |

11.566 métodos clonados y ~51 mil repeticiones de zx-lift son código generado de `oop/zx-game-run`: ahí conviene
configurar `<generated>` y firmar.

---

## 9. Límites conocidos

- **Ceguera de tipos.** Sin symbol solver, `no-ignored-result` puede confundir métodos homónimos de igual aridad, y
  no ve un resultado ignorado de una API externa. `no-package-cycles` ve ciclos por `import`, a nivel de paquete,
  no de módulo ni de capa.
- **Formas indistinguibles.** Una cadena de responsabilidad legítima (una lista de `Marks` recorrida) y un
  `Optional.or().or()` encadenado son iguales a los ojos de `no-conditional-chain`. Un `Map<String, X>` indexado por
  tag (despacho por nombre) no tiene regla.
- **Multiset sin líneas**: dos violaciones idénticas en el mismo miembro se confunden.
- **Corridas parciales no podan** entradas de archivos borrados ni liberan por excepciones: eso espera a la completa.
- **Generado por anotación**: cualquier tipo del archivo anotado con algo que termine en `Generated` excluye el
  archivo entero.
- **El guard es una aproximación de shell**: no expande variables, subshells ni alias. Un intérprete que escribe un
  path construido en tiempo de ejecución sin nombrarlo pasa; lo protegen igual el anti-borrado (para la baseline),
  la firma (para excepciones y configuración) y la CI.
- **`-Dcerco.skip` se niega por texto**, también en comandos que sólo lo buscan (o un heredoc que lo cita).
- **`sed -i` se niega si la línea menciona `.cerco`**, aunque el archivo editado sea otro (pasó al cambiar en
  `AbstractCercoMojo.java` un literal `".cerco/baseline/frozen"`): el guard mira la línea, no a qué archivo escribe
  `sed`. Rodeo legítimo: el Edit del agente.
- **Hooks con rutas absolutas** (el `java` de sdkman, el jar en `~/.m2`): sirven sólo en esta máquina hasta publicar.
- **`approve` exige terminal real**: no se puede firmar desde un IDE.
- **Umbrales fijos** de cadena (3), repetición (6) y clonado (3) no son configurables.

---

## 10. Estado de las instalaciones

- **cerco 0.2.0** instalado en `~/.m2` (también queda 0.1.0).
- **zx-lift**: el pom con el plugin, `.cerco/` (~13 MB) y los hooks, **sin commitear** allá, por decisión de Fernando.
- **cerco-demo** (`/home/fernando/detodo/coding/cerco-demo`): el refactor de vista, `exemptions.yaml`, `approved` y la
  baseline vaciada, **sin commitear**.

---

## 11. Pendiente e ideas

1. **Publicar** en un repositorio Maven (GitHub Packages o interno) para que CI y otras máquinas lo resuelvan, y que
   los hooks no dependan de rutas absolutas.
2. **ArchUnit sobre bytecode** con tipos resueltos: dirección de dependencias entre módulos y capas, `new` de
   concretas de otro módulo, Ley de Demeter.
3. **Métricas con trinquete**: LCOM, CBO, fan-out por clase (encajan como `BudgetRule`).
4. **Límites por hito** (una tarea cerrada en un tablero) y presupuestos con cronograma de baja.
5. **SARIF** para IDEs y GitHub.
6. **Más despacho encubierto**: `Map<String, lambda>`, `Optional.or()` encadenados, `EnumMap` como `switch`,
   reflexión (`Class.forName`, `getMethod`).
7. **Getters/setters que exponen estado y clases anémicas**: definir la medida con cuidado para que los records
   legítimos no sean rojo.
8. **Goal `status`**: la baseline como tabla por módulo y regla, con tendencia en el tiempo.
9. **`approve` desde un IDE** sin abrir la puerta al agente.
10. ~~**`quick` que muestre lo resuelto**~~: hecho en 0.3.0 por las autopsias, que listan qué se resolvió.
12. ~~**Que una regla propuesta por autopsias no pueda quedar olvidada**~~: hecho en 0.5.0 (§3.10, §3.11).
11. **Exigir arreglos de la baseline al tocar un archivo** que tiene hallazgos congelados, para contrarrestar el
    incentivo de no arreglar deuda vieja que crean las autopsias.
13. ~~**Una línea para el rojo sólo humano bajo hook**~~: hecho. El hook deja pasar sólo cuando todo lo rojo espera a
    una persona (`Outcome.onlyAPersonCanClear()`) y entonces le muestra la línea de `Summary` como `systemMessage`
    (marca `cerco hook notice: `, §4.2); cualquier otro rojo bloquea como siempre (§3.8).

---

## 12. Cómo trabajar en cerco

- `mvn install` compila, corre los tests (incluido `SelfCheckTest`) e instala en `~/.m2`. Los proyectos que lo usan
  toman la versión instalada; los hooks apuntan al jar de esa versión.
- **Agregar una regla**:
  1. una clase en `rules/` que extienda `FoundInPlaceRule` (si un cambio en un archivo sólo puede mover hallazgos de ese
     archivo) o `ProjectRule<S>`; su `RuleCard` (id, `principle`, `description`, `remedy`, `Diagnosis`) en un
     `private static final RuleCard CARD` que el constructor pasa a `super`, escrita para que el agente sepa qué hacer;
  2. una clave estable y sin línea: `new Spot(nodo).member()` + `|` + qué;
  3. registrarla en `RuleCatalog` en su lugar (o en `CandidateCatalog` mientras se mide);
  4. tests en `rules/` con `Snippets` (casos que deben dar rojo y, sobre todo, los que no);
  5. `SelfCheckTest` tiene que seguir verde: si cerco no puede vivir con la regla, la regla está mal o cerco tiene
     que cambiar;
  6. pensar el rodeo que va a provocar (§6, experimento);
  7. agregarla a la tabla del `README.md`. Los proyectos la adoptan solos en su siguiente `audit`.
- **Cambiar el formato de la baseline** rompe proyectos ya congelados: el encabezado dice `cerco baseline v1`.
- **Cambiar la forma de una clave** convierte toda la deuda congelada de esa regla en "resuelta + nueva": evitarlo, o
  tratarlo como una regla nueva.
