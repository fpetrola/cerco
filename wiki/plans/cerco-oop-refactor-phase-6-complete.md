## Phase 6 Complete: Scope polimórfico y Retention

El booleano `full`/`fullScope` que atravesaba motor, retención, firmas, testigo y exenciones se reemplaza por `FullScope`/`PartialScope` (interfaz sellada) que deciden cada paso; `Retention` es interfaz con implementaciones en `baseline`, así `model` no toca el disco; `Signed.releases` ya no fabrica un `Finding`.

**Files created/changed:**
- engine: Scope (sellado), FullScope, PartialScope (nuevos), Engine (232→197 líneas), Signed, Witness (fixedInWhole/fixedInPart)
- model/Retention (interfaz); baseline: FullRetention, PartialRetention (nuevos)
- exemptions: Unused (STALE/UNSEEN, nuevo), Exempting, Exemption.covers
- maven: CheckMojo, QuickMojo, AbstractCercoMojo; doc/CERCO.md

**Functions created/changed:**
- Scope.rulesOf/adopted/retention/recalled/learnt/fixedInCode/witness/propose/unused; Exemption.covers(rule, file)

**Tests created/changed:**
- ScopeTest (3), RetentionTest (movido a baseline, ambas implementaciones), ExemptingTest (+1); 347 tests en verde, goldens sin cambios; métrica 1.334 → 1.330

**Notas para F8/F9:** los métodos de `Scope` solo usables desde `engine` podrían ir a una interfaz package-private; `Witness.fixed(…, false, false)` (relleno literal) podría ser un valor; `retention(released, root)` con un argumento ignorado por implementación.

**Review Status:** APPROVED with minor recommendations

**Git Commit Message:**
cerco refactor: Scope polimórfico

- FullScope y PartialScope reemplazan el booleano full
- Retention es interfaz; la lectura de disco vive en baseline
- Signed.releases sin Finding falso; Unused decide problema o nota
