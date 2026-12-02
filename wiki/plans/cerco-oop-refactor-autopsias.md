# cerco-oop-refactor — autopsias por fase

Cada fase agrega su entrada (ver "Autopsia de cada fase" en `cerco-oop-refactor-plan.md`). No se sobrescribe.

## F12 — Borde Maven: `ApprovalSession` y mojos como plantilla

**Olor quitado**: orquestación de dominio dentro del adaptador del framework, con sus dependencias ambientales
leídas en el medio del guion. `ApproveMojo.run` (37 líneas + `surfaceToSign`) decidía qué se firma, en qué orden se
muestra, qué respuesta vale y qué se escribe, y en el camino llamaba a `System.console()`, `System.getenv`,
`LocalDate.now()` (dos veces) y `Files.isRegularFile(layout().proposal())`. La única forma de fijarlo era copiar el
guion a mano en el test (F1), que podía divergir sin que nada lo notara. Lo mismo, más chico, en el resto de los
mojos: `AbstractCercoMojo.report` mezclaba texto, decisión verde/hook/rojo y mensaje de falla; `root()` y
`settings()` se recalculaban en cada llamada; `AutopsiesMojo` armaba su texto; `QuickMojo` importaba
`hooks.HookInput` para leer un campo del JSON; `ExplainMojo` le pedía al `Workspace` su `BaselineStore` entero y
`ApproveMojo` su `Seal` sólo para `dropped()`.

```java
// ApproveMojo.run, antes: el guion, la consola, el entorno y el reloj en el mismo método
Console console = System.console();
console.printf("  configuration: %s%n", settings().isDefault() ? "defaults" : settings().fingerprint());
String answer = Optional.ofNullable(console.readLine("Type 'yes' to approve: ")).orElse("");
signing.approve(loaded, approver(), LocalDate.now());
workspace.seal().dropped().forEach(gone -> console.printf("  noting what left the seal ...: %s%n", gone));
```

Ahora `approval.ApprovalSession(Workspace, Layout, Clock).approve(Scope, Ballot, approver)` es el guion; `Ballot`
(`show`, `answer(prompt)`) es la terminal, `ApprovalRefused` lleva el mensaje exacto con que falla el goal
(`ApproveMojo` lo traduce a `MojoFailureException` con el mismo texto y la misma causa). `ConsoleBallot` y la
lectura de `GIT_AUTHOR_NAME`/`user.name` quedan en `maven`; el reloj es el `Clock.systemDefaultZone()` del
`MojoContext`. `ApprovalScriptGoldenTest` ya no tiene copia del guion: llama a la sesión con un `Ballot` que contesta
lo que se le dice, y los cuatro goldens (`yes`, `no`, `refused` y el nuevo `incomplete`, generado contra el código
viejo antes de mover) dan byte a byte lo mismo. Los mojos son plantilla: `MojoContext` (raíz, `Layout`, settings y
`Workspace` una vez, settings perezosas como antes), `ScopeChoice`/`ModuleRoots` (reactor, módulo, archivos tocados,
por módulo; sin Maven, testeable), `BaselineGuard` (`requirePresent`, `freezeIfAbsent`), `report.GateVerdict` (los
tres caminos, dichos con una `report.Voice`; `LogVoice` es el log de Maven), `ReportGoal` (los goals que sólo
imprimen: un único `System.out.print`), `report.BacklogText` (`autopsies`), `ChangeLookup` (lee `file_path` con
`json`, así `maven` no importa `hooks`). `Workspace` pierde `store()` y `seal()`: `explained(CatalogReading)` (que
`ExplainText` implementa) y `droppedFromSeal()`. `Signing.configuration()` dice la línea de configuración.
`ConsoleReport` lista problemas y notas con un `listed(title, items)` propio y `Outcome.noted(texto)` es la consulta
que los tests repetían como `notes().stream().anyMatch(...)`.

**Por qué cerco no lo vio**:
- Ninguna regla mira dependencias ambientales: `System.console()`, `System.getenv`, `LocalDate.now()` son llamadas
  estáticas del JDK, y `no-static-method` mira declaraciones, no llamadas. `borrowed-mode` ve `Locale.getDefault()`
  pero no la consola ni el reloj.
- Ninguna regla mira qué paquete puede orquestar: un método de 37 líneas de dominio en una clase que extiende
  `AbstractMojo` es, para `method-length`, un método largo más (y bajo el techo de 40 por defecto).
- El test que copiaba el guion es un clon entre `main` y `test`: `no-cloned-methods` compara métodos dentro del
  código juzgado, y los tests sólo se oyen.
- `walked-from-outside` sobre `Outcome.notes()` sólo apareció cuando F9 declaró otro `notes()` sin argumentos
  (`RunLog`): la regla cuenta un accesor de record recién cuando su nombre es "del proyecto".
- La entrega de un colaborador entero (`store()`, `seal()`) a un solo cliente que usa un método no tiene regla:
  `handed-out-whole` sólo mira colecciones (lo mismo dijo F8).

**Reglas candidatas**:
- `ambient-dependency`: llamadas a `System.getenv`, `System.getProperty`, `System.console`, `System.in/out/err`,
  `LocalDate.now()`/`LocalDateTime.now()`/`Instant.now()` sin `Clock`, `Clock.systemDefaultZone()`,
  `System.currentTimeMillis` fuera de paquetes de borde configurados (aquí `maven`, `hooks.HookMain`, `io`). Umbral: 1.
  Medición en `4e45b5a`: 8 en `maven` (consola 1, entorno 1, `LocalDate.now()` 2, `System.out` 3, reloj 1), dos de
  ellas (las fechas) en medio del guion de dominio; fuera de `maven`/`hooks`/`io`, 0, porque F8 ya había metido el
  `Clock` en `Workspace`. Después: 4, todas en el borde (consola y entorno en `ApproveMojo`, `System.out` en
  `ReportGoal`, reloj en `AbstractCercoMojo`). Falso positivo: `System.nanoTime()` para medir milisegundos (`Engine`), que se excluiría por no ser
  una fecha ni una entrada.
- `copied-script` (test que repite el cuerpo de un método de `main`): un método de test cuyas sentencias, normalizadas
  como en `no-cloned-methods`, coinciden en 10+ con un método de `main`. Medición: 1 (`approve` del golden contra
  `ApproveMojo.run`). Falso positivo: tests que arman el mismo escenario que un `main` de ejemplo.
- `layer-order` (propuesta en F5) cubre `maven → hooks` y un mojo que importa `form`/`io.Attempt` para leer un
  formulario: el borde puede importar dominio, pero un mojo con 4+ tipos de dominio distintos en un método es
  orquestación. Falso positivo: la raíz de composición (`MojoContext`), que se excluiría por construir y no llamar.
- `lent-collaborator`: un getter público que devuelve un colaborador mutable (con disco o estado) usado por un único
  cliente que llama un único método suyo. Medición: `Workspace.store()` (ExplainMojo, `frozenOn`+`explained`) y
  `Workspace.seal()` (ApproveMojo, `dropped`). Falso positivo: los getters que usan los tests para inspeccionar.

**Medición rápida**: antes (`4e45b5a`) `ApproveMojo` 90 líneas con 3 llamadas ambientales en el guion; 7 mojos con
lógica (cálculo de alcance, guardia de baseline, veredicto, texto); `maven → hooks` 1 import; `Workspace` con 8
getters de colaboradores; golden de aprobación con ~60 líneas de guion copiado. Después: `ApproveMojo` 33 líneas (19
de clase) sin guion; los mojos leen parámetros y delegan (el más largo, `SurveyMojo.text`, 9 líneas); `maven → hooks`
0; `Workspace` con 6 getters (`engine`, `rules`, `signing`, `autopsies`, `witness`, `proposal`) y 4 operaciones; el
golden llama a la sesión.

**Desvíos y notas**:
- `Ballot.answer(prompt)` devuelve lo tecleado en vez de `confirms()`: la regla "exactamente yes, sin importar
  mayúsculas ni espacios" es del dominio y así la recorre el golden; en `ConsoleBallot` sólo queda el `null` → `""`.
- El aprobador es un `String` (no un tipo `Approver`): el mojo lo lee una vez y la sesión no hace nada más con él.
- `ApprovalHint` no se hizo: las ~7 apariciones de `mvn cerco:approve` son frases distintas en 8 paquetes, no copias
  de un mensaje; un tipo para el fragmento acoplaría paquetes sin quitar texto repetido.
- La sesión recibe el reactor como `Supplier<Scope>`: las fuentes se recorren donde lo hacía HEAD (en
  `surfaceToSign`, después de cargar las excepciones y mostrar el anuncio). La versión del proyecto también se lee
  recién al armar el `Workspace`, como antes.
- `InstallHooksMojo` sigue armando él mismo los `HookSpec` y el comando del lanzador: fuera del alcance de F12 (no
  es dominio de cerco sino configuración de Claude Code); queda como lógica en un mojo.
- Hallado al testear la sesión, sin arreglar (preexistente, preservado): `approve` en un proyecto nunca congelado
  revienta en `BaselineStore.unfreeze` (`frozenLines().get(0)` sobre una lista vacía) al llamar `Witness.accept()`.
- `no-package-cycles` del métrico estricto (autopsy, engine, rules, surface) viene de los tests (`includeTests`):
  en `main` esos paquetes no se importan en ciclo. Queda para F15.
- La corrida manual de `mvn cerco:approve` en un proyecto de prueba no se hizo: la hace Fernando.

## F9 — `Engine` como pasos y `Witness` partido

**Olor quitado**: cuatro juntos. (1) Un *collecting parameter* sin tipo: dos `List<String>` (`notes`, `problems`)
creados en `Engine.run` y pasados de mano en mano a `adopt`, `fed`, `owed`, `proposed`, a tres métodos de `Scope` y
a `Signed.problemsSoFar()` (que devolvía una `ArrayList` "para que la corrida siga agregando"); el orden de inserción
era el orden del reporte y nadie lo nombraba. (2) Una clase de ~9 responsabilidades con un constructor de 12
parámetros. (3) Acoplamiento temporal en `SealUpkeep`: la cosecha le contaba lo ofrecido y el motor tenía que
acordarse de llamar `keep()` después de los ledgers; el estado vivía en un objeto compartido entre corridas.
(4) Booleanos de relleno: `fixed(solved, digests, read(DIGESTS), false, false)`.

```java
// Engine.run, antes: el colector viajando, y la cosecha escribiendo después por una llamada que había que recordar
List<String> notes = new ArrayList<>();
if (store.exists()) { active = adopt(active, scope, notes); }
int parsed = fed(scope, pass, notes);
...
upkeep.keep();
List<String> problems = signed.problemsSoFar();
List<Owed> owed = owed(scope.fixedInCode(witness, solved, pass.digests()), signed, problems);
// Witness.fixedInPart, antes
return fixed(solved, digests, read(DIGESTS), false, false);
```

Ahora `Engine.run` (19 líneas) es una lista de pasos que `Workspace` arma y le entrega (constructor de 6 pasos):
`Reading` (reglas del alcance + `Adoption` + `Feed`/`Recall`), `ExemptionStep` (firma y `Context`), `Ledgering`
(conciliar y congelar), `Witnessing` (arreglado frente a aflojado; al final digests y problemas, o la nota de "sin
baseline"), `AutopsyDebt`, `SurfaceProposalStep`. Notas y problemas van a un `RunLog` (`note`, `noteEach`,
`problem`, `problemEach`), que conserva el orden. La cosecha de `SealedSurface` trae su `model.Aftermath`
(`FoundHarvest(findings, aftermath)`; `SealUpkeep.after(offered)`), y `Pass.settled` lo cumple una vez, después de
todos los ledgers, dentro del mismo método: `SealUpkeep` no guarda estado. `Witness` se parte en
`baseline.DigestBook` (`digests` + `self`: archivos, proyecto, defaults; sus nombres son los de `BaselineStore.RECORDS`),
`LooseningRecord` (lo aflojado y su mensaje) y `Hindsight` (`projectSame`/`filesLeft`, con `NOTHING` para una corrida
parcial); `Digests` pasa a `DigestSheet` y `PLURAL_FROZEN` desaparece. `Scope` es una clase abstracta sellada: hacia
afuera sólo `label`/`files`/`tests`/`names`; lo que pide el motor (que recibe `Pass`, `Witness`, `RunLog`) es
package-private.

**Por qué cerco no lo vio**:
- `file-length` mide tamaño, no cohesión: `Engine` tenía 170 líneas tras F8 (331 al empezar el refactor), bajo el
  techo de 400. `Cohesion` existe sólo como lectura de `file-length`.
- No hay regla de *collecting parameter*: un `List<String>` recibido como parámetro y llenado con `add`/`addAll` en
  métodos distintos no tiene nombre en el catálogo. `flag-argument` no mira literales booleanos en la **llamada**
  (`fixed(..., false, false)`), sólo métodos no privados que ramifican en su propio parámetro; `fixed` era privado.
- No hay regla de parámetros largos (12 en un constructor package-private).
- El acoplamiento temporal (`offered(...)` y luego `keep()`) es invisible por sintaxis: dos métodos públicos
  correctos por separado, con un buffer en un campo que sobrevive a la llamada.
- Efecto colateral en la métrica: declarar `RunLog.notes()` hizo que `walked-from-outside` empezara a contar los
  paseos de `Outcome.notes()` (5 miembros, preexistentes): la regla sólo mira métodos "del proyecto" por nombre, y un
  accesor de record no lo era hasta que otro tipo declaró uno igual.

**Reglas candidatas**:
- `untyped-collector`: un parámetro `List<String>`/`Collection<String>` (o `StringBuilder`) que el método llena con
  `add`/`addAll`/`append`, en 3+ métodos de la misma clase que lo reciben y lo pasan. Umbral: 3 métodos.
  Medición: en `eb5152d`, `notes` en `adopt`, `fed`, `proposed` + `Scope.adopted`/`recalled`, `problems` en
  `owed`, `proposed` (7). Falso positivo: *builders* de texto en renderizadores (`ConsoleReport`), donde la lista es
  la salida; se excluiría si el método devuelve `void` y es el único que crea la lista.
