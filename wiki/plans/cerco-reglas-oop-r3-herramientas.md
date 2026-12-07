# r3 — Qué se puede traer de herramientas existentes

Segunda vuelta (2026-12-06) sobre `doc/research_notes/Smells que delatan modelos ausentes/herramientas.md`.
No repite lo ya cubierto ahí (Designite, PMD design, CPD, SonarJava, inspecciones de IntelliJ, CodeQL, lista de
CodeScene, ArchUnit básico, Checkstyle) ni JDeodorant (JSS 2010, en `deteccion_polimorfismo_visitor.md`).

**Nivel de evidencia** (columna Ev.):

- **D**: documentación o código fuente de la herramienta, abierto en esta sesión.
- **E**: estudio empírico.
- **O**: opinión o dato de proveedor.
- **NV**: no verificado en esta sesión (recordado o solo visto en un resultado de búsqueda).

**Cobertura de cerco**: la deduje de los ids en `src/main/java/com/fpetrola/cerco/rules/` y de las fichas en
`doc/reglas/`; no leí la lógica de cada regla. r1 tiene el detalle y manda si hay diferencia.

**Valor**: alta, media o baja para adoptar en cerco (AST de JavaParser más índice entre archivos, sin bytecode).

## 1. Polimorfismo frente a condicionales

| Herramienta, id | Qué detecta | Técnica | Precisión | cerco | Valor | Ev. |
|---|---|---|---|---|---|---|
| Reek `ManualDispatch` | Llamada protegida por `respond_to?` sobre el mismo objeto | Patrón de AST | Sin dato | Equivale a `no-instanceof` + `no-cast` | Baja: ya cubierto | D [1] |
| Reek `RepeatedConditional` | La misma condición probada 3+ veces en una clase (`max_ifs` 2) | AST, igualdad de expresión por clase | Sin dato | `condition-repeated`, `state-asked-across-methods` | Baja: ya cubierto; sirve el umbral (3) | D [2][3] |
| Reek `ControlParameter` / `BooleanParameter` | Parámetro que es el valor probado en un condicional; parámetro con default booleano | AST | Sin dato | `flag-argument`, `flag-driven-from-outside` | Baja: ya cubierto | D [4][3] |
| Reek `NilCheck` | `nil?`, `== nil`, `&.` | AST | Sin dato | `absence-as-state`, `no-null-return` | Baja | D [5] |
| Pharo `ReBadMessageRule` | Envíos "de bajo nivel": `isKindOf:`, `respondsTo:`, `isMemberOf:`, `perform:`, `instVarAt:`, `caseOf:` | Lista de selectores sobre AST; no corre en tests | Sin dato | Parcial: instanceof y cast sí; **reflexión no** | **Media**: una lista equivalente en Java (`getClass()`, `getSimpleName()`, `Class.forName`, `isInstance`, `Method.invoke`, `isAssignableFrom`) cierra el escape por reflexión | D [6] |
| fb-contrib `ITC_INHERITANCE_TYPE_CHECKING` | Cadena if/else de `instanceof` sobre tipos emparentados | Bytecode | Sin dato | `no-instanceof`, `if-chain` | Baja | D [7] |
| fb-contrib `CCNE_COMPARE_CLASS_EQUALS_NAME` | Clases comparadas por nombre | Bytecode | Sin dato | No visto | **Media**: es el despacho por texto del nombre de clase; va con la fila de reflexión | D [7] |
| fb-contrib `PME_POOR_MANS_ENUM` | Campo simple al que solo se le asigna un conjunto fijo de constantes | Bytecode, data flow simple | Sin dato | Parcial: `no-type-code`, `named-by-text` | **Media**: el type code antes de que aparezca el `if` | D [7] |
| fb-contrib `CBC_CONTAINS_BASED_CONDITIONAL` | `if` que une con OR comparaciones de una variable contra constantes | Bytecode | Sin dato | Parcial: `named-by-text` (el backlog ya pide contar `\|\|`) | Baja: confirma el ajuste pendiente | D [7] |
| PMD `ExhaustiveSwitchHasDefault`; Error Prone `UnnecessaryDefaultInEnumSwitch` | `default` en un switch ya exhaustivo sobre enum o sealed: apaga el chequeo del compilador | AST con resolución de tipos | Sin dato | No (cerco prohíbe el switch entero con `no-switch`) | Baja; **media** si alguna vez se exceptúa un switch sobre sealed | D [8][9] |
| Error Prone `MissingCasesInEnumSwitch` | Switch sobre enum sin todos los casos ni default | javac | Sin dato | `no-switch`, `enum-decided-*` | Baja | D [9] |
| Aibolit P8, P5, P13, P16, P28, P31 | `instanceof`, cast, comparación con null, `return null`, asignar null, pasar null | Patrones de AST, uno por nodo | Sin dato | Casi todo; **pasar `null` como argumento (P31) no visto** | **Media** para P31: `fabricated-argument` del backlog lo roza | D [10] |
| DECOR, propiedades `NoInheritance` / `NoPolymorphism` (dentro de Functional Decomposition y Spaghetti Code) | Clase con nombre de procedimiento, un solo método, sin herencia ni polimorfismo | Rule card: métricas + léxico + estructura | Recall 100 % y precisión media cercana a 60 % en Xerces | No como regla | **Media**: es el precedente de un chequeo de presencia ("esta clase no usa polimorfismo"); ver §8 | NV [11] |

## 2. Dónde viven los datos y el comportamiento; encapsulamiento, cohesión, acoplamiento

