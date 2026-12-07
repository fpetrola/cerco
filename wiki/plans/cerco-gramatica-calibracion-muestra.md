# Calibración de las reglas de conceptos — muestra fijada (F0)

Los sitios que juzgó la muestra de F12, uno por fila, con la clave **tal como sale en la línea de base**
(`/home/fernando/detodo/cerco-sondas/calibracion/f0/<proyecto>/<regla>.txt`, primera columna), el juicio de F12, si
el tipo o nombre sugerido era correcto, y qué se espera de cada fase. Las claves van sin el archivo (primer campo):
el miembro y la tercera parte bastan para buscarlas con `grep -F`.

Esperado: **queda** = sigue con la misma clave en todas las fases de este plan; **sale en Fn** = deja de aparecer
en esa fase; **clave en Fn** = el mismo lugar cambia el tipo de su clave; **lectura en Fn** = misma clave, cambia
la tercera columna; **decide Fn** = la fase mide y decide.

## `concept-as-primitive` (10 sitios)

Operaciones: lo que informa el detalle sobre el concepto ("N operations are done on it", con el desglose
aritmética / comparación / concatenación). Sirve a la pregunta abierta 6.

| proyecto | clave | juicio F12 | ¿sugerencia correcta? | operaciones | esperado |
|---|---|---|---|---|---|
| cerco | `BaselineStore.enlists(String)\|String rule` | discutible | no (`Rule` por `RuleId`) | 0 | queda; lectura en F6 (pariente `Rule`) |
| cerco | `CeilingLedger.CeilingLedger(BaselineStore, String, int)\|String rule` | discutible | no (ídem) | 0 | queda; lectura en F6 |
| cerco | `Exemption.covers(String, String)\|String rule` | discutible | no (ídem) | 0 | queda; lectura en F6 |
| chuin | `Toolkit.window(String)\|String title` | discutible | `Title`, poco dominio | 0 | queda |
| chuin | `Toolkit.scrollPanel(View, int, int)\|int columns` | verdadero | no: `Columns`; el concepto es `TextSize` | 0 | queda; lectura en F7 (`TextSize`) |
| chuin | `Screen.paint(int, int, int, char)\|int columns` | verdadero | no (ídem) | 0 | queda; lectura en F7 |
| guia | `DeclaredAction.DeclaredAction(String)\|String path` | verdadero | no: `Path` choca con `java.nio` | 0 | queda; lectura en F6 si un archivo del concepto importa `Path` |
| guia | `KeyedGrove.KeyedGrove(String, PendingStory, Slot)\|String where` | verdadero probable | — | 0 | queda |
| guia | `Chords.key(String)\|String chord` | verdadero | sí, `Chord` | 0 | queda (lectura igual) |
| guia | `KnowledgeReport.word(String, int, String)\|String file` | discutible | — | 0 | queda |

Las diez dan **0 operaciones**: en esta muestra el umbral de operaciones no separa verdaderos de discutibles (los
dos con operaciones en el detalle de la línea de base son otros conceptos: `int rows` 2, `int ceiling` 1).

## `parameters-travel-together` (12 grupos)

La clave es `miembro|grupo`. Se juzga por grupo; los sitios de un grupo comparten el juicio.

| proyecto | grupo (tercera parte de la clave) | sitios en f0 | sitio de la muestra | juicio F12 | esperado |
|---|---|---|---|---|---|
| cerco | `List<SourceFile> files, List<SourceFile> tests, String label` | 3 | `Scope.Scope(String, List, List)`, `FullScope…`, `PartialScope…` | discutible | queda (rúbrica en F8; variante "cadena a `super`" solo medida) |
| guia | `GroupView, Life, Lifetime, Name, Nodes, Patch, String where` | 6 | `OfferedAction.OfferedAction(Name, String, GroupView, Lifetime, Life, Patch, Nodes)` | verdadero | queda |
| guia | `Instant at, String key, String work` | 3 | `Crew.busy(String, String, Instant)` | verdadero | queda |
| oozx emulator | `ImmutableOpcodeReference, OpcodeReference, Register` | 14 | `Adc.Adc(OpcodeReference, ImmutableOpcodeReference, Register)` y `Add.Add(…)` | verdadero | queda |
| oozx emulator | `IO, Memory, Register, RegisterPair` | 11 | `Cpd.Cpd(Register, Register, RegisterPair, RegisterPair, Memory, IO)` | verdadero | queda |
| oozx emulator | `Register, int value1, int value2` | 6 | `Binary16BitsOperation.Binary16BitsAluOperation.execute(Register, int, int, int)` | verdadero | queda (F5: hay un tipo del proyecto en el grupo) |
| oozx emulator | `OpcodeReference, Register, int n` | 4 | `BIT.BIT(OpcodeReference, int, Register, Register)` | verdadero | queda |
| oozx emulator | `Kind, int times, int tstates` | 3 | `PhaseProcessorBase.contend(int, int, int, Kind)` | verdadero probable | queda |
| oozx emulator | `InstructionFactory, OpcodeConditions, State, boolean clone` | 3 | `CachedInstructionFetcher.CachedInstructionFetcher(State, OpcodeConditions, InstructionFactory, boolean)` | discutible | queda; se rejuzga en F8 |
| oozx machine | `String iconFile, String text, String tooltip` | 4 | `EmulatorInternalFrame.iconButton(String, String, String)` | verdadero | queda |
| oozx machine | `BufferedImage picture, ScreenContext, int height, int width` | 3 | `Scaler.scale(BufferedImage, int, int, ScreenContext)` | discutible | queda; se rejuzga en F8 |
| oozx machine | `MemoryBus, SpectrumZ80Clock, Ula` | 3 | `ContendedWiring.ContendedWiring(MemoryBus, Ula, Display, SpectrumZ80Clock)` | discutible | sale en F8 solo si la definición de cableado lo saca sin estirarla (F8 paso 5) |