- `literal-flags-at-call`: una llamada con 2+ literales `true`/`false` como argumentos. Umbral: 2 en la misma
  llamada. Falso positivo: constructores de `record` de configuración (`new Settings(..., true, ..., true, ...)`),
  que se excluirían por ser constructores de records.
- `long-parameter-list`: 8+ parámetros en un método o constructor, también privados. Falso positivo: records de
  valor (`Settings`, `Outcome` con 11 componentes), que se excluirían o tendrían otro umbral.
- `buffered-between-calls`: un campo colección que un método público llena y otro público vacía (`clear()`), en una
  clase sin otro estado mutable. Falso positivo: colas y caches legítimas; exigir que el que vacía también lo
  recorra (`forEach` + `clear`).
- `low-cohesion` (la de la planificación): grupos disjuntos de campos/métodos (usar `Cohesion`) en una clase de 150+
  líneas, aunque no pase el techo. `Engine` en F8: 12 campos; `freeze` sólo usaba 5.

**Medición rápida** (en `eb5152d`): `Engine` 170 líneas, constructor de 12 parámetros, 2 `List<String>` pasados a 7
firmas; 1 buffer entre llamadas (`SealUpkeep.told`); 1 llamada `false, false`; `PLURAL_FROZEN` = {`Digests`}.
Después: 57 líneas, 6 pasos, 0 / 0 / 0, `PLURAL_FROZEN` eliminado.

## F8 — `Workspace`: raíz de composición y fin del service locator

**Olor quitado**: tres juntos. (1) `Engine` construía sus colaboradores a partir de una ruta y los prestaba con
getters a los mojos, que llegaban por ahí a lo que de verdad querían; (2) una consulta con efectos en disco:
`SealedSurface.findings()` adoptaba y achicaba el sello al hacer su cosecha; (3) una regla que leía y parseaba el
formato del baseline, y un catálogo que armaba `Layout` y `Seal` por su cuenta.

```java
// maven, antes: el motor como localizador de servicios
new ConsoleReport(engine.rules(), engine.autopsies().modelsByRule()).render(outcome);
Approval.of(..., Optional.of(engine.configDigest())...).write(engine.approvalFile());
// SealedSurface.unsigned, antes: armar el hallazgo escribía en .cerco/sealed/surface
if (project.sawEveryFile()) { seal.adoption().ifPresent(adoption -> adopt(adoption, offered)); offered.forEach(seal::shrink); }
// PluralName.frozenKeys, antes: la regla sabía dónde y cómo guarda el baseline
frozen.filter(Files::isRegularFile).map(file -> new TextFile(file, ...).text().lines().filter(l -> l.contains("\t"))...
```

Ahora `engine.Workspace(Layout, Settings, versión, Clock)` arma una vez `BaselineStore`, `Seal` + `SealUpkeep`,
`RuleCatalog` (recibe `Frozen`, `Seal` y `SealUpkeep`; ya no ve `Layout` ni `Path`), `Signing` (excepciones + firma:
`load`, `approve`, `configDigest`, `signed()` para el motor), `AutopsyDesk`, `Witness`, `Proposal` y el `Engine`, cuyo
constructor es package-private y recibe todo hecho. `Engine` pierde `store()`, `rules()`, `exemptionsFile()`,
`approvalFile()`, `autopsies()`, `witness()` y `configDigest()`. Los mojos piden a `AbstractCercoMojo.workspace()`
(uno por ejecución, perezoso como `layout()`). `PluralName` recibe un `model.Frozen` (`keysOf(rule)`), que implementa
`BaselineStore` con su propio lector. `SealedSurface` sólo lee el sello y le cuenta a `SealUpkeep.offered(...)` lo que
ofreció una corrida que vio todo; el motor llama `upkeep.keep()` después de los ledgers y antes de la propuesta.
Cero `Files.` en `rules/`; `new Layout(` sólo en `AbstractCercoMojo` y `HookMain`.

**Por qué cerco no lo vio**:
- `reached-through` mira `a.b.m()` sobre **campos**; `engine.autopsies().modelsByRule()` es la misma cadena por
  getters y pasa. `handed-out-whole` sólo mira colecciones: entregar el colaborador entero (`BaselineStore`) no cuenta.
- No hay regla de efectos en consultas: `unsigned(...)` devuelve una lista y, de paso, `Adoption.adopt`/`Seal.shrink`
  escriben. El efecto estaba dos llamadas más abajo, en otro paquete.
- No hay regla de capas: `rules` importaba `io.TextFile` y `java.nio.file` (vía nombres calificados
  `java.util.Optional<java.nio.file.Path>`, `java.nio.file.Files::isRegularFile`, que ni siquiera aparecen en los
  imports: una regla de imports prohibidos tiene que mirar también nombres calificados en el cuerpo).

**Reglas candidatas**:
- Ampliar `reached-through` a cadenas de getters sobre tipos del proyecto: `a.b().c()` donde `b()` es un getter
  sin argumentos que devuelve un tipo del proyecto y `c` no es de `Object`. Umbral: el mismo `b()` usado así desde 2+
  clases. Medición: `engine.store()`/`rules()`/`autopsies()`/`witness()` desde 6 clases de `maven` (y 9 tests).
  Falso positivo: builders/fluidos (`x.toBuilder().y()`) y valores (`finding.key().text()`): exigir que el tipo
  intermedio tenga estado mutable o acceso a disco, o excluir records.
- `query-with-effects`: un método que devuelve algo y, en su cuerpo o en un método privado que llama, invoca
  `Files.write*`/`delete*`/`createDirectories` o un método del proyecto cuyo nombre empieza con `write`/`adopt`/
  `shrink`/`grow`/`keep`. Umbral: 1 dentro de un `Harvest`/`findings`/getter. Falso positivo: caches perezosos y
  `BaselineStore.read`, que resuelve conflictos de git al leer (documentado; se excluiría con una anotación o por
  nombre de paquete de infraestructura).
- `forbidden-import` configurable: pares paquete → prefijo prohibido (`rules` ↛ `java.nio.file`, `rules` ↛ `io`,
  `rules` ↛ `baseline`), mirando imports **y** nombres calificados. Falso positivo: tipos de valor como `Path` en
  firmas de modelo; se resuelve con la lista por paquete.

**Medición rápida** (en `2ad92e8`): 7 getters de colaboradores en `Engine`, 16 usos desde `maven`; 1 regla con
efectos en disco (2 escrituras: adopción y achique); 1 regla leyendo el baseline; `new Layout(` en 3 clases de
`main` (`Engine`, mojo base, `HookMain`) y `RuleCatalog` recibiendo un `Layout`. Después: 0 / 0 / 0; `Layout` sólo en los dos
puntos de entrada.

**Desvíos y notas**:
- Los mojos no reciben por constructor (Maven los instancia): piden al `Workspace`, que es el que tiene accesores
  (`engine`, `rules`, `store`, `signing`, `autopsies`, `witness`, `seal`, `proposal`) y operaciones (`frozen()`,
  `modelsByRule()`). Es el localizador movido a la raíz de composición, donde corresponde; `Engine` ya no presta nada.
- `Engine` tiene un constructor de 12 parámetros (package-private, sólo lo llama `Workspace`). F9 lo parte en pasos y
  cada paso se lleva los suyos.
- La escritura del sello no pasó a un paso con nombre (F9 `SurfaceProposalStep`) sino a `SealUpkeep.keep()` llamado
  por el motor. `SealUpkeep` guarda lo contado hasta que se cumple (estado mutable entre la cosecha y el fin de los
  ledgers). Lo que habilita mover la escritura sin cambiar hallazgos: antes de sellar, `Seal.unsigned` no devuelve
  nada, y después de adoptar todo lo ofrecido está firmado; achicar sólo quita lo que **no** se ofrece. Fijado con
  `SealedSurfaceTest.theRunsOfASealedProjectWriteTheSameFilesTheyAlwaysDid` (verde contra el código viejo).
- En los goldens y en `Survey`, `SealedSurface` ya no escribe el sello copiado (nadie llama `keep()`): los goldens
  quedaron byte a byte iguales, que es la prueba de que ningún hallazgo dependía de esa escritura.
- `BaselineStore.keysOf` lee con el lector del store (`eachRow`): un `plural-name.txt` con marcas de conflicto de
  git ahora falla al leerlo desde la regla (antes la regla lo toleraba; el ledger de la misma corrida fallaba igual).
- `Signing.approve` reemplaza el `Approval.of(...).write(...)` de `ApproveMojo` con las mismas llamadas; el resto
  de `ApproveMojo` sólo cambió de cableado (F12 lo rehace).
- No se tocó el centinela `""` de `Survey`/`Surveyed`/`Location` (queda para F9) ni se movieron los métodos de
  `Scope` a una interfaz package-private.
- No se hizo la prueba de campo en zx-lift/cerco-demo-2: la hace el usuario.
- `Digests` sigue en `PLURAL_FROZEN` (la nota de F14 lo dejaba para F8/F9): no cayó en el alcance; queda para F9.
- Tests: +8 (`WorkspaceTest` 3, `SealUpkeepTest` 3, `BaselineStoreTest.aRuleAsksTheKeysItFrozeWithoutReadingTheFile`,
  `SealedSurfaceTest.theRunsOfASealedProjectWriteTheSameFilesTheyAlwaysDid`); surefire 359 en verde. Goldens sin
  cambios; `SelfCheckTest` verde; `PLURAL_FROZEN` igual.
- Métrica estricta: 1.357 en `84ca8dc` → 1.378 (+21): `unpromised-member` 1.266 → 1.285 (los accesores públicos de
  `Workspace`, `Signing`, `SealUpkeep` y sus tests, que ninguna interfaz promete), `method-length` 50 → 52 (el
  constructor de 12 parámetros de `Engine` y el test de efectos de `SealedSurfaceTest`). Sube por la raíz de
  composición; F9 debería devolverlo al partir `Engine`.

## F14 — Vocabulario AST de las reglas

**Olor quitado**: las reglas hablaban de nodos de JavaParser y de regex sueltas. Los helpers eran clases sin estado
que cada regla instanciaba para tener dónde colgar un método, y la misma noción (setter, `name/arity`, `@Override`,
"`field` o `this.field`") estaba escrita de nuevo en cada regla, cada vez un poco distinta:

```java
// GatheringRule, MethodLength, TypeTests: tres instancias de lo mismo
protected final Enclosing enclosing = new Enclosing();     private final SourceLine sourceLine = new SourceLine();
private final ObjectProtocol everyObject = new ObjectProtocol();   // en 6 clases; Clues en 4, IntType en 2, Compared en 3
// el setter, escrito cuatro maneras en siete reglas
call.getNameAsString().matches("set[A-Z].*")   Pattern.compile("set[A-Z]\\w*")   name.startsWith("set")
String key = method.getNameAsString() + "/" + method.getParameters().size();   // ×7, entre declaraciones y llamadas
```

Ahora las reglas dicen `new Spot(node).member()`/`.line()`/`.type()`/`.parent(K)`/`.insideEquals()` (absorbe
`Enclosing` y `SourceLine`), `new Method(decl).member()`/`.overload()`/`.overrides()`/`.sets(Accessor)`/`.line()`/
`.lastLine()`/`.intParameters()`/`.answersInt()` (absorbe `IntType` y los cuatro `"Override"`), `new Call(expr)`
`.receiver()`/`.onItself()`/`.overload()`/`.sets(Accessor)`/`.compares()`/`.asksItsClass()`/`.casts()`,
`new FieldRef(expr).anyName()`/`.nameNotShadowedBy(own)` y `new DeclaredType(type).name()`. `Overload(name, arity).key()` es el único
`name/arity`. `Accessor` (enum) tiene las variantes con nombre, sin unificar (decisión (a)): `SETTER` (`set[A-Z].*`),
`WORD_SETTER` (`set[A-Z]\w*` y `set([A-Z]\w*)`, que casan exactamente los mismos nombres), `SET_PREFIXED` (`startsWith("set")`), `GETTER` (`(is|get)[A-Z]\w*`), `LOOSE_GETTER`
(`(get|is)[A-Z].*`), `LOOSE_ACCESSOR` (`(get|is|set)[A-Z].*`), con `property(name)` y `setterFor(getter)` (lo que
`AskThenTell` armaba con `"set" + group(1)` y `BorrowedMode` con `replaceFirst("set$1")`). `ObjectProtocol` pasa a
enum (`EQUALS`, `GET_CLASS`, `CAST`): los nombres siguen escritos en un solo lugar y nadie lo instancia. `Clues` pasa a
`Inquiry(clue...).first()`: guarda las pistas, así que tiene estado (y con estado `plural-name` pedía otro nombre).
`Compared` pasa a record `Compared(condition).terms()`, con `Term.ofLabel`/`Term.ofNothing`. `Place.FOR_OUTSIDERS`
(constante en interfaz) es `Place.forOutsiders()`. Plurales: `Decisions` → `DecisionReader`, `TypeTests` →
`TypeTestReader`, `project.Imports` → `ImportTable`; `PLURAL_FROZEN` queda en `{"Digests"}` (−3). Los nested
`IgnoredResult.Call` y `FlagDrivenFromOutside.Call` pasan a `CallSite` (para no tapar a `rules.Call`;
`IgnoredResult.CallSite` y `UnpromisedMember.Owed` llevan un `Overload`). `GatheringRule.line(node)` y
`receiver(call)` desaparecen: las reglas dicen `new Spot(node).line()` y `new Call(call).receiver()`. `Compared` usa
un solo `Kinds` (constante).

**Por qué cerco no lo vio**:
- `no-static-method` mira el modificador `static`; una clase sin campos cuyos métodos solo usan sus parámetros,
  instanciada con `new` donde se la necesita, es una clase de utilidad con otra ropa. `utility-class-name` solo mira
  el sufijo (`Enclosing`, `Clues`, `IntType` no terminan en `Util`/`Helper`).
- Las regex de setter son literales distintos (`set[A-Z].*`, `set[A-Z]\w*`, `set([A-Z]\w*)`, `startsWith("set")`), así
  que ni `named-by-text` (cuenta el mismo literal en `equals`/`switch`) ni `cloned-methods` (cuerpos iguales) las juntan.
