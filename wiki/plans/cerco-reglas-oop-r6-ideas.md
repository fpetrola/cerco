# cerco: chequeos nuevos de presencia y obligación (r6, ideación propia)

> **Estado**: borrador para la síntesis. **Fecha**: 2026-12-06. **Base**: cerco 0.35.0.
> Ideación desde primeros principios: sin literatura ni web. Solo se leyó el catálogo de cerco para no repetirlo.

## 0. En una página

- cerco ya cubre bien **lo que sobra** (despacho desde afuera, estado preguntado, clones textuales). Lo que casi no
  tiene son chequeos de **lo que falta**: tipos para conceptos que viajan como `int`/`String`, comportamiento que use
  el estado, y proporciones del proyecto que no puedan empeorar.
- Tres hallazgos de la sonda que ordenan todo lo demás:
  1. **Las salidas de las reglas actuales ya se usan.** `no-static-method` se cumple con métodos de instancia que no
     tocan su objeto (cerco: 174 sin `@Override`, 86 de 3+ sentencias). `no-null-return` se cumple con `Optional`
     preguntado (cerco: 82 `isPresent`/`isEmpty`) y `orElse(null)` (machine: 12).
  2. **Dos proporciones separan solas el código bueno del malo**: llamadas polimórficas por rama (chuin 10,0 /
     machine 1,1) y parámetros tipados con tipos del proyecto (emulator 59 % / machine 21 %).
  3. **Los conceptos sin tipo son medibles por nombre**: `int address` en 50 firmas de emulator, `String rule` en 28
     de cerco, `int column`+`int row` juntos en chuin.
- 26 ideas, ordenadas por impacto sobre costo; 8 sondeadas y descartadas (§6).
- Cuatro piezas de infraestructura que varias ideas comparten (§5): pisos con trinquete, techos por hallazgo
  congelado, reglas sobre el diff de la sesión, y leer comentarios.

## 1. Cómo se sondeó

| corpus | abreviado | archivos | líneas | tipos |
|---|---|---|---|---|
| `coding/chuin` (`src/main/java`) | chuin | 138 | 6.496 | 149 |
| `coding/guia` | guia | 275 | 10.978 | 346 |
| `oozx-cerco/emulator` | emu | 229 | 16.889 | 323 |
| `oozx-cerco/machine` (sin `generated`) | mach | 221 | 25.243 | 311 |
| `cerco/src/main/java` | cerco | 313 | 17.544 | 378 |

- Un programa de una clase sobre JavaParser 3.26.3 (el jar de `~/.m2`, con `java`, sin Maven ni cerco), más `rg` y
  `git log -p`. Solo lectura. El programa quedó en el scratchpad de la sesión, que es efímero.
- Las cifras van siempre en el orden **chuin / guia / emu / mach / cerco**.
- **Supuestos**: `translation` de oozx quedó afuera (825 kloc, casi todo generado). Todo es sintáctico, sin resolución
  de tipos: un nombre no declarado en el método se toma por campo. Los umbrales son provisorios.
- **Lo que no se hizo**: ninguna muestra juzgada por una persona. Donde se miró una muestra, se dice.
- Referencia del plan de smells: `mach` es el módulo con deuda de modelo, `emu` el que tiene modelo.

## 2. Ranking

| # | id | tipo | necesita | corre en | señal en la sonda |
|---|---|---|---|---|---|
| 1 | `frozen-decision-grows` | techo por hallazgo | baseline | quick | 18 de 383 commits de oozx agregan `case`/`else if` |
| 2 | `method-ignores-its-object` | presencia | índice (campos heredados) | quick | 1 / 17 / 219 / 64 / 174 |
| 3 | `polymorphism-ratio` | piso | índice | audit | 10,0 / 7,8 / 3,0 / 1,1 / 1,9 |
| 4 | `typed-signature-ratio` | piso | índice | audit | 58 / 46 / 59 / 21 / 35 % |
| 5 | `concept-as-primitive` | presencia | índice | audit | 7 / 10 / 17 / 27 / 12 conceptos |
| 6 | `parameters-travel-together` | presencia | índice | audit | 9 / 40 / 56 / 5 / 10 tríos |
| 7 | `absence-dodged` | marca | nada | quick | `orElse(null)` 0/0/0/12/4; Optional preguntado 3/0/0/10/82 |
| 8 | `null-asked-of-parameter` | marca | nada (llamadores: índice) | quick | 0 / 16 / 4 / 53 / 2 métodos |
| 9 | `threaded-parameter` | presencia | índice | audit | 7 / 17 / 4 / 18 / 20 conceptos |
| 10 | `collection-without-a-type` | presencia | índice | audit | 2 / 5 / 1 / 4 / 11 |
| 11 | `state-without-behaviour` | presencia | nada | quick | records mudos 3/1/0/9/43; clases 0/11/9/16/1 |
| 12 | `same-part-of-two` | presencia | nada | quick | 19 / 3 / 0 / 6 / 26 |
| 13 | `noun-without-a-type` | presencia | índice | audit | 0 / 1 / 1 / 6 / 0 sustantivos |
| 14 | `narrated-method` | marca | comentarios | quick | comentarios en cuerpos 1/2/10/353/7 |
| 15 | `orchestrator-method` | techo | nada | quick | 18 / 16 / 0 / 46 / 75 |
| 16 | `text-asked` | marca | nada | quick | en condición 0 / 2 / 0 / 14 / 20 |
| 17 | `family-without-operation` | presencia | índice | audit | enums pelados 0/0/5/7/1 |
| 18 | `family-used-as-one` | presencia | índice | audit | 1 / 6 / 5 / 2 / 15 (ruidosa) |
| 19 | `generic-container-as-model` | marca | nada | quick | `Object` param 0/50/3/44/0 |
| 20 | `nameless-role` | marca | nada | quick | campos función 15/4/5/19/8 |
| 21 | `same-edit-many-files` | diff | git | hook/audit | 17/155, 6/20, 6/300, 14/103 commits |
| 22 | `same-shape-methods` | diff + proyecto | índice | audit | 1 / 2 / 1 / 3 / 0 grupos |
| 23 | `test-reaches-inside` | marca | tests | quick | `verify` 111 en chuin; reflexión 6 en emu |
| 24 | `test-without-a-claim` | presencia | tests | quick | 8 / 1 / 26 / 6 / 6 |
| 25 | `extends-for-code` | marca | índice | audit | 0 / 0 / 151 / 14 / 0 |
| 26 | `parameter-count` | techo | nada | quick | 5+ parámetros: 3 / 15 / 33 / 39 / 17 |