## `primitive-where-type-exists` (19 sitios)

La clave es `miembro|tipo existente` (en la forma (b) se agrega el nombre). Cada tipo de un par de hermanos es un
sitio. El sitio "chuin `Toolkit.screen`" es el método de la interfaz `Toolkit` (chuin-api).

| proyecto | clave | forma | juicio F12 | ¿tipo correcto? | esperado |
|---|---|---|---|---|---|
| chuin | `Toolkit.area(int, int, int, int)\|…TextArea` | (a) método | verdadero | sí | queda |
| chuin | `Toolkit.point(int, int)\|…TextPoint` | (a) método | verdadero | sí | queda |
| chuin | `Screen.write(int, int, String)\|…TextPoint` | (a) método | verdadero | sí | queda |
| chuin | `MoveWindow\|…TextSize` | (a) campos | verdadero | sí | **sale en F1** (verdadero perdido a sabiendas) |
| chuin | `Toolkit.screen(int, int)\|…MoveWindow` | (a) método | concepto verdadero | no: `TextSize` | clave en F3 (`…MoveWindow` sale, `…TextSize` entra) |
| chuin | `Desktop.bind(Key, Runnable)\|…TextStatusItem` | (a) método | discutible | no | decide F4 |
| chuin | `ChooseFromOpenList\|…ClickFocused` | (a) campos | falso | — | sale en F1 |
| chuin | `ClickFocused\|…ChooseFromOpenList` | (a) campos | falso | — | sale en F1 |
| guia | `KeyedGrove\|…KeyedRoster` | (a) campos | falso | — | sale en F1 |
| guia | `KeyedRoster\|…KeyedGrove` | (a) campos | falso | — | sale en F1 |
| guia | `Word\|…Plain` | (a) campos | falso | — | sale en F1 |
| guia | `Plain\|…Word` | (a) campos | falso | — | sale en F1 |
| guia | `Unshown\|…OfferedAction` | (a) campos | falso | — | sale en F1 |
| guia | `OfferedAction\|…Unshown` | (a) campos | falso | — | sale en F1 |
| guia | `Text.add(String, Ink)\|…Word` | (a) método | verdadero | sí | queda (`add` no construye `Word`) |
| cerco | `BaselineStore.counted(String, Narrowing)\|…CountedLedger` | (a) método | falso | — | sale en F2 |
| cerco | `Evidence\|…FormCheck` | (a) campos | falso | — | sale en F1 |
| cerco | `FormCheck\|…Evidence` | (a) campos | falso | — | sale en F1 |
| cerco | `Template.text(String, String)\|…OwedLedger.Entry` | (a) método | discutible | — | decide F4 |

Fuera de la cuenta, el mismo lugar en la forma (b): `Template.text(String, String)|…Rule|ruleId` (no juzgado en
F12; deuda reconocida de cerco, C7): queda.

**Cuenta sitio por sitio** (F0, paso 5; solo aritmética, ningún juicio cambia): 19 sitios, **6 verdaderos** (uno,
`Toolkit.screen`, con el tipo equivocado), **2 discutibles**, **11 falsos** (los 5 pares de hermanos son 10 sitios,
más `counted`). El resumen anterior ("7 / 3 / 8 de 18") contaba cada par de hermanos como uno o dos según la fila.