- `name + "/" + arity` es una concatenación con un literal de un carácter; ninguna regla mira formatos de clave
  armados a mano en varios lugares.
- `"Override"` aparecía como argumento de `getAnnotationByName`/`isAnnotationPresent`, no en una comparación: fuera de
  `named-by-text`.
- `Place.FOR_OUTSIDERS` es un campo de interfaz; `constant-holder` mira clases con solo constantes, no una constante
  colgada de una interfaz con comportamiento.

**Reglas candidatas**:
- `stateless-instance`: clase sin campos de instancia (o solo con campos que a su vez son de una clase así), todos
  sus métodos usan solo parámetros, y se instancia con `new` en 2+ clases (umbral 2). Falso positivo más probable: un
  visitor sin estado (`GenericVisitorAdapter`) que se pasa a `accept` en varios lugares, donde la instancia es la forma
  que pide la librería; excluir subtipos de tipos de bibliotecas.
- `repeated-pattern` (F10) con similitud: regex con el mismo prefijo literal (`set`, `(is|get)`) en `matches`/`compile`
  en 3+ clases. Falso positivo: prefijos cortos comunes en textos de mensajes; exigir que se apliquen a un nombre de
  método (`getNameAsString()`, `name()`).
- `hand-built-key`: la misma concatenación `a + "<sep>" + b` con el mismo separador literal sobre valores del mismo
  par de nombres (`name`, `arity`) en 3+ lugares. Falso positivo: mensajes que juntan dos datos con `/` o `:`.

**Medición rápida** (en `dd1d41d`): helpers sin estado instanciados en 2+ lugares: `Enclosing` 3, `SourceLine` 2,
`IntType` 2, `ObjectProtocol` 6, `Clues` 4 (y `Compared` 3, cuyos campos eran solo visitors sin estado). Ocho
lugares con regex o prefijo de setter (4 spellings), siete de getter (3 spellings), siete `name/arity`, cuatro
`"Override"` en `rules` y uno en `surface/Offered`. Después: ninguno instanciado; `getBegin().map` solo en `Spot`;
`"Override"` en `rules` solo en `Method`; todos los nombres de accessor en `Accessor`; `name/arity` solo en
`Overload`. Métrica estricta: 1.334 → 1.363 (`plural-name` 5 → 2; `unpromised-member` 1.240 → 1.272: los métodos y
componentes de `Spot`, `Call`, `Method`, `FieldRef`, `DeclaredType`, `Overload`, `Accessor`, `Inquiry`, `Compared` y los 8
tests de `AstVocabularyTest`, menos los de los helpers borrados; el resto igual), medida sobre `dd1d41d` antes de
los arreglos de la revisión. Rebasado sobre `2ad92e8` (F6) y con los arreglos (sin los atajos de `GatheringRule`,
`Owed` con `Overload`): 1.330 → 1.357 (`plural-name` 5 → 2, `unpromised-member` +30). Goldens intactos.

**Desvíos y notas**:
- `Method` envuelve `CallableDeclaration` (no solo `MethodDeclaration`): `method-length` mide también constructores y
  `UnpromisedMember` da línea de constructores. `answersInt()` usa `toMethodDeclaration()`.
- `SourceLine` y `Enclosing` se absorben en `Spot` (un nodo cualquiera: una anotación, un `catch`, un literal), que
  `Method` y `Call` usan. `nameOf(TypeDeclaration)` es `DeclaredType.name()`: el nombre de un tipo declarado no es el del tipo que lo encierra
  (`Spot.type()`), así que no podía ser el mismo método sin preguntar el tipo del nodo.
- Nombres: `DecisionReader`/`TypeTestReader` en lugar de `DecisionTable`/`TypeTestFinder` del plan: las dos clases leen,
  alrededor de cada decisión o prueba de tipo de un archivo, lo que el diagnóstico necesita; no son tablas.
  `Clues` → `Inquiry` (no estaba en el plan: al tener estado, `plural-name` lo marcaba).
- `EnumDecidedOutside.bare()` no se fusiona con `ThroughParentheses`: saca **un** par de paréntesis y
  `ThroughParentheses` todos; fusionarlas cambiaría qué se lee en `((a || b))`. Queda renombrado
  `withinOneParenthesis`, con javadoc que nombra la diferencia.
- Quedan comparaciones textuales "`field` o `this.field`" sobre `String` (no sobre la expresión):
  `DecisionReader.same` y `AbsenceAsState.arrival` (`replaceFirst("^this\\.", "")`). Pasarlas a `FieldRef` cambia de
  texto a AST y podría cambiar qué casa; quedan para la unificación del backlog.
- `Arms` se instancia en un solo lugar (`DecisionReader`) y tiene un visitor como campo: queda.
- `surface/Offered` conserva su `getBegin()…orElse(0)` (otro default), su propio literal `"Override"` y su propia
  noción de accessor (`accessor(method)`, el que escribe un record) — diferido: `rules`
  depende de `surface` y no al revés, así que no puede usar `Spot`/`Method`; un vocabulario AST compartido sería un
  paquete propio (`ast`?) que hoy no está en el plan.
- `Spot`, `Call`, `Method`, `FieldRef`, `DeclaredType` y `Accessor` son de paquete; `Overload` es público porque es
  componente del record público `IgnoredResult.CallSite`.
- `Digests` (engine) sigue en `PLURAL_FROZEN`: fuera de `rules`/`project`, corresponde a F8/F9.

## F6 — `Scope` polimórfico y `Retention`

**Olor quitado**: "corrida sobre todo el proyecto" o "sobre una parte" era un `boolean` (`Scope.full`) que
atravesaba siete firmas y se ramificaba en 13 sitios de 6 clases: 5 `if` en `Engine` (`fed` ×2, `witnessed`,
`proposed`, `adopt`), 3 en `model.Retention` (`entry`, `gone`, `departed`), `Signed.releasing`, 2 en
`Witness.fixedInCode`, `Scope.rulesOf` y `Exempting.judge`. Además `Signed.releases` fabricaba un `Finding` de relleno
(línea 0, detalle vacío) sólo para llamar `Exemption.matches`.

```java
// Engine.run y Signed, antes: el mismo flag reenviado a cuatro tipos
Signed signed = new Signed(exemptionsFile, approvalFile, configDigest(), settings.isDefault(), scope.full());
Retention retention = new Retention(inScope, scope.full(), signed::releases, root);
List<Owed> owed = owed(witness.fixedInCode(solved, pass.digests(), scope.full()), signed, problems);
Applied applied = exempt(signed, tally.fresh(), scope.full());
// Signed.releases
return releasing && exemptions.stream().anyMatch(exemption -> exemption.matches(Key.of(file).finding(ruleId, 0, "")));
```

Ahora `engine.Scope` es una interfaz sellada con `FullScope` y `PartialScope` (records). Cada `if (full)` es un
método del alcance: `rulesOf`, `adopted(active, arrived, notes)` (adoptar con nota o saltar con nota),
`retention(released, root)`, `recalled`/`learnt` (antes y después de alimentar el `Pass`: `remember` vs
`sawEveryFile` + `leaveFor`), `fixedInCode(witness, …)` (→ `Witness.fixedInWhole`/`fixedInPart`), `witness(…)`
(`recordAll`/`recordSome`), `propose(proposal, unsigned)` (sólo el completo reescribe la propuesta) y `unused()`.
`model.Retention` pasa a interfaz (sin IO en `model`): `baseline.FullRetention` (alcance menos lo que libera una
excepción firmada; `gone` = fuera del alcance) y `baseline.PartialRetention` (todo se queda; `departed` = no está en
el disco, el único `Files.exists`). `exemptions.Unused` (`STALE`/`UNSEEN`) dice qué es una excepción que no cubrió
nada: `Exempting.apply(fresh, Unused)`. `Exemption.covers(rule, file)` y `matches(Finding)` lo usa; `Signed` pierde el
booleano (libera si es válida: sólo `FullRetention` pregunta). `CheckMojo` elige el tipo una vez.

**Por qué cerco no lo vio**:
- `flag-argument` sólo mira métodos **no privados** que ramifican sobre **su propio** parámetro, y sólo cuando la
  condición de un `if`/ternario es el flag solo. `Exempting.apply(fresh, fullScope)` es público pero reenvía a
  `judge`, privado, que pregunta `fullScope && count == 0` (compuesto); `Witness.fixedInCode(…, full)` lo usa en
  `boolean projectSame = full && …` (ni `if` ni ternario); `Signed(…, fullScope)` lo guarda en un campo
  (`releasing = found.isEmpty() && fullScope`) que pregunta otro método; `Scope` lo tiene como componente de record.
- `state-asked-across-methods` cuenta un campo probado en 3+ métodos, pero sólo en condiciones de `if`, `while` y
  ternario. `Retention.full` se probaba en `entry` (`return !full || …`), `gone` (`return full && …`) y `departed`
  (`full ? …`): en cortocircuitos de un `return`, sólo uno de los tres cuenta. Verificado: la regla da 0 en `35a56ea`.
- Nada mira valores fabricados para pasar un argumento: `Key.of(file).finding(ruleId, 0, "")` arma un `Finding`
  completo con relleno (`0`, `""`) para que `matches` lea dos de sus campos.

**Reglas candidatas**:
- `flag-travels`: un parámetro o componente `boolean` que se reenvía (como argumento o a un campo) a 2+ tipos del
  proyecto distintos del que lo recibe. Umbral: 2 tipos. Medición: `Scope.full` llegaba a `Signed`, `Retention`,
  `Witness` y `Exempting` (4). Falso positivo más probable: opciones de configuración que se pasan tal cual a
  constructores de librerías (`new Parser(lenient)`); contar sólo tipos del proyecto, y sólo si alguno ramifica.
- Ampliar `state-asked-across-methods` (y `flag-argument`) a todo uso del campo/parámetro como operando de `&&`,
  `||`, `!` o condición, no sólo a la condición de `if`/`while`/ternario. Falso positivo: un campo de verdad de estado
  que se combina en una expresión (`return open && !empty`): el umbral de 3 métodos lo sigue filtrando.
- `fabricated-argument`: un objeto del proyecto construido en la misma expresión que lo pasa a un método, con 2+
  argumentos literales de relleno (`0`, `""`, `-1`, `null`, `List.of()`). Umbral: 2 rellenos. Falso positivo:
  constructores de prueba en tests (excluir `src/test`) y valores por defecto legítimos (`new Context(today, v, 0)`
  aquí mismo: un solo relleno no alcanza).

**Medición rápida** (en `35a56ea`): 13 ramas sobre el flag en 6 clases, 7 firmas que lo reenvían (`Signed`,
`Signed.applied`, `Exempting.apply`, `Exempting.judge`, `Witness.fixedInCode`, `Retention`, `Engine.adopt`/
`proposed`/`exempt`), 1 `Finding` fabricado. Después: 0; `grep -rnw 'full\|fullScope' src/main` sólo encuentra
texto y nombres ajenos (`TypeName`, `MavenOutput`, javadoc).

**Desvíos y notas**:
- `Scope` es `sealed` y sus métodos de comportamiento reciben tipos privados del paquete (`Pass`, `Digests`,
  `Witness.recordAll`…): sólo los puede llamar `engine`; fuera sólo se construye y se piden `label`/`files`/`tests`.
- El plan pedía un `int feed(Pass, Feed, Recall, notes)`; quedaron dos ganchos, `recalled` (antes) y `learnt`
  (después), y `Engine.fed` sigue alimentando: así el `feed.each` de archivos y tests no se duplica en los dos tipos.
  Las implementaciones vacías llevan un comentario.
- `Witness` reparte `fixedInCode` en `fixedInWhole`/`fixedInPart` sobre un privado `fixed(…, projectSame,
  filesLeft)`: dos booleanos privados que son **hechos** de los digests (el parcial pasa `false, false`, porque no
  puede afirmar ninguno de los dos). Es el resquicio que la autopsia describe; el candidato ampliado de
  `state-asked-across-methods` no lo tocaría (es un parámetro), `flag-travels` tampoco (no sale del tipo).
- `FullRetention` ignora `root` y `PartialRetention` ignora `released`: `Scope.retention(released, root)` recibe los
  dos para que el que elige no tenga que preguntar.
- `Signed.releases` ya no mira el alcance: libera si la firma es válida; `PartialRetention.entry` nunca lo llama,
  como antes el `releasing` en falso.
- `RetentionTest` pasa de `model` a `baseline`.
- Rebasada sobre F11 (`dd1d41d`): sólo chocó esta bitácora.
- Tests (`@Test`): 339 en `dd1d41d` → 343 (+4: `ScopeTest` 3,
  `ExemptingTest.anExemptionCoversARuleInTheFilesItsTargetMatches`; `ExemptingTest` usa `Unused`,
  `RetentionTest`/`LedgerTest` usan las dos `Retention`); surefire 347 en verde. Goldens sin cambios.
- Métrica estricta: 1.334 en `dd1d41d` → 1.330 (antes de rebasar: 1.279 en `35a56ea` → 1.275). `file-length` 11 → 10
  (`Engine` 232 → 197 líneas, bajo el techo estricto de 200), `unpromised-member` 1.240 → 1.237 (los métodos de
  `FullScope`/`PartialScope` y de las `Retention` los promete su interfaz; se van `Scope.full` y compañía).

## F11 — Superficie con tipos

**Olor quitado**: un miembro de la superficie era un constructor de 9 parámetros con 3 booleanos, la raíz del
proyecto era `""` comparado en cuatro clases, y la firma un `String` que tres clases volvían a partir con
`indexOf('#')`/`substring`:

```java
// surface/Member, antes
public record Member(String signature, String name, boolean isType, boolean promised, boolean entrance,
    Openness openness, Set<Hint> hints, String file, int line) { ... reach.takes(openness, promised, entrance) }
// SealedSurface, ProposalForm, SealFile, Seal: el mismo centinela, cada uno con su texto
(module.isEmpty() ? "the project" : module)      module.isEmpty() ? ROOT_MODULE : module.replace('/', '.')
// Seal: un flag mutable que vivía entre llamadas (adopt lo prendía, unsigned lo apagaba)
private boolean adopting;
```

