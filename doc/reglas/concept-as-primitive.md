# Ficha: `concept-as-primitive` (candidata)

Estado: **candidata** del paso 2 de la gramática (F8).

## 1. Definición

Un `String`, `int` o `long` de un mismo nombre en 4 o más firmas no privadas (métodos y constructores) de 3 o más
tipos: el nombre es un concepto del dominio que viaja como primitivo. Un hallazgo por firma (D2), con clave
`archivo|<miembro>|<tipo nombre>`. El detalle cuenta firmas, tipos y las operaciones binarias (aritmética,
comparación, concatenación) hechas sobre el parámetro en esos cuerpos.

- No cuentan: firmas privadas; firmas con `@Override` (la heredada cuenta una vez, en quien la declara; conservador:
  también se descarta el `@Override` de un método de librería); los 19 nombres genéricos de `ConceptName`.
- Las llamadas sobre el parámetro (`rule.isEmpty()`, `rule.equals(...)`) no cuentan como operaciones: solo los
  operadores binarios, como dice el plan. Anotado como conservador.
- `RepeatedRule` gana un gancho `enough(Shared)` para pedir los 3 tipos además de los 4 miembros.

El detalle nombra las tres primeras firmas (y cuántas más) y desglosa las operaciones: aritmética, comparación y
concatenación (un `+` sobre un `String`). Modelo que falta: `value-without-a-type`. Lectura: si el índice tiene un tipo con el nombre del concepto
(`Fitting.named`), se lo nombra con su firma ("already exists: take it there"); si no, Introduce Value Object con el
nombre sugerido (`ConceptWord.typeName`).

## 2. Salidas

| salida barata | resultado (test en `ModelCandidatesTest`) |
|---|---|
| crear el tipo y seguir pasando el primitivo | sigue rojo, y la lectura nombra el tipo nuevo |
| record mudo que guarda el primitivo y se desarma en cada cuerpo | no es de esta regla ni de `data-without-behaviour`; lo ve `method-ignores-its-object` (candidata) cuando esos métodos no usan su objeto |
| renombrar el parámetro (`addr`, `address`, `a`) | **no se cierra en esta fase** (plan, paso 5); F12 mide cuántos grupos se juntarían por raíz común |

## 3. Sondeo (cerco F8)

| proyecto | conceptos | hallazgos (firmas) | con tipo que ya existe | primeros |
|---|---|---|---|---|
| cerco | 13 | 108 | 44 | `String rule` 20, `String type` 19, `String file` 10, `String detail` 9 |
| chuin (`9c8012f`) | 6 | 45 | 10 | `int column` 10, `int row` 10, `int rows` 8, `int columns` 7 |
| guia (`a2408ac`) | 5 | 35 | 13 | `String where` 9, `String word` 9, `String path` 8 |
| oozx `emulator` (`0d03449ad`) | 20 | 225 | 0 | `int address` 44, `int value1` 26, `int value2` 25 |
| oozx `machine` (`0d03449ad`) | 22 | 254 (246 desde F10) | 21 | `int address` 42, `int port` 39, `int width` 16 |

Cifras de cerco corregidas en F12 (en F8 la cuenta leía también un worktree viejo bajo `.claude/worktrees` y daba
15/193); desde F10 `String ruleId` es de `primitive-where-type-exists`. Contra F0 (b) sin genéricos (cerco 15/131,
chuin 8/91, guia 10/92): en chuin y guia
menos conceptos, porque F0 contaba firmas y la regla cuenta miembros distintos (sobrecargas de un mismo nombre
cuentan una vez en `RepeatedRule`) y descarta `@Override`. `value1`/`value2` de oozx son nombres numerados que la lista de genéricos no
cubre: candidatos a falso positivo, para la muestra de F12.

En los goldens solo se agregan líneas: 43 hallazgos sobre `cerco` en cada golden de hallazgos, el caso nuevo, y en
`reports/survey-corpus.txt` la cuenta `value-without-a-type` pasa de 0 a 6 (módulo `rules`) y de 0 a 37 (módulo
raíz): las dos líneas de esos módulos se reescriben con la cuenta nueva, no se pierde ninguna.

## 4. Muestra (F12)

Un solo juez (el agente que implementó), sobre el mensaje y una mirada al código; falta el segundo juez del análisis §5.6.

| sitio | lo que dice cerco | juicio | ¿tipo sugerido correcto? |
|---|---|---|---|
| cerco `BaselineStore.enlists(String rule)` | 20 firmas; `Rule` ya existe | discutible | no: `rule` es el id de una regla, no una `Rule`; haría falta `RuleId` |
| cerco `CeilingLedger(..., String rule, ...)` | ídem | discutible | no (ídem) |
| cerco `Exemption.covers(String rule, ...)` | ídem | discutible | no (ídem) |
| chuin `Toolkit.window(String title)` | 6 firmas de 5 tipos | discutible | `Title` (sugerido): un rótulo, poco dominio |
| chuin `Toolkit.scrollPanel(View, int columns, int rows)` | `int columns` en 7 firmas | verdadero | no: sugiere `Columns`; el concepto es el tamaño y `TextSize` existe |
| chuin `Screen.paint(int, int, int columns, char)` | ídem | verdadero | no (ídem) |
| guia `DeclaredAction(String path)` | `String path` en 8 firmas de 8 tipos | verdadero | `Path` (sugerido) choca con `java.nio`; el concepto es la ruta declarada |
| guia `KeyedGrove(String where, ...)` | `String where` en 9 firmas | verdadero probable | — |
| guia `Chords.key(String chord)` | 4 firmas de 4 tipos | verdadero | `Chord` (sugerido) |
| guia `KnowledgeReport.word(String file, ...)` | 5 firmas de 3 tipos | discutible | — |

