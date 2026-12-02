## Phase 0-1 Complete: Red de seguridad (goldens)

Se congeló todo el comportamiento observable de cerco antes de refactorizar: hallazgos de cada regla sobre un corpus fijo, metadata de las 60 reglas, salida de explain, formatos en disco, reportes, un escenario completo del motor y el guion de aprobación. Única extracción en producción: `ExplainText`, movida tal cual desde `ExplainMojo`.

**Files created/changed:**
- src/main/java/com/fpetrola/cerco/report/ExplainText.java (nuevo)
- src/main/java/com/fpetrola/cerco/maven/ExplainMojo.java
- pom.xml (surefire excludedGroups=metrics)
- doc/CERCO.md
- src/test/java/com/fpetrola/cerco/golden/* (nuevo paquete)
- src/test/resources/golden/* (goldens + corpus: cerco en 5438a1d, 116 casos de olor, seal fijo)
- wiki/plans/cerco-oop-refactor-autopsias.md

**Functions created/changed:**
- ExplainText.render(Rules, BaselineStore)
- Golden, GoldenRun, GoldenCorpus, CorpusUnit, TreeText (helpers de test)

**Tests created/changed:**
- RuleFindingsGoldenTest (findings-default/strict), RuleCardGoldenTest, ExplainTextGoldenTest, GoldenCoverageTest, GoldenTest, GoldenCorpusTest
- DiskFormatsGoldenTest (6), ReportGoldenTest (3), EngineScenarioGoldenTest, ApprovalScriptGoldenTest (3), TreeTextTest
- StrictSelfMetricTest (@Tag metrics, fuera del build por defecto): métrica base 1.123

**Review Status:** APPROVED with minor recommendations (golden de problemas de Witness antes de F9; límites de exención untilVersion/budget/vencida antes de F5-F6; propuesta incompleta en aprobación antes de F12).

**Git Commit Message:**
cerco refactor: red de seguridad de goldens

- goldens de hallazgos por regla sobre corpus congelado y metadata
- goldens byte a byte de baseline, seal, aprobación y autopsias
- goldens de reportes, escenario del motor y guion de aprobación
- ExplainText extraído de ExplainMojo sin cambiar la salida