## 3. Las ideas

Cada ficha: **Pide** (lo que tiene que estar presente o lo que se marca), **Def** (definición operativa), **Trinquete**,
**FP** (falsos positivos), **Salida → cierre** (cómo la esquiva un agente y cómo se cierra), **Sonda**.

### 3.1 Cierran salidas de reglas que ya existen

#### 1. `frozen-decision-grows`
- **Pide**: una decisión congelada (`no-switch`, `no-conditional-chain`, `no-instanceof`, `enum-decided-*`) no puede
  ganar ramas. Hoy la clave es el miembro: agregar `case NUEVO:` a un `switch` congelado es gratis, y es el movimiento
  más barato para un agente.
- **Def**: cada hallazgo de decisión lleva su cantidad de ramas como medida. Sin tipos, por archivo.
- **Trinquete**: techo por clave (`Ceilinged` sobre la clave que hoy es `Counted`): las ramas solo bajan.
- **FP**: fábricas y parsers de frontera, donde el `switch` es legítimo. Se resuelven con la excepción firmada que ya
  existe.
- **Salida → cierre**: partir la decisión en dos métodos (cada uno con menos ramas) → sumar por tipo las ramas sobre
  un mismo sujeto. Mover la rama a un `Map` → `dispatch-by-key` (candidata).
- **Sonda**: en los últimos 383 commits que modifican `emulator`+`machine`, 6 agregan `case` (23 líneas) y 12 agregan
  `else if` (24 líneas). chuin 0 y 3; cerco 0 y 3; guia 0.

#### 2. `method-ignores-its-object`
- **Pide**: un método de instancia usa su objeto: lee un campo, llama a otro método propio o usa `this`. El que no,
  es un `static` disfrazado para pasar `no-static-method`.
- **Def**: método no estático, con cuerpo, sin `@Override`, en clase/enum/record, sin `this`/`super`, sin llamada sin
  receptor y sin nombre libre que no sea local o parámetro. Para ser exacta necesita los campos heredados (índice).
- **Trinquete**: clave por método (`tipo#firma`), congelado.
- **FP**: implementaciones de interfaz sin `@Override` escrito; métodos de una línea que construyen (`new X(a)`).
  Umbral sugerido: 3+ sentencias.
- **Salida → cierre**: leer un campo cualquiera sin necesitarlo → exigir que lo leído llegue a un valor devuelto, una
  condición o un argumento. Agregar `@Override` contra una interfaz propia de un solo implementador → contar solo
  interfaces con 2+ implementaciones.
- **Sonda**: métodos de instancia que ignoran su objeto: 40 / 93 / 232 / 96 / 277 (8 / 11 / 18 / 7 / 23 %). Sin
  `@Override`: 1 / 17 / 219 / 64 / 174. Con 3+ sentencias: 1 / 11 / 18 / 7 / 86. Muestra de 14 en cerco: todos son
  funciones sobre nodos del AST dentro de una regla (`saved(Statement)`, `cases(Node)`, `handsParts(call, visitor)`):
  comportamiento del nodo escrito afuera, que es justo lo que la regla quiere ver.

#### 7. `absence-dodged`
- **Pide**: la ausencia tiene un tipo o un mensaje, no un valor especial. Cierra tres salidas de `no-null-return`.
- **Def**: (a) `orElse(null)`; (b) `return -1` o `return ""` en un método cuyo tipo es `int`/`String`; (c) `if` sobre
  `x.isPresent()`/`x.isEmpty()` de un `Optional` que devolvió un método del proyecto, en 2+ miembros para el mismo
  método. (a) y (b) por archivo; (c) con el índice.
