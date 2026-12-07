# Calibración — F3 completa: `Fitting.holding` desempata por récord y por tipo sin operaciones

## Cambio

`project/Fitting.holding`: menos campos de más → **récord** → **tipo cuyas operaciones heredables son todas
accesores o ninguna** (`Declared.hollow()`, que ya existía) → nombre simple → nombre calificado. Determinista; no
pide nada nuevo al índice.

## Tests

- `FittingTest.withAsManyFieldsARecordComesFirstThenATypeWithoutOperationsThenByName`: `TextSize` (récord) antes
  que `MoveWindow`; `Area` (récord), `Size` (solo un accesor), `MoveWindow` (con `run()`), en ese orden aunque el
  alfabeto diga otra cosa. Los tests de orden existentes no cambiaron.
- `CalibratedCandidatesTest.theRecordThatHoldsThePartsIsNamedBeforeATypeThatWorksWithThem`: la forma de chuin
  `Toolkit.screen(int columns, int rows)` nombra `TextSize`.
- `ModelCandidatesTest.aTypeThatAlreadyHoldsThemIsNamed` (`parameters-travel-together`) sigue nombrando `Cell`.
- C1 afirmado: `CalibratedCandidatesTest.onlyCandidatesAskWhichTypesHoldAGroup` (los únicos que llaman a
  `.holding(` en `src/main/java` son `ParametersTravelTogether` y `PrimitiveWhereTypeExists`, y ninguna de las
  dos está en el catálogo activo).
- Suite: 659 tests, verde.

## Medición (`K/calibracion/f3/`, contra f2)

Ningún hallazgo sale ni entra; las cuentas no cambian (cerco 21, chuin 31, guia 22, oozx 38 / 47). Cambia el tipo
(y con él la clave) en 6 lugares de chuin, todos `MoveWindow` → `TextSize`: `Toolkit.screen` (sitio de la
muestra), `Toolkit.scrollPanel`, `ScrollPanel.scroll`, `TextScrollPanel.scroll`, `TextToolkit.screen`,
`Demo.run`. Juzgados los 6: mejores (el concepto es el tamaño; `MoveWindow` es un visitante que mueve ventanas).
`concept-as-primitive` y `parameters-travel-together`: sin diff en los cinco proyectos.

## Goldens

Ninguno cambia (el corpus no tiene empates de este tipo).