| Herramienta, id | Qué detecta | Técnica | Precisión | cerco | Valor | Ev. |
|---|---|---|---|---|---|---|
| Reek `FeatureEnvy` | Método que se refiere a otro objeto más veces que a `self` (con al menos una referencia a `self`) | Conteo de receptores en el AST del método | Sin dato; falsos positivos documentados con lambdas | Parcial: `walked-from-outside`, `ask-then-tell`, `reached-through`, `property-shuffle` | **Alta**: regla de conteo barata y distinta de las de recorrido; CodeQL exige además >4 miembros y >2× los propios (nota anterior) | D [12] |
| Reek `UtilityFunction`; qulice `NonStaticMethodCheck`; Error Prone `MethodCanBeStatic`; Pylint `no-self-use` | Método de instancia que no toca `this` (salvo `@Override`, abstract, native) | AST: sin referencia a `this` ni a miembros propios | Sin dato | **No** (`no-static-method` mira el modificador; `stateless-instance` está en el backlog) | **Alta**: es la salida obvia del agente ante `no-static-method`: saca `static` y deja la función igual | D [3][13][9] |
| fb-contrib `CE_CLASS_ENVY` | Método que usa los métodos de otra clase mucho más que los propios | Bytecode, conteo | Sin dato | Como Feature Envy | Igual que arriba | D [7] |
| Reek `Attribute` | Atributo escribible desde afuera | AST | Sin dato | `set-from-outside`, `no-public-mutable-field` | Baja | D [5] |
| Reek `InstanceVariableAssumption` | La clase usa una variable de instancia que el constructor no asigna | AST por clase | Sin dato | No visto | **Media**: en Java es el campo no final asignado fuera del constructor (objeto a medio armar); se pliega a "campos final" (§4) | D [5] |
| Reek `DuplicateMethodCall` | La misma llamada (receptor y argumentos) 2+ veces en un método | AST | Sin dato | Parcial: `said-in-two-calls` | Baja: ruidosa en Java | D [3] |
| qulice `ConstructorsCodeFreeCheck` | El constructor solo asigna campos o delega con `this(...)`; ninguna llamada a método | AST | Sin dato | No | **Media**: obliga a que el trabajo viva en métodos del objeto; choca con validar en el constructor | D [13] |
| Aibolit P9, P19 | Más de un constructor primario; constructor que llama `this()` y además hace otra cosa | AST | Sin dato | No | Media: junto con la anterior | D [10] |
| qulice `ProhibitStaticNestedClassesCheck` | Clase estática anidada (debe ir en su archivo) | AST | Sin dato | No | Baja: estilo | D [13] |
| qulice `UnusedPackagePrivateClasses`; Pharo `ReClassNotReferencedRule`, `ReImplementedNotSentRule` | Clase o método que nadie usa | Índice entre archivos | Sin dato | `unused-member` (la mitad pública es ruidosa) | Media: la variante por paquete es precisa y barata | D [13][6] |
| qulice `SingleUseConstantCheck`, `ConstantUsageCheck` | Constante privada usada una sola vez | Conteo de identificadores en el archivo | Sin dato | Parcial: `no-constant-holder` | Baja | D [13] |
| fb-contrib `OCP_OVERLY_CONCRETE_PARAMETER`; PMD `LooseCoupling` | Parámetro de tipo concreto cuando solo se usan métodos de la interfaz | Bytecode / resolución de tipos | Sin dato | No | Baja-media: empuja a depender de abstracciones, pero necesita resolver tipos | D [7][8] |
| fb-contrib `MRC_METHOD_RETURNS_CONSTANT` | Método privado o estático que siempre devuelve una constante | Bytecode | Sin dato | Parcial: `constant-overrides` y `boolean-kind` (backlog) | Baja | D [7] |
| PMD `ArrayIsStoredDirectly`, `MethodReturnsInternalArray` | Guarda o devuelve el arreglo interno sin copiar | AST | Sin dato | `handed-out-whole` (colecciones) | Baja: verificar que cubra arreglos | D [8] |
| CodeScene Low Cohesion | LCOM4: grupos de métodos sin campos en común | Métrica; umbral no publicado | Sin dato público | `Cohesion.java` existe; `low-cohesion` está en el backlog | **Media**: adoptarla con piso de tamaño | D [14] |
| CodeScene Bumpy Road | Función con varios trozos anidados seguidos | Métrica de anidamiento por trozo | Sin dato público | Parcial: `method-length` | Baja-media: el techo de método ya empuja a extraer | D [14] |
| CodeScene Large / Duplicated Assertion Blocks | Bloques de asserts largos o copiados en tests | Métrica + clones | Sin dato público | No (tests) | Baja | D [14] |
| Pylint R0903 `too-few-public-methods`, R0902, R0913, R0916 | Clase con menos de 2 métodos públicos; más de 7 atributos; más de 5 argumentos; más de 5 operandos booleanos | Métrica con umbral | Sin dato | `data-without-behaviour` cubre la intención de R0903 | Baja: umbrales de referencia | D ids [15]; defaults NV |
| detekt `DataClassContainsFunctions`, `UseDataClass` | Empujan a separar datos de funciones (lo contrario de OOP) | AST | Sin dato | — | **No adoptar**: van contra el objetivo de cerco | D [16] |
| detekt `LongParameterList` (6 / 7), `ComplexInterface` (10), `TooManyFunctions` (11) | Umbrales de tamaño | Métrica | Sin dato | Parcial (`long-parameter-list` en backlog) | Baja | D [17] |
| Pharo `ReExcessiveVariablesRule` (10+), `ReExcessiveMethodsRule` | Demasiadas variables de instancia o métodos | Métrica | Sin dato | Techos de archivo y método | Baja | D [6] |
| inCode / iPlasma: Intensive y Dispersed Coupling, Shotgun Surgery, Tradition Breaker, Refused Parent Bequest | Detection strategies: métricas con umbrales unidas por AND/OR | Métricas sobre modelo resuelto | SMAD midió precisión cercana a 40-45 % para detectores de este estilo (nota anterior) | No | Baja: precisión pobre y necesitan resolución completa | NV [18] |

