# cerco: gramática de construcción OOP (de Smalltalk a Java, por intención)

> **Fecha**: 2026-12-06. **Base**: cerco 0.35.0. **Qué es**: documento de análisis, no plan de implementación.
> **Insumos**: `cerco-reglas-oop-s1-smalltalk-tecnica.md` (s1, G01–G36), `cerco-reglas-oop-s2-smalltalk-corpus.md`
> (s2, mediciones), `cerco-reglas-oop-r1-estado.md` (r1), `cerco-reglas-oop-analisis.md` (análisis PROVISIONAL).
> **Cifras**: todas salen de s2 (bolsa REFERENCIA; entre paréntesis DUDOSO cuando separa), de s1 o de r1. Una sola
> cuenta es mía y está marcada (P20). "Sin medir" quiere decir que s2 no tiene sonda para eso.
> No corrí Maven ni edité otro archivo.

## 0. En una página

1. **La gramática son 24 producciones** (P01–P24) con la forma *condición → mecanismo que tiene que existir → huella*.
   Salen de unir G01–G36 con las 12 filas de s2. Ocho no tienen cifra propia del corpus (P11, P12, P15, P16, P18, P19, P22, P24) y quedan "sin medir".
2. **El corpus tira abajo cuatro prohibiciones que el Java "limpio" suele dar por buenas** (§1.7): accessors
   triviales, setters llamados desde afuera, herencia desde clases concretas y métodos de puro reenvío son normales
   en el Smalltalk bueno. Lo que **no** aparece es otra cosa: decisión por tipo (0,4 % de los métodos), `^ nil`
   (1,6 por mil), clases de datos (2,0 %), métodos que no usan su receptor (3,4 %), métodos largos (p99 15
   sentencias) y el mismo discriminador repetido (1,3 % de las clases).
3. **Las medianas no separan, las colas sí** (s2 §3.1). Los umbrales de §3 cortan la cola (p95–p99 de REFERENCIA);
   ninguno persigue un promedio ni impone una cuota de patrones.
4. **Java pierde tres mecanismos y la traducción tiene que decir con qué se reemplazan** (§2.1): extensión de clases
   ajenas (3,5 % de los métodos del corpus), bloques con retorno no local y con captura escribible, y la clase como
   objeto que despacha `new`. Donde faltan, la intención pide un tipo propio, un método más en el dueño o código
   generado; el `static` utilitario, el arreglo de un elemento y el `switch` de fábrica son las formas que se parecen
   y no la conservan.
5. **cerco contradice la gramática en seis lugares** (§4.2). Los más pesados: `unpromised-member` exige una interfaz
   por clase cuando Beck la pide solo si hay reemplazo; `method-length` (40 líneas) queda muy por encima de la cola
   medida; `middle-man` / `pass-through` castigan el reenvío, que es 5,7 % + 8,9 % de los métodos buenos.
6. **Primer paso** (§5): cinco cosas, todas con fuente leída o cifra medida: techos recalibrados, el método usa su
   objeto + clase sin comportamiento, conformidad (nada heredado se cancela), ausencia con alternativa, y un espejo
   en `survey` con las definiciones de s2.

## 1. La gramática

Columnas: **Condición** (la decisión de diseño que la dispara); **Intención**; **Mecanismo** en Smalltalk;
**Cifra** de s2; **Huella** estructural verificable; **Ausencia** (cómo se ve cuando falta). Fuente: [L] texto
leído en s1, [M] de memoria, [2] segunda mano, [C] medido en el corpus. Entre corchetes, las entradas de s1 que
absorbe.

### 1.1 Variación

| # | Condición | Intención | Mecanismo Smalltalk | Cifra s2 | Huella | Ausencia | Fuente |
|---|---|---|---|---|---|---|---|
| **P01** Mensaje que elige [G01, G02] | Una decisión depende de qué variante de un concepto es el objeto; o existe una familia (2+ subtipos) | La alternativa es un objeto; agregar una variante no toca a quien la usa | Selector común redefinido en cada variante | 24,0 % de los métodos redefine un selector heredado; 45,8 % está en familias de 3+ implementadores; 52 redefiniciones por cada decisión por tipo (DUDOSO 27); decisión por tipo en 0,4 % de los métodos | El supertipo declara la operación; 2+ subtipos la implementan con cuerpos distintos; alguien la manda a través del supertipo; el llamador no ramifica | `instanceof`, código de tipo, `switch` sobre el tipo; jerarquía decorativa (subtipos que difieren en datos y la decisión se toma afuera) | SBPP [L]; [C] |
| **P02** Gancho en la raíz [G27, G28] | Una variante cambia un paso de lo que hace la raíz | Sobrescritura pura de un método chico; la raíz dice qué promete | `subclassResponsibility` o gancho con implementación por defecto; Extending Super sí, Modifying Super no | 6,1 % de las clases declara SR; SR por clase abstracta med 1, p75 3, p90 7; de las redefiniciones, 26,4 % implementa un SR, 15,9 % extiende con `super`, 57,7 % reemplaza; 5,9 % de métodos constantes y 0,9 % vacíos (ganchos) | La raíz tiene métodos chicos sobrescribibles (abstractos o con valor por defecto) y un método que los llama; el hijo sobrescribe solo esos | Override que repite el cuerpo del padre con una diferencia; cuerpo que tira en el padre en lugar de `abstract`; raíz con más de ~10 abstractos | SBPP [L]; Blue Book [M]; [C] |
| **P03** Alternativas guardadas [G03, G11] | La misma pregunta sobre el mismo estado aparece en varios métodos, o un cliente compara un valor de estado | Las alternativas son objetos en un campo (State / Strategy); hacia afuera, Query Method booleano | Variable de instancia cuyo valor es polimórfico; `isX` en vez de entregar `#on` / `#off` | Clases con el mismo discriminador en 3+ métodos: 1,3 % (4,2 %; Morphic 6,4 %); en 5+ métodos: 6 clases contra 14; comparación con símbolo literal 6,1 por mil métodos (25,7) | Campo cuyo tipo es una familia del proyecto; los métodos le reenvían. Ningún método no privado devuelve el enum o texto que afuera se compara | Campo flag o enum testeado en 3+ métodos; `x.status() == ON` en varios lugares | SBPP [L]; [C] |
| **P04** Ausencia con alternativa [G04] | Una consulta puede no tener respuesta | La ausencia se decide una vez, donde nace; no viaja como valor especial | El llamador pasa la alternativa como bloque (`detect:ifNone:`, `at:ifAbsent:`); Null Object cuando 2+ clientes harían lo mismo | `ifAbsent:` / `ifNone:` / `ifEmpty:` / `ifPresent:` 66 por mil métodos contra `^ nil` 1,6 por mil (40 a 1); pruebas de nil 78 por mil (154; Morphic 184; Seaside núcleo 25) | Método de búsqueda que recibe la alternativa o devuelve algo que la acepta; o familia con una variante vacía que cumple el protocolo | `return null`, centinela (`-1`, `""`), `isPresent()` + `get()`, el mismo `== null` en varios métodos | SBPP [L] la pregunta, [M] el detalle; Woolf [M]; [C] |
| **P05** Interpretación despachada [G05] | Un objeto tiene estructura interna que 2+ clientes interpretan; árbol cerrado con varias operaciones | El que conoce la estructura es el que la recorre; el cliente aporta un intérprete | `sendCommandsTo:`; visitante: `accept:` por nodo y `visitX:` por operación | 353 definiciones `visitX:` y 19 clases visitantes (DUDOSO 19 y 2); presentes en AST, IR de Opal, Magritte, Seaside, Regex | El dueño tiene un método que recibe un protocolo (interfaz con 2+ implementaciones) y su cuerpo le manda mensajes con sus partes | Getters de representación más recorrido y ramificación en cada cliente | SBPP [L]; [C] |
| **P06** Despacho doble [G06] | El resultado depende de la variante de dos objetos | Los dos participan con un mensaje cada uno | Reenvío al argumento con `self` y la clase propia en el selector | 160 métodos, 1,1 % (0,2 %), todos de una sentencia; `class ==` contra literal 1,1 por mil. Beck: raro ("ninety-nine percent of the time" no hace falta) | En la familia A, `op(B b)` con cuerpo `b.opDesdeA(this)`; B declara un método secundario por variante de A | `instanceof` sobre el argumento, `Map<Class, …>`, ramas anidadas | SBPP [L]; [C] |
| **P07** Comportamiento enchufable [G07] | Varía **un** paso, por instancia, y una clase por variante no paga | Parametrizar con un bloque, no con una subclase | Pluggable Block en una variable o como argumento | 7,0 % de los métodos recibe un bloque (2,4 %); 8,6 % de las variables guarda comportamiento; 14,5 % de los bloques literales es comportamiento y no control (8,1 %). Beck: el modelo normal (clase distinta, lógica distinta) cubre el 90 % | Un campo `final` de tipo función puesto en la creación, o un parámetro función | 2+ campos función que varían juntos (falta la clase); `Map<clave, función>`; subclase solo para cambiar un paso | SBPP [L]; [C] |

