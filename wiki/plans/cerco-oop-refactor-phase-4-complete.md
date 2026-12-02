## Phase 4 Complete: Protocolo de corrida único (Harvest)

Cada regla corre de una sola forma y devuelve un `Harvest` que sabe reconciliarse y congelarse (doble despacho con `Bookkeeper`); desaparecen `asBudget()`, `Measuring`, `FileRule` y las 7 clases anónimas de corrida. `baseline` deja de depender de `rules`.

**Files created/changed:**
- model: Harvest, FoundHarvest, MeasuredHarvest, Bookkeeper, Settled, FrozenCount (nuevos)
- rules: Rule, Inspection, BudgetRule, FileLength, MethodLength, Unparseable, SealedSurface, GatheringRule, PackageCycles, SetFromOutside, CollectingRun (nuevo), 23 reglas pasan de FileRule a FoundInPlaceRule; borrados FileRule y Measuring
- engine: Pass (reemplaza Runs), Engine (+Keeper temporal), Survey, Tally
- baseline: CeilingReconciler, Reconciliation, BaselineStore (implementa FrozenCount)
- report/ExplainText; doc/CERCO.md

**Functions created/changed:**
- Harvest.findings/settleWith/freezeWith; Rule.frozenIn(FrozenCount); Pass.harvest/sawEveryFile/leaveFor; Tally.add(Settled)

**Tests created/changed:**
- HarvestTest, CollectingRunTest, PassTest, SurveyGoldenTest (+ golden survey-corpus.txt generado sobre el código viejo); WholeProjectTrial reemplaza Rule.inspect en los tests
- 273 tests en verde, goldens sin cambios; métrica estricta 1.166 → 1.193

**Deuda pasada a F5:** quitar Engine.Keeper/Kept del camino de freeze; la identidad de la regla en el Ledger; 8 walked-from-outside nuevos (`pass.harvest(rule).findings()` en Engine/Survey); Survey calcula digests que no usa; Pass.harvest re-ejecuta conclude en cada llamada.

**Review Status:** APPROVED with minor recommendations

**Git Commit Message:**
cerco refactor: un solo protocolo de corrida (Harvest)

- las reglas devuelven un Harvest que se reconcilia y congela solo
- fuera asBudget, Measuring, FileRule y las corridas anónimas
- Pass reemplaza a Runs y Survey lo reusa
- baseline ya no depende de rules