5 verdaderos o probables, 5 discutibles, 0 falsos. El tipo que "ya existe" acierta poco: la palabra pelada encuentra
un tipo del mismo nombre que no es el concepto (`Rule` para ids de regla).

## 5. Calibración (segunda vuelta)

Plan: `wiki/plans/cerco-gramatica-calibracion-plan.md`; mediciones en
`/home/fernando/detodo/cerco-sondas/calibracion/<fase>/`.

| fase | ajuste | cerco | chuin | guia | oozx emulator | oozx machine |
|---|---|---|---|---|---|---|
| F0–F4 | (ajustes de `primitive-where-type-exists`; esta regla sin diff) | 109 | 45 | 35 | 225 | 246 |
| F5 | un nombre genérico con número final sigue siendo genérico (`ConceptName`) | 109 | 45 | 35 | 170 | 246 |
| F6 | tipo valor / tipo pariente / nombre que choca con librería (solo lecturas) | 109 | 45 | 35 | 170 | 246 |

**F5**: salen 55 hallazgos, todos de oozx `emulator` (`int value1` 26, `int value2` 25, `int value3` 4), todos con
dígito final y raíz genérica; las 10 primeras (`calculate2Values1Boolean`, `calculate3Values`, `execute` de las
operaciones de la ALU) juzgadas falsas: `value` numerado no nombra un concepto. `address1` sigue siendo concepto.

**F6**: el tipo que lleva el nombre del concepto se lee contra el primitivo. **Valor** (guarda solo un campo de
instancia del tipo del primitivo, `Chord(String text)`): "already exists: take it there", como antes. **Pariente**
(guarda más): "`Rule { … }` keeps more than it: it is a part of that type", hipótesis nueva (tomar el tipo entero
donde se usa más que esa parte; darle a la parte su tipo), y `<Tipo><Parte>` (`RuleId`) solo si el tipo da el
primitivo bajo exactamente un nombre de sufijo (campo o consulta sin argumentos). **Choque**: sin tipo del proyecto
y con un archivo del concepto que importa un tipo de librería de ese nombre (`java.io.File`), no se sugiere nombre.
Mismas claves en los cinco proyectos; cambian lecturas: cerco 39 (44 "already exists" → 5 valor y 39 pariente:
`String rule` → `RuleId` 20, `operation` → `OperationName`, `member` → `MemberName`, `said` → `SaidName`, `spot` →
`SpotType`), guia 13 (`word` → `Word`, `chord` → `Chord`, parientes sin nombre), oozx `machine` 37 (`property` →
`PropertyName` 13; `file`, `fileName`, `filePath` choque con `java.io.File`, 26). chuin y oozx `emulator` sin
cambios (`int row` → `TextListBox.Row` es "valor": guarda solo `int at`). Juicio de los 10 primeros parientes en
orden (9 `String rule` de cerco y `Outcome.noted(String said)`): 9 correctos; `said` es un homónimo (`Said` es una
llamada, `said` un texto). Por concepto, 6 de 8 (también `spot` → `SpotType` es un homónimo). guia `String path`
sigue sugiriendo `Path`: ningún archivo que lo lleva importa `java.nio.file.Path`.

**F7 (revertida)**: mostrar, cuando no hay tipo con el nombre del concepto, el primer tipo del proyecto que ya guarda
un campo con ese nombre y ese tipo ("`TextSize(int columns, int rows)` already keeps a `columns`"). Medido
(`/home/fernando/detodo/cerco-sondas/calibracion/f7/`): mismas claves, cambian 423 lecturas. Juicio del primer tipo
mostrado, la muestra primero y después en orden: chuin `scrollPanel` / `paint` `int columns` → `TextSize` sí, sí;
chuin `window` `String title` → `Frame` no; guia `path` → `DeclaredName` no; guia `where` →
`PaperStage.PaperGroup` no; guia `file` → `JavaSource` no; cerco `int arguments` → `SaidInTwoCalls.Said` no;
`int ceiling` → `Ceilinged` sí; `String detail` → `Finding` no; `String file` → `Location` sí. **4 de 10**: por
debajo del 8 de 10, se revirtió (código y test). El ruido es el previsto por el plan: un tipo cualquiera que guarda
un campo homónimo (en oozx, `WritePortCommand` para `int port`, `EmptyIcon` para `int width`).

## 6. Sondeo 0.40.0 y muestra nueva (F10)

Definición al día: §1 más F5 (un genérico numerado, `value1`, es genérico; una letra numerada, `x1`, no) y F6
(tipo valor / pariente / choque con librería, §5). Sondeo: cerco 109, chuin 45, guia 35, oozx emulator 170, oozx
machine 246. Muestra nueva de 10 conceptos nunca juzgados (uno de cada 59): 4 verdaderos / 5 discutibles / 1 falso
con mi juicio; 1 / 4 / 5 con el juez ciego. Regresión de la muestra de F12: los 10 sitios quedan; los tres `String
rule` cambian de lectura (pariente, `RuleId`). Salidas abiertas: "renombrar" el primitivo. Detalle y propuesta
(seguir candidata) en `wiki/plans/cerco-gramatica-calibracion-f10-resultados.md`.
