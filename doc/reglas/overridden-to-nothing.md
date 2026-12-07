# Ficha: `overridden-to-nothing` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata;
entonces se la juzgó precisa pero que no separa (ver §2 y §4), salvedad que la adopción no cambia.

## 1. Definición

Un método con `@Override` cuyo cuerpo está vacío o solo tira una excepción, cuando lo que sobreescribe lo declara un
tipo del proyecto que está por encima (resuelto por el índice). Los callbacks vacíos de interfaces de librería
(`KeyListener.keyTyped`) no cuentan. Un hallazgo por método.

Modelo que falta: `hierarchy-without-is-a`, el modelo número doce, agregado para estos casos: un subtipo que hereda
lo que no hace. Arreglo: un supertipo más angosto para lo que todos hacen y un tipo propio para el resto.

Origen: *Refused Bequest* de Fowler; *Rebellious Hierarchy* de Suryanarayana; heurística de Riel ("una clase
derivada no sobreescribe con un método vacío").

## 2. Sondeo (oozx `87e376742`, cerco 0.15.0)

| grupo | hallazgos |
|---|---|
| `emulator` | 6 |
| `machine/*` | 2 |
| `translation/*` | 9 |

No separa. Sin el índice daba 6 y 14: 9 eran callbacks de Swing o de oyentes con muchos métodos, y 3 un homónimo.

## 3. Muestra, juzgada por Claude

| sitio | juicio |
|---|---|
| `ReadOnlyMemoryImplementation`: `reset`, y agregar o quitar oyentes, vacíos (`emulator`) | **verdadero**: una memoria de solo lectura no es una `Memory` entera |
| `DummyInstruction.execute()` y `accept(…)` vacíos (`emulator`) | probable: es un objeto nulo; lo que falta es decirlo |
| `MockEmulatorCore.saveState` y `finishEmulation` vacíos | verdadero: un doble de prueba en código principal |

## 4. Decisión

8 de 8, pero más deuda en `emulator` que en `machine`. Cumple por "deuda que el dueño reconoce" si Fernando la
reconoce.

## Cambio 0.36.0: se compara con lo que hacía el padre

La gramática (§3.1 P20, §4.2) pide juzgar el override contra el cuerpo del método que redefine. El método se busca
por nombre y aridad en el supertipo del proyecto más cercano (`Project.inherited`), con o sin `@Override`, y solo
cuenta lo heredable (ni `static` ni `private`).

| Cuerpo del hijo | Cuerpo del padre | ¿Hallazgo? |
|---|---|---|
| solo `throw` | cualquiera | sí: rechaza lo que el supertipo promete |
| vacío | con cuerpo o constante (hacía algo) | sí: lo cancela |
| vacío | abstracto, sin cuerpo, vacío o que solo tira | no: es el uso normal del gancho |
| constante | cualquiera | no: el override constante es el gancho normal |

El detalle dice ahora qué hacía el padre (`declares with no body`, `with a body`, `answering a constant`, …).

Lo que se pierde: los vacíos sobre métodos abstractos o de interfaz. En los goldens salen `Rom.reset()` y
`Box.show(String)`; en cerco, `FullScope.recalled`, `PartialScope.learnt`, `PartialScope.propose` y
`Pass.Made.visit` (cerco queda en cero y la regla se suma a `SelfCheckTest`). Del sondeo viejo de oozx se pierde
`ReadOnlyMemoryImplementation.reset()` (vacío sobre interfaz). La negativa por la clase, el método que tira en la
raíz, pasa a `refused-in-the-root`.

## Sondeo 0.36.0 (cerco, chuin, guia)

| proyecto | hallazgos |
|---|---|
| cerco | 0 |
| chuin | 0 |
| guia | 1 |

Muestra: `guia Unshown.untold()` tira `IllegalArgumentException` sobre el abstracto `Field.untold()`: probable
verdadero (un campo que "no se muestra" rechaza la operación del supertipo; lo que falta es un tipo más angosto).
**Evidencia escasa (n=1).** Propuesta: adoptar con la letra de la gramática (cerco en cero, ya en `HELD_CANDIDATES`) o volver a medir con oozx.
