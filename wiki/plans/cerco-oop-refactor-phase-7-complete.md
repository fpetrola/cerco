## Phase 7 Complete: Metadata de reglas como dato (RuleCard) y catálogos

La metadata de cada regla (id, principio, descripción, remedio, diagnóstico) es un dato inmutable `RuleCard` en lugar de 292 métodos sobreescritos en 62 clases; `Rules` pasa a `RuleCatalog` con catálogo de candidatas aparte.

**Files created/changed:**
- rules: RuleCard, CardedRule, RuleCatalog (ex Rules), CandidateCatalog (nuevos); Rule, Diagnosis, GatheringRule y familia, DecisionRule, TypeTestRule; ~60 reglas con `CARD`; renombres ClonedMethods→ClonedMethod, StaticFilledByInstances→StaticFilledByInstance (ids iguales)
- engine (Engine, Witness, Scope), maven/SurveyMojo, report (ExplainText, ConsoleReport), doc/CERCO.md

**Functions created/changed:**
- RuleCard.explained/told/answers/settle/diagnosed; Rule.card(); RuleCatalog.baselined/cards/explained; Diagnosis.suspects

**Tests created/changed:**
- RuleCardTest (7), RuleCatalogTest (4); GoldenRun.active usado por StrictSelfMetricTest
- 314 tests en verde tras rebase; goldens sin cambios; PLURAL_FROZEN −3

**Desvíos aceptados:** rules/ bajó 754 líneas netas (plan pedía ≥800) por los constructores explícitos `super(CARD)`; base nueva `CardedRule` para no clonar `card()` 60 veces; `cards()` falla si hay ids repetidos (antes ganaba el último).

**Review Status:** APPROVED with minor recommendations (aplicadas)

**Git Commit Message:**
cerco refactor: metadata de reglas como dato

- RuleCard reemplaza 292 métodos de metadata sobreescritos
- RuleCatalog y CandidateCatalog en lugar de Rules
- tres nombres plurales de reglas pasan a singular
