# cerco: refactor a OOP de verdad — plan por fases

- **Base**: commit `5438a1d` (cerco 0.34.2), rama `main`.
- **Insumo**: [`cerco-oop-refactor-research.md`](cerco-oop-refactor-research.md) (hallazgos con archivo:línea). Este plan no
  repite la evidencia: la cita por sección (`§1 R4`, `§2 A`, `§3 B`...).
- **Rutas**: relativas a `src/main/java/com/fpetrola/cerco/` salvo que digan `src/test/...`.
- **Ejecución**: una fase por sesión de mad-hatter (TDD), revisada por queen-of-hearts, cerrada con un commit que hace
  Fernando. Estado en [`cerco-oop-refactor-status.md`](cerco-oop-refactor-status.md); cada fase deja su archivo de
  cierre `wiki/plans/cerco-oop-refactor-fase-NN.md` y suma su autopsia a `wiki/plans/cerco-oop-refactor-autopsias.md`.

---

## TL;DR

cerco pasa sus propias reglas (solo 12 `plural-name` congelados) y sin embargo está feo: claves armadas con `+ "|" +`
en 38 archivos, un downcast disfrazado (`asBudget()`) que duplica cada paso del motor en dos (reconcile×2, freeze×2,
read/write×2), un `Engine` de nueve responsabilidades que además hace de service locator para los mojos, un flag
`full` que viaja por cinco clases, la metadata de 60 reglas escrita como métodos, formularios markdown parseados dos
veces, despacho por `Map<String, lambda>` para esquivar `no-switch`, y lógica de dominio (aprobación) metida en un
mojo que no se puede testear.

El plan lo arregla en **16 fases (F0–F15)**, sin cambiar nada de lo que cerco escribe en disco ni de lo que dice:

1. **F0–F1, red de seguridad**: golden de los hallazgos de cada regla sobre un corpus congelado, golden de la metadata,
   de los reportes, de los archivos firmados (baseline, techos, digests, seal, aprobación, autopsias) y una
   caracterización del flujo de aprobación. Desde ahí, ningún golden cambia sin una decisión explícita del usuario.
2. **F2–F3, cimientos**: `Key` de punta a punta y `Where`; IO en un solo lugar (`TextFile`, `KeyValueFile`,
   `Subprocess`), `Layout` dueño único de las rutas, `Digest` fuera de `exemptions`.
3. **F4–F7, núcleos polimórficos**: un protocolo de corrida único (`Harvest`) que borra `Measuring` y `asBudget()`;
   `Ledger` polimórfico (`CountedLedger`/`CeilingLedger`/`SignatureLedger`) que funde los pares duplicados; `Scope`
   polimórfico (`FullScope`/`PartialScope`) que borra el flag `full`; metadata como dato (`RuleCard`).
4. **F8–F9, el motor**: `Workspace` como raíz de composición (adiós service locator), infraestructura fuera de las
   reglas, y `Engine` como secuencia de pasos con un `RunLog` tipado.
5. **F10–F14, los bordes**: `MarkdownForm` + `Candidate` sellado; valores tipados de superficie; `ApprovalSession`
   fuera de Maven y mojos como plantilla; hooks como objetos-meta (`HookGoal`); vocabulario AST (`Call`, `Method`,
   `FieldRef`) que absorbe los helpers estáticos disfrazados.
6. **F15, cierre**: `PLURAL_FROZEN` vacío, el ratchet que decida el usuario, y el **backlog de reglas nuevas** que
   sale de las autopsias de cada fase (cerco no vio nada de esto; cada fase explica por qué y propone la regla).

---

## Tabla de fases

| Fase | Objetivo | Depende de | Paralelizable con | Riesgo |
|---|---|---|---|---|
| F0 | Red A: golden de hallazgos por regla sobre corpus congelado + golden de metadata + seam `ExplainText` | — | F1 | Bajo |
| F1 | Red B: golden byte a byte de baseline/techos/digests/seal/aprobación/autopsias, reportes, escenario del motor, guion de aprobación | — | F0 | Bajo |
| F2 | Valores: `Key` de punta a punta (`Key.of`), `Where`, `Finding`/`Measure` sin duplicados | F0, F1 | F3 | Medio |
| F3 | IO y `Layout`: `TextFile`, `KeyValueFile`, `Directory`, `Subprocess`, `Digest` y `Terminal`/`StdinText` a paquete neutro; `Layout` dueño único | F1 | F2 | Medio |
| F4 | Protocolo de corrida único en `rules`: `Harvest`, fin de `Measuring`/`asBudget()`, `CollectingRun`, base común de `FileRule`/`GatheringRule`, `Runs`→`Pass`, `Survey` reusa `Pass` | F2 | F10, F13 | Alto |
| F5 | `Ledger` polimórfico (`CountedLedger`/`CeilingLedger`/`SignatureLedger`) + `Bookkeeping` por regla; fin de reconcile×2/freeze×2/read-write×2; `baseline` deja de depender de `rules` | F3, F4 | F10, F13 | Alto |
| F6 | `Scope` polimórfico (`FullScope`/`PartialScope`) + `Retention`; fin del flag `full` en `Kept`/`Signed`/`Exempting`/`Witness`; `Signed.releases` sin `Finding` falso | F5 | F7, F10, F13 | Medio |
| F7 | Metadata como dato: `RuleCard` + `Diagnosis` en la tarjeta; catálogo activo y catálogo de candidatas separados | F4 | F6, F10, F13 | Medio (mecánico, grande) |
| F8 | `Workspace` (raíz de composición) y fin del service locator; infraestructura fuera de reglas (`PluralName`, `SealedSurface`, `Rules`→`RuleCatalog`) | F6, F7 | F10, F13, F14 | Alto |
| F9 | `Engine` como pasos: `Adoption`, `SurfaceProposalStep`, `AutopsyDebt`, `RunLog`; `Witness` partido (`DigestBook`, `LooseningRecord`) | F8 | F10, F13, F14 | Alto |
| F10 | Formularios: `MarkdownForm`/`Section`, `FieldRule`s, `Candidate` sellado; `FormCheck` sin `Map` de lambdas; `Proposal` partido; plurales de `autopsy` | F3 | F4–F9, F13, F14 | Medio |
| F11 | Superficie tipada: `Signature`, `Module`, `MemberKind`, `Hint` con predicado, `Member` sin 3 booleanos, `Seal` partido, `SealFile` por forma | F2, F10 | F13, F14 | Medio |
| F12 | Borde Maven: `ApprovalSession`/`Ballot` fuera de Maven; mojos como plantilla (`MojoContext`, `BaselineGuard`, `GateVerdict` en `report`) | F9, F11 | F13, F14 | Alto |
| F13 | Hooks como objetos: `HookGoal` (guard/quick/audit), `ToolUse` (Bash vs archivo), `Writer`s de `SimpleCommand`, `Subprocess` compartido | F3 | F4–F12, F14 | Medio |
| F14 | Vocabulario AST: `Call`, `Method`, `FieldRef`, `Accessor`; absorbe `Enclosing`/`Clues`/`IntType`/`ObjectProtocol`/`Compared`/`Arms`/`ThroughParentheses`; plurales de `rules`/`project` | F7 | F8–F13 | Medio-Alto |
| F15 | Cierre: `PLURAL_FROZEN` vacío, ratchet elegido, documento de backlog de reglas | todas | — | Bajo |

**Por qué 16 y no 8–14**: la condición que manda es "una sesión de implementación y una revisión por fase". F0/F1
son solo tests; F7 y F14 son grandes pero mecánicas; partir `Engine` en dos (F8 composición, F9 pasos) y el borde en
tres (F11 superficie, F12 Maven, F13 hooks) evita revisiones de 40 archivos. F13 y F10 son casi independientes y
pueden correr en paralelo con el tronco, así que el camino crítico es de 12 fases.

**Por qué el protocolo de corrida (F4) va antes que `Ledger` (F5)**: el `Ledger` necesita recibir lo que una regla
produjo sin preguntar de qué clase es la regla. Eso es el `Harvest` de F4. Hacerlo al revés obligaría a escribir el
`Ledger` sobre `asBudget()` y reescribirlo después.

**Camino crítico**: F0/F1 → F2 → F4 → F5 → F6 → F8 → F9 → F12 → F15. F3 entra antes de F5; F7 antes de F8; F10 antes
de F11; F13 y F14 en paralelo donde haya manos.

**Paralelismo en la práctica**: el repo tiene un solo checkout en `main` y Fernando commitea cada fase. Correr dos
fases a la vez exige worktrees (`isolation: "worktree"`) y un merge; las fases marcadas como paralelizables tocan
archivos disjuntos (o casi: se indica dónde hay un conflicto trivial esperado). Si no hay ganancia clara, hacerlas
en secuencia en el orden de la tabla.

---

## Open questions / decisiones para el usuario

Cada una tiene una **recomendación por defecto**: si no se decide, el plan sigue ese camino.

**(a) ¿Unificar las 6 regex de detección de setter (y las 2 de getter, y las 3 de "`field` o `this.field`")?**
Están en `MethodLength:109`, `SaidInTwoCalls:41`, `FlagArgument:66`, `SetFromOutside:134`, `NotifiedByCaller:23`,
`FlagDrivenFromOutside:89`, con semánticas distintas. Unificarlas cambia hallazgos (cambio de comportamiento en
proyectos con baseline: algunos hallazgos congelados desaparecerían, otros nuevos aparecerían en rojo).
- *Opción 1 (recomendada)*: F14 las convierte en **variantes con nombre** de un `Accessor` (`Accessor.SETTER_STRICT`,
  `Accessor.SETTER_LOOSE`, … cada una documentando qué acepta), sin cambiar ningún hallazgo. Queda visible que son
  distintas y por qué. Unificar después, como fase propia, si el usuario lo decide.
- *Opción 2*: F14b unifica a una sola definición, regenera el golden y el diff de hallazgos se revisa a mano; requiere
  bump de versión menor y nota en el README (los proyectos con baseline verán el cambio).

**(b) ¿Puede cambiar la redacción de algún mensaje visible?** Hay ~36 rutas `.cerco/...` escritas a mano en mensajes y
la frase "un humano corre `mvn cerco:approve`" repetida ~7 veces.
- *Recomendado*: **no**. Se centralizan (los mensajes se arman desde `Layout` y desde un único `ApprovalHint`) pero el
  texto resultante es byte a byte el mismo; los golden lo garantizan. Si se quiere mejorar textos, una fase aparte al
  final con el diff a la vista.

