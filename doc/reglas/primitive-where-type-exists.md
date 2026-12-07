# Ficha: `primitive-where-type-exists` (candidata)

Estado: **candidata** del paso 2 de la gramática (F10).

## 1. Definición

Las partes de un tipo que el proyecto ya declara, pasadas o guardadas sueltas. Dos formas:

- **(a) partes adyacentes**: parámetros de un método, o campos de un tipo, consecutivos, cuyos nombres y tipos son 2
  o más campos de un tipo del proyecto (`int column, int row` con `Point(int column, int row)`). Se toma la corrida
  más larga y el tipo que la guarda con menos campos (`Fitting.holding`). Modelo `concept-without-a-class`,
  Preserve Whole Object.
- **(b) primitivo nombrado por el tipo con un sufijo** (`String ruleId`, `gameName` con `Rule`, `Game` en el
  proyecto) en 2 o más lugares (parámetros o campos). Modelo `value-without-a-type`.

Clave `archivo|<miembro>|<tipo existente calificado>` (en (b) se agrega el nombre del parámetro, para que dos partes
de un mismo lugar que nombran el mismo tipo no compartan clave: desvío menor de D3).

No cuentan: constructores, fábricas (estáticos que devuelven su propio tipo), miembros del tipo mismo o de un tipo
anidado en él; corridas cuyos nombres son todos genéricos; un nombre de tipo de librería que el archivo importa
(`java.io.File`).

**F8 y F10 sobre el mismo concepto**: gana F10 (plan, paso 4) cuando el nombre lleva sufijo y el tipo existe;
`concept-as-primitive` ya no cuenta esas firmas. **Desvío conservador**: la palabra pelada (`String rule`, `int row`)
con el tipo existente se queda en F8, cuya lectura ya nombra el tipo ("already exists: take it there"). Medido: con
la palabra pelada en F10, chuin daba 23 `int row` → `Row` y cerco 11 `int at` → `At`, falsos a simple vista.

`plural-name` marcaba esta clase (por "Exists" y un `Set` estático); la lista de primitivos se mudó a
`Carrier.Part.primitive()`. Falso positivo de `plural-name` sobre un verbo en tercera persona, anotado para F12.

## 2. Salidas

| salida barata | resultado (test en `ModelCandidatesTest`) |
|---|---|
| crear el tipo y seguir pasando el primitivo | sigue rojo (F8 con la palabra pelada; F10 con el sufijo) |
| construir el tipo y desarmarlo en la línea siguiente | queda en el "no es arreglo"; no se probó una regla que lo vea: **salida abierta** |

## 3. Sondeo (cerco F10)

| proyecto | hallazgos | (a) partes | (b) nombres | primeros de (b) |
|---|---|---|---|---|
| cerco | 99 | 78 | 21 | `String ruleId` 21 |
| chuin (`9c8012f`) | 48 | 48 | 0 | |
| guia (`a2408ac`) | 41 | 41 | 0 | |
| oozx `emulator` (`0d03449ad`) | 68 | 68 | 0 | |
| oozx `machine` (`0d03449ad`) | 82 | 73 | 9 | `String gameName` 6, `gameId` 2, `gamePath` 1 |

Contra r2 (31 veces en 7 archivos de chuin) y r6 (`ruleId` 10 en cerco): más, porque cerco creció y (a) toma 2
partes de un tipo que tiene más (`Decision decision, Project project` → `At`; `Register flag, Register r, Memory
memory` → `DefaultInstructionFactory`). Esos son candidatos a falso positivo: queda para la muestra de F12 si (a)
debe pedir que la corrida cubra el tipo entero o casi.

Con la regla, `concept-as-primitive` baja en cerco de 193 a 176, en guia queda 35, en machine de 254 a 246.

## 4. Goldens

Salen 9 líneas de `concept-as-primitive` de cada golden de hallazgos (y 9 de `reports/survey-corpus.txt`): las
firmas de `String ruleId` del corpus `cerco` (`Ledger.openFor`, `Template.text`, `BaselineStore.read`, `write`,
`readCeilings`, `writeCeilings`, `Signed.releases`, `Survey.Surveyed.of`, `perThousandLines`). Justificación: el
paso 4 del plan (gana F10); las 9 vuelven como `primitive-where-type-exists`. Las dos líneas de módulo de
`survey-corpus.txt` se reescriben con las cuentas nuevas (`concept-without-a-class` 5 → 16 y 7 → 17,
`value-without-a-type` 37 → 39 en el módulo raíz).