Ahora: `Signature` (record, `Comparable`) es el único que lee las partes de la firma: `ofType`, `ofMember` (con los
parámetros de tipo adelante), `isType`, `type`, `kind`, `member`, `name`, `namedIn` (lo que era `Named`), `says`.
`ModulePath` (record, `Comparable`; no `Module`, que taparía a `java.lang.Module`) con `ModulePath.ROOT`, `ofFile`,
`fromShown`, `shown()` ("the project") y `fileName()` (`_root`): el centinela vive en un solo lugar del paquete. `Member` = `(Signature, Exposure, Set<Hint>, Where)`, sin booleanos;
`Exposure` = `(Openness, MemberKind)` con `MemberKind` {`PROMISE`, `ENTRANCE`, `OFFER`}; `Reach` es una tabla
`MemberKind → apertura mínima` (sin `onlyPromises`/`entrances` ni las dos sobrecargas de `takes`). `TypeKind` (enum
con su predicado sobre la declaración, su palabra, la apertura implícita de lo que declara y cómo alcanzan sus
métodos y entradas) reemplaza a `Offered.kindOf` y a los dos flags `onlyPromises`/`promises` que `walk`, `offer` y
`callable` pasaban; `Offered` recorre con un `Host` (tipo, apertura, `TypeKind`). Cada `Hint` lleva su patrón
(`saidBy`; `FLAG` no se dice respondiendo) y `Hint.of` reemplaza la cadena de `if`. El sello se parte: `SealStore`
(el archivo de un módulo, YAML o el `.txt` anterior a 0.23, migración incluida), `SealFile` (el YAML), `SealLine`
sellada (`Heading`, `Kind`, `Entry`, `Whole` para el `.txt`, `Other`) con `parse`/`parseLegacy`, `YamlScalar`
(comillas), `DroppedLog` (`dropped.txt`) y `Adoption`: `Seal.adoption()` la da solo si el proyecto nunca se selló, y
dura lo que dura la corrida que la pidió. `Surfaces` → `SurfaceMap` (sale de `PLURAL_FROZEN`).

**Por qué cerco no lo vio**:
- `flag-argument` mira llamadas con un literal booleano a un método; un record o un constructor que *recibe* tres
  booleanos no es una llamada con literal, y los que lo construían pasaban variables (`promises`, `onlyPromises`).
- `absence-as-state` solo mira `null`/`Optional` como estado; `""` como "la raíz" es un valor común comparado con
  `isEmpty()`, que ninguna regla lee como caso especial. `named-by-text` solo cuenta `equals`/`switch` con literales,
  y `"the project"` aparecía en `append` y en un ternario, no en una comparación (salvo en `ProposalForm.growing`,
  que es uno solo y no llega al umbral de 2 miembros).
- `state-asked-across-methods` no ve `adopting` porque no se *pregunta* en otro método: se escribe en `unsigned` y se
  lee en `adopt`; es estado temporal entre llamadas, no un campo consultado.
- Las firmas re-parseadas: `indexOf('#')` y `substring` sobre el mismo `String` en tres clases no comparten literal
  ni forma, así que ni `no-cloned-methods` ni `named-by-text` los juntan.

**Reglas candidatas**:
- `boolean-crowd`: constructor, record o método con 2+ parámetros `boolean` (umbral 2). Falso positivo más probable:
  records de configuración que espejan opciones booleanas independientes (`Settings`, `Signed(…, configIsDefault,
  fullScope)`), donde un tipo por flag sería ceremonia; mitigar excluyendo los que solo se construyen en una fábrica.
- `sentinel-value`: el mismo literal (`""`, `-1`, `0`) comparado como caso especial (`isEmpty()`, `== -1`,
  `equals("")`) sobre parámetros o campos del mismo nombre en N+ miembros (umbral 3 miembros o 2 tipos). Falso
  positivo: `isEmpty()` legítimo sobre texto libre (una línea en blanco); exigir que el valor sea una clave o un
  nombre (que viaje como parámetro con el mismo nombre en los N lugares).
- `flag-between-calls`: un campo `boolean` no final que un método público pone en `true` y otro pone en `false`
  (umbral: 1). Falso positivo: un `closed` de un recurso, que es estado real del objeto; distinguirlo pide ver que el
  flag solo vive dentro de una secuencia de llamadas de un mismo cliente.

**Medición rápida** (en `8876ae8`): 1 record con 3 booleanos (`Member`) y 6 firmas con 2+ booleanos en `src/main`
(`Offered.offer`, `Reach(...)`, `Reach.takes`, `engine.Signed`, `project.Kind`, `rules.Decision.Effect`); 4 lugares
con el centinela de la raíz (`"the project"` o `_root` decidido por `isEmpty()`); `Named`, `SealFile` y
`Proposal`/`ProposalForm` partiendo firmas. Después: 0 booleanos en `surface`, el centinela solo en `ModulePath`, firmas
partidas solo en `Signature`. Métrica estricta: 1.239 → 1.290 sobre `8876ae8`; rebasado sobre `cfa20d8` (F7),
1.260 → 1.314 (`plural-name` −1, `unpromised-member` +55; sobre `8876ae8` eran +52: 18 son
métodos de test nuevos y el resto métodos y componentes de `Signature`, `ModulePath`, `Member`, `Exposure`,
`Adoption`, `Seal`; el resto igual. `DiskFormatsGoldenTest` quedó en 200 líneas para no sumar un `file-length`).

**Desvíos y notas**:
- `Member` quedó con 4 componentes: `Signature`, `Exposure` (apertura + `MemberKind`), `Set<Hint>` y `Where`. El
  `name` sale de la firma (`Signature.name()`: el nombre simple del tipo para tipos y constructores, el del miembro si
  no). Las pistas no se derivan de la firma: partir la lista de parámetros escrita (`Map<String, Integer>`) es
  ambiguo y los varargs se escriben con `...`; se calculan al leer el AST, como antes.
- El plan nombraba `LegacySeal`; la migración del `.txt` cabe en `SealStore` (leer el `.txt` si no hay YAML, borrarlo
  al escribir, reescribir en `shrink` aunque nada salga) y la línea vieja es un `SealLine.Whole`. No hizo falta otro
  tipo.
- Arreglo chico, deliberado, **visible**: `Named` sacaba los parámetros de tipo con `^<[^ ]*> `, que no cubre
  `<K, V>` ni `<T extends X>`. Con esos, el tipo de un constructor genérico salía vacío y el patrón quedaba
  `new\s+\b|\b::new`: cualquier `new X(` del test lo daba por nombrado, así que el chequeo pasaba de más.
  `Signature.namedIn` usa el mismo recorte balanceado que el YAML y exige `new Box`/`Box::new`; `SignatureTest` lo fija
  por los dos lados (`new Box<>(k, v)` sí, `new Other()` no). Ningún golden cambia, pero una propuesta que lista un
  constructor genérico así y cuyo test no lo construye recibe ahora un `Contract: no test it lists names ...` que
  antes no recibía.
  *Para el changelog de 0.35.0 (F15)*: "El contrato de una propuesta de superficie ya no da por nombrado un
  constructor genérico con varios parámetros de tipo o con cotas (`<K, V>`, `<T extends X>`) por cualquier `new` del
  test: tiene que construir ese tipo."
- La adopción ya no deja estado entre corridas: antes, un proyecto sin nada que ofrecer adoptaba `_root` y el flag
  `adopting` quedaba prendido (nadie llamaba a `unsigned`) hasta la próxima pregunta de cualquier regla sobre el mismo
  `Seal`. Ahora `SealedSurface` adopta todo y después encoge; el orden intercalado anterior (adoptar y encoger por
  módulo) daba lo mismo porque un módulo recién adoptado no tiene nada que encoger.
- `Survey` (engine) toca 4 líneas: `SurfaceMap` y `new ModulePath(...)`. `ApproveMojo`, `Engine` y `Rules` no cambian.
- Queda el centinela `""` de la raíz fuera de `surface`: `engine.Survey` arma los módulos como `Map<String, ...>` (y
  `moduleOf.getOrDefault(file, "")`) y `Survey.Surveyed.module()` es un `String`; `project.Location.module()` devuelve
  `""` para la raíz y `ModulePath.ofFile` lo envuelve. Pasarlos a `ModulePath` toca `engine`/`report`: queda para F8/F9.
- Queda manejo de texto que no es sobre firmas sino sobre líneas de otros formatos: `DroppedLog.had` busca
  `": " + firma` al final de una línea `módulo: firma` del log, y `ProposalForm.signatures` saca la firma de una línea
  markdown `` - `firma` `` (y `growing` el módulo de `- módulo`). El parseo de la firma misma es solo de `Signature`.
- Visibilidad: lo que solo usa `surface` quedó de paquete (`Signature.ofType/ofMember/isType/type/kind/member/name/
  namedIn/says`, `Exposure.within`, `Member.isType/name/says`, `ModulePath.fromShown/fileName`, `Seal.covers`).

## F5 — `Ledger` polimórfico

**Olor quitado**: cómo se lleva la baseline de una regla no tenía tipo, así que vivía repartido en pares de métodos
paralelos de `Engine` (`reconcile(Rule, FoundHarvest…)`/`reconcile(MeasuredHarvest…)`, `freeze(FoundHarvest)`/
`freeze(MeasuredHarvest)`), en pares de `BaselineStore` (`read`/`write` y `readCeilings`/`writeCeilings`, más
`counted`/`ceilinged` de `FrozenCount`), en el `Engine.Keeper` puente de F4 con su `Kept` de usar y tirar, y en un
código de tipo por id para la única regla sin baseline.

```java
// Engine.run, antes: la superficie sellada separada por su id, teniendo ya Rule.baselined()
List<Finding> unbaselined = unbaselined(active, pass);              // !rule.baselined()
for (Rule rule : active.stream().filter(Rule::baselined).toList()) {
  Kept kept = new Kept(inScope, scope.full(), file -> signed.releases(rule.id(), file), root);
  tally.add(pass.harvest(rule).settleWith(new Keeper(rule, kept, solved)));
}
List<Finding> awaiting = proposed(unbaselined.stream()
    .filter(finding -> finding.rule().equals(SealedSurface.ID)).toList(), …);
```

Ahora cada regla dice su `model.Bookkeeping` (`Counted(Narrowing)`, `Ceilinged(int)`, `SignedOnly`), que elige su
`model.Ledger` del `model.LedgerShelf` que es `BaselineStore` (doble despacho de un método: `ledgerIn(shelf, rule)`).
El `Ledger` congela, reconcilia, cuenta y dice si la congelación lo cubre: `baseline.CountedLedger` (su archivo
`<regla>.txt`, `Reconciler`, `Narrowing`), `baseline.CeilingLedger` (`<regla>.ceilings`, `CeilingReconciler`, los
cuatro pasos de `Engine.reconcile(MeasuredHarvest…)` con el `plusSolved(gone)` y el `carried` de 0.34.2) y
`baseline.SignatureLedger` (Null Object: no congela, siempre adoptado, y su `Settled` trae los hallazgos en
`unsigned`). `Engine.run` recorre **todas** las reglas activas igual; el `Tally` junta `fresh` y `unsigned`, y
`SealedSurface.ID` ya no aparece en `engine`. `Kept` es `model.Retention`, una por corrida (la regla la pone el
`Ledger` al preguntar `entry(rule, key)`). `Pass` hace cada `Harvest` una sola vez (`Made`), y entrega lo que la
regla encontró a quien lo pida (`settle`, `freeze`, `tell`) en vez de devolver el `Harvest` para que lo recorran.
Se borran `Rule.baselined()`, `Rule.narrows()`, `Rule.frozenIn()`, `model.Bookkeeper`, `model.FrozenCount`,
`FoundHarvest.rule` y `Engine.Keeper`/`Kept`/`reconcile`×2/`freeze(Harvest)`×2/`adopting`.

**Por qué cerco no lo vio**:
- `cloned-methods` compara cuerpos iguales; los dos `reconcile` de `Engine` eran **paralelos**: la misma secuencia
  (adoptar si hace falta → leer → filtrar por `Kept` → reconciliar → escribir si cambió → anotar lo resuelto) con
  tipos distintos (`Multiset` y `Map<String,Integer>`) y una línea de más en el de techos.
- `type-code-dispatch` mira `switch` o cadenas de `if` sobre un campo; `finding.rule().equals(SealedSurface.ID)` es un
  `equals` contra la constante `ID` de **otra** clase del proyecto, dentro de un `filter`: código de tipo sin
  ninguna de las dos formas.
- `flag-argument` mira parámetros `boolean`; `Rule.baselined()` es un booleano **devuelto** por un método
  sobreescribible, que los llamadores usaban para filtrar en dos sentidos (`filter(Rule::baselined)` y
  `filter(rule -> !rule.baselined())`): el despacho lo hacía cada llamador.
- `package-cycles` sólo ve dependencias que cierran un ciclo. Que `baseline` dependiera de `rules` hasta F4 (y que
  `Engine` tuviera que conocer a la vez `SealedSurface`, `Multiset`, `Reconciler`, `CeilingReconciler` y
  `Reconciliation`) no cerraba ninguno.

**Reglas candidatas**:
- `parallel-overloads`: dos sobrecargas (o dos métodos privados de nombre igual salvo sufijo) en una clase cuyos
  cuerpos hacen la misma secuencia de llamadas a los mismos receptores salvo los tipos de los argumentos. Umbral: 4+
  llamadas en el mismo orden. Falso positivo más probable: sobrecargas de conveniencia que delegan una en la otra
  (`write(String)` → `write(Path)`): excluir cuando una llama a la otra.
- `id-compared`: `equals` entre un valor de texto y una constante `ID` (o `static final String` de nombre `*ID`) de
  otra clase del proyecto. Umbral: 1. Falso positivo: un registro que busca por id (`Rules.byId`), donde el id viene
  de afuera; excluir cuando el valor comparado es un parámetro del método.
