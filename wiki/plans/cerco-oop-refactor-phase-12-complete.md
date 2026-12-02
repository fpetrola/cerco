## Phase 12 Complete: Borde Maven — ApprovalSession y mojos como plantilla

La aprobación sale de Maven: `ApprovalSession` (con `Ballot`, `Clock` y aprobador inyectados) hace el guion que antes vivía en `ApproveMojo`, y el golden de aprobación ejercita la clase real. Los mojos son una plantilla delgada sobre `MojoContext`, `ScopeChoice`, `BaselineGuard` y `GateVerdict`; `maven` ya no depende de `hooks`.

**Files created/changed:**
- approval (nuevo paquete): ApprovalSession, Ballot, ApprovalRefused
- report: GateVerdict, Voice, BacklogText (nuevos), ExplainText, ConsoleReport; engine: CatalogReading (nuevo), Workspace (sin store()/seal(); explained/droppedFromSeal), Signing.configuration, Outcome.noted
- maven: MojoContext, Once, ScopeChoice, ModuleRoots, BaselineGuard, ReportGoal, ConsoleBallot, LogVoice, ChangeLookup (nuevos); AbstractCercoMojo (216→164), ApproveMojo, AuditMojo, CheckMojo, QuickMojo, ExplainMojo, AutopsiesMojo, SurveyMojo, InstallHooksMojo
- doc/CERCO.md

**Tests created/changed:**
- golden approval/incomplete.txt (generado antes de mover nada); ApprovalSessionTest, GateVerdictTest, BacklogTextTest, ScopeChoiceTest, MojoContextTest, BaselineGuardTest, ChangeLookupTest; 409 tests en verde, goldens existentes sin cambios; métrica 1.448 → 1.474 (walked-from-outside 23→15, method-length 51→48, file-length 10→8)

**Pendiente para el usuario:** correr `mvn cerco:approve` a mano en cerco-demo-2 (sin terminal, respondiendo "no", respondiendo "yes"): es la única cobertura de ConsoleBallot/LogVoice/MojoContext reales.

**Desvíos y deuda:** sin `ApprovalHint` (las menciones a `mvn cerco:approve` son frases distintas); `InstallHooksMojo` todavía arma los HookSpec; `Workspace` mantiene 6 accesores que usan ApprovalSession y el gate; bug preexistente: `approve` en un proyecto nunca congelado revienta (`BaselineStore.unfreeze` sobre `frozen` vacío).

**Review Status:** APPROVED with minor recommendations (aplicadas: scope perezoso, versión leída al armar el Workspace)

**Git Commit Message:**
cerco refactor: aprobación fuera de Maven y mojos delgados

- ApprovalSession con Ballot y Clock: el golden usa el código real
- MojoContext, ScopeChoice, BaselineGuard y GateVerdict
- maven deja de depender de hooks; Workspace sin store ni seal
