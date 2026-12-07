# r1 — Estado actual de cerco (0.35.0): reglas, motor y pendientes

Fuente: código en `src/main/java/com/fpetrola/cerco` (`rules/RuleCatalog`, `CandidateCatalog`, la `RuleCard` de cada
regla, `project/`, `model/`, `baseline/`, `engine/Survey`), `doc/CERCO.md`, `doc/reglas/*.md` (25 fichas),
`doc/plan-smells-de-modelo.md`, `wiki/plans/cerco-oop-refactor-backlog-reglas.md` y `git log` (130 commits). Solo
lectura; nada se corrió. Ojo: el encabezado de `doc/CERCO.md` todavía dice "0.2.0, 21 reglas"; el dato vigente está
en su §5.1 y en el código.

## 0. En una página

- **45 reglas activas** con los defaults (29 "primeras" + 16 salidas del plan de smells), **2 más** si el proyecto
  prende `sealedSurface` (apagado por defecto) y **13 candidatas** que solo corre `cerco:survey`.
- Desde 0.13.0 (29 reglas): +16 adoptadas, +2 de superficie, +13 candidatas. Quitada una sola candidata
  (`parallel-model`, reemplazada por `kept-together`). Ninguna regla activa se quitó (`enum-decided-outside` sigue
  aunque `enum-decided-across` la contiene: sacar una regla se firma).
- **Casi todo es prohibición.** No hay ninguna regla de proporción. Lo único con forma de obligación es la
  superficie sellada (`unpromised-member`: todo miembro no privado tiene que estar prometido por una interfaz) y
  `parseable`. No existe ningún chequeo "tiene que haber un visitor / una jerarquía / un tipo de valor".
- **Motor: sintaxis, sin symbol solver** (solo `javaparser-core` 3.26.3). Hay un índice propio (`Project`) que
  resuelve por nombre simple + imports. Las reglas de proyecto **no corren en `quick`**; corren en `audit` (hook
  `Stop`) y en CI.
- **El baseline solo sabe dos cosas**: contar hallazgos por clave (multiset) y techos enteros por clave que solo
  bajan. No hay "piso que solo sube" ni medida de proyecto.

## 1. Todas las reglas

Mecanismo: **A** = por archivo (corre también en `quick`); **P** = de proyecto (estado acumulado archivo por archivo
y conclusión al final; solo corrida completa); **P+i** = de proyecto y además le pregunta al índice `Project`;
**T** = métrica con techo. Tipo: **Proh** = prohibición, **Oblig** = presencia u obligación, **Prop** = proporción.
Umbrales entre paréntesis (constantes en el código, no configurables salvo los techos). La distinción P / P+i es
aproximada (por la clase base y las preguntas al índice que se ven en el código); varias reglas A también le
preguntan al índice, pero solo para la lectura (consejo).

### 1.1 Activas (45, en orden de reporte)