## 3. Primitive obsession, data clumps y tipado

| Herramienta, id | Qué detecta | Técnica | Precisión | cerco | Valor | Ev. |
|---|---|---|---|---|---|---|
| Reek `DataClump` | Los mismos 2+ nombres de parámetro en más de 2 métodos (`min_clump_size` 2, `max_copies` 2) | AST, por nombre | Sin dato | `kept-together` | **Media**: umbral más bajo que el de cerco; el backlog ya propone bajarlo | D [3] |
| Aibolit P27 "var siblings" | Variables que comparten prefijo compuesto (`fileSize`, `fileDate`) | AST léxico | Sin dato | No visto para locales | **Alta**: barato, y es el objeto que falta visto dentro del método | D [10] |
| Error Prone `StronglyTypeTime`, `StronglyTypeByteString` | Un primitivo que **solo** se usa para construir un tipo (Duration, ByteString): tiparlo en el campo | Data flow local de usos del campo | Sin dato | No | **Alta** como idea generalizable: campo o parámetro primitivo cuyo único uso es `new X(p)` o `X.of(p)` de un tipo del proyecto | D [9] |
| Error Prone `ArgumentSelectionDefectChecker`, `InconsistentOverloads`, `BooleanParameter` | Argumentos en orden sospechoso; orden distinto entre sobrecargas; literales booleanos ambiguos | Nombres de argumento contra parámetro | Sin dato aquí | Parcial: `literal-flags-at-call` y `boolean-crowd` en el backlog | Media: son los síntomas de firmas con primitivos repetidos | D [9] |
| CodeScene Primitive Obsession | "Heavy use of built-in primitives" en argumentos | Métrica; umbral no publicado | Sin dato público | No como métrica | **Alta**: versión cerco = proporción de parámetros String/int/boolean en firmas públicas, congelada con ratchet | D [14] |
| CodeScene String Heavy Function Arguments, Missing Arguments Abstractions | No figuran en la página pública actual | — | — | — | — | NV |
| detekt `NamedArguments` (3), `StringLiteralDuplication` (2) | Llamadas con más de 3 argumentos sin nombre; literales repetidos | AST | Sin dato | `named-by-text`; `repeated-literal` en backlog | Baja | D [17] |
| Pharo `ReReturnsBooleanAndOtherRule` | Método que devuelve booleano y además otro tipo | AST | Sin dato | No | Baja (en Java lo impide el tipo) | D [6] |
| Aibolit P22, P36 | Arreglo como argumento; devolver `""` | AST | Sin dato | Parcial: `sentinel-value` en backlog | Media para P36: el centinela vacío | D [10] |
| Baumgartner et al., detector de data clumps | Plugin de IntelliJ que detecta y refactoriza data clumps; formato de reporte unificado | AST del IDE | Sin precisión en lo abierto | `kept-together` | Baja: sin regla nueva | NV [19] |

## 4. Inmutabilidad y Elegant Objects

| Herramienta, id | Qué detecta | Técnica | Precisión | cerco | Valor | Ev. |
|---|---|---|---|---|---|---|
| qulice `ProhibitNonFinalClassesCheck` | Toda clase debe ser `final` (salvo las anidadas en interfaces) | AST | Exacta (sintáctica) | No | **Alta**: obligación universal barata; con "o abstracta" mata la herencia de implementación y deja interfaces más composición | D [13] |
| Aibolit P12, P24, P34, P30 | Atributo no final; clase o método no final; `extends`; método `protected` | AST | Exacta | No | **Alta** para P12 (campos final por defecto); media para el resto | D [10] |
| Error Prone `FieldCanBeFinal`, `NonFinalStaticField`, `Immutable`, `ImmutableEnumChecker` | Campo que podría ser final; estático no final; `@Immutable` que no lo es; enum mutable | javac con tipos | Sin dato | Parcial: `no-mutable-static` | Media: `ImmutableEnumChecker` es barato de replicar | D [9] |
| jQAssistant jMolecules `MutableValueObject`, `NonFinalFieldInValueObject`, `MutableEntityId` | Un value object solo cambia en su constructor; sus campos son final | Grafo de bytecode + consultas | Sin dato | No | **Alta** como chequeo por rol declarado (§8) | D [20] |
| MutabilityDetector `assertImmutable(X.class)` | Inmutabilidad real: campos final, sin escape de `this`, sin tipos mutables en campos | Bytecode; se usa desde tests | Sin dato; pre-1.0, sin releases a la vista | No | Baja como dependencia; media como lista de razones a copiar | D [21] |
| Checker Framework | No trae checker de inmutabilidad propio; PICO, Glacier, IGJ, Javari y ReIm son de terceros. Sí trae Purity (`@Pure`, `@SideEffectFree`) | Sistema de tipos enchufable | Sound por diseño salvo supresiones | No | Baja: pide anotar todo; `query-with-effects` del backlog es la versión liviana | D [22] |
| qulice `ProtectedMethodInFinalClassCheck`, `ProhibitPublicStaticMethods`, `AvoidDirectAccessToStaticFields` | `protected` en clase final; métodos públicos estáticos; acceso a campos estáticos | AST / PMD | Sin dato | `no-static-method`, `no-mutable-static` | Baja | D [13] |
| Aibolit P4 `ErClass` | Nombre de clase terminado en Manager, Controller, Parser… | Léxico | Sin dato | `no-utility-class` (por nombre) | Baja: ampliar la lista de sufijos | D [10] |
| Aibolit P2 y Getter | Setter; getter de una sola sentencia | AST + nombre | Sin dato | `set-from-outside`, `data-without-behaviour` | Baja | D [10] |
| jpeek | Métricas de cohesión (LCOM5, NHD, CAMC…) sobre bytecode | Métrica | Sin umbral aceptado | `Cohesion.java` | Baja (nota anterior) | NV |

