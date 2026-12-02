## Phase 8 Complete: Workspace como raíz de composición

`Workspace` arma una sola vez todo lo que el motor necesita a partir del `Layout`; `Engine` deja de prestar sus colaboradores (constructor package-private, sin getters). Ninguna regla toca el disco: `PluralName` recibe sus claves por el puerto `Frozen` y las escrituras del seal pasan a `SealUpkeep`, después de los ledgers.

**Files created/changed:**
- engine: Workspace, Signing (nuevos), Engine, Pass
- model/Frozen (nuevo); surface/SealUpkeep (nuevo); baseline/BaselineStore (implementa Frozen)
- rules: RuleCatalog (sin Layout/Path), PluralName, SealedSurface
- maven: AbstractCercoMojo (workspace() perezoso), ApproveMojo, AuditMojo, CheckMojo, ExplainMojo, QuickMojo; doc/CERCO.md

**Functions created/changed:**
- Workspace.engine/rules/store/signing/autopsies/witness/seal/proposal/frozen/modelsByRule; Signing.load/approve/configDigest; SealUpkeep.offered/keep; Frozen.keysOf

**Tests created/changed:**
- WorkspaceTest (3), SealUpkeepTest (3), BaselineStoreTest (+1), SealedSurfaceTest.theRunsOfASealedProjectWriteTheSameFilesTheyAlwaysDid (caracterización escrita antes del cambio); ~10 tests recableados; 359 tests en verde, goldens sin cambios

**Desvíos y deuda:** los getters del service locator se mudaron a `Workspace` (los mojos los piden porque Maven los instancia) → F12 los reduce; `SealUpkeep` guarda estado entre la cosecha y `keep()` → F9; constructor de `Engine` con 12 parámetros → F9; `plural-name.txt` con marcas de conflicto ahora falla antes (en la visita) — la misma corrida ya fallaba al conciliar; `Witness` es una instancia compartida (inmutable). Métrica 1.357 → 1.378 (+21: accesores públicos de Workspace/Signing/SealUpkeep, el constructor largo y un test).

**Review Status:** APPROVED with minor recommendations (diferidas a F9/F12)

**Git Commit Message:**
cerco refactor: Workspace como raíz de composición

- Workspace arma motor, catálogo, firmas, testigo y seal una vez
- Engine sin getters de colaboradores; constructor de paquete
- las reglas no tocan el disco: puerto Frozen y SealUpkeep
