# Ficha: `method-ignores-its-object` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Un hallazgo por tipo (clase, enum o record; no interfaces ni anotaciones) cuando más del 10 % de sus métodos ignora
su objeto. Cuenta un método de instancia, con cuerpo, sin `@Override`, cuyo cuerpo no es vacío, ni solo un `throw`,
ni solo un `return` de literal. "Ignora su objeto" es lo contrario de `MethodShape.usesItsObject()`: no nombra
`this` ni `super`, no llama a un método sin receptor, no usa un nombre que no sea local, parámetro, tipo o
constante ajena. Clave `archivo|<tipo calificado>`; los métodos van en el detalle, no en la clave.

Modelo que falta: `behaviour-not-on-owner`. Arreglo: llevar el método al tipo de lo que trabaja. No es arreglo:
leer un campo sin usarlo, o volver el método `static` privado.

Origen: gramática OOP, primer paso, pieza 2 (P08). En s2 el 90,3 % de los métodos usa su objeto.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 99 tipos |
| chuin | 0 |
| guia | 15 |

Variantes (`GrammarVariantsMetricTest`, clases sin interfaces):

| variante | cerco | chuin | guia |
|---|---|---|---|
| tal cual (>10 % de los contados) | 96 | 0 | 15 |
| piso absoluto ≥ 2 métodos | 46 | 0 | 2 |
| denominador sobre todos los métodos | 95 | 0 | 13 |
| solo métodos con algún parámetro de un tipo del proyecto | 26 | 0 | 7 |
| eso, con piso 2 y sobre todos | 8 | 0 | 0 |

## 3. Muestra, juzgada por Claude

| sitio | juicio |
|---|---|
| `Template.models()`, `Backlog.source()`, `DigestBook.defaults()` | falsos: sin parámetros, son constantes armadas; no hay a dónde moverlos |
| `CeilingLedger.where(Map, Predicate)`, `Reconciler.take(Map, String, int)`, `Catalog.normalized(String)` | discutibles: trabajan sobre tipos de la JDK; el arreglo sería un objeto nuevo |
| `AutopsyDesk.withSymptom(String, OwedLedger.Entry)` | verdadero: es comportamiento de `Entry` |
| guia `CellTable.among(List, Row, K)` | verdadero: es de `Row` |
| guia `Keyboard.printable(String)`, `Text.same(List, List)` | falsos: tipos de un solo método utilitario |

Precisión tal cual: baja (~3/10). Variantes juzgadas en `wiki/plans/cerco-gramatica-paso1-f10-resultados.md` §2:
los 8 de cerco (parámetro del proyecto, piso 2) dan 2/8 verdaderos y 3 falsos por homónimos (`Node` de JavaParser
contra `PackageGraph.Node`); la variante pierde `CellTable.among` (guia) con el piso y `AutopsyDesk.withSymptom`
siempre (tipo calificado). 99 en survey contra 96 en las variantes: la regla mira también enums y records.

## 4. Propuesta (decide Fernando)

**Ajustar y volver a medir**, sin variante elegida: ninguna se sostiene con la muestra. Primero resolver los tipos de los
parámetros con `ImportTable` (no por nombre simple), después elegir piso y denominador.

## Paso 2 de la gramática (F3 y F4, cerco 0.37.0 + índice resuelto)

Se resolvieron los tipos de los parámetros con los imports (`measure/Handed`): los homónimos de `Node` de F10 ya no
entran; `AutopsyDesk.withSymptom` (tipo escrito calificado) sí. Se midieron cuatro condiciones (parámetro del
proyecto; que además recibe un mensaje; que lo sea también como argumento de tipo; y "used": recibe mensaje, se le
lee un campo o se pasa, con un dueño) por denominador y piso. Tabla, sitios y muestra en
`wiki/plans/cerco-gramatica-paso2-f3-resultados.md`.

| condición (por método, sin piso) | cerco | chuin | guia | verdaderos |
|---|---|---|---|---|
| resolved | 26 | 1 | 7 | 47 % |
| messaged | 20 | 1 | 4 | 48 % |
| generic | 30 | 1 | 9 | 40 % |
| used | 21 | 1 | 6 | 50 % |

Muestra: los 40 sitios, juzgados uno por uno (un juez, proyectos del mismo autor). Ninguna variante llega a 8 de 10;
`messaged` además pierde `CellTable.among`. Por la regla de elección fijada en el plan, **la regla no cambia** en F4.

Propuesta: **ajustar y volver a medir**. La mayor fuente de falsos es la presentación: un reporte que arma texto o
JSON de un objeto del modelo (6 de los 8 falsos de `used` en cerco). Próximo ajuste: `used` sin los métodos que solo
devuelven texto armado con el parámetro; aun así la muestra daría 64 %, así que conviene juzgar también oozx antes de
decidir. La clave por método (D3) y el mensaje "mové X a Y" quedan para cuando una variante cumpla.

