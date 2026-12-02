## Phase 9 Complete: Engine como pasos y Witness partido

`Engine.run` es una secuencia de pasos con nombre (Reading, Adoption, Ledgering, ExemptionStep, AutopsyDebt, SurfaceProposalStep, Witnessing) y un `RunLog` tipado reemplaza las listas `notes`/`problems`; `Witness` se parte en `DigestBook`, `LooseningRecord` y `Hindsight`. `PLURAL_FROZEN` quedó vacío.

**Files created/changed:**
- engine: RunLog, Adoption, Reading, Ledgering, ExemptionStep, AutopsyDebt, SurfaceProposalStep, Witnessing, LooseningRecord, Hindsight (nuevos); Digests→DigestSheet; Engine (170→57 líneas), Witness, Scope (clase abstracta sellada), FullScope, PartialScope, Pass, Tally, Signed, Workspace
- baseline: DigestBook (nuevo), BaselineStore; model: Aftermath (nuevo), Harvest, FoundHarvest
- rules/SealedSurface, surface/SealUpkeep (sin estado); doc/CERCO.md

**Tests created/changed:**
- RunLogTest, AdoptionTest, SurfaceProposalStepTest, AutopsyDebtTest, ExemptionStepTest, LooseningRecordTest, WitnessingTest, DigestBookTest, PassTest (+1); SelfCheckTest sin PLURAL_FROZEN; 385 tests en verde, goldens sin cambios

**Desvíos y notas:** DigestBook no usa KeyValueFile (escribiría formato Properties y rompería el formato en disco); DigestBook vive en baseline para evitar ciclo; métrica 1.378 → 1.448: +13 por Scope abstracto (unpromised-member cuenta métodos abstractos como no prometidos: candidato a falso positivo para F15), +5 walked-from-outside sobre `Outcome.notes()` preexistentes (diferido a F12/F15), resto métodos de test y pasos nuevos. Arreglo menor: Survey ya no deja ofertas pendientes en SealUpkeep. Pendiente: `Ledgering.freeze` relee archivos por su cuenta; `retention(released, root)` con argumento ignorado; getters de Workspace (F12).

**Review Status:** APPROVED with minor recommendations

**Git Commit Message:**
cerco refactor: Engine como pasos y Witness partido

- el run es una lista de pasos con nombre y un RunLog tipado
- Witness se parte en DigestBook, LooseningRecord y Hindsight
- SealUpkeep sin estado: el efecto viaja en la cosecha
- Digests pasa a DigestSheet; no quedan plurales congelados
