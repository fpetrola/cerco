## Phase 11 Complete: Superficie con tipos

La superficie sellada deja de pasar strings y booleanos: firmas (`Signature`), módulos (`ModulePath`), exposición (`MemberKind`/`Exposure`), tipos de declaración (`TypeKind`) y líneas del seal (`SealLine`) son tipos; `Seal` se parte en almacenamiento, log de descartes y `Adoption` explícita en lugar del flag mutable.

**Files created/changed:**
- surface: Signature (reemplaza Named), ModulePath, MemberKind, Exposure, TypeKind, SealLine, YamlScalar, SealStore, DroppedLog, Adoption (nuevos); Member, Reach, Hint, Offered, Seal, SealFile, Proposal/ProposalForm; Surfaces→SurfaceMap
- rules/SealedSurface, rules/UnpromisedMember (internos), engine/Survey, doc/CERCO.md

**Functions created/changed:**
- Signature.namedIn/says/...; ModulePath.ROOT/ofFile/shown; Exposure.within(Reach); Seal.adoption(); Member.declaredAs/finding

**Tests created/changed:**
- SignatureTest (incl. caso negativo de constructor genérico), ModulePathTest, ExposureTest, SealFileTest (+3), SurfaceMapTest; goldens sin cambios; PLURAL_FROZEN −1; métrica 1.260 → 1.314 (unpromised-member)

**Cambio visible (changelog 0.35.0):** el cotejo de que un test nombra un constructor genérico (`<K, V>`) en la propuesta de superficie es más estricto.

**Pendiente:** centinela `""` de módulo raíz en Survey/Surveyed/Location (F8/F9).

**Review Status:** APPROVED (tras revisión: visibilidad, renombre Module→ModulePath, test negativo)

**Git Commit Message:**
cerco refactor: superficie con tipos

- Signature, ModulePath, Exposure y TypeKind en lugar de strings y flags
- Seal partido: SealStore, DroppedLog y Adoption explícita
- Surfaces pasa a SurfaceMap
