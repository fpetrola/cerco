# Paso 2 de la gramática — F12: sondeo, muestra y propuesta. Pausa

cerco **0.38.0** instalado. Nada se adoptó y **ninguna regla activa cambia**: las siete reglas del paso 2 son
candidatas. Las decisiones son de Fernando, regla por regla, y las marcadas ⚠ del plan (D2, D4, D6).

Revisión de F12 (antes de la pausa): la extensión de F5 corría dentro de `state-asked-across-methods`, activa, sin
haber pasado el protocolo. Se separó en la candidata `state-asked-through-queries`; la activa volvió a su
comportamiento de 0.37.0 y sus goldens a su estado previo.

## 1. Sondeo

`survey` de 0.38.0, una corrida por vez, salidas en `/home/fernando/detodo/cerco-sondas/survey-paso2-<proyecto>.txt`
(cerco en `main`; chuin `9c8012f` y guia `a2408ac`, copias). oozx (`0d03449ad`, copia por `git archive`, sin Maven)
se midió con la regla sola sobre `emulator` y `machine` como un proyecto cada uno.

| regla | cerco | chuin | guia | oozx emulator | oozx machine |
|---|---|---|---|---|---|
| `state-asked-across-methods` (activa, como en 0.37.0) | 0 | 0 | 0 | 1 | 1 |
| `state-asked-through-queries` | 0 | 0 | 0 | 0 | 1 |
| `family-asked-has-operation` | 0 | 0 | 0 | 2 | 1 |
| `total-visitor` | 0 | 2 | 0 | 1 | 0 |
| `concept-as-primitive` | 109 | 45 | 35 | 225 | 246 |
| `parameters-travel-together` | 3 | 0 | 9 | 66 | 11 |
| `primitive-where-type-exists` | 51 | 48 | 41 | 68 | 82 |
| `hollow-abstraction` | 0 | 0 | 0 | 4 | 0 |
| (`hierarchy-asked-from-outside`, para D4) | 0 | 0 | 0 | 47 | 7 |

Por módulo, en el sondeo de chuin: `concept-as-primitive` api 20 / text 25; `primitive-where-type-exists` api 12 /
text 35 / demo 1; `total-visitor` api 2. En guia: `concept-as-primitive` kernel 15, runtime 9, testkit 6;
`parameters-travel-together` runtime 6, vigia-model 3; `primitive-where-type-exists` testkit 16, runtime 10,
cells 10.

**Corrección**: las cifras de cerco que escribí en las fichas de F8–F10 contaban también un worktree viejo bajo
`.claude/worktrees`. Las fichas quedan corregidas; las de esta tabla son las del sondeo.

## 2. Por regla

Precisión: muestra juzgada en cada ficha (§ Muestra), un solo juez, sin el segundo juez de §5.6.

| regla | muestra | recall contra verdad escrita | deuda en cerco | salidas abiertas | propuesta | tamaño de F13 |
|---|---|---|---|---|---|---|
| `state-asked-through-queries` | 1 sitio (verdadero probable) | — | 0 | tests juntados en un privado; pregunta mudada a otra clase | seguir candidata; volver a medir en más proyectos | nulo |
| `family-asked-has-operation` | 3 sitios: 3 verdaderos, 1 con visitor sugerido dudoso | — | 0 | `isX()` por subtipo con otra operación en la raíz | decidir D4: reemplaza a `hierarchy-asked-from-outside` (54 lugares de oozx → 3 familias) o convive | nulo |
| `total-visitor` | n = 3: no valida precisión | E29 de chuin (r2): la atrapa (20 de los 46 `default void`, los que son visitas) | 0 | adaptador abstracto con cuerpos vacíos | **decisión de política**: obligación sintáctica; costo en oozx `InstructionVisitor` 32 de 83 visitas | nulo |
| `concept-as-primitive` | 10 sitios: 5 verdaderos, 5 discutibles | — | 109 firmas | renombrar | ajustar y volver a medir: el "ya existe" por palabra pelada sugiere el tipo equivocado (`Rule` para ids); nombres numerados (`value1`) | grande |
| `parameters-travel-together` | por grupo: cerco/guia 3 grupos (2 V, 1 D); oozx 10 sitios de 9 grupos (6 V, 3 D) | — | 3 (cadena de `Scope`) | renombrar primitivos | **ajustar y volver a medir** (8 de 12 grupos, bajo el 8 de 10) | chico |
| `primitive-where-type-exists` | 18 sitios: 7 V, 3 D, 8 F | — | 51 | construir y desarmar | ajustar y volver a medir: sacar la forma de campos, excluir los métodos que construyen el tipo, desempatar por récord / tipo sin operaciones | medio |
| `hollow-abstraction` | 4 sitios: 0 V | reglas 4 y 7 de guia: guia da 0, coherente | 0 | — | contrapeso de la tabla de salidas; no adoptar por sus hallazgos | nulo |

