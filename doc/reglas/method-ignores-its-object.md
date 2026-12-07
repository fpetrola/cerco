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
