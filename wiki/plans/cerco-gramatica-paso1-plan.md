# cerco: primer paso de la gramática OOP — plan por fases

- **Base**: `main` en `3746c78` (cerco 0.35.0), árbol limpio.
- **Insumos**: `cerco-reglas-oop-gramatica.md` (§3.1, §4.2, §5.1, §5.2, §7), `cerco-reglas-oop-r1-estado.md`,
  `cerco-reglas-oop-s2-smalltalk-corpus.md` (definiciones del espejo), `doc/CERCO.md` §3.5, §3.11 y §12,
  `doc/plan-smells-de-modelo.md` §8 (protocolo de candidatas).
- **Rutas**: relativas a `src/main/java/com/fpetrola/cerco/` salvo que empiecen con `src/`, `doc/` o `wiki/`.
  `T/` = `src/test/java/com/fpetrola/cerco/`, `G/` = `src/test/resources/golden/`.
- **Ejecución**: una fase por sesión de mad-hatter (TDD: test primero, después el código mínimo), revisada por
  queen-of-hearts, cerrada con un commit. Cada fase deja `cerco-gramatica-paso1-phase-N-complete.md`; el estado va en
  `cerco-gramatica-paso1-status.md`.
- **Máquina**: 6 GB. **Una sola corrida de Maven a la vez**, nunca en paralelo ni en segundo plano junto a otra.
  Durante una fase, correr solo las clases tocadas (`mvn -q test -Dtest='A,B'`); la suite entera (`mvn -q test`)
  una vez, al cerrar la fase.
- **Estilo**: el de cerco. Código, Javadoc, fichas de regla (`RuleCard`) y detalles de hallazgos en inglés; docs,
  fichas de `doc/reglas` y commits en castellano. `T/rules/SelfCheckTest` y `T/ArchitectureTest` verdes en cada
  commit: el código nuevo no usa `instanceof`, casts, `switch`, cadenas `if / else if` de 3+, `static` no privado
  que no sea fábrica, `return null`, parámetros `boolean` que ramifican, ni nombres `*Util/*Helper/*Manager/*Impl`;
  archivo ≤ 300 líneas y método ≤ 35.

---

## TL;DR

El primer paso de la gramática (§5.1) son cinco piezas: techos recalibrados, P08 (el método usa su objeto, la clase
tiene comportamiento), conformidad, ausencia con alternativa y un espejo en `survey`. Más los ajustes de §4.2 que las
decisiones del usuario resuelven.

El plan tiene dos etapas, porque el protocolo de cerco no deja saltear la medición:

- **Etapa A (F0–F10): construir y medir.** Todo lo nuevo entra como **candidata** (solo corre en `cerco:survey`, no
  frena a nadie). Se agrega el espejo, se ajustan tres reglas actuales, se retira `middle-man`, y se cierra con una
  corrida de `survey` y las fichas. Sale como cerco **0.36.0**.
- **Etapa B (F11–F12): adoptar.** Solo después de que Fernando lea las fichas y decida regla por regla. Primero cerco
  cumple cada regla que se adopta; después se mueve al catálogo activo. Sale como **0.37.0**.

| Fase | Qué | Toca | Depende de | Riesgo |
|---|---|---|---|---|
| F0 | Línea de base verde y chequeos previos | nada de código | — | bajo |
| F1 | Índice: forma del cuerpo por método y consulta "lo heredado" | `project/` | F0 | medio (JSON recordado) |
| F2 | Vocabulario de medida (sentencias, decisiones, anidamiento, uso del objeto) | paquete nuevo `measure/` | F0 | medio (definiciones) |
| F3 | Seis techos como candidatas | `rules/`, goldens | F2 | bajo |
| F4 | Espejo en `survey` | `measure/`, `engine/Survey`, `report/` | F1, F2 | medio |
| F5 | Conformidad: `overridden-to-nothing` contra el padre + `refused-in-the-root` | `rules/` | F1 | medio (cambia lo que la candidata encuentra) |
| F6 | Ausencia: `optional-asked`, `optional-to-null`, `sentinel-returned` | `rules/` | F0 | bajo |
| F7 | P08: `method-ignores-its-object`, `state-without-behaviour` | `rules/` | F1, F2 | medio (precisión) |
| F8 | Retirar `middle-man` | `rules/`, goldens, ficha | F0 | bajo |
| F9 | Ajustes de reglas activas: `kept-by-index` y `no-static-method` por forma | `rules/`, goldens | F0 | medio (afloja reglas adoptadas) |
| F10 | 0.36.0, sondeo y fichas. **Pausa: decide Fernando** | `doc/reglas/`, `wiki/plans/` | F3–F9 | medio (falta corpus Java) |
| F11 | cerco cumple las reglas que se adoptan | `src/main` de cerco | F10 + decisión | **alto** (tamaño desconocido hasta F10) |
| F12 | Adopción y 0.37.0 | catálogos, ~15 goldens, README, CERCO.md | F11 | medio |

**Paralelo**: F1 y F2 no dependen entre sí. Después, F3, F4, F5, F6, F7, F8 y F9 son independientes en código (salvo
las dependencias de la tabla). Pero F3, F5, F6, F7 y F8 escriben los mismos cuatro goldens (`G/rule-cards.txt`,
`G/findings-default.txt`, `G/findings-strict.txt`, `G/reports/survey-corpus.txt`) y hay un solo checkout y un solo
Maven: **se puede escribir en paralelo, se integra y se commitea en serie**. Orden sugerido: el de la tabla.

---

## Contexto (lo que hay hoy)

- 45 reglas activas, 13 candidatas. Solo sintaxis (JavaParser 3.26.3 sin symbol solver); índice propio `Project`
  por nombre simple. Las reglas por archivo corren en `quick`; las de proyecto solo en corrida completa (`audit`, CI).
- `project/Operation` es `(name, parameters, returns)`: no sabe si un método es abstracto, `default`, estático,
  privado, ni qué forma tiene su cuerpo. `Project` no tiene una consulta pública "el método m/n que declara un
  supertipo de T"; la caminata está copiada en cuatro lugares.
- Techos: `BudgetRule` (`file-length` 400, `method-length` 40 líneas) con `Ceilinged` → `<regla>.ceilings`. Un techo
  por id de regla. No hay contador de sentencias, decisiones ni anidamiento.
- `survey` imprime tasas por regla, "qué modelo falta" y superficie. No hay ninguna medida positiva; `SurfaceMap` es
  el único antecedente de "medida acumulada por módulo" y está cableado a mano en `Survey.take`.
