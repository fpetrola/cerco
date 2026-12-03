## Phase 4 Complete: Quick y Audit responden JSON y salen con 0

`quick` en rojo responde con la línea para el usuario (`systemMessage`) y el reporte para el agente (`additionalContext`); `audit` bloquea el Stop con un motivo de una línea y el reporte como contexto, y ante el mismo rojo repetido solo muestra la línea. Nada va a stderr; el guard no cambia.

**Files created/changed:**
- hooks: QuickGoal, AuditGoal, HookMain (stdout UTF-8), MavenRun (MAVEN_OPTS fijo con UTF-8), MavenOutput, Excerpt
- json: JsonMembers → JsonObjectText

**Functions created/changed:**
- QuickGoal.answer, AuditGoal.reply, MavenRun.launching, Excerpt.prefix

**Tests created/changed:**
- HookMainTest (JSON parseado en cada caso; aGreenQuickSaysNothing, corte a <10.000 con pie, bytes UTF-8), MavenRunTest (MAVEN_OPTS fijo; uno heredado no llega al gate), ExcerptTest (+2), MavenOutputTest (+2), JsonObjectTextTest

**Review Status:** APPROVED after revision (MAVEN_OPTS heredado revertido; renombre JsonObjectText en vez de esquivar plural-name)

**Git Commit Message:**
feature: el hook responde con una línea y el reporte va al agente
