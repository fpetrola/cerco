## Plan Complete: el hook de cerco muestra una línea y el reporte va al agente

Cuando el hook de cerco encuentra un rojo, la persona ya no ve el reporte entero inundando el chat: ve una sola línea con la cuenta de hallazgos, las reglas y la ruta del reporte completo en `target/cerco/<label>.txt`. El agente sigue recibiendo el reporte completo por un canal que solo llega al modelo (`additionalContext`), cortado a 9.500 caracteres con pie si hace falta, así que arregla igual que antes. El Stop sigue bloqueando, con un motivo de una línea, y el mismo rojo repetido es una línea.

**Phases Completed:** 6 of 6
1. ✅ F0: Experimento de canales de hooks de Claude Code
2. ✅ F1: Layout.text y Summary de una línea
3. ✅ F2: El mojo escribe el .txt; en modo hook falla con el resumen
4. ✅ F3: Piezas del hook (verdict, GateRun, HookReply, Excerpt)
5. ✅ F4: Quick y Audit responden JSON y salen con 0
6. ✅ F5: Docs y prueba de punta a punta

**All Files Created/Modified:**
- model/Layout; report/Summary, ReportFiles, GateVerdict; maven/AbstractCercoMojo
- hooks/MavenOutput, MavenRun, GateRun, HookReply, Excerpt, QuickGoal, AuditGoal, HookMain; json/JsonObjectText
- golden reports/summary.txt; doc/CERCO.md, README.md

**Key Functions/Classes Added:**
- Summary, ReportFiles, GateRun, HookReply, Excerpt, JsonObjectText, MavenOutput.verdict

**Test Coverage:**
- Total tests: 453 (mvn install)
- All tests passing: ✅

**Recommendations for Next Steps:**
- Chequeo visual de 5 minutos en una sesión interactiva (wiki/plans/cerco-hook-mensaje-corto-phase-5-evidence.md).
- Pasar cerco-demo-2 a 0.35.0 (pom, migración a .cerco/sealed, install-hooks) cuando quieras.
- Opcional: no repetir la línea de resumen al final del additionalContext; avisar por la línea los rojos que solo destraba un humano (§11 ítem 13).