- cerco no tiene `.cerco/` ni baseline propio: se chequea con `SelfCheckTest` (45 activas + la candidata
  `dispatch-by-key`, sin baseline, techos 300 / 35).
- Goldens byte a byte en `G/`, regenerables solo con `-Dgolden.update=true`. `GoldenCoverageTest` exige que **cada
  regla y cada candidata** tenga al menos un hallazgo en el corpus.

Tres hechos del código que corrigen lo que la gramática suponía:

1. **`no-static-method` ya exceptúa por forma.** `NonPrivateStaticMethod.allowed` deja pasar `main`, los prefijos de
   fábrica **y** todo estático cuyo tipo de retorno es su propio tipo. `Money.dollars(5)` ya pasa. Lo que falta es
   ensanchar la forma; quitar los prefijos sería **endurecer** una regla adoptada (ver Preguntas, 2).
2. **Los tres hallazgos de `overridden-to-nothing` que fijan los goldens son overrides de métodos abstractos de
   interfaz.** Comparar contra el cuerpo del padre los cambia (ver D5).
3. **`target/cerco/project.json` no tiene marca de versión ni golden.** Un archivo viejo se lee tolerando campos que
   faltan, pero los componentes nuevos de tipo referencia llegan como `null`.

Deuda propia estimada (aproximada, por script, sin correr Maven):

| Medida | En cerco hoy |
|---|---|
| Métodos con más de 3 parámetros (sin constructores) | ~19 (el peor: `UnpromisedMember.method`, 8) |
| Tipos con más de 8 campos | 4: `AbstractCercoMojo` 16, `Outcome` 12, `Settings` 11, `Declared` 9 |
| Tipos con más de 60 métodos | 0 (máximo 23) |
| `orElse(null)` | 4 (`EnumDecidedOutside`, `SetFromOutside`, `ConditionalChain` ×2) |
| `return ""` | 5; `return -1`: 0 |
| `Optional.get()` plausibles | ~10 sitios, sin verificar si hay `isPresent` antes |
| Sentencias, decisiones, anidamiento, P08 | sin medir: lo da F3 / F7 |

---

## Decisiones (tomadas; el plan las aplica)

Del usuario, gramática §7 y pedido del 2026-12-07:

| # | Decisión | Qué hace el plan |
|---|---|---|
| U1 | Las interfaces selladas y `unpromised-member` **se mantienen**. Nunca referenciar una implementación. | No se tocan. Ninguna regla nueva ni medida del espejo cuenta la interfaz de un solo implementador como abstracción hueca. |
| U2 | Se aceptan todas las demás recomendaciones de §5.2. | Filas siguientes. |

De §5.2, tal como están escritas:

| §5.2 | Decidido | En este plan |
|---|---|---|
| 1 | Techo de método en **sentencias**, en la cola: **15** (p99). Se fija después de una vuelta de espejo, porque la equivalencia Smalltalk ↔ Java es un supuesto. | F3 lo construye como candidata con 15; F10 mide; F12 lo adopta con el número que confirme F10. |
| 3 | cerco **no regula la existencia de accessors**. | Ninguna regla nueva los cuenta como falta. P14 (dureza del constructor) queda fuera del primer paso. |
| 4 | Se **acepta la herencia de concretas**. Se regula conformidad y profundidad. | F5 (conformidad). La profundidad solo se mide en el espejo (F4); su techo es de un paso posterior. Caen `final-by-default` de clases y `extends-for-code`. |
| 5 | Metaprogramación: lo generado cuenta solo para **sumar** presencia; paquete firmado exento de las reglas de despacho. | Sin trabajo en este paso: no hay reglas de presencia todavía. Queda anotado para el segundo paso. |
| 6 | El `switch` de patrones sobre `sealed` **sigue cerrado**. | Sin cambio (`no-switch`). |
| 7 | Zonas exentas por naturaleza (parsers, codecs, bits): **exención firmada por zona, que ya existe**. | Sin mecanismo nuevo. Los techos nuevos se exceptúan con `exemptions.yaml` por glob. No se construye techo propio por zona. |
| 8 | Tipos que son estructuras de datos: excepción de `kept-by-index`. | F9, **por forma** (sintáctica), sin setting nuevo. |
| 9 | Fábricas con nombre de dominio en `no-static-method`: por forma. | F9 ensancha la forma. Quitar los prefijos: Preguntas, 2. |
| 10 | Retirar `middle-man` / `pass-through`. | F8. `pass-through` nunca se construyó. |
| 11 | Un corpus Java de referencia. | Es una pregunta, no una recomendación: Preguntas, 1. |
| 12 | Releer Cook, Woolf, Wirfs-Brock y Beck antes de escribir fichas. | No bloquea: las fichas de este paso se apoyan solo en fuentes [L] y [C]. P09, P16 y P24 no entran. |

De diseño, de este plan:

### D1. Todo entra como candidata; adoptar es la etapa B

El protocolo (`doc/plan-smells-de-modelo.md` §8.1) pide candidata → sondeo → muestra → ficha → decisión de Fernando.
Las reglas nuevas viven en `CandidateCatalog` hasta F12. Una candidata no se congela en ningún proyecto, no se puede
exceptuar y no frena.

### D2. Ids nuevos para los techos; `method-length` y `file-length` no se tocan

Cambiar la unidad o el número de `method-length` bajo el mismo id da un resultado mezclado en los proyectos que ya
congelaron (rojo para unos métodos, trinquete silencioso para otros, `loosened` con firma para el resto), y mover
`Settings.DEFAULTS` cambia la huella de defaults: rojo humano en cada adoptante. Un id nuevo se adopta limpio en la
siguiente corrida completa. Por eso:

- seis reglas nuevas, cada una con su id y su archivo `.ceilings`;
- el techo es una **constante de la regla** (no un campo de `Settings`): la huella de defaults no cambia y la regla
  puede ser candidata (`CandidateCatalog.all()` no recibe settings);
- `method-length` (40 líneas) y `file-length` (400) siguen como están. Retirarlas es una decisión aparte y firmada.

### D3. Una sola definición de cada medida, compartida por reglas y espejo

Paquete nuevo `measure/` (público). Las reglas de techo, las de P08 y el espejo leen las mismas clases. Así el
número que `survey` muestra es el mismo que después frena.

Definiciones para Java (son la traducción del supuesto de s2; F10 las pone a prueba):

