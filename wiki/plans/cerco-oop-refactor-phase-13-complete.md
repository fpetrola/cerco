## Phase 13 Complete: Hooks como objetos

Los goals de los hooks son objetos (`HookGoal`: GuardGoal/QuickGoal/AuditGoal) elegidos por nombre en una lista; la entrada de herramienta es un tipo sellado (`ToolUse`: BashUse/FileUse/Blank); la detección de comandos que escriben son estrategias (`Writer`). Nombre, paquete y argumentos de `HookMain` intactos; mensajes y decisiones del guard idénticos.

**Files created/changed:**
- hooks: HookMain, HookInput, SimpleCommand, MavenRun (record); nuevos HookGoal, GuardGoal, QuickGoal, AuditGoal, ToolUse, BashUse, FileUse, Blank, Writer, NamedWriter, InPlaceWriter, GitWriter, FindWriter, XargsWriter
- doc/CERCO.md

**Functions created/changed:**
- HookGoal.answer; HookInput.use(); ToolUse.mayChangeJava(); Writer.writes; MavenRun.run(goal, stdin, err)

**Tests created/changed:**
- ToolUseTest, HookGoalTest, WriterTest; GuardTest y HookMainTest con caracterizaciones escritas antes (pasaban sobre el código viejo)

**Notas:** agujero preexistente `sed -i.bak` documentado y sin cambiar (se arregla aparte al final). `"Bash"` vive solo en la fábrica `HookInput.use()`.

**Review Status:** APPROVED with minor recommendations (aplicadas: FileEdit→FileUse, líneas en blanco, notas de autopsia)

**Git Commit Message:**
cerco refactor: hooks como objetos

- HookGoal por goal en lugar del mapa de nombre a lambda
- ToolUse sellado en lugar de la cadena sobre "Bash"
- Writer por familia de comando en SimpleCommand