- `boolean-kind`: un método sin parámetros que devuelve `boolean`, sobreescrito en 1+ subtipos, cuyo resultado los
  llamadores usan para elegir camino (`filter`, `if`) en 2+ sitios. Falso positivo: preguntas de verdad sobre el
  estado (`isEmpty()`), que no se sobreescriben por tipo; pedir que la sobreescritura devuelva una constante.
- `layer-order`: un orden de paquetes declarado en la configuración; una dependencia contra el orden es hallazgo aunque
  no cierre ciclo.

**Medición rápida** (en `3905c82`): 2 pares paralelos en `Engine` (`reconcile`, `freeze`) más el par de 4 métodos del
`Keeper`; 2 pares read/write en `BaselineStore`; 1 `equals` contra `SealedSurface.ID` en `engine`; 5 usos de
`baselined()` en `Engine` (más 1 en tests). Después: 0 en todo.

**Desvíos y notas**:

Desvíos aceptados en la revisión (quedan así; los que dicen "F6" se revisan ahí):
- `Retention` está en `model`, no en `baseline`: el `Ledger` (en `model`, porque las reglas lo eligen y `rules` no
  puede depender de `baseline`) la recibe. Es una clase y no un record, para no ofrecer sus campos. Hace IO
  (`Files.exists` en `departed`, para una corrida sobre pocos archivos): `model` con disco, **a revisar en F6**
  (cuando el alcance se vuelva polimórfico, ese `departed` es del alcance parcial). Recibe la regla en
  `entry(rule, key)` (y un `BiPredicate<regla, archivo>` de liberación, `Signed::releases`): así hay una sola por
  corrida y la identidad de la regla la pone el `Ledger`. Las claves siguen siendo texto, no `Key`, como en `Kept`.
- Sin `CeilingTable`: los techos siguen siendo `Map<String, Integer>` dentro de `CeilingLedger`/`CeilingReconciler`.
  `Reconciler`, `Reconciliation` y `CeilingReconciler` no se absorbieron: quedan como el algoritmo de cruce de cada
  `Ledger`, ahora **privados al paquete** (sus tests siguen en `baseline` con todos los casos). Los `Ledger`
  absorben lo que estaba en `Engine` y el formato de su archivo (`BaselineStore` sólo tiene `eachRow`/`writeRows`
  genéricos, privados al paquete, y la lectura con conflictos de git). Los constructores de `CountedLedger` y
  `CeilingLedger` son privados al paquete: se piden al `BaselineStore`.
- Lo resuelto va por un callback: el `Ledger` se lo dice a un `BiConsumer<regla, claves>` en vez de viajar en
  `Settled`, porque `Solved` es de `autopsy` y moverla a `model` tocaba `autopsy` (F10 en paralelo). Sólo se llama
  cuando la baseline existe y cambió, como antes.
- `Harvest.measures()` es vacío en `FoundHarvest`: el `CeilingLedger` lee las medidas sin preguntar la clase del
  `Harvest`, y el `Bookkeeper` de doble despacho se va entero. El techo por defecto queda **guardado dos veces**: en
  `Ceilinged(ceiling)` (lo usa el `CeilingLedger`) y en `MeasuredHarvest` (para sus propios `findings()` sin
  baseline, que usan `Survey` y los tests); los dos salen de `BudgetRule.ceiling()`. `FoundHarvest` pierde `rule`.
- Deuda que sigue: `Survey` sigue calculando los digests del `Pass`, que no usa (el digest de cada archivo se calcula
  al parsear y guardarlo es un `put`, así que no se tocó).

Otras notas:
- "¿La baseline guarda algo de esta regla?" es `Ledger.keeps()` (falso sólo en `SignatureLedger`): lo usan
  `RuleCatalog.baselined(LedgerShelf)` (lo que corre una congelación) y `RuleCardGoldenTest` (`baselined:`, mismo
  texto). `Engine.adopt` decide con `Ledger.adopted(frozenRules)`; la superficie sellada nunca entra al `Pass` de
  `freeze` (su `Harvest` escribe el sello).
- Al rebasar sobre F7/F10: `RuleCatalog.explained(FrozenCount)` pasa a `explained(LedgerShelf)` (cuenta con
  `ledgerIn(shelf).frozenCount()`), `RuleCatalog.baselined()` pasa a `baselined(LedgerShelf)`, y
  `autopsy.Evidence.marked` pregunta `counted(id, Narrowing.NEVER).holdsAnyIn(files)`: lee el `.txt` como antes
  (también para una regla de techos, que así sigue sin "marcar" el código; arreglarlo cambia el resultado de un
  formulario).
- El orden en que se pide cada `Harvest` cambió: antes la superficie sellada se pedía antes que las demás; ahora en
  el orden del catálogo (al final, antes de `unpromised-member`, que lee el sello). Ninguna otra regla lee el sello;
  `RuleCatalog.surface` lo dice en un comentario. Los goldens no cambiaron.
- `cerco:explain` cuenta 0 congelados para `sealed-surface` siempre (antes leía `sealed-surface.txt`, que nunca
  existe).
- Prueba de campo en zx-lift/cerco-demo-2: no se hizo (queda para el usuario).
- Tests: 314 en `cfa20d8` (main con F7 y F10) → 323 (+9: `LedgerTest` 5, `BookkeepingTest` 2, `RetentionTest` 2,
  `PassTest.eachRuleIsHarvestedOnce` 1; `HarvestTest` pierde el de `Bookkeeper`).
- Métrica estricta: 1.260 en `cfa20d8` → 1.279. `walked-from-outside` 19 → 18 (se van `Engine`/`Survey` sobre
  `findings()`, `Evidence.marked`, los de `PassTest`; entran `CountedLedger.freeze`, `Pass.tell` y los recorridos de
  `Multiset.keys()` en `Reconciler`/`Reconciliation`, que existían pero ahora se cuentan); `method-length` 50 → 49
  (`Engine.reconcile`); `unpromised-member` 1.164 → 1.185 (+21: miembros públicos de los `Ledger`, `Retention`,
  `Settled.unsigned`, `Pass`, y los métodos de los tests nuevos).

## F7 — Metadata de reglas como dato (`RuleCard`) y catálogos

**Olor quitado**: lo que una regla dice de sí misma estaba escrito como comportamiento: 292 métodos en 62 clases de
`rules/` (`id`, `principle`, `description`, `remedy`, `diagnosis`, `alsoAnswers`, `disguises`) cuyo cuerpo era un
`return` de un literal o de un `new Diagnosis(...)` con hipótesis que vivían en campos de instancia.

```java
// ClonedMethods, antes: cinco sobrescrituras para decir cinco datos
@Override public String id() { return "no-cloned-methods"; }
@Override public String principle() { return "abstraction: a thing done twice has a name, ..."; }
@Override public String description() { return "a method with the same name and the same body in " + TYPES + ...; }
@Override public String remedy() { return "make it a default method of the interface they share, ..."; }
@Override public Diagnosis diagnosis() { return new Diagnosis("a static helper ...", renamed, varied, siblings, strangers); }
```

Ahora: `RuleCard` (record: `id`, `principle`, `description`, `remedy`, `Diagnosis`, `alsoAnswers`) con su
presentación (`explained(frozen)` para `cerco:explain`, `told()` para el encabezado de `ConsoleReport`, `answers()`
para lo que una autopsia pide, `settle(finding)`, `diagnosed(...)` para las familias). `Rule` pide `RuleCard card()`;
`id()` queda como `default` que lee la tarjeta. Cada regla escribe su tarjeta una vez en `private static final
RuleCard CARD` (sus hipótesis pasaron a `static final`, en mayúsculas) y la entrega al constructor de la base;
las cinco cuya descripción depende de un parámetro (`FileLength`, `MethodLength`, `NonPrivateStaticMethod`,
`UtilityClassName`, `SealedSurface`) la arman en un `private static RuleCard said(param)`. `DecisionRule` y
`TypeTestRule` agregan a la tarjeta de cada miembro lo que la familia sospecha. `Rules` se partió en `RuleCatalog`
(activas, en orden; `all`, `perFile`, `projectWide`, `baselined`, `cards`, `explained`, `ids`, `known`, `toSurvey`) y
`CandidateCatalog`; `Rules.each(Consumer)` se fue. `ClonedMethods`→`ClonedMethod`,
`StaticFilledByInstances`→`StaticFilledByInstance` (ids sin cambio); `PLURAL_FROZEN` pierde `ClonedMethods`, `Rules`
y `StaticFilledByInstances` (−3).

**Por qué cerco no lo vio**:
- Ninguna regla mira sobrescrituras cuyo cuerpo es sólo devolver una constante. `overridden-to-nothing` (candidata)
  mira cuerpos vacíos; `no-cloned-methods` pide el mismo cuerpo, y cada `id()` devolvía otro literal.
- `data-without-behaviour` mira records y clases con campos a los que otros les preguntan; acá no había campos: el
  dato estaba en el código de métodos, que es justo la forma que esa regla no considera dato.
- Al revés, `no-cloned-methods` sí ve la salida ingenua: un campo `card` y `card() { return card; }` en cada regla son
  60 copias del mismo método. Por eso la tarjeta la guarda una sola base (`CardedRule`) y cada regla se la pasa al
  constructor; los constructores no cuentan como métodos clonados.
- Sacar `each(Consumer)` hizo aparecer `walked-from-outside` (`all()` recorrido en `Engine.freeze`, `ConsoleReport`
  y `ExplainText`): `each` era el disfraz de ese recorrido. Se resolvió con el catálogo contestando (`baselined()`,
  `cards()`, `explained(FrozenCount)`), no con otro disfraz.

**Regla candidata**: `constant-overrides`: un tipo cuyas N+ (3) sobrescrituras de una misma interfaz devuelven cada
una un literal, una constante o un objeto construido sólo con literales, repetido en M+ (3) implementaciones de esa
interfaz: la interfaz pide datos, no comportamiento; el remedio es un valor que la implementación entrega una vez.
Falso positivo más probable: un enum o una jerarquía sellada pequeña con `name()`/`symbol()`/`precedence()` por
caso (operadores de un parser), donde cada sobrescritura es el dato del caso y la alternativa sería un campo del enum
—en el fondo el mismo olor, pero barato—; excluir tipos con menos de M implementaciones.

**Medición rápida**: antes (`3905c82`), 292 sobrescrituras de metadata en 62 clases de `rules/`; después 0 (ninguna
regla sobrescribe `principle()/description()/remedy()/diagnosis()`: no existen en `Rule`). `rules/`: +953 −1.707,
neto −754 líneas (−854 sin contar los tres tipos nuevos, `RuleCard`, `CardedRule`, `CandidateCatalog`).
Métrica estricta 1.211 → 1.232: `plural-name` −3, `file-length` −1 (`UnpromisedMember` bajó de 200),
`walked-from-outside` −2 (las hipótesis las recorre ahora sólo `Diagnosis.suspects`), `unpromised-member` +27
(constructores públicos explícitos de las reglas, los miembros públicos de `RuleCard`/catálogos y los métodos de los
tests nuevos).

**Desvíos y notas**:
- El plan pedía "líneas de `rules/` bajan ≥ 800": bajan 754 netas (854 de metadata). Lo que falta son los
  constructores explícitos `public X() { super(CARD); }` (~4 líneas en 49 reglas) que exige pasar la tarjeta a la base.
  Escribir la tarjeta dentro del constructor (`super(new RuleCard(...))`) ahorraría ~100 líneas pero deja de ser el
  `static final CARD` que el plan prefiere.
- El renombre `Rules`→`RuleCatalog` se hizo ahora (no en F8): toca `Engine`, `Witness`, `Scope`, `SurveyMojo` sólo en
  el nombre del tipo, y `Engine.freeze` en una línea (`rules.baselined()`).
- `toSurvey` quedó en `RuleCatalog` (necesita las activas y las candidatas); `CandidateCatalog` contesta `all()`,
  `named(...)` y `answers()`.
- Nueva base `CardedRule` (no estaba en el plan): sin ella `card()` sería un método clonado en cada regla.
- `TypeTestRule.disguises()` dejó de ser abstracto: cada miembro pasa su `DISGUISES` al constructor.
- `Rule.bookkeeping()`, del diseño objetivo del plan, no se hizo acá: queda para F5 (`Ledger` polimórfico), que es
  quien decide cómo una regla lleva su cuenta en la baseline.
- Los tests que armaban el catálogo por su cuenta pasan por `GoldenRun` (`StrictSelfMetricTest` usa
  `GoldenRun.active(root)`).

## F10 — Formularios markdown y `Candidate`

**Olor quitado**: el mismo formulario markdown leído con dos parsers distintos (`autopsy/Form.parse` por líneas,
`surface/Proposal.sections` con `split("(?m)^## ")`), el regex de comentarios `(?s)<!--.*?-->` en 3 clases
(`Form`, `Proposal`, `ApproveMojo`), y la respuesta de la autopsia despachada por prefijo de texto a una lambda:

```java
// autopsy/FormCheck, antes: un switch escrito como dato para esquivar no-switch
private final Map<String, BiFunction<Form, Solved, List<String>>> candidates = Map.of(
    "rule:", this::proposed, "covered-by:", this::covered, "none:", this::declined, "same-as:", this::repeated);
...
kind = candidates.entrySet().stream().filter(entry -> form.candidate().startsWith(entry.getKey()))...
// y en Backlog.proposal / Form.declines, los mismos prefijos otra vez: form.named("same-as:"), startsWith("none:")
```