### 1.2 Estado y representación

| # | Condición | Intención | Mecanismo Smalltalk | Cifra s2 | Huella | Ausencia | Fuente |
|---|---|---|---|---|---|---|---|
| **P08** El método habla de su receptor [G17, G34] | Existe una clase con estado; se escribe un método | El comportamiento va donde está el dato; una clase se define por responsabilidades | Todo método es de un objeto; no hay función suelta | 90,3 % de los métodos usa `self` o estado propio (rango 83–96 %); 3,4 % hace trabajo real sin tocarlo; clases de solo datos 2,0 %, casi todas excepciones, anuncios y value holders; clases solo de lado de clase 4,0 %. No separa REFERENCIA de DUDOSO (89,2 %): es línea de base, no vara de calidad | Cada tipo con campos tiene al menos un método que no es constructor, accesor ni `equals` / `hashCode` / `toString`; cada método de instancia usa `this` o un campo | Clase de datos con la lógica en otra; método de instancia que solo usa sus parámetros; un tipo que lee de varios y decide por todos | CRC [M]; Ingalls [L]; [C] |
| **P09** Valor entero [G14, G15, G25] | Un primitivo o texto lleva unidad, formato o regla; 3+ datos viajan juntos; dos objetos distintos representan lo mismo | El concepto tiene tipo, y sus operaciones (igualdad, orden, aritmética) son suyas | Clase de valor; **extensión** de `Integer` / `String` cuando el tipo ya existe; `=` y `hash` juntos; `<=` en el objeto | Extensiones: 3,5 % de los métodos sobre 128 clases ajenas (STON+Fuel 17 %, Magritte-UI 15,5 %); 8,2 % de las clases redefine `=`; argumentos p99 3 (más de 3: 0,7 %). El tipo de valor en sí: sin medir (Smalltalk no declara tipos en las firmas) | Tipo chico inmutable con al menos un método que no es accesor, usado en firmas donde antes iba el primitivo; `equals` si y solo si `hashCode` | El mismo parámetro primitivo en N firmas; `Util` estático sobre `String` / `int`; el mismo `Comparator` con getters en 2+ lugares | Beck [M]; Cunningham [M]; Equality Method [L]; [C] parcial |
| **P10** Colección con dueño [G12, G13] | Un objeto guarda una colección y otros la necesitan | El dueño conserva sus invariantes y recorre él | Collection Accessor Method (`addEmployee:`) y Enumeration Method (`employeesDo:`); iteración interna | Iteración interna 115 por mil métodos contra 21 `to:do:` y 22 `while` (72,7 % interna); en código de dominio 84–98 %; el bucle indexado vive donde se implementa la colección o se manejan bytes (Streams 7 %, Collections 47 %) | Por campo colección: ningún método la entrega cruda; al menos un método con verbo de dominio; el recorrido es un método del dueño que recibe una función o responde la pregunta entera | Getter de la colección; `x.items().add(…)`; bucle con acumulador sobre lo que entregó un getter, en otro tipo | SBPP [L]; [C] |
| **P11** Cambio pedido por su nombre [G09 acotado, G10, G35] | Otro objeto necesita que algo cambie | El cambio es un mensaje del dominio; el aviso sale de quien cambia | Verbo propio; dos métodos por propiedad booleana; `changed:` dentro del mutador | Sin medir para el verbo y el par booleano. Lo medido va **en contra** de prohibir el setter: 43,2 % de las variables tiene setter trivial y 65 % de sus envíos van a otro objeto (18 % en cascada tras crear) | Par de métodos sin argumento en lugar de `setX(boolean)`; el aviso está dentro del método que cambia | `setX(true)` con literal desde afuera; `if (o.getX()) o.setX(..)`; el llamador cambia y después avisa | SBPP [L]; Blue Book [M] |
| **P12** Estado común declarado [G08] | Todas las instancias tienen el mismo estado | Las herramientas (y el lector) pueden seguir referencias | Variables de instancia con nombre de rol; Variable State "not often, if ever" | Sin medir. Variables por clase med 1, p95 5, p99 8 (DUDOSO p95 11) | Campos declarados | `Map<String, Object>` leído con claves literales fijas | SBPP [L] |
| **P13** Constante con un dueño [G16] | Una clase tiene una constante o un valor por defecto | Un solo lugar la conoce y una variante puede cambiarla | Constant Method / Default Value Method | 5,9 % de métodos constantes; 8,9 % de los métodos es un reenvío a `self` con un valor por defecto | Constante privada de quien la usa, o detrás de un método | Constante pública leída desde varios tipos; clase de constantes | SBPP [M]; [C] |

### 1.3 Creación

| # | Condición | Intención | Mecanismo Smalltalk | Cifra s2 | Huella | Ausencia | Fuente |
|---|---|---|---|---|---|---|---|
| **P14** Nace válido y con nombre [G18] | Se crea un objeto | "What does it take to create an instance?" se contesta leyendo la clase, no los usos | Constructor Method en el lado de clase | 29,7 % de las clases tiene método de creación; sitios con selector de palabra clave 129 por mil contra 77 de `new` pelado (FileSystem 227 contra 16). `new` + cascada existe; lo que no aparece es que sea la única vía | Cada forma válida de crear es un constructor o fábrica con todos sus parámetros; lo que el constructor fija es `final` | `new X()` seguido de 2+ setters como única manera de armarlo | SBPP [L]; [C] |
| **P15** Conversión en un extremo [G19] | Hay que pasar de un tipo a otro | La conversión es de uno de los dos, nunca de un tercero | `asX` si comparten protocolo; si no, `Date fromString:` en el destino | Sin medir | Fábrica `from` / `of` en el destino, o `toX` en el origen | `XMapper` / `XConverter` con getters de un lado y setters del otro | SBPP [L] destino, [M] origen |
| **P16** La creación que varía es un mensaje [G20] | La clase a crear depende de un dato o de otra clase | Quien crea no ramifica | La clase es un objeto y `new` despacha | Métodos de lado de clase 15,2 % del total; 35,3 % de ellos crean instancias. La variación en sí: sin medir | Método de instancia que devuelve un tipo de familia, implementado en 2+ subtipos | `static` con `switch` o cadena de `if` que hace `new` de clases distintas | Blue Book [M] |

### 1.4 Métodos

| # | Condición | Intención | Mecanismo Smalltalk | Cifra s2 | Huella | Ausencia | Fuente |
|---|---|---|---|---|---|---|---|
| **P17** Método compuesto [G21] | Siempre | Un método hace una tarea a un nivel de abstracción; es la condición de todo lo demás (sin métodos chicos no hay nada que sobrescribir) | Composed Method | Sentencias p90 6, p95 8, p99 15; líneas p95 10, p99 18, máx 53 (DUDOSO p99 29, máx 106); más de 20 líneas 0,6 % (2,2 %); 78,3 % sin ningún condicional; decisiones p95 2, p99 5; con 5+ decisiones 1,3 % (3,0 %); más de 3 temporales 0,8 %; bloques anidados a 3+ 2,7 % | Métodos cortos, pocas decisiones, poco anidamiento | Método largo; bloques separados por comentarios | SBPP [L] la pregunta, [M] el detalle; [C] |
| **P18** Objeto método y parámetro colector [G22, G24] | Las partes de un método largo comparten muchos temporales y argumentos; o varios métodos arman un mismo resultado | Lo que viaja junto durante una operación es un objeto con vida propia | Method Object (clase con el nombre del método y `compute`); Collecting Parameter | Sin medir | Clase cuyo constructor recibe receptor y argumentos, con un método público y auxiliares privados sin parámetros; o privados que reciben el colector y le agregan | 3+ privados que se pasan los mismos 3+ parámetros; campo que solo vale durante una operación | SBPP [L] |
| **P19** Ejecutar alrededor [G23] | Dos acciones tienen que ir siempre juntas | No se publica el par; se publica un método que toma lo de adentro | `xDuring: aBlock` | Sin medir (entra en el 14,5 % de bloques como comportamiento) | Método que recibe una función y hace antes / función / después, con `finally` | Par `open` / `close`, `begin` / `end` no privado llamado en pareja desde afuera; guardar, cambiar y restaurar el modo de otro | SBPP [L] |