**(c) Política de versión.** El refactor no cambia comportamiento.
- *Opción 1 (recomendada)*: **sin bump por fase**. Como en este repo el prefijo `cerco X.Y.Z:` nombra la versión
  publicada, los commits de fase usan `cerco refactor F<N>: …` sin tocar `pom.xml`, y hay **un único bump a 0.35.0**
  al final (F15) para publicar en JitPack lo refactorizado (minor y no
  patch porque cambian clases internas que alguien podría estar usando por reflexión, p. ej. tests de otros
  proyectos: improbable pero barato de señalar).
- *Opción 2*: un patch por fase (`cerco 0.34.3: …`, `0.34.4: …`), publicable cada vez.
- *Opción 3*: si se aprueba (a)-opción 2, ese cambio lleva su propio minor.

**(d) ¿Ratchet de auto-chequeo más estricto al final?** Hoy `SelfCheckTest` usa los defaults. Opciones para F15
(acumulables): bajar `methodCeiling` 40→30 y `fileCeiling` 400→300 para el propio cerco; `includeTests=true`;
`sealedSurface=interfaces` (la superficie de cada paquete firmada); promover candidatas (`dispatch-by-key`,
`unused-member`) en el auto-chequeo. *Recomendado*: F15 mide (con el test de métrica de F0) y propone; el usuario
elige. Por defecto solo se asegura `PLURAL_FROZEN = ∅` y techos 40/400.

**(e) Paquetes nuevos.** El plan crea `io` (archivos, subprocesos, terminal; sin dependencias externas, apto para el
jar pelado de los hooks) y `approval` (sesión de firma, fuera de Maven). *Recomendado*: sí.

**(f) ¿El corpus golden queda para siempre?** *Recomendado*: sí, como test de regresión permanente; se regenera solo
con una decisión explícita (cambio de reglas). Pesa unos cientos de KB de texto.

**(g) Renombres de clases de reglas** (`ClonedMethods`→`ClonedMethod`, `StaticFilledByInstances`→
`StaticFilledByInstance`) para vaciar `PLURAL_FROZEN`. Los ids (`cloned-methods`, …) no cambian. *Recomendado*: sí;
`doc/reglas` se actualiza donde nombre la clase.

**(h) Candidatas que ya detectaban parte del problema** (`dispatch-by-key` veía `HookMain` y `FormCheck`;
`unused-member` veía `Finding.fileOfKey` y `Layout.named`). ¿Promoverlas forma parte del backlog de F15 o se decide
ya? *Recomendado*: backlog.

---

## Reglas de juego para todas las fases

### Invariantes (las verifica el revisor en cada fase)

1. `mvn -q test` verde (surefire, JDK 21, `maven.compiler.release` 17: **records y `sealed` sí, `switch` con
   patrones no**; de todos modos el despacho por tipo está prohibido por las propias reglas).
2. `git diff --stat src/test/resources/golden` **vacío** (salvo F0/F1 que los crean, o una decisión aprobada).
3. `rules/SelfCheckTest` verde y `PLURAL_FROZEN` igual o más chico; nunca más grande.
4. Formatos en disco byte a byte: header `# cerco baseline v1`, tabs, orden, archivo vacío se borra, techos, digests,
   seal YAML, formularios de autopsia, `exemptions.yaml`, `approved`; `Settings.fingerprint()` idéntico (entra en el
   digest de configuración firmado); texto de `Finding.key()` idéntico.
5. `com.fpetrola.cerco.hooks.HookMain` **no se mueve ni se renombra**, ni sus argumentos `guard|quick|audit`: están
   escritos en el `.claude/settings.json` de los proyectos que instalaron los hooks (`InstallHooksMojo:29`).
6. Todo lo que `HookMain` alcanza transitivamente usa solo el JDK (corre desde el jar pelado, sin Jackson, SnakeYAML ni
   JavaParser). Por eso existe `json/`; **se queda** (ver "Límite JSON" abajo).
7. Orden de reglas en el reporte idéntico (el catálogo conserva el orden de `Rules.first()` + `fromThePlanOfModelSmells()`
   + superficie sellada).
8. Mensajes visibles idénticos (salvo decisión (b)).

### Cómo diseñar sin que cerco se queje de cerco

Los tipos nuevos tienen que pasar las reglas activas. Las que más muerden en un refactor:
- `no-static-method`: solo `main` y fábricas con prefijo `of`, `from`, `parse`, `create`, `valueOf`, `copyOf`.
- `plural-name`: nada de `Ceilings`, `Ledgers`, `Hints`… → `CeilingTable`, `DigestBook`, `RuleCatalog`.
- `utility-class-name`: nada terminado en `Util(s)`, `Helper(s)`, `Manager`, `Impl`, `Common`, `Misc`, `Tools`.
- `file-length` 400, `method-length` 40.
- `data-without-behaviour`: un record al que otros le preguntan 3+ cosas tiene que tener el comportamiento.
- `handed-out-whole`: no devolver la colección del campo; `List.copyOf` o una vista.
- `reached-through`, `walked-from-outside`, `kept-together`, `maps-keyed-alike`, `flag-argument`,
  `absence-as-state`, `state-asked-across-methods`: los mismos olores que se están sacando; no reintroducirlos.
- `instanceof`/cast/`switch` sobre tipos o códigos: prohibidos; usar métodos virtuales, Null Object, o una interfaz
  de doble despacho de **un** método.
- `null` como retorno: `Optional`.

Correr `SelfCheckTest` temprano (después de crear cada tipo nuevo), no solo al final.

### Dirección de dependencias objetivo

```
                 json   io            (solo JDK; los usa hooks)
                   \    |
model  <-  project, rules, baseline, exemptions, surface, autopsy   (ninguno depende de engine)
                   \        rules NO depende de baseline ni de disco
                    engine  (Workspace, Engine, pasos)
                      |
                   report   approval
                      \      /
                       maven            hooks -> io, json (nunca maven, nunca Jackson)
```
Hoy: `baseline → rules` (por `CeilingReconciler(BudgetRule)`), `report → engine`, `maven → hooks`
(`Terminal`/`StdinText`), y un ciclo `autopsy → baseline → engine → rules → surface`. Al final de F12 no queda ningún
ciclo de paquetes y `baseline` no conoce `rules`.

### Límite JSON (documentar en F3, en `package-info.java` de `json` e `io`)

- `json/` propio: lectura/escritura del stdin/stdout de los hooks de Claude Code. Corre desde el jar pelado.
- Jackson: `report/JsonReport`, `project/Recall`, `maven/ClaudeSettings`, `maven/HookSpec`: corren dentro de Maven con
  las dependencias del plugin.
- Regla: nada en `hooks`, `json`, `io` importa `com.fasterxml`. Un test de arquitectura lo verifica (F3).

### Protocolo de cada fase (para mad-hatter)

1. Leer la sección de la fase, los archivos listados y la sección citada de la investigación.
2. **Caracterizar antes de mover**: si la fase toca código sin test (mojos, reportes, `Survey`, `Feed`, `Witness`,
   `Recall`), primero un test que fije su comportamiento actual, verde contra el código viejo.
3. TDD para cada tipo nuevo (test unitario rojo → mínimo código → verde), luego mover los usos.
4. Borrar lo viejo en la misma fase (sin "deprecated" que quede colgando).
5. `mvn -q test` verde; golden intacto; `SelfCheckTest` verde.
6. Escribir la **autopsia** de la fase (ver abajo) y el archivo de cierre de fase con: qué se hizo, métrica estricta
   antes/después (test de métrica de F0), desvíos del plan.
7. Actualizar javadocs y `doc/` que nombren clases tocadas.

### Autopsia de cada fase

Cada fase agrega a `wiki/plans/cerco-oop-refactor-autopsias.md` una entrada con:
- **Olor quitado** (con un ejemplo de antes, 3–6 líneas).
- **Por qué cerco no lo vio**: qué regla estaba cerca y qué resquicio usó el código (umbral, forma sintáctica,
  candidata no promovida, regla inexistente).
- **Regla candidata**: id propuesto, qué detecta, umbral, cómo se vería su falso positivo más probable.
- **Medición rápida** (opcional): cuántos casos tendría en cerco antes de la fase.

No se implementan reglas nuevas dentro del refactor. Excepción posible: un ajuste de umbral de una línea con su test,
**solo** si el usuario lo aprueba en la revisión de la fase.

---

## F0 — Red de seguridad A: golden de reglas y metadata

**Objetivo**: fijar byte a byte qué encuentra cada regla y qué dice de sí misma, antes de tocar nada.

**Por qué no alcanza correr las reglas sobre `src/main` vivo**: (1) cerco pasa casi todas sus reglas, así que daría
12 hallazgos; (2) `src/main` cambia durante el refactor. Hace falta un corpus **congelado** y con olores.

**Archivos (solo test y recursos)**:
- `src/test/resources/golden/corpus/cerco/**` — copia de `src/main/java` y `src/test/java` en `5438a1d`, cada archivo
  con sufijo `.java.txt` (para que ni Maven ni un hook lo traten como fuente).
- `src/test/resources/golden/corpus/smells/**.java.txt` — un archivo (o más) por regla, activa o candidata, con los
  casos **positivos y negativos** que hoy están como strings en `RulesTest`, `ReadingsTest`, `NewRulesTest`,
  `CandidatesTest`, `UnpromisedMemberTest`, `SealedSurfaceTest` (copiar; no inventar casos nuevos salvo para una regla
  sin ninguno).
- `src/test/resources/golden/corpus/seal/` — un seal fijo para correr `SealedSurface` y `UnpromisedMember`.
- `src/test/resources/golden/findings-default.txt`, `findings-strict.txt`, `rule-cards.txt`, `explain.txt`.
- `src/test/java/com/fpetrola/cerco/golden/GoldenCorpus.java` — lee el corpus y lo parsea con `engine.Parser` bajo una
  raíz ficticia (como `rules/Snippets`), quitando el `.txt` del nombre.
- `src/test/java/com/fpetrola/cerco/golden/GoldenRun.java` — **el único punto** que sabe cómo correr una regla sobre
  archivos (hoy `Rule.inspect(files, tests)`); cuando F4 cambie el protocolo, solo cambia este archivo.
- `src/test/java/com/fpetrola/cerco/golden/Golden.java` — compara texto contra un archivo; con
  `-Dgolden.update=true` reescribe (solo se usa en F0/F1 o con decisión aprobada).