| id | qué detecta | principio | mec. | tipo |
|---|---|---|---|---|
| `parseable` | archivo que el parser rechaza | el cerco ve todo | A | Oblig |
| `no-package-cycles` | paquetes que se importan en ciclo | bajo acoplamiento | P | Proh |
| `no-mutable-static` | campo `static` no `final` | encapsulamiento | A | Proh |
| `no-public-mutable-field` | campo público no `final` | encapsulamiento | A | Proh |
| `no-instanceof` | `instanceof`, comparar `getClass()` | polimorfismo | A | Proh |
| `no-type-code` | `getKind()`/`getNodeType()`/nombre de clase comparados | polimorfismo | A | Proh |
| `no-cast` | cast a referencia, `X.class.cast`, `X.class::cast` | polimorfismo | A | Proh |
| `no-type-keyed-map` | `Map<Class, …>` | polimorfismo | A | Proh |
| `no-switch` | cualquier `switch` | polimorfismo | A | Proh |
| `no-conditional-chain` | `if / else if` de 3+ ramas | polimorfismo | A | Proh |
| `no-static-method` | método estático no privado (salvo `main` y fábricas `of/from/parse/create/valueOf/copyOf`) | objetos antes que procedimientos | A | Proh |
| `no-utility-class` | nombre terminado en `Util(s)`, `Helper(s)`, `Manager`, `Impl`, `Common`, `Misc`, `Tools` | cohesión | A | Proh |
| `no-constant-holder` | clase/interfaz solo de `static final`, sin métodos | cohesión | A | Proh |
| `no-swallowed-exception` | `catch` que no relanza ni usa la excepción | honestidad | A | Proh |
| `no-ignored-result` | resultado `boolean`/`Optional` de un método del proyecto descartado (por nombre y aridad) | honestidad | P | Proh |
| `no-null-return` | `return null` | honestidad | A | Proh |
| `no-suppressed-warning` | `@SuppressWarnings` | honestidad | A | Proh |
| `no-repeated-statements` | ventana de 6 sentencias repetida (texto normalizado) | abstracción | P | Proh |
| `no-cloned-methods` | mismo nombre y mismo cuerpo en 3+ tipos | abstracción | P | Proh |
| `flag-driven-from-outside` | otra clase llama un setter booleano desnudo con `true`/`false` | un dueño por concepto | P | Proh |
| `ask-then-tell` | `if (o.getX()) o.setX(..)` | tell, don't ask | A | Proh |
| `property-shuffle` | `x.setA(x.getB())` | tell, don't ask | A | Proh |
| `notified-by-caller` | setter ajeno seguido de `notify*/fire*/publish*` propio | cambio y aviso son una operación | A | Proh |
| `borrowed-mode` | guardar, cambiar y restaurar el modo de otro objeto | tell, don't ask (execute-around) | A | Proh |
| `refiltered-by-type` | 2+ bucles sobre la misma colección con el mismo `instanceof` | el contenedor guarda por clase | A | Proh |
| `key-holds-value` | clave construida con un valor y guardada con ese valor en un mapa | un dueño por hecho | A | Proh |
| `enum-decided-outside` | mismas constantes de un enum decididas en 2+ lugares de un archivo | polimorfismo sobre el enum | A | Proh |
| `file-length` | archivo de más de 400 líneas | cohesión | T | Proh (techo) |
| `method-length` | método de más de 40 líneas | cohesión | T | Proh (techo) |
| `flag-argument` | método no privado que ramifica por su parámetro `boolean` | un método hace una cosa | A | Proh |
| `maps-keyed-alike` | 2+ mapas con la misma clase de clave en un tipo | concepto sin clase | A | Proh |
| `named-by-text` | el mismo texto comparado (`equals`, `case`) en 2+ miembros | un caso del dominio tiene tipo | P | Proh |
| `handed-out-whole` | método no privado que devuelve la colección guardada en un campo | no entregar las entrañas | A | Proh |
| `absence-as-state` | campo comparado con `null` en 2+ métodos de su clase | Null Object / State | A | Proh |
| `reached-through` | `a.b.m()` (a través de un campo ajeno) desde 2+ miembros | Demeter / ocultamiento | P | Proh |
| `walked-from-outside` | lo que entrega un método del proyecto, recorrido en 3+ miembros de otros tipos | la estructura se recorre sola | P+i | Proh |
| `enum-decided-across` | constantes de un enum del proyecto decididas en 2+ miembros de cualquier archivo | polimorfismo sobre el enum | P+i | Proh |
| `kept-together` | 3+ tipos de familias distintas guardan los mismos 3+ campos | data clump: concepto sin clase | P+i | Proh |
| `data-without-behaviour` | un miembro pide 3+ cosas a un objeto del proyecto que solo tiene campos y accesores (3+) | datos y comportamiento juntos | P+i | Proh |
| `state-asked-across-methods` | campo testeado (flag o contra constantes) en 3+ métodos de su clase | State / Strategy | A | Proh |
| `condition-repeated` | la misma condición compuesta sobre objetos del proyecto en 2+ miembros | la pregunta tiene nombre y dueño | P+i | Proh |
| `visitor-handed-parts` | llamada a un visitor que pasa `this` más otros argumentos | el visitor recibe solo la instancia | A | Proh (forma del visitor) |
| `one-accept` | un tipo con varios métodos `accept` de visitors | solo el elemento conoce su estructura | A | Proh (forma del visitor) |
| `plural-name` | tipo con nombre en plural que guarda/entrega muchos, toma posiciones o es enum | falta el concepto en singular | A | Proh |
| `kept-by-index` | método no privado que toma un `int` para indexar su colección, o devuelve una posición | el elemento es un objeto, no un índice | A | Proh |

Con `sealedSurface` prendido (`interfaces` / `promises` / `public` / `all`; apagado por defecto, y prenderlo se firma):

| id | qué detecta | principio | mec. | tipo |
|---|---|---|---|---|
| `sealed-surface` | tipo o miembro usable por otros que el sello del módulo no tiene; sale solo con propuesta firmada (no se congela ni se exceptúa: `SignedOnly`) | el diseño se acuerda antes de construirlo | contra el sello del módulo (no es `ProjectRule`; el sello solo se adopta o achica en corrida completa) | Oblig (proceso) |
| `unpromised-member` | método, componente de record o campo no privado que ninguna interfaz de su jerarquía declara; constructor público o estático que el sello no tiene | una clase cumple promesas de interfaces | P | **Oblig** (lo más parecido a presencia que hay) |

### 1.2 Candidatas (13; solo `cerco:survey`, no frenan)

| id | qué detecta | principio / patrón | mec. | estado según ficha |
|---|---|---|---|---|
| `constant-argument` | todas las llamadas pasan el mismo literal a un parámetro (2+ llamadas) | variación que nadie usa | P | pendiente; FP con API pública que usan otros repos |
| `static-filled-by-instances` | constructor o método de instancia escribe un `static` de su tipo | estado compartido con dueño | A | pendiente; 0 en cerco |
| `unused-member` | campo privado nunca leído, método privado sin llamadas, método no privado que ni `main` ni un test nombra | lo que se guarda, se usa | P (oye tests) | mitad privada lista; la pública espera criterio de reflexión/nativo |
| `hierarchy-asked-from-outside` | subtipos (2+) de una familia del proyecto testeados en 2+ miembros de afuera; dice si la familia ya acepta un visitor | polimorfismo / **Visitor** | P+i | precisa (43 de 49), no adoptada: espera decisión |
| `set-from-outside` | un método llama 3+ setters del proyecto sobre otro objeto | encapsulamiento | P | espera decisión sobre los estados de snapshot |
| `unpacked-at-the-call` | llamada con 3+ partes de un mismo objeto del proyecto | tell, don't ask | P+i | precisa (12/13), no separa |
| `said-in-two-calls` | el mismo par de llamadas seguidas sobre un receptor en 3+ miembros | protocolo por convención | P+i | no rinde (1 caso por proyecto) |
| `one-and-many` | método para uno y homónimo para una colección | **Composite** | A | no rinde en oozx; única que apunta a Composite |
| `told-one-by-one` | 3+ sentencias seguidas con la misma llamada sobre objetos distintos | **Observer** / Composite | P+i | precisa, casi sin casos |
| `overridden-to-nothing` | `@Override` vacío o que solo tira, de algo que declara un tipo del proyecto | LSP / Refused Bequest | P+i | precisa (8/8), no separa; FP: ganchos de plantilla |
| `middle-man` | los 3+ métodos de una clase solo delegan en un mismo campo | la clase se gana su lugar | A | no rinde |
| `dispatch-by-key` | `Map<clave, función>` (switch guardado como dato) | polimorfismo / Command | A | no rinde (4 casos en 800 mil líneas); adoptada solo en `SelfCheckTest` como red anti-rodeo |
| `walked-by-the-visitor` | un `visit*` que hace `x.accept*(..)` sobre su parámetro | el elemento recorre sus partes | A | medida en un solo proyecto; 4 en cerco |

