# Ficha: `parameters-travel-together` (candidata)

Estado: **candidata** del paso 2 de la gramática (F9).

## 1. Definición

Tres o más parámetros que viajan juntos, en cualquier orden, en 3 o más métodos (o constructores) de 2 o más tipos.
Un hallazgo por método que los lleva, con el **grupo maximal** que comparte (si viajan 4, se informa el de 4), con
clave `archivo|<miembro>|<grupo>`.

- Un parámetro de tipo del proyecto se compara por su tipo, no por su nombre (cierra "renombrar"); los demás por
  tipo y nombre.
- Sobrecargas del mismo nombre en el mismo tipo cuentan una vez; constructores de una jerarquía sí cuentan.
- Un grupo cuyos nombres son todos genéricos (`ConceptName`) no cuenta.
- Métodos de 3 a 9 parámetros, privados incluidos, como la sonda F0 (c).
- **Criterio único para una firma decidida en otro lado** (revisión de F12): un método que implementa una operación
  del proyecto, con `@Override` o sin él, cuenta una vez, en el tipo de más arriba que la declara, y solo ese sitio
  da hallazgo. Un `@Override` sobre un método de librería no cuenta. Los constructores no heredan: los de una familia
  cuentan cada uno, encadenados con `super(...)` o no (plan, r6), y la raíz de la familia del método **nunca** es el
  tipo que sugiere la lectura (en cerco, `Scope` ya no se sugiere para la cadena de `FullScope`/`PartialScope`).
  Sin descartar las implementaciones, cerco daba 76 hallazgos (los ganchos de `GatheringRule`), oozx `machine` 17
  (las 6 implementaciones de `Scaler.scale` sin `@Override`).
- Grupos: las intersecciones de a pares de los métodos, y las de esas entre sí hasta que no aparece nada nuevo
  (`CarrierIndex`). Es `PlacesRule`, no `RepeatedRule`: el grupo de cada método depende de los demás.

El detalle nombra los métodos que llevan el grupo (los tres primeros y cuántos más). Modelo que falta:
`concept-without-a-class`. Lectura: el tipo que ya guarda esas partes (`Fitting.holding`, que
ahora acepta las partes de tipo del proyecto por su tipo, cualquiera sea el nombre del campo), con su firma; si no,
Introduce Parameter Object con un nombre débil (`SuggestedName.group`).

## 2. Salidas

| salida barata | resultado (test en `ModelCandidatesTest`) |
|---|---|
| record mudo de parámetros, desarmado en cada método | no lo ven `unpacked-at-the-call` ni `data-without-behaviour`; lo ve `method-ignores-its-object` (candidata) cuando esos métodos no usan su objeto. Si no: **salida abierta** |
| reordenar | no sirve: el orden no importa |
| renombrar | no sirve para partes de tipo del proyecto; sí para primitivos (salida abierta para esos) |

## 3. Sondeo (cerco F9)

| proyecto | grupos | hallazgos | con tipo que ya los guarda | primeros |
|---|---|---|---|---|
| cerco | 1 | 3 | 0 | `List<SourceFile> files, List<SourceFile> tests, String label` 3 (en F9 la cuenta leía también un worktree viejo y daba 3/11) |
| chuin (`9c8012f`) | 0 | 0 | 0 | |
| guia (`a2408ac`) | 2 | 9 | 6 | `GroupView, Life, Lifetime, Name, Nodes, Patch, String where` 6 |
| oozx `emulator` (`0d03449ad`) | 18 | 66 (96 antes del criterio) | — | `ImmutableOpcodeReference, OpcodeReference, Register` 14, `int carry, int value1, int value2` 12 |
| oozx `machine` (`0d03449ad`) | 4 | 11 (17 antes del criterio) | — | `String iconFile, String text, String tooltip` 4, `BufferedImage picture, ScreenContext, int height, int width` 3 |

Contra F0 (c) (tríos / firmas: cerco 10/44, chuin 9/14, guia 39/22): mucho menos, por el criterio de las firmas
decididas en otro lado y por el grupo maximal (varios tríos de F0 son un solo grupo). Chuin queda en 0: sus grupos
(`String text, int column, int row`) viajan en implementaciones de una misma interfaz.