- **Trinquete**: clave por sitio (a, b) y por método que devuelve el `Optional` (c).
- **FP**: `indexOf`-style en código de bajo nivel; `""` como texto vacío legítimo en reportes.
- **Salida → cierre**: `Optional.map(...).orElse(default)` encadenado es la forma buena, no se marca. Un `boolean
  found` más un valor → ya lo ve `absence-as-state` si es campo; como par devuelto, lo ve `state-without-behaviour`.
- **Sonda**: `orElse(null)` 0 / 0 / 0 / 12 / 4. Centinelas 1 / 1 / 9 / 5 / 5. `Optional` preguntado 3 / 0 / 0 / 10 / 82.
  `return Optional.empty()` 0 / 0 / 0 / 1 / 19. cerco es el caso de libro: cumplió `no-null-return` y mudó la pregunta.

#### 8. `null-asked-of-parameter`
- **Pide**: un método interno no pregunta si le pasaron `null`. Todos sus llamadores están en el proyecto: si alguno
  pasa `null`, hay un caso sin tipo.
- **Def**: `param == null` / `!= null` u `Objects.requireNonNull(param)` sobre un parámetro propio. Variante estricta
  con el índice: solo si ningún llamador está fuera del módulo.
- **Trinquete**: clave por método.
- **FP**: frontera real (mojos, hooks, callbacks de Swing). Se acota con la superficie sellada: lo que la superficie
  expone hacia afuera puede validar.
- **Salida → cierre**: copiar el parámetro a un local y preguntar ahí → seguir la asignación directa. Envolver en
  `Optional.ofNullable(p)` → marcarlo igual.
- **Sonda**: métodos que guardan un parámetro contra `null`: 0 / 16 / 4 / 53 / 2 (no públicos: 0 / 5 / 0 / 17 / 1).
  Comparaciones con `null` en total: 2 / 32 / 18 / 280 / 13, o sea 0,3 / 2,9 / 1,1 / 11,1 / 0,7 por kloc. Es la señal
  que más separa `machine` de todo lo demás.

### 3.2 Conceptos sin tipo

#### 5. `concept-as-primitive`
- **Pide**: si el mismo nombre de parámetro con tipo `String`/`int`/`long` aparece en k+ firmas no privadas de m+
  tipos, tiene que existir un tipo del proyecto para ese concepto.
- **Def**: agrupar parámetros por (tipo, nombre). Umbral sondeado: 4+ firmas en 3+ tipos. Necesita el índice.
- **Trinquete**: clave por concepto (`int address`), con las firmas como medida que solo baja. Un concepto nuevo que
  cruza el umbral es rojo.
- **FP**: nombres genéricos (`text`, `value`, `name`, `index`). Con una lista de exclusión de 19 nombres los grupos
  bajan de 8/14/20/37/20 a 7/10/17/27/12.
- **Salida → cierre**: renombrar cada parámetro distinto (`addr`, `address`, `a`) → agrupar también por el nombre
  del argumento en la llamada y por raíz común. Crear el tipo y seguir pasando el primitivo → el techo de firmas no
  baja, sigue rojo al crecer.
- **Sonda**: firmas afectadas, sin los genéricos: 87 / 98 / 243 / 327 / 100. Ejemplos: emu `int address` (50),
  `int value1` (34), `int port` (12); mach `int address` (49), `int port` (40), `String filePath` (17),
  `String url` (17); chuin `int column` (20), `int row` (19); guia `String word` (24); cerco `String rule` (28).

#### 6. `parameters-travel-together`
- **Pide**: tres parámetros que viajan juntos en 3+ métodos de 2+ tipos son un tipo. Es `kept-together` para firmas:
  esa regla hoy solo mira campos.
- **Def**: tríos de (tipo, nombre) por método de 3 a 9 parámetros. Índice. Reportar el grupo maximal, no cada trío.
- **Trinquete**: clave por grupo; los métodos que lo llevan solo bajan.
- **FP**: familias de constructores de una jerarquía (emu: `IO io, Memory memory, Register flag` en 11
  instrucciones), donde el grupo es el contexto de la familia y ya debería ser un objeto: es verdadero, no falso.
  Falso real: sobrecargas del mismo método.
- **Salida → cierre**: reordenar o renombrar un parámetro → comparar por tipo cuando el tipo es del proyecto.
  Envolver en un record sin comportamiento → lo toma `state-without-behaviour`.
- **Sonda**: tríos 9 / 40 / 56 / 5 / 10 en 32 / 264 / 320 / 45 / 43 firmas. emu `int carry, int value1, int value2`
  (17); mach `ScreenContext context, int width, int height` (11); chuin `Screen screen, int column, int row` (5);
  cerco `CompilationUnit unit, ParsedFile file, List<Site> sites` (8).

#### 9. `threaded-parameter`
- **Pide**: un valor que 3+ métodos reciben solo para pasarlo de largo tiene que ser estado de un objeto.
- **Def**: parámetro cuyo único uso en el cuerpo es ser argumento de otra llamada; agrupado por (tipo, nombre) en 3+
  métodos de 2+ tipos. Índice.
