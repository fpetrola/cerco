# Ficha: `primitive-where-type-exists` (candidata)

Estado: **candidata** del paso 2 de la gramática (F10).

## 1. Definición

Las partes de un tipo que el proyecto ya declara, pasadas o guardadas sueltas. Dos formas:

- **(a) partes adyacentes**: parámetros de un método, consecutivos, cuyos nombres y tipos son 2 o más campos de un
  tipo del proyecto (`int column, int row` con `Point(int column, int row)`). Se toma la corrida más larga y el tipo
  que la guarda con menos campos (`Fitting.holding`). Modelo `concept-without-a-class`, Preserve Whole Object.
  **Desde F1 de la calibración, los campos no cuentan en (a)**: dos tipos que guardan los mismos colaboradores son
  hermanos, no las partes uno del otro (era la fuente de casi todos los falsos de la muestra de F12).
  **Desde F2**, un método que construye un tipo que guarda una corrida de sus parámetros (lo devuelve o hace `new`)
  no recibe hallazgo de (a), y el tipo que construye no se le dice en (b). **Desde F4**, la corrida tiene que cubrir
  todos los campos de instancia del tipo (no los estáticos) o todos menos uno; si la corrida más larga deja afuera
  más, se prueban las más cortas (`(Screen screen, int column, int row, …)` → `TextPoint` y no `Painter`).
- **(b) primitivo nombrado por el tipo con un sufijo** (`String ruleId`, `gameName` con `Rule`, `Game` en el
  proyecto) en 2 o más lugares (parámetros o campos). Modelo `value-without-a-type`.

Clave `archivo|<miembro>|<tipo existente calificado>` (en (b) se agrega el nombre del parámetro, para que dos partes
de un mismo lugar que nombran el mismo tipo no compartan clave: desvío menor de D3).

No cuentan: constructores, fábricas (estáticos que devuelven su propio tipo), miembros del tipo mismo o de un tipo
anidado en él; corridas cuyos nombres son todos genéricos; un nombre de tipo de librería que el archivo importa
(`java.io.File`).

**F8 y F10 sobre el mismo concepto**: gana F10 (plan, paso 4) cuando el nombre lleva sufijo y el tipo existe;
`concept-as-primitive` ya no cuenta esas firmas. **Desvío conservador**: la palabra pelada (`String rule`, `int row`)
con el tipo existente se queda en F8, cuya lectura ya nombra el tipo ("already exists: take it there"). Medido: con
la palabra pelada en F10, chuin daba 23 `int row` → `Row` y cerco 11 `int at` → `At`, falsos a simple vista.

`plural-name` marcaba esta clase (por "Exists" y un `Set` estático); la lista de primitivos se mudó a
`Carrier.Part.primitive()`. Falso positivo de `plural-name` sobre un verbo en tercera persona, anotado para F12.

## 2. Salidas

| salida barata | resultado (test en `ModelCandidatesTest`) |
|---|---|
| crear el tipo y seguir pasando el primitivo | sigue rojo (F8 con la palabra pelada; F10 con el sufijo) |
| construir el tipo y desarmarlo en la línea siguiente | queda en el "no es arreglo"; no se probó una regla que lo vea: **salida abierta** |

## 3. Sondeo (cerco F10)

| proyecto | hallazgos | (a) partes | (b) nombres | primeros de (b) |
|---|---|---|---|---|
| cerco | 51 | 41 | 10 | `String ruleId` 10 (corregido en F12: en F10 la cuenta leía también un worktree viejo y daba 99) |
| chuin (`9c8012f`) | 48 | 48 | 0 | |
| guia (`a2408ac`) | 41 | 41 | 0 | |
| oozx `emulator` (`0d03449ad`) | 68 | 68 | 0 | |
| oozx `machine` (`0d03449ad`) | 82 | 73 | 9 | `String gameName` 6, `gameId` 2, `gamePath` 1 |

Contra r2 (31 veces en 7 archivos de chuin) y r6 (`ruleId` 10 en cerco): más, porque cerco creció y (a) toma 2
partes de un tipo que tiene más (`Decision decision, Project project` → `At`; `Register flag, Register r, Memory
memory` → `DefaultInstructionFactory`). Esos son candidatos a falso positivo: queda para la muestra de F12 si (a)
debe pedir que la corrida cubra el tipo entero o casi.