| Medida | Cuenta | No cuenta |
|---|---|---|
| Sentencias | cada `Statement` del cuerpo, incluidas las de lambdas con bloque | los `BlockStmt` en sí; lo que está dentro de clases locales o anónimas (se miden aparte) |
| Parámetros | parámetros de métodos | constructores y cabeceras de record (s2 no los midió); el espejo los da en serie aparte |
| Decisiones | `if`, ternario, cada `case` no `default`, `for`, `for-each`, `while`, `do`, y cada `&&` / `\|\|` | `catch`, llamadas de stream |
| Anidamiento | profundidad máxima de estructuras de control y lambdas con bloque | un `else if` no baja un nivel; `try` no cuenta |
| Métodos por tipo | `MethodDeclaration` directos del tipo | constructores; miembros de tipos anidados |
| Campos por tipo | campos de instancia y componentes de record | campos `static` |
| Usa su objeto | nombra `this` o `super`, llama a un método sin receptor, o usa un nombre que no es local ni parámetro | — (conservador: quita hallazgos, no agrega) |

### D4. Forma del cuerpo en el índice, con un solo componente tolerante

`project/Body` (enum): `ABSENT`, `EMPTY`, `THROWS`, `CONSTANT`, `OTHER`. `Operation` gana dos componentes: `Body body`
y `boolean inheritable` (ni `static` ni `private`). "Abstracto" es `ABSENT`; "`default`" es interfaz con cuerpo.
`Declared` **no** gana componentes (ya tiene 9 y `type-fields` corta en 8).

Tolerancia: un `project.json` de 0.35.0 no trae `body`; el constructor compacto de `Operation` lo lleva a `OTHER`.
Ningún veredicto depende de lo recordado (las reglas de proyecto no corren en parciales), así que el valor por
defecto solo evita un `NullPointerException`.

`CONSTANT` = una sola sentencia `return` de un literal (incluido un literal con signo). Nada más: ni constantes con
nombre, ni `Optional.empty()`, ni `this`.

### D5. Conformidad: la letra de la gramática (§3.1 P20, §4.2)

Para un método que redefine uno declarado por un supertipo **del proyecto** (por nombre y aridad, con o sin
`@Override`):

| Cuerpo del hijo | Cuerpo del padre | ¿Hallazgo? |
|---|---|---|
| solo `throw` | cualquiera | **sí** (rechaza lo que el supertipo promete) |
| vacío | `OTHER` o `CONSTANT` (hacía algo) | **sí** (cancela) |
| vacío | `ABSENT` o `EMPTY` (abstracto o gancho) | no (es el uso normal del gancho) |
| constante | cualquiera | no (el override constante es el gancho normal, 5,9 % del corpus) |

Consecuencias que el revisor tiene que esperar:

- los 4 hallazgos de cerco (`FullScope.recalled`, `PartialScope.learnt`, `PartialScope.propose`, `Pass.Made.visit`)
  desaparecen: son vacíos sobre abstractos;
- en los goldens, `Rom.reset()` y `Box.show(String)` dejan de ser hallazgo; `Rom.write(int)` sigue;
- del sondeo viejo de oozx se pierde `ReadOnlyMemoryImplementation.reset()` (vacío sobre interfaz). Ver Preguntas, 4.

La otra mitad de la pieza 3 es una regla aparte, `refused-in-the-root`: método con cuerpo de un solo `throw`, en un
tipo que tiene subtipos en el proyecto, que no redefine nada del proyecto. Incluye el `default` que tira en una
interfaz. Id aparte porque el arreglo es otro (declararlo `abstract`, no partir el supertipo).

### D6. Ausencia: tres candidatas, no una

Tienen precisión esperada distinta y se adoptan por separado:

- `optional-asked`: en un mismo método, `isPresent()` (o `isEmpty()` sobre algo declarado `Optional`) y `get()` /
  `orElseThrow()` sobre el mismo receptor.
- `optional-to-null`: `.orElse(null)`.
- `sentinel-returned`: método que devuelve `int` / `long` / `String` con un `return` de literal negativo o `""`
  **y** otro `return` que no es ese literal. `orElse("")` no cuenta: ahí la ausencia se decide donde nace.

### D7. P08 por tipo, con la exención por forma

- `method-ignores-its-object`: un hallazgo **por tipo** cuando más del 10 % de sus métodos ignora el objeto. Un
  método cuenta si es de instancia, tiene cuerpo, no lleva `@Override`, su cuerpo no es `EMPTY` / `THROWS` /
  `CONSTANT`, y no "usa su objeto" (D3). No se miran interfaces ni anotaciones. Clave `archivo|tipo`: los nombres
  de los métodos van en el detalle, no en la clave.
- `state-without-behaviour`: tipo con al menos un campo de instancia cuyos métodos son todos accesores triviales
  (nombre de accesor o de campo, cuerpo de una sentencia) o protocolo de objeto (`equals/1`, `hashCode/0`,
  `toString/0`), o que no tiene métodos. Exentos por forma: el que extiende `*Exception` / `*Error` / `Throwable`;
  el `record`; la clase con todos los campos `final` y sin setters. Lo que queda es el bean mutable. El valor
  inmutable interrogado desde afuera sigue siendo de `data-without-behaviour`.

"Protocolo de objeto" hoy está escrito dos veces (`ClonedMethod.OBJECT_METHODS`, `UnpromisedMember.OBJECT`). Se
define una vez (`rules/ObjectMethod`, enum con nombre y aridad) y las dos reglas viejas pasan a usarlo **solo si los
goldens quedan idénticos**.

### D8. Cómo se trata un hallazgo de una regla nueva en cerco

1. Mientras es candidata no corre en `SelfCheckTest`, salvo que cerco ya esté en cero: en ese caso su id se suma a
   `SelfCheckTest.HELD_CANDIDATES` en la misma fase (red contra la regresión).
2. Para adoptar una regla, cerco tiene que estar en cero **arreglando el código** (F11), regla por regla, sumando el
   id a `HELD_CANDIDATES` cuando llega a cero. Nada de exenciones: cerco no tiene baseline.
3. Única salvedad propuesta, a confirmar (Preguntas, 3): hallazgos que no se pueden arreglar sin romper un formato
   público. Caso conocido: los 16 campos `@Parameter` de `AbstractCercoMojo` (son la configuración del `pom.xml` de
   cada adoptante).

### D9. Formatos en disco y claves

- No cambia `cerco baseline v1`, ni `Settings.fingerprint()` de los defaults, ni la forma de ninguna clave existente.
- Claves nuevas: por método, `archivo|<Method.member()>` (la misma de `method-length`); por tipo,
  `archivo|<nombre calificado>` (`DeclaredType.name()`); ausencia, `archivo|<miembro>|<qué>`. Nunca una línea.
- `project.json` gana dos propiedades por operación; se lee el viejo (D4).

### D10. Qué no entra

