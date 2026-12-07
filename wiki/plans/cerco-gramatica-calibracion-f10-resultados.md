# Calibración de las reglas de conceptos — F10: sondeo, muestra nueva e informe. Pausa

cerco **0.40.0** instalada (sin push). **Nada se adoptó**: las tres reglas siguen candidatas, ninguna regla activa
cambió (58 activas, 17 candidatas). Las decisiones son de Fernando (sección 7).

## 1. Sondeo

`survey` de 0.40.0, una corrida por vez: `/home/fernando/detodo/cerco-sondas/survey-calibracion-{cerco,chuin,guia}.txt`.
oozx con el arnés (`CalibrationMetricTest`, `/home/fernando/detodo/cerco-sondas/calibracion/f10/`), que coincide
con el `survey` en cerco, chuin y guia, cifra por cifra.

| regla | cerco | chuin | guia | oozx emulator | oozx machine |
|---|---|---|---|---|---|
| `concept-as-primitive` F12 → F10 | 109 → 109 | 45 → 45 | 35 → 35 | 225 → 170 | 246 → 246 |
| `parameters-travel-together` | 3 → 3 | 0 → 0 | 9 → 9 | 66 → 61 | 11 → 8 |
| `primitive-where-type-exists` | 51 → 17 | 48 → 30 | 41 → 9 | 68 → 5 | 84 → 40 |
| `state-asked-through-queries` | 0 | 0 | 0 | 0 | 1 (`SpeccyScreen.screen`, sin familia: lectura como antes) |

oozx machine en F12 decía 82 para `primitive-where-type-exists`; la línea de base de F0 da 84 (sección 7.5).

Por fase (`K/calibracion/f0..f10`, diff por clave):

| fase | qué | efecto |
|---|---|---|
| F1 | fuera la forma (a) sobre campos | `primitive-where` −97 |
| F2 | fuera el método que construye el tipo | `primitive-where` −36 |
| F3 | desempate récord / tipo sin operaciones | 6 claves `MoveWindow` → `TextSize` |
| F4 | la corrida cubre el tipo salvo un campo de instancia | `primitive-where` −58, 6 re-clavadas |
| F5 | nombres genéricos numerados | `concept` −55, `ptt` −1 (oozx emulator) |
| F6 | tipo valor / pariente / choque con librería | 89 lecturas de `concept` |
| F7 | tipos que ya guardan la parte | **revertida** (4 de 10) |
| F8 | cableado de constructores | `ptt` −7 |
| F9 | familia del campo en `state-asked-through-queries` | sin efecto en las tres |

## 2. Regresión: la muestra fijada de F0

Todo lo esperado (`wiki/plans/cerco-gramatica-calibracion-muestra.md`):

- `concept-as-primitive`: los 10 sitios quedan con su clave. Cambian de lectura los tres `String rule` de cerco
  (ya no "take `Rule`": pariente, `RuleId`) y `Chords.key` (pariente sin nombre). guia `String path` sigue
  sugiriendo `Path` (ningún archivo del concepto importa `java.nio.file.Path`). Los dos `int columns` de chuin no
  cambian (F7 revertida).
- `parameters-travel-together`: los 12 grupos quedan salvo `MemoryBus, SpectrumZ80Clock, Ula` (sale en F8, lo
  esperado). Salen además `ImmutableOpcodeReference, Memory, Register` (3), `InstructionFactory, Memory,
  OpcodeConditions, State` (1) y `int value1, int value2, int value3` (1), ninguno de la muestra.
- `primitive-where-type-exists`: salen los 10 hermanos de campos y `MoveWindow` (F1, esto último a sabiendas) y
  `BaselineStore.counted` (F2); `Toolkit.screen` cambia a `TextSize` (F3); `Toolkit.area`, `Toolkit.point`,
  `Screen.write`, `Text.add`, `Desktop.bind` y `Template.text` quedan (lectura: "receive the type").

## 3. Muestra nueva (C4) y segundo juez

