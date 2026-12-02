## Plan Complete: Refactor OOP de cerco (0.35.0)

Cerco se refactorizó sobre sí mismo en 16 fases, detrás de una red de goldens que fijó byte a byte los hallazgos de
todas las reglas sobre un corpus congelado, la metadata, los formatos en disco, los reportes, el motor y el guion de
aprobación: ningún golden cambió en todo el plan. Los strings, booleanos y helpers sin estado que viajaban por el
código pasaron a ser valores y objetos con dueño (claves, alcance, ledgers, pasos del motor, superficie, hooks,
vocabulario AST), `Workspace` es la raíz de composición y la aprobación salió de Maven. El cierre sube la vara de
`SelfCheckTest` (techos 300/35 y `dispatch-by-key`), lleva la versión a 0.35.0 y deja las autopsias de cada fase
convertidas en un backlog priorizado de reglas (`cerco-oop-refactor-backlog-reglas.md`).

**Phases Completed:** 16 of 16
1. ✅ F0: Red A — golden de hallazgos y metadata
2. ✅ F1: Red B — golden de formatos, reportes, motor y aprobación
3. ✅ F2: Valores `Key`/`Where`/`Finding`/`Measure`
4. ✅ F3: IO y `Layout` dueño único
5. ✅ F4: Protocolo de corrida único (`Harvest`)
6. ✅ F5: `Ledger` polimórfico
7. ✅ F6: `Scope` polimórfico y `Retention`
8. ✅ F7: Metadata de reglas como dato (`RuleCard`) y catálogos
9. ✅ F8: `Workspace` como raíz de composición
10. ✅ F9: `Engine` como pasos y `Witness` partido
11. ✅ F10: Formularios markdown (`MarkdownForm`, `FieldRule`) y `Candidate`
12. ✅ F11: Superficie con tipos
13. ✅ F12: Borde Maven — `ApprovalSession` y mojos como plantilla
14. ✅ F13: Hooks como objetos
15. ✅ F14: Vocabulario AST de las reglas
16. ✅ F15: Cierre — ratchet, métrica, backlog de reglas y versión 0.35.0

**All Files Created/Modified:** (desde `5438a1d`, 0.34.2: `src/main` 201 → 305 archivos, 115 nuevos, 13
renombrados, 10 borrados, 131 modificados)
- `model` (+17): valores y contratos de corrida y baseline; `Layout` único dueño de rutas
- `io` (nuevo, 7): archivos, procesos y consola, solo JDK
- `form` (nuevo, 8): un parser de formularios markdown y reglas de campo
- `approval` (nuevo, 4): el guion de `approve` fuera de Maven
- `engine` (+16): `Workspace`, alcance, pasos de la corrida, `RunLog`, testigo partido
- `baseline` (+6): un `Ledger` por forma de llevar la cuenta, `Retention`, `DigestBook`
- `rules` (+12, ~60 reglas adaptadas): `RuleCard`/catálogos, vocabulario AST; ningún hallazgo cambió
- `surface` (+12), `hooks` (+14), `maven` (+10), `report` (+4), `autopsy`, `exemptions`, `project`, `json`
- Tests: `src/test` 43 → 93 archivos; paquete `golden` (corpus congelado y goldens en `src/test/resources/golden`)
- `pom.xml` y `README.md` (0.34.2 → 0.35.0), `doc/CERCO.md` (§5 por fase, §5.5 y entrada 0.35.0 en §7)
- `wiki/plans/`: plan, estado, autopsias por fase, `phase-*-complete.md`, backlog de reglas, este archivo

**Key Functions/Classes Added:**
- Valores: `Key`, `Where`, `Digest`, `Signature`, `ModulePath`, `Exposure`, `Overload`
- Corrida: `Harvest` (`FoundHarvest`, `MeasuredHarvest`), `Ledger` (`CountedLedger`, `CeilingLedger`,
  `SignatureLedger`), `Bookkeeping`, `Retention`, `Scope` (`FullScope`, `PartialScope`), `Pass`
- Composición y motor: `Workspace`, `Signing`, `RunLog` y los pasos `Reading`, `Adoption`, `Ledgering`,
  `ExemptionStep`, `AutopsyDebt`, `SurfaceProposalStep`, `Witnessing`; `DigestBook`, `LooseningRecord`, `Hindsight`