Ahora: paquete `form` (solo JDK, no conoce a nadie) con `MarkdownForm` (un parser, un strip de comentarios,
`withoutGuidance()` para `ApproveMojo`, `with(heading, body)` para reescribir una sección dejando el resto byte a
byte), `Section` (un solo render `## h\n\n` + cuerpo, `guidedBy` pone la guía en comentario si está vacío) y
`FieldRule` (`AtLeast`, `PlacesExist`, `NoneWithReason`, `OneOf`, combinables con `or`). `autopsy.Candidate` es una
interfaz sellada (`Proposed`, `CoveredBy`, `None`, `SameAs`, y `Unstated` como Null Object cuando la primera línea
no empieza con ninguno); `Candidate.parse` es el único lugar con los prefijos y cada variante sabe su `check`,
`proposes` (siguiendo `same-as:`) y `declines`. Lo que el chequeo consulta (reglas, baseline, catálogo, lugares) es
`autopsy.Evidence`. `Proposal` queda con el ciclo de vida del archivo (`settle`, `missing`, `sign`, `byModule`) y
`surface.ProposalForm` con el formulario (reescritura y lo que falta). `ExemptionEntry` queda como bean de SnakeYAML;
la validación es `exemptions.EntryCheck`, que devuelve la lista de problemas sin out-param. Plurales:
`Autopsies`→`AutopsyDesk`, `References`→`ReferenceIndex` (salen de `PLURAL_FROZEN`), y `autopsy.Ledger`→`OwedLedger`
(no choca con el `model.Ledger` de F5).

**Por qué cerco no lo vio**:
- `dispatch-by-key` existe y veía `FormCheck.candidates`, pero es **candidata** (no corre en el gate). `no-switch`
  y `no-conditional-chain` miran la forma sintáctica del despacho, no un `Map` de clave a código.
- Los sondeos de prefijo restantes (`form.named("same-as:")`, `startsWith("none:")`) son un `if` o un ternario de una
  rama: ningún umbral de cadena los alcanza, y `named-by-text` solo mira comparaciones con `equals`/`switch`, no
  `startsWith` ni un literal pasado como argumento.
- El regex de comentarios es un literal idéntico en 3 clases y 3 paquetes: ninguna regla mira literales repetidos
  fuera de comparaciones; `no-cloned-methods` no lo ve porque los métodos que lo usan se llaman distinto y hacen
  otras cosas alrededor.
- Los dos parsers no comparten literal ni forma (uno por líneas, otro por `split` con regex): duplicación de
  **responsabilidad**, que ninguna regla sintáctica puede ver.

**Reglas candidatas**:
- Promover `dispatch-by-key` (ya en backlog por decisión (h)). Falso positivo más probable: tablas de traducción de
  texto a texto, que no son código; la regla ya exige que el valor sea un tipo funcional.
- `prefix-probe`: el mismo literal pasado a `startsWith`/`substring(literal.length())` en N+ miembros (umbral: 3
  miembros o 2 tipos): un formato de texto leído en varios lugares, al que le falta el tipo que lo parsea una vez.
  Falso positivo: prefijos de protocolo genuinamente distintos que coinciden por texto (`"- "` de markdown en
  `ProposalForm.growing` y en un reporte).
- `repeated-pattern`: el mismo literal de regex (`Pattern.compile`, `replaceAll`, `matches`, `split`) en N+ miembros
  (umbral: 2 tipos). Falso positivo: regex triviales (`"\\s+"`, `"\n"`) que no nombran un formato; excluir las de
  menos de 8 caracteres o sin metacaracteres de grupo.

**Medición rápida** (en `e3c7ec0`): 3 regex de comentarios en `src/main`, 1 `Map<String, BiFunction>`, 10 literales
de prefijo de candidata (`"rule:"`, `"covered-by:"`, `"none:"`, `"same-as:"`) en 3 clases. Después: 1, 0, y los
prefijos solo en `Candidate`. Métrica estricta: en `e3c7ec0` 1.166 (el estado anota 1.164) → 1.194 con F10;
rebasado sobre `3905c82` (F4 + F13), 1.211 → 1.239. Por regla, igual en los dos casos: `plural-name` −2;
`unpromised-member` +30 (15 son métodos de test nuevos, que la
métrica estricta cuenta; el resto, componentes de records y métodos de los tipos nuevos de `form`, `Candidate`,
`Evidence`, `ProposalForm`, `EntryCheck`); el resto igual (el `method-length` de `Proposal.missing`, 29 líneas, pasa a
`ProposalForm.missing`, 25).

**Desvíos y notas**:
- El parser único es el de líneas (`split("\n")`) de la autopsia. El de la propuesta partía con `(?m)^## `, que en
  Java también corta después de `\r` solo, `\u0085`, `\u2028` y `\u2029`; con esos separadores (no los escribe ni
  cerco ni un editor normal) una propuesta se leería distinto. Con `\n` y `\r\n` es idéntico.
- `Section.render` de un cuerpo vacío escribe solo el encabezado; la `Grows` de una propuesta firmada sin miembros
  quedaría con una línea en blanco menos. Inalcanzable: `ApproveMojo` firma solo si hay miembros sin firmar, y
  `settle` sin miembros borra el archivo.
- `Template` arma el texto con `Section`s y le saca el último salto de línea (el archivo termina con uno solo, no con
  la línea en blanco que separa secciones); el golden `formats/autopsy.txt` lo fija.
- "Un solo reemplazo de sección": la autopsia reescribe `Symptom` sobre el texto crudo (`MarkdownForm.with`, guarda
  comentarios y todo lo demás), la propuesta se re-renderiza entera desde sus secciones (como antes: descarta
  secciones desconocidas y regenera las guías). Son dos operaciones distintas a propósito; unificarlas cambiaba el
  archivo que ve el agente.
- `NoneWithReason` tiene dos fábricas, `exact(n)` y `anyCase(n)`: la sección "Same cause elsewhere" aceptaba `None`
  (lo pasaba a minúsculas) y `Considered` de la propuesta no; se conservó cada uno.
- Arreglo chico y deliberado: `OneOf.admits(null)` es `false`. `OneOf` copia con `Set.copyOf`, cuyo `contains(null)`
  tira NPE; sin la guarda, un `rule:` vacío en `exemptions.yaml` tumbaba la carga en vez del mensaje de antes
  ("rule 'null' is not one of [...]"), que fija `ExemptionsFileTest.anEmptyRuleIsAProblemNotACrash` (verde contra
  `e3c7ec0`). Efecto lateral aceptado: un `category:` vacío antes tiraba NPE (`CATEGORIES` es `Set.of`) y ahora da
  el mensaje "category must be one of [...]".
- `Candidate.parse` lee con funciones privadas del parse (`named`/`after`); las variantes no exponen un `read`.
- `ArchitectureTest` fija que `form` importa solo `java.*` y no nombra otro paquete de cerco.
- `ExemptionsFileTest` suma un test que fija palabra por palabra y en orden los mensajes de una entrada mal escrita
  (verde contra el código viejo antes de mover la validación a `EntryCheck`).
- `ApprovalScriptGoldenTest` (copia del guion de `ApproveMojo`) usa `MarkdownForm.withoutGuidance()` igual que el mojo.
- Toca `engine/Engine.java` solo en el nombre `Autopsies`→`AutopsyDesk` (5 líneas): posible conflicto trivial con F4.

## F13 — Hooks como objetos

**Olor quitado**: tres despachos por texto en `hooks`. `HookMain.run` elegía el objetivo en un
`Map<String, Supplier<Integer>>` de lambdas; `HookMain.quick` elegía qué mirar con guardas en cadena sobre la entrada
(¿vacía?, ¿`"Bash"`?, si no `.java`); `SimpleCommand.isWriter` era una disyunción de seis maneras de escribir, cuatro
de ellas `head().equals("sed"|"perl"|"git"|"find"|"xargs")` con su propio conjunto de palabras.

```java
// HookMain.quick, antes: la herramienta decidida por texto, en el que la usa
if (hook.blank()) { return maven("quick", input); }
if (hook.tool().equals("Bash")) {
  return new ShellCommand(hook.command()).writesAnything() ? maven("quick", input) : 0;
}
return hook.filePath().endsWith(".java") ? maven("quick", input) : 0;
```

Ahora: `HookGoal` (`name()`, `answer(input)`) con `GuardGoal`, `QuickGoal`, `AuditGoal`; `HookMain` busca por nombre en
una `List<HookGoal>` y conserva los mensajes de uso, de objetivo desconocido y de entrada ilegible. `HookInput.use()`
construye un `ToolUse` sellado (`BashUse`, `FileUse`, `Blank`) que sabe `mayChangeJava()`; la única elección por
texto queda en esa fábrica. `SimpleCommand` recorre una lista de `Writer` (`NamedWriter` para escritores e intérpretes,
`InPlaceWriter`, `GitWriter`, `FindWriter`, `XargsWriter`), cada uno dueño de su comando y de sus palabras; el
`xargs` es el mismo objeto que responde `writesWhatItIsFed`. `MavenRun` pasa a ser `(maven, root)` y recibe el
objetivo y la entrada en `run`, así un solo `MavenRun` sirve a `quick` y `audit`. `Guard` no se tocó: su cadena es
por condición (`-Dcerco.skip`, escritura a lo protegido), no por tipo de comando. `ShellLexer` tampoco.

**Por qué cerco no lo vio**:
- `dispatch-by-key` (candidata, no promovida) mira el tipo declarado de una variable: `Map<String, Supplier<Integer>>`
  lo hubiera encontrado, pero las candidatas no corren en `SelfCheckTest` ni en el gate; sólo en `cerco:survey`.
- `conditional-chain` cuenta `if / else if` de 3+ ramas. `quick` tenía tres ramas escritas como guardas con `return`
  temprano (`if (…) return; if (…) return; return …;`): la misma cadena, sin `else`, no cuenta nada.
- `isWriter` decide por texto dentro de una expresión booleana (`a || b || c`) y en métodos privados aparte:
  ninguna regla mira disyunciones de `equals` sobre el mismo valor. `named-by-text` pide la misma comparación en dos
  miembros; `head().equals("xargs")` estaba en uno solo y `"Bash"`, `"git"`, `"find"` también.

**Reglas candidatas**:
- Promover `dispatch-by-key` (decisión (h): backlog). Falso positivo más probable: un `Map<String, Function<…>>` que es
  un registro abierto a extensión por plugins (las claves vienen de afuera, no del código).
- `guard-chain` (o ampliar `conditional-chain`): N+ `if` consecutivos del mismo método que terminan en `return`
  y cuyas condiciones preguntan por el mismo valor (mismo receptor: `hook.blank()`, `hook.tool()`), contados como
  ramas de una cadena. Umbral: 3, como `conditional-chain`. Falso positivo: las validaciones de entrada al principio
  de un método (`if (x == null) return …; if (x.isEmpty()) return …;`), que preguntan por el mismo valor pero no
  eligen comportamiento; excluir las guardas cuyo `return` es una constante igual en todas.
- `text-dispatch-in-expression`: 3+ `equals` con literal sobre el mismo receptor (`head()`) en un tipo, aunque estén
  en miembros distintos y dentro de `||`/`&&`. Falso positivo: un parser que compara tokens (`ShellLexer` no lo hace,
  pero un lector de opciones de línea de comandos sí, y ahí el texto es el dominio).

**Medición rápida**: antes, en `hooks`: 1 mapa de lambdas, 1 cadena de 3 guardas, 6 `head().equals(<literal>)`
(`cd`, `xargs`, `sed`, `perl`, `git`, `find`) repartidos en 5 métodos de `SimpleCommand`. Después: 0, 0 y 1 en
`SimpleCommand` (`changesDirectoryInto` con `"cd"`), más `"Bash"` en la fábrica `HookInput.use` y una comparación
por `Writer`, dentro del tipo dueño de ese comando.

**Desvíos y notas**:
- La comparación con `"Bash"` no desapareció: se mudó. Ahora vive sólo en la fábrica `HookInput.use()`, que elige
  el `ToolUse`; ningún usuario de la entrada vuelve a preguntar por el nombre de la herramienta.
- `FileUse` (no `FileEdit`): cubre cualquier herramienta que no es el shell, juzgada por su ruta, también un `Read`.
- `perl` está dos veces: en `InPlaceWriter.EDITORS` y en `INTERPRETERS` de `SimpleCommand`. Como intérprete ya
  escribe siempre, así que la rama en el lugar es redundante para `perl`; se dejó así para que las ramas sean las de
  antes, una por una.
- `HookInput` se queda como record (lo lee `QuickMojo`: `blank()`, `filePath()`); se le agrega `use()`. No se tocó
  `QuickMojo`.
- `MavenRun` ya usaba `io.Subprocess` desde F3; acá sólo cambia de forma.
- `HookGoal` y sus tres objetivos son de paquete (nadie fuera de `hooks` los usa); `ToolUse` y sus casos son públicos
  porque `HookInput.use()` es público.
- Caracterización antes de partir `isWriter` (`GuardTest.eachWayOfWritingIsToldApart`, una línea por rama, y las que
  no escriben) encontró un agujero existente, que se dejó como estaba y quedó fijado en el test: `sed -i.bak …` (sufijo
  pegado a `-i`) no se lee como edición en el lugar, así que `sed -i.bak s/a/b/ .cerco/sealed/approved` pasa el guard.
  Arreglarlo cambia decisiones del guard: queda para el usuario.
- Métrica estricta: 1.166 en `e3c7ec0` medida en este entorno (el estado dice 1.164), 1.184 después; los +18 son todos
  `unpromised-member`: ~15 de los métodos de test nuevos (los tests se juzgan) y +3 de `main` (componentes de
  `BashUse`, `FileUse`, `NamedWriter`, `XargsWriter` y `HookInput.use`, menos los dos componentes que `MavenRun`
  dejó).
## F4 — Protocolo de corrida único (`Harvest`)

**Olor quitado**: `Rule.asBudget()` era un downcast con otro nombre (`Optional<BudgetRule>` desde `Rule`), y por él
había dos protocolos paralelos (`Inspection.findings()` / `Measuring.measures()`), un record con dos `Optional` de los
que siempre había exactamente uno, y cuatro llamadores que ramificaban sobre su presencia.

```java
// engine/Runs, antes
private record Run(Optional<Inspection> inspection, Optional<Measuring> measuring) { ... }
Optional<Measuring> measuring = rule.asBudget().map(BudgetRule::measuring);
// engine/Engine.run, antes
rule.asBudget().ifPresentOrElse(
    budget -> tally.add(reconcile(budget, runs.measures(budget), inScope, kept, solved)),
    () -> tally.add(reconcile(rule, runs.findings(rule), inScope, kept, solved)));
```

