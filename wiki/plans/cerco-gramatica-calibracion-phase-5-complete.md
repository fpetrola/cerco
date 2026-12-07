# Calibración — F5 completa: los nombres numerados son genéricos

## Cambio

`rules/ConceptName.generic()`: un nombre es genérico si lo es sin sus dígitos finales (`value1`, `text2`, `x1`);
`address1`, `port2` no. No se juntan conceptos por raíz. `ConceptName` lo usan solo las tres candidatas
(`ConceptAsPrimitive`, `Carrier`, `PrimitiveWhereTypeExists`, más `ParametersTravelTogether` por `Carrier`).

## Tests (`CalibratedCandidatesTest`)

- `aNumberedGenericNameIsGeneric`; `aNumberedGenericNameIsNoConceptButANumberedConceptIs` (`int value1` en 4 firmas
  de 3 tipos → nada; `int address1` → 4 hallazgos).
- `aGroupOfNumberedGenericNamesIsLeftOutUnlessAPartIsNot`: `Register r, int value1, int value2` y `int carry, int
  value1, int value2` siguen; `int value1, int value2, int x` sale.
- `aRunOfNumberedGenericNamesIsNotThePartsOfAType`: `int value1, int value2` con un récord que los guarda → nada.
- `AstVocabularyTest` (lista fija) sin cambios. Suite: 669 tests, verde.

## Medición (`K/calibracion/f5/`, contra f4)

| regla | cerco | chuin | guia | oozx emulator | oozx machine |
|---|---|---|---|---|---|
| `concept-as-primitive` | 109 | 45 | 35 | 225 → 170 | 246 |
| `parameters-travel-together` | 3 | 0 | 9 | 66 → 65 | 11 |
| `primitive-where-type-exists` | 17 | 30 | 9 | 5 | 40 |

(`primitive-where-type-exists`: sin diff en los cinco.) Solo se pierden líneas; ninguna lectura cambia.

## C2

1. No hay sitios "sale en F5" en la muestra.
2. Los grupos verdaderos de oozx quedan: `Register, int value1, int value2` sigue con sus 6 sitios
   (`Binary16BitsAluOperation.execute` entre ellos).
3. `concept-as-primitive`: las 55 perdidas tienen dígito final y raíz genérica (`value1` 26, `value2` 25, `value3`
   4); las 10 primeras, falsas. `parameters-travel-together`: la única perdida (`int value1, int value2, int
   value3`), falsa.
4. Solo pierde.

## Goldens

Ninguno cambia (el corpus no tiene nombres numerados).
