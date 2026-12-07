# Calibración — F6 completa: `concept-as-primitive` distingue el tipo valor del tipo pariente

## Cambio

- `rules/ConceptAsPrimitive.read`: el tipo que lleva el nombre del concepto (`Fitting.named`, sin cambios) se lee
  con `rules/NamedType`: **valor** si guarda solo un campo de instancia del tipo del primitivo (lectura de siempre,
  `EXISTS`); **pariente** si guarda más (hipótesis nueva `PART`: "keeps more than it: it is a part of that type",
  "take the whole type where more than that part is used, and give the part a type of its own"), con
  `SuggestedName.part` (`RuleId`) solo si el tipo da el primitivo bajo exactamente un nombre de sufijo.
- **Choque con librería**: `Carried` recuerda la importación del archivo con el nombre que tomaría el concepto; sin
  tipo del proyecto y con esa importación, la lectura lo dice y no sugiere nombre.
- `Declared.keepsOnly` y `Declared.namesOf` (el autochequeo pide que `Declared` responda, no que se recorran sus
  campos desde afuera); `ConceptWord.part()`.
- Test pedido por la revisión de F4: `FittingTest.theStaticFieldsOfClassesAndRecordsAreNoEnumConstants`
  (`Project.enumsWith` no toma las constantes de clases y récords). `DecisionDiagnosis.owner` no tiene test propio:
  pasa por `enumsWith` y filtra `isEnum`, y armar su caso no era barato.

## Tests

`CalibratedConceptsTest` (nuevo): la forma de cerco (`interface Rule { String id(); RuleCard card(); }`) → pariente
con `RuleId`; con `id()` y `name()` → sin nombre; valor `record Chord(String text)` → como antes; sin tipo →
`Chord` sugerido; `String path` con `import java.nio.file.Path` → sin nombre. `ModelCandidatesTest.
whenTheTypeExistsTheReadingNamesItWithItsSignature` cambia su lectura esperada (fixture `Rule(String id, int
weight)`, ahora pariente). `whenTheTypeExistsASuffixedNameIsTheSecondRulesAndNotTheFirsts` intacto. Suite: 673
tests, verde.

## Medición (`K/calibracion/f6/`, contra f5)

Cuentas y claves iguales en las tres reglas y los cinco proyectos; solo cambian lecturas de `concept-as-primitive`:

| proyecto | "already exists" antes | después: valor / pariente con nombre / pariente sin nombre / choque / nuevo |
|---|---|---|
| cerco | 44 | 5 / 39 / 0 / 0 / 65 |
| chuin | 10 | 10 / 0 / 0 / 0 / 35 |
| guia | 13 | 0 / 0 / 13 / 0 / 22 |
| oozx emulator | 0 | 0 / 0 / 0 / 0 / 170 |
| oozx machine | 13 | 0 / 13 / 0 / 26 / 207 |

Sitios de la muestra: `BaselineStore.enlists`, `CeilingLedger`, `Exemption.covers` ya no dicen que tomen `Rule`
(pariente, `RuleId`). guia `DeclaredAction(String path)`: sigue `Path` sugerido (ningún archivo del concepto importa
`java.nio.file.Path`). Juicio de los 10 primeros parientes en orden: 9 correctos (los `String rule`), 1 no
(`Outcome.noted(String said)` → `SaidInTwoCalls.Said`: homónimo). Por concepto distinto, 6 de 8 (`said` y `spot`
→ `SpotType`, homónimos). Cumple el 8 de 10 de la fase.

Notas: chuin `int row` → `TextListBox.Row` (clase privada que guarda solo `int at`) queda como "valor" por la
definición; es dudoso y va a F10. El primer intento agregaba a cerco dos firmas `String type` (código nuevo de esta
fase) y se renombraron para no sumar deuda.

## Mensaje aprobado que cambia (C5, para F10)

`G/messages/concept-as-primitive.txt`, cada una de las cinco lecturas. Antes:

```
      missing: value-without-a-type, because `String rule` travels in 5 signatures; `Rule(String id, int weight)` already exists: take it there
      do: take that type in each signature instead of the primitive, and move onto it what is done on the primitive
```

Después:

```
      missing: value-without-a-type, because `String rule` travels in 5 signatures; `Rule(String id, int weight)` keeps more than it: it is a part of that type; `RuleId` (a suggested name)
      do: take the whole type where more than that part is used, and give the part a type of its own
```

## Goldens

Cambian solo lecturas de `concept-as-primitive` (mismas claves): `findings-default.txt` y `findings-strict.txt` 5
líneas, `reports/survey-corpus.txt` 5; `rule-cards.txt` suma la hipótesis `PART`; `messages/concept-as-primitive.txt`
(arriba). Ningún golden de regla activa cambia.
