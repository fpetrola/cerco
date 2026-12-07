# Ficha: `state-asked-across-methods` (candidata)

Estado: **adoptada en 0.15.0** por decisión de Fernando (2026-11-11), después de medirla en un segundo proyecto.

## 1. Definición

Un campo de instancia que su propia clase testea en 3 o más métodos, como bandera (solo, negado, unido con `&&` o
`||`) o comparado con una constante con nombre. No cuentan los nombres que el método declara como parámetro o local.
Un hallazgo por campo.

Modelo que falta, según quién lo cambia: si algún método lo asigna, `state-without-an-object` (un objeto por estado);
si solo se fija al construir, `variation-as-data` (una subclase o una estrategia por valor: la *tag class*).

Origen: el plan (§7.2, regla 12). Es el *state checking* de JDeodorant extendido a booleanos.

## 2. Sondeo (oozx `87e376742`, cerco 0.15.0)

| grupo | hallazgos |
|---|---|
| `emulator` | 1 |
| `machine/*` | 2 |
| `translation/*` | 6 |

No separa por tasa.

## 3. Muestra: los 3 de `emulator` y `machine`, juzgados por Claude

| sitio | lectura de cerco | juicio |
|---|---|---|
| `ObservableRegister.listening` (4 métodos) | estado | verdadero: el registro espiado escucha o no, y cada operación pregunta |
| `AttachedFrame.compact` (3 métodos) | estado | verdadero |
| `Edge.flat` (5 métodos: `across`, `along`, `laid`, `run`, `thickness`) | un tipo fijo al construir | **verdadero**, y es deuda que dejó Claude al crear `Edge`: horizontal y vertical son dos clases de borde |

3 verdaderos de 3.

## 4. Decisión

No cumple la condición de separar, y la muestra es chica. Dos salidas: bajar el umbral a 2 métodos y volver a
sondear, o dejarla como evidencia de `enum-decided-across` y `absence-as-state`.

## 5. Segundo proyecto: oozx-plugins (0.15.0)

En oozx-plugins (74 módulos, 64 mil líneas, casi todo escrito por el agente) da **35**: 0,54 por mil líneas, contra
0,06 en `emulator`. Muestra de 7, juzgada por Claude: `WdFdc.direction` e `idMark`, `SetPiece.kind`,
`MultifacePeripheral.model`, `SensibleScheme.dead` (6 métodos) y `throwIn`, `GolpeScheme.dead`: los 7 verdaderos.

Cambia la decisión de §4: **propuesta para adoptar**. Con dos proyectos separa 9 veces y pasa de 3 casos reales.

## Paso 2 de la gramática (F5): la regla sigue al campo, no a la forma

P03 no se construyó como regla nueva: F0 dio cero en cerco, chuin y guia, y el coordinador decidió extender esta
(no es decisión del usuario; queda para la pausa de F12). Desde este cambio cuenta como pregunta sobre un campo,
además del campo pelado y de su comparación con una constante con nombre:

- una consulta sí/no del campo (`mode.isRaw()`, `hasX()`, `canX()`), salvo la lista cerrada de la JDK
  (`isEmpty()`, `isPresent()`, `hasNext()`...);
- una consulta sin argumentos del campo comparada con una constante con nombre (`shape.kind() == Kind.ROUND`,
  también con `equals`);
- una consulta de la propia clase cuyo cuerpo entero es `return` de una prueba de un solo campo, sin llamadas salvo
  `equals` ni ternario (`isPaid()` que devuelve `status == Status.PAID`): cuenta como el campo, y el detalle la nombra
  ("; through isPaid()").

Preguntas distintas sobre un mismo campo suman en un hallazgo; la clave no cambia (`archivo|Tipo.campo`). La lectura
agrega un nombre sugerido (`OrderState` si el campo cambia, `ReaderStrategy` si se fija al construir), marcado como
sugerencia, y el "no es arreglo" nombra las salidas probadas.

| salida barata | resultado (test en `StateAskedExitsTest`) |
|---|---|
| `isPaid()` que esconde la prueba | sigue siendo el campo |
| un envoltorio con otro nombre en cada lugar | sigue siendo el campo, un hallazgo |
| la pregunta mudada a otra clase (`order.isPaid()` en 3 métodos de `Checkout`) | `method-ignores-its-object` (candidata) si esos métodos no usan su objeto; si lo usan, **salida abierta** |
| un `Map` de cada valor a una lambda | `dispatch-by-key` (candidata sostenida en el autochequeo) |
| un `OrderState` hueco que solo responde `isPaid()`, preguntado en cada método | sigue siendo el campo (`state`) |

Conteo con la extensión: cerco 0, chuin 0, guia 0 (antes: 0 / 0 / 0). En los goldens no aparece ni se va ningún
hallazgo: cambian la lectura de los dos de `smells/CandidatesTest/aFieldTestedInThreeMethodsIsAStateOrAKind` (suman
el nombre sugerido) y el "no es arreglo" de la ficha en `rule-cards.txt`. Falta la parte 5 de D11 (la familia
existente del tipo del campo): la regla es por archivo y no ve el índice.
