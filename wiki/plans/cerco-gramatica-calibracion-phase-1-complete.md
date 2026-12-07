# Calibración — F1 completa: `primitive-where-type-exists` sin la forma (a) sobre campos

## Cambio

- `rules/Loose.kept()`: el lugar es un tipo (sus partes son campos) cuando su miembro es uno de sus dueños.
- `rules/PrimitiveWhereTypeExists.whole`: la forma (a) solo mira lugares que no son un tipo. La forma (b) sigue
  contando campos.
- `RuleCard`, Javadoc y la hipótesis `WHOLE` dejan de decir "fields" y "keep" para (a).

## Tests

- Nuevo `T/rules/CalibratedCandidatesTest`: hermanos de la muestra reducidos a su forma (chuin `Settle pending, int
  column, int row`; guia `String where, PendingStory story`, `Ink ink, Ink plain`, `Life owned, Patch forget, Nodes
  nodes`; cerco `ReferenceIndex references, Catalog catalog`) → nada; `MoveWindow` → nada (verdadero perdido a
  sabiendas, declarado antes del código); `Toolkit.area`, `Toolkit.point` (interfaz), `Screen.write`, `Text.add`
  siguen con su tipo; `String ruleId` en parámetro y campo sigue siendo (b).
- `ModelCandidatesTest.adjacentFieldsCountAndTheTypeItselfItsNestedConstructorsAndFactoriesDoNot` se partió en
  `adjacentFieldsDoNotCount` (ahora cero) y `theTypeItselfItsNestedConstructorsAndFactoriesDoNotCount` (las otras
  tres afirmaciones, sin cambios).
- Suite: 654 tests, verde.

## Medición (`K/calibracion/f1/`, diff por clave contra f0)

| proyecto | antes | después | claves perdidas | claves nuevas |
|---|---|---|---|---|
| cerco | 51 | 34 | 17 | 0 |
| chuin | 48 | 38 | 10 | 0 |
| guia | 41 | 24 | 17 | 0 |
| oozx emulator | 68 | 45 | 23 | 0 |
| oozx machine | 84 | 54 | 30 | 0 |

Las 97 claves perdidas son de lugares que son un tipo; ninguna de un método ni de (b). Las claves que quedan de (a)
cambian solo la lectura (`receive or keep the type` → `receive the type`). `concept-as-primitive` y
`parameters-travel-together`: sin diff en los cinco proyectos.

## C2

1. Sale lo que venía a sacar: los 10 sitios de hermanos de la muestra y `MoveWindow` ya no están.
2. No pierde verdaderos sin decirlo: `Toolkit.area`, `Toolkit.point`, `Screen.write`, `Toolkit.screen`,
   `Desktop.bind`, `Text.add`, `BaselineStore.counted`, `Template.text` siguen con su clave. El único verdadero
   perdido es `MoveWindow`, declarado.
3. Fuera de la muestra, las 10 primeras líneas perdidas del diff ordenado (todas de cerco): 8 falsas, 2
   discutibles, 0 verdaderas (detalle en la ficha §6).
4. El diff es el declarado: solo pierde líneas, todas de tipos.

## Goldens

- `findings-default.txt`, `findings-strict.txt`: −14 líneas cada uno, todas de `primitive-where-type-exists` en
  tipos (cerco y los casos `aGroupOfFieldsSeveralTypesKeep`, `dataInOneClassAndTheWorkInAnother`); las de métodos
  cambian solo la lectura.
- `reports/survey-corpus.txt`: −8 líneas de la regla; dos líneas de módulo reescritas (`concept-without-a-class`
  16 → 12 en `rules` y 17 → 13 en el módulo raíz).
- `rule-cards.txt` y `messages/primitive-where-type-exists.txt`: texto de la ficha (C5: "do: receive, keep or take"
  → "receive or take"; "receive or keep the type" → "receive the type").
- `reports/json.json` se reescribió con otro orden de claves al regenerar (no depende de esta regla) y se dejó como
  estaba.
- Ningún golden de regla activa cambia; `frozen.txt` sin cambios.