Presencia de P01 y P05, P22 como descuento, P09, P10, P14, P18, techo de profundidad, techo por zona, reglas de
proyecto en `quick`, piso de módulo (`Floored`), quitar `method-length`.

---

## F0 — Línea de base y chequeos previos

**Objetivo**: saber de dónde se parte, sin tocar código.

**Pasos**:
1. `mvn -q test` verde en `3746c78`. Anotar cantidad de tests y duración.
2. `git diff --stat src/test/resources/golden` vacío.
3. Buscar `middle-man` en las autopsias archivadas de los proyectos que usan cerco
   (`grep -rl "middle-man" <proyecto>/.cerco/sealed/autopsies 2>/dev/null` en oozx-cerco, zx-lift, cerco-demo-2,
   chuin, guia). Si alguna lo propone como `rule:` o `same-as:`, retirarlo (F8) reabre esa deuda: anotarlo y avisar.
4. Confirmar que `GoldenCorpus` toma cualquier directorio `G/corpus/smells/<Clase>/<test>/` (para la clase de tests
   nueva de F3).

**Aceptación**: `wiki/plans/cerco-gramatica-paso1-f0-resultados.md` con los cuatro datos. Sin commit de código.

## F1 — Índice: forma del cuerpo y "lo heredado"

**Objetivo**: que una regla pueda preguntar qué hace el método que un supertipo del proyecto declara.

**Archivos**: `project/Body.java` (nuevo), `project/Operation.java`, `project/Declarations.java`,
`project/Project.java`, `rules/OverriddenToNothing.java` (solo para usar la consulta nueva, sin cambiar lo que
encuentra); tests nuevos `T/project/BodyTest.java`, `T/project/ProjectInheritedTest.java`,
`T/project/RecallToleranceTest.java`.

**Pasos (TDD)**:
1. `BodyTest`: de un `MethodDeclaration` parseado sale `ABSENT` (abstracto, de interfaz sin cuerpo), `EMPTY`,
   `THROWS`, `CONSTANT` (`return 1;`, `return -1;`, `return "x";`, `return true;`), `OTHER` (lo demás, incluido
   `return X;` y `return null;`). `Body` es un enum con comportamiento: cada constante sabe reconocerse; nada de
   cadena de `if`.
2. `Operation(name, parameters, returns, body, inheritable)` con constructor compacto que lleva un `body` nulo a
   `OTHER`. `Declarations` lo llena; el accesor sintetizado de un componente de record es `OTHER`, `inheritable`.
3. `ProjectInheritedTest`: `Project.inherited(String type, String operation, int arguments)` devuelve el tipo del
   proyecto más cercano hacia arriba que declara ese nombre y aridad con `inheritable`, y su `Operation`; vacío si
   ninguno; no se cuelga con un ciclo de supertipos; un supertipo de biblioteca corta la rama.
4. `RecallToleranceTest`: un JSON escrito a mano con la forma de 0.35.0 (sin `body` ni `inheritable`) se carga y
   todas las operaciones dan `Body.OTHER`; ida y vuelta de un proyecto nuevo conserva el `body`.
5. `OverriddenToNothing.promisedBy` pasa a usar `Project.inherited` **manteniendo "por nombre"**: en esta fase la
   candidata encuentra exactamente lo mismo.

**Aceptación**: `mvn -q test -Dtest='BodyTest,ProjectInheritedTest,RecallToleranceTest,ReadingsTest,CandidatesTest'`
verde; suite entera verde; `git diff --stat src/test/resources/golden` **vacío**; `SelfCheckTest` y
`ArchitectureTest` verdes.

**Commit**: `feature: el índice sabe la forma del cuerpo y qué hereda un método`

## F2 — Vocabulario de medida

**Objetivo**: las definiciones de D3, una sola vez, probadas sobre fragmentos.

**Archivos**: paquete nuevo `measure/`: `MethodShape.java` (sobre un `CallableDeclaration`: `statements()`,
`parameters()`, `decisions()`, `nesting()`, `usesItsObject()`, `forwards()`), `TypeShape.java` (sobre un
`TypeDeclaration`: `methods()`, `fields()`, `shapes()`), `package-info.java`; tests `T/measure/MethodShapeTest.java`,
`T/measure/TypeShapeTest.java`.

**Pasos (TDD)**: un test por fila de la tabla de D3, con el caso que cuenta y el que no. Mínimos obligatorios:
- una cadena de stream de ocho líneas es **una** sentencia; un lambda con bloque de tres sentencias suma tres;
- `else if` no baja el anidamiento; `if` dentro de `for` dentro de lambda con bloque da 3;
- `a && b || c` son dos decisiones; un `switch` con tres `case` y `default` son tres;
- los métodos de una clase anónima no suman al método que la contiene;
- `usesItsObject`: verdadero con `this`, con llamada sin receptor, con un nombre que no es local ni parámetro; falso
  cuando solo usa parámetros, locales y llamadas con receptor;
- `fields()` cuenta componentes de record y no cuenta `static`.

Se recorre con visitantes de JavaParser (`VoidVisitorAdapter` / `GenericVisitorWithDefaults`), como `Declarations`.
Nada guarda nodos después de medir.

**Aceptación**: `mvn -q test -Dtest='MethodShapeTest,TypeShapeTest'` verde; suite entera verde; goldens sin cambio;
`SelfCheckTest` y `ArchitectureTest` verdes.

**Commit**: `feature: medidas de método y de tipo con una sola definición`

## F3 — Seis techos como candidatas

**Objetivo**: pieza 1 de §5.1, sin frenar a nadie.

| id | Clase | Techo | Clave | Alcance |
|---|---|---|---|---|
| `method-statements` | `MethodStatements` | 15 | `archivo\|miembro` | por archivo |
| `method-parameters` | `MethodParameters` | 3 | `archivo\|miembro` | por archivo |
| `method-decisions` | `MethodDecisions` | 4 | `archivo\|miembro` | por archivo |
| `method-nesting` | `MethodNesting` | 2 | `archivo\|miembro` | por archivo |
| `type-fields` | `TypeFields` | 8 | `archivo\|tipo` | por archivo |
| `type-methods` | `TypeMethods` | 60 | `archivo\|tipo` | **de proyecto** |

`type-methods` no mide la fachada sin campos de instancia y, al concluir, descarta las raíces con 3+ subtipos en el
proyecto (`Project.below`). Por eso declara `perFile() == false`: el veredicto no puede depender del índice
recordado. Es la primera regla `Ceilinged` de proyecto.