`parameters-travel-together`, criterio único (revisión de F12): las implementaciones de una operación del proyecto,
con o sin `@Override`, cuentan una vez donde se declara; los constructores de una familia cuentan cada uno (plan,
r6) y la raíz de la familia nunca es el tipo sugerido. En cerco el tipo sugerido era el equivocado (`Scope` para su
propia cadena de constructores); quedó corregido: no se sugiere ninguno.

**`hollow-abstraction` en `HELD_CANDIDATES`** (el autochequeo la exige sobre cerco) con 0 verdaderos en su muestra:
**decisión pendiente del usuario**. Se agregó porque el plan lo pedía si cerco daba cero.

**Recall**: la copia de chuin no tiene las correcciones M4, M5, M6, M20 ni E29 con esos rótulos (`DECISIONS.md` de
146 líneas, sin ids); E29 se tomó de la descripción del análisis (r2). Las 13 reglas de
`guia/docs/revision-de-diseno.md` son prohibiciones que guia cumple: sirven como control negativo, no para contar
recall. Medida pendiente.

## 3. Mensajes que lee el agente (D11), para aprobar o corregir

`state-asked-across-methods` es activa: su mensaje sale por el camino del hook (corrida completa, edición, `quick`,
veredicto en un log de Maven leído por `MavenOutput`, cortado por `Excerpt`). Las candidatas no corren en el hook:
sus hallazgos salen de `WholeProjectTrial` sobre el fixture, y el texto es el del mismo reporte de consola con la
ficha de la candidata agregada, cortado por el mismo `Excerpt`. Desde `src/test/resources/golden/messages/`.

### `hierarchy-asked-from-outside`

