## Phase 2 Complete: el mojo escribe el .txt y en modo hook falla con el resumen

`ReportFiles` escribe en cada corrida el JSON y el texto completo en `target/cerco/`; `GateVerdict` renderiza una sola vez y, bajo el hook, la falla de Maven es la línea de `Summary`. La consola humana y el mensaje de falla fuera del hook no cambian.

**Files created/changed:**
- src/main/java/com/fpetrola/cerco/report/ReportFiles.java (nuevo), GateVerdict.java
- src/main/java/com/fpetrola/cerco/maven/AbstractCercoMojo.java

**Functions created/changed:**
- ReportFiles.write, ReportFiles.where; GateVerdict.told, GateVerdict.refusal

**Tests created/changed:**
- ReportFilesTest (2), GateVerdictTest (nuevo greenAndRedLeaveTheTextBesideTheJson; aNewFindingIsRedEvenForAHook espera el resumen)

**Pendiente:** la verificación manual (`mvn install` + `cerco:check` en un proyecto rojo, con y sin `-Dcerco.hook=true`) se hace en la prueba de punta a punta de F5, cuando el lado del hook esté integrado. Para F3: codificación del "—" en la salida de Maven y líneas `-rf :X` del reactor multi-módulo.

**Review Status:** APPROVED with minor recommendations

**Git Commit Message:**
feature: el reporte queda en target/cerco y el hook falla con una línea
