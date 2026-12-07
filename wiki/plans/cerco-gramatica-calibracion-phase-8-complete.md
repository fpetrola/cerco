# Calibración — F8 completa: rúbrica y cableado de `parameters-travel-together`

## Rúbrica y rejuicio

En `doc/reglas/parameters-travel-together.md` §5: tres preguntas (partes usadas juntas; operación propia; misma forma,
mismo juicio) y el rejuicio de los 12 grupos de F12 al lado del original. Cambia uno: la cadena de `Scope` de cerco
pasa de discutible a verdadero (misma forma que `Adc`). Tras F8: 11 grupos, 9 verdaderos, 2 discutibles
(`CachedInstructionFetcher`, `Scaler.scale`).

## Cableado (TDD)

- Paso 5, antes del código: `MemoryBus, SpectrumZ80Clock, Ula` en oozx lo llevan solo tres constructores
  (`ContendedWiring`, `Cpu`, `SpeccyPhaseProcessor`) de tipos sin familia común ni métodos que lo lleven.
- `CarrierIndex.largest`: el grupo más grande del método no cuenta si todas sus partes son tipos del proyecto y
  solo lo llevan constructores de tipos que no son de una familia (`Project.family` del primero contiene a todos).
  Se decide sobre el más grande: la primera versión probaba el siguiente más chico y re-clavaba
  `TableBasedOpCodeDecoder` (`… | Memory, OpcodeConditions, State`); contra "solo pierde", se cambió.
  `Carrier.simpleType()`, `Carrier.constructs()`.
- Tests (`CalibratedCandidatesTest`): la forma de `ContendedWiring` → nada; una familia de constructores (`Adc`),
  un primitivo entre colaboradores (guia, `BIT`), un grupo que también lleva un método, y
  `String iconFile, String text, String tooltip` → siguen. Suite: 675 tests, verde.

## Medición (`K/calibracion/f8/`, contra f6; F7 no dejó código)

| regla | cerco | chuin | guia | oozx emulator | oozx machine |
|---|---|---|---|---|---|
| `parameters-travel-together` | 3 | 0 | 9 | 65 → 61 | 11 → 8 |

Las otras dos reglas, sin diff. Salen 7, ninguno entra: los 3 del sitio de la muestra (machine) y en emulator `RST`,
`MemoryPlusRegister8BitReference`, `CachedMemoryPlusRegister8BitReference` (discutibles) y `TableBasedOpCodeDecoder`
(falso). Ningún grupo verdadero de la muestra sale. C2 cumple.

## Variante solo medida (cadena a `super`)

`CalibrationMetricTest.chainsToSuperOfEachProject`, salida `K/calibracion/f8-cadena/`: si los constructores que pasan
el grupo entero a `super(...)` no contaran, saldrían la cadena de `Scope` (cerco), el grupo de guia (verdadero),
`Adc` y `BIT` (verdaderos) y otros 6 grupos de oozx emulator; queda `Cpd`. Tabla en la ficha. La regla no cambia.

## Goldens

Ninguno cambia.