**Archivos**: las seis clases en `rules/` (cada una `final class X extends CardedRule implements BudgetRule`, con la
ficha armada por `said(ceiling)` como `MethodLength`), `rules/CandidateCatalog.java`,
`T/rules/GrammarBudgetsTest.java`, `T/engine/EngineTest.java` (un caso), casos en
`G/corpus/smells/GrammarBudgetsTest/<test>/src/main/java/p/F0.java.txt`.

**Pasos (TDD)**:
1. Por regla: un test con un fragmento sobre el techo, otro justo en el techo, y el detalle esperado
   (`"17 statements in p.A.f() (ceiling 15)"`). Cada ficha lleva `Diagnosis` con su "no es arreglo":
   partir en `part1()` / `part2()` que se pasan todo; objeto de parámetros mudo; mover campos a un `Map`.
2. `type-methods`: fachada sin campos no se mide; raíz de 3 subtipos no es hallazgo; clase de 61 métodos con campos y
   sin subtipos, sí.
3. `EngineTest`: un proyecto de juguete congela un `type-methods`, una corrida parcial no lo toca, una completa lo
   baja. **Si el motor no sostiene un techo de proyecto**, plan B: `type-methods` vuelve a ser por archivo y exceptúa
   por forma (sin campos, o `abstract` / interfaz); anotarlo en el cierre de fase.
4. Registrar las seis en `CandidateCatalog.all()`. Copiar a mano cada fragmento positivo a `G/corpus/smells/...`.
5. Regenerar **solo** `RuleCardGoldenTest`, `RuleFindingsGoldenTest`, `SurveyGoldenTest` con `-Dgolden.update=true`.
6. Para cada una de las seis en la que cerco ya esté en cero, sumar el id a `SelfCheckTest.HELD_CANDIDATES`.

**Aceptación**: suite entera verde; el diff de goldens toca solo `rule-cards.txt`, `findings-default.txt`,
`findings-strict.txt` y `reports/survey-corpus.txt`, y **solo agrega** líneas de los seis ids nuevos (más las que
otras reglas den sobre los casos nuevos del corpus); `GoldenCoverageTest` verde; `RulesTest` sigue contando 45.

**Commit**: `feature: seis techos de la gramática como candidatas`

## F4 — Espejo en `survey`

**Objetivo**: pieza 5 de §5.1. Por módulo, las medidas de s2, sin portón, con la fila de referencia al lado.

**Archivos**: `measure/Spread.java` (histograma entero → p50, p90, p95, p99, máx), `measure/Profile.java` (los
contadores y `Spread` de un módulo), `measure/ProfileMap.java` (hermano de `surface/SurfaceMap`:
`visit(ModulePath, ParsedFile)` y `of(ModulePath, Project)`), `engine/Survey.java` (`Surveyed` gana `Profile`),
`engine/Pass.java` (dar el `Project` de la pasada a `Survey`, dentro del paquete), `report/MirrorText.java` (la
sección; `SurveyReport` solo la agrega), `T/measure/SpreadTest.java`, `T/measure/ProfileMapTest.java`,
`T/golden/ReportGoldenTest.java`, `T/golden/SurveyGoldenTest.java`, golden nuevo `G/reports/survey-mirror.txt`.

Qué imprime, por módulo y con una fila fija `smalltalk (s2)`:

| Columna | Definición | Referencia s2 |
|---|---|---|
| métodos | de instancia, con cuerpo | — |
| sin condicional % | cero `if` / ternario / `switch` | 78,3 |
| sentencias, decisiones, parámetros, anidamiento | p50 / p90 / p95 / p99 / máx | sent. p95 8, p99 15; dec. p95 2, p99 5; par. p99 3 |
| parámetros de constructor | p95 / p99 / máx | sin medir |
| métodos por tipo, campos por tipo | p50 / p90 / p95 / p99 / máx | 5 / 25 / 39 / 84; campos p95 5, p99 8 |
| profundidad de `extends` | máx dentro del proyecto | p95 4, máx 6 |
| redefine % | redefine algo de un supertipo del proyecto (`Project.inherited`) | 24,0 |
| decisiones de tipo | `instanceof`, cast a referencia, patrón de tipo; fuera de `equals` | 0,4 % de los métodos |
| redefiniciones por decisión de tipo | cociente; "—" si no hay decisiones | 52 |
| en familias % | mismo nombre y aridad implementado en 3+ tipos del módulo | 45,8 |
| reenvío a campo %, reenvío a sí mismo % | una sentencia que delega | 5,7 y 8,9 |
| iteración interna % | `forEach` / stream contra `for` / `while` | 72,7 |
| usa su objeto % | `MethodShape.usesItsObject()` | 90,3 |
| tipos solo datos % | la definición de `state-without-behaviour` sin exenciones | 2,0 |
| estáticos que pasan solo por prefijo | pasan `no-static-method` por nombre y no por forma | — (para Preguntas, 2) |

**Pasos (TDD)**:
1. `SpreadTest`: percentiles de series conocidas, serie vacía, un solo valor.
2. `ProfileMapTest` (estilo `SurfaceMapTest`): fragmentos → contadores exactos de cada columna; divisiones por cero
   dan 0 o "—".
3. `Survey.take` visita `ProfileMap` en el mismo recorrido que `SurfaceMap`; no se guarda ningún AST.
4. `MirrorText` formatea con `Locale.ROOT` explícito (hoy el mojo usa el locale de la máquina; no se cambia lo
   viejo). Va después de la sección de superficie.
5. Goldens: `reports/survey.txt` gana la sección; `reports/survey-mirror.txt` nuevo con un reactor de juguete que
   ejercite percentiles y familias; `SurveyGoldenTest.render` imprime el perfil por módulo, así
   `reports/survey-corpus.txt` tiene números reales sobre el cerco congelado.

**Aceptación**: `mvn -q test -Dtest='SpreadTest,ProfileMapTest,ReportGoldenTest,SurveyGoldenTest'` verde; suite
entera verde; el diff de goldens toca solo `reports/survey.txt` (sección agregada, lo anterior intacto),
`reports/survey-mirror.txt` (nuevo) y `reports/survey-corpus.txt` (líneas de perfil); `SelfCheckTest` verde.

**Commit**: `feature: espejo en survey con las definiciones del corpus Smalltalk`

## F5 — Conformidad

**Objetivo**: pieza 3 de §5.1, según D5.

**Archivos**: `rules/OverriddenToNothing.java`, `rules/RefusedInTheRoot.java` (nuevo, `PlacesRule`),
`rules/CandidateCatalog.java`, `T/rules/CandidatesTest.java`, `T/rules/GrammarCandidatesTest.java` (nuevo),
`G/corpus/smells/...`, `doc/reglas/overridden-to-nothing.md`, `doc/reglas/refused-in-the-root.md` (nuevo).