- Tests: `RuleFindingsGoldenTest`, `RuleCardGoldenTest`, `GoldenCoverageTest`, `StrictSelfMetricTest`.
- **Seam permitida** (única excepción a "solo tests"): mover verbatim el armado del texto de `maven/ExplainMojo.run`
  a `report/ExplainText` (`String render(Rules, BaselineStore)`), con el mojo delegando. Sin cambiar una coma.

**Contenido de los golden**:
- `findings-*.txt`: una línea por hallazgo, ordenadas por regla (orden del catálogo) y luego por `Finding` natural:
  `rule \t file \t line \t key \t detail \t reading(model id + hipótesis | -)`. Reglas: `Rules.all()` +
  `candidates()` + `SealedSurface` y `UnpromisedMember` (con el seal fijo, en un `@TempDir` porque `SealedSurface`
  escribe en disco hoy). Dos configuraciones: `Settings.DEFAULTS` y estricta (fileCeiling 200, methodCeiling 20,
  includeTests). Los tests del corpus se pasan como "oídos" (`hear`).
- `rule-cards.txt`: por regla (activas + candidatas + superficie): `id`, `principle`, `description`, `remedy`,
  `diagnosis` (cada hipótesis: modelo, pregunta, salida; y `notAFix`), `alsoAnswers`, `perFile`, `baselined`.
- `explain.txt`: salida de `ExplainText` con un baseline fijo de fixture (frozen-on y conteos por regla, incluidos
  los de techos).
- `GoldenCoverageTest`: cada id de regla tiene al menos un hallazgo en `findings-default.txt` o `findings-strict.txt`
  (si alguna no, se agrega su caso positivo al corpus `smells`).
- `StrictSelfMetricTest` (`@Tag("metrics")`, excluido del build por defecto; se corre con
  `mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups=`): imprime conteo por regla de cerco estricto sobre el
  `src/main` **vivo** (includeTests, 200/20, `sealedSurface=promises`). No asierta; es la métrica que cada fase anota
  (base: 1.064). Verificar en el pom/surefire cómo excluir el tag sin tocar nada más (`<excludedGroups>metrics`).

**Pasos**: 1) `GoldenCorpus` + `Golden` con test propio; 2) copiar corpus; 3) `RuleFindingsGoldenTest` en modo update,
revisar a ojo el archivo generado (¿se ven los casos esperados?), luego modo normal; 4) cards; 5) seam
`ExplainText` con test primero (el golden se genera con el mojo viejo vía una copia del código en el test, o se
compara manualmente una corrida de `mvn cerco:explain` sobre un proyecto fixture antes/después); 6) cobertura;
7) métrica.

**Aceptación**: los 4 golden existen y pasan; corrida dos veces seguidas da lo mismo (determinismo: nada de
`HashMap` en el orden de salida del test); `GoldenCoverageTest` verde; `SelfCheckTest` verde con `ExplainText`.

**Riesgo**: bajo. Cuidado con no-determinismo (orden de `Set`, `Map.of`). Si una regla tiene salida no determinista
hoy, **se documenta** en el cierre de fase y el golden la ordena; no se arregla acá.

**Autopsia F0**: no quita olores; registra el hueco de proceso: "las claves de hallazgo casi no se asertaban" →
candidata de proceso, no de regla.

---

## F1 — Red de seguridad B: formatos, reportes, motor y aprobación

**Objetivo**: fijar todo lo que cerco escribe en disco y muestra, y el guion de la aprobación.

**Archivos (solo test y recursos)**: `src/test/java/com/fpetrola/cerco/golden/` + `src/test/resources/golden/`:
- `DiskFormatsGoldenTest`: con `@TempDir` y `Clock` fijo, escribe y compara byte a byte:
  - baseline contado (`BaselineStore.write`) con varias reglas, multiplicidades, orden y archivo vacío borrado;
  - baseline de techos (`writeCeilings`), `frozen` (`markFrozen`/`extendFrozen`);
  - archivos de `Witness` (digests, `self`, aflojados);
  - `approved` (`Approval.of(...).write`) con y sin digest de config;
  - seal (`Proposal.sign` → archivos de `.cerco/sealed/surface`), con módulo raíz y módulos con nombre;
  - formulario de autopsia pendiente (`Autopsies.owe`) y la plantilla (`Template`);
  - `Settings.fingerprint()` y `Engine.configDigest()` para defaults y para una config no default.
- `ReportGoldenTest`: `ConsoleReport.render` y `SurveyReport` con `Outcome`/`Surveyed` de fixture (fresh, exempted,
  owed, notes, problems, awaiting, readings, con y sin modelos por regla). `JsonReport` se compara **como árbol JSON**
  (Jackson `readTree`), no por bytes: `JsonReport` usa `Map.of` para `owed` y su orden de claves no es determinista;
  no es un formato firmado. `millis` se normaliza.
- `EngineScenarioGoldenTest`: un guion sobre un proyecto chico en `@TempDir` (reusar fuentes de `EngineTest`):
  freeze → run full verde → agregar hallazgo (rojo) → arreglar uno (solved + autopsia debida) → run parcial →
  mover un archivo de módulo (techo acompañado, 0.34.2) → regla nueva llega (adopción en full, skip en parcial) →
  exención firmada → borrar archivo. Tras cada paso: snapshot del árbol `.cerco/` completo (ruta + contenido, en un
  solo texto) y `ConsoleReport.render(outcome)` (normalizado `millis`).
- `ApprovalScriptGoldenTest`: reproduce **el guion de `ApproveMojo.run` sin Maven**, con los mismos objetos y en el
  mismo orden (`exemptionsFile().load()`, `witness().problems()`, `autopsies().settle().awaiting()`,
  `run(reactor()).awaitingSignature()`, `Approval.of(...).write`, `witness().accept()`, `autopsies().accept(...)`,
  `Proposal.sign(...)`), y fija: las líneas que el mojo imprimiría (reconstruidas en el test con los mismos
  `printf`) y el estado final de `.cerco/`. Es la red que usará F12 al sacar `ApprovalSession`: allí este test pasa a
  llamar a `ApprovalSession` con un `Ballot` falso y debe dar lo mismo.

**Pasos**: igual que F0 (update → revisar a ojo → modo normal). Antes, confirmar con los tests existentes
(`BaselineStoreTest`, `SealFileTest`, `ExemptionsFileTest`, `AutopsiesTest`) qué ya está cubierto, y no duplicarlo.

**Aceptación**: golden creados y estables en dos corridas; ningún archivo de `src/main` tocado.

**Riesgo**: bajo. El escenario del motor es el test más valioso del plan; vale la pena que sea largo.

**Autopsia F1**: hueco de proceso: mojos, reportes, `Survey`, `Witness`, `Recall` sin tests; lógica de dominio en un
mojo (`ApproveMojo`) imposible de testear → anticipa la candidata `ambient-dependency` (F12).

---

## F2 — Valores: `Key`, `Where`, `Finding`

**Objetivo**: que la clave de un hallazgo sea un valor con comportamiento, armado y leído en un solo lugar (§2 B,
§1 R1).

**Diseño objetivo**:
- `model.Key` (se muda desde `baseline.Key`; `baseline` y `rules` la usan): `Key.of(String file, String... spot)`
  arma `file|a|b` (el **único** lugar con el separador); `file()`, `spot()`, `place()` como hoy; `text()` para
  persistir. Las claves con formas especiales (p. ej. `PackageCycles`, techos de `FileLength`, que hoy son solo la
  ruta) se arman con la fábrica que reproduzca exactamente el texto actual; el golden lo comprueba.
- `model.Where` (record `file, line, member`) con `key(String... detail)` y `finding(String rule, String detail)`:
  la tripleta que hoy repiten 18 records de sitio. Los records de sitio de `rules` pasan a **tener** un `Where`
  (composición) en vez de repetir los tres campos; `Place` (interfaz en `rules`) queda implementada a través de él.
- `Finding`: componente `key` pasa a `Key`; accesor `key()` sigue existiendo pero devuelve `Key`; quien necesita el
  texto llama `key().text()`. `JsonReport` y `BaselineStore` escriben `text()` (verificar que Jackson no serializa
  `Finding` directo: hoy `JsonReport.document(Finding)` arma el mapa a mano, bien). Se borra `Finding.fileOfKey()`
  (código muerto duplicado de `Key.file()`).
- `Measure` y `Finding` comparten `Where` + `Key` + `Optional<Reading>`; `Measure.over(int ceiling, String rule)`
  devuelve el `Finding` (hoy `BudgetRule.finding(measure, ceiling)`); así `CeilingReconciler` deja de necesitar
  `BudgetRule` (la mitad del arreglo de la inversión `baseline → rules`; F5 completa).
- `getBegin().map(p -> p.line).orElse(1)` (7 archivos): `model` no conoce JavaParser, así que no va en `Where`. En
  F2 las 7 copias se juntan en `rules.SourceLine` (`int of(Node)`); F14 lo absorbe en `Method`/`Call`.

**Archivos**: `model/Finding.java`, `model/Measure.java`, `model/Key.java` (nuevo, desde `baseline/Key.java`),
`model/Where.java` (nuevo); `baseline/*` (usos de `Key`), `engine/Engine.java` (`new Key(key).file()` ×~15 en
`Kept`, etc.), `surface/Proposal.java:156` (`byModule` hace `substring` sobre `Finding.key()`: pasa a `key().file()`
o al accesor correcto, mismo resultado), `rules/*` (42 `+ "|" +` en 38 archivos; 23 `new Finding(`), `report/*`.

**Pasos**: 1) tests de `Key.of` con todas las formas de clave que aparecen en el golden (tabla de ejemplos sacada de
`findings-*.txt`); 2) `Where` con tests; 3) cambiar `Finding.key` a `Key` y arreglar compilación; 4) reemplazar los
`+ "|" +` regla por regla (corriendo `RuleFindingsGoldenTest` cada ~5 reglas); 5) records de sitio a `Where`;
6) borrar `fileOfKey`, `baseline.Key`.

**Tests**: `KeyTest` (of/file/spot/place, idas y vueltas con texto), `WhereTest`; golden intactos.

**Aceptación**: `grep -rn '"|"' src/main` solo en `Key`; `grep -rn 'new Finding(' src/main` solo en `Where`/`Finding`
/`Measure` (y la base de reglas si F4 aún no la consolidó: máximo 2 sitios); `grep -rn 'new Key(' src/main` = 0
fuera de `Key`; golden intacto.

