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

Modelo que falta: `value-without-a-type`. Lectura: si el índice tiene un tipo con el nombre del concepto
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
| cerco | 15 | 193 | 85 | `String rule` 29, `String type` 25, `String file` 18, `String ruleId` 17 |
| chuin (`9c8012f`) | 6 | 45 | 10 | `int column` 10, `int row` 10, `int rows` 8, `int columns` 7 |
| guia (`a2408ac`) | 5 | 35 | 13 | `String where` 9, `String word` 9, `String path` 8 |
| oozx `emulator` (`0d03449ad`) | 20 | 225 | 0 | `int address` 44, `int value1` 26, `int value2` 25 |
| oozx `machine` (`0d03449ad`) | 22 | 254 | 21 | `int address` 42, `int port` 39, `int width` 16 |

Contra F0 (b) sin genéricos (cerco 15/131, chuin 8/91, guia 10/92): los mismos conceptos en cerco; en chuin y guia
menos conceptos, porque F0 contaba firmas y la regla cuenta miembros distintos (sobrecargas de un mismo nombre
cuentan una vez en `RepeatedRule`) y descarta `@Override`. Más firmas en cerco que en F0: cerco creció (586
archivos) y los constructores cuentan. `value1`/`value2` de oozx son nombres numerados que la lista de genéricos no
cubre: candidatos a falso positivo, para la muestra de F12.

En los goldens solo se agregan líneas: 43 hallazgos sobre `cerco` en cada golden de hallazgos, el caso nuevo, y en
`reports/survey-corpus.txt` la cuenta `value-without-a-type` pasa de 0 a 6 (módulo `rules`) y de 0 a 37 (módulo
raíz): las dos líneas de esos módulos se reescriben con la cuenta nueva, no se pierde ninguna.