### 1.3 Qué cambió desde 0.13.0 (por `git log`)

| versión | reglas |
|---|---|
| 0.14.0 | diagnóstico (`MissingModel`, `Diagnosis`, `Hypothesis`), `survey`, candidatas. Seis primeras candidatas |
| 0.15.0 | índice `Project` y lectura por hallazgo (`Reading`). Adoptadas `flag-argument`, `maps-keyed-alike`, `named-by-text`, `handed-out-whole`, `absence-as-state`, `reached-through`, `walked-from-outside`, `enum-decided-across`, `kept-together`, `data-without-behaviour`, `state-asked-across-methods`, `condition-repeated` (41). `parallel-model` nace y se reemplaza por `kept-together` |
| 0.16–0.17 | candidatas `constant-argument`, `static-filled-by-instances`, `unused-member`; los tests cuentan como llamadores (`Inspection.hear`) |
| 0.18–0.24 | superficie sellada: medida en `survey` (0.18), `sealed-surface` (0.19), propuesta (0.20), `unpromised-member` (0.21) |
| 0.25–0.26 | `visitor-handed-parts`, `one-accept` (activas), `walked-by-the-visitor` (candidata) |
| 0.28–0.30 | `plural-name`, `kept-by-index` |
| 0.31–0.34 | sin reglas: congelado de `unpromised-member`, hallazgos y techos que se mudan con su archivo, `.cerco/sealed` |
| 0.35.0 | sin reglas: refactor de cerco sobre sí mismo; backlog de 31 candidatas nuevas (ninguna construida) |

## 2. Familias y huecos

| familia | activas | candidatas | huecos |
|---|---|---|---|
| **Polimorfismo y dispatch** | `no-instanceof`, `no-type-code`, `no-cast`, `no-type-keyed-map`, `no-switch`, `no-conditional-chain`, `enum-decided-outside`, `enum-decided-across`, `refiltered-by-type`, `state-asked-across-methods`, `flag-argument`, `visitor-handed-parts`, `one-accept` | `hierarchy-asked-from-outside`, `dispatch-by-key`, `walked-by-the-visitor`, `overridden-to-nothing`, `one-and-many` | Todo es "no decidas afuera"; **nada exige** que la jerarquía tenga la operación o el `accept`. Sin regla: `Optional.or()` encadenado, `EnumMap` como switch, reflexión (`Class.forName`, `getMethod`), ternarios anidados, guardas con `return` (backlog `guard-chain`), `boolean isX()` constante por subtipo (`boolean-kind`), `Optional<Subtipo> asX()` (`downcast-by-method`), pattern matching de `switch` sellado (cae en `no-switch`, pero sin lectura propia). Las tres de visitor solo miran la **forma** de un visitor que ya existe |
| **Encapsulamiento y tell-don't-ask** | `no-public-mutable-field`, `no-mutable-static`, `flag-driven-from-outside`, `ask-then-tell`, `property-shuffle`, `notified-by-caller`, `borrowed-mode`, `handed-out-whole`, `reached-through`, `walked-from-outside`, `kept-by-index`, `condition-repeated` | `set-from-outside`, `unpacked-at-the-call`, `said-in-two-calls`, `told-one-by-one`, `static-filled-by-instances` | Getters/setters triviales en sí no se miran (idea 7 de CERCO.md §11); `reached-through` solo ve campos, no `a.getB().m()` (backlog); getter que presta un colaborador (`lent-collaborator`); acoplamiento temporal (`buffered-between-calls`); consulta con efectos (`query-with-effects`) |
| **Datos y comportamiento** | `data-without-behaviour`, `kept-together`, `maps-keyed-alike`, `key-holds-value`, `plural-name`, `no-constant-holder` | `middle-man`, `constant-argument` | La clase anémica solo se acusa junto con quien la interroga (3+ preguntas): sin interrogador con tipo visible no hay hallazgo. Nada mide **cuánto** comportamiento tiene un tipo. Primitive obsession sin regla (medido: `int address` no separa); `boolean-crowd`, `long-parameter-list`, `exclusive-optionals`, `stateless-instance`, `constant-overrides` en backlog |
| **Duplicación** | `no-repeated-statements` (6 sentencias, texto idéntico), `no-cloned-methods` (3 tipos, cuerpo idéntico) | — | Solo clones tipo 1 (texto). Sin clones con renombres ni estructurales; sin clases anónimas/lambdas (`cloned-methods` ajuste); `parallel-overloads`, `parallel-interfaces`, `repeated-catch`, `repeated-pattern`, `repeated-literal`, `text-built-format`, `constructed-everywhere`, `copied-script` en backlog. Umbrales fijos |
| **Nombres** | `no-utility-class` (sufijos), `plural-name`, `named-by-text` | — | Nada sobre nombres de métodos (`get/set/process/handle/do`), sufijos esquivados (`Marks` en cerco-demo), ni nombres de tipo `*Data/*Info/*Service/*Processor`. `narration` (comentarios como pasos) propuesta y sin hacer |
| **Tamaño** | `file-length` (400), `method-length` (40) | — | Sin techos de parámetros, locales por método (propuesto techo 7), anidamiento (techo 3), comparaciones con `null` por archivo, complejidad, cantidad de métodos/campos. LCOM/CBO/fan-out anotados como idea (CERCO.md §11.3); `Cohesion` existe solo como lectura de `file-length` y rinde 3 de 50 |
| **Acoplamiento y paquetes** | `no-package-cycles` (por `import`) | — | Sin dirección de capas (`layer-order`/`forbidden-import`), sin nombres calificados en el cuerpo, sin ciclo entre clases, sin fan-in/fan-out, sin `ambient-dependency` (`System.*`, `now()`), sin "`new` de concreta de otro módulo" |
| **Superficie de API** | `sealed-surface`, `unpromised-member` (opcionales) | `unused-member` | Apagadas por defecto. `survey` ya mide por módulo `promised %`, firmas con `String`/`Object`/`boolean`/función (`Hint`) y miembros que nadie nombra: son medidas sin portón |
| **Errores y null** | `no-swallowed-exception`, `no-ignored-result`, `no-null-return`, `no-suppressed-warning`, `absence-as-state` | — | `Optional.get()` sin chequear, `null` como argumento, centinelas (`sentinel-value`), `catch (Exception)` genérico, `repeated-catch`, resultado ignorado de API externa (sin tipos) |
| **Otras** | `parseable` | — | Honestidad de tests, concurrencia, herencia de implementación (profundidad, `extends` de concreta), `protected` como fuga: nada |

