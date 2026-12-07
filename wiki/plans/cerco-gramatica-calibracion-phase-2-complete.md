# Calibración — F2 completa: `primitive-where-type-exists` deja afuera al método que construye el tipo

## Antes de escribir

`BaselineStore.counted(String rule, Narrowing narrowing)` cumple **las dos formas** de la definición: devuelve
`CountedLedger` y hace `new CountedLedger(this, rule, narrowing)`.

## Cambio

- `rules/Loose`: nuevo componente `builds` (los tipos que el lugar construye, por nombre simple: el que devuelve y
  los que hace con `new`; vacío para un tipo) y `builds(Declared)`. `mayTake` excluye los tipos construidos (vale
  para (a) y (b)).
- `rules/PrimitiveWhereTypeExists`: `builds(MethodDeclaration)`; `whole` no informa nada si el método construye un
  tipo que guarda alguna de sus corridas; `holders(run, fitting)` sale de `whole`. `loose` pasa a recibir el
  `Where` (de `GatheringRule.where`) para quedar en 4 parámetros (`method-parameters` del autochequeo).

**Desvío de la definición del plan** ("si otro tipo guarda las partes, ese sí se informa"): la primera versión lo
hacía y el diff ganaba 4 claves (el mismo lugar con otro tipo: `Key.finding` → `Measure`, `TextToolkit.point` →
`TextArea`, `TextToolkit.area` → `TextPoint`, `TextDesktop.move` → `TextSize`; juzgadas 3 falsas y 1 discutible),
contra la aceptación "solo pierde líneas". Se cambió a: el método que construye un tipo que guarda sus partes no
recibe ningún hallazgo de (a). Un método que construye un tipo **ajeno** a sus partes sigue informando el que las
guarda (test).

## Tests (`T/rules/CalibratedCandidatesTest`)

- `aMethodOfAnotherTypeThatBuildsTheTypeIsNotToldToReceiveIt`: la forma de `BaselineStore.counted`, una afirmación
  por forma (devuelve el tipo; hace `new`).
- `aMethodThatBuildsAnotherTypeStillNamesTheTypeThatHoldsThePartsButOneThatBuildsAHolderNamesNone`: construir
  `Line` sigue informando `TextPoint`; construir `TextPoint` no informa `Cell`.
- Siguen verdes los de F1 (`Toolkit.point` de interfaz que devuelve `Point`, `Screen.write`, `Text.add`) y el de
  fábricas estáticas de `ModelCandidatesTest` (sin cambios).
- Suite: 656 tests, verde.

## Medición (`K/calibracion/f2/`, diff por clave contra f1)

| proyecto | antes | después | claves perdidas | claves nuevas |
|---|---|---|---|---|
| cerco | 34 | 21 | 13 | 0 |
| chuin | 38 | 31 | 7 | 0 |
| guia | 24 | 22 | 2 | 0 |
| oozx emulator | 45 | 38 | 7 | 0 |
| oozx machine | 54 | 47 | 7 | 0 |

Las otras dos reglas, sin diff. Ninguna lectura cambia.

## C2

1. Sale `BaselineStore.counted` (único "sale en F2" de la muestra).
2. Quedan con su clave `Toolkit.area`, `Toolkit.point`, `Screen.write`, `Toolkit.screen`, `Desktop.bind`,
   `Text.add`, `Template.text` (las dos formas).
3. Son 36 líneas (más de 20): se juzgaron las 10 primeras fuera de la muestra, todas de cerco (`RunLog.waits`,
   `ExemptionEntry.exemption`, `Key.finding`, `Where.finding`, `Declarations.Members.of`, `DecisionDiagnosis.read`,
   `DecisionReader.asked`, `Place.finding`, `RuleCatalog.surface`, `TypeTestDiagnosis.read`): 10 falsas, fábricas
   del tipo que nombraban. Todas las 36 cumplen la definición por construcción (devuelven o hacen `new` de un
   tipo que guarda la corrida).
4. Solo pierde líneas.

## Goldens

Solo pierden: `findings-default.txt` −8, `findings-strict.txt` −10 (dos más de fuentes de test),
`reports/survey-corpus.txt` −8 con dos líneas de módulo reescritas (`concept-without-a-class` 12 → 6 en `rules`,
13 → 11 en la raíz). Sin cambios de mensajes ni fichas de regla. `frozen.txt` sin cambios.