## 5. Herencia y jerarquía

| Herramienta, id | Qué detecta | Técnica | Precisión | cerco | Valor | Ev. |
|---|---|---|---|---|---|---|
| Pharo `ReMissingSubclassResponsibilityRule` | Un método definido en **todas** las subclases y no declarado en la superclase | Índice de jerarquía | Sin dato | No (`unpromised-member` mira lo contrario) | **Alta**: chequeo de presencia puro, barato con el índice de `extends`/`implements`; es el paso previo a todo despacho polimórfico | D [6] |
| Pharo `ReInstVarInSubclassesRule` | El mismo campo en todas las subclases | Índice de jerarquía | Sin dato | No | **Alta**: gemela de la anterior, para datos | D [6] |
| Pharo `ReSubclassResponsibilityNotDefinedRule` | Método abstracto no implementado en alguna hoja | Índice | — | El compilador de Java ya lo exige | Nula | D [6] |
| Pharo `ReEquivalentSuperclassMethodsRule`, `ReJustSendsSuperRule` | Sobrescritura con el mismo AST que el padre (salvo nombres); método que solo llama a `super` | AST normalizado | Sin dato | Parcial: `overridden-to-nothing`, `no-cloned-methods` | Media: chica y precisa | D [6] |
| Pharo `ReTrueFalseDuplicationRule` | Las dos ramas empiezan o terminan con el mismo código | AST | Sin dato | Parcial: `no-repeated-statements` | Media: duplicación mínima que Sonar S1871 no ve (ramas parecidas, no idénticas) | D [6] |
| Pharo `ReRefersToClassRule` | La clase se nombra a sí misma en vez de `self class` | AST | Falsos positivos admitidos en la ficha | No | Baja | D [6] |
| fb-contrib `ACEM_ABSTRACT_CLASS_EMPTY_METHODS` | Método vacío o que solo lanza en una clase abstracta | Bytecode | Sin dato | `overridden-to-nothing` | Baja | D [7] |
| PMD `AbstractClassWithoutAbstractMethod`; detekt `AbstractClassCanBeConcreteClass`, `AbstractClassCanBeInterface` | Abstracción hueca: abstracta sin nada abstracto | AST | Sin dato | No | **Alta** como contrapeso de los chequeos de presencia (§8) | D [8][16] |
| Aibolit P18 | Sobrescritura que llama al padre con `super` | AST | Sin dato | No | Baja | D [10] |
| NDepend / JArchitect: "Base class should not use derivatives", "Class with no descendant should be sealed" | Padre que conoce a sus hijos; clase sin descendientes no final | CQLinq sobre modelo resuelto | Sin dato | No | Media para la primera (IntelliJ `ClassReferencesSubclass` ya estaba anotada). No pude abrir la lista de JArchitect | NV [23] |

## 6. Duplicación literal, estructural y semántica

| Herramienta | Técnica | Qué alcanza | Precisión / recall | cerco | Valor | Ev. |
|---|---|---|---|---|---|---|
| NiCad | Texto normalizado (pretty-print) + diferencia de líneas con umbral | Tipo 1-3 cercano | BigCloneBench recall: T1 100, T2 100, VST3 100, ST3 95, MT3 1, WT3/T4 0 | `no-cloned-methods`, `no-repeated-statements` | **Alta** como técnica a copiar: es la mejor en tipo 3 fuerte y es simple (normalizar + comparar líneas) | E [24] |
| SourcererCC | Bolsa de tokens, solapamiento ≥ 70 % del bloque mayor, mínimo 6 líneas | Tipo 1-3 | Precisión 91 % (355 de 390); recall T1 100, T2 98, VST3 93, ST3 61, MT3 5, WT3/T4 0 | Igual | **Alta**: un solo número (70 %) y cero estructura; fácil con el índice de cerco | E [24] |
| CCFinderX / Deckard / iClones | Tokens / vectores de subárboles AST + LSH / sufijos | Tipo 1-3 | Recall ST3: 15 / 31 / 24; Deckard T1 solo 60 | — | Baja: peores que las dos anteriores | E [24] |
| Oreo | Métricas + filtro de acciones + red siamesa | "Twilight zone": similitud sintáctica menor a 70 % | Mejor que el resto por debajo del 70 % (no extraje la tabla) | — | Baja: necesita un modelo entrenado, no es determinista ni explicable | E, parcial [25] |
| Embeddings (CodeBERT, GraphCodeBERT…) | Similitud de vectores | Tipo 4 en teoría | F1 cercano a 0,95 en BigCloneBench, pero cae fuerte con funcionalidades no vistas | — | **No adoptar** como compuerta: no generaliza y no es determinista | E [26] |
| CPD, jscpd, Simian | Tokens Karp-Rabin / líneas | Tipo 1-2 | Sin dato | — | Ya cubierto en la nota anterior | NV |
| Sonar, compuerta "Sonar way" y "Sonar way for agentic AI" | Duplicación en **código nuevo** ≤ 3 % | Tipo 1-2 | Sin dato | No hay tope global de duplicación | **Media**: un presupuesto de duplicación sobre lo nuevo complementa las reglas por hallazgo | D [27][28] |
| slop-scan `structure.duplicate-function-signatures`; "duplicated test mock/setup patterns" | Firmas repetidas; preparación de mocks repetida en tests | AST (JS/TS) | Sin dato | Parcial: `parallel-overloads` y `copied-script` en backlog | Media: la firma repetida en varios tipos es señal barata de interfaz ausente | D, sin definición [29] |
| agent-slop-lint | Densidad de clones y clones tipo 2 por huella | tree-sitter | Sin dato | Igual | Baja | D [30] |