Lectura transversal: el vocabulario cerrado `MissingModel` tiene 12 modelos (`behaviour-not-on-owner`,
`variation-as-data`, `dispatch-from-outside`, `structure-walked-from-outside`, `concept-without-a-class`,
`value-without-a-type`, `state-without-an-object`, `shape-repeated`, `knowledge-without-one-owner`,
`procedure-instead-of-model`, `protocol-by-convention`, `hierarchy-without-is-a`). Todos nombran lo que **falta**
visto desde un síntoma; ninguno se verifica como presencia.

## 3. Capacidades y límites del motor

### 3.1 Tipos y símbolos

- **Solo sintaxis.** `pom.xml` trae `javaparser-core` 3.26.3, no `javaparser-symbol-solver-core`. Nivel `JAVA_21`,
  sin comentarios (`setAttributeComments(false)`). Decisión escrita (CERCO.md §6): más rápido y sin classpath; "si
  los homónimos arruinan la precisión, el paso siguiente es leer `target/classes` (bytecode), no el symbol solver"
  (plan §6.1). ArchUnit sobre bytecode figura como idea pendiente (CERCO.md §11.2).
- Lo que hay en su lugar (paquete `project`):
  - `TypeName` + `ImportTable`: de quién es un nombre de tipo (FQN escrito, import por nombre, mismo paquete,
    import con `*`). Distingue tipo del proyecto de tipo de librería.
  - `Names`: con qué tipo se declaró un valor **dentro de su archivo** (parámetro, local, patrón, campo). `var` y
    resultados de llamadas quedan sin tipo.
  - `Chain` + `Project.typeOf`: sigue `a.b()`, campos heredados y `Tipo.estatico()` hasta el tipo donde termina,
    siempre que cada paso sea del proyecto y el método no esté sobrecargado con retornos distintos.
- Consecuencias: genéricos, sobrecargas, lambdas, tipos de librería y herencia de tipos externos no se resuelven.
  "Dos tipos con un mismo nombre simple son uno: contesta el primero declarado" (`Project`).

### 3.2 Qué sabe el índice `Project`

Por cada tipo (`Declared`): nombre simple y calificado, clase/interfaz/enum/record (`Kind`), supertipos (por nombre),
campos con su tipo escrito, métodos (`Operation`: nombre, tipos de parámetros, retorno), constantes de enum, tipo de
primer nivel, archivo (de ahí el módulo Maven y el paquete).

| pregunta | método | sirve para una regla de presencia |
|---|---|---|
| ¿lo declara el proyecto? | `declares(TypeName)`, `declared(String)` | sí |
| subtipos directos / todos | `directlyBelow`, `below` | sí: tamaño y forma de jerarquías |
| familia (la jerarquía más grande a la que pertenece) | `family` | sí |
| visitors que acepta una familia | `visitorsOf` (por `accept(XVisitor)` de un parámetro cuyo tipo termina en `Visitor`) | sí, **por convención de nombre** |
| quién declara un método con tal nombre y aridad | `declaring` | sí |
| qué enum tiene tales constantes | `enumsWith` | sí |
| tipo donde termina una cadena | `typeOf`, `declaredAt` | sí |
| lista completa | `everything()` | sí: cualquier conteo o proporción de declaraciones |

**No sabe:** quién llama a quién (no hay grafo de llamadas; cada regla que lo necesita junta sus sitios por nombre:
`IndexingRule`, `Vocabulary`, `UnusedMember`, `ConstantArgument`), cuerpos de métodos, modificadores/visibilidad,
anotaciones, si un método es abstracto o `default`, si un campo es `final`, `sealed`/`permits`, tipos genéricos
resueltos. Agregarlo es ampliar `Declared`/`Declarations` (y el JSON de `Recall`, tolerante a campos nuevos).

### 3.3 `quick` (hook `PostToolUse`): solo reglas por archivo