### 1.5 Compartir implementación y protocolos

| # | Condición | Intención | Mecanismo Smalltalk | Cifra s2 | Huella | Ausencia | Fuente |
|---|---|---|---|---|---|---|---|
| **P20** Conformidad [G29] | Un tipo extiende a otro | El subtipo cumple entero el protocolo que hereda | No cancelar; lo que se comparte sin conformidad va por delegación | Black et al. en Squeak: 15 mensajes cancelados explícitamente y 40 implícitos en las colecciones. Cuenta mía, cruda (`grep` sobre todo `pharo/src`, tests incluidos, sin el filtro de s2): 72 `self shouldNotImplement` contra 1.234 `self subclassResponsibility` | Ningún método heredado cancelado | `throw new UnsupportedOperationException` en un override | Black et al. [L]; Cook [2] |
| **P21** Delegación [G30, G31] | Dos clases comparten implementación; un objeto ofrece lo que hace un colaborador | Reutilizar sin subtipar; un delegado sirve a varios | Reenvío de una sentencia; Self Delegation (`for: self`) | 5,7 % de los métodos es reenvío puro a una variable (Opal 12,2 %); 8,9 % reenvío a `self`; cadenas de 3+ envíos sobre un objeto ajeno 0,5 % | Campo más reenvío; el delegador se pasa como argumento cuando el delegado lo necesita | Cadena `a.b().c().d()` sobre ajenos; referencia de vuelta guardada en el delegado y mantenida a mano | SBPP [L]; [C] |
| **P22** Protocolo mediador [G32] | Dos objetos colaboran y **uno va a tener reemplazo** | Se puede contestar "exactly what messages flow between these two objects?" | Protocolo implícito, puesto en un vocabulario coherente | Sin medir (en Smalltalk no se declara) | Entre los dos hay una interfaz con 2+ implementaciones; el campo o parámetro está tipado por ella | Campo tipado por una clase concreta que tiene 2+ variantes. **Y al revés**: interfaz de una sola implementación, que declara un protocolo que nadie reemplaza | SBPP [L] |
| **P23** Jerarquía ancha y baja; clase grande solo en dos formas | Se arma una familia; una clase crece | Variar ganchos, no apilar niveles; el protocolo ancho es de una raíz o de una fachada | Raíz abstracta con muchas hojas | Subclases directas por clase abstracta med 3, p90 10; profundidad p95 4, máx 6 (Morphic 9); métodos por clase med 5, p90 25, p95 39, p99 84; clases de más de 30 métodos 7,7 % (15,3 %). De 91 clases con más de 60 métodos, 42 son raíces con 3+ descendientes; otro grupo son fachadas fluidas sin estado (`WAHtmlCanvas`, 227 métodos y 0 variables) | Profundidad ≤ 5; una clase grande es raíz de 3+ subtipos o fachada sin campos | Clase grande con muchas variables (`SystemWindow` 262 métodos y 19 variables); jerarquía de 7+ niveles | [C] |
| **P24** Borde separado [G36] | Un tipo habla con archivo, red o consola | La lógica de dominio no conoce la E/S | Rol *interfacer* | Sin medir | Los tipos con lógica de dominio no importan E/S | Un tipo con campos de dominio y `java.io` / `java.sql` | Wirfs-Brock [M]: la más floja de fuente |

### 1.6 Criterio de revisión, no producción

Quedan fuera de la gramática por no tener huella sintáctica o por tener dosis: Intention Revealing Selector (G26);
"un nivel de abstracción" de Composed Method; role stereotypes y control style como clasificación (G34 entra por
P08); Trait (G33: 0,1 % de uso en REFERENCIA y 16,9 % en Morphic, o sea que el código bueno medido casi no lo usa);
Pluggable Selector (`perform:` 4,3 por mil en REFERENCIA contra 14,5 en DUDOSO: no se traslada).

### 1.7 Lo que el corpus contradice (no se convierte en prohibición)

| Candidata a prohibición | Qué dice el corpus | Qué queda |
|---|---|---|
| "Sin accessors triviales" | 58,7 % de las variables tiene getter trivial y 43,2 % setter; getters + setters son 12 % de los métodos. No separa bueno de malo (DUDOSO 66,5 / 45,5). Separa por clase de objeto: metamodelos 84–95 % con getter, Refactoring / Regex / STON 54–62 % sin ninguno | No regular la existencia. Regular la **clase que solo tiene** accessors (P08) y la colección entregada (P10) |
| "El setter es privado" (G09 literal) | 65 % de los envíos de setters triviales va a otro objeto | Solo P11 (par booleano, aviso adentro) y P14 (el setter no es la única vía de crear) |
| "Solo se hereda de abstractas" (mitad de G30) | 83 % de las clases tiene superclase distinta de `Object` y en 72,1 % de los casos esa superclase no declara ningún SR (SR subestima lo abstracto) | P20 (conformidad) y P23 (profundidad). Ni "clases `final` o abstractas" ni "`extends` solo de abstractas" |
| "Un método que solo delega sobra" | 5,7 % + 8,9 % de los métodos son reenvíos de una sentencia | El reenvío es mecanismo (P21); lo que se acota es la cadena sobre ajenos (0,5 %) |
| "Clase grande, siempre mal" | 42 de las 91 clases de más de 60 métodos son raíces de familia | P23: dos formas legítimas |
| "Clase abstracta sin nada abstracto es hueca" | s2 cuenta como un solo mecanismo "SR o gancho con implementación por defecto" y avisa que SR subestima lo abstracto; 5,9 % de los métodos son constantes y 0,9 % vacíos | P02 acepta el gancho por defecto |
| "Campo de tipo función: falta una clase" | 8,6 % de las variables guarda comportamiento (Magritte-Model 19 %, PP-Core 16 %) | P07: el límite es 2+ que varían juntos |
| "Sin condicionales" | 0,342 por método; 21,7 % de los métodos tiene alguno. Se concentran en parsers, codecs y aritmética de bits (s2 §4) | Se acota la decisión **por tipo** y la **repetida** (P01, P03), no el condicional sobre un valor propio |

## 2. Traducción a Java por intención

Todo lo que esta sección afirma de Java (versiones, APIs, bibliotecas) es conocimiento mío sin releer en esta
sesión: va como [M] en §6. Las formas van de la más simple a la más avanzada; la avanzada se justifica solo cuando
la simple obliga a repetir a mano lo que en Smalltalk no se escribe.

### 2.1 Tres mecanismos que Java no tiene, y a qué obligan

| Falta en Java | Qué resolvía en Smalltalk | Qué pide la misma intención en Java | La forma que se parece y no la conserva |
|---|---|---|---|
| **Extensión de clases ajenas** (3,5 % de los métodos; 6,1 % de ellas son respuestas constantes tipo `Object>>isFoo ^ false`) | Poner el comportamiento en `Integer`, `String`, un nodo de otro paquete (P09, P05, P15) | (a) Tipo de valor propio que envuelve al ajeno; (b) si el tipo ajeno es una familia cerrada del proyecto en otro módulo: visitante o método en su interfaz; (c) si es de biblioteca: adaptador del proyecto que tiene la operación; (d) generación: procesador de anotaciones o bytecode que emite el envoltorio y sus reenvíos | `static` utilitario que recibe el tipo ajeno; "extension methods" simuladas con un parámetro receptor |
| **Bloque con retorno no local y captura escribible** | `detect: [...] ifNone: [^ nil]`; salir de una iteración interna; acumular en un temporal desde el bloque; estructuras de control propias | La lambda no corta el método que la contiene ni escribe locales, y las interfaces funcionales estándar no dejan pasar excepciones chequeadas. Entonces: (a) cada salida temprana es **una pregunta más del dueño** (`anySatisfy`, `first(…)` con alternativa) en vez de un bucle con `return`; (b) la acumulación es un Collecting Parameter o un Method Object (P18); (c) Execute Around con excepciones pide interfaz funcional propia con `throws` | `boolean[] found = {false}` o `AtomicReference` local capturado; volver al bucle indexado en el cliente; excepción como control de flujo |
| **La clase como objeto** (`new` despacha; 15,2 % de los métodos es de lado de clase) | Creación polimórfica, constantes y valores por defecto redefinibles por subclase (P13, P16) | El `static` no despacha: la fábrica es un objeto (interfaz con método de creación, `Supplier<T>`, referencia a constructor `X::new`, constante de enum con cuerpo) | `static` con `switch` que hace `new`; `Class.forName` + reflexión |