**Pasos (TDD)**:
1. Reescribir `CandidatesTest.anInheritedOperationAnsweredWithNothing` con la tabla de D5: una fila, un caso.
   Agregar: override sin `@Override` resuelto por nombre y aridad; homónimo de otra aridad no cuenta; vacío sobre
   `default` vacío no cuenta; vacío sobre `default` con cuerpo sí.
2. `OverriddenToNothing.gather` junta todo método con cuerpo `EMPTY` o `THROWS` (no estático, no privado);
   `conclude` decide con `Project.inherited` y el `Body` del padre. El detalle dice qué hacía el padre.
3. `RefusedInTheRoot`: positivo (clase con dos subtipos y `void m() { throw new UnsupportedOperationException(); }`),
   `default` que tira en interfaz con implementadores, y negativos (sin subtipos; es a su vez override de algo del
   proyecto: ese es de la otra regla). Modelo que falta: `hierarchy-without-is-a`. "No es arreglo": cambiar el
   `throw` por cuerpo vacío o por `return null`.
4. Corpus: caso nuevo para `refused-in-the-root`; el de `overridden-to-nothing` se actualiza con el fragmento nuevo.
5. Regenerar los cuatro goldens de candidatas.
6. cerco: verificar que `overridden-to-nothing` da cero en `src/main` y sumarlo a `HELD_CANDIDATES`; lo mismo con
   `refused-in-the-root` si da cero.
7. Fichas: en `overridden-to-nothing.md`, sección nueva "Cambio 0.36.0" con la tabla de D5 y lo que se pierde del
   sondeo viejo; ficha nueva de `refused-in-the-root` con §2 y §3 "pendiente de F10".

**Aceptación**: suite entera verde; en los goldens, de `overridden-to-nothing` quedan `Rom.write(int)` y los casos
nuevos, y salen `Rom.reset()` y `Box.show(String)`: **es el cambio aprobado por D5 y el cierre de fase lo lista
línea por línea**; `SelfCheckTest` verde con las candidatas sumadas.

**Commit**: `feature: la conformidad se compara con lo que hacía el padre`

## F6 — Ausencia con alternativa

**Objetivo**: pieza 4 de §5.1, según D6. Las tres por archivo: corren en `quick` el día que se adopten.

**Archivos**: `rules/OptionalAsked.java`, `rules/OptionalToNull.java`, `rules/SentinelReturned.java` (las tres
`FoundInPlaceRule`), `rules/CandidateCatalog.java`, `T/rules/GrammarCandidatesTest.java`, `G/corpus/smells/...`,
tres fichas nuevas en `doc/reglas/`.

**Pasos (TDD)**:
1. `optional-asked`: positivos `if (o.isPresent()) return o.get();` y `o.isEmpty()` + `o.get()` con `o` declarado
   `Optional<…>`; negativos `list.isEmpty()` + `list.get(0)`, `o.map(..).orElseGet(..)`, `isPresent()` solo como
   pregunta final. Clave `archivo|miembro|<receptor>`.
2. `optional-to-null`: `.orElse(null)` en cualquier lugar. Clave `archivo|miembro|orElse(null)`.
3. `sentinel-returned`: positivos `int find(..) { ... return -1; }` con otro `return` de valor, y lo mismo con `""`;
   negativos: método cuyo único `return` es el literal (es constante, no centinela), `return 0`, `orElse("")`.
   Clave `archivo|miembro|<literal>`.
4. Modelo que falta: `variation-as-data` (el mismo de `no-null-return`). "No es arreglo" de cada una nombra a las
   otras dos y a `boolean found` + valor.
5. Corpus, catálogo, los cuatro goldens.
6. `HELD_CANDIDATES` para las que den cero en cerco (se espera que `optional-to-null` no: tiene 4 sitios).

**Aceptación**: suite entera verde; goldens: solo agregados de los tres ids; `SelfCheckTest` verde.

**Commit**: `feature: tres candidatas para la ausencia esquivada`

## F7 — El método usa su objeto y la clase tiene comportamiento

**Objetivo**: pieza 2 de §5.1, según D7. Por archivo.

**Archivos**: `rules/ObjectMethod.java` (nuevo), `rules/MethodIgnoresItsObject.java`,
`rules/StateWithoutBehaviour.java`, `rules/CandidateCatalog.java`, `T/rules/GrammarCandidatesTest.java`,
`T/rules/AstVocabularyTest.java`, `G/corpus/smells/...`, dos fichas nuevas; opcional `rules/ClonedMethod.java` y
`rules/UnpromisedMember.java` (pasar a `ObjectMethod`).

**Pasos (TDD)**:
1. `ObjectMethod` (`equals/1`, `hashCode/0`, `toString/0`), fijado en `AstVocabularyTest`.
2. `method-ignores-its-object`: tipo de 5 métodos con 1 que solo usa parámetros → hallazgo (20 %); tipo de 12 con
   1 → no (8 %); no cuentan `@Override`, estáticos, cuerpos `EMPTY` / `THROWS` / `CONSTANT`, ni interfaces. El
   detalle nombra los métodos y la proporción. Modelo: `behaviour-not-on-owner`. "No es arreglo": leer un campo
   sin usarlo, o volver el método `static` privado.
3. `state-without-behaviour`: bean con setters → hallazgo; con un método que calcula → no; `record` → no; clase de
   campos `final` sin setters → no; `class X extends RuntimeException` → no; getter cuyo cuerpo calcula cuenta como
   comportamiento. Modelo: `behaviour-not-on-owner`. "No es arreglo": un `describe()` que nadie llama.
4. Corpus, catálogo, los cuatro goldens.
5. Migrar `ClonedMethod` y `UnpromisedMember` a `ObjectMethod` **solo si** los goldens quedan byte a byte iguales;
   si no, dejarlo anotado para después.
6. Anotar en el cierre de fase cuántos hallazgos da cada una en `src/main` de cerco (un test `@Tag("metrics")`
   como `StrictSelfMetricTest`, que imprime y no afirma). Es el dato de tamaño de F11.

**Aceptación**: suite entera verde; goldens: solo agregados de los dos ids; `SelfCheckTest` verde.

**Commit**: `feature: candidatas para el método que ignora su objeto y el estado sin comportamiento`

## F8 — Retirar `middle-man`

**Objetivo**: decisión 10. El reenvío es mecanismo (P21), no falta.

**Archivos**: borrar `rules/MiddleMan.java`; `rules/CandidateCatalog.java`; `T/rules/CandidatesTest.java` (quitar
`aClassThatOnlyPassesCallsOn`); `doc/reglas/middle-man.md` (queda como constancia, `Estado: **retirada en 0.36.0**`
y el motivo); goldens.