- **Trinquete**: clave por concepto; los métodos que lo pasan solo bajan.
- **FP**: delegación legítima de una fachada; visitors que pasan el contexto.
- **Salida → cierre**: usar el parámetro una vez en un `log` o un `requireNonNull` → no contar esos usos. Guardarlo
  en un campo mutable que se pisa por llamada → lo ve `set-from-outside` o `flag-driven-from-outside`.
- **Sonda**: parámetros solo pasados 75 / 222 / 101 / 264 / 295; conceptos sobre el umbral 7 / 17 / 4 / 18 / 20.
  cerco `ParsedFile file` (56 métodos), `Project project` (16); guia `Name name` (36); chuin `Point cell` (12);
  mach `String name` (14), `int port` (12).

#### 10. `collection-without-a-type`
- **Pide**: una colección de un tipo del proyecto que aparece en k+ firmas o campos de m+ tipos tiene que ser una
  first-class collection. Complementa `walked-from-outside` (que mira recorridos) y `handed-out-whole` (que mira lo
  devuelto): esta mira que la colección **viaje**.
- **Def**: `List<X>`, `Set<X>`, `Map<K,X>`, `X[]` con `X` del proyecto, en parámetros, retornos y campos. Umbral
  sondeado: 4+ apariciones en 3+ tipos. Índice.
- **Trinquete**: clave por tipo de colección; apariciones solo bajan.
- **FP**: `List<Finding>` como producto de una interfaz común (`Rule`), donde cada implementación lo repite.
  Contar la firma heredada una sola vez.
- **Salida → cierre**: `Collection<X>`, `Iterable<X>` o `Stream<X>` en vez de `List<X>` → agrupar por elemento, no
  por contenedor. Una clase envoltorio con un `getItems()` → `handed-out-whole`.
- **Sonda**: grupos 2 / 5 / 1 / 4 / 11; apariciones 9 / 42 / 12 / 18 / 210. cerco `List<Finding>` (80), `List<Rule>`
  (30), `List<SourceFile>` (21); guia `Set<Name>` (20); emu `Instruction[]` (12).

#### 13. `noun-without-a-type`
- **Pide**: si `fileName`, `filePath` y `fileSize` existen como primitivos, tiene que existir `File` (o el concepto
  que nombran). Y si el tipo existe, sus partes no viajan sueltas.
- **Def**: campos y parámetros `String`/`int`/`long` con nombre `<sustantivo><Id|Name|Key|Code|Type|Path|Size|…>`.
  (a) el sustantivo no es un tipo del proyecto y aparece 3+ veces; (b) lo es, y la parte viaja en 2+ lugares. Índice.
- **Trinquete**: clave por sustantivo.
- **FP**: sustantivos que son tipos de librería (`File`, `Thread`): consultar los imports antes de pedir el tipo.
- **Salida → cierre**: renombrar a `path` o `name` a secas → cae en `concept-as-primitive`. Las dos reglas se tapan
  la salida una a la otra.
- **Sonda**: (a) 0 / 1 / 1 / 6 / 0 sustantivos, 0 / 4 / 5 / 48 / 0 sitios: mach `File` (29), `Snapshot` (5),
  `PokFile` (4). (b) mach `gameName` (10) y `gameId` (4) con `Game` declarado; cerco `ruleId` (10) con `Rule`.
  Solo rinde en el código sin modelo, que es donde tiene que rendir.

#### 19. `generic-container-as-model`
- **Pide**: un dato del dominio no viaja como `Object`, `Map<String,Object>`, `Object[]`, `Pair`/`Entry` ni como
  genérico anidado.
- **Def**: tipo de parámetro, retorno o campo, por texto. Por archivo.
- **Trinquete**: clave por sitio.
- **FP**: genéricos de biblioteca propia (`<K>` en guia) y `equals(Object)`.
- **Salida → cierre**: un record `XAndY` sin métodos → `state-without-behaviour`.
- **Sonda**: parámetro `Object` 0 / 50 / 3 / 44 / 0; colección anidada 2 / 15 / 1 / 12 / 30; `Map<String,Object>`
  0 / 0 / 0 / 1 / 2; `Object[]`/`List<Object>` 0 / 4 / 2 / 0 / 0.

#### 16. `text-asked`
- **Pide**: una propiedad que se le pregunta a un texto (`startsWith("x")`, `endsWith`, `contains`, `matches`) es
  una propiedad del concepto, con nombre. `named-by-text` solo cuenta `equals` y `case`.
- **Def**: esas llamadas con literal como argumento dentro de la condición de un `if`, un ternario o un `while`.
- **Trinquete**: clave por miembro; segunda fase, por literal repetido en 2+ miembros.
- **FP**: parsers y lectores de formato de frontera (cerco lee Java, YAML y shell).
- **Salida → cierre**: sacar el literal a una constante → resolver constantes del mismo tipo. Usar una regex
  compilada → contar `Pattern.matcher(...).matches()` igual.
- **Sonda**: en condición 0 / 2 / 0 / 14 / 20; con literal en cualquier lado 0 / 36 / 0 / 20 / 66. Pariente:
  `parseInt`/`split`/`substring` 4 / 13 / 0 / 15 / 64 y `String.format` 0 / 1 / 4 / 14 / 34.

### 3.3 Comportamiento con dueño