```
cerco RED: 2 new finding(s) in quick (2 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[hierarchy-asked-from-outside] 2 new
  principle: polymorphism: a family that is asked about its members from outside lacks an operation
  do: give the family the operation (a method on the common type) when the places do one thing; when they do several, or the hierarchy cannot see their module, a visitor the family accepts, one per place
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: a kind() enum, an isX() per subtype, a map keyed by Class, a sealed switch, or the tests moved into one helper: the family is still asked from outside
  src/main/java/p/Use.java:1  `cast Mem` in p.Use.memory(Ref); Ref (3 subtypes) is tested in 2 members of 1 types outside it; the family already accepts RefVisitor
      missing: dispatch-from-outside, because `Mem` is one of `Ref`, which 2 members ask though it already accepts `RefVisitor`
      do: a visitor the family accepts; each place becomes one visitor (reuse it if the family has one)
  src/main/java/p/Use.java:1  `instanceof Reg` in p.Use.size(Ref); Ref (3 subtypes) is tested in 2 members of 1 types outside it; the family already accepts RefVisitor
      missing: dispatch-from-outside, because `Reg` is one of `Ref`, which 2 members ask though it already accepts `RefVisitor`
      do: a visitor the family accepts; each place becomes one visitor (reuse it if the family has one)
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

### `state-asked-across-methods`

```
cerco RED: 1 new finding(s) in quick (1 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[state-asked-across-methods] 1 new
  principle: an object that behaves in several ways is several objects: none of them asks which one it is
  do: when the field changes, a state object per value the methods delegate to; when it is fixed at construction, a subclass or a strategy per value
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: an enum in place of the boolean with the same tests, or the tests gathered in one private method every other calls
  src/main/java/p/Order.java:1  `status` is tested in 3 methods of p.Order: a(), b(), c()
      missing: state-without-an-object, because `status` is changed in pay() and tested in 3 methods
      do: a state object per value, which the methods delegate to and which knows what comes next
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.

cerco RED in quick: state-asked-across-methods Order.java:1 — details in target/cerco/quick.txt
```

### `state-asked-through-queries`

```
cerco RED: 1 new finding(s) in quick (1 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[state-asked-through-queries] 1 new
  principle: an object that behaves in several ways is several objects: none of them asks which one it is
  do: when the field changes, a state object per value the methods delegate to; when it is fixed at construction, a subclass or a strategy per value
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: an enum in place of the boolean with the same tests, a query like isPaid() that hides the same test, a state type that only answers isX(), a map from each value to a lambda, or the tests gathered in one private method every other calls
  src/main/java/p/Order.java:1  `status` is asked in 3 methods of p.Order: a(), b(), c(); through isPaid()
      missing: state-without-an-object, because `status` is changed in pay() and tested in 3 methods; `OrderState` (a suggested name)
      do: a state object per value, which the methods delegate to and which knows what comes next
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

### `family-asked-has-operation`

```
cerco RED: 1 new finding(s) in quick (2 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[family-asked-has-operation] 1 new
  principle: polymorphism: a family asked about its members from outside lacks an operation or a visitor
  do: declare the operation in the root when the members asking live in its module; a visitor the family accepts when some do not, or add the case to the visitor it already accepts
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: an isCircle() or a kind() per subtype asked instead, a switch over a sealed family, or an accept per subtype that each caller still takes apart
  src/main/java/p/Shape.java:1  `Shape` (3 subtypes) is asked its type in 3 members outside it: p.Draw.corners(Shape), p.Paint.areaOf(Shape), p.Paint.areaTwice(Shape)
      missing: dispatch-from-outside, because `Shape` is asked in 3 members, all in its module; `area()` (a suggested name)
      do: Replace Type Test with Polymorphism: declare the operation in the root and implement it in each subtype
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

### `total-visitor`

```
cerco RED: 1 new finding(s) in quick (2 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[total-visitor] 1 new
  principle: polymorphism: a visitor answers every member of its family
  do: declare the visits without a body and write the empty case where a visitor means it
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: an abstract adapter with the same empty bodies, or a default that throws
  src/main/java/p/Look.java:1  `Look` leaves 2 of its 3 visits empty by default: visit(Square), visit(Star)
      missing: dispatch-from-outside, because a subtype added to `Shape` or a visitor that forgets one compiles and does nothing
      do: declare each visit without a body, so every visitor answers every subtype; one that truly does nothing says so in its own body
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

### `concept-as-primitive`

```
cerco RED: 5 new finding(s) in quick (4 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[concept-as-primitive] 5 new
  principle: a concept of the domain has a type: it does not travel as a primitive
  do: give the concept a type, with what is done on it, and take it in the signatures
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: a type that only keeps the primitive and hands it back, the type created while the primitive is still passed, or the parameter renamed
  src/main/java/p/Gate.java:1  `String rule` in p.Gate.judge(String, int): it travels in 5 signatures of 3 types (p.Gate.judge(String, int), p.Gate.keep(String), p.Ledger.Ledger(String) and 2 more), and 2 operations are done on it (2 concatenation)
      missing: value-without-a-type, because `String rule` travels in 5 signatures; `Rule(String id, int weight)` already exists: take it there
      do: take that type in each signature instead of the primitive, and move onto it what is done on the primitive
  src/main/java/p/Gate.java:1  `String rule` in p.Gate.keep(String): it travels in 5 signatures of 3 types (p.Gate.judge(String, int), p.Gate.keep(String), p.Ledger.Ledger(String) and 2 more), and 2 operations are done on it (2 concatenation)
      missing: value-without-a-type, because `String rule` travels in 5 signatures; `Rule(String id, int weight)` already exists: take it there
      do: take that type in each signature instead of the primitive, and move onto it what is done on the primitive
  src/main/java/p/Ledger.java:1  `String rule` in p.Ledger.Ledger(String): it travels in 5 signatures of 3 types (p.Gate.judge(String, int), p.Gate.keep(String), p.Ledger.Ledger(String) and 2 more), and 2 operations are done on it (2 concatenation)
      missing: value-without-a-type, because `String rule` travels in 5 signatures; `Rule(String id, int weight)` already exists: take it there
      do: take that type in each signature instead of the primitive, and move onto it what is done on the primitive
  src/main/java/p/Ledger.java:1  `String rule` in p.Ledger.count(String): it travels in 5 signatures of 3 types (p.Gate.judge(String, int), p.Gate.keep(String), p.Ledger.Ledger(String) and 2 more), and 2 operations are done on it (2 concatenation)
      missing: value-without-a-type, because `String rule` travels in 5 signatures; `Rule(String id, int weight)` already exists: take it there
      do: take that type in each signature instead of the primitive, and move onto it what is done on the primitive
  src/main/java/p/Report.java:1  `String rule` in p.Report.show(String): it travels in 5 signatures of 3 types (p.Gate.judge(String, int), p.Gate.keep(String), p.Ledger.Ledger(String) and 2 more), and 2 operations are done on it (2 concatenation)
      missing: value-without-a-type, because `String rule` travels in 5 signatures; `Rule(String id, int weight)` already exists: take it there
      do: take that type in each signature instead of the primitive, and move onto it what is done on the primitive
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

### `parameters-travel-together`

```
cerco RED: 3 new finding(s) in quick (3 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[parameters-travel-together] 3 new
  principle: data that travels together is a concept with a class
  do: give the group a type that holds it, or take the type that already holds it
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: a record taken apart in each method, or the parameters reordered or renamed
  src/main/java/p/Board.java:1  `Grid, int column, int row` travel together in p.Board.put(int, int, Grid): 3 methods of 2 types carry them: p.Board.put(int, int, Grid), p.Board.take(Grid, int, int), p.Paint.dot(int, Grid, int)
      missing: concept-without-a-class, because 3 methods carry `Grid, int column, int row`; `Cell(Grid grid, int row, int column)` already holds them: take it
      do: take that type in each method instead of the parts
  src/main/java/p/Board.java:1  `Grid, int column, int row` travel together in p.Board.take(Grid, int, int): 3 methods of 2 types carry them: p.Board.put(int, int, Grid), p.Board.take(Grid, int, int), p.Paint.dot(int, Grid, int)
      missing: concept-without-a-class, because 3 methods carry `Grid, int column, int row`; `Cell(Grid grid, int row, int column)` already holds them: take it
      do: take that type in each method instead of the parts
  src/main/java/p/Paint.java:1  `Grid, int column, int row` travel together in p.Paint.dot(int, Grid, int): 3 methods of 2 types carry them: p.Board.put(int, int, Grid), p.Board.take(Grid, int, int), p.Paint.dot(int, Grid, int)
      missing: concept-without-a-class, because 3 methods carry `Grid, int column, int row`; `Cell(Grid grid, int row, int column)` already holds them: take it
      do: take that type in each method instead of the parts
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

### `primitive-where-type-exists`

```
cerco RED: 1 new finding(s) in quick (2 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[primitive-where-type-exists] 1 new
  principle: a type that exists is used: its parts do not travel loose
  do: receive, keep or take the type that already exists
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: the type built and taken apart on the next line
  src/main/java/p/Paint.java:1  `int column, int row` in p.Paint.dot(String, int, int) are the parts of `Point`
      missing: concept-without-a-class, because `Point(int column, int row)` already holds them: receive the whole
      do: Preserve Whole Object: receive or keep the type instead of its parts
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

### `hollow-abstraction`

```
cerco RED: 1 new finding(s) in quick (1 files, 0 frozen, 0 solved, 0 exempted, 0 autopsy(ies) owed, 0 problem(s), 0 ms)

[hollow-abstraction] 1 new
  principle: an abstraction carries behaviour: its implementations differ in what they do, not in what they answer
  do: give the interface the operation that whoever holds one decides on, implemented in each type
  what is missing is said under each finding; the autopsy names it as `model: <id>`
  not a fix: a method of adornment nobody calls, or an accessor renamed to look like an operation
  src/main/java/p/OrderState.java:1  `OrderState` offers only accessors (isPaid(), isOpen()) and 2 types implement it: Open, Paid
      missing: behaviour-not-on-owner, because whoever reads isPaid(), isOpen() decides what each implementation of `OrderState` should do
      do: move into the interface the operation its holders decide with those accessors, one body per implementation
Exemptions are a human's decision, signed with `mvn cerco:approve` at a terminal; .cerco/sealed/ is not yours to edit, and the baseline only shrinks. Fix the code.
```

## 4. Desvíos y partes de D11 que faltan

- F5: separada en `state-asked-through-queries` (candidata); la activa como en 0.37.0. Consultas de campos de tipos
  de la JDK excluidas.
- F6: `ProjectRule` en vez de `RepeatedRule`; el `accept` del visitor se pide en cualquier miembro de la familia. El
  nombre sugerido es la primera palabra que comparten más miembros que preguntan (`area()`, no `areaTwice()`).
- F8: el detalle trae las tres primeras firmas y el desglose de operaciones (aritmética, comparación, concatenación).
  Un `@Override` no cuenta.
- F9: el detalle trae los métodos que llevan el grupo (los tres primeros y cuántos más). Criterio único de §2.
  `PlacesRule`: el grupo de cada método depende de los demás.
- F10: la palabra pelada con el tipo existente queda en F8; F10 solo toma nombres con sufijo (`ruleId`). Clave de
  (b) con el nombre del parámetro.
- Partes de D11 que siguen faltando: `hollow-abstraction` no nombra al miembro de afuera que lee los accesores y
  decide (parte 2); `state-asked-*` no nombra la familia existente del tipo del campo (parte 5: la regla es por
  archivo); `total-visitor` no sugiere nombre (el modelo existe).
- F11: `area()`/`kind()` no son accesores para `hollow-abstraction`.
- F12: sin segundo juez; recall de chuin no medible con la copia.