**Pasos**:
1. Si F0 encontró una autopsia que lo pide, frenar y avisar antes de borrar.
2. Borrar clase, entrada y test. El caso `G/corpus/smells/CandidatesTest/aClassThatOnlyPassesCallsOn/` **se queda**
   (otras reglas hablan de él). No se toca `G/corpus/cerco/**` (es una foto congelada).
3. Si F4 necesita reconocer el reenvío, esa lógica ya vive en `MethodShape.forwards()`; no se conserva nada de
   `MiddleMan`.
4. Regenerar los cuatro goldens de candidatas.

**Aceptación**: suite entera verde; el diff de goldens solo **quita** el bloque y las líneas de `middle-man`;
`grep -rn "middle-man" src/main` vacío.

**Commit**: `refactor: se retira la candidata middle-man, el reenvío es mecanismo`

## F9 — Ajustes de reglas activas por forma

**Objetivo**: decisiones 8 y 9. Las dos **aflojan** reglas adoptadas: en un proyecto con baseline, lo congelado que
deja de ser hallazgo va a `loosened` y una persona lo acepta con `mvn cerco:approve`. Se anuncia en la nota de la
versión.

**Archivos**: `rules/KeptByIndex.java`, `rules/NonPrivateStaticMethod.java`, `T/rules/NewRulesTest.java`,
`T/rules/RulesTest.java`, goldens de hallazgos y de fichas, `README.md` (fila de `no-static-method`).

**Pasos (TDD)**, dos commits:

*9a, `kept-by-index`*:
1. Test: un tipo que **es** una estructura de datos no es hallazgo. Forma: su supertipo directo, resuelto con
   `ImportTable` a `java.util` o `java.lang`, es `Iterable`, `Iterator`, `Collection`, `List`, `Set`, `Queue`,
   `Deque`, `Map`, `AbstractList`, `AbstractCollection`, `RandomAccess` o `CharSequence`. Un homónimo del proyecto
   (`p.List`) no exime. Los tres positivos actuales (`MenuBar`, `Grid`, `Group`) siguen.
2. Sigue siendo `FoundInPlaceRule` (sin índice: corre igual en `quick`). El "no es arreglo" suma: implementar
   `Iterable` solo para pasar.

*9b, `no-static-method`*:
1. Test: además de "devuelve su tipo", pasan `Optional<Propio>` y el tipo propio escrito calificado
   (`Outer.Propio`). `RulesTest.staticMethodsExceptMainAndFactories` cambia una expectativa: `maybe()` deja de ser
   hallazgo; `count()` sigue.
2. Los prefijos y `Settings.factoryPrefixes` **no se tocan** (Preguntas, 2). El texto de la ficha de la regla pone
   la forma primero.

**Aceptación** (cada commit): suite entera verde; el diff de goldens solo **quita** hallazgos de esa regla y cambia
su bloque en `rule-cards.txt` y `explain.txt`; `G/formats/fingerprint.txt` **sin cambio**; `SelfCheckTest` verde.

**Commits**: `fix: kept-by-index deja pasar a los tipos que son una estructura de datos` y
`fix: no-static-method reconoce la fábrica que devuelve Optional de su tipo`

## F10 — 0.36.0, sondeo y fichas. Pausa

**Objetivo**: los números que el protocolo pide para decidir.

**Pasos**:
1. Versión 0.36.0: `pom.xml`, `README.md` (snippet de instalación, "hoy doce" → la cuenta real de candidatas, el
   espejo en la fila de `survey`), `doc/CERCO.md` §7 (fila de la versión, con el aviso de `loosened` de F9) y §5.1
   (cuentas), Javadoc de `SelfCheckTest`. `mvn -q install` (uno solo).
2. Sondeo, **una corrida por vez**: `mvn com.github.fpetrola:cerco:0.36.0:survey -Dcerco.sample=10` en cerco y en
   los proyectos que Fernando indique (Preguntas, 1). En el worktree de oozx: `mvn -o`, nunca `install`, nunca
   `-rf`, y no tocar la rama `traduccion`.
3. Por candidata nueva o cambiada (12): completar §2 (tabla por módulo) y §3 (muestra de hasta 10, clasificada por
   Claude, con el sitio) de su ficha. §4 propone; no decide.
4. `wiki/plans/cerco-gramatica-paso1-f10-resultados.md`: el espejo de cada proyecto contra la fila de s2; por regla,
   hallazgos, precisión de la muestra y deuda en cerco; qué umbral confirma o mueve cada medida (en particular
   sentencias 15, y el piso de `method-ignores-its-object`); y el tamaño estimado de F11.

**Aceptación**: 0.36.0 instalada; 12 fichas con sondeo y muestra; archivo de resultados; suite verde.

**Commits**: `chore: cerco 0.36.0, candidatas de la gramática y espejo` y `docs: sondeo de las candidatas de la gramática`

**Pausa obligatoria.** Fernando decide, regla por regla: adoptar, ajustar y volver a medir, o descartar. Las fases
siguientes solo corren para las reglas que diga.

## F11 — cerco cumple (solo reglas con decisión de adoptar)

**Objetivo**: cero hallazgos de cada regla a adoptar en `src/main` de cerco.

**Pasos**: una sub-fase y un commit por regla, de la más barata a la más cara según F10. En cada una: arreglar el
diseño (no la letra: cada ficha dice qué no es arreglo), suite verde, sumar el id a `SelfCheckTest.HELD_CANDIDATES`.
Si una regla pide más de ~15 archivos, se parte por paquete. Los arreglos no cambian formatos en disco: los goldens
de `formats/`, `engine/` y `approval/` no se mueven.

Conocido de antemano: `optional-to-null` (4 sitios), `method-parameters` (~19 métodos), `type-fields`
(`Outcome`, `Settings`, `Declared`; `AbstractCercoMojo` según Preguntas, 3).

**Aceptación** (cada sub-fase): suite entera verde; `SelfCheckTest` verde con el id sumado; goldens sin cambio.

## F12 — Adopción y 0.37.0

**Objetivo**: las reglas decididas pasan a frenar.

**Archivos**: `rules/RuleCatalog.java` (lista nueva `fromTheGrammar()`, al final de `every()`),
`rules/CandidateCatalog.java`, `T/rules/SelfCheckTest.java` (salen de `HELD_CANDIDATES`), `T/rules/RulesTest.java`
(la cuenta de 45), `README.md` (tabla de reglas), `doc/CERCO.md` §5.1 y §7, fichas (`Estado: **adoptada en
0.37.0** por decisión de Fernando (<fecha>)`), goldens.