#### 11. `state-without-behaviour`
- **Pide**: todo tipo con estado tiene al menos un método que no es accessor y que usa ese estado.
  `data-without-behaviour` exige encontrar a quien lo interroga; esta es la versión de presencia y corre en `quick`.
- **Def**: record cuyos métodos son todos accessors, o clase con campos de instancia cuyos métodos son todos
  `get/set/is`, `equals`, `hashCode` o `toString`.
- **Trinquete**: clave por tipo.
- **FP**: el `Site` de una regla, eventos, claves de mapa. Excepción por rol declarado, no por nombre: un record que
  solo se usa como clave o que implementa una interfaz con operaciones no cuenta.
- **Salida → cierre**: agregar `isEmpty()` o un `describe()` que nadie llama → `unused-member` lo marca. Un método
  que solo delega → `middle-man`. Hace falta que el método sea llamado desde producción.
- **Sonda**: records sin comportamiento 3 de 3 / 1 de 6 / 0 de 2 / 9 de 22 / 43 de 160. Clases solo con accessors
  0 / 11 / 9 / 16 / 1.

#### 12. `same-part-of-two`
- **Pide**: si se combina la misma parte de dos objetos del mismo tipo (`a.x() < b.x()`, `a.x().equals(b.x())`,
  `a.x() + b.x()`), el tipo tiene que tener la operación (`a.isBefore(b)`, `a.sameAs(b)`, `a.plus(b)`).
- **Def**: expresión binaria, `equals` o `compareTo` cuyos dos lados llaman el mismo método sin argumentos sobre dos
  receptores distintos, ninguno `this`. Por archivo, sin tipos.
- **Trinquete**: clave por miembro y nombre de la parte.
- **FP**: `size()`/`length()` de dos colecciones (1 / 3 / 0 / 0 / 7 de los hallazgos); `Comparator` escrito a mano.
- **Salida → cierre**: guardar las partes en locales antes de comparar → seguir locales de una sola asignación.
- **Sonda**: 19 / 3 / 0 / 6 / 26. Barata, precisa por construcción y el remedio es mecánico. Sin muestra juzgada.

#### 17. `family-without-operation`
- **Pide**: una familia cerrada declara al menos una operación. Un enum es una familia: si se compara en algún lado,
  tiene que tener un método.
- **Def**: (a) interfaz sin métodos con 2+ implementaciones; (b) interfaz de 2+ implementaciones con solo getters;
  (c) enum sin métodos, sin campos y sin cuerpos por constante que aparece en un `==`, `switch` o `equals`. Índice.
- **Trinquete**: clave por familia.
- **FP**: enums que son opciones de configuración que solo se pasan; interfaces selladas usadas como unión de datos.
- **Salida → cierre**: un método de adorno (`label()`) → pedir que el método se llame desde donde antes se decidía,
  o dejarle el resto a `enum-decided-across`.
- **Sonda**: enums pelados 0 de 5 / 0 de 2 / 5 de 7 / 7 de 19 / 1 de 12; enums polimórficos 0 / 0 / 0 / 4 / 2.
  Interfaces marcador 0 / 3 / 0 / 3 / 0; solo getters con 2+ implementaciones 0 / 2 / 2 / 0 / 2.

#### 18. `family-used-as-one`
- **Pide**: un tipo con 2+ subtipos se usa como tal en algún lado: parámetro, campo, retorno o argumento genérico.
  Si nadie lo declara, la familia existe solo para compartir código o para cumplir `unpromised-member`.
- **Def**: supertipo del proyecto con 2+ subtipos cuyo nombre no aparece como tipo declarado fuera de las cláusulas
  `extends`/`implements` y de `new`. Índice.
- **Trinquete**: clave por familia.
- **FP**: muchos. Las 15 de cerco son bases abstractas de plantilla (`FoundInPlaceRule` con 28 subtipos,
  `ProjectRule` 12, `AbstractCercoMojo` 6) que se usan a través de su propia interfaz (`Rule`). Hay que subir por la
  jerarquía antes de marcar.
- **Salida → cierre**: declarar un parámetro del tipo y no llamarle nada → exigir una llamada sobre un valor
  declarado así.
- **Sonda**: 1 de 12 / 6 de 47 / 5 de 36 / 2 de 20 / 15 de 33. Con la corrección de la jerarquía debería quedar en
  poco; lo que quede es herencia para reutilizar. No adoptar sin esa corrección.

#### 25. `extends-for-code`
- **Pide**: un subtipo cambia algo de lo que hereda. Si no redefine nada, es una instancia con otros datos, o usa la
  herencia como biblioteca.
- **Def**: clase que extiende una del proyecto, tiene métodos propios y ningún `@Override`. Índice.
- **Trinquete**: clave por subtipo.
- **FP**: subtipos que implementan el abstracto sin escribir `@Override`. emu no usa la anotación, así que 151 es
  casi todo ruido de estilo: la regla necesita resolver contra los métodos del supertipo.
- **Salida → cierre**: redefinir un método llamando a `super` sin más → `middle-man`/cuerpo trivial no cuenta.
- **Sonda**: 0 de 3 / 0 de 13 / 151 de 195 / 14 de 26 / 0 de 92. Campos `protected` mutables 0 / 0 / 88 / 4 / 2: esa
  sí es una señal limpia de emu y sale gratis en la misma pasada.