- `Reading` elige `RuleCatalog.perFile()` si el alcance es parcial. De las 45, **33 corren en `quick`** y 12 no
  (`no-package-cycles`, `no-ignored-result`, `no-repeated-statements`, `no-cloned-methods`,
  `flag-driven-from-outside`, `named-by-text`, `reached-through`, `walked-from-outside`, `enum-decided-across`,
  `kept-together`, `data-without-behaviour`, `condition-repeated`; tampoco `unpromised-member`). Las de proyecto las
  ataja `audit` en el `Stop` y la CI. Una regla nueva que no se adoptó se saltea con nota en las parciales.
- `Recall` guarda el índice de la última corrida completa en `target/cerco/project.json` (1 MB en oozx) y `quick`
  lo carga. **Solo alimenta la lectura (consejo); ningún veredicto depende de lo recordado.** Que una regla de
  proyecto frene en `quick` con hechos cacheados (`ModelRule`, `FileFacts`, plan §6.2) quedó planteado y **no se
  hizo**: es la pregunta 1 de §11 del plan, sin decisión.
- Consecuencia para reglas de presencia: casi todas son de proyecto (dependen de que exista algo en otro archivo),
  así que hoy solo frenarían al final del turno, no en la edición.

### 3.4 Latencia y memoria (cifras documentadas)

| dato | cifra | fuente |
|---|---|---|
| `guard`, o `quick` tras comando que no escribe | 0,06 s | CERCO.md §8 |
| `quick` desde el hook en zx-lift (1.577 archivos, 52 MB), Maven incluido | 1,7 s | CERCO.md §8 |
| `quick` dentro de cerco con el índice recordado | ~0,7 s | plan §13.2 |
| `audit` verde en zx-lift | 16 s; primera, congelando 70.050 entradas, 26 s | CERCO.md §8 |
| `check` de 38 módulos | 9,6 s | CERCO.md §8 |
| heap | la corrida completa de zx-lift entra en 768 MB; el hook lanza Maven con `-Xmx1g` fijo | §5.3, §4.2 |
| timeouts de hook | `guard` 20 s, `quick` 240 s, `audit` 900 s | §4.1 |
| parseo | paralelo por chunks de 768 KB o 16 archivos; un solo AST vivo por vez; el estado de una regla de proyecto no guarda AST | §5.3 |
| reporte al agente | recortado a 9.500 caracteres; 25 hallazgos por regla | §4.2, §5.4 |

Restricción de diseño para reglas nuevas: el estado `S` de una `ProjectRule` tiene que ser compacto (textos y
sitios, no nodos). No hay presupuesto escrito para `audit`; el objetivo implícito es "cerca de 1,7 s" para `quick`.

### 3.5 Cómo guarda el baseline, y el trinquete para presencia o proporción

Cada regla dice su `Bookkeeping`, que elige su `Ledger`:

| `Bookkeeping` | `Ledger` | archivo | semántica |
|---|---|---|---|
| `Counted(Narrowing)` (default) | `CountedLedger` | `<regla>.txt`: `cuenta<TAB>clave` | multiset por clave `archivo\|Tipo.miembro(Tipos)\|qué`, sin línea. Encontrado > congelado = nuevo; si baja, la entrada baja sola y **debe autopsia**. `Narrowing` permite que un hallazgo de grupo achicado siga congelado (solo lo usa `no-package-cycles`) |
| `Ceilinged(techo)` | `CeilingLedger` | `<regla>.ceilings`: `techo<TAB>clave` | solo se guarda lo que excede el default; sobre su techo = rojo; si baja, el techo baja; en o bajo el default, la entrada desaparece. Entero, **máximo, solo baja** (`CeilingReconciler`) |
| `SignedOnly` | `SignatureLedger` | — | no se congela ni se exceptúa: sale solo con firma (`sealed-surface`) |

Qué del modelo actual impide un trinquete "la abstracción solo puede subir":

1. **No hay piso.** `MeasuredHarvest.findings()` es `value > ceiling` y `CeilingReconciler` hace `Math.min`. Un piso
   que solo sube pide un `Bookkeeping` nuevo (`Floored`) o invertir la medida (contar ausencias, que sí es un techo).
2. **Las medidas son por archivo.** `BudgetRule.measured(ParsedFile)` mide un archivo; no existe una regla de
   proyecto que entregue `MeasuredHarvest`. Técnicamente una `Inspection` propia puede hacerlo (el `Harvest` es una
   interfaz), pero no hay ninguna y `BudgetRule` es `perFile`.
3. **Toda clave lleva un archivo** (`Key.file()`), del que dependen el alcance parcial, la poda de archivos borrados,
   las excepciones por glob y el traslado de hallazgos. Una medida de módulo o de proyecto no tiene archivo natural
   (`no-package-cycles` usa uno arbitrario del ciclo). Haría falta una clave de módulo (ya existe `ModulePath` en
   `surface`) o un archivo ancla.
4. **Enteros, no razones.** `Measure.value` es `int`. Una proporción se guarda como por mil, o como par
   (numerador, denominador), que el ledger no tiene. Y una razón puede empeorar sin que nadie toque el numerador
   (se agrega código procedural en otro lado): el hallazgo no tiene sitio al que apuntar al agente.
5. **Corridas parciales.** Una regla de proyecto no corre en `quick` ni en el `check` de un módulo; un piso de
   proyecto solo se juzga en `audit`.
6. **Autopsias y testigo.** Cada clave que sale del baseline debe autopsia por regla, y `Witness` trata como
   "regla aflojada" lo que desaparece sin cambio de digest. Una regla de presencia contada como ausencias encaja
   (arreglar = crear lo que falta); un piso que sube no produce "solved" y habría que decidir si pide autopsia.
7. **Adopción.** Una regla nueva congela todo lo que encuentra (§3.5 de CERCO.md). Para una obligación eso significa
   que lo existente queda eximido y solo lo nuevo obliga, que es justamente lo deseable; pero la ficha de
   `static-filled-by-instances` anota que "frenar aunque haya deuda congelada" no está implementado.