Con la regla, `concept-as-primitive` baja en oozx `machine` de 254 a 246; en chuin y guia no cambia.

## 4. Goldens

Salen 9 líneas de `concept-as-primitive` de cada golden de hallazgos (y 9 de `reports/survey-corpus.txt`): las
firmas de `String ruleId` del corpus `cerco` (`Ledger.openFor`, `Template.text`, `BaselineStore.read`, `write`,
`readCeilings`, `writeCeilings`, `Signed.releases`, `Survey.Surveyed.of`, `perThousandLines`). Justificación: el
paso 4 del plan (gana F10); las 9 vuelven como `primitive-where-type-exists`. Las dos líneas de módulo de
`survey-corpus.txt` se reescriben con las cuentas nuevas (`concept-without-a-class` 5 → 16 y 7 → 17,
`value-without-a-type` 37 → 39 en el módulo raíz).

## 5. Muestra (F12)

Un solo juez (el agente que implementó), sobre el mensaje y una mirada al código; falta el segundo juez del análisis §5.6.

| sitio | lo que dice cerco | juicio | ¿tipo sugerido correcto? |
|---|---|---|---|
| chuin `Toolkit.area(int column, int row, int columns, int rows)` | partes de `TextArea` | verdadero | sí |
| chuin `Toolkit.point(int column, int row)` | partes de `TextPoint` | verdadero | sí (es la fábrica de la API, pero en otro tipo) |
| chuin `Screen.write(int column, int row, String)` | partes de `TextPoint` | verdadero | sí |
| chuin `MoveWindow` (campos `columns, rows`) | partes de `TextSize` | verdadero | sí |
| chuin `Toolkit.screen(int columns, int rows)` | partes de `MoveWindow` | concepto verdadero | **no**: `TextSize`; gana `MoveWindow` por el desempate de nombre |
| chuin `Desktop.bind(Key key, Runnable command)` | partes de `TextStatusItem` | discutible | no |
| chuin `ChooseFromOpenList` ↔ `ClickFocused` (campos) | cada uno "partes" del otro | falso | — (dos tipos hermanos con los mismos campos) |
| guia `KeyedGrove` ↔ `KeyedRoster`, `Word` ↔ `Plain`, `Unshown` ↔ `OfferedAction` (campos) | ídem | falso (6 sitios) | — |
| guia `Text.add(String text, Ink ink)` | partes de `Word` | verdadero | sí |
| cerco `BaselineStore.counted(String rule, Narrowing)` | partes de `CountedLedger` | falso | — (es quien construye el ledger) |
| cerco `Evidence` ↔ `FormCheck` (campos) | ídem | falso | — |
| cerco `Template.text(String id, String ruleId)` | partes de `OwedLedger.Entry` | discutible | — |

Sobre 19 sitios, contados uno por uno (cada tipo de un par de hermanos es un sitio; cuenta rehecha en F0 de la
calibración, sin cambiar ningún juicio): 6 verdaderos (uno, `Toolkit.screen`, con el tipo equivocado), 2
discutibles, 11 falsos. El resumen anterior decía "7 / 3 / 8 de 18" y no cerraba con la tabla. Casi todos los falsos son la forma de campos (tipos hermanos
que comparten colaboradores) y métodos que construyen el tipo nombrado.

## 6. Calibración (segunda vuelta)

Plan: `wiki/plans/cerco-gramatica-calibracion-plan.md`. Mediciones por hallazgo en
`/home/fernando/detodo/cerco-sondas/calibracion/<fase>/`.

| fase | ajuste | cerco | chuin | guia | oozx emulator | oozx machine |
|---|---|---|---|---|---|---|
| F0 | línea de base | 51 | 48 | 41 | 68 | 84 |
| F1 | fuera la forma (a) sobre campos | 34 | 38 | 24 | 45 | 54 |
| F2 | fuera el método que construye el tipo | 21 | 31 | 22 | 38 | 47 |
| F3 | desempate de `Fitting.holding`: récord, después tipo sin operaciones | 21 | 31 | 22 | 38 | 47 |
| F4 | la corrida cubre el tipo entero o todo menos un campo (v2) | 17 | 30 | 9 | 5 | 40 |

