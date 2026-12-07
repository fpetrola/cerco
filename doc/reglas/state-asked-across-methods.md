# Ficha: `state-asked-across-methods`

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
(no es decisión del usuario; queda para la pausa de F12). Ampliaciones respecto de 0.37.0, todas sobre la misma
clave (`archivo|Tipo.campo`):

1. **Consulta sí/no de un campo** (`mode.isRaw()`, `hasX()`, `canX()`) como bandera de la condición.
2. **Consulta sin argumentos de un campo contra una constante con nombre** (`shape.kind() == Kind.ROUND`).
3. **`equals` contra una constante con nombre**, del campo o de su consulta (`kind.equals(Kind.TAPE)`,
   `Kind.ROUND.equals(shape.kind())`); antes solo contaban `==` y `!=`.
4. **Envoltorio de la clase**: una consulta sin argumentos cuyo cuerpo entero es `return` de una prueba de un solo
   campo, sin llamadas salvo `equals` ni ternario (`isPaid()` → `status == Status.PAID`) cuenta como el campo; el
   detalle la nombra ("; through isPaid()").
5. **`this.x` con un local o parámetro homónimo** cuenta como el campo (antes se descartaba por el nombre).
6. Preguntas distintas sobre un mismo campo suman en un hallazgo.

No cuentan: una consulta de valor o de la lista cerrada de la JDK (`isEmpty`, `isPresent`, `size`, `length`, `get`,
`ordinal`, `name`, `count`...), ni **cualquier consulta de un campo cuyo tipo es de la JDK** (importado o escrito
desde `java.`/`javax.`, o un tipo de `java.lang` nombrado pelado): `items.size() == MAX`, `name.length() == LIMIT`,
`counter.get() == LIMIT`, `socket.isClosed()`, `executor.isShutdown()`, `lock.isLocked()`. Un tipo de librería
que no es de la JDK sí cuenta (`com.lib.Socket`); la regla es por archivo y no distingue "del proyecto" de
"de otra librería".

La lectura agrega un nombre sugerido (`OrderState` si el campo cambia, `ReaderStrategy` si se fija al construir),
marcado como sugerencia, y el "no es arreglo" nombra las salidas probadas.

| salida barata | resultado (test en `StateAskedExitsTest`) |
|---|---|
| `isPaid()` que esconde la prueba | sigue siendo el campo |
| un envoltorio con otro nombre en cada lugar | sigue siendo el campo, un hallazgo |
| un `OrderState` hueco que solo responde `isPaid()`, preguntado en cada método | sigue siendo el campo (`state`) |
| un `Map` de cada valor a una lambda | `dispatch-by-key` (candidata sostenida en el autochequeo) |
| alias local (`Status s = status; if (s == Status.NEW)`) | no es de esta regla; la ve `enum-decided-across` (activa) |
| la pregunta mudada a otra clase (`order.isPaid()` en 3 métodos de `Checkout`) | `method-ignores-its-object` (candidata) si esos métodos no usan su objeto; si lo usan, **salida abierta** |
| todos los tests juntados en un método privado que los demás llaman (`rate()` con dos `if`) | **salida abierta**: pregunta un solo método; ni esta ni `enum-decided-across` la ven (un envoltorio de una sola prueba sí es el campo) |

### Conteo con la extensión

| proyecto | antes (6c5f81c) | después |
|---|---|---|
| cerco | 0 | 0 |
| chuin (`9c8012f`) | 0 | 0 |
| guia (`a2408ac`) | 0 | 0 |
| oozx `emulator` (`0d03449ad`) | 1 | 1 |
| oozx `machine` (`0d03449ad`) | 1 | 2 |

El nuevo de oozx es `SpeccyScreen.screen`: `screen.isBorder()` decide en `imageHeight()`, `imageWidth()`,
`paintComponent()` y `pixelUnder()`. Juicio (un juez): **verdadero probable**, la vista con borde y la recortada
son dos comportamientos que cada método vuelve a elegir. Copia de oozx por `git archive` en
`/home/fernando/detodo/cerco-sondas/oozx`, medida sin Maven adentro.

En los goldens no aparece ni se va ningún hallazgo: cambian la lectura de los dos de
`smells/CandidatesTest/aFieldTestedInThreeMethodsIsAStateOrAKind` (suman el nombre sugerido) y el "no es arreglo"
en `rule-cards.txt`. Falta la parte 5 de D11 (la familia existente del tipo del campo): la regla es por archivo y no
ve el índice.

### Muestra (F12)

Un solo juez (el agente que implementó), sobre el mensaje y una mirada al código; falta el segundo juez del análisis §5.6.

| sitio | lo que dice cerco | juicio | arreglo |
|---|---|---|---|
| oozx `ObservableRegister.listening` | probado en 4 métodos (`reading`, `writing`, `incrementing`, `decrementing`) | verdadero | un oyente nulo o un estado "escuchando" que decida una vez |
| oozx `SpeccyScreen.screen` (`isBorder()`) | probado en 4 métodos | verdadero probable | la vista con borde y la recortada como dos objetos |
| oozx `AttachedFrame.compact` | probado en 3 métodos | discutible | una forma compacta y una expandida; puede ser un flag de UI legítimo |

3 sitios en 5 proyectos: no alcanza la muestra de 10 del protocolo.