#### 20. `nameless-role`
- **Pide**: un colaborador que un objeto guarda tiene un tipo con nombre, no `Function<A,B>` ni `BiConsumer`.
- **Def**: campo, o parámetro de método no privado, con tipo de `java.util.function`, `Runnable` o `Callable`.
- **Trinquete**: clave por sitio. Empezar por campos.
- **FP**: callbacks de una sola vez como parámetro (`forEach`-style) son idiomáticos. Por eso los parámetros quedan
  como evidencia y los campos como hallazgo.
- **Salida → cierre**: una interfaz propia de un método, implementada solo con lambdas → pedir al menos una clase
  con nombre que la implemente.
- **Sonda**: campos 15 / 4 / 5 / 19 / 8; parámetros 32 / 8 / 5 / 54 / 42; retornos 4 / 0 / 0 / 1 / 5.

### 3.4 La firma procedural

#### 15. `orchestrator-method`
- **Pide**: un método no dirige a muchos colaboradores paso a paso. `method-length` mide líneas con techo 40; esto
  mide a cuántos objetos les habla.
- **Def**: receptores distintos (nombres en minúscula) a los que el método les hace llamadas, en métodos de 8+
  sentencias. Por archivo.
- **Trinquete**: techo (`BudgetRule`): receptores por método, por defecto 4; los congelados solo bajan.
- **FP**: raíces de composición (`Workspace`), `main`, mojos. Son pocas y firmables.
- **Salida → cierre**: partir en métodos privados que reciben los mismos colaboradores → `threaded-parameter` y
  `parameters-travel-together`. Las tres juntas dejan una sola salida: darle un dueño al grupo.
- **Sonda**: 10+ sentencias y 4+ receptores: 18 / 16 / 0 / 46 / 75. Métodos de 15+ sentencias 12 / 7 / 10 / 55 / 25;
  con 6+ locales 9 / 4 / 5 / 41 / 17.

#### 14. `narrated-method`
- **Pide**: un paso con nombre es un método, no un comentario. Es la `narration` pendiente del plan de smells
  (pregunta 2 de §11), con la salida cerrada.
- **Def**: comentario de línea dentro de un cuerpo seguido de sentencias, 2+ por método. Exige encender los
  comentarios en el parser. Variante sin comentarios: párrafos separados por línea en blanco, 3+ por método.
- **Trinquete**: clave por método.
- **FP**: comentarios de por qué (una decisión, un bug de la JVM). Distinguir por posición: el que abre un párrafo
  narra; el que acompaña una línea explica.
- **Salida → cierre**: borrar los comentarios → la variante de párrafos. Borrar las líneas en blanco → queda
  `orchestrator-method`. El agente termina extrayendo, que era el objetivo.
- **Sonda**: comentarios de línea dentro de cuerpos 1 / 2 / 10 / 353 / 7 (0,2 / 0,2 / 0,6 / 14,0 / 0,4 por kloc).
  Párrafos (sentencia, línea en blanco, sentencia) 7 / 85 / 79 / 267 / 10.

#### 26. `parameter-count`
- **Pide**: una firma con 5+ parámetros es un grupo sin tipo o un método que hace dos cosas.
- **Def**: parámetros por método y constructor. Por archivo.
- **Trinquete**: techo, por defecto 4; los congelados solo bajan.
- **FP**: constructores de records de datos de frontera.
- **Salida → cierre**: un objeto de parámetros sin comportamiento → `state-without-behaviour`.
- **Sonda**: 4+ 24 / 20 / 70 / 82 / 39; 5+ 3 / 15 / 33 / 39 / 17; 7+ 2 / 7 / 10 / 15 / 1.

### 3.5 Proporciones con trinquete

#### 3. `polymorphism-ratio`
- **Pide**: por módulo, las llamadas polimórficas por cada rama no pueden bajar.
- **Def**: llamadas con receptor a un método cuyo nombre declara una interfaz o un abstracto del proyecto, sobre
  `if` + entradas de `switch` + ternarios + `instanceof`. Índice. Con tipos resueltos sería exacta; por nombre ya
  separa.
- **Trinquete**: piso por módulo, con banda de tolerancia (por ejemplo 3 %) y solo en módulos de 1.000+ líneas.
- **FP**: no da hallazgos, da un número. El riesgo es otro: módulos chicos donde un `if` mueve mucho.
- **Salida → cierre**: inflar el numerador con delegadores triviales → `middle-man` y no contar llamadas desde
  métodos de una sentencia que solo delegan. Bajar el denominador con `Map` de lambdas → `dispatch-by-key`.
- **Sonda**: 10,0 / 7,8 / 3,0 / 1,1 / 1,9. Ordena los cinco corpus como los ordenaría una persona, salvo cerco, que
  queda bajo porque sus reglas trabajan sobre tipos de JavaParser, que no son del proyecto.