**F1**: salen 97 hallazgos, todos de lugares que son un tipo (campos); ningún método, ninguna línea de (b). Sale a
sabiendas el verdadero chuin `MoveWindow` (campos `columns, rows`, partes de `TextSize`). Fuera de la muestra se
juzgaron las 10 primeras líneas perdidas (todas de cerco): 8 falsas (hermanos que comparten colaboradores:
`CeilingLedger` ↔ `CountedLedger`, `AutopsyDebt` / `Ledgering` / `Witnessing` / `Workspace`, `QuickGoal` →
`AuditGoal`, `Directory` → `KeyValueFile`) y 2 discutibles (`CeilingReconciler` → `MeasuredHarvest`,
`ExemptionEntry` → `Exemption`, que arma el tipo). La ficha de la regla deja de decir "fields" y "keep" para
(a): cambian `rule-cards.txt` y `messages/primitive-where-type-exists.txt` (C5).

**F2**: un método **construye** un tipo cuando lo devuelve o hace `new` de él (por nombre simple). Ese tipo no se
le dice (tampoco en (b)), y si construye un tipo que guarda una corrida de sus parámetros, (a) no informa nada para
ese método: ahí las partes se vuelven el todo. Desvío de la definición del plan, que proponía informar entonces
otro tipo que guardara las partes: medido, eso cambiaba el tipo de 4 lugares (`Key.finding` → `Measure`,
`TextToolkit.point` → `TextArea`, `TextToolkit.area` → `TextPoint`, `TextDesktop.move` → `TextSize`; 3 falsos y 1
discutible) y el diff dejaba de ser "solo pierde". Salen 36 hallazgos, todos de métodos que construyen el tipo
nombrado u otro que guarda sus partes; entre ellos `BaselineStore.counted` (falso de la muestra) y las
implementaciones `TextToolkit.area` / `point` de chuin (la interfaz `Toolkit`, verdadera, queda). Las 10 primeras
perdidas fuera de la muestra (cerco: `RunLog.waits` → `Waiting`, `ExemptionEntry.exemption`, `Key.finding`,
`Where.finding`, `Declarations.Members.of`, `DecisionDiagnosis.read`, `DecisionReader.asked`, `Place.finding`,
`RuleCatalog.surface`, `TypeTestDiagnosis.read`): 10 falsas, todas fábricas del tipo que nombraban.

**F3**: entre tipos que guardan las partes con la misma cantidad de campos gana el récord, después el tipo cuyas
operaciones heredables son solo accesores o ninguna (`Declared.hollow()`), después el nombre. Ningún hallazgo sale
ni entra: en chuin 6 lugares cambian `MoveWindow` por `TextSize` (`Toolkit.screen`, el sitio de la muestra;
`Toolkit.scrollPanel`, `ScrollPanel.scroll`, `TextScrollPanel.scroll`, `TextToolkit.screen`, `Demo.run`): los 6
juzgados mejores. En los otros cuatro proyectos, sin cambios; `parameters-travel-together`, sin diff.

**F4, variantes de cobertura** (medidas sin tocar la regla, `CalibrationMetricTest.coverageOfTheRunsOfEachProject`,
`/home/fernando/detodo/cerco-sondas/calibracion/f4-variantes/<proyecto>/coverage.txt`), sobre los hallazgos de (a)
después de F3. Cuántos quedan con cada variante: (v1) la corrida cubre todos los campos del tipo; (v2) todos menos
uno; (v3) el tipo es un récord o solo hereda accesores.

| proyecto | (a) tras F3 | v1 | v2 | v3 |
|---|---|---|---|---|
| cerco | 11 | 5 | 7 | 6 |
| chuin | 31 | 15 | 25 | 15 |
| guia | 22 | 1 | 9 | 10 |
| oozx emulator | 38 | 2 | 5 | 12 |
| oozx machine | 36 | 14 | 28 | 6 |
| **total** | 138 | 37 | 74 | 49 |

