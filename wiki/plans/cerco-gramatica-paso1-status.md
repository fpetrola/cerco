# Estado: gramática OOP, primer paso

- **Current Phase**: Implementation (noche autónoma; el usuario delegó las aprobaciones)
- **Plan Phases**: F0–F3, F5, F6 aprobadas; F4, F7–F9 en curso
- **Last Action**: revisión APPROVED de fix F2, F3, F5, F6; rama F5/F6 integrada por fast-forward
- **Next Action**: F4, F7, F8, F9 con mad-hatter; después revisión y F10 (pausa para el usuario)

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
| F0 | Línea de base verde y chequeos previos | ✅ Aprobada (10c4bde) |
| F1 | Índice con forma del cuerpo y `Project.inherited` | ✅ Aprobada (a29b0dc) |
| F2 | Paquete `measure/` con definiciones únicas | ✅ Aprobada (0081623 + fix deb9696) |
| F3 | Seis techos nuevos como candidatas | ✅ Aprobada (dfbc8e0) |
| F4 | Espejo en `survey` | 🔄 En curso |
| F5 | `overridden-to-nothing` contra el padre + `refused-in-the-root` | ✅ Aprobada (328400d); goldens mixtos justificados |
| F6 | `optional-asked`, `optional-to-null`, `sentinel-returned` | ✅ Aprobada (bea4614) |
| F7 | `method-ignores-its-object` + `state-without-behaviour` | 🔄 En curso |
| F8 | Retirar `middle-man` | 🔄 En curso |
| F9 | Ajustes de `kept-by-index` y `no-static-method` | 🔄 En curso |
| F10 | Sondeo y fichas (pausa: el usuario decide) | ⬜ Pendiente |
| F11 | cerco cumple las reglas a adoptar | ⬜ Pendiente |
| F12 | Paso al catálogo activo | ⬜ Pendiente |

## Deudas anotadas por la revisión

- Condición de F12: test de motor que congele un techo `Ceilinged` de proyecto (`type-methods`), corrida parcial no
  lo toca, completa lo baja (F3 paso 3 sin hacer).
- Para F10: `sentinel-returned` con `compare*`/overrides de contrato ajeno; `optional-asked` junta nombres de todo el
  archivo; clave de `optional-to-null` repetida con dos sitios en un método; `TypeCeiling` con clases locales homónimas.