**Riesgo**: medio. Superficie grande pero mecánica; el golden de hallazgos atrapa cualquier byte distinto en una
clave. Riesgo concreto: claves de `PackageCycles` (narrowing compara spots) y de `Proposal.byModule`.

**Autopsia F2**:
- *Olor*: obsesión primitiva; un formato de texto (`file|member|detail`) armado con concatenación en 38 archivos y
  desarmado con `indexOf`/`substring` en otros 4.
- *Por qué no se vio*: `named-by-text` solo mira **comparaciones** (`equals`, `case`) de un mismo literal en 2+
  miembros; concatenar con un separador literal no es comparar. `repeated-statements` pide 6 sentencias seguidas.
- *Candidata*: `text-built-format` — el mismo literal separador (`"|"`, `":"`, `"/"`) usado para **concatenar** en N+
  miembros y para **partir** (`split`, `indexOf`, `substring`) en otro: un valor sin tipo.
- *Segundo olor*: `Finding` y `Measure` casi iguales. `kept-together` exige 3 tipos de familias distintas; acá hay 2
  records del mismo paquete. *Candidata*: ajustar `kept-together` a 2 tipos cuando comparten 4+ componentes.
- *Tercero*: `Finding.fileOfKey` muerto y duplicado; `unused-member` lo veía, pero es candidata (no gatea).

---

## F3 — IO y `Layout`: cimientos de infraestructura

**Objetivo**: un solo lugar para leer/escribir archivos y correr procesos; `Layout` dueño único de las rutas (§2 E,
§3 C).

**Diseño objetivo**:
- Paquete nuevo `io` (solo JDK; documentado en `package-info.java` junto al límite JSON):
  - `TextFile` (path): `Optional<String> read()`, `String readOr(String)`, `void write(String)` (crea padres),
    `void writeOrDelete(String)` (vacío ⇒ borra, como el baseline), `boolean exists()`. Traduce `IOException` a
    `UncheckedIOException` **con el mismo mensaje** que hoy (los mensajes de error forman parte del golden de F1
    donde aparezcan; si un mensaje distinto por sitio existe hoy, `TextFile` recibe el texto del contexto).
  - `KeyValueFile` (formato clave/valor de `Witness` y `approved`): `Map<String,String> read()`, `write(map)`
    preservando orden y formato exacto.
  - `Directory`: `List<Path> filesEndingIn(String suffix)` (hoy ×3: `Catalog.done`, `autopsy/Ledger.open`,
    `Seal.sealedFiles`).
  - `Subprocess`: corre un comando con timeout y devuelve salida/código (hoy ×2: `GitTree.ask`, `MavenRun.run`).
  - `Terminal`, `StdinText`: se mudan de `hooks` a `io` (arregla `maven → hooks`).
- `model.Digest` (desde `exemptions.Digest`); `RepeatedStatements:134` usa `Digest` en vez de `MessageDigest`.
- `model.Layout` dueño único: agrega `target()` (`target/cerco`, hoy en `Engine:71`, `AbstractCercoMojo:182`,
  `HookMain:92`), `recall()` (`target/cerco/project.json`), `report(label)`, y los textos de ruta para mensajes
  (`Layout.SEALED + "/baseline"`…) como métodos que devuelven el **mismo** texto. Se borra `Layout.named()` (muerto).
  Se crea **una vez** por corrida: quien hoy hace `new Layout(root)` lo recibe (en F3 basta con que `Engine`,
  `ApproveMojo`, `AbstractCercoMojo`, `Rules`, `Autopsies`, `Proposal` lo reciban por constructor; F8 termina de
  cablearlo desde `Workspace`). Los FQN inline (`com.fpetrola.cerco.model.Layout` en 9 lugares) pasan a import.
- `engine.Sources` → `engine.SourceTree` (sale de `PLURAL_FROZEN`).

**Archivos**: `io/*` (nuevo), `model/Layout.java`, `model/Digest.java`, `exemptions/Digest.java` (se va), los ~30
try/catch (en `baseline/BaselineStore`, `engine/Witness`, `exemptions/*`, `surface/Seal`, `surface/SealFile`,
`surface/Proposal`, `autopsy/*`, `project/Recall`, `report/JsonReport`), `maven/GitTree`, `hooks/MavenRun`,
`hooks/HookMain` (solo ruta `target/cerco` vía `Layout`; **no** mover la clase), `engine/Sources`,
`src/test/.../SelfCheckTest.java` (quitar `Sources` de `PLURAL_FROZEN`).

**Ojo con el jar pelado**: `HookMain` usará `Layout` (en `model`) y clases de `io`: verificar que `model.Layout` no
arrastra dependencias externas (hoy no). Agregar `ArchitectureTest` (test, no regla): ninguna clase de `hooks`,
`json`, `io` importa `com.fasterxml`, `org.yaml`, `com.github.javaparser`, `org.apache.maven`; y lo que importa
`hooks` desde otros paquetes de cerco está en una lista blanca (`model.Layout`, `io.*`, `json.*`).

**Pasos**: 1) tests de `TextFile`/`KeyValueFile`/`Directory`/`Subprocess` (con `@TempDir` y un proceso `echo`);
2) migrar sitio por sitio; 3) `Layout` + `target()`; 4) mudanzas de paquete; 5) `ArchitectureTest`.

**Aceptación**: `grep -rn 'catch (IOException' src/main` solo en `io/`; `grep -rn 'new Layout(' src/main` ≤ 3 (los
puntos de entrada: mojo base, `HookMain`, y `Engine` hasta F8); `"target"` y `"cerco"` como segmentos de ruta solo en
`Layout`; golden intacto; `PLURAL_FROZEN` sin `Sources`.

**Riesgo**: medio. Mensajes de excepción distintos por sitio: conservarlos. `KeyValueFile` debe reproducir espacios
y saltos de línea exactos de `Witness`.

**Autopsia F3**:
- *Olor*: ~30 try/catch idénticos; `new Layout(root)` en 20+ lugares; rutas literales repetidas en mensajes.
- *Por qué no se vio*: `repeated-statements` pide 6 sentencias seguidas y un try/catch de traducción tiene 2–3;
  `cloned-methods` pide mismo nombre y mismo cuerpo en 3 tipos; no hay regla de "construido en todas partes".
- *Candidatas*: `repeated-catch` (mismo tipo atrapado y el mismo cuerpo de traducción en N+ miembros);
  `constructed-everywhere` (el mismo tipo del proyecto instanciado con los mismos argumentos en N+ clases: falta una
  raíz de composición); `repeated-literal` (el mismo literal de ruta/texto largo en N+ miembros, generalizando
  `named-by-text` más allá de las comparaciones).

---

## F4 — Protocolo de corrida único (`Harvest`)

**Objetivo**: una regla, una forma de correr; lo que produce es un objeto que sabe congelarse y reconciliarse, en vez
de un tipo de regla por el que el motor pregunta (§1 R4, §2 A).

**Diseño objetivo**:
- `model.Harvest` (interfaz; lo que produjo **una** corrida de **una** regla):
  - `List<Finding> findings()` — los hallazgos sin baseline (lo que hoy da `Rule.inspect`; para techos: lo que pasa
    el techo por defecto). Es lo que usan `Survey`, el golden y `SelfCheckTest`.
  - `Settled settleWith(Bookkeeper keeper)` — doble despacho de **un** método: `FoundHarvest` llama
    `keeper.counted(this)`, `MeasuredHarvest` llama `keeper.ceilinged(this)`. `Bookkeeper` (interfaz en `model`) lo
    implementa **temporalmente** `Engine` con sus dos `reconcile` actuales; F5 lo reemplaza por los `Ledger`.
  - Igual para `int freezeWith(Bookkeeper)`.
  - Implementaciones: `FoundHarvest(String rule, List<Finding>)`, `MeasuredHarvest(String rule, int ceiling,
    List<Measure>)`.
- `rules.Inspection` queda como **el** protocolo: `visit(ParsedFile)`, `hear(ParsedFile)`, `Harvest harvest()`. Se
  borra `Measuring`; `BudgetRule` produce `MeasuredHarvest` desde su `Inspection`. Se borra `Rule.asBudget()`.
- `rules.CollectingRun` (clase base o compuesta) reemplaza las 6 clases anónimas casi iguales (`FileRule`,
  `GatheringRule`, `BudgetRule`, `Unparseable`, `FileLength`, `MethodLength`).
- Base común de reglas: lo duplicado entre `FileRule` y `GatheringRule` (`enclosing`, `finding(...)`, `line(node)`,
  `clipped`, `receiver()` — este último copiado en `SetFromOutside:145`) va a **un** colaborador
  `rules.Sighting`/`SiteWriter` (nombre a elegir, singular) que ambas componen. Preferir composición a una tercera
  clase abstracta.
- `Rule.inspect(files)` / `inspect(files, tests)` (conveniencia de tests en la interfaz de producción) → clase
  `rules.WholeProjectTrial` (`List<Finding> of(Rule, files, tests)`), que usan `Snippets`, `GoldenRun` y
  `SelfCheckTest`. Se borra de `Rule`.
- `engine.Runs` → `engine.Pass` (singular; sale de `PLURAL_FROZEN`): un `Inspection` por regla (el record `Run` con
  dos `Optional` mutuamente excluyentes desaparece). `Pass.harvest(rule)`.
- `engine.Survey.take` deja de reimplementar `Runs`/`Engine.fed`: usa `Pass` y `Feed`. Caracterizar `Survey` antes
  (`SurveyReport` está en el golden de F1; agregar un test de `Survey` sobre el corpus si falta).

**Archivos**: `rules/Rule.java`, `Inspection.java`, `Measuring.java` (se va), `BudgetRule.java`, `FileRule.java`,
`GatheringRule.java`, `SiteRule.java`, `ProjectRule.java`, `PlacesRule.java`, `Unparseable.java`, `FileLength.java`,
`MethodLength.java`, `SetFromOutside.java`, `SealedSurface.java` (su `Inspection`), `model/Harvest.java`,
`FoundHarvest.java`, `MeasuredHarvest.java`, `Bookkeeper.java`, `Settled.java` (resultado de reconciliar: fresh,
solved, frozen; absorbe `Tally.add`×2), `engine/Runs.java`→`Pass.java`, `Engine.java` (solo el lazo de run/freeze),
`Survey.java`, `maven/ExplainMojo.java`/`report/ExplainText.java` (el conteo de congelados también pasa por el
`Bookkeeper`: `frozenCountWith`), tests (`Snippets`, `GoldenRun`, `SelfCheckTest` y los `rule.inspect(...)` de los
tests de reglas → `WholeProjectTrial`; mecánico).

