# s1 — La técnica de los buenos programadores Smalltalk, leída como gramática de construcción

Segunda ronda (2026-12-06). La primera tomó como "código con modelo" proyectos Java que no lo son. Acá la referencia
es la literatura de técnica de la tradición Smalltalk: qué decisión resuelve cada técnica, qué mecanismo tiene que
existir y qué huella deja. Solo lectura del repo; nada se corrió.

## 0. Qué se leyó y qué no

Marcas de fuente, usadas en todo el archivo:

- **[L]** leído en esta sesión (texto completo del pasaje citado).
- **[R]** solo se leyó un resumen o la página del editor.
- **[M]** de memoria, sin releer la fuente: sirve de pista, no de cita.
- **[2]** segunda mano: lo dice otra fuente que sí se leyó.

| Fuente | Estado |
|---|---|
| Beck, *Smalltalk Best Practice Patterns* (SBPP, 1997). [PDF en freebooks de Ducasse](https://stephaneducasse.github.io/freebooks/BestSmalltalkPractices/Smalltalkbestpracticepatterns-BeckKent--1997--PrenticeHall--9780132852104.pdf) | **[L]** índice completo y las preguntas de todos los patrones; texto de Message, Choosing Message, Dispatched Interpretation, Double Dispatch, Mediating Protocol, Modifying Super, Delegation, Simple y Self Delegation, Pluggable Behavior, Method Object, Execute Around Method, Constructor Method, Query Method, Collecting Parameter, Variable State, Getting y Setting Method, Collection Accessor Method, Enumeration Method, Boolean Property Setting Method, Equality Method. El resto **[M]**. El libro dice "92 patrones", no 89 |
| Beck, *Kent Beck's Guide to Better Smalltalk* (1998, columnas de *Smalltalk Report*) | **[R]** para "It's Not Just the Case" (cap. 20, nov–dic 1993) y "Death to Case Statements" (cap. 22, ene 1994): solo el arranque en [Cambridge Core](https://www.cambridge.org/core/books/kent-becks-guide-to-better-smalltalk/D849CEA80CF54A2D6DDC720A472E3650), el resto es de pago. "Helper Methods Avoid Unwanted Inheritance" (cap. 19) confirmado en el índice; contenido **[M]**. "To Accessor or Not to Accessor", "Instance-Specific Behavior", "Where Do Objects Come From?": **[M]**, títulos sin confirmar en el índice |
| Cook, "Interfaces and Specifications for the Smalltalk-80 Collection Classes", OOPSLA 1992, pp. 1–15 (DOI 10.1145/141936.141938 según BibSLEIGH; otro índice da 141937.141938) | **No se pudo leer** (404 en utexas, certificado rechazado en williams.edu, 403 en ACM). Va como **[2]** por Black, Schärli y Ducasse y **[M]** |
| Black, Schärli, Ducasse, "Applying Traits to the Smalltalk Collection Classes", OOPSLA 2003. [PDF](https://www.cs.tufts.edu/~nr/cs257/archive/andrew-black/refactoringsACM.pdf) | **[L]** resumen, §6 (problemas de la jerarquía), §7.3 (medidas), trabajo relacionado |
| Ingalls, "Design Principles Behind Smalltalk", *Byte*, ago 1981. [Texto](https://www.cs.virginia.edu/~evans/cs655/readings/smalltalk.html) | **[L]** los enunciados de los principios (por extracto de la página) |
| Goldberg y Robson (Blue Book); Wirfs-Brock (*Designing Object-Oriented Software* 1990, *Object Design* 2002); Beck y Cunningham (CRC, OOPSLA 1989); Woolf ("Null Object", PLoP 3); Alpert, Brown y Woolf (*Design Patterns Smalltalk Companion*); Cunningham (CHECKS, Whole Value); Lalonde y Pugh; *Pharo by Example*; *Deep into Pharo* | **[M]** todo. No se abrió ninguna en esta sesión |

Consecuencia: lo de SBPP y lo de Black et al. se puede citar; lo demás hay que releerlo antes de ponerlo en una
ficha de regla.

## 1. La tesis de la tradición, en cuatro frases

1. **El mensaje es la única estructura de control.** Beck, Message [L]: "A message says 'execute this routine over
   here or that routine over there, I don't really care'"; Smalltalk hizo de los mensajes "the sole control
   structure in the system". El condicional explícito es el residuo, no la norma.
2. **La decisión de diseño es repartir responsabilidad; codificar es secundario.** Dispatched Interpretation [L]:
   "How you distribute responsibility among objects is the critical decision, encoding is a distant second. For the
   most part, in well factored programs, only a single object is interested in a piece of information."
3. **Un programa especifica comportamiento, no representación.** Ingalls [L], Polymorphism: "A program should
   specify only the behavior of objects, not their representation"; Modularity: "No component in a complex system
   should depend on the internal details of any other component"; Factoring: "Each independent component in a
   system would appear in only one place."
4. **Herencia es un mecanismo de implementación; la conformidad a un protocolo es otra relación.** Cook [2]: en las
   colecciones de Smalltalk-80 hay "a wide divergence between the inheritance mechanism used to build the hierarchy
   and the conformance relationship between the interfaces" (Black et al. [L]).

Lo que esto le da a cerco: casi todas las prohibiciones actuales (`no-switch`, `no-instanceof`, `handed-out-whole`,
`absence-as-state`…) son el **negativo** de un patrón de Beck. La gramática de abajo escribe el positivo: qué tiene
que existir cuando se da la condición.

## 2. Las técnicas, agrupadas por la decisión que resuelven

Cada entrada: intención, condición en que aparece, mecanismo en Smalltalk, y si la intención es universal (**U**) o
el mecanismo es propio de Smalltalk (**S**). La huella verificable está en la gramática (§4), con el mismo nombre.

### 2.1 Variación: elegir entre alternativas

- **Choosing Message** [L]. Pregunta: "How do you execute one of several alternatives?". Respuesta: "Send a message
  to one of several different kinds of objects, each of which executes one alternative." Condición de disparo, en
  palabras de Beck: "When you can see the same logic repeated in several places, it is time to find a way to
  represent the alternatives as objects and invoke them with a choosing message." Dos daños del condicional: no se
  agrega una variante sin tocar la lógica, y "such logic tends to propagate". El caso del principiante es
  `(anEntry isKindOf: Film) ifTrue: [...]`: ya tiene las clases y sigue preguntando. **U**.
- **True y False como clases** (Blue Book [M]; citado en SBPP [L]): `ifTrue:ifFalse:` es un mensaje implementado
  dos veces. Intención **U** (la variante más chica posible también es un objeto); mecanismo **S** (en Java el
  booleano no es extensible, por eso la intención se traslada a "dos objetos con el mismo protocolo").
- **"It's Not Just the Case" / "Death to Case Statements"** [R]. Lo leído: los case statements son "an inappropriate
  holdover from procedural thinking", reemplazados por el envío polimórfico; el disparador de la columna fueron
  discusiones sobre case e `isKindOf:`; la versión sin case es más mantenible, flexible, legible y rápida. **U**.
- **Dispatched Interpretation** [L]. "How can two objects cooperate when one wishes to conceal its representation?"
  El dueño de la información no la entrega: recibe un intérprete y le manda mensajes de un protocolo. Ejemplo de
  Beck: `Shape>>sendCommandsTo: anObject`, que reemplaza `commandAt:` + `argumentsAt:` + un case sobre símbolos en
  cada cliente. Es el Visitor reducido a su intención: **el que conoce la estructura es el que la recorre**. **U**.
- **Double Dispatch** [L]. "How can you code a computation that has many cases, the cross product of two families of
  classes?" Mecanismo: "adding a layer of messages that get both objects involved"; el receptor manda al argumento
  un mensaje con su propia clase en el selector (`addInteger:`, `addFloat:`) y a sí mismo de argumento. Beck lo
  presenta como remedio a un compromiso de ingeniería (despacho simple) y admite el costo: más métodos. Aparece
  "ninety-nine percent of the time" **no**: es un patrón raro. **U** la intención; la forma de selector con el
  nombre de la clase es convención.
- **Null Object** (Woolf [M]). La ausencia es una variante más: un objeto que cumple el protocolo sin hacer nada. En
  Smalltalk hay un atajo **S**: `nil` es instancia de `UndefinedObject`, una clase que se puede extender, y
  `detect:ifNone:` / `at:ifAbsent:` resuelven la ausencia con un bloque que pasa el cliente. Intención **U**: la
  ausencia se decide una vez, donde nace, no en cada uso.
- **Pluggable Behavior, Pluggable Selector, Pluggable Block** [L]. "How do you parameterize the behavior of an
  object?" El modelo normal es clase distinta = lógica distinta, y "this model works for 90 percent of the objects
  you will create". Los pluggables son la excepción cuando una familia de clases de un solo método no paga su
  costo. Beck da los criterios: cuánta flexibilidad, **cuántos métodos varían** dinámicamente, cuán difícil es de
  seguir. Si varían dos o más métodos juntos, es una clase. Pluggable Selector (`perform:`) es **S**; Pluggable
  Block es una lambda en un campo, **U**.
- **Instance-Specific Behavior** [M]: mismo problema en dos columnas; conclusión recordada: preferir State/Strategy
  explícito a cambiar la clase de una instancia, porque el código tiene que poder entenderse estáticamente (SBPP
  [L] lo dice así: no se le puede cambiar la clase a un objeto "without completely ruining the ability to understand
  the code statically").

### 2.2 Estado y representación

- **Common State vs Variable State** [L]. El estado que todas las instancias tienen se declara como variable de
  instancia. Variable State (un `Dictionary` de propiedades) viene con advertencia: "This is not a pattern you
  should use often, if ever." Síntoma textual: "classes declare a single instance variable that holds a Dictionary
  mapping of Strings or Symbols (the names of variables) to Objects… all of their Dictionaries have the same keys."
  Razón: las herramientas no pueden seguir referencias. **U**.
- **Direct / Indirect Variable Access; Getting Method; Setting Method** [L]. La regla que importa: "make them
  private at first. I cannot stress this enough"; un Getting Method bien usado se manda siempre a `self`. Y:
  "Setting Methods should be even more private. It is one thing for another object to tear out your state, it is
  quite another for it to bash in a new state." Intención **U**. Matiz **S**: en Smalltalk las variables ya son
  privadas y no hay métodos privados (solo la categoría `private`); en Java la privacidad se puede exigir.
  "To Accessor or Not to Accessor" [M] es la misma discusión: el accesor público convierte representación en
  protocolo.
- **Query Method** [L]. "How do you represent testing a property of an object?" No devolver el valor que representa
  el estado (`#on`/`#off`) para que el cliente lo compare: "A maintenance programmer who innocently decides to
  change the Symbols to #On and #Off will break the client. It is far easier to maintain a relationship based
  solely on messages." Devolver Boolean, nombre `isX`. Y el paso siguiente (ejemplo `WallPlate>>update`): si el
  cliente pregunta para después mandar, el mensaje tenía que ir al dueño. **U**.
- **Boolean Property Setting Method** [L]. No `on: aBoolean`: dos métodos, uno por estado. Razones: el setter
  booleano "exposes the representation of the status", y "it is hard to answer simple questions like 'who turns on
  the switch?'". **U**.
- **Collection Accessor Method / Enumeration Method** [L]. Publicar la colección abre la implementación y rompe
  invariantes: el ejemplo es `Department` con `totalSalary` cacheado, "What happens if client code deletes an
  employee without notifying the department?". Mecanismo: métodos con nombre de dominio que delegan en la colección
  (`addEmployee:`, `removeEmployee:`) y, para recorrer, "a method that executes a Block for each element"
  (`employeesDo:`). **U**.
- **Equality Method + Hashing Method** [L/M]. Se redefinen juntos; en VisualWorks 2 `=` se manda 1363 veces y se
  implementa 57: la igualdad propia es de pocos objetos (los de valor). **U**.
- **Constant Method, Default Value Method, Lazy / Explicit Initialization** [M]. El valor constante o por defecto
  vive detrás de un mensaje de la clase que lo usa (`defaultCount`), lo que además da el gancho para que una
  subclase lo cambie sin `super` (ver Modifying Super). Intención **U**: la constante tiene un solo dueño.
- **"Where Do Objects Come From?"** [M] y **Whole Value** (Cunningham, CHECKS [M]). Los objetos que el análisis no
  ve aparecen en el código: variables que viajan juntas, un primitivo con unidad o formato, un método que no cabe
  (Method Object), una colección con reglas. Mecanismo **S** que lo abarata: se puede agregar comportamiento a
  `Integer` o `String` (class extension) y `3 @ 4` crea un `Point`. En Java no se puede extender `String`, así que
  la misma intención **exige** una clase de valor envolvente; su ausencia es el `Util` estático.

### 2.3 Creación

- **Constructor Method** [L]. La primera pregunta sobre una clase es "What does it take to create an instance?".
  `Point new x: 0; y: 0` obliga a leer usos para saberlo. Mecanismo: un método de creación por cada forma válida,
  con todos los parámetros. **U**. **Constructor Parameter Method** [M] (`setX:y:`, un único mensaje que pone todo)
  es **S**: existe porque el lado clase no toca las variables de la instancia; en Java es el constructor.
- **Conversion: Converter Method / Converter Constructor Method** [L el segundo; M el primero]. `asX` en el origen solo cuando origen y
  destino comparten protocolo; si no, la conversión es un constructor en el destino (`Date fromString:`), para no
  llenar el origen de protocolo ajeno. **U** la regla "la conversión vive en uno de los dos extremos, nunca en un
  tercero".
- **Creación polimórfica** (Blue Book [M]). En Smalltalk la clase es un objeto y `new` es un mensaje: quien recibe
  una clase puede crear sin condicional. **S**. En Java los estáticos no despachan: cuando la creación varía, la
  fábrica tiene que ser un objeto.

### 2.4 Métodos

- **Composed Method** [M en el detalle; pregunta L]. "How do you divide a program into methods?": un método hace una
  tarea identificable y todas sus operaciones están al mismo nivel de abstracción; salen métodos de pocas líneas.
  **U**. Es además la condición de las demás técnicas: sin métodos chicos no hay nada que sobrescribir.
- **Method Object** [L]. "How do you code a method where many lines of code share many arguments and temporary
  variables?" Composed Method no sirve: "any piece of the method you break off requires six or eight parameters."
  Mecanismo: una clase con el nombre del método, variables de instancia para receptor, argumentos y temporales, y
  un método `compute`. **U**.
- **Execute Around Method** [L]. "How do you represent pairs of actions that have to be taken together?" No
  publicar los dos mensajes: un método que toma un bloque (`xDuring:`) y hace abrir, bloque, cerrar. **U**.
- **Collecting Parameter** [L]. Resultado que arman varios métodos: se pasa el colector como parámetro. Beck
  descarta la alternativa de una variable de instancia válida "only while the methods are executing, not for the
  lifetime of the object". **U**.
- **Intention Revealing Selector / Message** [M]. El selector dice qué, no cómo (`includes:`, no
  `linearSearchFor:`). **U**. **Reversing Method**, **Comparing Method** (`<=` en el objeto: el orden es suyo),
  **Debug Printing Method** (`printOn:`): **U**, menores.

### 2.5 Compartir implementación

- **Super, Extending Super, Modifying Super** [L]. Extender (`super initialize` y agregar) está bien. Modificar es
  acople fuerte: "we are assuming that the superclass is doing something we need to change"; la salida es
  "refactoring methods with Composed Method so you can use pure overriding" (el ejemplo `IntegerAdder` /
  `FloatAdder` termina en `defaultSum`). Es la misma idea de **"Helper Methods Avoid Unwanted Inheritance"** [M]:
  el método grande obliga a la subclase a copiarlo entero para cambiar una línea. **U**.
- **Delegation, Simple Delegation, Self Delegation** [L]. "How does an object share implementation without
  inheritance?" La herencia tiene "potentially staggering long-term costs": el código de una subclase está escrito
  "in the context of every variable and method in every superclass". Respuesta: "Pass part of its work on to
  another object." Self Delegation: cuando el delegado necesita al delegador, se lo pasa como parámetro extra
  (`for: self`) en vez de una referencia de vuelta, para que un delegado sirva a varios. **U**.
- **Mediating Protocol** [L]. "How do you code the interaction between two objects that need to remain
  independent?" Mientras nadie se reemplaza, el diálogo crece ad hoc; cuando uno de los dos va a tener reemplazo,
  hay que poder contestar "Exactly what messages flow between these two objects?" y hacer de esa lista un
  vocabulario coherente. En Java eso tiene nombre: una `interface`. **U**.
- **Cook 1992** [2][M] y **Black, Schärli, Ducasse 2003** [L]. Hallazgo: la jerarquía de colecciones maximiza
  reutilización a costa de la clasificación; "Dictionary is a subclass of Set because it shares much of the same
  implementation, even though it presents a very different interface". Costos medidos en Squeak: métodos
  implementados "demasiado arriba" para poder compartirlos; "15 messages are explicitly disabled in subclasses
  (typically by defining them as `self shouldNotImplement`)" y "the other 40 methods that are implicitly disabled
  because they directly or indirectly call explicitly disabled methods"; con traits, ~10 % menos de métodos. Regla
  **U** que sale: un subtipo cumple entero el protocolo de su supertipo; lo que se comparte sin conformidad va por
  delegación o por trait. Mecanismo **S**: en Smalltalk el protocolo es implícito (por eso Cook tuvo que
  extraerlo); en Java la `interface` lo declara, y un trait sin estado es una interfaz con métodos `default`
  apoyados en métodos abstractos.
- **`subclassResponsibility`** (Blue Book [M]): la superclase declara lo que promete y no implementa. En Java es
  `abstract`; un cuerpo que tira o un cuerpo vacío en su lugar es la forma degradada.

### 2.6 Colecciones

- **Do, Collect, Select/Reject, Detect, Inject:into:** [L preguntas; M detalle]. La iteración es un mensaje a la
  colección con un bloque; el cliente no maneja índices ni terminación. `detect:ifNone:` resuelve la ausencia sin
  `nil`. **IsEmpty**, **Includes:** preguntan por intención en vez de comparar tamaño o recorrer. **U**; el
  equivalente Java es stream o método con lambda, y lo que importa es **quién** recorre (el dueño).
- **Duplicate Removing Set, Lookup Cache, Temporarily Sorted Collection** [M]: modismos de uso, sin huella de
  diseño.

### 2.7 Responsabilidades (Wirfs-Brock; Beck y Cunningham)

- **CRC** [M]: una clase se define por responsabilidades (verbos) y colaboradores; si la tarjeta solo lista datos,
  no es una clase. **U**.
- **Role stereotypes** (*Object Design* [M]): information holder, structurer, service provider, coordinator,
  controller, interfacer. Un objeto con más de un rol fuerte es candidato a partirse; un diseño donde todos son
  information holders más un controller es procedural con otro nombre. **U**.
- **Control style** [M]: centralizado, delegado, disperso. La recomendación es el delegado: el que coordina decide
  poco y cada colaborador decide lo suyo. **U**.
- **Contratos** [M]: las responsabilidades que un servidor ofrece a un grupo de clientes forman un contrato; una
  clase tiene pocos. Es el Mediating Protocol de Beck visto desde el diseño. **U**.

## 3. Intención universal y mecanismo de Smalltalk

| Intención (vale en Java) | Mecanismo en Smalltalk | Qué pasa en Java |
|---|---|---|
| La alternativa es un objeto | Todo condicional es mensaje; `True`/`False` son clases | `if` es sintaxis: hay que distinguir el condicional que decide sobre un valor propio del que decide sobre la clase o el estado de otro |
| El comportamiento va donde está el dato | Class extension: se agregan métodos a `Integer`, `String`, `Object`, `UndefinedObject` | No se puede: hace falta un tipo de valor propio. El `static` utilitario es el síntoma |
| La ausencia es un caso | `nil` es un objeto extensible; bloques `ifNone:` / `ifAbsent:` | `null` no recibe mensajes: Null Object explícito, u `Optional` usado como protocolo y no como `isPresent` + `get` |
| Protocolo separado de implementación | Protocolo implícito, sin tipos; Cook lo extrae a mano | `interface` lo declara: la separación es exigible |
| Reutilizar sin subtipar | Delegación; traits (Pharo) | Delegación; interfaz con `default` sin estado |
| Estado privado | Variables siempre privadas; métodos todos públicos, privacidad por convención | Al revés: la privacidad de métodos es exigible, la de campos hay que pedirla |
| Creación que varía | La clase es un objeto, `new` despacha | `static` no despacha: fábrica como objeto |
| Variación por instancia | `perform:`, bloques | Lambda en un campo (Pluggable Block); Pluggable Selector sería reflexión: no trasladar |
| Par de acciones inseparables | Bloque como argumento (`during:`) | Lambda como argumento o try-with-resources |
| Visitor / producto cruzado | Double Dispatch con selectores por clase | Igual; el nombre del método secundario lleva la clase o se sobrecarga por tipo de parámetro |

No se trasladan: `doesNotUnderstand:`, `become:`, cambiar la clase de una instancia, `isKindOf:` / `respondsTo:`
(Beck los trata como recurso de principiante), y la costumbre de poner `isString` / `isSymbol` en `Object`, que es
un compromiso de la imagen y no un modelo a copiar.

## 4. Gramática candidata

Forma: **condición → mecanismo que tiene que existir → huella verificable**. "Ausencia" es lo que se ve cuando
falta. La columna cerco dice qué regla ya cubre el negativo (ids de `r1`); "nuevo" es que hoy no hay nada. La huella
está pensada para el motor actual (sintaxis más el índice `Project`, sin symbol solver).

### 4.1 Variación

| # | Condición | Mecanismo | Huella verificable | Ausencia | cerco hoy | Fuente |
|---|---|---|---|---|---|---|
| G01 | Una decisión depende de qué clase de cosa es un objeto | Choosing Message | El tipo común declara el método; 2+ subtipos lo implementan con cuerpos distintos; el llamador no ramifica | `instanceof`, type code, `switch` sobre el tipo | `no-instanceof`, `no-type-code`, `no-switch`, `enum-decided-*` (negativo). Presencia: nuevo | SBPP [L] |
| G02 | Existe una familia (tipo del proyecto con 2+ subtipos) | La familia tiene al menos un Choosing Message | Al menos un método abstracto del supertipo que los subtipos implementan y que alguien manda a través del supertipo | Jerarquía decorativa: subtipos que solo difieren en datos o en nombre, y la decisión se toma afuera | `hierarchy-asked-from-outside` (candidata). Presencia: nuevo | SBPP [L] |
| G03 | La misma condición sobre el mismo estado aparece en 2+ métodos | Las alternativas son objetos (State / Strategy) guardados en un campo | Campo cuyo tipo es una familia del proyecto; los métodos que antes ramificaban ahora le reenvían | Campo flag o enum testeado en varios métodos | `state-asked-across-methods`, `condition-repeated` | SBPP [L]; "Not Just the Case" [R] |
| G04 | Algo puede faltar y 2+ lugares tienen que decidir qué hacer | Null Object, o la ausencia se resuelve donde nace con un bloque (`detect:ifNone:`) | Familia con una variante vacía que cumple el protocolo; o método de búsqueda que recibe la alternativa como parámetro | `== null` repetido, `return null`, `Optional.isPresent()` + `get()` | `absence-as-state`, `no-null-return`. Presencia: nuevo | Woolf [M]; SBPP [L] |
| G05 | Un objeto tiene estructura interna que 2+ clientes necesitan interpretar | Dispatched Interpretation | El dueño tiene un método que recibe un protocolo (interfaz con 2+ implementaciones) y su cuerpo solo le manda mensajes con sus partes | Getters de representación más recorrido y ramificación en cada cliente | `walked-from-outside`, `data-without-behaviour`, reglas de forma del visitor | SBPP [L] |
| G06 | El resultado depende de la clase de dos objetos | Double Dispatch | En la familia A, `op(B b)` con cuerpo `b.opDesdeA(this)`; la familia B declara un método secundario por variante de A | `instanceof` sobre el argumento, `Map<Class, …>`, ramas anidadas | `no-instanceof`, `no-type-keyed-map`. Presencia: nuevo (contar métodos secundarios contra variantes) | SBPP [L] |
| G07 | Varía un solo método, por instancia, y una clase por variante no paga | Pluggable Block | Un campo `final` de tipo función puesto en la creación; **uno** por clase | Dos o más campos función que varían juntos (falta la clase); `Map<clave, función>` | `dispatch-by-key` (candidata). Límite "2+ campos función": nuevo | SBPP [L] |

### 4.2 Estado y representación

| # | Condición | Mecanismo | Huella verificable | Ausencia | cerco hoy | Fuente |
|---|---|---|---|---|---|---|
| G08 | Todas las instancias tienen el mismo estado | Common State | Campos declarados con nombre de rol | `Map<String, Object>` leído con claves literales fijas ("all of their Dictionaries have the same keys") | nuevo (`maps-keyed-alike` es otro caso) | SBPP [L] |
| G09 | Otro objeto necesita que algo cambie | Un mensaje con nombre de dominio; el Setting Method queda privado | Ningún setter desnudo no privado en tipos con comportamiento; los mutadores no privados tienen verbo | `setX` público llamado desde afuera | `set-from-outside` (candidata), `property-shuffle`, `ask-then-tell` | SBPP [L] |
| G10 | Una propiedad tiene dos estados | Boolean Property Setting Method | Par de métodos sin argumento que asignan `true` y `false` al mismo campo | `setX(boolean)` con literal en la llamada | `flag-driven-from-outside`, `flag-argument` | SBPP [L] |
| G11 | Un cliente necesita saber algo del estado | Query Method que devuelve boolean | `isX()` / `hasX()`; ningún método no privado devuelve el enum o texto de estado que afuera se compara | `x.status() == ON` en 2+ lugares | `enum-decided-outside`, `named-by-text` | SBPP [L] |
| G12 | Un objeto guarda una colección | Collection Accessor Method | Por cada campo colección: cero métodos que la entregan cruda y al menos un método con verbo de dominio que agrega o quita | Getter de la colección; `x.items().add(…)` | `handed-out-whole` (negativo). Presencia del verbo: nuevo | SBPP [L] |
| G13 | Los clientes recorren esa colección | Enumeration Method | Método del dueño que recibe un bloque (`forEachEmployee(Consumer)`) o responde la pregunta entera (`totalSalary()`) | Bucle con acumulador o búsqueda sobre lo que entregó un getter, en otro tipo | `walked-from-outside` | SBPP [L] |
| G14 | Dos objetos distintos pueden representar lo mismo | Equality Method + Hashing Method, juntos y solo en objetos de valor | `equals` si y solo si `hashCode`; el tipo es inmutable | Uno sin el otro; `equals` en un tipo con setters | nuevo (trivial) | SBPP [L] |
| G15 | Un primitivo o texto lleva unidad, formato o regla; o 3+ datos viajan juntos | Whole Value: clase de valor con comportamiento | Tipo chico inmutable con al menos un método que no es accesor, usado en firmas donde antes iba el primitivo | El mismo nombre de parámetro primitivo en N firmas; `Util` estático que opera sobre `String`/`int` | `kept-together`, `no-static-method`, `no-utility-class`. Presencia: nuevo | Beck [M]; Cunningham [M] |
| G16 | Una clase tiene una constante o un valor por defecto | Constant Method / Default Value Method: un solo dueño | La constante es privada de la clase que la usa, o está detrás de un método | Constante pública leída desde varios tipos | `no-constant-holder` | SBPP [M] |
| G17 | Existe una clase | Tiene responsabilidades (CRC) | Al menos un método que no es constructor, accesor, `equals`/`hashCode`/`toString` | Clase de solo datos con la lógica en otra | `data-without-behaviour` (por uso). Presencia por tipo: nuevo | CRC [M]; Wirfs-Brock [M] |

### 4.3 Creación

| # | Condición | Mecanismo | Huella verificable | Ausencia | cerco hoy | Fuente |
|---|---|---|---|---|---|---|
| G18 | Se crea un objeto | Constructor Method: nace completo | Los campos requeridos se asignan en el constructor o la fábrica y son `final` | `new X()` seguido de 2+ setters; campos no `final` asignados fuera del constructor | `set-from-outside` (candidata) | SBPP [L] |
| G19 | Hay que pasar de un tipo a otro | La conversión vive en el destino (Converter Constructor Method) o en el origen si comparten protocolo | Fábrica `from`/`of` en el tipo destino, o método `asX`/`toX` en el origen | Tercer tipo `XMapper` / `XConverter` / `XUtil` con getters de un lado y setters del otro | `no-utility-class` (por nombre). Forma: nuevo | SBPP [L] |
| G20 | La clase a crear depende de un dato o de otra clase | La fábrica es un objeto (o un Choosing Message que crea) | Método de instancia que devuelve un tipo de familia, implementado en 2+ subtipos | `static` con `switch` o cadena de `if` que hace `new` de distintas clases | `no-switch`, `no-conditional-chain` | Blue Book [M] |

### 4.4 Métodos

| # | Condición | Mecanismo | Huella verificable | Ausencia | cerco hoy | Fuente |
|---|---|---|---|---|---|---|
| G21 | Siempre | Composed Method | Métodos cortos; en un método no conviven envíos a `this` de alto nivel con manipulación de índices o caracteres | Método largo; bloques separados por comentarios | `method-length` (techo 40, alto para esta tradición) | SBPP [M] |
| G22 | Un método largo cuyas partes comparten muchos temporales y argumentos | Method Object | Clase cuyo constructor recibe receptor y argumentos, con un método público y auxiliares privados sin parámetros | 3+ métodos privados de una clase que se pasan los mismos 3+ parámetros en cadena | nuevo | SBPP [L] |
| G23 | Dos acciones tienen que ir siempre juntas | Execute Around Method | Método que recibe un bloque y hace antes / bloque / después (con `finally`) | Par `open`/`close`, `begin`/`end`, `push`/`pop` no privado, llamado en pareja desde afuera | `borrowed-mode`, `said-in-two-calls` (candidata) | SBPP [L] |
| G24 | Varios métodos arman un mismo resultado | Collecting Parameter | Métodos privados que reciben el colector y le agregan | Campo que solo vale durante una operación (se llena al entrar y se vacía al salir) | nuevo ("temporary field") | SBPP [L] |
| G25 | Los objetos tienen un orden propio | Comparing Method | El tipo implementa `Comparable` | El mismo `Comparator` con getters escrito en 2+ lugares | `condition-repeated` (parecido) | SBPP [M] |
| G26 | Se nombra un método | Intention Revealing Selector | El nombre no dice estructura ni algoritmo | Selector con `List`, `Map`, `Array`, `Loop`, `ByIndex` | `kept-by-index` (parcial). Débil | SBPP [M] |

### 4.5 Compartir implementación y protocolos

| # | Condición | Mecanismo | Huella verificable | Ausencia | cerco hoy | Fuente |
|---|---|---|---|---|---|---|
| G27 | Una subclase cambia parte de lo que hace el padre | Sobrescritura pura de un método chico (gancho) | El padre tiene un método que llama a métodos chicos sobrescribibles; el hijo sobrescribe solo esos | Override que repite el cuerpo del padre con una diferencia; `super.m()` seguido de deshacer lo que hizo | `no-cloned-methods` (no mira padre-hijo). Nuevo | SBPP [L]; "Helper Methods" [M] |
| G28 | La superclase promete algo que no puede implementar | `subclassResponsibility` | Método `abstract` | Cuerpo que tira, o vacío, en el padre | `overridden-to-nothing` (candidata, lado hijo) | Blue Book [M] |
| G29 | Un tipo extiende a otro | Conformidad: cumple entero el protocolo heredado | Ningún método heredado cancelado | `throw new UnsupportedOperationException` u override vacío (el `shouldNotImplement` de Java) | `overridden-to-nothing` (candidata) | Cook [2]; Black et al. [L] |
| G30 | Dos clases comparten implementación y no protocolo | Delegation | Campo más reenvío; ninguna clase concreta extiende a otra concreta solo para reutilizar | Subclase que usa pocos métodos del padre y cancela o ignora el resto | `middle-man` (lo contrario). Nuevo | SBPP [L]; Black et al. [L] |
| G31 | El delegado necesita al que delega | Self Delegation | El delegador se pasa como argumento (`this`) en el reenvío | Referencia de vuelta guardada en el delegado y actualizada a mano | `visitor-handed-parts` (familia cercana). Nuevo | SBPP [L] |
| G32 | Dos objetos colaboran y uno puede ser reemplazado | Mediating Protocol | Entre los dos hay una interfaz; el campo o parámetro está tipado por ella | Campo tipado por una clase concreta que tiene 2+ variantes o vive en otro paquete | `unpromised-member` (con sello). Nuevo sin sello | SBPP [L] |
| G33 | Clases no emparentadas necesitan los mismos métodos | Trait | Interfaz con métodos `default` que solo usan métodos abstractos de la misma interfaz | El mismo método copiado en 2+ clases | `no-cloned-methods` | Black et al. [L] |

### 4.6 Control y colaboración

| # | Condición | Mecanismo | Huella verificable | Ausencia | cerco hoy | Fuente |
|---|---|---|---|---|---|---|
| G34 | Una operación involucra a varios objetos | Control delegado | El coordinador manda y no pregunta: sus métodos tienen pocas lecturas de otros tipos por cada mensaje que mandan | Un tipo que lee de 3+ tipos del proyecto y decide por todos | `data-without-behaviour`, `unpacked-at-the-call` (candidata). Proporción: nuevo | Wirfs-Brock [M] |
| G35 | Un objeto cambia y otros tienen que enterarse | Dependencia (`changed:` / `update:`): el que cambia avisa, sin conocer a quién | El aviso sale dentro del mutador; el modelo no nombra a sus observadores concretos | El llamador cambia y después avisa | `notified-by-caller`, `told-one-by-one` (candidata) | Blue Book [M] |
| G36 | Un tipo habla con el exterior (archivo, red, consola) | Rol interfacer separado | Los tipos con lógica de dominio no importan E/S | Un mismo tipo con campos de dominio y `java.io` / `java.sql` | nuevo (por imports) | Wirfs-Brock [M] |

## 5. Qué da más por menos

Ordenado por lo que cuesta con el motor actual y lo que separa a un diseño con objetos de uno sin ellos:

1. **G17** (toda clase tiene comportamiento) y **G02** (toda familia tiene un Choosing Message): chequeos de
   presencia puros, por tipo, sin umbral discutible. Son la forma mínima de "tiene que existir".
2. **G12 + G13** (campo colección ⇒ verbo de dominio y recorrido propio): convierte `handed-out-whole` en
   obligación; Beck da el criterio textual.
3. **G29 + G28** (nada heredado se cancela; lo prometido es `abstract`): es Cook hecho regla, y la candidata
   `overridden-to-nothing` ya lo mide.
4. **G22** y **G24** (Method Object, Collecting Parameter): las dos tienen una ausencia sintáctica nítida
   (parámetros que viajan en cadena; campo que vive una operación) y hoy no hay nada.
5. **G27** (override que copia al padre): duplicación padre-hijo, que `no-cloned-methods` no mira.
6. **G07** (a lo sumo un campo función por clase): frena el rodeo previsible a `no-switch`, que es reemplazar
   clases por lambdas.
7. **G08** (estado en mapa de propiedades): Beck describe el síntoma exacto.

## 6. Límites y preguntas abiertas

- **Cook 1992 no se leyó.** Lo que se afirma de él sale de Black et al. y de memoria. Antes de escribir una ficha
  de G29, conseguir el PDF (DOI 10.1145/141936.141938).
- **Las columnas de Beck no se leyeron**: solo el arranque de dos. Lo atribuido a "Instance-Specific Behavior",
  "To Accessor or Not to Accessor", "Helper Methods…" y "Where Do Objects Come From?" es recuerdo. SBPP repite casi
  todo ese material y sí se leyó; las fichas pueden citar SBPP.
- **Wirfs-Brock, Blue Book, Pharo, Woolf, Cunningham: todo [M].** G34–G36 son las entradas más flojas de fuente y
  también las menos sintácticas.
- **Beck escribe para un lenguaje sin tipos estáticos y sin métodos privados.** Getting/Setting Method "privados"
  son convención allá y exigibles acá; al revés, class extension no existe acá. §3 es el filtro; G15 y G19 son
  donde más pesa.
- **Varios patrones tienen dosis.** Double Dispatch es raro ("ninety-nine percent of the time this causes you no
  trouble"), Pluggable Behavior es para el 10 %, Variable State "not often, if ever". Una regla de presencia sobre
  G06 o G07 solo tiene sentido condicionada (se da la condición ⇒ existe el mecanismo), nunca como cuota.
- **Lo no verificable por sintaxis**: Composed Method "un nivel de abstracción", Intention Revealing Selector, los
  role stereotypes. Quedan como criterio de revisión, no de gate.
- **Umbral de `method-length`**: la tradición trabaja con métodos de pocas líneas; no se buscó una medida publicada
  de largo de método en imágenes Smalltalk. Hace falta antes de proponer bajar el techo de 40.
- **G02 puede chocar con sealed + records**: una familia de records sin métodos es legítima para pattern matching
  en Java moderno; cerco ya tomó postura con `no-switch`, pero la regla de presencia la vuelve explícita.
