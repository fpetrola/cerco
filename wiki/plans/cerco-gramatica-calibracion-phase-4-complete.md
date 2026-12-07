# Calibración — F4 completa: cobertura de la corrida, variante v2 adoptada

## Medición de variantes (sin tocar la regla)

`CalibrationMetricTest.coverageOfTheRunsOfEachProject` escribe `K/calibracion/f4-variantes/<proyecto>/coverage.txt`:
por hallazgo de (a) después de F3, partes / campos del tipo, récord, solo accesores y las tres variantes.

| proyecto | (a) tras F3 | v1 (todos) | v2 (todos menos uno) | v3 (récord o sin operaciones) |
|---|---|---|---|---|
| cerco | 11 | 5 | 7 | 6 |
| chuin | 31 | 15 | 25 | 15 |
| guia | 22 | 1 | 9 | 10 |
| oozx emulator | 38 | 2 | 5 | 12 |
| oozx machine | 36 | 14 | 28 | 6 |
| total | 138 | 37 | 74 | 49 |

Muestra: `Toolkit.area`, `Toolkit.point`, `Screen.write`, `Toolkit.screen` quedan con las tres. `Text.add` →
`Word` (verdadero, 2/3) sale con v1 y v3: **v1 y v3 no cumplen C2**. `Desktop.bind` (discutible, 2/3, clase) sale
con v1 y v3; `Template.text` → `OwedLedger.Entry` (discutible, 2/3, récord) solo con v1. Con v2 no sale ningún
sitio de la muestra. Los casos de la ficha §3 (`→ At`, `→ DefaultInstructionFactory`) ya habían salido en F2.

Elegida **v2**: única que no pierde un "queda". C2-3 sobre las 10 primeras líneas que saca (cerco
`Exemption.covers` → `Finding`, `Project.answerOf`, `ExplainText.render`, `Vocabulary.onlyIn`; chuin
`Toolkit.console` → `TextConsole`, cinco `(Screen, int column, int row, …)` → `Painter`): 8 falsas, 2 discutibles,
0 verdaderas. Ojo: v2 no saca los dos discutibles de la muestra que motivaron la fase; lo que saca está todo fuera
de la muestra.

## Cambio (TDD)

- Test `CalibratedCandidatesTest.aRunThatLeavesOutMoreThanOneFieldOfTheTypeIsNotItsParts`: 2 partes de un tipo de
  4 → nada; 2 de 3 → hallazgo. Los de lo que queda (`Toolkit.area`, `Toolkit.point`, `Screen.write`, `Text.add`)
  ya estaban (F1) y siguen verdes.
- `PrimitiveWhereTypeExists.whole`: el primer tipo que guarda la corrida más larga tiene que tener a lo sumo un
  campo más que la corrida (`LEFT_OUT = 1`); si no, no hay hallazgo. La primera versión probaba entonces corridas
  más cortas y ganaba 6 claves (5 `→ TextPoint` en chuin, `Scaler.at → EmptyIcon` en oozx): contra "solo pierde",
  se cambió a no probar más cortas.
- Suite: 660 tests, verde.

## Medición (`K/calibracion/f4/`, contra f3)

| proyecto | antes | después | perdidas | nuevas |
|---|---|---|---|---|
| cerco | 21 | 17 | 4 | 0 |
| chuin | 31 | 25 | 6 | 0 |
| guia | 22 | 9 | 13 | 0 |
| oozx emulator | 38 | 5 | 33 | 0 |
| oozx machine | 47 | 39 | 8 | 0 |

Las 64 claves perdidas son exactamente las que la variante v2 sacaba. Las otras dos reglas, sin diff. Ningún
"queda" de la muestra se pierde.

## Goldens

Solo pierden: `findings-default.txt` −4, `findings-strict.txt` −7, `reports/survey-corpus.txt` −4 con dos líneas
de módulo reescritas (`concept-without-a-class` 6 → 5 en `rules`, 11 → 8 en la raíz). Mensajes y fichas de regla
sin cambios.