**Pasos**: 1) `Harvest`+implementaciones con tests; 2) `Inspection.harvest()` con adaptador por defecto
(`new FoundHarvest(id, findings())`) para migrar regla por regla; 3) `BudgetRule` → `MeasuredHarvest`, borrar
`Measuring`; 4) `CollectingRun` y base común; 5) `WholeProjectTrial`, migrar tests; 6) `Pass`; 7) `Engine` usa
`harvest.settleWith(this)` y borra `asBudget`; 8) `Survey`; 9) quitar el adaptador por defecto.

**Aceptación**: `grep -rn 'asBudget\|Measuring' src` = 0; ninguna clase anónima de `Inspection` en `src/main`;
`PLURAL_FROZEN` sin `Runs`; golden intacto; `EngineScenarioGoldenTest` intacto.

**Riesgo**: alto (toca el corazón y todos los tests de reglas, aunque mecánicamente). Mitigación: el adaptador por
defecto permite migrar en pasos verdes; correr el golden tras cada paso.

**Autopsia F4**:
- *Olor*: `asBudget()` = un downcast con otro nombre (`Optional<BudgetRule>` desde `Rule`), y por él, dos protocolos
  paralelos (`Inspection`/`Measuring`) y un record con dos `Optional` de los que siempre hay exactamente uno.
- *Por qué no se vio*: `cast-dispatch`/`instanceof-dispatch` buscan la sintaxis `instanceof`/`(T)`; el método que
  devuelve `Optional<Subtipo>` y los `ifPresentOrElse`/`map().orElseGet()` en quien llama son lo mismo con otra ropa.
  Las 6 anónimas no son "métodos con el mismo nombre en 3 tipos" (`cloned-methods`).
- *Candidatas*: `downcast-by-method` (un método de un supertipo que devuelve `Optional<S>` u `S` donde `S` es un
  subtipo del propio tipo, y cuyos llamadores ramifican sobre su presencia); `exclusive-optionals` (record o clase
  con 2+ componentes `Optional` construida siempre con exactamente uno presente); `parallel-interfaces` (dos
  interfaces con los mismos métodos salvo el tipo del elemento devuelto); `cloned-methods` contando clases anónimas.

---

## F5 — `Ledger` polimórfico

**Objetivo**: un baseline de una regla es un `Ledger`; cómo se congela, reconcilia, cuenta y escribe es de cada
`Ledger`, no de `Engine` (§2 A).

**Diseño objetivo**:
- `model.Ledger` (interfaz): `int freeze(Harvest)`, `Settled reconcile(Harvest, Retention, Set<String> inScope)`,
  `int frozenCount()`, `boolean adopted(Set<String> frozenRules)`.
- `baseline.CountedLedger` (absorbe `Multiset`/`Reconciler`/`Reconciliation` + `BaselineStore.read/write` +
  `Engine.reconcile(Rule…)`/`freeze(Rule…)`), con su `Narrowing` (lo que hoy es `Rule.narrows`; `PackageCycles`
  aporta el suyo; por defecto `Narrowing.NEVER`).
- `baseline.CeilingLedger` sobre una `baseline.CeilingTable` (no `Ceilings`: plural) (absorbe `CeilingReconciler`/
  `Outcome` + `readCeilings/writeCeilings` + `Engine.reconcile(BudgetRule…)`/`freeze(BudgetRule…)`).
- `baseline.SignatureLedger` (Null Object para las reglas cuya salida es una firma, hoy `baselined() == false`, es
  decir `SealedSurface`): no congela nada, no entra en `frozen`, y su `reconcile` devuelve los hallazgos como
  "esperando firma". `Engine:124` (`finding.rule().equals(SealedSurface.ID)`) desaparece: el `Settled` del
  `SignatureLedger` ya los trae separados. *Verificar*: hoy el filtro por id es equivalente a "no baselined" porque
  `SealedSurface` es la única que dice `false`; si `UnpromisedMember` también, revisar en el golden.
- `Rule.bookkeeping()` → `model.Bookkeeping` (`Counted(Narrowing)`, `Ceilinged(int ceiling)`, `SignedOnly`) con un
  único método `Ledger ledgerIn(LedgerShelf shelf, String rule)`. Como `model` no conoce `BaselineStore`,
  `model.LedgerShelf` es una interfaz (`Ledger counted(String rule, Narrowing)`, `Ledger ceilinged(String rule, int
  ceiling)`, `Ledger signed()`) que implementa `baseline.BaselineStore`. Doble despacho de un método; sin
  `instanceof`.
- Se borran `Rule.baselined()`, `Rule.narrows()`. El `Bookkeeper` temporal de F4 se va: `Harvest.settleWith` pasa a
  recibir el `Ledger`, o directamente `ledger.reconcile(harvest, …)` (elegir lo más simple con F4 ya hecho).
- `baseline.Retention` (lo que hoy es el record privado `Engine.Kept`): `entry(Key)`, `gone(Key)`, `departed(Key)`.
  En F5 conserva el booleano `full` (F6 lo vuelve polimórfico); se muda tal cual.
- `Tally` suma `Settled`s (un solo `add`).
- `ExplainText` cuenta con `ledger.frozenCount()`.
- `baseline` deja de importar `rules`: `CeilingLedger` construye el hallazgo con `Measure.over(ceiling, rule)` (F2).

**Archivos**: `baseline/*` (todos), `engine/Engine.java`, `engine/Tally.java`, `rules/Rule.java`,
`rules/BudgetRule.java`, `rules/PackageCycles.java`, `rules/SealedSurface.java`, `report/ExplainText.java`,
`model/*` nuevos; tests `BaselineStoreTest`, `ReconcilerTest`, `CeilingReconcilerTest` (se adaptan a la API de
`Ledger`; los casos se conservan todos).

**Pasos**: 1) `Retention` (mudanza de `Kept`) con tests; 2) `CountedLedger` con los casos de `ReconcilerTest` +
`Engine.reconcile(Rule)`; 3) `CeilingLedger` con `CeilingReconcilerTest` + los 4 pasos del `reconcile(BudgetRule)`
(incluido `plusSolved(gone)` y `carried` de 0.34.2); 4) `SignatureLedger`; 5) `Bookkeeping` en reglas;
6) `Engine.run`/`freeze`/`adopt` usan solo `Ledger`; 7) borrar lo viejo.

**Aceptación**: `Engine` sin ningún método `reconcile`/`freeze(Rule|BudgetRule…)` privado; `BaselineStore` sin pares
read/write por tipo (o privados a cada `Ledger`); `grep -rn 'import com.fpetrola.cerco.rules' src/main/java/com/fpetrola/cerco/baseline` = 0;
`grep -rn 'SealedSurface.ID' src/main/java/com/fpetrola/cerco/engine` = 0; `EngineScenarioGoldenTest` y
`DiskFormatsGoldenTest` intactos.

**Riesgo**: alto: es el código que decide qué está congelado en proyectos reales. Mitigación: los golden de F1
(escenario con techo mudado de módulo, adopción, partial/full). **Prueba de campo opcional** (la hace Fernando):
`mvn cerco:audit` sobre zx-lift antes/después; `.cerco/` sin diff.

**Autopsia F5**:
- *Olor*: pares de métodos sobrecargados con cuerpos paralelos (`reconcile`×2, `freeze`×2, `Tally.add`×2,
  read/write×2) por no tener un tipo para "cómo se lleva el baseline de una regla"; un código de tipo por id
  (`rule().equals(SealedSurface.ID)`) teniendo ya `baselined()`; inversión de capas `baseline → rules`.
- *Por qué no se vio*: `cloned-methods` compara cuerpos iguales, y estos son **paralelos** (misma estructura, tipos
  distintos); `type-code-dispatch` mira `switch`/cadenas de `if` sobre un campo, no un `equals` con una constante de
  otra clase en un filtro; `package-cycles` no ve una dependencia "al revés" si no cierra ciclo.
- *Candidatas*: `parallel-overloads` (dos sobrecargas en una clase con la misma secuencia de llamadas salvo tipos);
  `id-compared` (comparar un id/`String` con una constante `ID` de una clase del proyecto: código de tipo);
  `layer-order` (orden de paquetes declarado en la config; una dependencia contra el orden es hallazgo aunque no haya
  ciclo).

---

## F6 — `Scope` polimórfico y `Retention`

**Objetivo**: "corrida sobre todo el proyecto" vs "sobre una parte" es un tipo, no un booleano que viaja (§2 D).

**Diseño objetivo**:
- `engine.Scope` (interfaz) con `FullScope` y `PartialScope` (records). Métodos (cada uno reemplaza un `if (full)`):
  `label()`, `files()`, `tests()`, `names()`, `List<Rule> rulesOf(RuleCatalog)`, `Retention retention(Signed, Path root)`
  (→ `FullRetention`/`PartialRetention` en `baseline`, sin booleano), `int feed(Pass, Feed, Recall, RunLog/notes)`
  (remember vs `sawTheWholeProject`), `void witness(Witness, Digests)` (recordAll vs recordSome),
  `List<Finding> settleProposal(Proposal, List<Finding>)` (solo full reescribe la propuesta), la política de
  adopción (`adopt` vs "skip con nota"), y el parámetro que hoy llega a `Exempting.apply(fresh, fullScope)` /
  `Signed(…, full)` / `Witness.fixedInCode(…, full)` (una exención que no cubre nada es "stale" solo en full: lo
  responde el scope).
- `Signed.releases` deja de fabricar un `Finding` falso para llamar `matches`: `Exemption` gana un
  `covers(String rule, String file)` y `matches(Finding)` lo usa.
- Construcciones: los mojos/hooks/tests que hacen `new Scope(label, files, true/false[, tests])` pasan a
  `new FullScope(...)`/`new PartialScope(...)`.

**Archivos**: `engine/Scope.java` (+2 nuevos), `engine/Engine.java`, `engine/Signed.java`, `engine/Witness.java`
(solo la firma de `fixedInCode`), `baseline/Retention.java` (+2), `exemptions/Exempting.java`,
`exemptions/Exemption.java`, `maven/*Mojo.java` (construcción del scope), tests que construyen `Scope`.

**Aceptación**: `grep -rnw 'full\|fullScope' src/main` sin booleanos (solo nombres de tipos/métodos); `Exempting`,
`Signed`, `Witness`, `Retention` sin parámetro/campo booleano de alcance; golden intacto.