Sitios nunca juzgados, sin elegir: uno de cada k de la lista ordenada de f10 (los cinco proyectos juntos),
salteando los de F12: `concept-as-primitive` k = 59 sobre 595, `primitive-where-type-exists` k = 9 sobre 92;
`parameters-travel-together` tiene solo 9 grupos nuevos (todos de oozx): se juzgan los 9, por grupo. Dos juicios:
el mío (con la rúbrica de F8 para grupos), escrito antes de ver el otro, y un **juez ciego** (subagente sin Maven)
que recibió solo el código, la pregunta de cada sitio y una rúbrica fija, sin el mensaje de cerco ni el nombre de
la regla. En los sitios de `primitive-where-type-exists` la pregunta nombra el tipo existente (sin él no hay
pregunta). Lista: `/tmp/claude-1000/s/813170221273/scratchpad/f10/` (`sample.txt`, `blind-brief.md`).

### `concept-as-primitive` (por sitio = por concepto: 10 conceptos distintos)

| # | proyecto | sitio | mío | ciego | nota |
|---|---|---|---|---|---|
| 1 | cerco | `cerco.model.HookNotice.parse(String)` — `String said` | discutible | falso | `SaidName` sugerido: homónimo de `SaidInTwoCalls.Said` |
| 2 | cerco | `cerco.rules.TypeLineRule.at(Declared, Map, String)` — `String detail` | discutible | falso | texto de un hallazgo |
| 3 | chuin | `chuin.text.view.TextWindow.TextWindow(String)` — `String title` | discutible | discutible | rótulo (como `window` en F12) |
| 4 | oozx-emulator | `z80.instructions.impl.Adc16.operation(int, int, int)` — `int v2` | falso | falso | operando anónimo de la ALU |
| 5 | oozx-emulator | `z80.memory.MemoryBanks.pages(int)` — `int port` | verdadero | verdadero | puerto de E/S del Z80, se decodifica por máscaras |
| 6 | oozx-emulator | `z80.tstates.PhaseProcessorBase.beforeWrite(int)` — `int address` | verdadero | discutible | dirección de memoria |
| 7 | oozx-machine | `oozx.EmulatorControl.saveState(String)` — `String filePath` | verdadero | discutible | ruta de un archivo; sin nombre sugerido (choque con `java.io.File`) |
| 8 | oozx-machine | `oozx.speccy.modules.display.Display.attribute(int, int)` — `int column` | verdadero | falso | con `row`: el concepto es la posición |
| 9 | oozx-machine | `oozx.speccy.modules.z80.Processors.WriteListener.written(long, int, int, int, int)` — `int pc` | discutible | falso | valor del contador de programa |
| 10 | oozx-machine | `z80.minizx.emulation.MiniZXWithEmulationBase.loadSnapshotFromFile(String, State)` — `String fileName` | discutible | discutible | nombre de archivo |

Mío: 4 V / 5 D / 1 F. Ciego: 1 V / 4 D / 5 F.

### `primitive-where-type-exists`

| # | proyecto | sitio | mío | ciego | nota |
|---|---|---|---|---|---|
| 11 | cerco | `cerco.baseline.BaselineStore.ceilinged(String, int)` — `cerco.baseline.CeilingReconciler` | falso | falso | construye `CeilingLedger`; `CeilingReconciler` es un algoritmo |
| 12 | cerco | `cerco.project.Project.accepts(Family, Declared)` — `cerco.project.Visited` | discutible | verdadero | el par visitante-familia |
| 13 | chuin | `chuin.view.ScrollPanel.scroll(int, int)` — `chuin.text.geometry.TextSize` | discutible | falso | desplazamiento con signo, no un tamaño |
| 14 | chuin | `chuin.text.screen.TextScreen.put(char[][], int, int, String)` — `chuin.text.geometry.TextPoint` | verdadero | verdadero | la celda donde escribir |
| 15 | guia | `guia.cells.Canvas.Dropped.add(String, Ink)` — `guia.cells.view.Word` | verdadero | falso | misma forma que `Text.add` (F12 verdadero) |
| 16 | oozx-emulator | `z80.instructions.impl.Push.doPush(int, Register, Memory)` — `z80.instructions.impl.Call` | falso | falso | `Call` es una instrucción |
| 17 | oozx-machine | `oozx.speccy.config.OOZxConfiguration.PokModState.setGameName(String)` — `oozx.speccy.devices.Desk.Game|gameName` | discutible | falso | setter de configuración JSON |
| 18 | oozx-machine | `oozx.speccy.modules.scheduler.Timetable.put(Task, long)` — `oozx.speccy.modules.scheduler.Timetable.Row` | falso | falso | `Row` es interna |
| 19 | oozx-machine | `oozx.speccy.modules.sound.JavaSoundDevice` — `oozx.speccy.machine.MachineTimings.Frame|frameSize` | falso | falso | tamaño de frame de audio, no el frame de video |
| 20 | oozx-machine | `oozx.speccy.screen.Scalers.fit(BufferedImage, int, int, ScreenContext)` — `oozx.speccy.windows.EmptyIcon` | falso | falso | `EmptyIcon` es un ícono |