**Pasos**:
1. Mover los constructores. Los techos conservan su constante.
2. Regenerar goldens: `rule-cards.txt`, `explain.txt`, `findings-*.txt`, `reports/survey-corpus.txt`, y todos los
   que imprimen la lista `frozen` (`engine/*.txt`, `formats/witness.txt`, `approval/*.txt`).
   `formats/fingerprint.txt` **no cambia**.
3. Versión 0.37.0 y nota: cada proyecto congela las reglas nuevas en su siguiente corrida completa; en `quick` se
   saltean hasta entonces.

**Aceptación**: suite entera verde; `SelfCheckTest` verde sin candidatas sostenidas de las adoptadas; en los goldens
de árbol, el único cambio es la lista `frozen` más larga; `mvn -q install`.

**Commit**: `feature: cerco 0.37.0, reglas de la gramática adoptadas`

---

## Riesgos

| Riesgo | Prob. | Impacto | Mitigación |
|---|---|---|---|
| Los umbrales son de Smalltalk y no se trasladan a Java (sentencias sobre todo: una cadena de stream es una) | alta | alto | Nada frena hasta F12; F4 y F10 miden antes; D3 fija la definición y el espejo la muestra al lado de s2 |
| F11 resulta grande (P08 y parámetros en cerco) | media | alto | F7 y F10 dan el tamaño antes de comprometerse; adopción regla por regla; partir por paquete |
| `method-ignores-its-object` con umbral de proporción: sumar un método limpio saca el hallazgo, y en un adoptante eso es "arreglado" y debe autopsia | media | medio | Clave sin los nombres de los métodos; F10 evalúa un piso absoluto; decidir antes de adoptar |
| Un techo de proyecto (`type-methods`) no encaja con el motor | baja | medio | Test de motor en F3 y plan B por archivo |
| F5 pierde verdaderos positivos (vacío sobre interfaz) | segura | medio | Es D5, letra de la gramática; se lista en el cierre y en la ficha; Preguntas, 4 |
| F9 afloja reglas adoptadas: `loosened` y firma en cada adoptante | segura | bajo | Nota de versión; es el mecanismo previsto (CERCO.md §3.11) |
| `implements Iterable` como salida barata de `kept-by-index` | media | bajo | Va en el "no es arreglo"; `handed-out-whole` y `walked-from-outside` siguen mirando |
| Un `project.json` viejo rompe el primer `quick` tras actualizar | baja | bajo | Constructor compacto y `RecallToleranceTest` (F1) |
| Regenerar goldens tapa un cambio no querido | media | alto | Regenerar solo las clases nombradas en la fase; el cierre de fase describe el diff; queen-of-hearts lo revisa contra "solo agrega / solo quita" |
| Dos corridas de Maven a la vez con 6 GB | media | alto | Regla de ejecución del encabezado; el sondeo de F10 va de a un proyecto |
| Fases en paralelo chocan en los cuatro goldens de candidatas | alta | bajo | Integrar en serie, regenerando al integrar |
| No hay proyecto Java de referencia: no se puede aplicar "separa 3 veces" | alta | medio | Preguntas, 1; el criterio que queda es "deuda que el dueño reconoce" y la comparación con s2 |

## Preguntas abiertas (con recomendación)

1. **Corpus Java de referencia (§5.2, 11).** ¿Sobre qué proyectos corre F10, y hay alguno que valga como buen OOP?
   El estado de la investigación dice que chuin, guia y `emulator` no lo son. *Recomendado*: sondear cerco, oozx y
   zx-lift como "código real", y decidir con precisión de muestra + deuda reconocida + espejo contra s2, sin
   criterio de separación.
2. **`no-static-method`: ¿quitar los prefijos de fábrica?** La regla ya acepta por forma. Quitar
   `of/from/parse/create/valueOf/copyOf` endurece una regla adoptada: rojo nuevo en los proyectos, cambia
   `Settings.DEFAULTS` (firma en cada adoptante) y el parámetro del `pom`. *Recomendado*: no en este paso; F4 cuenta
   cuántos estáticos pasan solo por nombre y se decide con ese número.
3. **Deuda de cerco atada a un formato público.** `AbstractCercoMojo` tiene 16 campos `@Parameter`; bajarlos a 8
   cambia el `pom.xml` de todos. *Recomendado*: `SelfCheckTest` lleva una lista explícita, con motivo, de techos
   propios que solo bajan (hoy ya es un trinquete manual), limitada a casos así. La alternativa es no adoptar
   `type-fields` hasta rediseñar la configuración.
4. **Conformidad: el vacío sobre un método de interfaz deja de ser hallazgo.** Es lo que dice la gramática, y limpia
   los 4 falsos positivos de cerco, pero pierde casos como `ReadOnlyMemoryImplementation.reset()`. *Recomendado*:
   seguir la gramática y mirar en F10 cuánto se pierde.
5. **`method-length` (40 líneas) convive con `method-statements` (15).** *Recomendado*: sí en este paso; retirarla
   es una decisión firmada para más adelante.
6. **Quién aprueba los diffs de goldens.** La política vigente pide decisión explícita. *Recomendado*: las fases de
   la etapa A quedan aprobadas por este plan mientras el diff cumpla su criterio ("solo agrega" / "solo quita" /
   la lista de D5); F12 la aprueba Fernando.

## Referencias

- `wiki/plans/cerco-reglas-oop-gramatica.md` §1.7, §3.1 (P02, P04, P08, P17, P20, P23), §4.2, §5.1, §5.2, §7
- `wiki/plans/cerco-reglas-oop-r1-estado.md` §3.2, §3.3, §3.5, §3.6
- `wiki/plans/cerco-reglas-oop-s2-smalltalk-corpus.md` §1, §2 (T1–T4), §3
- `doc/plan-smells-de-modelo.md` §8 (protocolo de candidatas)
- `doc/CERCO.md` §3.5 (adopción), §3.11 (testigo y regla aflojada), §12 (agregar una regla)
- `wiki/plans/cerco-hook-mensaje-corto-plan.md` (forma de plan, cierre de fase y estado)
- Código: `rules/BudgetRule`, `rules/MethodLength`, `rules/OverriddenToNothing`, `rules/NonPrivateStaticMethod`,
  `rules/KeptByIndex`, `rules/CandidateCatalog`, `rules/RuleCatalog`, `project/Declarations`, `project/Recall`,
  `engine/Survey`, `surface/SurfaceMap`, `report/SurveyReport`, `T/rules/SelfCheckTest`, `T/golden/Golden`
