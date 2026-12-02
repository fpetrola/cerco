## Phase 2-3 Complete: Valores (Key/Where) e IO/Layout

Las claves de hallazgo pasaron a ser un valor (`model.Key`, único dueño del separador `|`) y los sitios de las reglas llevan un `Where`; ninguna regla arma un `Finding` a mano. Toda la IO pasa por el paquete `io` (`Attempt` es el único `catch` de IOException) y `Layout` es el único dueño de las rutas.

**Files created/changed:**
- model: Key (nuevo, reemplaza baseline.Key), Where (nuevo), Finding, Measure, Digest (movido desde exemptions), Layout
- io (nuevo paquete): Attempt, TextFile, KeyValueFile, Directory, Subprocess, Terminal y StdinText (desde hooks), package-info
- json/package-info (límite JSON documentado)
- rules: ~65 archivos (FileRule, GatheringRule, Place, SourceLine, RepeatedRule, 18 records de sitio, PluralName, Rules, ...)
- engine: Engine, Witness, Signed, Digests, Feed, Parser, Sources→SourceTree
- baseline, autopsy, exemptions, hooks, maven (LayoutMigration nuevo), surface, project/Recall, report/JsonReport
- doc/CERCO.md

**Functions created/changed:**
- Key.of/parse/file/spot/place/text/finding; Where.finding; Place.finding (default); Measure.over (reemplaza BudgetRule.finding)
- Attempt.get/getOr/getOrThrow/run/runOrThrow; Layout.root/target/recall/report/stopReport/frozenMark
- AbstractCercoMojo.layout() perezoso; LayoutMigration.migrate (desde Layout.migrate)

**Tests created/changed:**
- KeyTest, WhereTest, MeasureTest, DigestTest, AttemptTest, TextFileTest, DirectoryTest, KeyValueFileTest, SubprocessTest, ArchitectureTest, LayoutMigrationTest
- EngineLimitsGoldenTest (goldens nuevos witness-problems y exemption-limits, generados sobre el código sin cambiar)
- 264 tests en verde; goldens existentes sin cambios; métrica estricta 1.139 → 1.164 (unpromised-member por los tipos públicos nuevos de io)

**Desvíos aceptados:** Finding/Measure no contienen un Where (no siempre hay miembro); textos de rutas en mensajes siguen literales; Witness no usa KeyValueFile (lo resuelve F9); RefilteredByType ya no corta el detalle cuando la expresión contiene `|` (claves iguales).

**Review Status:** APPROVED (tras una revisión: catch FQN en PluralName, Layout único por mojo, arista model→io, visibilidad, Place.finding)

**Git Commit Message:**
cerco refactor: claves como valor y IO en un solo lugar

- Key y Where reemplazan las claves armadas con "|" en las reglas
- paquete io: Attempt, TextFile, Directory, Subprocess y consola
- Layout es el único dueño de las rutas; Digest pasa a model
- goldens nuevos de problemas del Witness y límites de exención