Los detectores caen a recall casi nulo desde MT3 (similitud 50-70 %): la duplicación semántica no se alcanza con
clones. Para eso sirven las reglas de concepto que cerco ya tiene (`condition-repeated`, `maps-keyed-alike`).

## 7. Arquitectura y DDD

| Herramienta, id | Qué exige o prohíbe | Técnica | cerco | Valor | Ev. |
|---|---|---|---|---|---|
| jMolecules-ArchUnit `JMoleculesDddRules` | Entidades y agregados anotados **deben declarar** un identificador; un agregado referencia a otro solo por id o `Association`; un value object no referencia identificables; las entidades pertenecen al agregado que las declara | Bytecode (ArchUnit) sobre roles declarados con anotación o interfaz | No | **Alta** por el mecanismo: el rol se declara y la regla exige estructura | D [31] |
| jQAssistant, plugin jMolecules | Lo anterior más inmutabilidad de value objects, un tipo en un solo contexto / módulo / capa, dependencias solo declaradas (grupos Strict) | Grafo del bytecode + consultas | No | Media: mismas ideas; el motor de grafo no es portable | D [20] |
| Spring Modulith `verify()` | Sin ciclos entre módulos; acceso solo por paquete API; dependencias permitidas explícitas; corre jMolecules si está en el classpath | ArchUnit | `no-package-cycles`; `layer-order` en backlog | Media: "interno frente a API" por paquete se parece a `sealed-surface` | D [32] |
| ArchUnit, API fluida | "classes that X should Y": implementar un tipo, terminar en un sufijo, estar anotadas, residir en un paquete; capas, onion, PlantUML, slices sin ciclos | Bytecode | Parcial | **Alta** como forma: una regla genérica "los tipos que cumplen X deben Y" en la configuración sellada | D [33] |
| ArchUnit `ArchitectureMetrics` | Abstractness, Instability y distancia a la secuencia principal por componente (Martin); CCD/NCCD (Lakos) | Bytecode | No | Media: único umbral de abstracción con respaldo teórico; frágil como compuerta dura | NV (nota anterior) |

## 8. Chequeos de presencia u obligación

Lo que estas herramientas **exigen que exista**, ordenado por lo que cuesta burlarlo.

| Obligación | Quién la tiene | Cómo se burla | Contrapeso |
|---|---|---|---|
| Toda clase es `final` (o abstracta) | qulice [13], Aibolit P24 [10] | No se burla: es sintáctica | — |
| Todo campo es `final` | Aibolit P12 [10], jQAssistant [20], Error Prone [9] | Mutar a través de una colección o un arreglo final | `handed-out-whole`; `ImmutableMemberCollection` de Error Prone |
| Todo método de instancia usa `this` | qulice [13], Reek [3] | Una referencia decorativa a `this` | Exigir lectura de un campo, no solo `this` |
| El constructor no llama métodos | qulice [13] | Mover el trabajo a una fábrica estática | `no-static-method` |
| Lo que tienen todos los subtipos está en el supertipo | Pharo [6] | Renombrar en un subtipo | Comparar por firma, no por nombre |
| Entidad con identificador; value object inmutable | jMolecules [31], jQAssistant [20] | No declarar el rol | Exigir rol a todo tipo de ciertos paquetes ("classes that reside in X should be annotated") |
| "classes that X should implement Y" | ArchUnit [33] | Implementación vacía o que delega | Reglas de abstracción hueca: PMD `AbstractClassWithoutAbstractMethod` [8], detekt [16], Designite Unnecessary / Unutilized Abstraction, slop-scan "pass-through wrappers" [29], `middle-man` de cerco |
| Toda clase implementa una interfaz | Elegant Objects (principio; no encontré el chequeo en qulice) | Interfaz 1:1 que nadie más usa | Interfaz con un solo implementador y un solo cliente = hallazgo |
| Umbral de abstracción por paquete | ArchUnit metrics, NDepend | Interfaces vacías | Igual que arriba |
| Switch exhaustivo sin `default` | PMD [8], Error Prone [9] | No se burla: el compilador obliga | — |

Dos lecturas:

- **Las obligaciones sintácticas universales son las únicas a prueba de agente** (final, sin estáticos, `this`
  usado). Las de rol dependen de que el rol esté declarado; por eso jMolecules y ArchUnit las combinan con "todo
  tipo de este paquete debe tener rol".
- **Toda obligación de presencia necesita su regla de abstracción hueca.** Ninguna herramienta revisada las trae
  de a pares; cerco tendría que hacerlo. slop-scan ya nombra el síntoma en código de agentes
  (`structure.over-fragmentation`, "pass-through wrappers").

## 9. Era LLM (2024-2026)