### 2.2 Por producción

| # | Formas Java que conservan la intención (de simple a avanzada) | Se parece y no la conserva |
|---|---|---|
| P01 | Interfaz + implementaciones; `enum` con método abstracto y cuerpo por constante (familia cerrada de instancias únicas); `sealed interface` para que el compilador conozca la familia; `default` en la interfaz para lo común | `switch` de patrones sobre `sealed` (exhaustivo, pero la decisión sigue afuera: es `isKindOf:` con mejor compilador); `enum` pelado + `switch`; `kind()` / `isX()` constante por subtipo |
| P02 | Método `abstract`; `default` o método `protected` con valor por defecto como gancho; Template Method. Avanzado: procesador de anotaciones que verifica o genera la plantilla | Cuerpo que tira `UnsupportedOperationException` en el padre; override que copia el cuerpo; `super.m()` seguido de deshacer |
| P03 | Campo `final` o reasignable de tipo interfaz del proyecto (State / Strategy); `enum` con comportamiento como estado; `boolean isX()` hacia afuera | `boolean` o `enum` pelado en un campo, testeado en cada método; `Optional` o `null` del colaborador como marca de estado |
| P04 | Método que recibe la alternativa (`find(key, Supplier)`, `ifAbsent(Runnable)`); `Optional` **usado como protocolo** (`map`, `orElseGet`, `ifPresentOrElse`); Null Object como implementación más de la interfaz. Avanzado: proxy dinámico (`java.lang.reflect.Proxy`) que da un Null Object para cualquier interfaz; generación del Null Object por procesador | `Optional` preguntado (`isPresent()` + `get()`), `orElse(null)`, centinela; Null Object que tira; `@Nullable` como único mecanismo |
| P05 | Método del dueño que recibe una interfaz y le manda sus partes; visitante con `accept` en cada nodo; raíz `sealed` para que agregar un nodo rompa a los visitantes. Avanzado: generar `accept` y la interfaz visitante por procesador de anotaciones (quita el costo de reenvíos que el análisis provisional midió en chuin) | `switch` de patrones en cada cliente; visitante que recibe las partes sueltas o un `acceptX` por parte; `default` vacío en todos los `visit` |
| P06 | `a.op(b)` → `b.opDesdeA(this)` con un método secundario por variante (sobrecarga por tipo de parámetro o nombre con la clase). Avanzado: tabla de `MethodHandle` armada una vez por un componente de infraestructura con dueño, cuando las dos familias no se pueden tocar | `instanceof` sobre el argumento; `Map<Class, BiFunction>` escrito a mano en el dominio |
| P07 | Lambda o referencia a método en **un** campo `final`, o como parámetro; la referencia a método (`Foo::bar`) es el Pluggable Selector que el compilador verifica. Avanzado: `MethodHandle` / `LambdaMetafactory` cuando el selector sale de una anotación o de configuración | `Method.invoke` con el nombre en un `String`; 2+ campos función que cambian juntos (es una clase sin nombre); `Map<String, Function>` |
| P08 | Método de instancia que usa sus campos; `record` con métodos; `enum` con métodos | `static` utilitario; instancia sin estado cuyos métodos solo usan parámetros (la salida de `no-static-method`); `record` de accesores con la lógica en un `Service` |
| P09 | `record` con constructor compacto que valida y con operaciones; implementa `Comparable` si tiene orden. Avanzado: procesador que genera el tipo de valor (estilo Immutables / AutoValue); cuando lleguen, value classes | `record` envoltorio sin métodos; `typedef` por herencia vacía; `String` con un `Util` al lado; `equals` sin `hashCode` o en un tipo mutable |
| P10 | Campo colección privado + `add…` / `remove…` de dominio + `forEach…(Consumer)` o métodos que contestan la pregunta entera; clase propia para la colección si tiene reglas; el dueño puede implementar `Iterable` | Getter de la colección; `List.copyOf` o `stream()` públicos como vía única (entregan el recorrido igual); bucle indexado en el cliente |
| P11 | `open()` / `close()` del dominio en vez de `setOpen(boolean)`; el aviso (`listeners.forEach`) dentro del método que cambia. Avanzado: proxy o bytecode que intercepta el cambio y avisa (el `changed:` de Smalltalk sin escribirlo en cada mutador) | `setX(boolean)` + `notify` en el llamador; eventos armados afuera |
| P12 | Campos; `record` | `Map<String, Object>`, `Object[]`, `Pair` con claves o posiciones fijas |
| P13 | `private static final` en quien la usa; método que la devuelve cuando una variante la cambia; constante de `enum` | Clase o interfaz de constantes; `public static final` leído desde varios tipos |
| P14 | Constructor completo con campos `final`; fábrica estática **con nombre de dominio** (`Money.dollars(5)`, `Point.polar(r, θ)`); constructor compacto de `record`. Avanzado: builder generado solo cuando hay muchos opcionales | Constructor vacío + setters; builder que deja construir a medias; fábrica llamada `create` que no dice qué crea |
| P15 | `Destino.from(origen)` o `origen.toDestino()` | `XMapper` / `XConverter` tercero; mapeo por reflexión de getters a setters |
| P16 | Interfaz fábrica; `Supplier<T>` / `X::new` recibido por parámetro; método de creación polimórfico en la familia; constante de `enum` que crea | `static` con `switch` o `if` en cadena; `Class.forName(nombre).newInstance()` en el dominio |
| P17 | Métodos de pocas sentencias que se llaman entre sí | Partir en `part1()` / `part2()` que se pasan todo (falta P18) |
| P18 | Clase con los argumentos en campos `final`, un método público y privados sin parámetros; colector como parámetro (`StringBuilder`, lista, tipo propio) | Campo que se llena al entrar y se vacía al salir; `ThreadLocal`; arreglo de un elemento capturado |
| P19 | Método que recibe `Runnable` / `Supplier` / interfaz propia con `throws` y usa `try` / `finally`; `AutoCloseable` + try-with-resources cuando el par es abrir y cerrar. Avanzado: proxy dinámico o agente de instrumentación cuando el "alrededor" es transversal (transacción, medición) y escribirlo en cada método sería repetir | Par público que el cliente tiene que acordarse de cerrar; anotación que nadie procesa |
| P20 | Subtipo que implementa todo; si no puede, delegación (P21) o interfaz más angosta | Override que tira, que queda vacío donde el padre hacía algo, o `default` que tira en la interfaz |
| P21 | Campo + métodos de reenvío; pasar `this` al delegado. Avanzado: reenvíos **generados** (procesador de anotaciones, ByteBuddy, Class-File API) o proxy dinámico con manejador que reenvía: es lo que evita que el reenvío a mano se vuelva el costo que frena delegar | `extends` para heredar código sin cumplir el protocolo; cadena `a.getB().getC().m()`; referencia de vuelta mutable |
| P22 | `interface` con 2+ implementaciones, y el campo tipado por ella | Interfaz espejo de una sola clase; campo tipado por la clase concreta cuando hay variantes |
| P23 | Raíz abstracta o interfaz con muchas hojas; fachada fluida sin campos | Torre de 7 niveles; clase con decenas de campos |
| P24 | Tipos de borde aparte; el dominio recibe interfaces | Dominio que importa `java.io`, `java.sql`, `System.out` |