#### 4. `typed-signature-ratio`
- **Pide**: por módulo, la parte de los parámetros cuyo tipo es del proyecto no puede bajar.
- **Def**: parámetros con tipo declarado en el proyecto sobre el total. Índice.
- **Trinquete**: piso por módulo, misma mecánica que la anterior.
- **FP**: módulos de frontera que hablan con librerías.
- **Salida → cierre**: envoltorios sin comportamiento → `state-without-behaviour`.
- **Sonda**: 58 / 46 / 59 / 21 / 35 %. Primitivos y `String`: 28 / 24 / 34 / 50 / 25 %.

**Otras medidas para el mismo espejo** (`survey`, §7.4 del plan), sin proponerlas como portón:

| medida | chuin | guia | emu | mach | cerco |
|---|---|---|---|---|---|
| métodos que ignoran su objeto | 8 % | 11 % | 18 % | 7 % | 23 % |
| sentencias por método | 2,4 | 2,4 | 1,8 | 3,2 | 3,2 |
| tipos por kloc | 22,9 | 31,5 | 19,1 | 12,3 | 21,5 |
| comparaciones con `null` por kloc | 0,3 | 2,9 | 1,1 | 11,1 | 0,7 |

### 3.6 Entre archivos y de historia

#### 21. `same-edit-many-files`
- **Pide**: si un cambio escribe la misma línea en 3+ archivos, ese conocimiento necesita un dueño.
- **Def**: en el diff de la sesión (el hook ya sabe qué archivos se tocaron), líneas agregadas idénticas de 40+
  caracteres en 3+ archivos de `src/main`, sin imports ni anotaciones. Necesita `GitTree`.
- **Trinquete**: no congela: es rojo del cambio, no del proyecto. Sale por arreglo o por firma.
- **FP**: renombres y cambios de firma que se propagan; la primera implementación de un método en una familia.
- **Salida → cierre**: variar un espacio o un nombre de local → normalizar identificadores, como la siguiente.
- **Sonda**: commits con la misma línea agregada en 3+ archivos: 17 de 155 / 6 de 20 / 6 de 300 (oozx) / 14 de 103.
  Entre el 2 y el 30 % de los commits: alta, hay que muestrear cuánto es renombre.

#### 22. `same-shape-methods`
- **Pide**: un método nuevo que tiene la forma de uno existente, con otros nombres y literales, pide reutilizar.
  `no-cloned-methods` exige mismo nombre y mismo cuerpo en 3+ tipos; `no-repeated-statements` compara texto.
- **Def**: cuerpo de 4+ sentencias con identificadores y literales reemplazados por comodines; mismo resultado en
  2+ métodos con texto distinto. Proyecto entero; en `quick`, contra las formas guardadas en `Recall`.
- **Trinquete**: clave por forma (hash); el mensaje dice qué varía entre las copias, que es el parámetro que falta.
- **FP**: métodos chicos de una familia que son iguales por diseño (cada `visit`).
- **Salida → cierre**: reordenar dos sentencias independientes → comparar ventanas normalizadas, no el método
  entero.
- **Sonda**: grupos con texto distinto 1 / 2 / 1 / 3 / 0; entre tipos 0 / 1 / 0 / 1 / 0 (guia `KeyedRoster.current`
  y `KeyedGrove.current`; mach `WriteMemoryCommand.execute` y `WritePortCommand.execute`). A método entero rinde
  poco en código que ya vive bajo las reglas de clones. La versión por ventanas no se sondeó.

### 3.7 Tests

#### 23. `test-reaches-inside`
- **Pide**: un test afirma sobre lo que el objeto hace hacia afuera, no sobre cómo está hecho.
- **Def**: en `src/test`: (a) reflexión (`setAccessible`, `getDeclaredField`); (b) `verify(...)` sobre un mock de un
  tipo del proyecto; (c) aserción sobre una cadena de 3+ llamadas; (d) accessor de producción que solo llaman tests.
- **Trinquete**: clave por test (a, b, c) y por miembro (d).
- **FP**: (d) choca con la decisión de 0.17: los tests representan a los consumidores de afuera. Dejar (d) como
  evidencia de `unused-member`, no como hallazgo. (b) es legítimo cuando el colaborador es un puerto de salida.
- **Salida → cierre**: reemplazar `verify` por un fake que anota y un getter → cae en (d).
- **Sonda** (tests 271 / 448 / 242 / 274 / 743): `verify` 111 / 0 / 2 / 0 / 0; `mock`/`spy` 27 / 0 / 0 / 0 / 0;
  reflexión 0 / 0 / 6 / 0 / 0; aserciones sobre cadena de 3+ 67 / 7 / 0 / 32 / 275; sobre getter 21 / 61 / 0 / 159 / 89.

#### 24. `test-without-a-claim`
- **Pide**: todo test afirma algo.
- **Def**: método `@Test` sin llamada `assert*`, `verify*`, `fail*`, `expect*` ni `assertThrows`.
- **Trinquete**: clave por test.
- **FP**: aserciones dentro de un helper propio; seguir un nivel de llamadas del mismo archivo.
- **Salida → cierre**: `assertTrue(true)` o `assertNotNull(x)` → no contar aserciones sobre literales ni las de no
  nulo como única aserción.