| Herramienta | Qué hace | Chequeos de diseño | Cómo frena | Valor para cerco | Ev. |
|---|---|---|---|---|---|
| Sonar AI Code Assurance; compuerta "Sonar way for agentic AI" | Etiqueta proyectos con código de IA y exige una compuerta calificada | Ninguno nuevo: 6 condiciones sobre código nuevo (sin issues nuevos de fiabilidad, seguridad ni mantenibilidad media o mayor; cobertura ≥ 80 %; duplicación ≤ 3 %) | Compuerta de PR | Media: el tope de duplicación y cobertura sobre lo nuevo | D [28] |
| slop-scan | CLI determinista para JS/TS | catch que registra y sigue; **catch que oculta el error devolviendo un default**; catch vacío; `.catch()` con default; envoltorios de estado genéricos; casts genéricos a record; **pass-through wrappers**; mocks duplicados | Puntaje normalizado contra una cohorte de OSS madura | **Alta**: lista corta sacada de repos de agentes. Mediana de la cohorte de IA 6,9× la de OSS previa a 2025 (9 repos, dato del autor) | D + O [29] |
| aislop | CLI determinista, 12 lenguajes con Java; orquesta PMD, oxlint, knip | Comentarios narrativos o triviales, stubs TODO, nombres genéricos, **"hidden fallbacks"**, errores tragados; arquitectura opt-in (imports prohibidos, capas, "required patterns") | Puntaje 0-100; `ci.failBelow`; hook tras cada edición del agente (Claude entre otros); baseline con `prune` | **Media**: mismo diseño que cerco (hook + baseline) pero sin reglas de modelado; trae fallbacks y comentarios narrativos | D [34] |
| agent-slop-lint | Linter con tree-sitter, incluye Java | Complejidad, métricas CK (WMC), hotspots por churn y crecimiento en 14 días, ciclos, clones tipo 2, god modules, literales mágicos, **stutter** en identificadores, comentarios divisores | Exit code; perfiles; waivers | Baja-media: "hotspot que crece rápido" es propio del ritmo de un agente | D [30] |
| desloppify | Detectores mecánicos + revisión subjetiva por LLM (nombres, abstracciones, límites de módulo); Java con soporte genérico | Los de diseño son subjetivos | Puntaje "strict" frente a "lenient": cada `wontfix` abre la brecha | Media: idea de doble puntaje; la parte LLM no es determinista | D + O [35] |
| CodeScene MCP / guardrails | Code Health antes y después de cada paso del agente | Los de §2 y §3 | Puntaje | Ya anotado en la nota anterior | O |
| Qodana | Corre las inspecciones de IntelliJ en CI con baseline SARIF (nuevo / sin cambio / ausente) | Las de IntelliJ: InstanceofChain, FeatureEnvy, ClassReferencesSubclass… | Baseline | **Media**: corrige la nota anterior ("no embebibles"); sirve como segundo oráculo para medir, no como dependencia | D [36] |
| Codacy Guardrails | MCP + CLI local; el agente escanea lo que genera | Linters existentes | Depende de una instrucción en CLAUDE.md: "the AI doesn't automatically analyse… unless there's a rule" | Baja: sin hook no hay freno | O [37] |
| CodeRabbit | Revisor LLM. Informe propio (dic. 2025): 470 PRs, los de IA con 1,7× más issues, mantenibilidad 1,64×, legibilidad más de 3×, nombres ~2× | No deterministas | Comentarios de PR | Baja como herramienta; el informe es dato de proveedor | O [38] |
| DeepSource, Semgrep, OpenRewrite | No encontré reglas de modelado OOP | — | — | Sin aporte | NV |

Ninguna herramienta de esta ola tiene reglas de modelado. Todas apuntan a higiene: fallbacks, comentarios, código
muerto, duplicación, complejidad. El hueco que ocupa cerco sigue libre.

## 10. Cómo resisten que un agente las esquive

| Mecanismo | Herramienta | Detalle | cerco hoy | Qué copiar | Ev. |
|---|---|---|---|---|---|
| Conjunto de reglas cerrado | qulice | El proyecto no puede agregar ni redefinir reglas de Checkstyle o PMD, solo excluir | Configuración sellada | Nada | D [39] |
| Supresión que no cubre nada = error | qulice `UnusedSuppressions`; ESLint ("suppressions left that do not occur anymore" sale no-cero); Checker `-AwarnUnneededSuppressions` | Vuelve a correr sin filtros y compara | Sí (excepción vacía) | Nada | D [13][40][22] |
| Supresión de nombre desconocido = error | qulice `UnknownSuppressionCheck`; aislop `ai-slop/unknown-directive` | Regla mal escrita o retirada | No verificado | Verificarlo en `exemptions.yaml` | D [13][34] |
| Supresión exige explicación | Error Prone `SuppressWarningsWithoutExplanation` | Comentario obligatorio | La excepción firmada ya lo exige | Nada | D [9] |
| Reglas que no se pueden suprimir | detekt `ForbiddenSuppress` (no se suprime a sí misma) | Lista de reglas intocables | `no-suppressed-warning` | **Marcadores ajenos**: `NOSONAR`, `NOPMD`, `CHECKSTYLE:OFF`, `@Generated`, `// noinspection`. Si cerco convive con otro linter, el agente los puede usar ahí | D [16] |
| Baseline que solo baja | ArchUnit `FreezingArchRule` | Ignora números de línea; lo arreglado sale solo del store; `allowStoreCreation` es false por defecto; `allowStoreUpdate=false` impide escribir; `freeze.refreeze` recongela todo | Baseline sellado con clave estable | Nada: cerco es más estricto (firma) | D [33] |
| Baseline por conteo | ESLint bulk suppressions | Archivo commiteado; solo para reglas en `error`; `--prune-suppressions` | Clave por hallazgo | Nada: el conteo permite cambiar un hallazgo por otro | D [40] |
| Baseline con "nuevo / sin cambio / ausente" | Qodana | Un refactor puede hacer reaparecer como nuevo un problema viejo | Clave estable; `frozen-name-kept` | Nada | D [36] |
| Ratchet genérico | Betterer | Si mejora, actualiza el archivo; si empeora, falla | Igual | Nada | D [41] |
| Código nuevo limpio | Sonar "Clean as You Code" | Cero issues en código nuevo; lo viejo no bloquea | Igual | El presupuesto de duplicación (§6) | D [27] |
| Doble puntaje | desloppify | `wontfix` abre la brecha strict / lenient | Tope de 10 excepciones | Mostrar la deuda exceptuada en la línea del hook | O [35] |
| Hook que bloquea | aislop `--quality-gate` | Bloquea ediciones que bajan el puntaje bajo el baseline | Sí | Nada | D [34] |