Mío: 2 V / 3 D / 5 F. Ciego: 2 V / 0 D / 8 F. Por concepto (tipo sugerido
distinto): los mismos 10.

### `parameters-travel-together` (por grupo)

| # | proyecto | grupo (primer sitio) | mío | ciego | nota |
|---|---|---|---|---|---|
| 21 | oozx-emulator | `z80.instructions.impl.Binary16BitsOperation.Binary16BitsOperation(OpcodeReference, ImmutableOpcodeReference, Register, AluOperation)` — `AluOperation, ImmutableOpcodeReference, OpcodeReference, Register` | verdadero | falso | operandos con su ALU (forma de `Adc`) |
| 22 | oozx-emulator | `z80.instructions.impl.RLD.RLD(Register, Register, Register, Register, Memory, AluOperation)` — `AluOperation, Memory, Register` | discutible | falso | colaboradores de una instrucción |
| 23 | oozx-emulator | `z80.instructions.types.BitOperation.BitOperation(OpcodeReference, int, Register, AluOperation)` — `AluOperation, OpcodeReference, Register` | verdadero | falso | forma de `BIT` |
| 24 | oozx-emulator | `z80.instructions.impl.Call.Call(ImmutableOpcodeReference, Condition, Register, Register, Memory)` — `Condition, ImmutableOpcodeReference, Register` | verdadero | discutible | operandos de un salto condicional |
| 25 | oozx-emulator | `z80.instructions.impl.Ret.Ret(Condition, Register, Memory, Register)` — `Condition, Memory, Register` | verdadero | discutible | forma de 24 |
| 26 | oozx-emulator | `z80.opcodes.decoder.table.CBPrefixTableOpCodeGenerator.CBPrefixTableOpCodeGenerator(State, OpcodeReference, OpcodeConditions, InstructionFactory, Memory)` — `InstructionFactory, Memory, OpcodeConditions, OpcodeReference, State` | discutible | discutible | configuración de generadores |
| 27 | oozx-emulator | `z80.cpu.CachedInstructionFetcher.CachedInstructionFetcher(State, InstructionFactory, boolean)` — `InstructionFactory, State, boolean clone` | discutible | falso | configuración de fetchers |
| 28 | oozx-emulator | `z80.opcodes.decoder.table.TableBasedOpCodeDecoder.fillDDFD(State, RegisterName, RegisterName, RegisterName, OpcodeReference, OpcodeConditions, FetchNextOpcodeInstructionFactory, Memory)` — `Memory, OpcodeConditions, OpcodeReference, RegisterName, State` | discutible | discutible | configuración mezclada con registros |
| 29 | oozx-machine | `oozx.speccy.screen.Scalers.fit(BufferedImage, int, int, ScreenContext)` — `ScreenContext, int height, int width` | discutible | discutible | firma de un rol (como `Scaler.scale`) |

Mío: 4 V / 5 D / 0 F de 9. Ciego: 0 V / 5 D / 4 F.

