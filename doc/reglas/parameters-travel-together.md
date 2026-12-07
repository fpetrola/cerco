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
| F8 | fuera el cableado de constructores | 3 | 0 | 9 | 61 | 8 |

**F5**: sale un solo hallazgo, oozx `AluOperation.calculate3Values(int, int, int)` con el grupo `int value1, int
value2, int value3` (todo genérico; falso). Los grupos verdaderos de la muestra quedan: `Register, int value1, int
value2` (6 sitios, `Register` es del proyecto) y los demás.

### Rúbrica de juicio (F8)

Tres preguntas que se contestan mirando el código, sin el mensaje de cerco:

1. ¿Las partes se usan **juntas** en los cuerpos (una operación que las combina, una llamada que las recibe a
   todas), o cada una va a un lugar distinto (un campo por parte, un colaborador por parte)?
2. ¿Un tipo con esas partes tendría **alguna operación propia** (algo que hoy se hace afuera con ellas)?
3. ¿La **misma forma** en otro proyecto se juzgó igual? **Misma forma, mismo juicio.** Con la respuesta a la
   pregunta abierta 1 (los constructores de una familia cuentan, r6), una cadena de constructores que pasa el grupo
   a `super(...)` se juzga igual en cerco (`Scope`) y en oozx (`Adc`).

Verdadero: sí a 1 o a 2, y la forma no se juzgó distinto en otro lado. Discutible: no a 1 y a 2 pero el grupo se
repite con sentido (una firma de un rol, una configuración). Falso: colaboradores que solo se guardan.

### Rejuicio de los 12 grupos de F12 con la rúbrica

| grupo | juicio F12 | juicio F8 | por qué |
|---|---|---|---|
| cerco `List<SourceFile> files, List<SourceFile> tests, String label` (cadena de `Scope`) | discutible | **verdadero** | (3) misma forma que `Adc`: una familia que pasa el grupo a su raíz |
| guia `GroupView, Life, Lifetime, Name, Nodes, Patch, String where` | verdadero | verdadero | (1) se pasan juntas a la raíz; (2) el contexto de una vista |
| guia/vigia `Instant at, String key, String work` | verdadero | verdadero | (1) se usan juntas en cada evento |
| oozx `ImmutableOpcodeReference, OpcodeReference, Register` (`Adc`, `Add`…) | verdadero | verdadero | (2) operandos de una operación binaria |
| oozx `IO, Memory, Register, RegisterPair` (`Cpd`…) | verdadero | verdadero | (1) usados juntos en cada instrucción de bloque |
| oozx `Register, int value1, int value2` | verdadero | verdadero | (2) operandos de la ALU con su bandera |
| oozx `OpcodeReference, Register, int n` (`BIT`) | verdadero | verdadero | (2) el bit de una referencia |
| oozx `Kind, int times, int tstates` | verdadero probable | verdadero | (1) juntos en cada contención; (2) `Contention` |
| oozx `InstructionFactory, OpcodeConditions, State, boolean clone` | discutible | discutible | no a 1 (cada parte a su campo), no a 2: configuración de fetchers |
| oozx `EmulatorInternalFrame.iconButton(String iconFile, String text, String tooltip)` | verdadero | verdadero | (1) juntos en cada botón; (2) la descripción de un botón |
| oozx `BufferedImage picture, ScreenContext, int height, int width` | discutible | discutible | firma de un rol; el tamaño ya viaja en `ScreenContext` |
| oozx `MemoryBus, SpectrumZ80Clock, Ula` (`ContendedWiring`) | discutible | sale en F8 | cableado: solo constructores de tipos sin familia común |

El juicio de F12 no se borra (tabla de arriba). Con el rejuicio y el ajuste: 11 grupos en la regla, 9 verdaderos y
2 discutibles.

### F8: cableado de constructores

Definición: un grupo cuyas partes son **todas** de tipos del proyecto y que llevan **solo constructores** de tipos
que **no** son de una misma familia no es un concepto (colaboradores que se inyectan). Se decide sobre el grupo más
grande del método: si ese es cableado, el método no tiene hallazgo (no se baja a un grupo más chico; la primera
versión lo hacía y re-clavaba `TableBasedOpCodeDecoder`). Paso 5 del plan, antes de escribir: en oozx `machine`,
`MemoryBus, SpectrumZ80Clock, Ula` lo llevan solo los constructores de `ContendedWiring` (`ProcessorWiring`), `Cpu`
(`Visitable`) y `SpeccyPhaseProcessor` (`PhaseProcessor`): sin métodos ni familia común; la definición lo saca sin
estirarla.

Medido (`/home/fernando/detodo/cerco-sondas/calibracion/f8/`): salen 7 hallazgos, ninguno nuevo: oozx `machine` los
3 del sitio de la muestra; oozx `emulator` `RST`, `MemoryPlusRegister8BitReference`,
`CachedMemoryPlusRegister8BitReference` (`ImmutableOpcodeReference, Memory, Register`: discutibles, colaboradores de
una instrucción y de dos referencias) y `TableBasedOpCodeDecoder` (`InstructionFactory, Memory, OpcodeConditions,
State`: falso, configuración). Ninguno verdadero.

### Variante solo medida: la cadena a `super(...)` cuenta una vez (pregunta abierta 1 al revés)

`CalibrationMetricTest.chainsToSuperOfEachProject` (`/home/fernando/detodo/cerco-sondas/calibracion/f8-cadena/`):
qué grupos dejarían de viajar si los constructores que pasan el grupo entero a `super(...)` no contaran.

| proyecto | hallazgos tras F8 | encadenados | grupos que saldrían |
|---|---|---|---|
| cerco | 3 | 2 | `List<SourceFile> files, List<SourceFile> tests, String label` (`Scope`) |
| chuin | 0 | 0 | — |
| guia | 9 | 5 | `GroupView, Life, Lifetime, Name, Nodes, Patch, String where` (verdadero) |
| oozx emulator | 61 | 34 | `ImmutableOpcodeReference, OpcodeReference, Register` (14, `Adc`…, verdadero), `OpcodeReference, Register, int n` (`BIT`, verdadero), `AluOperation, OpcodeReference, Register`, `AluOperation, ImmutableOpcodeReference, OpcodeReference, Register`, `Condition, ImmutableOpcodeReference, Register`, `Condition, Memory, Register`, `InstructionFactory, Memory, OpcodeConditions, OpcodeReference, State`, `InstructionFactory, OpcodeConditions, State, boolean clone`; queda `IO, Memory, Register, RegisterPair` |
| oozx machine | 8 | 0 | — |

Contar la cadena una vez se llevaría tres verdaderos de la muestra (`Adc`, `BIT`, el de guia) junto con el
discutible de cerco: es el número para contestar la pregunta 1 en el otro sentido; la regla no cambia.

## 6. Sondeo 0.40.0 y muestra nueva (F10)

Definición al día: §1 más F5 (grupos todos genéricos con número) y F8 (cableado de constructores). Sondeo: cerco 3,
chuin 0, guia 9, oozx emulator 61, oozx machine 8. Muestra nueva: los 9 grupos nunca juzgados (todos de oozx):
4 verdaderos / 5 discutibles con la rúbrica; 0 / 5 / 4 con el juez ciego, que juzga falsas las cadenas de
constructores de instrucciones de la misma forma que `Adc` (pregunta abierta 1). Regresión: los 12 grupos de F12
quedan salvo `ContendedWiring` (F8). Propuesta (seguir candidata) en
`wiki/plans/cerco-gramatica-calibracion-f10-resultados.md`.