Lectura de la columna "avanzado": los procesadores de anotaciones, los proxies y la generación de bytecode aparecen
en P04, P05, P06, P07, P09, P11, P19 y P21, y en todos por el mismo motivo: quitan la repetición que Java cobra por
un mecanismo que en Smalltalk es gratis (reenvío, `accept`, valor, aviso). Para cerco eso tiene dos consecuencias
que hoy no están resueltas (§3.3): el mecanismo generado no está en `src/main/java`, y la infraestructura que lo
genera usa justo lo que las reglas prohíben (reflexión, casts, `instanceof`).

## 3. Detección en cerco

Claves. **Alcance**: A = AST del archivo; I = índice `Project` (I+ = pide ampliar `Declared` con modificadores,
`abstract` / `default`, `final` o un bit por método, r1 §3.2); D = diff; T = pediría resolución de tipos.
**Fase**: `quick` solo corre reglas por archivo; las de proyecto frenan en `audit` (r1 §3.3). **BL**: C = contado
por clave; T = techo que solo baja; Tc = techo por hallazgo congelado (no existe todavía). cerco no tiene nivel
"aviso" (r1 §3.6): donde s2 propone aviso y error, acá va un solo número, el de la cola (p99) salvo indicación.

### 3.1 Por producción

| # | Cómo se verifica | Fase | BL | Umbral calibrado con s2 | Cómo la esquiva un agente → contrapeso | cerco hoy |
|---|---|---|---|---|---|---|
| P01 | Negativo: A, ya está. Presencia: por familia del proyecto (2+ subtipos), existe un método declarado en la raíz e implementado en 2+ subtipos. I+ (saber qué es abstracto) | audit | C por familia | Cero decisiones por tipo fuera de `equals` (0,4 % de los métodos en el corpus bueno, y concentradas). Familia sin operación: cualquiera | Método de adorno (`name()`) que nadie manda → exigir un envío a través del supertipo (por nombre y aridad, `Project.declaring`); `kind()` / `isX()` constante por subtipo → `enum-decided-across` | `no-instanceof` (ya exceptúa `equals`: `TypeTestReader.insideEquals`), `no-cast`, `no-type-code`, `no-switch`, `no-type-keyed-map`. Presencia: nada (`hierarchy-asked-from-outside` es candidata) |
| P02 | (a) Método de un tipo con subtipos cuyo cuerpo es un solo `throw`: A + I. (b) Override con el cuerpo del padre salvo una sentencia: I con cuerpos normalizados (hoy `Declared` no guarda cuerpos). (c) Abstractos por raíz: I+ | (a) audit; (b) audit | C; (c) T | Abstractos por raíz ≤ 10 (p95; p90 7) | Cambiar el `throw` por `return null` o cuerpo vacío → cubierto por P04 y por "vacío donde el padre hace algo" | `overridden-to-nothing` (candidata, lado hijo); `no-cloned-methods` no mira padre e hijo |
| P03 | A: campo testeado en N métodos de su clase; I: constantes de un enum decididas en N miembros | quick / audit | C por sujeto | 3+ métodos (1,3 % de las clases buenas llega; 4,2 % de las dudosas). `enum-decided-*` y `named-by-text` hoy cortan en 2: más estrictas que el corpus, y el corpus no da motivo para aflojarlas (6 por mil) | Ternarios o guardas con `return` en vez de `if` → contar la **condición** sobre el sujeto, no la construcción; enum de dos constantes por el `boolean` → ya lo ve `enum-decided-across` | `state-asked-across-methods` (3+), `enum-decided-outside`, `enum-decided-across`, `condition-repeated`, `named-by-text`, `flag-argument` |
| P04 | A: `return null`; `orElse(null)`; `isPresent()` / `isEmpty()` + `get()` sobre el mismo `Optional`; centinela literal. I: `Optional` de un método del proyecto preguntado en 2+ miembros | quick; audit | C | `null` devuelto: cero (1,6 por mil). Pruebas de nulo: no más de 1 cada 5 métodos por tipo (78 por mil global; s2 lo propone como aviso) | `boolean found` + valor; `hasX()` + `x()` → es P03 sobre ese par; Null Object que tira → P20 | `no-null-return`, `absence-as-state` (2+ métodos). `Optional` preguntado: nada |
| P05 | I: familia con 3+ variantes cuyos subtipos se prueban en 2+ miembros de afuera y que no tiene operación ni `accept`. Forma del visitante: A | audit | C por familia | La regla de s2: 3+ variantes y 2+ operaciones externas que deciden por tipo ⇒ existe `accept` + visitante | Visitante con `default` vacíos; visitante que recibe partes; `acceptX` por parte → las tres reglas de forma + que la interfaz visitante raíz no tenga `default` vacíos (el adaptador con defaults, si se quiere, es una clase con nombre) | `visitor-handed-parts`, `one-accept`, `walked-from-outside`, `data-without-behaviour`; candidatas `hierarchy-asked-from-outside`, `walked-by-the-visitor` |
| P06 | No hay regla de presencia propia: es la salida que el mensaje de `no-instanceof` sobre un **parámetro** tiene que nombrar. Verificable después: método de una sentencia `arg.m(this)` | — | — | Sin umbral: es raro (1,1 %) y condicionado | — | `no-instanceof`, `no-type-keyed-map` |
| P07 | A: campos de tipo funcional por clase | quick | C por tipo | 2+ campos función en una clase (criterio de Beck [L]; el corpus no mide "por clase": 8,6 % de las variables guarda comportamiento) | Interfaz propia de un método implementada solo con lambdas → contarla como tipo funcional; `Map<clave, función>` → `dispatch-by-key` | `dispatch-by-key` (candidata) |
| P08 | (a) A: método de instancia con cuerpo, sin `@Override`, que no nombra `this`, campo ni método propio (conservador: nombre no declarado = campo). (b) A: tipo con campos cuyos métodos son todos accesores o protocolo de objeto | quick | C | (a) por tipo: más del 10 % de sus métodos (propuesta de s2; el corpus da 3,4 % global y 4,0 % de clases solo de lado de clase); sola no rinde como "cero", porque 6,3 % de los métodos del corpus no tocan el receptor por ser triviales (constante, vacío, SR, primitiva). (b) exentas solo excepción, evento y valor inmutable (el 2,0 % medido es eso) | (a) lectura decorativa de un campo → exigir que lo leído llegue a retorno, condición o argumento. (b) `describe()` que nadie llama → mitad privada de `unused-member`; declarar todo "evento" → la exención es por forma (extiende `Exception`, es `record` sin setters y nadie le pide 3+ cosas) | `no-static-method`, `no-utility-class`, `data-without-behaviour` (solo junto con quien interroga) |
| P09 | I: mismo (tipo primitivo, nombre) en N firmas de M tipos; trío de parámetros repetido. A: `equals` sin `hashCode` | audit | Tc | **Sin umbral de s2** (Smalltalk no tiene firmas tipadas). Lo único medido cerca: más de 3 argumentos, 0,7 % | `record` envoltorio mudo → P08 (b); crear el tipo y seguir pasando el primitivo → el techo no baja | `kept-together`, `maps-keyed-alike` (campos y mapas, no firmas) |
| P10 | A: método no privado que devuelve un campo colección (incluida copia o `stream()`); I: lo entregado, recorrido en N miembros ajenos. Presencia: tipo con campo colección mutado tiene un método no privado que no es accesor y la toca | quick; audit | C | Bucle indexado fuera de tipos que **son** una estructura de datos: s2 lo deja en aviso (2–16 % en dominio). `walked-from-outside` hoy 3+ miembros: sin cifra que lo mueva | Envoltorio con `getItems()`; `forEach(Consumer)` genérico usado para acumular afuera con un arreglo capturado → §2.1 (b): es P18 | `handed-out-whole` (solo `return campo`), `walked-from-outside`, `kept-by-index` |
| P11 | A: setter booleano desnudo llamado con literal; setter ajeno seguido de aviso propio; `new X()` + 3+ setters | quick / audit | C | **Ninguno sobre la existencia de setters** (§1.7). Sin cifra para el par booleano | Setter con otro nombre (`markOpen(boolean)`) → `flag-argument` ya lo ve | `flag-driven-from-outside`, `ask-then-tell`, `property-shuffle`, `notified-by-caller`; candidata `set-from-outside` |
| P12 | A: `Map<String, Object>` (campo o parámetro) leído con claves literales | quick | C | Sin medir; Beck: "not often, if ever". Campos por clase ≤ 8 (p99; p95 5; DUDOSO p95 11) como techo aparte | `record` genérico `Pair` / `Entry` → mismo chequeo por texto del tipo | `maps-keyed-alike` (otro caso) |
| P13 | A, ya está | quick | C | — | Constantes en un `enum` sin métodos → P01 (familia sin operación) | `no-constant-holder` |
| P14 | A: `new X()` sin argumentos seguido de 2+ llamadas `set*` sobre el mismo local; I+: campo no `final` que solo se asigna en constructores | quick | C | Sin número: el corpus tiene las dos formas (129 contra 77 por mil); lo que no hay es la cascada como única vía | Builder que arma a medias → es el mismo patrón con otro nombre de método; fábrica `of()` que devuelve a medio armar | `no-static-method` exceptúa fábricas **por prefijo** (`of`, `from`, `parse`, `create`, `valueOf`, `copyOf`): ver §4.2 |
| P15 | A + I: tipo cuyos métodos leen 3+ accesores de un tipo del proyecto y llaman al constructor o a setters de otro | audit | C | Sin medir | Partir el mapper en dos mitades → la clave es el par (origen, destino) | `no-utility-class` (por sufijo) |
| P16 | A: método (estático o no) con 2+ ramas que hacen `new` de tipos distintos de una familia. I para "misma familia" | quick / audit | C | Sin medir | `Map<clave, Supplier>` → `dispatch-by-key` | `no-switch`, `no-conditional-chain` |
| P17 | A: sentencias por método; parámetros; decisiones (condicionales + `&&` / `\|\|` + bucles); anidamiento de control y lambdas | quick | T | Sentencias ≤ 15 (p99; p95 8). Parámetros ≤ 3 en métodos (p99; más de 3: 0,7 %; los constructores no se midieron). Decisiones ≤ 4 (5+: 1,3 % contra 3,0 %). Anidamiento ≤ 2 (3+: 2,7 %). **La equivalencia sentencia Smalltalk ↔ sentencia Java es un supuesto de s2**: medir en `survey` antes de fijar | Partir en privados que se pasan todo → P18; objeto de parámetros mudo → P08 (b) | `method-length` 40 líneas, `file-length` 400; sin techo de parámetros, decisiones ni anidamiento |
| P18 | I (dentro del tipo alcanza A): 3+ métodos privados de un tipo con los mismos 3+ parámetros; campo asignado al entrar a un método público y limpiado al salir | quick | C / Tc | Sin medir | Meter los parámetros en un `record` mudo y pasarlo → P08 (b); el colector legítimo (un parámetro al que se le **agrega**) no cuenta | Nada |
| P19 | A, ya está para el modo prestado; I: el mismo par de llamadas seguidas sobre un receptor en 3+ miembros | quick / audit | C | Sin medir | Helper privado que hace el par → está bien si es el dueño; si es el cliente, la clave es el receptor | `borrowed-mode`; candidata `said-in-two-calls` (no rinde) |
| P20 | A + I: `@Override` (o método homónimo de un supertipo del proyecto) cuyo cuerpo es un solo `throw`, o vacío donde el supertipo tiene cuerpo no vacío | audit | C | Cero. No ampliar a "devuelve constante": el override constante es el gancho normal (5,9 % de los métodos) | `default` que tira en la interfaz → mismo chequeo sobre `default`; quitar `@Override` → resolver por nombre contra el supertipo | Candidata `overridden-to-nothing` (precisión 8 de 8, r1) |
| P21 | A: cadena de 3+ llamadas sin argumentos sobre algo que no es `this` ni un builder; `a.b.m()` desde 2+ miembros | quick / audit | C | Cadena de 3+ sobre ajenos: cero (0,5 % de los métodos). **No** regular el reenvío de una sentencia | Locales intermedios → seguir asignaciones de un solo uso | `reached-through` (solo campos, no `a.getB().m()`); candidata `middle-man` va en contra |
| P22 | I: interfaz del proyecto con una sola implementación; campo tipado por clase concreta con 2+ subtipos | audit | C | Sin medir. Es criterio de descuento antes que regla: en toda cuenta, una interfaz vale con 2+ implementaciones | Segunda implementación de adorno (un `Fake` en `src/main`) → contar implementaciones con algún uso | `unpromised-member` (con sello) empuja al revés |
| P23 | I: profundidad de `extends` dentro del proyecto; métodos y campos por tipo, con excepción por forma (raíz de 3+ subtipos, o cero campos) | audit; métodos por tipo en quick | T | Profundidad ≤ 5 (máx 6 en el corpus). Métodos por tipo ≤ 60 salvo las dos formas (p95 39, p99 84). Campos ≤ 8 | Partir la clase en dos que se pasan todo → P18; quitar campos pasándolos por parámetro → P17 | `file-length` 400 (aproxima) |
| P24 | A: imports de E/S en un tipo con campos de tipos del proyecto | quick | C | Sin medir; fuente [M] | FQN en el cuerpo en vez de `import` | Nada |