**Riesgo**: medio. La diferencia full/partial tiene casos finos (partial respeta archivos borrados del disco vía
`departed`); el escenario de F1 los cubre.

**Autopsia F6**:
- *Olor*: flag `full` que atraviesa `Engine`, `Kept`, `Signed`, `Witness`, `Scope`, `Exempting`.
- *Por qué no se vio*: `flag-argument` solo marca métodos **no privados** que ramifican sobre **su propio**
  parámetro booleano; acá el booleano es componente de record, se reenvía a constructores, y se ramifica en
  métodos privados o en otra clase. `state-asked-across-methods` pide 3 métodos de la misma clase (`Kept` tenía 3,
  pero es un record privado y los accesores de record quizá no cuentan — verificar).
- *Candidatas*: `flag-travels` (un booleano que entra por constructor/parámetro y se reenvía a 2+ tipos del
  proyecto); ampliar `flag-argument` a componentes de record; `fabricated-argument` (un objeto construido solo para
  pasarlo a un método, con valores de relleno `0`/`""`/`-1`).

---

## F7 — Metadata como dato (`RuleCard`) y catálogos

**Objetivo**: lo que una regla dice de sí misma es un valor; la clase de la regla es su comportamiento (§1 R2, R6).

**Diseño objetivo**:
- `rules.RuleCard` (record): `id`, `principle`, `description`, `remedy`, `Diagnosis diagnosis`, `Set<String>
  alsoAnswers`. Con métodos de presentación que hoy están en otro lado (p. ej. las líneas que imprime
  `ExplainText` y que usa `ConsoleReport`), para que no sea un record sin comportamiento.
- `Rule` pasa a: `RuleCard card()`, `boolean perFile()`, `Bookkeeping bookkeeping()`, `Inspection inspection(Project)`.
  `id()` queda como `default` que lee la tarjeta (muy usado). Cada regla construye su tarjeta **una vez**: en un
  campo `private static final RuleCard CARD` (inmutable, no dispara `mutable-static-field`), o en el constructor
  cuando la descripción depende de parámetros (`ceiling`, `factoryPrefixes`…).
- `RuleCardGoldenTest` (F0) es la red: ni una coma distinta.
- Catálogos: `rules.Rules` se parte en `RuleCatalog` (las activas, en orden; `all`, `perFile`, `projectWide`, `ids`,
  `known`) y `CandidateCatalog` (las de `survey`); `Rules.each(Consumer)` se va (devuelve lista). El renombre de
  `Rules` a `RuleCatalog` puede esperar a F8 si conviene (allí cambia el constructor); acordar con el revisor.
- Renombres de clases de reglas en plural (decisión (g)): `ClonedMethods`→`ClonedMethod`,
  `StaticFilledByInstances`→`StaticFilledByInstance`; ids sin cambio.

**Archivos**: las 60+ reglas (`rules/*.java`, quitar ~835 líneas de metadata + ~280 de diagnosis como métodos),
`Rule.java`, `Rules.java`, `report/ConsoleReport.java`, `report/ExplainText.java`, `report/SurveyReport.java`,
`autopsy/*` que lean metadata de reglas, `SelfCheckTest` (quitar los dos plurales), `doc/reglas` (nombres de clase).

**Pasos**: 1) `RuleCard` con test; 2) `Rule.card()` con default que arma la tarjeta desde los métodos viejos (puente);
3) migrar reglas en tandas de ~10 corriendo `RuleCardGoldenTest`; 4) quitar el puente y los métodos viejos;
5) catálogos; 6) renombres.

**Aceptación**: ninguna regla sobrescribe `principle()/description()/remedy()/diagnosis()`; líneas de `rules/`
bajan ≥ 800; golden intacto; `PLURAL_FROZEN` −2.

**Riesgo**: medio: mucho archivo, poco riesgo lógico. Paralelizable con F6 porque F6 no toca `rules/` y F7 no toca
`engine/` (el renombre `Rules`→`RuleCatalog`, que sí lo toca, se deja para F8 si F6 corre en paralelo).

**Autopsia F7**:
- *Olor*: 60 clases × 4–5 métodos que solo devuelven un literal: datos escritos como comportamiento.
- *Por qué no se vio*: ninguna regla mira "sobrescrituras que devuelven una constante"; `overridden-to-nothing`
  (candidata) mira cuerpos vacíos.
- *Candidata*: `constant-overrides` (un tipo cuyas N+ sobrescrituras de una interfaz devuelven cada una un literal o
  una constante, repetido en M+ implementaciones: la interfaz pide datos, no comportamiento).

---

## F8 — `Workspace`: raíz de composición y fin del service locator

**Objetivo**: los objetos de una corrida se arman en un lugar y se entregan; `Engine` deja de prestar sus
colaboradores; las reglas dejan de tocar disco (§2 C, §1 R5).

**Diseño objetivo**:
- `engine.Workspace` (por raíz): construido con `Layout`, `Settings`, versión, `Clock`. Crea una vez y entrega a quien
  corresponda: `BaselineStore`, `ExemptionsFile`, `Autopsies`, `Proposal`, `Seal`, `Recall`, `RuleCatalog`, `Witness`,
  `Engine`. Los mojos piden **operaciones** al `Workspace` o al objeto concreto que necesitan, recibido por
  constructor, en vez de `engine.store()`, `engine.rules()`, `engine.exemptionsFile()`, `engine.approvalFile()`,
  `engine.autopsies()`, `engine.witness()`. Esos getters se borran de `Engine`.
- `RuleCatalog` recibe sus colaboradores: no construye `Layout` ni `Seal` (hoy `Rules:30-37`). `Reach` y `Seal` se los
  da `Workspace`.
- `PluralName` deja de leer el baseline del disco y de parsear su formato: recibe del `Workspace` un
  `FrozenNames`/`FrozenKeys` (las claves congeladas de su propio `Ledger`, vía `BaselineStore`). Mismo resultado.
- `SealedSurface.findings()` deja de escribir en disco: produce el `Harvest`; la escritura (lo que sea que hoy hace:
  `Seal` adopting / dropped) pasa a un paso del motor (F9 `SurfaceProposalStep`) o al `Seal` llamado desde el motor.
  Es la parte delicada: leer `SealedSurface` y `SealedSurfaceTest` primero y listar cada efecto.
- `Rules` → `RuleCatalog` (sale de `PLURAL_FROZEN`).

**Archivos**: `engine/Workspace.java` (nuevo), `engine/Engine.java`, `rules/Rules.java`→`RuleCatalog.java`,
`rules/PluralName.java`, `rules/SealedSurface.java`, `rules/UnpromisedMember.java`, `surface/Seal.java` (lo justo),
`maven/*` (usos de getters de `Engine`), `report/ExplainText.java`, tests.

**Pasos**: 1) caracterizar efectos de `SealedSurface` (test que lista archivos escritos por una corrida; debe seguir
igual tras mover la escritura); 2) `Workspace` con test (arma todo desde un `@TempDir`); 3) mojos a `Workspace` uno
por uno; 4) borrar getters; 5) `PluralName`; 6) `SealedSurface`; 7) `RuleCatalog`.

**Aceptación**: `Engine` sin getters públicos de colaboradores; `grep -rn 'Files\.\|java.nio.file.Files' src/main/java/com/fpetrola/cerco/rules` = 0;
`new Layout(` solo en los puntos de entrada (mojo base y `HookMain`); golden intacto; `PLURAL_FROZEN` −1.

**Riesgo**: alto por `SealedSurface` (efectos en disco firmados). Mitigación: el test de efectos del paso 1 más
`SealedSurfaceTest` y `DiskFormatsGoldenTest` (seal).

**Autopsia F8**:
- *Olor*: service locator (`engine.store()`, `engine.rules()`…, usados por los mojos para llegar más lejos); una
  consulta con efectos (`findings()` que escribe); una regla que lee el formato del baseline.
- *Por qué no se vio*: `reached-through` mira `a.b.m()` (campo), no `a.b().m()` (getter); `handed-out-whole` solo
  colecciones. No hay regla de efectos en consultas ni de capas.
- *Candidatas*: ampliar `reached-through` a cadenas de getters sobre tipos del proyecto (`a.b().c()` desde N+
  miembros); `query-with-effects` (método que devuelve valor y llama a `Files.write`/`delete`/un `write` del
  proyecto); `forbidden-import` configurable (p. ej. `rules` no importa `java.nio.file.Files`).

---

## F9 — `Engine` como pasos y `Witness` partido

**Objetivo**: `Engine.run` lee como una lista de pasos con nombre; nada de `List<String> notes/problems` mutadas por
todos (§2 C, F).

**Diseño objetivo**:
- `engine.RunLog`: el colector tipado de `notes` y `problems` (`note(String)`, `problem(String)`, `addAll(...)`),
  que termina en el `Outcome`. Reemplaza los `List<String>` pasados de mano en mano.
- Pasos (clases chicas, cada una con test propio usando el escenario de F1 como red):
  - `Adoption` (hoy `Engine.adopt` + `adopting`): qué reglas llegaron, en full se congelan y se anota, en parcial se
    saltean con nota (el comportamiento por scope lo da `Scope`, F6).
  - `SurfaceProposalStep` (hoy `Engine.proposed`): asienta la propuesta y decide si los hallazgos esperan firma.
  - `AutopsyDebt` (hoy `Engine.owed`): autopsias debidas, archivadas, reglas no construidas.
  - `ExemptionStep` (hoy `exempt` + parte de `Signed`).
  - `Witnessing` (hoy `witnessed` + `witness.problems()`).
- `Witness` (132 líneas, 3 cosas) se parte en: `DigestBook` (digests por archivo + `self`; reemplaza `Digests`, sale
  de `PLURAL_FROZEN`) usando `KeyValueFile`; `LooseningRecord` (lo aflojado que un humano acepta); los mensajes
  quedan en quien los produce. Los nombres `"digests"`/`"self"` repetidos en `BaselineStore.RECORDS` pasan a
  constantes de `DigestBook` (mismo texto).
- `Engine.run` ≤ 25 líneas; `Engine` ≤ 150 líneas.
- `ApproveMojo` y `AuditMojo` usan los mismos pasos/objetos (no reconstruyen `Seal`/`Proposal`: hoy `Engine:70` y
  `ApproveMojo:52,65,79`).