- **Sonda**: 8 / 1 / 26 / 6 / 6. emu tiene 242 tests y 22 aserciones en total: usa helpers, así que la cifra de emu
  es el FP anotado.

## 4. Qué salida cierra cada idea

| regla actual | cómo la esquiva un agente | la cierra |
|---|---|---|
| `no-static-method`, `no-utility-class` | método de instancia sin estado; clase sin campos | `method-ignores-its-object` |
| `no-null-return` | `orElse(null)`, `-1`, `""`, `Optional` preguntado | `absence-dodged` |
| `no-switch`, `no-conditional-chain` | agregar una rama a lo congelado | `frozen-decision-grows` |
| `method-length` | métodos privados con los mismos seis parámetros | `threaded-parameter`, `parameters-travel-together` |
| `data-without-behaviour` | repartir las preguntas para no llegar al umbral | `state-without-behaviour` |
| `kept-together` | pasar el grupo por parámetros en vez de guardarlo | `parameters-travel-together` |
| `named-by-text` | `startsWith`/`contains` en vez de `equals` | `text-asked` |
| `handed-out-whole`, `walked-from-outside` | pasar la `List<X>` como parámetro | `collection-without-a-type` |
| `no-cloned-methods`, `no-repeated-statements` | cambiar nombres y literales | `same-shape-methods` |
| `unused-member` | un test que llama al miembro | `test-reaches-inside` (d), `test-without-a-claim` |
| todas las de presencia | un tipo envoltorio vacío | `state-without-behaviour` + `unused-member` + `middle-man` |

La última fila es la importante: las reglas de presencia piden un tipo, y un agente puede darlo vacío. Por eso
`state-without-behaviour` tiene que adoptarse antes o junto con las de §3.2.

## 5. Infraestructura que comparten

| pieza | qué es | la usan | estado hoy |
|---|---|---|---|
| Pisos con trinquete | un `Bookkeeping` nuevo: medida por módulo que solo sube, con banda de tolerancia | 3, 4 | existe `Ceilinged` (techos); no hay pisos |
| Techo por hallazgo congelado | una clave `Counted` que además lleva una medida que solo baja | 1, 5, 6, 9, 10 | las claves son presencia o ausencia |
| Reglas sobre el diff | rojo del cambio, que no se congela | 21, 22 | `quick` sabe qué archivos se tocaron, no qué líneas |
| Comentarios | `setAttributeComments(true)` para una regla | 14 | apagados a propósito (§3.1 de CERCO.md) |
| Reglas de proyecto en `quick` | veredicto con lo recordado en `Recall` | 5, 6, 9, 10, 13 | `Recall` solo alimenta la lectura (§13.2 del plan) |

- La segunda pieza es la de mejor relación: convierte hallazgos ya congelados en algo que no puede crecer, y sirve
  también para las reglas actuales con umbral (`reached-through`, `walked-from-outside`).
- Sin la quinta, las reglas de conceptos sin tipo solo frenan en el `Stop`, no tras cada edición. Es una decisión
  que ya estaba planteada y sin tomar.

## 6. Sondeadas y descartadas

| idea | cifras | por qué no |
|---|---|---|
| `ask-then-act` (`if (a.isX()) a.doY()`) | 1 / 0 / 1 / 3 / 1 | no rinde; `ask-then-tell` ya toma el caso con setter |
| `positional-data` (`parts[0]`, `parts[1]`) | 2 / 1 / 2 / 5 / 2 | no rinde |
| `unit-in-name` (`timeoutMs`) | 0 / 0 / 0 / 6 / 0 | no rinde; es un caso de `concept-as-primitive` |
| `named-by-number` (mismo literal en 3+ miembros) | 0 / 0 / 4 / 2 / 0 | no rinde |
| comentarios de pasos numerados | 0 / 0 / 0 / 1 / 0 | la firma no aparece; los comentarios sin número sí (idea 14) |
| `named-for-doing` (`*Manager`, `*Processor`) | 0 / 1 / 19 / 9 / 0 | el nombre no dice si hay modelo; `Visitor` y `Parser` son legítimos |
| `stateless-class` | sin supertipo 0 / 0 / 1 / 3 / 8 | la contiene `method-ignores-its-object`; con supertipo (14/42/153/29/77) son estrategias |
| `two-subjects-decided` (double dispatch) | 0 / 0 / 7 / 2 / 0 | pocos casos; sirve como lectura de `no-instanceof`, no como regla |

## 7. Preguntas abiertas para la síntesis

- **Umbrales**: todos salieron de una sola pasada. Los de 5, 6, 9 y 10 hay que fijarlos con una muestra que juzgue
  Fernando, como pide el protocolo del plan (§8.1).
- **Genéricos**: `int value` (139 firmas en emu) o `String text` (35 en cerco) ¿son ruido o son el concepto que más
  falta? La lista de exclusión es una decisión, no un dato.
- **cerco contra sí mismo**: 2, 7, 9 y 10 dan sus cifras más altas en el propio cerco. El autochequeo no tiene
  baseline, así que adoptarlas obliga a arreglar cerco primero. Es el costo real de las cuatro.
- **Precisión sin medir**: `same-part-of-two`, `same-edit-many-files` y `text-asked` no tienen muestra juzgada.