### 3.2 Qué no se puede verificar sin tipos

Con el índice por nombre alcanza para casi todo lo de arriba. Piden resolución de tipos (o leer `target/classes`,
que es el paso que cerco ya eligió, r1 §3.1): P01 exacta cuando el envío pasa por un `var` o por el resultado de
una llamada; P08 (a) con campos heredados de tipos de biblioteca; P21 cuando la cadena cruza tipos externos; P22
"el campo está tipado por la interfaz" con genéricos. En todas, la definición conservadora quita hallazgos, no
agrega.

### 3.3 El mecanismo generado, que hoy cerco no ve

- cerco lee fuentes y saltea lo marcado `@Generated` o lo que cae en los globs de generado (`engine/SourceTree`,
  `Generated`). Un `accept` o un reenvío emitidos por un procesador de anotaciones o por ByteBuddy **no cuentan como
  presencia**: P05 y P21 darían "falta" donde el mecanismo existe.
- La infraestructura que genera o intercepta (proxies, `MethodHandle`, lectura de anotaciones) usa reflexión, casts
  e `instanceof`: hoy sale con exención firmada por glob, una por regla.
- Dos caminos, no excluyentes: (a) las reglas de presencia leen también las fuentes generadas
  (`target/generated-sources`) solo para **sumar** mecanismos, nunca para juzgarlas; (b) un paquete declarado y
  firmado como "metaprogramación", exento de las reglas de despacho y obligado a otra cosa (no tener campos de
  dominio, P24 al revés). Es decisión de Fernando (§5.2, 5).

## 4. Reevaluación del análisis provisional

### 4.1 Sus propuestas

Veredicto contra la gramática y el corpus, no contra chuin / guia / oozx. "Neutral" = la gramática no la toca: se
sostiene o no por su propia evidencia (r2, r5), que este documento no revisa.