Ahora toda regla corre igual: `Inspection` (`visit`, `hear`, `harvest()`), y lo que entrega es un `model.Harvest`
(`FoundHarvest` o `MeasuredHarvest`) que se reconcilia o se congela llamando al método de su clase del `Bookkeeper`
(doble despacho de un método; el `Bookkeeper` es temporal, un `Engine.Keeper` por regla, hasta los `Ledger` de F5).
Las siete clases anónimas de `Inspection`/`Measuring` (`FileRule`, `GatheringRule`, `BudgetRule`, `Unparseable`,
`SealedSurface`, `FileLength`, `MethodLength`) son una sola `rules.CollectingRun`; `PackageCycles.Graph`, que
implementaba `Inspection` sin serlo (era el estado de la regla), deja de implementarla. `engine.Runs` es
`engine.Pass` (una `Inspection` por regla) y `Survey.take` la reusa en vez de reimplementarla. `Rule.inspect(...)`
(conveniencia de tests en la interfaz de producción) es `WholeProjectTrial`, en `src/test`. `Settled` absorbe los
dos `Tally.add`. `baseline` ya no importa `rules` (`CeilingReconciler` recibe el `MeasuredHarvest`), y el ciclo de
paquetes pierde `baseline`.

**Por qué cerco no lo vio**:
- `cast-dispatch`/`instanceof-dispatch` buscan la sintaxis `instanceof` o `(T)`. Un método de un supertipo que
  devuelve `Optional<Subtipo>`, y el `ifPresentOrElse`/`map().orElseGet()` del que llama, son el mismo despacho por
  tipo con otra ropa.
- `absence-as-state` mira campos `Optional` preguntados en varios métodos de la clase; el record `Run` los preguntaba
  en sus propios métodos, pero lo que lo delataba (que siempre había **uno** de los dos) es un invariante de
  construcción, no de uso.
- `cloned-methods` pide mismo nombre y mismo cuerpo en 3 tipos con nombre: las 7 implementaciones eran clases
  anónimas, y sus cuerpos eran parecidos, no iguales (variaba qué se juntaba y cómo se cerraba).
- `Measuring` e `Inspection` eran dos interfaces con la misma forma (`visit(ParsedFile)` + una lista al final) que
  solo diferían en el tipo del elemento; ninguna regla compara interfaces entre sí.
- Al deshacer `FileRule` apareció otro caso: `FileRule` y `FoundInPlaceRule` eran la misma idea (los hallazgos de un
  archivo ya son sus sitios) por dos caminos de la jerarquía; `cloned-methods` lo vio recién cuando `FileRule.start()`
  quedó igual a `PlacesRule.start()` y `SiteRule.start()`.

**Reglas candidatas**:
- `downcast-by-method`: un método de un tipo del proyecto que devuelve `Optional<S>` (o `S`) donde `S` es un subtipo
  del propio tipo, con al menos un llamador que ramifica sobre su presencia (`ifPresent*`, `map(...).orElse*`,
  `isPresent`). Umbral: 1. Falso positivo más probable: navegación legítima de árboles (`Node.getParentNode()` que
  devuelve `Optional<Node>`): el retorno es el **mismo** tipo, no un subtipo; excluirlo.
- `exclusive-optionals`: record o clase con 2+ componentes `Optional` que en todos sus sitios de construcción recibe
  exactamente uno presente (`Optional.of`/`map` en uno, `empty`/`filter` complementario en el otro). Falso positivo:
  configuraciones con opciones independientes que hoy casualmente se construyen de a una; pedir 2+ sitios de
  construcción.
- `parallel-interfaces`: dos interfaces del proyecto con los mismos nombres de método y aridades, que difieren solo en
  el tipo del elemento devuelto (`List<A>` vs `List<B>`). Falso positivo: puertos de entrada/salida simétricos a
  propósito (`Reader`/`Writer`); pedir que alguien elija entre las dos por tipo.
- `cloned-methods` contando clases anónimas (y lambdas de 3+ sentencias) como tipos, con cuerpos "casi iguales"
  (misma secuencia de llamadas salvo argumentos).

**Medición rápida** (en `e3c7ec0`): 4 llamadores de `asBudget()` (`Runs`, `Engine.run`, `Engine.freeze`,
`ExplainText`); 7 clases anónimas de `Inspection`/`Measuring` en `src/main`; 1 record con dos `Optional` exclusivos.
Después: 0, 0 y 0.

**Desvíos y notas**:
- Base común: en vez de un colaborador `Sighting`, `FileRule` se borró: sus 23 reglas extienden `FoundInPlaceRule`
  (`inspect` → `sites`), que ya era exactamente eso; los ayudantes (`finding`, `line`, `where`, `clipped`,
  `receiver`, `enclosing`) quedan en `GatheringRule`, que ahora es la única base, y `SetFromOutside` pierde su copia
  de `receiver`. Cero duplicados y sin tercera clase abstracta; los ~200 usos de los ayudantes no se tocaron.
- `ExplainText` cuenta los congelados con `Rule.frozenIn(FrozenCount)` (`BudgetRule` cuenta techos), y
  `BaselineStore` implementa `model.FrozenCount`, en lugar de pasar por el `Bookkeeper`: explicar no corre ninguna
  regla, así que no hay `Harvest`. Anticipa el `LedgerShelf` de F5.
- `Engine.freeze(scope)` crea el `Keeper` con un `Kept` que no libera nada (`file -> false`): `Kept` recibe ahora
  un `Predicate<String>` en lugar de `Signed` + id de regla. Los dos métodos de congelar del `Keeper` no lo usan; F5
  lo reemplaza por el `Ledger` de cada regla.
- `WholeProjectTrial` vive en `src/test/java/.../rules` (público, porque lo usan `golden`): la conveniencia era de
  tests y sale de la interfaz de producción del todo.
- `Pass` separa `sawEveryFile()` y `leaveFor(recall)`: `Engine` los llama juntos tras oír los tests, como antes;
  `Survey` marca el proyecto entero **antes** de oír los tests, como antes. Se conservó cada orden.
- Caracterización previa: `golden/SurveyGoldenTest` + `reports/survey-corpus.txt` (nuevo, generado contra `e3c7ec0`):
  todas las reglas estrictas, techos, superficie sellada y `unpromised-member` sobre el cerco del corpus en dos
  módulos. Ningún golden existente cambió (`git diff --stat src/test/resources/golden` vacío); el aviso del revisor
  de F0 sobre el orden de `GoldenRun` no llegó a aplicar.
- Métrica estricta: 1.166 en `e3c7ec0` (medida en un worktree; el estado decía 1.164) → 1.193. `plural-name` −1
  (`Runs`), `unpromised-member` +20 (tipos públicos nuevos de `model`, `Pass`, los tests nuevos), `walked-from-outside`
  +8 (`findings()` de `Harvest` recorrido en `Engine.unbaselined`, `Survey.take` y tests; `all()` de `Rules` sube a 5
  miembros y vuelve a contar en tests), `method-length` +1 (`SurveyGoldenTest`), `no-package-cycles` igual pero sin
  `baseline` en el ciclo.

## F3 — IO y `Layout`: cimientos de infraestructura

**Olor quitado**: la traducción de `IOException` repetida en 41 `catch` de 22 archivos (cada uno con su `try`, su
`throw new UncheckedIOException(...)` y su mensaje), `new Layout(root)` en 15 lugares de 7 archivos (con 11 FQN
inline `com.fpetrola.cerco.model.Layout`, contando `Layout.SEALED`/`HOME`), `target/cerco` armado con `resolve("target").resolve("cerco")` en 3
archivos, y dos maneras de correr un proceso (`GitTree.ask`, `MavenRun.run`).

```java
// autopsy/Ledger, antes: el mismo try/catch en 4 métodos de la clase, y en 21 archivos más
try {
  Files.deleteIfExists(file(id));
} catch (IOException e) {
  throw new UncheckedIOException("could not settle the autopsy " + id, e);
}
```

Ahora el único `catch (IOException` de `src/main` está en `io/Attempt` (recibe el mensaje de quien llama, así que los
41 mensajes siguen idénticos); `TextFile`, `KeyValueFile`, `Directory` y `Subprocess` lo usan. `Layout` es el único
dueño de las rutas (`target()`, `recall()`, `report(label)`, `stopReport()`, `frozenMark()`), se construye en 3 puntos
de entrada (`Engine`, `AbstractCercoMojo.layout()`, `HookMain`) y lo reciben `Rules`, `Autopsies` y `Proposal`.

**Por qué cerco no lo vio**:
- `no-repeated-statements` pide 6 sentencias seguidas iguales; un try/catch de traducción son 2–3, y además el
  mensaje cambia en cada sitio (el texto del `throw` no es igual aunque la forma sí).
- `no-cloned-methods` pide mismo nombre y mismo cuerpo en 3 tipos: los cuerpos son casi iguales pero los métodos se
  llaman `read`, `write`, `settle`, `entry`, `file`…
- No hay regla de "construido en todas partes": `new Layout(root)` con el mismo argumento en 7 archivos no dispara
  nada; tampoco el FQN inline (`com.fpetrola.cerco.model.Layout`), que esquivaba hasta la lista de imports.
- `"target"` y `"cerco"` son literales que no se **comparan**: `named-by-text` solo mira comparaciones.

**Reglas candidatas**:
- `repeated-catch`: el mismo tipo atrapado con el mismo cuerpo de traducción (un solo `throw new X(<texto>, e)`,
  ignorando el texto) en N+ miembros de M+ tipos. Umbral propuesto: 5 miembros en 3 tipos. Falso positivo más
  probable: los `catch (InterruptedException e) { Thread.currentThread().interrupt(); throw ... }` (2 en cerco), que
  son el idioma correcto y no tienen a dónde mudarse; excluir los cuerpos que restauran el interrupt.
- `constructed-everywhere`: el mismo tipo del proyecto instanciado con los mismos argumentos (por texto) en N+
  clases: falta una raíz de composición que lo cree una vez y lo pase. Umbral: 4 clases. Falso positivo: los valores
  (`new Finding(...)`, `new Key(...)`, records chicos) que se crean en todas partes por naturaleza; limitar a tipos con
  estado derivado de la raíz o a argumentos idénticos que no son literales.
- `repeated-literal`: el mismo literal de ruta o texto largo (con `/`, o 20+ caracteres) en N+ miembros, generalizando
  `named-by-text` más allá de las comparaciones. Falso positivo: mensajes que repiten a propósito una ruta para la
  persona (`.cerco/surface/pending/proposal.md` en 4 mensajes de 3 clases sigue así tras F3, ver desvíos).

**Medición rápida** (en `c1215cc`): 41 `catch (IOException` en 22 archivos de `src/main`; 15 `new Layout(`/FQN en 7
archivos; 3 `"target"`. Después: 1, 3 y 1 (en `Layout`).

**Desvíos y notas**:
- `Subprocess` sin timeout: ni `GitTree` ni `MavenRun` tenían uno; agregarlo cambiaba el comportamiento. Tiene
  `run()` (no toca la entrada del proceso, como `GitTree`) y `run(String)` (la escribe y la cierra, como `MavenRun`).
- `KeyValueFile` cubre `approved` (formato `Properties`, con su marca de hora). `Witness` no lo usa: sus archivos
  (`value\tkey`) pasan por `BaselineStore.lines`, que resuelve los conflictos de git de `digests`/`self`; moverlos
  perdía eso. Queda para F9 (Witness partido).
- `TextFile.text()` lee con `Files.readString` (UTF-8 estricto); `Parser` y `ExemptionsFile` leen bytes y siguen
  leyéndolos (vía `Attempt`), porque `Parser` decodifica con reemplazo y un archivo no UTF-8 no debe tumbar la corrida.
- Los textos de ruta de los mensajes (`.cerco/surface/pending/proposal.md`, `.cerco/autopsies/pending/`,
  `.cerco/sealed/baseline/loosened`) siguen como literales en `Engine`, `Witness`, `Proposal`, `ApproveMojo`; solo
  `AbstractCercoMojo` usa `Layout.frozenMark()`. Pasarlos todos a `Layout` tocaba líneas que F2 editaba en paralelo.
- `maven → hooks` no queda roto del todo: `QuickMojo` sigue usando `hooks.HookInput` (F13).
- `ArchitectureTest` es por texto (imports y FQN, sin comentarios) sobre `hooks`, `json`, `io` y `model.Layout`; se
  verificó además corriendo `HookMain guard` con `java -cp target/classes` (sin ninguna dependencia).
- Métrica estricta (solo F3, en un worktree sin F2): 1.123 → 1.181. `plural-name` −1 (`Sources` → `SourceTree`),
  `file-length` +1 (`AbstractCercoMojo` 199 → 205 líneas por `layout()`, techo estricto 200), `unpromised-member`
  +58 (los tipos públicos nuevos de `io` y sus tests, los métodos nuevos de `Layout`, `ScratchProject`); el resto
  igual. Con F2 en el árbol: 1.163.

**Revisión F2+F3** (pedida por el revisor):
- `rules/PluralName.frozenKeys` todavía traducía `java.io.IOException` con FQN (por eso el grep de `catch (IOException`
  no lo vio: decía `catch (java.io.IOException`): pasa a `TextFile`, mismo mensaje `could not read <archivo>`. Los
  `catch (UncheckedIOException` de `Recall`, `ApproveMojo` e `InstallHooksMojo` también se van: `Attempt` gana
  `getOr` (un fallo que es respuesta: la nota de `Recall`) y `getOrThrow`/`runOrThrow` (un fallo que el mojo convierte
  en `MojoFailureException`/`MojoExecutionException`, con el mismo mensaje y la misma causa). Ahora
  `grep -rn IOException src/main/java | grep catch` da solo `io/Attempt.java` (2 líneas: `getOr` y `getOrThrow`).
  Lección para la candidata `repeated-catch`: contar por tipo resuelto, no por texto (un FQN la esquiva).
- `Layout` ya no importa `io`: la mudanza al layout de 0.34 sale a `maven/LayoutMigration` (paquete-privado; solo los
  mojos la llaman), con su test (`maven/LayoutMigrationTest`, ex `model/LayoutTest`). `model` queda sin dependencias
  de cerco.