cerco ya está en el extremo fuerte: baseline por clave, firma humana y archivos sellados. Los huecos que muestran las
otras herramientas son tres: los marcadores de supresión ajenos, los nombres de regla desconocidos en excepciones y
la evasión **por forma**. Esta última ninguna la resuelve: el agente cumple la letra con una función sin `this`, un
wrapper o una interfaz hueca. Por eso el top prioriza contrapesos.

## 11. Top 15 para adoptar o adaptar

| # | Chequeo propuesto | De dónde sale | Técnica en cerco | Por qué |
|---|---|---|---|---|
| 1 | **Método de instancia que no usa su objeto** | qulice `NonStaticMethodCheck`, Reek `UtilityFunction`, Error Prone `MethodCanBeStatic` | AST: sin lectura de campo ni llamada propia; excluir `@Override` y abstractos | Cierra la salida de `no-static-method`; es `stateless-instance` del backlog con regla ya probada en tres ecosistemas |
| 2 | **Fallback oculto**: `catch` que devuelve un default o un literal, o registra y sigue | slop-scan, aislop | AST: catch cuyo cuerpo termina en `return <literal / vacío>` o solo loguea | El hábito defensivo más típico de un agente; amplía `no-swallowed-exception` |
| 3 | **Presente en todos los subtipos, ausente en el supertipo** (método y campo) | Pharo `ReMissingSubclassResponsibilityRule`, `ReInstVarInSubclassesRule` | Índice de jerarquía + firmas | Chequeo de presencia puro: fuerza la declaración polimórfica antes de que aparezca el `if` |
| 4 | **Final por defecto**: campos `final`; clases `final` o abstractas | qulice, Aibolit P12 / P24, jQAssistant, Error Prone | AST, sintáctico | Obligación universal, sin burla posible; sube inmutabilidad y baja herencia de implementación |
| 5 | **Abstracción hueca**: abstracta sin abstractos, interfaz con un solo implementador y un solo cliente, clase que solo delega | PMD, detekt, Designite, slop-scan | AST + índice | Contrapeso obligatorio de 3, 8 y de toda regla de presencia |
| 6 | **Clon cercano (tipo 3)** | NiCad, SourcererCC | Normalizar + solapamiento de tokens ≥ 70 %, mínimo 6 líneas | Recall de 61-95 % en tipo 3 fuerte, donde el clon exacto no llega; precisión 91 % |
| 7 | **Primitivo que solo sirve para construir un tipo**, y proporción de primitivos en firmas públicas | Error Prone `StronglyTypeTime`, CodeScene Primitive Obsession | Usos del campo o parámetro; métrica con ratchet | Primitive obsession hecha operativa sin adivinar el dominio |
| 8 | **Regla declarada por rol**: "los tipos que cumplen X deben Y" (implementar, ser final, no depender de, tener identidad) | ArchUnit, jMolecules, jQAssistant | Configuración sellada + AST | Es el vehículo de los chequeos de presencia por proyecto; absorbe `layer-order` |
| 9 | **Feature envy por conteo** | Reek, CodeQL, fb-contrib | Referencias a otro objeto del proyecto frente a las propias (más de 4 y más del doble) | Complementa las reglas de recorrido; ubica el comportamiento donde están los datos |
| 10 | **Hermanas por prefijo** en locales, parámetros y campos (`fileSize`, `fileDate`); bajar el umbral de clump a 2 nombres × 3 firmas | Aibolit P27, Reek `DataClump` | Léxico sobre el AST | El objeto que falta visto dentro del método; amplía `kept-together` |
| 11 | **Despacho por reflexión o por nombre de clase** | Pharo `ReBadMessageRule`, fb-contrib CCNE | Lista de llamadas prohibidas | Cierra el escape de `no-instanceof` / `no-cast` |
| 12 | **Constructor sin trabajo** y un solo constructor primario | qulice `ConstructorsCodeFreeCheck`, Aibolit P9 / P19 | AST | Empuja el comportamiento a métodos; decidir antes qué pasa con la validación |
| 13 | **Marcadores de supresión ajenos y nombres de regla desconocidos** | detekt `ForbiddenSuppress`, qulice `UnknownSuppressionCheck`, aislop | Comentarios y anotaciones | Higiene anti-evasión barata |
| 14 | **Baja cohesión (LCOM4) con piso de tamaño** | CodeScene, jpeek | `Cohesion.java` ya existe | Ya en el backlog; lo usa la única herramienta comercial con guardrails para agentes |
| 15 | **Duplicación mínima de jerarquía y de ramas**: sobrescritura igual al padre, solo `super`, ramas con el mismo comienzo o final | Pharo (`ReEquivalentSuperclassMethods`, `ReJustSendsSuper`, `ReTrueFalseDuplication`) | AST normalizado | Chica, precisa, sin umbral que discutir |

Fuera del top, con valor: tipo código en formación (`PME_POOR_MANS_ENUM`), presupuesto de duplicación sobre código
nuevo (≤ 3 %), `null` como argumento (Aibolit P31), firma repetida en varios tipos (slop-scan).

