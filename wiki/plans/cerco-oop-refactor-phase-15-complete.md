## Phase 15 Complete: Cierre — ratchet, backlog de reglas y 0.35.0

Versión 0.35.0 (sin tag), `SelfCheckTest` con la vara más alta que hoy queda en verde sin congelar nada (archivo ≤ 300, método ≤ 35, candidata `dispatch-by-key`), backlog de 31 reglas candidatas deduplicadas desde las autopsias y la métrica final explicada por regla.

**Files created/changed:**
- pom.xml, README.md (0.35.0); doc/CERCO.md (§5.1, §5.5, §7 entrada 0.35.0)
- src/test/java/com/fpetrola/cerco/rules/SelfCheckTest.java
- wiki/plans/cerco-oop-refactor-backlog-reglas.md, wiki/plans/cerco-oop-refactor-complete.md

**Tests created/changed:**
- SelfCheckTest.theGateObeysItsOwnRules (ratchet), SelfCheckTest.theCandidatesItHoldsAreStillCandidates; suite completa en verde, goldens sin cambios

**Ratchet propuesto (no adoptado):** método ≤ 30 (3 métodos a partir), unused-member (3 reales + 8 falsos positivos de SnakeYAML), includeTests (30), sealedSurface (~1.000 unpromised-member).

**Review Status:** APPROVED (fase de riesgo bajo; verificada por el conductor: tests, goldens, diff)

**Git Commit Message:**
chore: cerco 0.35.0, vara propia más alta y backlog

- SelfCheckTest: archivo ≤ 300, método ≤ 35 y dispatch-by-key
- backlog de reglas candidatas desde las autopsias del refactor
- entrada 0.35.0 en la historia de CERCO.md
