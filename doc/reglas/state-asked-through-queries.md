# Ficha: `state-asked-through-queries` (candidata)

Estado: **candidata** del paso 2 de la gramática (F5). Nació como extensión de `state-asked-across-methods` y se
separó en la revisión de F12 porque corría activa sin haber pasado el protocolo: la activa volvió a 0.37.0 y esta
candidata lleva las formas nuevas, con el mismo mensaje D11 (`messages/state-asked-through-queries.txt`) y los
mismos tests de salidas (`StateAskedExitsTest`). Un campo que las formas llanas ya preguntan en 3 métodos es de la
activa y no se repite acá; el detalle dice "is asked in" en vez de "is tested in".

## 1. Definición (F5)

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

## 2. Conteo

| proyecto | hallazgos de esta candidata | (la activa, como en 0.37.0) |
|---|---|---|
| cerco | 0 | 0 |
| chuin (`9c8012f`) | 0 | 0 |
| guia (`a2408ac`) | 0 | 0 |
| oozx `emulator` (`0d03449ad`) | 0 | 1 |
| oozx `machine` (`0d03449ad`) | 1 | 1 |

El de oozx es `SpeccyScreen.screen`: `screen.isBorder()` decide en `imageHeight()`, `imageWidth()`,
`paintComponent()` y `pixelUnder()`. Copia de oozx por `git archive` en `/home/fernando/detodo/cerco-sondas/oozx`,
medida sin Maven adentro.

Goldens: el caso nuevo `smells/ModelCandidatesTest/aFieldAskedThroughAQueryOfTheClass` y el mensaje D11. La parte 5
de D11 (la familia existente del tipo del campo) se agregó en F9 de la calibración, abajo.

## 3. Muestra (F12)

Un solo juez (el agente que implementó), sobre el mensaje y una mirada al código; falta el segundo juez del análisis §5.6.

| sitio | lo que dice cerco | juicio | arreglo |
|---|---|---|---|
| oozx `SpeccyScreen.screen` (`isBorder()`) | probado en 4 métodos | verdadero probable | la vista con borde y la recortada como dos objetos |

1 sitio en 5 proyectos (los otros dos de la muestra anterior son de la regla activa): no alcanza la muestra de 10 del protocolo.

## Calibración F9: la familia que el campo ya tiene (parte 5 de D11)

Cuando el campo preguntado es de un tipo abstracto del proyecto (interfaz o clase abstracta) con 2 o más subtipos,
la lectura nombra esa familia con su firma en lugar de sugerir un tipo nuevo: "`mode` is never changed by a method
and is tested in 3 methods; `Mode { boolean isRaw(); boolean hasEcho(); }` is already a family of the project (2
subtypes): its members can take what the tests decide". Con un `boolean`, un enum o un tipo de una sola
implementación, la lectura queda como antes (`OrderState`, `ReaderStrategy`).

Cómo: la regla pasó de `FoundInPlaceRule` a `SiteRule`, la base que ya existía para reglas cuyos hallazgos viven
en un archivo y cuya lectura pide el proyecto (sigue corriendo por archivo en `quick`). Cada sitio guarda el tipo
declarado del campo y el comienzo de la lectura; `reader(sites, project)` reemplaza la lectura solo si el tipo es
una familia. No se tocaron `FoundInPlaceRule`, `SiteRule`, el camino de `quick` ni la activa
`state-asked-across-methods` (su golden, sin cambio). El fixture del golden D11 no tiene familia: su mensaje no
cambia; el caso nuevo se afirma en `CalibratedCandidatesTest`.