- Reglas: `RuleCard`, `CardedRule`, `RuleCatalog`, `CandidateCatalog`; `Spot`, `Method`, `Call`, `FieldRef`,
  `DeclaredType`, `Accessor`
- Bordes: `Attempt`, `TextFile`, `Subprocess`; `MarkdownForm`, `FieldRule`, `Candidate`; `ApprovalSession`, `Ballot`;
  `MojoContext`, `ScopeChoice`, `BaselineGuard`, `GateVerdict`; `HookGoal`, `ToolUse`, `Writer`; `SealStore`,
  `Adoption`, `SealUpkeep`

**Test Coverage:** 400 tests en `mvn test` (más `StrictSelfMetricTest`, con tag `metrics`, fuera del build por
defecto), all passing ✅. Goldens byte a byte sin cambios en todo el plan; `SelfCheckTest` verde con la vara nueva.

Métrica estricta final (`StrictSelfMetricTest`: tests juzgados, techos 200/20, superficie sellada en `promises`):
**1.475** frente a 1.123 (base medida en F0, `c1215cc`), 1.166 (`e3c7ec0`, tras F2+F3) y 1.064 (anotada por la
investigación en `5438a1d`, antes de los tests de la red). Por regla, base → final (entre paréntesis, la parte en
`src/test`):

| regla | base `c1215cc` | final | lectura |
|---|---|---|---|
| `unpromised-member` | 1.026 (245) | 1.394 (435) | +368: +190 son métodos de test nuevos (la red y los tests de cada fase: 227 → 401 `@Test`); +178 en `main` (781 → 959) son los miembros públicos de los ~115 tipos nuevos, que ninguna interfaz promete porque cerco no diseña por interfaces selladas, más métodos abstractos que la regla cuenta mal (falso positivo, backlog). No son olores agregados |
| `method-length` | 50 (21) | 48 (26) | `main` 29 → 22 |
| `file-length` | 10 (7) | 8 (7) | `main` 3 → 1 (`Project.java`, 220) |
| `plural-name` | 13 (1) | 1 (1) | `main` 12 → 0 (`PLURAL_FROZEN` borrado en F9) |
| `walked-from-outside` | 13 (8) | 15 (9) | `main` 5 → 6; los de `Outcome.notes()` aparecieron porque `RunLog.notes()` volvió "del proyecto" el nombre (ajuste en backlog) |
| `named-by-text` | 2 (1) | 0 | |
| `kept-together` | 5 (5) | 5 (5) | solo tests |
| `no-package-cycles`, `no-cast`, `no-static-method`, `borrowed-mode` | 1 c/u | 1 c/u | el ciclo sale de los tests; los otros tres son de tests |

En `main`, sin `unpromised-member`, los olores bajaron de 51 a 30 (−41 %); el total sube solo por la superficie no
prometida (tipos nuevos) y por los tests, que la métrica juzga.

**Recommendations for Next Steps:**
- Correr `mvn cerco:approve` a mano en `cerco-demo-2` tres veces: sin terminal (tiene que negarse), respondiendo
  "no" y respondiendo "yes": es la única cobertura de `ConsoleBallot`, `LogVoice` y `MojoContext` reales.
- Prueba de campo con 0.35.0 instalado en `zx-lift` y `cerco-demo-2` (`mvn verify` / `cerco:audit`): verificar que
  `git status .cerco/` no muestra diff (ni baseline, ni seal, ni digests, ni `approved`).
- Publicar 0.35.0 (tag y jitpack): decisión del usuario; el pom ya dice 0.35.0 y no hay tag.
- Arreglar en commits aparte, con la decisión a la vista, los bugs del backlog (el agujero `sed -i.bak` del guard ya se arregló en 9de18b8):
  `approve` en un proyecto nunca congelado, `absence-as-state` con campos homónimos, `Evidence.marked` con techos.
- Backlog de reglas (`cerco-oop-refactor-backlog-reglas.md`): medir con `cerco:survey` las de prioridad alta
  (`text-built-format`, `ambient-dependency`, `repeated-catch`, `layer-order`, `constructed-everywhere`,
  `constant-overrides`) y el falso positivo de `unpromised-member` con métodos abstractos y de test; promover
  `dispatch-by-key` y, tras excluir beans de deserialización y borrar sus 3 casos reales, `unused-member`.
- Trinquete siguiente: partir `Reconciler.reconcile`, `Template.text` y `RuleCatalog.first` y bajar el techo de
  método de `SelfCheckTest` a 30.