- `AbstractCercoMojo.layout()` crea un `Layout` por ejecución (campo `Optional` perezoso).
- Visibilidad: `TextFile.exists()` y `Where.key(...)` privados; `rules/SourceLine` paquete-privado; `Place.finding(...)`
  por defecto reemplaza los 14 `site.where().finding(...)`.
- Métrica con F2+F3 en el árbol: 1.164 (era 1.163: `unpromised-member` +1).

**Paso 0 (caracterizar antes de mover)**: `golden/EngineLimitsGoldenTest` fija dos golden nuevos generados contra
el código sin tocar: `engine/witness-problems.txt` (regla congelada que cerco ya no tiene, defaults distintos,
`problems()` tal como lo lee `approve`, `accept()`) y `engine/exemption-limits.txt` (`untilVersion` vigente y
vencida, `budget` dentro y excedido, fecha vencida, nota "expires in 11 days", una exención que no cubre nada en
corrida completa y en parcial). No hay texto "expires soon" en cerco: la nota es `expires in N days (fecha)`.

## F2 — Valores: `Key`, `Where`, `Finding`

**Olor quitado**: obsesión primitiva. La clave de un hallazgo (`archivo|miembro|qué`) era un `String` armado por
concatenación con el literal `"|"` en 54 líneas de 49 archivos de `src/main` y desarmado con `indexOf('|')`,
`substring` o `split("\\|")` en otros 4 (`baseline.Key`, `Finding.fileOfKey`, `Proposal.byModule`,
`RefilteredByType`). La tripleta `file, line, member` se repetía como tres componentes en 18 records de sitio.

```java
// rules/WalkedFromOutside, antes
public record Site(String file, int line, String member, String handedOut, ...) { }
sites.forEach(site -> findings.add(new Finding(id(), site.file(), site.line(),
    site.file() + "|" + site.member() + "|" + handed + "()", "what " + handed + "() of " + ...)));
// surface/Proposal.byModule, antes
finding -> finding.key().substring(finding.key().indexOf('|') + 1)
```

Ahora `model.Key` es el único lugar con la barra (`Key.of(file, spot...)`, `Key.parse(text)`, `file()`, `spot()`,
`place()`, `finding(rule, line, detail)`); `model.Where` (record `file, line, member`) arma su clave y su hallazgo;
los 18 records de sitio tienen un `Where` y cumplen `Place` a través de él; `Measure.over(ceiling, rule)` reemplaza a
`BudgetRule.finding(measure, ceiling)`; las copias de `getBegin().map(p -> p.line).orElse(1)` en `rules` quedaron en
`rules.SourceLine`.

**Por qué cerco no lo vio**: `named-by-text` mira **comparaciones** de un mismo literal (`equals`, `case`) en 2+
miembros; concatenar con un separador literal no es comparar, y partir con `indexOf`/`substring` tampoco.
`repeated-statements` pide 6 sentencias seguidas iguales: acá la repetición es una sub-expresión dentro de una
sentencia. `cloned-methods` mira métodos enteros. Ninguna regla relaciona "se arma con X" con "se parte por X".

**Regla candidata**: `text-built-format`.
- *Detecta*: un mismo literal separador corto (`"|"`, `":"`, `"/"`, `"\t"`, `","`) usado como operando de `+` entre
  dos expresiones no literales en N+ miembros **y** como argumento de `split`, `indexOf`, `lastIndexOf` en otro
  miembro del proyecto: un formato de texto sin tipo, con armadores y lectores separados.
- *Le dice al agente*: falta un valor (`VALUE_WITHOUT_A_TYPE`): un record con una fábrica que arma y accesores que
  leen, y que el resto del código pase el valor, no el texto.
- *Umbral*: ≥5 miembros que concatenan con el literal y ≥1 que lo parte.
- *Falso positivo más probable*: armado de mensajes legibles (`a + ": " + b`) y de rutas (`dir + "/" + name`) en
  código que también parte rutas; se mitigaría excluyendo separadores que aparecen al lado de texto (literales con
  letras) y contando solo literales que son exactamente el separador.

**Segundo olor**: `Finding` y `Measure` eran casi el mismo record (`key, file, line, detail, reading`), y el paso
de uno al otro vivía en `BudgetRule`, no en `Measure`. `kept-together` exige 3 tipos de familias distintas; acá eran
2 records del mismo paquete. *Candidata*: bajar `kept-together` a 2 tipos cuando comparten 4+ componentes con el
mismo nombre y tipo.

**Tercero**: `Finding.fileOfKey()` era código muerto que duplicaba `baseline.Key.file()`. `unused-member` lo veía
(está en `findings-default.txt` y `findings-strict.txt`), pero es candidata y no gatea. Refuerza la decisión (h).

**Medición rápida**: antes de F2, `text-built-format` con el umbral propuesto daría 1 hallazgo en cerco (el
separador `"|"`: 49 archivos que lo concatenan, 4 que lo parten); los demás separadores no se midieron. Métrica estricta (`StrictSelfMetricTest`): 1.123 → 1.116.

## F1 — Red de seguridad B: formatos, reportes, motor y aprobación

**Olor quitado**: ninguno (la fase solo agrega tests y golden). Registra un hueco de proceso y un olor que la red tuvo
que esquivar: la lógica de la aprobación vive en un mojo que no se puede ejecutar fuera de Maven ni de una terminal.

```java
// maven/ApproveMojo.run
if (!new Terminal().interactive()) { throw new MojoFailureException(...); }
Console console = System.console();
String answer = Optional.ofNullable(console.readLine("Type 'yes' to approve: ")).orElse("");
Approval.of(loaded.digest(), ..., approver(), LocalDate.now()).write(engine.approvalFile());
// approver(): System.getenv("GIT_AUTHOR_NAME") / System.getProperty("user.name")
```

`ApprovalScriptGoldenTest` tuvo que **copiar** el guion del mojo línea a línea (mismos objetos, mismo orden, mismos
`printf`) y reemplazar a mano la terminal, la consola, el firmante y `LocalDate.now()`. La copia puede divergir del
mojo sin que nada lo note hasta F12, que la reemplaza por `ApprovalSession`.

**Hueco de proceso**: antes de F1 no había test de `ConsoleReport`, `JsonReport`, `SurveyReport`, `Survey`, de los
archivos de `Witness` (`digests`, `self`, `loosened`), de los bytes de `BaselineStore`/`SealFile`/`Proposal.sign`/
`Ledger`/`Template`, de `Settings.fingerprint()` (que entra en un digest firmado) ni de ningún mojo. Los tests
existentes leían de vuelta lo que se escribía (ida y vuelta), así que un cambio de formato simétrico pasaba verde.

**Por qué cerco no lo vio**: ninguna regla mira dependencias ambientales. `no-static-method` mira **declaraciones**
estáticas, no **llamadas** a estado global (`System.console()`, `System.getenv`, `LocalDate.now()` sin `Clock`); el
mojo además es el borde de Maven, donde el código "tiene derecho" a ser imperativo, y la lógica de dominio (qué se
firma, en qué orden, qué se acepta) quedó escondida ahí sin que ninguna medida (largo de método 40, de archivo 400)
saltara: `run()` tiene ~40 líneas justas y delega el resto en `surfaceToSign`.

**Regla candidata**: `ambient-dependency` (anticipada en el plan para F12).
- *Detecta*: un método que llama a una fuente ambiental (`System.console/getenv/getProperty/in/out/err`,
  `X.now()` de `java.time` sin argumento `Clock`, `new Terminal()`/`Clock.systemDefaultZone()`) **y** además hace
  3 o más llamadas a métodos de tipos del proyecto (lógica, no solo cableado).
- *Le dice al agente*: la decisión de dominio no puede depender del mundo; recibir lo ambiental como colaborador
  (`Clock`, un `Ballot`/`Console` de una interfaz) y dejar al borde solo el cableado.
- *Umbral*: ≥1 llamada ambiental y ≥3 llamadas a tipos del proyecto en el mismo método.
- *Falso positivo más probable*: las raíces de composición (`HookMain.main`, `AbstractCercoMojo.engine()` con
  `Clock.systemDefaultZone()`) que arman objetos con lo ambiental y no deciden nada; se mitigaría excluyendo `main` y
  los métodos cuyo cuerpo es solo `new`/retorno (cableado), o contando solo llamadas que no sean constructores.

**Medición rápida**: archivos de `src/main` con llamadas ambientales: 10 (`ApproveMojo` 4, `Engine` 2 —
`System.nanoTime` para `millis`—, `HookMain` 2, `Terminal` 2, y un uso en cada uno de `AbstractCercoMojo`,
`AutopsiesMojo`, `ExplainMojo`, `InstallHooksMojo`, `QuickMojo`, `SurveyMojo`). Con el umbral de 3 llamadas al
proyecto, el caso claro es `ApproveMojo.run`; `Engine.run` (`nanoTime`) sería el segundo, y es un caso real (el
`millis` del reporte es lo único no determinista del `Outcome`, que los golden tienen que normalizar).

**Rarezas fijadas, no arregladas** (el golden las conserva tal cual; cualquier cambio es decisión explícita):
- El run en que un archivo se muda de módulo informa `1 frozen` en vez de `3`: los techos acompañados
  (`CeilingReconciler`, 0.34.2) no cuentan como congelados en esa corrida; la siguiente vuelve a `3`
  (`golden/engine/scenario.txt`).
- `approved` lleva la marca de hora que pone `Properties.store` (normalizada en el golden como `#<stored at>`) y el
  orden alfabético de claves que `Properties.store` garantiza desde JDK 18; con un JDK 17 en ejecución el orden
  podría cambiar.
- `JsonReport` no incluye `awaitingSignature`; `owed` y los hallazgos usan `Map.of` (orden de claves no fijo).
- `SurveyReport` formatea con el `Locale` por defecto (`%9.2f`): el golden fija `Locale.US`.
- `ApproveMojo` usa `LocalDate.now()` y no el `Clock` del motor.

## F0 — Red de seguridad A: golden de reglas y metadata

**Olor quitado**: ninguno en el código de reglas (la fase agrega tests, corpus y golden). Única costura de
producción: el armado del texto de `cerco:explain` sale del mojo a `report/ExplainText`, verbatim.

```java
// maven/ExplainMojo.run, antes: el texto se armaba y se imprimía en el mojo, sin test posible
Engine engine = engine();
StringBuilder out = new StringBuilder("cerco rules (baseline frozen on " + engine.store().frozenOn()...);
engine.rules().each(rule -> { int frozen = rule.asBudget().map(...).orElseGet(...); out.append(...); });
System.out.print(out);
```

**Hueco de proceso**: las claves de hallazgo casi no se asertaban. De 109 tests de reglas (`RulesTest`,
`NewRulesTest`, `ReadingsTest`, `CandidatesTest`, `UnpromisedMemberTest`), solo 13 líneas miran `Finding.key()`, sobre
~10 de las 60 reglas; el resto mira `detail()`, el tamaño o un prefijo (`startsWith`, `endsWith`,
`contains`). La clave es lo que el baseline recuerda (un cambio de clave es un hallazgo congelado que reaparece en
rojo en cada proyecto con baseline), y la lectura (`reading`) casi tampoco se fijaba fuera de `ReadingsTest`. Un
refactor que cambiara `file|member|detail` por `file|member` en una regla pasaba verde.

**Por qué cerco no lo vio**: no es un olor de diseño sino de cobertura de tests, y cerco no mira los tests (solo los
"oye" para saber quién usa qué; `includeTests` los juzga con las mismas reglas de diseño, no con reglas de test).
Ninguna regla relaciona "valor persistido" con "valor asertado".

**Regla candidata (de proceso, no de regla de cerco)**: `golden-per-rule`.
- *Detecta*: una regla del catálogo (`Rules.all()` + `candidates()` + superficie) sin al menos un hallazgo en los
  golden `findings-*.txt`. Ya existe como `GoldenCoverageTest`; la propuesta es que el protocolo de "regla nueva"
  (doc/reglas) exija agregar su caso al corpus `smells` y regenerar el golden con la decisión a la vista.
- *Umbral*: 1 hallazgo por id.
- *Falso positivo más probable*: una regla que solo dispara sobre proyectos multi-módulo o con baseline (no sobre
  un corpus de snippets); se resuelve con un caso en el corpus, no con una excepción.

**Medición rápida**: antes de F0, 0 tests fijaban hallazgos de las 60 reglas en conjunto; ahora 1.970 líneas
(defaults) y 3.126 (estricto) sobre 1 copia de cerco + 116 casos. Las 60 reglas tienen al menos un hallazgo sin
haber tenido que inventar casos nuevos (salvo uno de `SealedSurfaceTest`, cuyos snippets se escriben a disco y no
pasan por `Snippets`).

**Rarezas fijadas, no arregladas** (el golden las conserva; cambiarlas es decisión explícita):
- `absence-as-state` lanza `IllegalStateException: Duplicate key open` sobre un tipo con dos campos del mismo nombre
  (el snippet de `CandidatesTest.aPrivateMemberNobodyUses`, que no compila): `Collectors.toMap` sin función de
  fusión en `AbsenceAsState.inspect`. En el motor eso tumbaría la corrida entera; solo pasa con código que no
  compila. El golden lo registra como una línea `!` de esa regla y ese caso.
- `unpromised-member` y `sealed-surface` dependen del seal en disco y `SealedSurface` lo escribe (adopta y encoge):
  el golden copia el seal fijo (`corpus/seal`) a un directorio nuevo por caso.
- Métrica estricta sobre `src/main` vivo (con los tests vivos, que ya incluyen los de F0/F1): 1.123 (unpromised-member
  1.026, method-length 50, plural-name 13, walked-from-outside 13, file-length 10, kept-together 5, named-by-text 2,
  y 1 de no-package-cycles, no-cast, no-static-method, borrowed-mode). La investigación anotó 1.064 en `5438a1d`;
  la diferencia probable son los tests nuevos de F0/F1 juzgados con `includeTests` (no verificado:
  la base de cada fase siguiente es 1.123 medida igual).