**No traer**: detekt `DataClassContainsFunctions` / `UseDataClass` (van contra OOP), clones por embeddings y Oreo
(no deterministas), detection strategies de Marinescu y DECOR como compuerta (precisión cercana a 40-60 %),
puntajes agregados (aislop, slop-scan, CodeScene), que dejan compensar un hallazgo con otro.

## 12. Huecos de esta vuelta

- **No abiertos** (PDF ilegible o sitio caído): rule cards y tabla de precisión de DECOR; CSMR 2008 de JDeodorant;
  tabla de Oreo; umbrales de inCode. Lo dicho sobre ellos es recordado (NV).
- **JArchitect**: no encontré la lista de reglas por defecto; los nombres citados son de NDepend.
- **SpotBugs**: la página se cortó antes de `EI_EXPOSE_REP` y `MS_*`; no los pude confirmar.
- **Pylint**: ids confirmados; los valores por defecto son recordados.
- **Picnic Error Prone Support**: abrí la lista de checks; son de estilo y de frameworks, sin reglas de diseño.
- **Elegant Objects**: no encontré un chequeo de "toda clase implementa una interfaz" en qulice; sí "todas final",
  "constructor sin código" y "sin métodos públicos estáticos".
- **Precisión**: salvo SourcererCC / NiCad (BigCloneBench) y el dato recordado de DECOR, ninguna herramienta publica
  precisión de sus reglas de diseño. Hay que medir en oozx y zx-lift, como con las reglas actuales.
- **Organic, JSpIRIT, Moose, RuboCop Metrics, eslint-plugin-sonarjs, Siamese**: no revisados; por lo que conozco
  son métricas con umbral o variantes de lo ya listado.

## Fuentes

1. https://github.com/troessner/reek/blob/master/docs/Manual-Dispatch.md
2. https://github.com/troessner/reek/blob/master/docs/Repeated-Conditional.md
3. https://raw.githubusercontent.com/troessner/reek/master/docs/defaults.reek.yml
4. https://github.com/troessner/reek/blob/master/docs/Control-Parameter.md
5. https://github.com/troessner/reek/blob/master/docs/Code-Smells.md (lista; las definiciones de NilCheck, Attribute e InstanceVariableAssumption son recordadas)
6. https://github.com/pharo-project/pharo/tree/Pharo13/src/General-Rules (fuente de cada regla)
7. http://fb-contrib.sourceforge.net/bugdescriptions.html
8. https://pmd.github.io/pmd/pmd_rules_java_bestpractices.html
9. https://errorprone.info/bugpatterns
10. https://raw.githubusercontent.com/cqfn/aibolit/master/PATTERNS.md
11. Moha et al., DECOR, IEEE TSE 36(1), 2010: https://ieeexplore.ieee.org/abstract/document/5196681
12. https://github.com/troessner/reek/blob/master/docs/Feature-Envy.md
13. https://github.com/yegor256/qulice/tree/master/src/main/java/com/qulice/checkstyle (javadoc de cada check) y `src/main/resources/com/qulice/pmd/ruleset.xml`
14. https://codescene.io/docs/guides/technical/code-health.html
15. https://pylint.readthedocs.io/en/stable/user_guide/checkers/features.html
16. https://detekt.dev/docs/rules/style
17. https://detekt.dev/docs/rules/complexity
18. Lanza y Marinescu, Object-Oriented Metrics in Practice (2006); ver Q9 en `catalogos_y_taxonomias.md`
19. https://arxiv.org/abs/2403.03903 y https://www.scitepress.org/Papers/2023/117275/117275.pdf
20. https://github.com/jqassistant-plugin/jqassistant-jmolecules-plugin
21. https://github.com/MutabilityDetector/MutabilityDetector
22. https://checkerframework.org/manual/
23. https://www.ndepend.com/default-rules/webframe.html (no abierto) y https://www.jarchitect.com/cqlinq
24. Sajnani et al., SourcererCC, ICSE 2016: https://arxiv.org/abs/1512.06448
25. Saini et al., Oreo, FSE 2018: https://arxiv.org/abs/1806.05837
26. Sonnekalb et al., "Generalizability of Code Clone Detection on CodeBERT", ASE 2022: https://arxiv.org/abs/2208.12588
27. https://docs.sonarsource.com/sonarqube-server/quality-standards-administration/managing-quality-gates/introduction-to-quality-gates
28. https://docs.sonarsource.com/sonarqube-server/quality-standards-administration/ai-code-assurance/quality-gate-for-agentic-ai
29. https://github.com/modem-dev/slop-scan
30. https://github.com/JordanGunn/agent-slop-lint
31. https://github.com/xmolecules/jmolecules-integrations/blob/main/jmolecules-archunit/src/main/java/org/jmolecules/archunit/JMoleculesDddRules.java
32. https://docs.spring.io/spring-modulith/reference/verification.html
33. https://www.archunit.org/userguide/html/000_Index.html
34. https://github.com/scanaislop/aislop
35. https://github.com/peteromallet/desloppify
36. https://www.jetbrains.com/help/qodana/baseline.html
37. https://docs.codacy.com/codacy-guardrails/codacy-guardrails-faq/ (visto en resultado de búsqueda)
38. https://www.coderabbit.ai/blog/state-of-AI-vs-human-code-generation-report (vía https://www.theregister.com/2025/12/17/ai_code_bugs/)
39. https://github.com/yegor256/qulice
40. https://eslint.org/docs/latest/use/suppressions
41. https://phenomnomnominal.github.io/betterer/docs/introduction
