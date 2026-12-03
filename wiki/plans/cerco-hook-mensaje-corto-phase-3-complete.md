## Phase 3 Complete: piezas del hook para responder en JSON

Del lado del hook (solo JDK): `MavenOutput.verdict()` recupera la línea de resumen de la salida de Maven, `MavenRun` devuelve un `GateRun`, `HookReply` arma las tres respuestas JSON decididas en F0 y `Excerpt` corta el reporte a 9.500 caracteres en un fin de línea. El comportamiento visible del hook no cambia todavía.

**Files created/changed:**
- hooks: MavenOutput, MavenRun, QuickGoal, AuditGoal; GateRun, HookReply, Excerpt (nuevos)
- json/JsonMembers (nuevo)

**Functions created/changed:**
- MavenOutput.verdict; GateRun.passed/failed; HookReply.afterTool/blockingStop/notice/json; Excerpt.text

**Tests created/changed:**
- MavenOutputTest (3), GateRunTest (2), ExcerptTest (3), HookReplyTest (4), JsonMembersTest (3)

**Para F4:** corte duro que no parta pares sustitutos; UTF-8 en ambas puntas (stdout.encoding de Maven y stdout del hook); líneas `-rf :X` del reactor en el boilerplate; test de mensaje de falla multilínea; constructor de JsonMembers no público.

**Review Status:** APPROVED with minor recommendations

**Git Commit Message:**
feature: piezas del hook para responder en JSON
