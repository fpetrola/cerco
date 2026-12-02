# cerco-oop-refactor — estado

- **Current Phase**: Implementation
- **Plan Phases**: 14 de 16 completas (F0–F15)
- **Last Action**: plan escrito (`cerco-oop-refactor-plan.md`) y aprobado por Dodo con autorización del usuario ("usa tu criterio para aprobar cada fase y decisión, hacé commit cuando necesites")
- **Next Action**: F12 (ApprovalSession y mojos), luego F15

## Decisiones tomadas (Dodo, por delegación del usuario 2026-12-02)

- (a) Regex de setter/getter/field: NO unificar; F14 las nombra como variantes de `Accessor` sin cambiar hallazgos. Unificar queda en backlog.
- (b) Mensajes visibles: sin cambios, byte a byte.
- (c) Versión: sin bump por fase; commits `cerco refactor: …` en español; bump a 0.35.0 en F15, sin tag (publicar queda para el usuario).
- (d) Ratchet final: F15 mide; se adopta solo lo que quede en verde sin congelar deuda nueva; el resto se propone.
- (e) Paquetes nuevos `io`, `approval`, `form`: sí.
- (f) Corpus golden como test permanente: sí.
- (g) Renombrar clases plurales de reglas (ids sin cambio): sí.
- (h) Promover `dispatch-by-key`/`unused-member`: backlog.
- Chequeos manuales del plan (corridas en zx-lift/cerco-demo-2 en F5/F8/F12, `mvn cerco:approve` real en F12): quedan pendientes para el usuario.

## Notas

- Métrica estricta base (StrictSelfMetricTest): 1.123.
- Pendiente de golden: propuesta incompleta en aprobación (antes de F12). Witness y límites de exención ya fijados en F3.
- Métrica estricta (medida real): base e3c7ec0 = 1.166; tras F4 = 1.193. Sube por unpromised-member (cuenta métodos de test nuevos y miembros públicos nuevos); se evalúa en F15.
- Deuda para F5 (revisión F4): quitar Engine.Keeper/Kept del freeze, identidad de regla en el Ledger, 8 walked-from-outside (`pass.harvest(rule).findings()`), digests innecesarios en Survey, Pass.harvest re-ejecuta conclude.
- Agujero del guard (preexistente, hallado en F13): `sed -i.bak … .cerco/sealed/...` no se ve como edición in situ y pasa el guard. Se mantiene igual en el refactor; Dodo planea arreglarlo como commit aparte al final (cambia decisiones del guard).
- Para el changelog de 0.35.0: (1) F10: `category:` vacío en exemptions.yaml da mensaje en vez de NPE; (2) F11: el chequeo de que un test nombra un constructor genérico (`<K, V>`) en la propuesta de superficie es más estricto (antes cualquier `new X(` lo satisfacía); (3) F2: RefilteredByType ya no corta el detalle si la expresión tiene `|`.
- Bug fijado sin arreglar: absence-as-state revienta con dos campos homónimos (Collectors.toMap sin merge).

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| F0 | Red A: golden de hallazgos y metadata | ✅ Aprobada y commiteada |
| F1 | Red B: golden de formatos, reportes, motor, aprobación | ✅ Aprobada y commiteada |
| F2 | Valores Key/Where/Finding/Measure | ✅ Aprobada y commiteada |
| F3 | IO y Layout dueño único | ✅ Aprobada y commiteada |
| F4 | Protocolo de corrida único (Harvest) | ✅ Aprobada y commiteada |
| F5 | Ledger polimórfico | ✅ Aprobada y commiteada |
| F6 | Scope polimórfico | ✅ Aprobada y commiteada |
| F7 | RuleCard y catálogos | ✅ Aprobada y commiteada |
| F8 | Workspace raíz de composición | ✅ Aprobada y commiteada |
| F9 | Engine como pasos, Witness partido | ✅ Aprobada y commiteada |
| F10 | MarkdownForm, FieldRule, Candidate | ✅ Aprobada y commiteada |
| F11 | Superficie tipada | ✅ Aprobada y commiteada |
| F12 | ApprovalSession y mojos como plantilla | ⬜ Pendiente |
| F13 | Hooks como objetos | ✅ Aprobada y commiteada |
| F14 | Vocabulario AST | ✅ Aprobada y commiteada |
| F15 | Cierre: plurales, ratchet, backlog | ⬜ Pendiente |
