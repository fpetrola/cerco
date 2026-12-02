## Phase 10 Complete: Formularios markdown y Candidate

Un solo parser de formularios markdown (paquete `form`, solo JDK) con reglas de campo componibles; la línea de regla candidata de una autopsia se lee una sola vez como `Candidate` sellado; `Proposal` separa archivo y formulario; la validación de exenciones deja el out-param.

**Files created/changed:**
- form (nuevo): MarkdownForm, Section, FieldRule, AtLeast, PlacesExist, NoneWithReason, OneOf, package-info
- autopsy: Candidate (sellado: Proposed/CoveredBy/None/SameAs/Unstated), Evidence, Form, FormCheck, Backlog, Template; renombres Autopsies→AutopsyDesk, References→ReferenceIndex, Ledger→OwedLedger
- surface: ProposalForm (nuevo), Proposal
- exemptions: EntryCheck (nuevo), ExemptionEntry
- engine/Engine, maven/ApproveMojo (renombre y una línea), doc/CERCO.md

**Functions created/changed:**
- MarkdownForm.parse/title/body/withoutGuidance/with; Section.render/guidedBy; FieldRule.admits/asks/problems/or
- Candidate.parse; variantes check/proposes/declines

**Tests created/changed:**
- MarkdownFormTest, FieldRuleTest, CandidateTest, ExemptionsFileTest (mensajes en orden; rule vacío), ArchitectureTest (form solo JDK)
- 303 tests en verde, goldens sin cambios, PLURAL_FROZEN −2

**Cambio de comportamiento deliberado:** `category:` vacío en exemptions.yaml ahora da mensaje en vez de NPE.

**Review Status:** APPROVED (tras revisión: NPE con rule vacío, ArchitectureTest, retoques)

**Git Commit Message:**
cerco refactor: formularios markdown y Candidate

- paquete form: un parser de secciones y reglas de campo
- Candidate sellado en lugar del mapa de prefijos
- ProposalForm y EntryCheck separan forma, archivo y validación