**Archivos**: `engine/Engine.java`, `engine/Witness.java`→`DigestBook.java`+`LooseningRecord.java`,
`engine/Digests.java` (se va), `engine/Signed.java`, `engine/Outcome.java`, nuevos pasos, `baseline/BaselineStore.java`
(`RECORDS`), `maven/ApproveMojo.java` (solo cableado), tests.

**Aceptación**: `Engine` sin `List<String>` en firmas privadas; `run` ≤ 25 líneas; ningún paso > 100 líneas;
`DiskFormatsGoldenTest` (digests, aflojados) y escenario intactos; `PLURAL_FROZEN` −1.

**Riesgo**: alto (orden de notas y problemas es visible en el reporte; el `RunLog` debe conservar exactamente el orden
actual de inserción: el escenario de F1 lo fija).

**Autopsia F9**:
- *Olor*: clase dios de 331 líneas (bajo el techo de 400) con ~9 responsabilidades; collecting parameter sin tipo.
- *Por qué no se vio*: `file-length` mide tamaño, no cohesión; `Cohesion` existe solo como lectura de `file-length`
  (sugiere modelo cuando ya hay hallazgo), no como regla.
- *Candidatas*: `low-cohesion` (grupos disjuntos de campos/métodos — usar `Cohesion` — en una clase de 150+ líneas,
  aunque no pase el techo); `untyped-collector` (un `List<String>` recibido como parámetro y llenado con `add` en N+
  métodos).

---

## F10 — Formularios markdown y `Candidate`

**Objetivo**: un formulario markdown se parsea, valida y reescribe con un solo modelo; las respuestas de la autopsia
son tipos (§3 A, B).

**Diseño objetivo**:
- Paquete nuevo y chico `form` (lo usan `autopsy` y `surface`, que no deben depender uno del otro):
  `form.MarkdownForm` con `form.Section` (título, cuerpo sin comentarios `<!--…-->`). Un solo
  parser (hoy `autopsy/Form:25-42` y `surface/Proposal:143-151`), un solo strip de comentarios (hoy ×3 + 
  `ApproveMojo:75`), un solo render de sección (`Proposal.section`, `Template`), un solo reemplazo de sección
  (`Autopsies.withSymptom`, `Proposal.text`).
- `FieldRule` (interfaz) con `AtLeast(n)`, `PlacesExist`, `NoneWithReason`: lo que hoy repiten `FormCheck.atLeast`,
  `Proposal.missing`, `FormCheck.elsewhere/declined`, `ExemptionEntry.wrong`. Los mensajes salen idénticos.
- `Candidate` (sealed interface): `Proposed(ruleId)`, `CoveredBy(ruleId)`, `None(reason)`, `SameAs(autopsyId)`, con
  `Candidate.parse(String)` (único lugar que mira prefijos `rule:`/`covered-by:`/`none:`/`same-as:`) y métodos
  polimórficos `check(Solved, …)`, `owes(…)`, `declines()`. Reemplaza el `Map<String, BiFunction>` de
  `FormCheck:28` y los sondeos de prefijo en `Backlog.proposal`, `Form.named/declines`.
- `Proposal` (194 líneas, 3 responsabilidades) se parte en: el formulario (`ProposalForm` sobre `MarkdownForm`), su
  asentamiento (`settle`) y su firma (`sign` → `Seal`). `byModule` queda para F11.
- `autopsy.Ledger` (choca de nombre con `model.Ledger` de F5) → `autopsy.OwedLedger` o `PendingShelf`.
- Plurales de `autopsy`: `Autopsies` → `AutopsyDesk`, `References` → `ReferenceIndex` (salen de `PLURAL_FROZEN`).
- `ExemptionEntry` (bean de SnakeYAML que valida con out-param): la validación pasa a `FieldRule`s y devuelve una
  lista de problemas; el bean queda solo para SnakeYAML.

**Archivos**: `autopsy/*`, `surface/Proposal.java`, `exemptions/ExemptionEntry.java`, `maven/ApproveMojo.java:75`
(strip), nuevos en `form/`, tests `AutopsiesTest`, `SealedSurfaceTest`, `ExemptionsFileTest` (se mantienen).

**Aceptación**: un solo regex de comentarios en `src/main`; ningún `Map` de `String` a función en `autopsy`;
`grep -rn '"rule:"\|"none:"\|"covered-by:"\|"same-as:"' src/main` solo en `Candidate`; golden de autopsias y seal
intactos; `PLURAL_FROZEN` −2.

**Riesgo**: medio. Los formularios los escribe el agente y los lee un humano: espacios y saltos de línea al
reescribir secciones deben ser idénticos (golden F1).

**Autopsia F10**:
- *Olor*: parseo duplicado de markdown; despacho por clave de texto a lambda para esquivar `no-switch`.
- *Por qué no se vio*: `dispatch-by-key` existe y lo encontraba, pero es **candidata**; el regex duplicado es un
  literal repetido en 3+ clases que ninguna regla mira.
- *Candidatas*: promover `dispatch-by-key`; `repeated-pattern` (el mismo literal de regex en N+ miembros).

---

## F11 — Superficie con tipos

**Objetivo**: firmas, módulos, tipos de miembro y pistas son valores, no `String` re-parseados ni booleanos (§3 F).

**Diseño objetivo**:
- `surface.Signature` (firma de miembro; hoy texto re-parseado en `Named`, `SealFile`, `Proposal.byModule:156`).
- `surface.Module` (con `Module.ROOT` en vez de `""`, y su nombre visible "the project"/`_root` como método: mismos
  textos).
- `surface.MemberKind` (enum o sellado) en vez de `Offered.kindOf`/`offer` por if-chain.
- `Hint` con predicado propio (hoy `Offered.hints`, una regex por `Hint` en una cadena).
- `Member` (9 parámetros, 3 booleanos) → compuesto de `Signature`, `MemberKind`, `Openness`/`Reach` y un
  `Exposure` (lo que hoy dicen los booleanos).
- `Reach.takes(...)`, `Offered.walk/callable` sin flags: métodos con nombre o polimorfismo de `Reach`.
- `Seal` se parte: almacenamiento (`SealStore`), migración legacy (`LegacySeal`), registro de lo que salió
  (`DroppedLog`) y el flag mutable `adopting` se vuelve un estado explícito (`Seal` adoptando vs firmado como dos
  tipos, o un objeto que se pasa) — elegir lo más simple con test.
- `SealFile` por extensión/forma de línea → una `SealLine` polimórfica (`Signed`, `Comment`, …) con
  `SealLine.parse`.
- `Surfaces` → `SurfaceMap` (sale de `PLURAL_FROZEN`).

**Archivos**: `surface/*`, `rules/SealedSurface.java`, `rules/UnpromisedMember.java` (usos), tests `SealFileTest`,
`SurfacesTest`, `SealedSurfaceTest`.

**Aceptación**: ningún `substring` sobre claves o firmas fuera de `Key`/`Signature`; `Member` ≤ 4 componentes y
ningún booleano; golden de seal y de hallazgos de superficie intactos; `PLURAL_FROZEN` −1.

**Riesgo**: medio. El seal está firmado: cada byte del YAML/archivo de seal cubierto por F1.

**Autopsia F11**:
- *Olor*: constructor de 9 parámetros con 3 booleanos; `""` como centinela de "raíz"; firmas en texto re-parseadas.
- *Por qué no se vio*: `flag-argument` no mira constructores ni records; `absence-as-state` solo `null`.
- *Candidatas*: `boolean-crowd` (constructor/record con 2+ booleanos); `sentinel-value` (un literal —`""`, `-1`—
  comparado como caso especial en N+ miembros).

---

## F12 — Borde Maven: `ApprovalSession` y mojos como plantilla

**Objetivo**: la aprobación es dominio testeable; los mojos son adaptadores finos (§3 D, E).

**Diseño objetivo**:
- Paquete `approval`: `ApprovalSession` (el guion de `ApproveMojo.run` + `surfaceToSign`), que recibe un `Ballot`
  (interfaz: `show(String)`, `boolean confirms()`), un `Approver` (nombre: hoy `GIT_AUTHOR_NAME`/`user.name`), y un
  `Clock` (hoy `LocalDate.now()` directo). `ConsoleBallot` (sobre `System.console()`) y la lectura de entorno viven en
  `maven` o `io`. Los errores de dominio son una excepción propia (`ApprovalRefused`) que el mojo traduce a
  `MojoFailureException` con el **mismo** mensaje.
- `ApprovalScriptGoldenTest` (F1) pasa a llamar a `ApprovalSession` con un `Ballot` falso y da lo mismo.
- Plantilla de mojos: `MojoContext` calcula **una vez** `root`, `Settings`, `Layout`, `Workspace` (hoy se recalcula en
  cada llamada a `root()`/`settings()`/`engine()`); `ScopeChoice` (reactor vs módulo vs archivos tocados; hoy en
  `AuditMojo`/`CheckMojo`/`QuickMojo`); `BaselineGuard` (hoy `failIfBaselineDeleted` + `freezeIfAbsent`);
  `report/GateVerdict` (hoy `AbstractCercoMojo.report`: el texto, la decisión verde/hook-pasa/rojo y el mensaje de la
  `MojoFailureException`), con test de caracterización **antes** de mover (los tres caminos).
- `ExplainMojo`, `SurveyMojo`, `AutopsiesMojo`: cuerpo ≤ 10 líneas delegando en `report`.
- Mensaje "un humano corre `mvn cerco:approve`" (~7 copias) → `ApprovalHint` único; texto idéntico.
- Migración `Layout.migrate()` sigue en `execute()` (misma posición).

**Archivos**: `maven/*`, `approval/*` (nuevo), `report/GateVerdict.java` (nuevo), `report/ExplainText.java`,
tests nuevos de `ApprovalSession`, `GateVerdict`, `ScopeChoice`, `BaselineGuard`, `MojoContext`.

**Aceptación**: ningún mojo con lógica más allá de leer parámetros y delegar; `ApproveMojo` ≤ 30 líneas; `grep -rn
'System.console\|System.getenv\|LocalDate.now()' src/main` solo en adaptadores de borde (`maven`, `hooks.HookMain`,
`io`); `maven` no importa `hooks`; golden de aprobación intacto.

**Riesgo**: alto: la firma humana. Además los mojos no se pueden correr en tests unitarios: hacer una **corrida
manual** de `mvn cerco:approve` en un proyecto de prueba (p. ej. cerco-demo-2) antes del commit; la hace Fernando.