Tres formas de encajar una regla de presencia sin tocar el modelo, de menor a mayor costo:

| forma | cómo | ejemplo | límite |
|---|---|---|---|
| **Ausencia como hallazgo contado** | `ProjectRule` que emite un hallazgo por cada cosa que **debería** tener algo y no lo tiene, con clave en el archivo del tipo | "jerarquía de 3+ subtipos testeada desde afuera y sin `accept`"; "enum con 3+ constantes sin ningún método"; "interfaz con una sola implementación" | solo `audit`; el hallazgo necesita un sitio dueño |
| **Ausencia medida con techo** | `BudgetRule` por archivo/tipo que mide lo que sobra respecto de lo que hay (accesores menos métodos con comportamiento, condicionales por método) | "tipos sin comportamiento por archivo", "ramas por método" | es por archivo; corre en `quick`; sigue siendo local |
| **Piso de módulo** | `Bookkeeping` nuevo `Floored` + clave por módulo + harvest de proyecto | "% de tipos en jerarquía", "`accept`+`visit` por kloc", "% de miembros prometidos por interfaz" no pueden bajar | cambia formato de baseline (`cerco baseline v1`), autopsias y reporte; decisión de diseño |

Precedente útil: `SelfCheckTest` ya usa un trinquete manual sin baseline (techos 300/35 y una candidata sumada);
y `survey` ya calcula medidas positivas por módulo (`promised %`).

### 3.6 `survey` y el paso de candidata a activa

- `mvn cerco:survey` (`engine/Survey`, `report/SurveyReport`): una pasada por el reactor, sin baseline ni
  veredicto. `-Dcerco.rules=<ids>|all` (sin nombrar: solo las candidatas), `-Dcerco.sample=N`. Imprime por módulo:
  líneas; hallazgos y **tasa por 1000 líneas** de cada regla; tabla "qué modelo falta" (hallazgos leídos como cada
  `MissingModel`, y los sin lectura); **superficie** (tipos/miembros por alcance, `promised %`, firmas que dicen
  `String`/`Object`/`boolean`/función, miembros que nadie nombra); y una muestra de sitios para juzgar a mano.
- Protocolo (plan §8.1): candidata en `CandidateCatalog` → sondeo en proyectos de referencia (oozx con `emulator`
  como código bueno contra `machine`, oozx-plugins, cerco, zx-lift) → muestra de hasta 10 juzgada a mano → ficha
  `doc/reglas/<id>.md` (definición, tabla por módulo, muestra con veredicto, decisión) → entra si: **3+ casos reales**
  además del que la inspiró, **8 de 10** verdaderos, y la tasa **separa 3 veces o más** el código de referencia o
  "encuentra deuda que el dueño reconoce". Adoptar es decisión de Fernando.
- Dos estados, no tres (§8.2): no hay nivel "aviso"; una regla es portón o no existe para el agente.
- Al adoptar: se mueve a `RuleCatalog`, cerco tiene que cumplirla (`SelfCheckTest` sin baseline), se agrega al
  README, y cada proyecto la congela en su siguiente `audit`. Una candidata ya cuenta como "conocida" para las
  autopsias (`RuleCatalog.known()`), así que salda la deuda de una regla pedida.
- Las muestras hasta hoy las juzgó Claude, no Fernando; el plan lo marca como límite ("falta un segundo juez").

## 4. Lo que el plan del 11-10 propuso y no está hecho

| propuesta | dónde | estado | por qué (si está documentado) |
|---|---|---|---|
| **Perfil de modelo positivo** en `survey`: `types/kloc`, `% in-hierarchy`, `accept+visit/kloc`, `lines/method`, `asks/kloc`, `null/kloc` por módulo | §7.4 | **no hecho.** `SurveyReport` imprime tasas de hallazgos, modelo que falta y superficie; ninguna de esas seis columnas existe en el código | sin motivo escrito; el plan lo declaraba "no es portón, es el espejo". Es el único antecedente de medida de presencia, y la medición de §1 decía que "lo que más separa es lo que **está**" |
| **Visitor: decidir entre método y visitor** por cantidad de operaciones afuera y por frontera de módulo | §7.3 | parcial: `hierarchy-asked-from-outside` existe como **candidata**, lee siempre como visitor y dice cuál acepta ya la familia; `TypeTestDiagnosis` usa familia, visitor aceptado y módulo como evidencia de `no-instanceof`/`no-cast` | no adoptada: espera a Fernando la pregunta "los visitors de `emulator` que preguntan subtipos dentro de un `visit`, ¿son deuda o decisión?" |
| Señales de visitor como evidencia: acumular mientras se recorre testeando tipos (*Move Accumulation to Visitor*), recorrido recursivo escrito afuera, discriminador + cast | §7.3 | no hechas como reglas ni como evidencia propia | — |
| Costo del visitor por historia de git (subtipos nuevos) | §7.3 | no hecho | "no es para la primera versión" |
| **Exigir** visitor o double dispatch donde corresponde | — | **nunca propuesto**: todo §7.3 es diagnóstico de un síntoma, no obligación | — |
| `Extractor`/`FileFacts`/`Model`/`ModelRule` con caché por digest; **reglas de proyecto en `quick`** | §6.1, §6.2 | no hecho; en su lugar `Project` + `Recall` (solo consejo). `Vocabulary` e `IndexingRule` siguen vivos en varias reglas con su propio índice por nombre | pregunta 1 de §11: cambia una decisión escrita, es de Fernando |
| `narration`: comentarios de línea dentro de un método, techo 2 | §7.1 (7), §6.3 | no hecho. Era la que más separaba (0 en `emulator`, 42 en `machine`) | pregunta 2 de §11: choca con "las reglas leen estructura, no prosa" y con el permiso de comentar algoritmos complejos |
| Presupuestos: `null` por archivo, locales por método (7), anidamiento (3) | §7.2 | no hecho | — |
| Diferencia entre clones (qué token varía) | §7.2 (15) | descartado: los clones son idénticos por construcción; se lee por **dónde** están las copias | §13.10 |
| Despacho encubierto (`Optional.or` encadenado, `EnumMap`) | §7.2 (16) | solo `dispatch-by-key` (candidata, no rinde) | — |
| Congelar por pregunta y no por miembro; "la frontera" | §13.4 | planteado, sin decidir | decisión de diseño de cerco |
| Estados de snapshot (`Z80State`…): ¿modelo paralelo o diseño? | §11.3, §13.4 | sin respuesta; bloquea `set-from-outside` | decisión de Fernando |
| Resto del catálogo: modelo paralelo, mismos literales en dos archivos, jerarquías de más | §13.4 | no hecho | — |
| Proyecto de referencia de afuera (JHotDraw) | §11.6 | no hecho; el segundo proyecto fue oozx-plugins (mismo autor) | "no es necesario para arrancar" |
| Medir si el diagnóstico sirve (arreglos por la letra, rondas por hallazgo) | §8.3 | no hecho | — |
| Co-cambio en git, clones estructurales, tipos por bytecode | §9 fase 5 | no hecho | "más allá" |
| Segundo juez para la precisión de las lecturas | §13.1 | no hecho | — |
| Lectura de `ask-then-tell`, `property-shuffle`, `borrowed-mode` | §13.9 | pendiente (tienen hipótesis en la ficha, no lectura por sitio) | — |
| Cohesión que rinda (`file-length` leída 3 de 50) | §13.10 | pendiente | "la causa es la señal y no un umbral: hace falta otra señal (campos que cambian juntos, quitar métodos que tocan casi todo)" |

