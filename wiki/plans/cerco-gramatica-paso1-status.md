# Estado: gramática OOP, primer paso

- **Current Phase**: cierre de la adopción 0.37.0; el paso 2 tiene plan aprobado (`cerco-gramatica-paso2-plan.md`)
- **Plan Phases**: F0–F10 hechas, de 13
- **Last Action**: informe de F10 corregido tras la revisión (`cerco-gramatica-paso1-f10-resultados.md`); 0.36.0 instalada en ~/.m2, sin push
- **Next Action**: re-revisión de 0.37.0; después implementar el paso 2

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
| F4 | Espejo en `survey` | ✅ Aprobada (5531fb1) |
| F5 | `overridden-to-nothing` contra el padre + `refused-in-the-root` | ✅ Aprobada (328400d); goldens mixtos justificados |
| F6 | `optional-asked`, `optional-to-null`, `sentinel-returned` | ✅ Aprobada (bea4614) |
| F7 | `method-ignores-its-object` + `state-without-behaviour` | ✅ Aprobada (e564196) |
| F8 | Retirar `middle-man` | ✅ Aprobada (1f8fa60) |
| F9 | Ajustes de `kept-by-index` y `no-static-method` | ✅ Aprobada (055d930, df84d4e + fix 783d9e4) |
| F10 | Sondeo y fichas (pausa: el usuario decide) | ✅ Hecho; el usuario decidió adoptar con techos 4/5/3 y dejar candidatas sentinel-returned y method-ignores-its-object |
| F11 | cerco cumple las reglas a adoptar | ✅ cerco con trinquete propio (selfcheck/frozen.txt, 50 líneas) en vez de arreglar a mano (adbaff3, 57d2b9a) |
| F12 | Paso al catálogo activo | 🔄 Adoptadas once reglas en 0.37.0 (c48e1a7, adbaff3, 46b4896, 5e279fd); re-revisión en curso |

## Deudas anotadas por la revisión

- Condición de F12: test de motor que congele un techo `Ceilinged` de proyecto (`type-methods`), corrida parcial no
  lo toca, completa lo baja (F3 paso 3 sin hacer).
- Para F10: `sentinel-returned` con `compare*`/overrides de contrato ajeno; `optional-asked` junta nombres de todo el
  archivo; clave de `optional-to-null` repetida con dos sitios en un método; `TypeCeiling` con clases locales homónimas.

## Bloqueante para el usuario

- **Firma pendiente** en `SelfCheckTest.SIGNED`: `AbstractCercoMojo` bajo `type-fields` (16 campos `@Parameter`,
  superficie de configuración del mojo). El valor dice "PENDING SIGNATURE"; lo reemplaza el usuario a mano en un
  commit propio.