**Autopsia F12**:
- *Olor*: orquestación de dominio en el adaptador del framework, con dependencias ambientales directas (consola,
  entorno, reloj) que la hacen intesteable.
- *Por qué no se vio*: ninguna regla mira dependencias ambientales ni qué paquete puede orquestar.
- *Candidatas*: `ambient-dependency` (llamadas a `System.getenv`, `System.console`, `LocalDate.now()`,
  `Clock.systemDefaultZone()`, `System.currentTimeMillis` fuera de paquetes de borde configurados); `layer-order`
  (ya propuesta en F5) para `maven → hooks`.

---

## F13 — Hooks como objetos

**Objetivo**: el despacho de los hooks es polimórfico; sigue corriendo desde el jar pelado (§3 "Despacho por clave",
"If-chains").

**Diseño objetivo**:
- `hooks.HookGoal` (interfaz: `String name()`, `int answer(String input)`) con `GuardGoal`, `QuickGoal`, `AuditGoal`.
  `HookMain.run` busca el objetivo por nombre en una lista (no `Map` a lambda) y conserva el mismo mensaje de "unknown
  hook goal" y de uso. `HookMain` (clase y paquete) **no cambia de nombre**; `main` sigue igual.
- `HookInput` → `ToolUse` polimórfico: `BashUse` (comando: ¿escribe algo?) vs `FileEdit` (¿es `.java`?) vs `Blank`;
  reemplaza el if-chain de `HookMain.quick:72-80`.
- `SimpleCommand.isWriter` (sed/git/find/xargs por if) → `Writer`es por comando (`SedWriter`, `GitWriter`, …: cada uno
  sabe si sus argumentos escriben). `Guard.decide` en la misma línea si su cadena es por tipo de comando.
- `MavenRun` usa `io.Subprocess` (F3).
- `ShellLexer` no se toca (buen diseño).

**Archivos**: `hooks/*`, tests `HookMainTest`, `GuardTest`, `MavenOutputTest` (todos se mantienen; agregar casos
donde el if-chain no tenía test).

**Aceptación**: ningún `Map<String, Supplier/Function>` en `hooks`; `ArchitectureTest` (F3) verde; golden intacto;
comandos instalados por `InstallHooksMojo` idénticos (test de `HookSpec`/`ClaudeSettings` existente).

**Riesgo**: medio. El guard protege `.cerco/sealed`: cada caso de `GuardTest` debe seguir igual; agregar casos de
caracterización para cada rama de `SimpleCommand.isWriter` antes de partirla.

**Autopsia F13**:
- *Olor*: `Map<String, Supplier<Integer>>` como switch; if-chain sobre el nombre de herramienta y de comando.
- *Por qué no se vio*: `dispatch-by-key` candidata; `conditional-chain` tiene umbral y forma que estas cadenas no
  alcanzan (verificar cuál); `named-by-text` pide la misma comparación en 2 miembros y `"Bash"` aparece en uno.
- *Candidatas*: promover `dispatch-by-key`; revisar umbral de `conditional-chain` con estos casos como ejemplo.

---

## F14 — Vocabulario AST de las reglas

**Objetivo**: las reglas hablan de llamadas, métodos y campos, no de nodos de JavaParser y regex sueltas (§1 R3).

**Diseño objetivo**:
- `rules.Call` (envuelve `MethodCallExpr`: `receiver()`, `name()`, `arity()`, `isOnThis()`, `signature()` →
  `name/arity`, hoy ×7), `rules.Method` (envuelve `MethodDeclaration`: `overrides()` — hoy `@Override` por string ×4,
  `isSetter(Accessor)`, `isGetter()`, `enclosingType()`, `line()`), `rules.FieldRef` (`field` o `this.field`, hoy ×3
  con semánticas distintas: cada semántica queda como método con nombre propio, p. ej. `bare()` vs `qualified()`).
- `rules.Accessor`: las 6 regex de setter y 2 de getter como **variantes con nombre** (decisión (a), opción 1: sin
  cambio de hallazgos). Si el usuario elige unificar: sub-fase F14b separada, con regeneración del golden aprobada.
- Helpers que hoy son "clases de utilidad con instancia" (`Enclosing`, `Clues`, `IntType`, `ObjectProtocol` —
  instanciado en 5 clases—, `Compared`, `Arms`, `ThroughParentheses` — repetido en `EnumDecidedOutside.bare()`) se
  vuelven comportamiento de `Call`/`Method`/`FieldRef` o de un objeto con estado real. Ninguna clase sin campos
  instanciada con `new` en más de un lugar.
- `SourceLine` (F2) absorbido en `Method`/`Call`.
- `Place.FOR_OUTSIDERS` (constante en interfaz) → donde la use su comportamiento.
- Plurales: `Decisions`, `TypeTests` (rules), `Imports` (project) → nombres en singular según lo que son
  (`DecisionTable`, `TypeTestSite`/`TypeTestFinder`, `ImportTable`). `PLURAL_FROZEN` −3.

**Archivos**: `rules/*` (los helpers y las reglas que los usan), `project/Imports.java`, tests de reglas (se
mantienen).

**Pasos**: por concepto (`Call` → `Method` → `FieldRef` → `Accessor` → helpers), cada uno: test unitario del concepto
sobre snippets, migrar reglas, golden. Si queda grande, partir en F14a (`Call`/`Method`/helpers) y F14b
(`FieldRef`/`Accessor`/plurales).

**Aceptación**: `grep -rn 'getBegin().map' src/main/java/com/fpetrola/cerco/rules` ≤ 1; los 6 regex de setter
viven en `Accessor`; `"Override"` literal en un solo lugar; ninguna clase de `rules` sin estado instanciada en 2+
lugares; golden intacto; `PLURAL_FROZEN` −3.

**Riesgo**: medio-alto: muchas reglas, semánticas sutiles. El golden sobre corpus con olores es la red; ninguna
"mejora" de detección en esta fase.

**Autopsia F14**:
- *Olor*: helpers estáticos disfrazados de instancia; la misma noción (setter) escrita 6 veces distinto.
- *Por qué no se vio*: `no-static-method` mira el modificador `static`; una clase sin estado cuyos métodos solo usan
  parámetros, instanciada con `new` donde se la necesita, es lo mismo con otra ropa. `utility-class-name` solo mira
  el sufijo. Las 6 regex son literales distintos, así que ninguna regla de repetición las junta.
- *Candidatas*: `stateless-instance` (clase sin campos de instancia, todos sus métodos usan solo parámetros, y se
  instancia en 2+ lugares); `repeated-pattern` (F10) con similitud, no igualdad.

---

## F15 — Cierre: ratchet y backlog de reglas

**Objetivo**: dejar la vara más alta donde el usuario decida y convertir las autopsias en un backlog accionable.

**Entregables**:
1. `SelfCheckTest` con `PLURAL_FROZEN` **vacío** (y la constante borrada). Si quedara algún plural justificado, la
   justificación en el cierre.
2. Ratchet según decisión (d): agregar a `SelfCheckTest` (o un `StrictSelfCheckTest`) la configuración elegida y
   congelar lo que quede en un baseline **del repo** solo si el usuario lo pide (hoy cerco no se gatea a sí mismo con
   `.cerco/`).
3. Métrica final de `StrictSelfMetricTest` vs base (1.064) por regla, en el cierre.
4. `wiki/plans/cerco-oop-refactor-backlog-reglas.md`: una tabla con cada regla candidata de las autopsias, deduplicada
   y priorizada:

   | Candidata | Qué detecta | De qué fase | Casos en cerco antes | Falso positivo probable | Prioridad sugerida |
   |---|---|---|---|---|---|

   Candidatas reunidas por el plan (las fases pueden agregar/descartar): `text-built-format`, `repeated-catch`,
   `constructed-everywhere`, `repeated-literal`, `downcast-by-method`, `exclusive-optionals`, `parallel-interfaces`,
   `parallel-overloads`, `id-compared`, `layer-order`, `flag-travels`, `fabricated-argument`, `constant-overrides`,
   `query-with-effects`, `forbidden-import`, `low-cohesion`, `untyped-collector`, `repeated-pattern`,
   `boolean-crowd`, `sentinel-value`, `ambient-dependency`, `stateless-instance`; ajustes: `kept-together` a 2 tipos,
   `reached-through` con getters, `flag-argument` con componentes de record, `cloned-methods` con anónimas,
   `conditional-chain` (umbral); promociones: `dispatch-by-key`, `unused-member`.
   Cada candidata se mide con `mvn cerco:survey` (cuando exista) según el proceso de `doc/reglas` antes de entrar al
   catálogo; eso es trabajo **posterior** al refactor.
5. Bump de versión según (c), README/`doc/CERCO.md` actualizados si nombran clases, entrada de cambios.

**Riesgo**: bajo.

---

## Riesgos transversales

| Riesgo | Dónde | Mitigación |
|---|---|---|
| Cambiar un byte de un formato firmado y romper proyectos reales | F2, F3, F5, F6, F9, F10, F11, F12 | Golden de F1 byte a byte; prueba de campo opcional en zx-lift / cerco-demo-2 en F5, F8, F12 |
| Cambiar un hallazgo (clave, línea, detalle) | F2, F4, F7, F14 | Golden de F0 sobre corpus congelado con olores + cobertura por regla |
| Los tipos nuevos disparan reglas de cerco | todas | `SelfCheckTest` temprano; guía "cómo diseñar sin que cerco se queje" |
| Fases paralelas en un solo checkout | F3∥F2, F6∥F7, F10, F13, F14 | worktrees; o secuencial en el orden de la tabla |
| Hooks dejan de correr desde el jar pelado | F3, F13 | `ArchitectureTest`; `HookMain` fijo |
| No-determinismo escondido aparece en golden | F0, F1 | ordenar en el test; documentar, no arreglar en la red |
| Mensajes visibles cambian sin querer | F3, F9, F12 | golden de reportes, escenario y guion de aprobación |
| Refactor "mejora" detección de paso | F14 | prohibido sin decisión (a); golden lo delata |

## Referencias

- `wiki/plans/cerco-oop-refactor-research.md` — evidencia por archivo:línea.
- `README.md`, `doc/CERCO.md`, `doc/reglas/` — intención y proceso de reglas nuevas (survey antes de catálogo).
- `src/test/java/com/fpetrola/cerco/rules/SelfCheckTest.java` — `PLURAL_FROZEN`.
- `maven/InstallHooksMojo.java:29-36` — FQN de `HookMain` y argumentos que viven en proyectos de usuarios.
