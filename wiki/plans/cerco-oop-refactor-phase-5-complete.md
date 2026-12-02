## Phase 5 Complete: Ledger polimórfico

Cada regla elige su `Ledger` (contado, con techo o solo firmado) por despacho doble; el motor reconcilia y congela todas las reglas por un único camino. Se fueron el puente Keeper/Kept, los pares duplicados de lectura/escritura del baseline y la comparación por id de SealedSurface; `baseline` ya no importa `rules`.

**Files created/changed:**
- model: Ledger, LedgerShelf, Bookkeeping (Counted/Ceilinged/SignedOnly), Narrowing, Retention (nuevos); Harvest, FoundHarvest, MeasuredHarvest, Settled; borrados Bookkeeper y FrozenCount
- baseline: CountedLedger, CeilingLedger, SignatureLedger (nuevos), BaselineStore (implementa LedgerShelf), Reconciler/CeilingReconciler/Reconciliation package-private
- rules: Rule.bookkeeping/ledgerIn, BudgetRule, PackageCycles, SealedSurface, RuleCatalog.baselined/explained(LedgerShelf)
- engine: Engine (369→239 líneas), Pass (cosecha una vez), Survey, Tally; autopsy/Evidence; report/ExplainText; doc/CERCO.md

**Functions created/changed:**
- Ledger.freeze/reconcile/frozenCount/adopted/keeps; Pass.settle/freeze/tell; Retention.entry

**Tests created/changed:**
- LedgerTest, BookkeepingTest, RetentionTest, PassTest.eachRuleIsHarvestedOnce; 323 tests en verde, goldens sin cambios; métrica 1.260 → 1.279

**Desvíos aceptados:** Retention en model (usa Files.exists; revisar en F6); sin CeilingTable; solved por callback; Harvest.measures() vacío para FoundHarvest. Deuda: Survey calcula digests que no usa; Evidence.marked solo mira hallazgos contados.

**Review Status:** APPROVED with minor recommendations (aplicadas: keeps(), constructores package-private, comentario de orden del catálogo)

**Git Commit Message:**
cerco refactor: Ledger polimórfico

- cada regla elige su ledger: contado, con techo o solo firmado
- el motor reconcilia y congela todas las reglas por un camino
- fuera Keeper/Kept y los pares duplicados del baseline