Sitios de la muestra: `Toolkit.area` (4/4), `Toolkit.point`, `Screen.write`, `Toolkit.screen` (2/2, récords)
quedan con las tres. `Text.add` → `Word` (verdadero, 2 de 3 campos, clase con operaciones) **sale con v1 y v3**.
`Desktop.bind` → `TextStatusItem` (discutible, 2/3, clase) sale con v1 y v3; `Template.text` →
`OwedLedger.Entry` (discutible, 2/3, récord) sale solo con v1. Con v2 no sale ningún sitio de la muestra. Los dos
casos de §3 (`Decision decision, Project project` → `At`; `Register flag, Register r, Memory memory` →
`DefaultInstructionFactory`) ya no están desde F2.

v1 y v3 pierden un "queda" (`Text.add`): no cumplen C2. v2 es la única que no pierde ninguno: saca 64 líneas, todas
fuera de la muestra; de las 10 primeras del orden (cerco `Exemption.covers` → `Finding` 2/6, `Project.answerOf` →
`RepeatedStatements.Site`, `ExplainText.render` → `AutopsyDebt`, `Vocabulary.onlyIn` → `ReachedThrough.Site`;
chuin `Toolkit.console` → `TextConsole` 2/4, cinco `highlight` / `paint(Screen, int, int, …)` → `Painter` 3/16;
nada de guia ni oozx entra en las 10) se juzgaron 8 falsas y 2 discutibles (`Exemption.covers`, `Toolkit.console`),
ninguna verdadera (`Painter` es un visitante que dibuja: la posición en pantalla no es "sus partes").

**F4, adoptada v2** (corregida tras la revisión): es la única variante que no pierde ningún "queda" de la muestra;
no saca ningún discutible de la muestra (`Desktop.bind`, `Template.text` siguen: son 2 de 3 campos). Cuenta solo
campos de instancia (`Declared.instanceFields()`: los estáticos y los de una interfaz quedan afuera; la tabla de
variantes, rehecha así, no cambia ninguna cifra, solo denominadores como 2/7 → 2/6). Si la corrida más larga no
cubre su tipo, se prueban las más cortas: 6 lugares se re-clavan (pares sale/entra): cinco de chuin
`(Screen, int column, int row, …)` `Painter` → `TextPoint` (juzgados verdaderos: la misma forma que `Screen.write`)
y oozx `Scaler.at(int[], int width, int height, int, int)` `WindowState` → `EmptyIcon` (falso antes y después).
Salen 58 hallazgos, todos fuera de la muestra; de las 10 primeras perdidas (cerco `Exemption.covers`,
`Project.answerOf`, `ExplainText.render`, `Vocabulary.onlyIn`; chuin `Toolkit.console`; guia
`Binding.FieldNeeds.group` / `nodes` / `rows`, `Nodes.group` → `Unshown` 2/7): 8 falsas, 2 discutibles
(`Exemption.covers`, `Toolkit.console`), ninguna verdadera. La mitad de lo que sale es oozx `emulator`
(`Memory.write(int, int)` y parecidos → `MemoryPlusRegister8BitReference`, 2 de 7; los `PhaseProcessorBase` →
`Contention`, 2–5 de 7). Lo que un método construye se compara con el nombre escrito y su alcance (`Book.Entry` no
es `Ledger.Entry`); sin alcance sigue siendo por nombre simple. La ficha de la regla (`RuleCard`) no cambia.

## 7. Sondeo 0.40.0 y muestra nueva (F10)

Definición al día en §1 (F1, F2, F4) y §6. Sondeo: cerco 17, chuin 30, guia 9, oozx emulator 5, oozx machine 40.
Muestra nueva de 10 sitios nunca juzgados (uno de cada 9): 2 verdaderos / 3 discutibles / 5 falsos con mi juicio;
2 / 0 / 8 con el juez ciego. Lo que queda falso son sobre todo homónimos (`Frame` de video para un tamaño de frame
de audio, `EmptyIcon` para un ancho y alto, `Call` para un puntero de pila). Regresión: todo lo esperado (salen los
11 falsos de F12 y `MoveWindow`). Salida abierta: "construir y desarmar". Propuesta (descartar o dejar solo como
lectura) en `wiki/plans/cerco-gramatica-calibracion-f10-resultados.md`.
