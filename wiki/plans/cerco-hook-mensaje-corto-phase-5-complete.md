## Phase 5 Complete: docs y prueba de punta a punta

`doc/CERCO.md` (§2, §4.2, §5.4, §7, §11) y el README describen la línea para la persona, el reporte para el agente y el archivo `target/cerco/<label>.txt`. La prueba de punta a punta corrió los hooks tal como se instalan, sobre una copia de cerco-demo-2 con 0.35.0: quick y audit salen con 0 y JSON con la forma acordada, el reporte grande se corta a 9.418 caracteres con pie, el Stop repetido es una línea, `cerco:check` a mano no cambió y un `MAVEN_OPTS` hostil no cuelga el hook.

**Files created/changed:**
- doc/CERCO.md, README.md
- wiki/plans/cerco-hook-mensaje-corto-phase-5-evidence.md

**Pendiente del usuario:** chequeo visual de 5 minutos en una sesión interactiva (checklist en el archivo de evidencia).

**Review Status:** APPROVED (fase de documentación; evidencia verificada por el conductor)

**Git Commit Message:**
docs: el hook muestra una línea y el reporte queda en target/cerco