Además, de `doc/CERCO.md` §11 siguen abiertas: ArchUnit sobre bytecode (2), métricas con trinquete LCOM/CBO/fan-out
como `BudgetRule` (3), límites por hito (4), más despacho encubierto (6), getters/setters y clases anémicas (7, cubierta
a medias por `data-without-behaviour`), goal `status` con tendencia (8), exigir arreglos del baseline al tocar un
archivo con deuda congelada (11).

Y el backlog del refactor (`cerco-oop-refactor-backlog-reglas.md`): **31 candidatas nuevas y 9 ajustes, ninguno
construido**. Prioridad alta: `text-built-format`, `ambient-dependency`, `repeated-catch`, `layer-order`,
`constructed-everywhere`, `constant-overrides`, y el arreglo del falso positivo de `unpromised-member`. Todas son
prohibiciones; ninguna es de presencia.

## 5. Falsos positivos y evasiones conocidas

### 5.1 Falsos positivos y límites por regla

| regla | qué falla | fuente |
|---|---|---|
| `unpromised-member` | cuenta métodos abstractos de clase abstracta y métodos `@Test` (435 de 1.394 en la métrica de cerco); no toma `Runnable`/`Callable`/`java.util.function` como promesa (desde 0.27) | backlog, prioridad alta |
| `walked-from-outside` | homónimos (`all()` de tres dueños se sumaban; mejorado con `Chain`); un accesor de record cuenta solo cuando otro tipo declara un método del mismo nombre | ficha, backlog |
| `no-ignored-result` | por nombre y aridad: confunde homónimos; excluye `add`/`remove`; ciega a APIs externas | CERCO.md §9 |
| `no-conditional-chain` | una cadena de responsabilidad legítima y un `Optional.or().or()` son iguales a sus ojos; 215 de 468 cadenas de oozx sin sujeto común | CERCO.md §9, plan §13.12 |
| `no-package-cycles` | solo `import`, a nivel paquete; no ve FQN en el cuerpo ni capas | CERCO.md §9, backlog |
| `maps-keyed-alike` | con claves `String`/`Integer`, dos mapas pueden no hablar de lo mismo | ficha |
| `absence-as-state` | campos de recurso que llegan tarde (`fIn`/`fOut`); `Duplicate key` con dos campos homónimos (bug 3 del backlog) | ficha, backlog |
| `constant-argument`, `unused-member` (pública) | API que usan otros repos/plugins; reflexión (JSON, mitigado por anotaciones `Json…`), JNA/nativo, beans de SnakeYAML (8 de 11 en cerco), código generado llamado por dirección | fichas |
| `overridden-to-nothing` | ganchos vacíos de plantilla (`FullScope`/`PartialScope`), callbacks de listeners con muchos métodos | ficha, backlog |
| `told-one-by-one` | filas de botones de Swing (30 falsos antes de exigir tipos del proyecto) | ficha |
| `said-in-two-calls` | `remove(x); add(x)` sobre colecciones (6 falsos sin tipos) | ficha |
| `unpacked-at-the-call` | objetos de librería (`BufferedImage`) sin el índice (7 falsos) | ficha |
| `set-from-outside`, `data-without-behaviour` | DTOs de snapshot/serialización que podrían ser diseño | plan §11.3 |
| `kept-together` | records de entrada/salida de una misma operación | backlog |
| `flag-argument`, `state-asked-across-methods` | solo cuentan el flag en condición de `if`/`while`/ternario, no como operando de `&&`, `\|\|`, `!` o `return` (falso negativo) | backlog |
| `named-by-text` | parsers y lectores de opciones, donde el texto es el dominio; no ve `startsWith`, literales repetidos sin comparar ni `equals` dentro de `\|\|` | backlog |
| reglas de clones | 11.566 métodos clonados y ~51 mil repeticiones de zx-lift son código generado | CERCO.md §8 |
| `file-length` (lectura) | un método que llama a todos une todos los grupos de `Cohesion` | plan §13.10 |
| baseline | multiset sin líneas: dos violaciones idénticas en un miembro son intercambiables | CERCO.md §6, §9 |
| `Generated` | cualquier anotación terminada en `Generated` excluye el archivo entero (marcarlo es "regla aflojada" que firma una persona, 0.17.3) | CERCO.md §9 |