En los goldens solo se agregan líneas (el caso nuevo; el corpus de `cerco` no da hallazgos de esta regla).

## 4. Muestra (F12), contada por grupo

Un solo juez (el agente que implementó), sobre el mensaje y una mirada al código; falta el segundo juez del análisis
§5.6. Se cuenta por grupo, no por sitio: los sitios de un grupo comparten el juicio.

| grupo | sitios | juicio | ¿tipo sugerido correcto? |
|---|---|---|---|
| cerco `List<SourceFile> files, List<SourceFile> tests, String label` (cadena de constructores de `Scope`) | 3 | discutible | ya no sugiere `Scope`; no hay tipo y no hay nombre débil |
| guia `GroupView, Life, Lifetime, Name, Nodes, Patch, String where` (6 constructores) | 6 | verdadero | — (`GroupViewContext`, débil) |
| guia/vigia `Instant at, String key, String work` | 3 | verdadero | — |

3 grupos: 2 verdaderos, 1 discutible.

Diez sitios de oozx, uno o dos por grupo:

| sitio | grupo | juicio |
|---|---|---|
| emulator `Adc(OpcodeReference, ImmutableOpcodeReference, Register)` | destino, fuente y bandera en 16 constructores de instrucciones | verdadero (operandos de una operación binaria) |
| emulator `Add(...)` | ídem | verdadero (mismo grupo) |
| emulator `Cpd(Register, Register, RegisterPair, RegisterPair, Memory, IO)` | `IO, Memory, Register, RegisterPair` en 9 instrucciones de bloque | verdadero |
| emulator `Binary16BitsAluOperation.execute(Register, int, int, int)` | `Register, int value1, int value2` | verdadero (operandos de la ALU con su bandera) |
| emulator `BIT(OpcodeReference, int, Register, Register)` | `OpcodeReference, Register, int n` | verdadero |
| emulator `PhaseProcessorBase.contend(int, int, int, Kind)` | `Kind, int times, int tstates` | verdadero probable |
| emulator `CachedInstructionFetcher(State, OpcodeConditions, InstructionFactory, boolean)` | configuración de los fetchers | discutible (inyección de dependencias) |
| machine `EmulatorInternalFrame.iconButton(String, String, String)` | `String iconFile, String text, String tooltip` | verdadero |
| machine `Scaler.scale(BufferedImage, int, int, ScreenContext)` | `BufferedImage picture, ScreenContext, int height, int width` | discutible (firma del rol; el tamaño ya viaja en `ScreenContext`) |
| machine `ContendedWiring(MemoryBus, Ula, Display, SpectrumZ80Clock)` | `MemoryBus, SpectrumZ80Clock, Ula` | discutible (cableado de constructores) |

Por grupo en oozx (9 grupos de la muestra): 6 verdaderos, 3 discutibles, 0 falsos. Con cerco/guia: 8 de 12 grupos
verdaderos, por debajo del 8 de 10 del protocolo.

## 5. Calibración (segunda vuelta)

Plan: `wiki/plans/cerco-gramatica-calibracion-plan.md`; mediciones en
`/home/fernando/detodo/cerco-sondas/calibracion/<fase>/`.

| fase | ajuste | cerco | chuin | guia | oozx emulator | oozx machine |
|---|---|---|---|---|---|---|
| F0–F4 | (ajustes de `primitive-where-type-exists`; esta regla sin diff) | 3 | 0 | 9 | 66 | 11 |
| F5 | nombres numerados genéricos (`ConceptName`) | 3 | 0 | 9 | 65 | 11 |

**F5**: sale un solo hallazgo, oozx `AluOperation.calculate3Values(int, int, int)` con el grupo `int value1, int
value2, int value3` (todo genérico; falso). Los grupos verdaderos de la muestra quedan: `Register, int value1, int
value2` (6 sitios, `Register` es del proyecto) y los demás.
