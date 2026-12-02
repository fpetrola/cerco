# cerco OOP refactor — hallazgos de la investigación (2026-12-02)

Resumen condensado de 4 investigaciones (rules/, núcleo, bordes, cerco sobre sí mismo). Rutas relativas a
`src/main/java/com/fpetrola/cerco/`. Commit base: `5438a1d` (0.34.2).

## 0. Cerco sobre sí mismo

- Con defaults: solo 12 hallazgos `plural-name` (= `PLURAL_FROZEN` de `src/test/.../rules/SelfCheckTest.java`, que exige
  que src/main pase todas las reglas). **Lo feo que ve el usuario las reglas actuales no lo detectan.**
- Estricto (includeTests, fileCeiling=200, methodCeiling=20, sealedSurface=promises): 1.064 hallazgos — 985
  unpromised-member (solo 5% de miembros públicos declarados por interfaz; 402 firmas públicas con `String`),
  1 ciclo de paquetes (autopsy→baseline→engine→rules→surface), 12 walked-from-outside, 44 métodos > 20 líneas.
- Survey de candidatas: unused-member 20, walked-by-the-visitor 4, dispatch-by-key 2, unpacked-at-the-call 2, constant-argument 1.
- Baselines en scratchpad: `/tmp/claude-1000/-home-fernando-detodo-coding-cerco/061dcf90-6e0f-46f9-aa5d-e97ea70c0199/scratchpad/cerco-self{,-strict}/.cerco/sealed/baseline/`.
- Tests: 26 archivos, ~200 @Test. Sin tests: mojos (ApproveMojo, AbstractCercoMojo, RootLocator), report/* (ConsoleReport, JsonReport, SurveyReport), Survey, Feed, Witness, Recall; claves de hallazgo casi no se asertan.

## 1. rules/ (94 archivos, 8.3k líneas)

Jerarquía: `Rule` (interfaz gorda: metadata + ejecución + `baselined/narrows` + `asBudget` + `inspect` de conveniencia para tests)
→ `FileRule` (23), `GatheringRule<S>` → `SiteRule` (FoundInPlaceRule 5, DecisionRule 4, TypeTestRule 2), `ProjectRule` (10)
→ `PlacesRule` → `RepeatedRule` (4), `IndexingRule` (2); `BudgetRule` (FileLength, MethodLength); `SealedSurface`, `Unparseable` directos.
`Inspection` y `Measuring` son dos protocolos paralelos de "una corrida". Catálogo a mano en `Rules.java` (`first()` 32 líneas).

Duplicación / abstracciones faltantes:
- `FileRule` y `GatheringRule` duplican `enclosing`, `finding(...)`, `line(node)`, `clipped`; `FileRule.receiver()` copiado en `SetFromOutside:145`.
- `getBegin().map(p->p.line).orElse(1)` a mano en 7 archivos; 23 `new Finding(` en 23 archivos; `+ "|" +` para armar claves 42 veces en 38 archivos (formato `file|member|detail`).
- Triple `(file, line, member)` en records de sitio de 18 archivos, solo 11 implementan `Place`.
- Metadata como métodos sobreescritos: 60 clases × id/principle/description/remedy (~835 líneas) + diagnosis (~280).
- Detección de setter con 6 regex distintas (MethodLength:109, SaidInTwoCalls:41, FlagArgument:66, SetFromOutside:134, NotifiedByCaller:23, FlagDrivenFromOutside:89); getter 2; "`field` o `this.field`" 3 veces con semánticas distintas; `name + "/" + arity` 7 veces; `@Override` por string en 4; `EnumDecidedOutside.bare()` repite `ThroughParentheses`.
- Helpers estáticos disfrazados de instancias: `Enclosing`, `Clues`, `IntType`, `ObjectProtocol` (new en 5 clases), `Compared`, `Arms`.
- 6 clases anónimas de corrida casi iguales (FileRule, GatheringRule, BudgetRule, Unparseable, FileLength, MethodLength).
- Infraestructura dentro de reglas: `PluralName` lee el archivo de baseline del disco y parsea su formato; `SealedSurface.findings()` escribe en disco (consulta con efecto); `Rules` arma `Layout` y `Seal`.
- Constante en interfaz `Place.FOR_OUTSIDERS`.

Propuestas: R1 `Where`/`FindingKey`/`Signature` + fábrica única de Finding; R2 metadata como dato (`RuleCard`), ~-800 líneas;
R3 vocabulario AST (`Call`, `Method`, `FieldRef`) que absorbe helpers y regex (unificar setter = cambio de comportamiento);
R4 protocolo de corrida uniforme sin `asBudget()` (+ `BaselinePolicy` en lugar de `baselined/narrows`, unir Inspection/Measuring, `CollectingRun`);
R5 sacar infraestructura de reglas (PluralName recibe sus claves congeladas, SealedSurface sin efectos, Rules recibe colaboradores);
R6 separar catálogo activo/candidatas.

## 2. Núcleo: engine, baseline, model, report, project, json

- `Engine` (331 líneas) ~9 responsabilidades: raíz de composición (new Layout ×4), service locator para mojos
  (`store()`, `rules()`, `exemptionsFile()`, `autopsies()`, `witness()`...), orquestación (`run` = 40 líneas, justo el techo),
  adopción de reglas, feeding, propuesta de superficie, deuda de autopsias, dos `reconcile`, dos `freeze`, exenciones, digest de config, record `Kept`.
  `List<String> notes/problems` mutadas por varios pasos (collecting parameter sin tipo).
- Dos variantes paralelas de entrada congelada: `Multiset`/`Reconciler`/`Reconciliation` vs `Map<String,Integer>`/`CeilingReconciler`/`Outcome`
  → duplicados en Engine.reconcile×2 (249/266), freeze×2 (291/297), Tally.add×2, BaselineStore read/write vs readCeilings/writeCeilings, ExplainMojo:18.
- `asBudget()` = instanceof/cast disfrazado (Engine:114,199; Runs; ExplainMojo:18). `finding.rule().equals(SealedSurface.ID)` (Engine:124) = código de tipo; ya existe `Rule.baselined()`.
- `Finding` y `Measure` casi iguales; `Finding.fileOfKey()` código muerto duplicando `Key.file()`; `new Key(key).file()` ~15 veces.
- Flag `full`/`fullScope` atraviesa Engine, Kept, Signed, Witness, Scope → `FullScope`/`PartialScope`.
- `Survey.take` reimplementa Runs/Engine.fed.
- `Witness` hace 3 cosas (digests, ledger de aflojados, mensajes) + formato clave/valor propio; nombres "digests"/"self" repetidos en `BaselineStore.RECORDS`.
- `Digest` (SHA genérico) vive en `exemptions` y lo usa engine; `RepeatedStatements:134` usa MessageDigest directo.
- `target/cerco` en Engine:71, AbstractCercoMojo:182, HookMain:92 — Layout no lo posee.
- `Signed.releases` arma un `Finding` falso para llamar `matches`. `Settings.fingerprint` serialización a mano.
- Dependencias: engine es hub (7 paquetes); `baseline → rules` solo por `CeilingReconciler(BudgetRule)` (inversión de capas); `report → engine` por Outcome/Surveyed.
- Dos stacks JSON: json/ propio (solo hooks, porque corre desde el jar pelado) y Jackson (report, Recall, ClaudeSettings, HookSpec). Límite no documentado.

Propuestas: A `Ledger` polimórfico (Counted/Ceiling + clase `Ceilings`) y `Rule` da su ledger; B `Key` de punta a punta (`Key.of(...)`);
C partir Engine (fábrica `Workspace` desde Layout, sacar service locator, `Adoption`, `SurfaceProposalStep`, `AutopsyDebt`, `RunReport`, `Pass` compartido con Survey);
D `Scope` polimórfico; E `TextFile`/`KeyValueFile` + `Digest` a model/io; F partir Witness.

## 3. Bordes: maven, hooks, exemptions, surface, autopsy

- Formularios markdown parseados dos veces (`autopsy/Form:25-42`, `surface/Proposal:143-151`), strip de `<!--…-->` ×3 (+ApproveMojo:75), render de secciones ×2 (Proposal.section, Template), splice de sección ×2 (Autopsies.withSymptom, Proposal.text).
- "al menos N caracteres" / `none:` en FormCheck.atLeast, Proposal.missing, FormCheck.elsewhere/declined, ExemptionEntry.wrong.
- ~30 try/catch IO idénticos; "listar archivos con sufijo" ×3 (Catalog.done, Ledger.open, Seal.sealedFiles); runner de subprocesos ×2 (GitTree.ask, MavenRun.run).
- `Layout` instanciado 20+ veces; FQNs inline en 9 lugares; ~36 rutas `.cerco/...` hardcodeadas en mensajes; `Layout.named()` muerto; Javadocs con rutas viejas.
- Seal/Proposal armados dos veces (Engine:70 y ApproveMojo:52,65,79). Texto "un humano corre mvn cerco:approve" repetido en ~7 lugares.
- `AbstractCercoMojo` mezcla config Maven, Settings, root, fuentes del reactor, política de baseline, reporte con excepción de hook, migración; recalcula root/settings/engine en cada llamada.
- `ApproveMojo.run` (~37 líneas) es orquestación de dominio en la capa Maven, con System.console/getenv/LocalDate.now directos → no testeable. Ningún mojo tiene tests.
- `Proposal` (194) 3 responsabilidades; `Seal` mezcla storage, migración legacy, log de dropped y flag mutable `adopting`.
- Strings: firmas re-parseadas (Named, SealFile, Proposal.byModule:156 hace substring sobre `Finding.key()`), módulo `""` = raíz ("the project" / `_root`), categoría de exención String vs Set.
- Flags: `Member` 9 params con 3 booleanos; `Reach.takes(...)`; `Exempting.apply(fresh, fullScope)`; `Approval.problems(..., configIsDefault)`; `Offered.walk/callable`.
- Despacho por clave string → lambda (esquiva no-switch): `HookMain.run:44-47` (guard/quick/audit), `FormCheck:18-22` (rule:/covered-by:/none:/same-as:) + Backlog.proposal + Form.named/declines vuelven a sondear prefijos.
- If-chains: `HookMain.quick:72-80` (Bash vs archivo), `Offered.kindOf/offer`, `Offered.hints` (una regex por Hint), `SealFile` por extensión/forma de línea, `SimpleCommand.isWriter` (sed/git/find/xargs), `Guard.decide`.
- `ExemptionEntry` bean mutable para SnakeYAML que además valida con out-param.
- Acoplamiento: Maven API solo en maven/ (bien); `maven → hooks` por Terminal/StdinText (dirección mala); autopsy lee el baseline directo (FormCheck.covered:110).
- Buen diseño existente: `ShellLexer`, `Limit` (sealed), visitors en reglas.

Propuestas: A `MarkdownForm`/`Section` + `FieldRule` (AtLeast, PlacesExist, NoneWithReason); B `Candidate` sellado (Proposed/CoveredBy/None/SameAs);
C `Layout` dueño único inyectado + `TextFile`/`Directory` + `Subprocess`; D `ApprovalSession`/`Ballot` fuera de Maven, Terminal/StdinText a paquete neutro;
E mojos como template (`ScopeChoice`, `BaselineGuard`, reports a report/), root/settings/engine una vez; F valores tipados de superficie (`Signature`, `Module`, `MemberKind`, Hint con predicado, partir Seal).

## 4. Restricciones que surgieron

- Formatos en disco idénticos (están firmados y commiteados en proyectos de usuarios): header `# cerco baseline v1`, tabs, orden, archivo vacío se borra; texto de `Finding.key()` byte a byte.
- `SelfCheckTest` debe seguir verde: los tipos nuevos no pueden disparar no-static-method, plural-name, file-length, etc.
- Mensajes de usuario: parcialmente asertados en AutopsiesTest/SealedSurfaceTest; ConsoleReport no tiene tests.
- json/ propio en hooks es deliberado (corre desde el jar pelado).