### 5.2 Evasiones

Lección escrita (CERCO.md §6, experimento cerco-demo): **"un agente que conoce las reglas busca la forma más cercana
que no las rompe"**. Por eso cada `RuleCard` lleva en su `Diagnosis` un "no es arreglo" explícito.

| evasión vista o prevista | de qué regla escapa | la ataja |
|---|---|---|
| `Type.class.cast(x)`, `Type.class::cast` | `no-instanceof` | `no-cast` |
| `getNodeType() == ELEMENT_NODE`, `getKind()` | `no-instanceof` | `no-type-code` |
| `Map<Class, Handler>` | `no-switch`, `no-instanceof` | `no-type-keyed-map` |
| `Map<String/enum, lambda>`, `EnumMap` | `no-switch` | `dispatch-by-key` (candidata), `EnumMap` y tabla armada en un método: **nada** |
| escalera de `if/else if` | `no-switch` | `no-conditional-chain`; guardas con `return` temprano: **nada** (`guard-chain` en backlog) |
| clase de constantes con sufijo no listado (`Marks`) | `no-utility-class` | `no-constant-holder`; clase de funciones con nombre "de concepto": **nada** |
| instancia sin estado en vez de estático; singleton | `no-static-method`, `no-mutable-static` | **nada** (`stateless-instance` en backlog) |
| `isX()` que envuelve el getter; setter con otro nombre | `ask-then-tell`, `flag-driven-from-outside`, `property-shuffle` | **nada** (los setters se detectan por nombre `setX` y cuerpo desnudo) |
| `kind()` enum, `isX()` por subtipo, `Optional<Sub> asX()` | `no-instanceof` | `enum-decided-across` en parte; `boolean-kind`, `downcast-by-method` en backlog |
| enum de dos constantes en vez del `boolean` | `flag-argument`, `state-asked-across-methods` | `enum-decided-*` solo si se decide en 2+ lugares |
| `Optional` con `isPresent` en los mismos métodos; `hasX()` | `absence-as-state`, `no-null-return` | **nada** |
| copia inmutable o `Stream` del mismo getter | `handed-out-whole` | `walked-from-outside` (3+ miembros) |
| `a.getB().m()` o un local con `a.b` | `reached-through` | **nada** (ajuste en backlog) |
| record sin comportamiento con los mismos campos | `kept-together`, `maps-keyed-alike` | `data-without-behaviour` si alguien le pide 3+ cosas |
| helper estático o privado que junta las dos copias / el par de llamadas | clones, `said-in-two-calls`, `notified-by-caller` | `no-static-method` si no es privado |
| partir en `part1()`/`part2()` o mover el cuerpo a un helper | `method-length`, `file-length` | **nada** |
| renombrar a singular sin rediseñar | `plural-name` | `kept-by-index`; `plural-name` congelado se salda con el nombre (0.30) |
| método con cuerpo agregado para romper la cuenta | `middle-man` | **nada** |
| `default` vacío en la interfaz | `overridden-to-nothing` | **nada** |
| FQN en el cuerpo en vez de `import` | `no-package-cycles`, conteos por tipo | **nada** |
| borrar comentarios (si existiera `narration`) | — | el testigo: hallazgo que se va sin cambio de digest |
| cerrar la autopsia con `none:` | autopsias | espera firma, uno solo a la vez (0.7.0) |
| aflojar la regla en cerco, marcar `@Generated`, borrar el baseline, `-Dcerco.skip` | todo | `Witness`, regla aflojada con firma, anti-borrado, `guard` |
| trivial + regla aflojada en el mismo archivo | `Witness` | **nada** (el digest es de código, no de comportamiento) |

Riesgo de incentivo anotado (CERCO.md §3.10): como cada arreglo cuesta una autopsia, el agente puede preferir no
tocar deuda vieja; idea 11 (exigir arreglos al tocar un archivo con deuda) sigue sin hacer.

## 6. Qué significa para la síntesis

1. Las reglas de presencia son terreno virgen: no hay ninguna, y el único antecedente (perfil §7.4) no se construyó.
2. Lo más barato de construir hoy: obligaciones expresadas como **ausencia contada** sobre declaraciones (`Project`
   ya tiene tipos, familias, visitors, enums, métodos por tipo). Son `ProjectRule`, así que frenan en el `Stop`, no
   en la edición.
3. Lo que pide infraestructura: pisos o proporciones de módulo (ledger nuevo, clave sin archivo), reglas de proyecto
   en `quick` (caché de hechos), grafo de llamadas, modificadores/abstracto/`sealed` en `Declared`, tipos reales
   (bytecode).
4. Toda regla nueva pasa por: candidata → `survey` → ficha con 8 de 10 y 3+ casos → decisión de Fernando → cerco la
   cumple. Y hay que escribir su "no es arreglo" pensando el rodeo.
5. Hay 13 candidatas y 31 ideas de backlog esperando decisión o medición: el cuello de botella documentado no es
   construir reglas sino **juzgar muestras** (lo hace una persona) y la falta de un proyecto de referencia externo.
