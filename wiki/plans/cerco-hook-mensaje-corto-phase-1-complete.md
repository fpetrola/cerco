## Phase 1 Complete: Layout.text y Summary de una línea

`Layout` sabe dónde va el reporte de texto (`target/cerco/<label>.txt`) y cómo nombrarlo relativo a la raíz; `report/Summary` resume un `Outcome` en una sola línea en inglés, sin partes en cero y con a lo sumo 4 reglas.

**Files created/changed:**
- src/main/java/com/fpetrola/cerco/model/Layout.java
- src/main/java/com/fpetrola/cerco/report/Summary.java (nuevo)
- src/test/resources/golden/reports/summary.txt (nuevo)

**Functions created/changed:**
- Layout.text, Layout.fromRoot; Summary.line

**Tests created/changed:**
- LayoutTest (2), SummaryTest (5), ReportGoldenTest.theSummaryLineOfEachKindOfOutcome

**Review Status:** APPROVED

**Git Commit Message:**
feature: resumen de una línea del gate
