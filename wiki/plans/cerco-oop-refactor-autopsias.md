# cerco-oop-refactor — autopsias por fase

Cada fase agrega su entrada (ver "Autopsia de cada fase" en `cerco-oop-refactor-plan.md`). No se sobrescribe.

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
