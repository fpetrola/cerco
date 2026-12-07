# Estado: gramática OOP, primer paso

- **Current Phase**: Implementation (noche autónoma; el usuario delegó las aprobaciones)
- **Plan Phases**: F0–F2 en curso, de 13 (F0–F12)
- **Last Action**: plan aprobado por Dodo con las recomendaciones del plan
- **Next Action**: F0–F2 con mad-hatter, revisión con queen-of-hearts

Decisiones tomadas por Dodo sobre los puntos abiertos del plan (revisables por el usuario):
1. Corpus Java de referencia: no hay uno bueno. F10 mide prevalencia en cerco, chuin y guia y compara contra
   las cifras de REFERENCIA de Smalltalk (s2), no contra proyectos Java.
2. `no-static-method`: no se endurece en este paso (recomendación del plan).
3. `AbstractCercoMojo`: lista explícita de techos propios en `SelfCheckTest`.
4. Override vacío sobre método de interfaz: deja de ser hallazgo (letra de la gramática).
5. Goldens: Dodo aprueba en la etapa A si solo agregan o solo quitan; el usuario en F12.
- Sin push: los documentos citan código de guia.

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| F0 | Línea de base verde y chequeos previos | 🔄 En curso |
| F1 | Índice con forma del cuerpo y `Project.inherited` | 🔄 En curso |
| F2 | Paquete `measure/` con definiciones únicas | 🔄 En curso |
| F3 | Seis techos nuevos como candidatas | ⬜ Pendiente |
| F4 | Espejo en `survey` | ⬜ Pendiente |
| F5 | `overridden-to-nothing` contra el padre + `refused-in-the-root` | ⬜ Pendiente |
| F6 | `optional-asked`, `optional-to-null`, `sentinel-returned` | ⬜ Pendiente |
| F7 | `method-ignores-its-object` + `state-without-behaviour` | ⬜ Pendiente |
| F8 | Retirar `middle-man` | ⬜ Pendiente |
| F9 | Ajustes de `kept-by-index` y `no-static-method` | ⬜ Pendiente |
| F10 | Sondeo y fichas (pausa: el usuario decide) | ⬜ Pendiente |
| F11 | cerco cumple las reglas a adoptar | ⬜ Pendiente |
| F12 | Paso al catálogo activo | ⬜ Pendiente |