| Propuesta (análisis) | Veredicto | Motivo |
|---|---|---|
| **Top 1** `method-ignores-its-object` | Sobrevive, recalibrada | Es P08. El corpus da la línea de base (3,4 % real) y avisa que "cero" no es la vara: los ganchos constantes y vacíos no usan el receptor. Excluir cuerpos de una sentencia constante y contar por tipo |
| **Top 2** `frozen-decision-grows` | Neutral | Es mecánica del trinquete, no gramática. Sigue valiendo |
| **Top 3** `state-without-behaviour` | Sobrevive | P08: 2,0 % de clases de datos, y son excepciones, anuncios y value holders. Las exenciones salen de ahí, por forma |
| **Top 4** `family-asked-has-operation` | Sobrevive, umbral de s2 | P01 + P05: 3+ variantes y 2+ operaciones de afuera |
| **Top 4** `total-visitor` | Cambia | Prohibir todo `default` vacío choca con P02 (el gancho por defecto es mecanismo). Queda: la interfaz visitante raíz no tiene `default` vacíos; el adaptador es una clase con nombre |
| **Top 5** `concept-as-primitive`, `parameters-travel-together` | Sobreviven, bajan de prioridad | Son P09, pero la fuente es [M] (Beck, Cunningham) y s2 no pudo medirlo. Los umbrales (4 firmas, 3 tipos) vienen de sondas sobre los proyectos que Fernando descartó como vara |
| **Top 6** `dispatch-by-key`, `ternary-chain`, `dispatch-by-position` | Sobreviven | Cierran P01 / P03. `dispatch-by-key` gana criterio: `Map` de funciones es P07 excedido |
| **Top 7** `absence-dodged` | Sobrevive, sube | P04 tiene la razón más fuerte del corpus (40 a 1). Lo que falta en cerco es justo el `Optional` preguntado |
| **Top 7** `hidden-fallback` | Neutral | Sin fuente Smalltalk; vale por r5 |
| **Top 8** `polymorphism-ratio`, `typed-signature-ratio` | Cambian | Como pisos, no: el corpus muestra que las proporciones no separan por la mediana. Como espejo, sí, pero con las definiciones de s2 (redefiniciones por decisión de tipo, % de métodos sin condicional, % en familias de 3+) para poder comparar con 52 / 78 % / 46 %. `typed-signature-ratio` no tiene contraparte medible en Smalltalk |
| **Top 9** `near-clone`, `parallel-signatures` | Neutral | Ingalls, Factoring [L] da la intención; no hay cifra. Siguen "medir primero" |
| **Top 10** `declared-role` | Sobrevive, con mejor motivo | s2 §3.10: la proporción de accessors depende de la clase de objeto (metamodelo 84–95 %, refactoring 35 %). Un umbral único no sirve; un rol declarado sí. La fuente de los roles (Wirfs-Brock) es [M] |
| `override-refuses` | Cambia | Adoptar `overridden-to-nothing` (P20). **Se cae** la ampliación a "devuelve constante neutra": 5,9 % de los métodos buenos son constantes |
| `hollow-abstraction` | Cambia | Se cae "abstracta sin nada abstracto" (§1.7). Queda interfaz vacía e interfaz de 2+ implementaciones solo con getters (P01) |
| `nameless-role` | Cambia | Prohibir el campo funcional contradice P07 (8,6 % de las variables). Queda el límite de 2+ por clase y el funcional anidado |
| `pass-through` / `middle-man` | Se caen | P21: el reenvío es 5,7 % + 8,9 % de los métodos buenos |
| `final-by-default` | Se cae la mitad | "Clases `final` o abstractas" contradice s2 §3.14. Campos `final` queda dentro de P14 |
| `extends-for-code` | Se cae | Heredar de concretas es normal; lo exigible es P20 y P23 |
| `parameter-count` (5+) | Cambia | Umbral: más de 3 en métodos (p99 3). Constructores aparte, sin medir |
| `nesting-depth` (> 3) | Cambia | Umbral: 3 ya es cola (2,7 %) |
| `orchestrator-method`, `feature-envy-count`, `same-part-of-two` | Sobreviven sin calibrar | Son P08 visto desde el uso; s2 mide por clase (clases ajenas nombradas med 1, p90 4, p95 8), no por método |
| `threaded-parameter` | Cambia | Es la ausencia de P18, pero tiene que dejar pasar el Collecting Parameter, que es el patrón |
| `mutable-holder` | Sobrevive, cambia el mensaje | Es la huella de la falta de bloques no locales (§2.1): el arreglo es P18 o una pregunta más del dueño |
| `present-in-all-subtypes`, `family-without-operation` | Sobreviven | P02 y P01 |
| `collection-without-a-type`, `generic-container-as-model` | Sobreviven | P10 y P12 [L]; sin cifra |
| `largest-type-share` | Cambia | P23 da la forma: lo malo no es la clase grande sino la grande que no es raíz ni fachada |
| `narrated-method`, `text-asked`, `null-asked-of-parameter`, `borrowed-promise`, `base-knows-derived`, `dispatch-by-reflection` | Neutrales, con dos avisos | `dispatch-by-reflection` choca con §3.3 si no hay paquete de metaprogramación; `borrowed-promise` depende de lo que se decida sobre `unpromised-member` |
| Diff, proceso y tests (§3.6, §3.8) | Neutrales | Fuera de la gramática |
| **Postura de despacho** (A / B / C) | B sobrevive; C sigue cerrada | El `switch` de patrones es decisión por tipo desde afuera (§2.2, P01). A (visitor obligatorio) se cae también por Beck: el patrón es condicionado |
| **Ola 0** | Se reordena | Sus 12 reglas mezclan cierres de salidas con calibración ajena. El orden nuevo está en §5 |
| **Olas 1–4** | Ola 1 sobrevive en lo que es P01, P05, P08; ola 2 (pisos) queda en espejo; 3 y 4 sin cambio | Ver filas de arriba |
| "Toda presencia va condicionada y con contrapeso" (§0.3–0.4) | Sobrevive entera | Coincide con las dosis de Beck (Double Dispatch raro, Pluggable 10 %, Variable State casi nunca) |

### 4.2 Reglas actuales de cerco que la gramática contradice o desajusta

| Regla | Qué hace hoy | Qué dice la gramática | Propuesta |
|---|---|---|---|
| `unpromised-member` + "interfaces primero" del sello | Todo miembro no privado tiene que estar prometido por una interfaz | P22: la interfaz aparece cuando uno de los dos **va a tener reemplazo**; en Smalltalk el protocolo de una clase sin variantes no se declara. El efecto medido por el propio análisis (42 de 56 y 76 de 139 interfaces de una implementación) es la ausencia de P22 | Decisión 2 (§5.2). Es la contradicción de mayor alcance |
| `method-length` (40) y `file-length` (400) | Techos por líneas | P17: p99 18 líneas y 15 sentencias; máximo 53 en 14.002 métodos. 40 no corta nada de lo que el corpus llama cola | Contar sentencias; techo en la cola |
| `middle-man` (candidata) | Castiga la clase cuyos métodos delegan | P21 | Retirarla |
| `kept-by-index` | Método no privado que toma un `int` para indexar su colección | P10: en los tipos que **son** una colección o un stream, `at:` y el bucle indexado son el protocolo (Collections 47 % interna, Streams 7 %) | Exención por forma o por paquete declarado de estructuras de datos |
| `no-static-method`, excepción de fábricas por prefijo | Solo `of` / `from` / `parse` / `create` / `valueOf` / `copyOf` | P14: el método de creación lleva nombre de dominio (30 % de las clases; 129 sitios por mil) | Reconocer la fábrica por forma (estático que devuelve su propio tipo), no por nombre |
| `overridden-to-nothing` (candidata), falso positivo de "ganchos de plantilla" | Marca el override vacío | P02 / P20: vacío sobre un gancho vacío es el uso normal; lo que cancela es vacío o `throw` donde el padre **hacía** algo | Comparar contra el cuerpo del padre |
| `enum-decided-outside`, `named-by-text` (2+ lugares) | Más estrictas que el corpus (3+) | Sin contradicción: 6 por mil en el corpus bueno | Dejar |
| `no-switch`, `no-conditional-chain` | Prohibición total | Coinciden con Beck. El corpus agrega dónde vive lo legítimo: parsers, codecs y aritmética de bits (s2 §4) | Exención firmada por zona, que ya existe |

Lo que **no** contradice: `handed-out-whole`, `walked-from-outside`, `data-without-behaviour`, `no-null-return`,
`absence-as-state`, `flag-driven-from-outside`, `borrowed-mode`, `notified-by-caller`, `state-asked-across-methods`
(su umbral de 3+ métodos coincide con el de s2), y las de forma del visitante. Son el negativo de P10, P08, P04,
P11, P19 y P03.

## 5. Primer paso y decisiones

### 5.1 Primer paso recomendado

Criterio: fuente leída [L] o cifra medida [C] con brecha entre bolsas, costo bajo en el motor actual, y contrapeso
ya disponible. Cinco piezas:

| # | Qué | Producción | Por qué es firme | Costo |
|---|---|---|---|---|
| 1 | **Techos recalibrados**: sentencias por método (15), parámetros (3), decisiones (4), anidamiento (2); métodos por tipo (60, salvo raíz de 3+ o sin campos); campos (8) | P17, P23 | Es donde REFERENCIA y DUDOSO más se separan en la cola (p99 18 contra 29 líneas; más de 20 líneas 0,6 % contra 2,2 %; variables p90 4 contra 7; clases de más de 30 métodos 7,7 % contra 15,3 %). Sin falso positivo de detección | Bajo: `BudgetRule` por archivo, corre en `quick`, baseline `Ceilinged` tal cual |
| 2 | **El método usa su objeto y la clase tiene comportamiento** (`method-ignores-its-object` por tipo + `state-without-behaviour` con exención por forma) | P08 | 90,3 % / 3,4 % / 2,0 %, el rasgo más estable del corpus. Cierra la salida conocida de `no-static-method` | Bajo: AST, `quick`. cerco tiene deuda propia (análisis §5.3) |
| 3 | **Conformidad**: adoptar `overridden-to-nothing` comparando con el cuerpo del padre, más "cuerpo que tira en la raíz → `abstract`" | P20, P02 | Black et al. [L] con medida publicada; candidata con precisión 8 de 8 | Bajo; pide guardar "cuerpo vacío / tira" por método en `Declared` |
| 4 | **Ausencia con alternativa**: `Optional` preguntado, `orElse(null)`, centinela | P04 | 66 contra 1,6 por mil, la razón más grande de s2; SBPP [L] en la pregunta | Bajo: AST, `quick` |
| 5 | **Espejo en `survey`** con las definiciones de s2 (sin portón): % de métodos sin condicional, redefiniciones por decisión de tipo, % en familias de 3+, reenvíos, iteración interna, percentiles de sentencias | todas | Es lo que permite saber si un umbral Smalltalk se traslada a Java antes de bloquear con él, y sirve de control contra el cumplimiento hueco | Bajo-medio |

Segundo paso, cuando el espejo tenga datos: presencia de P01 (familia con operación) y P05 (visitante donde 3+
variantes se interrogan en 2+ lugares), con P22 como descuento. Tercero: P09, P18, P10 (presencia del verbo), que
hoy no tienen cifra.

Lo que queda afuera a propósito: cualquier regla sobre existencia de accessors, sobre heredar de concretas y sobre
reenvíos (§1.7); cualquier cuota de patrones.

### 5.2 Decisiones para Fernando

1. **Unidad y número del techo de método.** Sentencias (como propone s2) o líneas; p99 (15) o p95 (8). cerco no
   tiene "aviso": un solo número. Y si se fija ya o después de una vuelta de espejo, dado que la equivalencia
   Smalltalk ↔ Java es un supuesto.
2. **`unpromised-member` e "interfaces primero".** (a) Dejar: el sello sirve a otro fin (acordar la superficie con
   una persona) y se asume el costo; (b) condicionar la interfaz al reemplazo (P22) y que el sello firme clases;
   (c) (a) más descuento en las cuentas. La gramática dice (b).
3. **Accessors.** Aceptar que cerco no regula su existencia, y decidir qué tan dura es P14 en Java: "todo lo que
   fija el constructor es `final`" (más estricto que el corpus, barato en Java) o solo "la cascada de setters no es
   la única vía".
4. **Herencia de concretas.** Aceptarla (se caen `final-by-default` de clases y `extends-for-code`) y regular solo
   conformidad y profundidad, o mantener una postura Java más dura que el corpus.
5. **Metaprogramación.** ¿cerco reconoce el mecanismo generado como presencia (leer `target/generated-sources` o
   `target/classes`)? ¿Hay un paquete firmado de metaprogramación exento de las reglas de despacho? Sin esto, las
   formas avanzadas de §2.2 se castigan o no se ven.
6. **`switch` de patrones sobre `sealed`.** La gramática lo deja cerrado (decisión por tipo desde afuera). Confirmar,
   o abrirlo en un solo lugar por operación.
7. **Zonas exentas por naturaleza.** Parsers, codecs y aritmética de bits concentran los condicionales y los métodos
   largos también en el corpus bueno (`RxParser>>atom`, 53 líneas). ¿Exención firmada por zona con techos propios,
   o el mismo techo para todo?
8. **Tipos que son estructuras de datos.** Excepción de `kept-by-index` y del bucle indexado: por paquete declarado
   o por forma.
9. **Fábricas con nombre de dominio** en `no-static-method`: por forma en vez de por prefijo.
10. **Retirar `middle-man` / `pass-through`** como candidatas.
11. **Un corpus Java de referencia.** Todos los umbrales vienen de Smalltalk. ¿Hay un proyecto Java (propio o
    ajeno, con metaprogramación) que Fernando considere buen OOP para validar la traducción con el espejo?
12. **Releer antes de escribir fichas**: Cook 1992, Woolf, Wirfs-Brock y las columnas de Beck están [M] o [2]. P09,
    P16 y P24 dependen de eso.

## 6. Fuentes y solidez

| Origen | Qué sostiene acá | Solidez |
|---|---|---|
| **Texto leído en s1 [L]**: SBPP (Choosing Message, Dispatched Interpretation, Double Dispatch, Pluggable Behavior, Query Method, Boolean Property Setting, Collection Accessor, Enumeration, Equality, Constructor Method, Method Object, Execute Around, Collecting Parameter, Modifying Super, Delegation, Mediating Protocol, Variable State); Ingalls; Black, Schärli y Ducasse | Condición e intención de P01, P03, P05, P06, P07, P10, P11, P12, P14, P18, P19, P20, P21, P22 y la mitad de P02 | Alta para la intención. Beck escribe para un lenguaje sin tipos ni métodos privados: la huella Java es traducción mía y de s1 |
| **Medición s2 [C]** | Todas las cifras de §1 y los umbrales de §3 | Media-alta. Análisis léxico, no parser; las bolsas REFERENCIA / DUDOSO son un juicio previo de s2 confirmado en las colas; SR subestima lo abstracto; no midió cohesión, mutabilidad ni llamadas entre paquetes |
| **De memoria en s1 [M]** | Whole Value y "Where Do Objects Come From?" (P09); Null Object de Woolf (P04, en parte); Blue Book (P16, `subclassResponsibility`, dependencia); Wirfs-Brock y CRC (P08 en la intención, P24); detalle de Composed Method (P17) | Baja como cita. P08 y P17 se sostienen igual por la medición; P09, P16 y P24 no |
| **Segunda mano [2]** | Cook 1992 (P20), vía Black et al. | Media: la cifra de cancelados es de Black et al., leída |
| **Cuenta mía** | 72 `shouldNotImplement` contra 1.234 `subclassResponsibility` en `pharo/src` | Baja: `grep` crudo, incluye tests y paquetes fuera de las bolsas; solo orden de magnitud |
| **Java (§2) [M]** | Todo lo dicho de `Proxy`, `MethodHandle`, `LambdaMetafactory`, procesadores de anotaciones, ByteBuddy, ASM, Class-File API, agentes, records, `sealed`, value classes | No releído en esta sesión. Verificar versión y disponibilidad antes de apoyar una regla en ello |
| **cerco (r1 y lectura puntual)** | Qué regla existe y qué mira; `TypeTestReader.insideEquals`; `SourceTree` y `Generated` | r1 es lectura de código sin correr; mis dos comprobaciones fueron `grep`, no lectura completa |

Límites de este documento:

- **Los umbrales son de Smalltalk.** Una sentencia, un argumento o un método no pesan igual en Java (tipos,
  constructores, sobrecargas, checked exceptions). Ningún número de §3 se probó sobre código Java. Por eso el
  espejo es parte del primer paso y la decisión 11 existe.
- **Ocho producciones no tienen cifra propia** (P11 en su parte positiva, P12, P15, P16, P18, P19, P22, P24), y a
  P09 le falta la del tipo de valor; P06 y P13 tienen cifra solo aproximada al mecanismo. No se les inventó umbral.
- **P08 no distingue bueno de malo dentro de Smalltalk** (90,3 % contra 89,2 %): vale como línea de base contra la
  que el Java procedural se nota, no como medida de calidad fina.
- **La traducción de §2 no está validada contra ningún corpus Java**; es razonamiento por intención.
- No se reevaluó la evidencia de r2 a r6 (evasiones de agentes, estudios de LLM): lo "neutral" de §4.1 sigue en pie
  o no por esa evidencia, no por esta gramática.

## 7. Decisiones del usuario

1. **Interfaces selladas (2026-12-07): se mantienen.** `unpromised-member` y la superficie sellada siguen: guían el
   desarrollo, y nunca referenciar una implementación es buena práctica de objetos. P22 ("interfaz solo si hay
   reemplazo") se reinterpreta: la interfaz es el protocolo que se referencia, haya o no reemplazo. El costo de
   reenvíos e interfaces de un implementador (análisis §5.1) no se ataca quitando interfaces; las reglas nuevas no
   cuentan esas interfaces como abstracción hueca.
