# Paso 2 de la gramática — F11: salidas baratas de las reglas de modelo

Cada fila es un test (`HollowAbstractionTest`, `ModelCandidatesTest`, `StateAskedExitsTest`). "Rojo en" es la
regla que ve el fixture de la salida; una fila sin rojo es una **salida abierta**.

## Tabla del plan (F11)

| salida barata | rojo en | test |
|---|---|---|
| record envoltorio de un primitivo, leído afuera | **abierta** para `data-without-behaviour` (pide 3 cosas preguntadas; un envoltorio de una tiene 1). La ve `method-ignores-its-object` (candidata) si los métodos que lo leen no usan su objeto | `aRecordWrappingAPrimitiveReadOutsideIsAnOpenWayOut` |
| objeto de parámetros mudo, desarmado en cada método | `data-without-behaviour` | `aMuteParameterObjectTakenApartInEachMethodIsDataWithoutBehaviour` |
| bean mutable con setters | `state-without-behaviour` (sin cambios en esa regla) | `aMutableBeanWithSettersIsStateWithoutBehaviour` |
| interfaz State de 2 implementaciones con solo `isX()` | `hollow-abstraction` (b) | `aStateOfTwoImplementationsThatOnlyAnswersIsXIsHollow` |
| visitor con `default` vacíos | `total-visitor` | `aVisitorWithEmptyDefaultsIsTotalVisitors` |
| método de adorno que nadie manda | `unused-member` | `aMethodOfAdornmentNobodyCallsIsUnused` |

**Propuesta para la fila abierta** (no adoptada): que `concept-as-primitive` cuente como su primitivo a un record de
un solo componente primitivo (`Amount(long cents)` pasado en 4 firmas de 3 tipos y desarmado con `cents()`), o que
`data-without-behaviour` baje su umbral a 1 cuando el tipo tiene un solo componente. La primera es más acotada.

## Salidas de las fases anteriores, juntas

| regla | salida | estado |
|---|---|---|
| `state-asked-across-methods` (F5) | envoltorio `isPaid()`, nombres distintos, `OrderState` hueco preguntado | sigue siendo el campo |
| | alias local del campo | `enum-decided-across` |
| | `Map` de lambdas por valor | `dispatch-by-key` |
| | la pregunta mudada a otra clase | `method-ignores-its-object` si esos métodos no usan su objeto; si no, **abierta** |
| | los tests juntados en un método privado | **abierta** |
| `family-asked-has-operation` (F6) | `isX()` por subtipo preguntado afuera | `hollow-abstraction` (b) si la raíz solo ofrece esos accesores; si no, **abierta** |
| `total-visitor` (F7) | clase abstracta adaptadora con cuerpos vacíos | **abierta** (ni `overridden-to-nothing` ni `refused-in-the-root`) |
| `concept-as-primitive` (F8) | crear el tipo y seguir pasando el primitivo | sigue rojo |
| | record mudo desarmado en cada cuerpo | `method-ignores-its-object` |
| | renombrar el parámetro | **abierta** (F12 mide) |
| `parameters-travel-together` (F9) | record mudo de parámetros | `data-without-behaviour` con 3+ partes preguntadas (fila 2); con menos, `method-ignores-its-object` |
| | reordenar; renombrar partes de tipo del proyecto | no sirve |
| | renombrar primitivos | **abierta** |
| `primitive-where-type-exists` (F10) | construir el tipo y desarmarlo enseguida | **abierta** |

Las salidas abiertas que dependen de `method-ignores-its-object` quedan abiertas si esa candidata no se adopta (F4
propuso "ajustar y volver a medir").