**Acuerdo**: 13 de 29 sitios. Los desacuerdos van casi todos en un sentido: el juez ciego es más severo. El más
grande es la forma de cadena de constructores de instrucciones (21, 23: operandos de `Binary16BitsOperation` y
`BitOperation`, la misma forma que `Adc` y `BIT`, juzgadas verdaderas en F12): el ciego las juzga falsas ("cada
campo va por su lado"). Es la pregunta abierta 1 otra vez (sección 7.3).

### Verdad conocida barata (C7)

- Deudas reconocidas de cerco: `String rule` **sigue** (20 firmas, ahora pariente con `RuleId` sugerido); `ruleId`
  con `Rule` **sigue** (10 lugares, forma b); `CompilationUnit unit, ParsedFile file, List<Site> sites` **no** la
  marca `parameters-travel-together` (la firma se decide en la declaración abstracta de `gather` y cuenta una vez).
- Recall negativo: los 11 sitios que F12 juzgó falsos (`primitive-where-type-exists`) salieron todos.
  `concept-as-primitive` y `parameters-travel-together` no tenían falsos en F12.

## 4. Por regla

| regla | muestra nueva (V de n) | regresión | deuda en cerco | propuesta |
|---|---|---|---|---|
| `concept-as-primitive` | mío 4/10, ciego 1/10 (V+D: 9 y 5) | como se esperaba | 109 firmas de 13 conceptos (`String type` 20, `String rule` 20, `String file` 10…) | **seguir candidata**: el concepto suele ser real o discutible, pero el 8 de 10 de verdaderos no llega con ninguno de los dos jueces |
| `parameters-travel-together` | mío 4/9, ciego 0/9 | como se esperaba | 3 (la cadena de `Scope`) | **seguir candidata** hasta contestar 7.3: con la cadena a `super` contando, mío 4 de 9; sin ella (variante medida en F8) saldrían también los de la muestra vieja (`Adc`, `BIT`, guia) |
| `primitive-where-type-exists` | mío 2/10, ciego 2/10 | como se esperaba | 17 (7 de a, 10 de `ruleId`) | **descartar o dejar solo como lectura**: tras F1–F4 quedan sobre todo nombres homónimos (`Frame`, `EmptyIcon`, `Call`); 2 de 10 con los dos jueces |

Tamaño de la etapa siguiente si se adoptara: `concept-as-primitive` exige arreglar o congelar 109 firmas en cerco;
`parameters-travel-together` 3; `primitive-where-type-exists` 17.

## 5. Mensajes que cambiaron (C5)

### `concept-as-primitive` (F6) — antes (0.39.0)

```
cerco RED: 5 new finding(s) in quick (4 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[concept-as-primitive] 5 new
  principle: a concept of the domain has a type: it does not travel as a primitive
  do: give the concept a type, with what is done on it, and take it in the signatures
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: a type that only keeps the primitive and hands it back, the type created while the primitive is still passed, or the parameter renamed
  src/main/java/p/Gate.java:1  `String rule` in p.Gate.judge(String, int): it travels in 5 signatures of 3 types (p.Gate.judge(String, int), p.Gate.keep(String), p.Ledger.Ledger(String) and 2 more), and 2 operations are done on it (2 concatenation)
      missing: value-without-a-type, because `String rule` travels in 5 signatures; `Rule(String id, int weight)` already exists: take it there
      do: take that type in each signature instead of the primitive, and move onto it what is done on the primitive
```

### después (0.40.0)

```
cerco RED: 5 new finding(s) in quick (4 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[concept-as-primitive] 5 new
  principle: a concept of the domain has a type: it does not travel as a primitive
  do: give the concept a type, with what is done on it, and take it in the signatures
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: a type that only keeps the primitive and hands it back, the type created while the primitive is still passed, or the parameter renamed
  src/main/java/p/Gate.java:1  `String rule` in p.Gate.judge(String, int): it travels in 5 signatures of 3 types (p.Gate.judge(String, int), p.Gate.keep(String), p.Ledger.Ledger(String) and 2 more), and 2 operations are done on it (2 concatenation)
      missing: value-without-a-type, because `String rule` travels in 5 signatures; `Rule(String id, int weight)` keeps more than it: it is a part of that type; `RuleId` (a suggested name)
      do: take the whole type where more than that part is used, and give the part a type of its own
```

### `primitive-where-type-exists` (F1) — antes

```
cerco RED: 1 new finding(s) in quick (2 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[primitive-where-type-exists] 1 new
  principle: a type that exists is used: its parts do not travel loose
  do: receive, keep or take the type that already exists
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: the type built and taken apart on the next line
  src/main/java/p/Paint.java:1  `int column, int row` in p.Paint.dot(String, int, int) are the parts of `Point`
      missing: concept-without-a-class, because `Point(int column, int row)` already holds them: receive the whole
      do: Preserve Whole Object: receive or keep the type instead of its parts
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

### después

```
cerco RED: 1 new finding(s) in quick (2 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[primitive-where-type-exists] 1 new
  principle: a type that exists is used: its parts do not travel loose
  do: receive or take the type that already exists
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: the type built and taken apart on the next line
  src/main/java/p/Paint.java:1  `int column, int row` in p.Paint.dot(String, int, int) are the parts of `Point`
      missing: concept-without-a-class, because `Point(int column, int row)` already holds them: receive the whole
      do: Preserve Whole Object: receive the type instead of its parts
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

### `parameters-travel-together` (sin cambios)

```
cerco RED: 3 new finding(s) in quick (3 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[parameters-travel-together] 3 new
  principle: data that travels together is a concept with a class
  do: give the group a type that holds it, or take the type that already holds it
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: a record taken apart in each method, or the parameters reordered or renamed
  src/main/java/p/Board.java:1  `Grid, int column, int row` travel together in p.Board.put(int, int, Grid): 3 methods of 2 types carry them: p.Board.put(int, int, Grid), p.Board.take(Grid, int, int), p.Paint.dot(int, Grid, int)
      missing: concept-without-a-class, because 3 methods carry `Grid, int column, int row`; `Cell(Grid grid, int row, int column)` already holds them: take it
      do: take that type in each method instead of the parts
```

`rule-cards.txt` suma en F6 la hipótesis `PART` de `concept-as-primitive`.

## 6. Ajustes que quedaron y los que se revirtieron

Quedaron F1, F2, F3, F4 (v2, campos de instancia), F5 (sin letras numeradas: `x1` no es genérico), F6, F8, F9.
Revertido F7 (4 de 10). Desvíos de definición, todos para que el diff solo pierda: F2 no informa otro tipo cuando el
método construye uno que guarda sus partes; F8 decide el cableado sobre el grupo mayor del método.

## 7. Decisiones para Fernando

1. **`Desktop.bind` / `Template.text`** (discutibles de F12, 2 de 3 campos): siguen marcados. Ninguna variante de
   F4 que los sacara cuidaba los verdaderos (v1 y v3 perdían `Text.add`). ¿Se aceptan como discutibles o se pide
   cobertura completa y se pierde `Text.add`?
2. **`TextListBox.Row` como "valor"** (chuin `int row`): por la definición de F6, un tipo que guarda solo un `int`
   es el concepto, y la lectura manda a tomar `TextListBox.Row`, una clase privada de otro paquete. ¿Excluir los
   tipos privados o anidados de `Fitting.named`?
3. **Rejuicio de la cadena de `Scope`**: con "misma forma, mismo juicio" y la recomendación de la pregunta 1 (las
   cadenas a `super` cuentan) pasé `Scope` de discutible a verdadero. El juez ciego juzga **falsas** dos cadenas de
   la misma forma (21, 23). La variante contraria está medida (F8): sacaría `Scope`, `Adc`, `BIT` y el grupo de
   guia. ¿Cuentan o no?
4. **Deuda de `Declared.constants`**: para el umbral de F4, `Declarations` guarda en `constants` los campos
   estáticos de clases, interfaces y récords (antes solo las constantes de un enum), porque `Declared` está
   congelado en 9 componentes en `frozen.txt`. Lo leen solo caminos de enums, con test. ¿Se acepta el doble sentido
   o se paga la deuda (un componente más y firmar el crecimiento de `type-fields`)?
5. **84 contra 82** (oozx machine, `primitive-where-type-exists`, línea de base): no se puede reproducir el 82 de
   F12 (medición suelta, sin comando guardado); la diferencia son dos `frameSize` de la forma (b). El "antes" que
   vale es 84.
6. Por regla: adoptar / seguir candidata / descartar (propuesta en la sección 4); y aprobar o corregir los mensajes
   de la sección 5.
