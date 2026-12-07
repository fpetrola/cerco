# Calibración — F4 completa: cobertura de la corrida, variante v2 adoptada (con la revisión)

## Medición de variantes (sin tocar la regla)

`CalibrationMetricTest.coverageOfTheRunsOfEachProject` escribe `K/calibracion/f4-variantes/<proyecto>/coverage.txt`:
por hallazgo de (a), partes / **campos de instancia** del tipo, récord, solo accesores y las tres variantes. El test
mide los hallazgos que da la regla tal como está; para medir el estado de F3 se corrió con el umbral anulado
(`LEFT_OUT` enorme, sin commitear).

| proyecto | (a) tras F3 | v1 (todos) | v2 (todos menos uno) | v3 (récord o sin operaciones) |
|---|---|---|---|---|
| cerco | 11 | 5 | 7 | 6 |
| chuin | 31 | 15 | 25 | 15 |
| guia | 22 | 1 | 9 | 10 |
| oozx emulator | 38 | 2 | 5 | 12 |
| oozx machine | 36 | 14 | 28 | 6 |
| total | 138 | 37 | 74 | 49 |

Contar solo campos de instancia no cambia ninguna cifra de la tabla (sí denominadores: `Exemption.covers` 2/7 → 2/6,
`Painter` 3/18 → 3/16, `Contention` x/8 → x/7). Muestra: `Toolkit.area`, `Toolkit.point`, `Screen.write`,
`Toolkit.screen` quedan con las tres; `Text.add` → `Word` (verdadero, 2/3) sale con v1 y v3: **v1 y v3 no cumplen
C2**. Con v2 no sale ningún sitio de la muestra (tampoco los discutibles `Desktop.bind`, `Template.text`).

## Cambio (TDD)

- `PrimitiveWhereTypeExists.whole`: el primer tipo que guarda una corrida tiene que tener a lo sumo un campo de
  instancia más que ella (`LEFT_OUT = 1`); si no, se prueba la corrida siguiente, más corta.
- `Declared.instanceFields()` (campos y componentes menos los estáticos) y `Declarations` guarda en `constants` de
  clases, interfaces y récords los nombres de sus campos estáticos (todos los de una interfaz). `constants` solo lo
  leían caminos de enums (`Project.enumsWith`, `DecisionDiagnosis`), que filtran `isEnum`. `Declared` no suma
  componentes (está congelado en 9 en `frozen.txt`).
- `Loose.builds(Declared)`: lo que el método construye se guarda como está escrito (`getNameWithScope`) y se
  compara con el final del nombre calificado: `new Book.Entry(...)` ya no tapa a `Ledger.Entry`. Sin alcance escrito
  sigue siendo por nombre simple (resolver más pediría tipos resueltos).
- Tests nuevos en `CalibratedCandidatesTest`: estáticos que no cuentan (récord y clase con constantes),
  la corrida larga que cubre tapa a la corta (`TextArea` y no `TextPoint`), la larga que no cubre deja pasar a la
  corta (forma `Painter` → `TextPoint`), (b) con `builds` (el método que hace `new Rule` no recibe `ruleId`; los
  otros dos lugares sí), homónimo con alcance (`Book.Entry` / `Ledger.Entry`). El test de C1 busca llamadas a
  `holding` con el parser (sin contar a `Fitting`), no el texto.
- `CalibrationMetricTest`: el nombre de salida es el del directorio, o `<padre>-<directorio>` cuando el padre es un
  proyecto Maven (oozx); dos proyectos con el mismo nombre cortan la corrida.
- Suite: 665 tests, verde.

## Medición (`K/calibracion/f4/`, contra f3)

| proyecto | antes | después | perdidas | re-clavadas (sale/entra) |
|---|---|---|---|---|
| cerco | 21 | 17 | 4 | 0 |
| chuin | 31 | 30 | 1 | 5 |
| guia | 22 | 9 | 13 | 0 |
| oozx emulator | 38 | 5 | 33 | 0 |
| oozx machine | 47 | 40 | 7 | 1 |

Re-clavadas: chuin `KeyCaption.highlight`, `Tint.paint`, `TintRole.paint`, `Caption.highlight`,
`TextCaption.highlight` `Painter` → `TextPoint` (verdaderas: la forma de `Screen.write`); oozx `Scaler.at(int[], int
width, int height, int, int)` `WindowState` → `EmptyIcon` (falsa antes y después: el tamaño de una imagen no es un
ícono vacío). Las otras dos reglas, sin diff.

## C2

1. No hay sitios "sale en F4" en la muestra (eran "decide F4").
2. Ningún "queda" se pierde (`Toolkit.area`, `Toolkit.point`, `Screen.write`, `Toolkit.screen`, `Desktop.bind`,
   `Text.add`, `Template.text`).
3. Las 10 primeras perdidas fuera de la muestra (cerco `Exemption.covers` → `Finding`, `Project.answerOf`,
   `ExplainText.render`, `Vocabulary.onlyIn`; chuin `Toolkit.console` → `TextConsole`; guia
   `Binding.FieldNeeds.group` / `nodes` / `rows`, `Nodes.group` → `Unshown` 2/7): 8 falsas, 2 discutibles
   (`Exemption.covers`, `Toolkit.console`), 0 verdaderas.
4. Pierde líneas y re-clava 6 lugares, declarados y juzgados arriba.

## Goldens

Contra F3 solo pierden: `findings-default.txt` −4, `findings-strict.txt` −6 (con los estáticos fuera de la cuenta,
`SealedSurfaceTest.only` → `Proposal` vuelve a estar, como en F3), `reports/survey-corpus.txt` −4 con dos líneas de
módulo reescritas (`concept-without-a-class` 6 → 5 en `rules`, 11 → 8 en la raíz). Mensajes y fichas de regla sin
cambios; ningún golden de regla activa cambia; `frozen.txt` sin cambios.
