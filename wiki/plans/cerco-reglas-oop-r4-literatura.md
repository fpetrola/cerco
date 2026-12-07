# r4 — Literatura de diseño OO convertida en criterios verificables

Segunda vuelta (2026-12-06) sobre `doc/reports/Smells que delatan modelos ausentes.md`. No repite lo ya cubierto
(Kerievsky, JOT 2013, JSS 2010 Type/State Checking, Lanza y Marinescu, TSE 2015 de clones, Clone Miner, casts de
Mastrangelo, Goetz/InfoQ, medición oozx); lo cita como "1ª vuelta".

**Nivel de evidencia.** **V** = fuente primaria abierta y leída en esta sesión. **S** = fuente secundaria abierta
(resumen, documentación de herramienta, diapositivas del autor, fragmento de búsqueda). **R** = recordado, no abierto:
verificar antes de citar afuera. **P** = propuesta o inferencia propia, sin validación publicada.

**Restricción técnica.** cerco usa `javaparser-core` 3.26.3 sin symbol solver (`pom.xml`). Columna "Tipos":
**N** = alcanza el AST más un índice de nombres del proyecto (lo que cerco ya hace); **T** = necesita resolución de
tipos real (receptor de una llamada, tipo de retorno de librería); **T~** = se aproxima bien con el índice de nombres.

**Clase de chequeo.** **Pres** = presencia u obligación (algo tiene que existir). **Proh** = prohibición.
**Prop** = proporción o perfil (sirve como trinquete: solo puede mejorar).

## 1. Lectura general

1. La literatura de métricas mide **cantidad de mecanismo OO** (herencia, overrides, ocultamiento), no calidad del
   modelo. Ninguna suite (QMOOD, MOOD, CK) tiene umbrales validados; las pocas cifras que circulan no tienen fuente.
   Sirven como **trinquete de proporción**, no como freno absoluto.
2. Lo más aprovechable para chequeos de presencia no son las métricas sino los **vocabularios estructurales**: los
   micro patterns de Gil y Maman dan definiciones binarias por clase, todas calculables sin tipos, y varias nombran
   exactamente el código "procedural con ropa de clase" (Cobol Like, Pool, Record, Data Manager, Function Pointer).
3. Los principios con definición formal publicada son pocos: Law of Demeter en forma de clase (Lieberherr), las
   reglas DDD de jMolecules, los once principios de Elegant Objects y las nueve reglas de Object Calisthenics. Casi
   todos son prohibiciones baratas; su efecto sobre un agente depende de que el mensaje nombre el modelo que falta.
4. Los detectores de abstracción ausente basados en métricas tienen precisión de consejo, no de freno: DECOR
   41–89 %, JMove ~61 %. Los que rinden más exigen estructura y repetición (1ª vuelta).
5. En duplicación, los detectores sintácticos llegan bien hasta Type-3 fuerte y a casi nada más allá: recall ≤ 5 % en
   clones con menos de 70 % de similitud y < 1 % en código de igual comportamiento escrito por separado. Lo que queda
   al alcance de un gate determinista es la **duplicación de firma y de uso**, no la semántica.
6. Visitor contra sealed + pattern matching: la literatura no da ganador. La propiedad común que un gate puede exigir
   es la **exhaustividad verificada por el compilador** (sección 4.4).

## 2. (a) Criterios positivos: métricas, huellas y uso real de la OO

### 2.1 Suites de métricas

| Métrica | Definición operativa | Detección (Tipos) | Umbral / validación | Qué empuja en un agente | Clase |
|---|---|---|---|---|---|
| QMOOD **NOP** (polymorphism) | Cantidad de métodos polimórficos (abstractos o redefinibles y redefinidos) por clase | Métodos `abstract`, de interfaz, o con `@Override` en algún subtipo del proyecto (N) | Sin umbral. Entra con +0,5 en Flexibility y −0,33 en Understandability (S) | Bien: interfaces con implementaciones. Esquive: interfaz de un solo implementador | Prop |
| QMOOD **ANA** (abstraction) | Promedio de ancestros por clase | Grafo `extends/implements` del proyecto (N) | Sin umbral | Esquive: jerarquías vacías (Taxonomy, Designator) | Prop |
| QMOOD **DAM** (encapsulation) | Atributos privados o protegidos / total | Modificadores de campos (N) | Ideal 1 | Trivial de cumplir; ya lo cubre `PublicMutableField` | Proh |
| QMOOD **MOA** (composition) | Campos cuyo tipo es una clase del proyecto | Tipo declarado contra el índice de nombres (N) | Sin umbral; +0,5 en Flexibility (S) | Bien: objetos que colaboran en lugar de primitivos. Es el inverso medible de primitive obsession | Prop |
| QMOOD **CAM** (cohesion, = CAMC) | Solapamiento de tipos de parámetros entre los métodos de una clase; no mira cuerpos | Firmas (N) | Sin umbral | Débil: se sube uniformando firmas | Prop |
| QMOOD **MFA**, **CIS**, **DCC**, **DSC**, **NOH**, **NOM** | Métodos heredados / total; métodos públicos; clases acopladas; tamaño | Firmas y grafo (N; DCC T~) | Sin umbral | Tamaño y acoplamiento; no distinguen modelo | Prop |
| MOOD **PF** | overrides reales / Σ por clase (métodos nuevos × descendientes) (S) | `@Override` de métodos de clases del proyecto (N) | "≥ 10 %" según una fuente sin nombre; Abreu y Melo: muy por encima de 10 % reduce el beneficio (S) | No cuenta implementación de interfaces: en Java moderno hay que adaptarlo | Prop |
| MOOD **MHF / AHF** | 1 − visibilidad media de métodos / atributos | Modificadores (N) | MHF 8–25 %, AHF ideal 100 % (S, sin fuente) | AHF trivial; MHF alto premia clases cerradas | Prop |
| MOOD **MIF / AIF / CF** | Heredados / disponibles; acoplamientos reales / posibles | Grafo (N; CF T~) | MIF 20–80 %, AIF 0–48 %, CF ≤ 12 % (S, sin fuente) | Sin dirección clara | Prop |
| MOOD2 **AHEF / OHEF** | Clases que **usan** un miembro / clases que **pueden** verlo | Uso por nombre contra visibilidad (T~) | 1 = visibilidad justa; cerca de 0 = demasiado abierta (S) | Bien: cerrar visibilidad. Es Parnas hecho número y coincide con la superficie sellada | Prop |
| Martin **A, I, D** | A = tipos abstractos / tipos del paquete; I = Ce/(Ca+Ce); D = \|A + I − 1\| | `PackageGraph` ya da Ca y Ce (N) | D cerca de 0; "zone of pain" = estable y concreto (R). Sin validación empírica fuerte (R) | Bien: los paquetes de los que muchos dependen tienen que exponer abstracciones. Esquive: interfaces espejo 1:1 | Prop |
| CK **WMC, DIT, NOC, CBO, RFC, LCOM** | Clásicas | N salvo CBO/RFC (T~) | Predicen defectos, no diseño (Basili, Briand y Melo 1996, R). DECOR usa DIT = 1 como "NoInheritance" (S) | Tamaño y acoplamiento | Prop |
| Lorenz y Kidd **NOO, NOA, SIX** | Métodos redefinidos, agregados; SIX = NOO × DIT / métodos | `@Override` (N) | SIX > 15 % sospechoso de subclase que no especializa (R) | Señala herencia por reuso | Proh |
| **LCOM4** (Hitz y Montazeri) | Componentes conexas del grafo método–campo–método | AST de la clase (N); cerco ya tiene `Cohesion` | > 1 = clase partible; CodeScene lo usa (1ª vuelta) | Bien: Extract Class. Esquive: un método que toca todo, o partir en clases anémicas | Proh |
| **TCC / LCC** (Bieman y Kang 1995) | Pares de métodos que comparten campo / pares posibles | AST (N), excluyendo accesores y constructores (R) | TCC < 1/3 en God Class (1ª vuelta) | Igual que LCOM4 | Prop |

Fuentes: Bansiya y Davis, "A Hierarchical Model for Object-Oriented Design Quality Assessment", IEEE TSE 28(1), 2002
(definiciones y ecuaciones vía [documentación de Sema](https://semasoftwarehelp.freshdesk.com/support/solutions/articles/48000957275-design-quality-indicators), S; las fuentes secundarias discrepan en NOP y MFA);
MOOD y MOOD2 vía [Aivosto](https://www.aivosto.com/project/help/pm-oo-mood.html) (S), que aclara que los rangos "have been suggested" sin fuente; Harrison, Counsell y Nithi, IEEE TSE 24(6), 1998 (R); Martin, "OO Design Quality Metrics", 1994 (R).

**Conclusión para cerco.** Ninguna de estas métricas sirve como umbral fijo. Tres sirven como **proporción con
trinquete por paquete**: A de Martin, MOA de QMOOD (campos de tipo del proyecto contra campos primitivos o `String`)
y un PF adaptado a interfaces. La medición local de la 1ª vuelta ya mostró que dos proporciones parecidas separan:
tipos que extienden o implementan algo (26,10 por mil líneas en `emulator` contra 1,05–15,56) y métodos
`accept`/`visit*` (37,59 contra 0–2).

### 2.2 Micro patterns (Gil y Maman, OOPSLA 2005)

Definiciones de la tabla 1 de Singer et al. (SCAM 2008), que reproduce el catálogo; prevalencia medida en el corpus
de ese paper, donde el 57 % de las clases cae en algún patrón (75 % en el corpus original)
([Singer, SCAM 2008](https://www.dcs.gla.ac.uk/~jsinger/pdfs/scam08.pdf), V).

| Micro pattern | Definición | % | Lectura para un gate OOP | En cerco hoy (por nombre) |
|---|---|---|---|---|
| **Cobol Like** | Un solo método estático, sin miembros de instancia | 1,2 | Procedimiento con ropa de clase | `NonPrivateStaticMethod` |
| **Pool** | Solo campos `static final`, sin métodos | 2,3 | Bolsa de constantes: falta un enum o tipo | `ConstantHolder` |
| **Common State** | Todos los campos son estáticos | 1,6 | Módulo global | `MutableStaticField` |
| **Stateless** | Sin campos salvo `static final` | 9,0 | Ambiguo: Strategy legítima o utilitario instanciable | backlog `stateless-instance` |
| **Function Pointer** | Un solo método público de instancia, sin campos | 1,8 | Legítimo si implementa una interfaz del proyecto; si no, función suelta | — |
| **Function Object** | Un solo método público de instancia y al menos un campo | 3,8 | Command/Strategy: señal positiva | — |
| **Record** | Todos los campos públicos, sin métodos | 0,5 | Datos sin comportamiento | `DataWithoutBehaviour` |
| **Data Manager** | Todos los métodos son getters o setters | 1,3 | Modelo anémico | `DataWithoutBehaviour` |
| **Sink** | Sus métodos no propagan llamadas a otra clase | 12,6 | Hoja; neutro | — |
| **Immutable** | Varios campos asignados una sola vez, en la construcción | 3,4 | Value object: señal positiva | — |
| **Canopy / Box / Compound Box** | Un campo de instancia (inmutable / mutable / no primitivo) | 3,5 / 5,0 / 4,2 | Wrapper: es la forma que produce "wrap all primitives" | — |
| **Implementor / Overrider / Extender** | Subclase que implementa abstractos / redefine / solo agrega | 13,0 / 7,7 / 3,5 | Polimorfismo en uso; Extender puro = herencia por reuso | — |
| **Outline** | Dos o más métodos invocan un método abstracto sobre `this` | 0,8 | Template Method presente | — |
| **Pure Type / Trait / State Machine** | Solo abstractos / abstracta sin estado / interfaz sin parámetros | 6,8 / 0,7 / 1,7 | Abstracciones declaradas | — |
| **Designator / Taxonomy / Joiner** | Interfaz vacía / vacía que extiende una / vacía que une varias | 0,3 / 3,8 / 0,8 | Marcadores: el esquive típico de un chequeo de "presencia de interfaz" | — |
| **Pseudo Class** | Clase abstracta que podría ser interfaz | 0,9 | Neutro | — |

Todas se calculan sin tipos (N); Sink, Implementor, Overrider y Extender necesitan el grafo de herencia del proyecto,
que el índice de nombres da. **Criterio derivado (P): perfil de micro patterns por paquete.** Proporción de clases
"degeneradas" (Cobol Like + Pool + Common State + Record + Data Manager + Function Pointer sin interfaz) contra clases
"con modelo" (Implementor, Overrider, Outline, Immutable, Function Object, Canopy). No hay estudio que valide ese
cociente como medida de diseño: la literatura posterior usa los micro patterns para predecir defectos o estabilidad
(1ª vuelta), no para juzgar OO. El aporte nuevo respecto de cerco es que los **marcadores vacíos** tienen nombre y
definición: cualquier regla de presencia tiene que descontarlos.

### 2.3 Nano-patterns (Singer et al., LDTA 2009)

17 propiedades binarias por método, en cuatro grupos ([Singer et al.](https://www.dcs.gla.ac.uk/~jsinger/pdfs/nanopatterns.pdf), V).
Las cuatro "de orientación a objetos" son **ObjectCreator** (26,5 % de los métodos del corpus), **FieldReader**
(51,4 %), **FieldWriter** (26,5 %) y **TypeManipulator** (usa casts o `instanceof`; 15,2 %). Otras: StraightLine
(sin ramas, 63,6 %), Leaf (no llama a nadie, 20,3 %), NoParams (39,2 %), Recursive (0,7 %).

- El caso de estudio comparó DaCapo con SPECjvm98 y **no logró separar** cuál es "más OO": cobertura similar; DaCapo
  crea más objetos y manipula más tipos, SPECjvm98 escribe más campos. Los autores admiten que el catálogo no mide
  redefinición ni distingue acceso por `this` del acceso a otro objeto (V).
- Regla de asociación reportada: FieldWriter ∧ StraightLine → NoReturn, es decir, el setter (V).
- **Lectura:** contar construcciones por método no mide orientación a objetos. Coincide con la medición oozx. Dos
  distinciones que los autores echan en falta sí son baratas y útiles (P): campo leído por `this` contra campo ajeno
  (ya es `ReachedThrough`), y **PureMethod** = ¬FieldWriter ∧ ¬ArrayWriter ∧ ¬ObjectCreator ∧ ¬ArrayCreator ∧ Leaf,
  que es la base de un chequeo de Command-Query Separation (sección 3.3).

### 2.4 Cuánto se usa de verdad la OO

| Estudio | Dato | Evidencia | Consecuencia para un gate |
|---|---|---|---|
| Tempero, Noble y Melton, ECOOP 2008 | En promedio 3 de cada 4 tipos se definen usando alguna forma de herencia (93 sistemas del Qualitas Corpus) | V, citado en la introducción del paper de 2013 | Un paquete nuevo donde casi ningún tipo extiende o implementa nada está fuera de lo normal en Java |
| Tempero, Yang y Noble, ECOOP 2013 ([preprint](https://www.cs.auckland.ac.nz/~ewan/qualitas/studies/inheritance/TemperoYangNobleECOOP2013-pre.pdf)) | 93 sistemas, más de 200.000 clases e interfaces. Mediana 34 % de las relaciones clase–clase tienen **downcall** (el padre llama un método que el hijo redefine). Mediana 76 % tienen **uso como subtipo**. "About two thirds" de las relaciones se necesitan para subtipado. Mediana 22 % son solo reuso (externo o interno) y 2 % solo reuso interno: reemplazables por composición | V | Tres usos legítimos medibles de `extends`: subtipo, downcall, reuso. Un `extends` sin ninguno de los dos primeros es candidato a composición |
| Milojković et al., ICPC 2015 ([diapositivas](https://scg.unibe.ch/download/softwarecomposition/2015-04-28-Milojkovic-ICPC2015.pdf)) | Dos corpus de ~130.000 clases (Java y Smalltalk): 24 % y 31 % de los métodos definen un selector polimórfico; 16 % y 24 % de los call sites son polimórficos; 90 % de ellos tienen menos de 12 y menos de 6 destinos. Smalltalk usa más polimorfismo que Java | V para las cifras; no se verificó qué columna es Java. Análisis estático por nombre de selector | Orden de magnitud: entre un sexto y un cuarto de las llamadas son polimórficas en código real. Sirve de referencia para una proporción, no de umbral |
| Zakharov y Bugayenko, 2024 ([arXiv 2410.05631](https://arxiv.org/abs/2410.05631)) | 28 frameworks Java perfilados en ejecución: 73 % de las invocaciones son a métodos de instancia, 12,2 % a estáticos, ~8 % a constructores | V; preprint; dinámico, no estático | El estilo procedural con estáticos es minoritario incluso en código optimizado |
| Medición propia oozx (1ª vuelta) | `accept`/`visit*` 37,59 por mil líneas en el módulo modelado contra 0–2; tipos que extienden o implementan 26,10 contra 1,05–15,56 | Local, un proyecto | La presencia del modelo separa; contar `instanceof` no |

No se encontró un índice publicado y validado de "cuán OO es un programa". Lo más cercano es el uso que hace DECOR
de `NoInheritance` (DIT = 1) y `NoPolymorphism` como componentes de Spaghetti Code y Functional Decomposition (4.2).

## 3. (b) Principios y heurísticas con definición operativa

### 3.1 Fuentes clásicas

**Riel (1996).** La 1ª vuelta cubrió las heurísticas 46–48 (case analysis), 51 (NOP override), 20, 13 y 14. Quedan
estas, verificables con el índice de nombres (texto en la [transcripción](http://www.vincehuston.org/ood/oo_design_heuristics.html), numeración secuencial, S):

| Riel | Definición operativa | Detección (Tipos) | Efecto en un agente | Clase |
|---|---|---|---|---|
| 37: una base no conoce a sus derivadas | Un tipo nombra en su cuerpo a un subtipo propio (campo, `new`, `instanceof`, cast, parámetro) | Grafo de herencia + nombres usados (N). Excepciones: `permits`, fábrica estática declarada | Bien: saca el despacho por subtipo del padre. Esquive: mover la fábrica a una clase suelta | Proh |
| 42: toda clase base es abstracta | `class A extends B` con `B` concreta del proyecto | N | Bien: interfaz + composición, o `B` abstracta con Template Method. Coincide con "no implementation inheritance" de Elegant Objects | Proh |
| 38: sin datos protegidos | Campo `protected` no final | N | Trivial | Proh |
| 34: la clase no conoce a quien la contiene | `A` tiene campo de tipo `B` y `B` tiene campo de tipo `A` (o colección de `A`) | Ciclo de campos entre tipos del proyecto (N) | Bien: rompe referencias de vuelta; puede empujar a pasar el contenedor por parámetro | Proh |
| 26: quien contiene, usa | Campo de tipo del proyecto al que la clase nunca le envía un mensaje: solo lo devuelve o lo pasa | Usos del campo en la clase (N) | Bien: detecta al portador de datos; es el complemento de `HandedOutWhole` | Proh |
| 27 y 15: los métodos usan la mayoría de los campos | LCOM4 / TCC (2.1) | N | Ver 2.1 | Prop |
| 44–45: datos comunes → clase contenida; datos y comportamiento comunes → base común | Grupos de campos de igual nombre y tipo en 2+ clases; si además comparten métodos clonados, base común | `KeptTogether` + `ClonedMethod` cruzados (N) | Bien: el mensaje elige Extract Class o Extract Superclass con fundamento citado | Pres |
| 49: no convertir objetos en subclases | Subclase con una única instanciación en el proyecto y sin estado ni override propio | Conteo de `new` por nombre (N) | Riesgo: choca con Strategy/State de instancia única; solo consejo | Proh |
| 58: sin funciones o datos globales | Estáticos mutables y métodos estáticos no privados | Ya existe (`MutableStaticField`, `NonPrivateStaticMethod`) | — | Proh |

**Object Calisthenics (Bay).** Las nueve reglas ya están en la 1ª vuelta. Dato nuevo: existieron como reglas
automáticas para PHP ([phpcs-calisthenics-rules](https://github.com/object-calisthenics/phpcs-calisthenics-rules), hoy
abandonado en favor de reglas PHPStan, S), con sniffs `MaxNestingLevel`, `NoElse`, `OneObjectOperatorPerLine`,
`PropertyPerClassLimit` y `ForbiddenPublicProperty`. No se encontró ningún estudio que mida su efecto. Las dos que
exigen **presencia** de un tipo siguen sin detector publicado: regla 3 (wrap primitives) y regla 4 (first-class
collections: "a class holding a collection holds no other fields").

**Elegant Objects (Bugayenko).** Los once principios, textuales de [elegantobjects.org](https://www.elegantobjects.org/) (V):

| Principio | Chequeo (Tipos) | En cerco hoy (por nombre) | Clase |
|---|---|---|---|
| No null | Literal `null` devuelto, pasado o comparado (N) | `NullReturn`, `AbsenceAsState` | Proh |
| No code in constructors | Constructor con algo más que asignaciones `this.x = x` y delegación `this(...)` (N) | — | Proh |
| No getters and setters | Método `getX`/`setX` que solo devuelve o asigna un campo (N) | `Accessor`, `SetFromOutside`, `DataWithoutBehaviour` | Proh |
| No mutable objects | Campo de instancia no `final`, o asignado fuera del constructor (N) | — | Prop |
| No readers, parsers, controllers, sorters, and so on | Nombre de clase terminado en sufijo de agente (`-er`, `-or`, Manager, Util) (N) | `UtilityClassName` (parcial) | Proh |
| No static methods, not even private ones | Método `static` (N) | `NonPrivateStaticMethod` (parcial: deja pasar los privados) | Proh |
| No instanceof, type casting, or reflection | `instanceof`, cast a referencia, `java.lang.reflect`, `getClass()` (N) | `InstanceOfDispatch`, `CastDispatch` | Proh |
| No public methods without a contract (interface) | Método público sin `@Override` de una interfaz (N) | `UnpromisedMember` | Pres |
| No statements in test methods except assertThat | Fuera de alcance | — | — |
| No ORM or ActiveRecord | Imports prohibidos (N) | backlog `layer-order` | Proh |
| No implementation inheritance | `extends` de clase concreta del proyecto (N) = Riel 42 | — | Proh |

Evidencia: es una posición de autor sin validación empírica. El único dato cercano es del mismo autor (12,2 % de
invocaciones estáticas en 28 frameworks, 2.4). cerco ya cubre seis de los once; faltan constructores con código,
inmutabilidad y herencia de implementación.

**GRASP (Larman, R).** Operables: **Information Expert** = el método va donde están los datos que usa (es Feature
Envy leído al revés; detectores en 4.1). **Creator** = `B` crea `A` si `B` contiene o agrega `A`, lo registra, lo usa
de cerca o tiene sus datos de inicialización; chequeo (P): un `new A(...)` en una clase que no guarda `A` en un campo
ni lo devuelve como resultado propio, repetido en 4+ clases, es lo que el backlog llama `constructed-everywhere`.
**Polymorphism** = "no preguntar por el tipo": cubierto. **Pure Fabrication** e **Indirection** legitiman clases que
no son del dominio: son la excepción que hay que dejarle a la persona, no chequear. **Protected Variations** = punto
de variación detrás de una interfaz: es la versión de diseño de la A de Martin.

### 3.2 SOLID: LSP e ISP

| Criterio | Definición operativa | Detección (Tipos) | Validación | Efecto en un agente | Clase |
|---|---|---|---|---|---|
| LSP: override que rehúsa | Método con `@Override` cuyo cuerpo es vacío, devuelve una constante neutra, o solo hace `throw new UnsupportedOperationException` (o similar) | AST (N). `OverriddenToNothing` ya cubre el vacío; falta la rama `throw` | Designite Rebellious Hierarchy y Riel 51 (1ª vuelta), sin precisión publicada | Bien: partir la interfaz o sacar al subtipo de la jerarquía. Esquive: dejar un cuerpo con una línea inútil | Proh |
| LSP: Refused Bequest | Subclase que usa o redefine menos de un tercio de lo heredado y no es chica (Lanza y Marinescu, 1ª vuelta) | Usos de miembros heredados (T~) | Ligu et al., ICSM 2013: el análisis estático solo marca jerarquías sospechosas y hace falta ejecutar los tests para confirmar; el smell no puede darse en clases abstractas ni interfaces ([resumen](https://www.academia.edu/7927301/Identification_of_Refused_Bequest_Code_Smells), S) | Solo consejo | Prop |
| Herencia solo por reuso | `class A extends B` donde `A` no redefine nada de `B` y ningún sitio del proyecto declara una variable, parámetro, campo o retorno de tipo `B` que reciba un `A` | Índice de nombres: ¿`B` aparece como tipo declarado fuera de cláusulas `extends`? (N, aproximado) | Tempero 2013: mediana 22 % de las relaciones son solo reuso (V) | Bien: composición. Riesgo: frameworks que exigen heredar | Proh |
| ISP: uso parcial (IUC) | Para una interfaz `I` con `n` métodos y clientes `c`: promedio sobre clientes de (métodos de `I` que usa `c`) / `n`. Métrica SIUC de Perepletchikov, usada como IUC por Romano y Pinzger | Llamadas sobre variables declaradas de tipo `I` (N: el tipo declarado alcanza) | Romano y Pinzger: en 10 sistemas Java, IUC es la métrica de mayor correlación con la cantidad de cambios de la interfaz (fragmento de búsqueda, S). Sin umbral publicado | Bien: Extract Interface por rol de cliente. Esquive: interfaces de un método sin concepto | Prop |
| ISP: implementador que rehúsa | Implementación de un método de `I` que es vacía o lanza unsupported, en 1+ implementadores | Igual que la primera fila (N) | — | Es la señal más barata de interfaz gorda y une LSP con ISP | Proh |
| Interfaz de un solo implementador | Interfaz del proyecto con exactamente un implementador y ningún uso como tipo en una firma pública | Grafo (N) | Sin fuente; anti-esquive (P) | Descuenta las interfaces creadas para subir una proporción | Proh |

### 3.3 Mensajes entre objetos

**Law of Demeter, forma de clase** (Lieberherr; [formulación general](https://www2.ccs.neu.edu/research/demeter/demeter-method/LawOfDemeter/general-formulation.html), V). Un método `f` solo
puede llamar métodos de: la clase de `this`; las clases de sus argumentos; las clases "parte inmediata" de su clase,
tanto **almacenadas** (tipos de los campos) como **calculadas** (tipos de retorno de los métodos propios); y las
clases de los objetos que `f` crea. La **forma de objeto** es la regla que los autores quieren de verdad, pero
"whether a program satisfies the object form is undecidable"; proponen verificarla en ejecución. Costo reconocido por
el propio Lieberherr: lleva a interfaces angostas por método y **anchas por clase**, porque obliga a agregar muchos
métodos auxiliares de delegación.

- Detección: la forma de clase necesita el tipo de cada receptor (T). La aproximación sintáctica (cadenas
  `a.b().c()` y accesos a campos ajenos) es lo que hacen PMD y `ReachedThrough`.
- Evidencia: correlacional y no mejor que CBO o RFC (Guo et al., 1ª vuelta).
- Efecto en un agente: el esquive es el **Middle Man** (un delegador por cada punto de la cadena). Por eso LoD solo
  rinde junto a `MiddleMan` y a la agregación por camino repetido que propuso la 1ª vuelta.

**Tell-Don't-Ask** (Hunt y Thomas; Fowler, R). Sin definición formal publicada. La operativa más usada (P): un
método consulta el estado de otro objeto, decide con ese valor y después le ordena algo al mismo objeto. cerco ya
tiene `AskThenTell`, `ToldOneByOne` y `StateAskedAcrossMethods`. No se encontró detector con precisión medida.

**Command-Query Separation** (Meyer, R). Un método es consulta (devuelve y no modifica estado observable) o comando
(modifica y no devuelve).

| Variante | Definición operativa | Detección (Tipos) | Validación | Clase |
|---|---|---|---|---|
| Consulta con efecto | Método no `void` que asigna un campo de `this`, o llama a un método `void` del proyecto sobre un campo | AST + un nivel de llamadas a privados (N) | Sin estudio. Las excepciones son conocidas: builders fluidos que devuelven `this`, `Iterator.next`, `pop`, caché perezoso | Proh |
| Getter impuro | Nombre `get*`/`is*`/`has*` con asignación a campo | AST (N) | Antipatrones lingüísticos LAPD: 72 % de precisión promedio (1ª vuelta) | Proh |
| Comando que informa | Método `void` del proyecto cuyo efecto se consulta enseguida con otro método del mismo receptor | Pares de llamadas (N); es `SaidInTwoCalls` | — | Proh |

La pureza exacta necesita análisis de punteros: Sălcianu y Rinard (VMCAI 2005) definen puro como "no muta nada que
existiera antes de la llamada" y permiten mutar objetos recién creados ([paper](https://people.csail.mit.edu/rinard/paper/vmcai05.purity.pdf), S). Un estudio posterior reporta que entre 24 % y 44 % de los
métodos de librerías Java son puros (fragmento de búsqueda, S). La aproximación sintáctica es PureMethod de los
nano-patterns (2.3). El backlog de cerco ya tiene `query-with-effects`. Efecto en un agente: partir en consulta y
comando es una transformación local y difícil de falsear, salvo devolviendo el resultado por un campo, que es
justamente `buffered-between-calls` del backlog.

### 3.4 Información y dominio

**Information hiding** (Parnas 1972, R): cada módulo esconde una decisión de diseño que puede cambiar. Operativas:
(1) AHEF/OHEF de MOOD2: visibilidad declarada contra visibilidad usada (2.1); cerco lo ataca por otro lado con la
superficie sellada. (2) **Representación filtrada** (P): un método público devuelve o recibe el tipo de colección
del campo que la guarda (`Map<String, List<X>>`); con el AST alcanza (N), y es `HandedOutWhole` más la first-class
collection de Calisthenics. (3) Abstracción con fuga: tipos de librería en firmas públicas de un paquete de dominio (N).

**Patrones tácticos de DDD.** El único conjunto de reglas ejecutables encontrado es `JMoleculesDddRules`
([fuente](https://github.com/xmolecules/jmolecules-integrations/blob/main/jmolecules-archunit/src/main/java/org/jmolecules/archunit/JMoleculesDddRules.java), V), que verifica cuatro cosas sobre tipos **declarados** como aggregate, entity o value object:

| Regla jMolecules | Traducción a cerco (Tipos) | Clase |
|---|---|---|
| "Aggregates only refer to entities that are declared to be part of it" | Necesita la declaración de pertenencia | Pres |
| "References to other aggregates are established via Associations or identifier references" | Un aggregate no tiene un campo del tipo de otro aggregate: guarda su id (N con declaración) | Proh |
| "Annotated identifiables do have an identifier" | Toda entity declara un campo de identidad | Pres |
| "Value objects and identifiers do not refer to identifiables" | Un value object no tiene campos de tipo entity | Proh |

Lo importante es el **mecanismo**: el rol lo declara una persona y la herramienta verifica las obligaciones del rol.
Encaja con la superficie sellada: la propuesta de un tipo público nuevo podría decir el rol (value, entity, service,
policy) y cerco exigir lo que el rol implica (P):

- **value**: todos los campos `final`, sin setters, `equals`/`hashCode` (o `record`), sin campos de tipo entity,
  y al menos un método que no sea accesor (si no, es `DataWithoutBehaviour`);
- **entity**: un campo de identidad, y sus campos mutables solo se asignan en métodos propios;
- **service / policy**: implementa una interfaz del proyecto, sin estado mutable.

**Anemic domain model** (Fowler, R). No se encontró ningún estudio que valide un detector. Existen reglas de
herramienta sin evaluación: el detector de `cha-cli` (clase con 2+ campos y sin comportamiento **emparejada con un
servicio** en otro lado) y una regla ESLint que marca entidades cuyos únicos miembros son getters y setters, con un
mínimo configurable de métodos de negocio (fragmentos de búsqueda, S). La definición por pares de la 1ª vuelta
(Data Manager más un llamador dominante de sus accesores) sigue siendo la mejor disponible y es P.

## 4. (c) Detección de polimorfismo y abstracciones ausentes

Type/State Checking (JSS 2010), Strategy/Null Object (IST 2012, 2015), primitive obsession (Pengő y Gál), data clumps
(Zhang, Baumgartner) y los smells de Suryanarayana están en la 1ª vuelta. Acá va lo que faltaba.

### 4.1 Move Method y Extract Class

| Detector | Algoritmo | Tipos | Validación | Uso posible en cerco |
|---|---|---|---|---|
| JDeodorant Move Method (Tsantalis y Chatzigeorgiou, IEEE TSE 2009) | Conjunto de entidades de un método (campos y métodos que usa) contra el de cada clase; distancia de Jaccard; se propone mover si otra clase queda más cerca que la propia | T (dueño de cada miembro usado); T~ con índice de nombres | R para el algoritmo. Como línea de base de JMove queda muy por debajo (fila siguiente) | Es Feature Envy con destino: el mensaje puede nombrar la clase a la que pertenece el método |
| JMove (Sales, Terra, Valente et al.) | Similitud entre el conjunto de dependencias estáticas del método y el de los métodos de cada clase | T~ | Precisión media 60,63 % y recall 81,07 % en 14 sistemas; supera a JDeodorant en 129 % de precisión y 49 % de recall. La verdad es sintética: métodos movidos a propósito que hay que devolver (disertación UFMG, fragmento, S) | Precisión de consejo, no de freno |
| Methodbook (Bavota et al., IEEE TSE 2014) | Relational Topic Model sobre texto y llamadas: los "amigos" del método; destino = clase con más amigos ([preprint](https://www.cs.wm.edu/~denys/pubs/TSE-MethodBook-PREPRINT.pdf)) | Modelo probabilístico | Cifras no leídas | No es determinista: descartado |
| JDeodorant Extract Class (Fokaefs et al., JSS 2012) | Clustering jerárquico aglomerativo de los miembros de una clase por distancia de Jaccard entre conjuntos de entidades; cada cluster cohesivo es una clase candidata | N (dentro de una clase) | Evaluado con desarrolladores en tres sistemas; cifras no leídas (S) | Es LCOM4 con propuesta: los componentes conexos **son** las clases a extraer. `Cohesion` ya tiene el insumo |
| LLM sin pista | — | — | 0 de 20 oportunidades de Extract Class encontradas; con la categoría y el lugar nombrados, de 15,6 % a 86,7 % (Liu et al., 1ª vuelta) | El mensaje tiene que traer el grupo de miembros a extraer, no solo "baja cohesión" |

Qué empuja: Move Method real si el mensaje nombra el destino. El esquive es pasar el objeto entero y volver a
preguntarle, que cae en `ReachedThrough` y `AskThenTell`.

### 4.2 Functional Decomposition y los antipatrones de DECOR

Resultados de DECOR sobre Xerces 2.7.0, 513 clases ([diapositivas FASE 2008 de los autores](https://www.slideshare.net/slideshow/fase08ppt/18577401), V para la tabla;
Moha et al., IEEE TSE 36(1), 2010):

| Antipatrón | Reales | Detectados | Precisión | Recall |
|---|---|---|---|---|
| Blob | 39 | 44 | 88,6 % | 100 % |
| **Functional Decomposition** | 15 | 29 | **51,7 %** | 100 % |
| Spaghetti Code | 46 | 76 | 60,5 % | 100 % |
| Swiss Army Knife | 23 | 56 | 41,1 % | 100 % |

- **Rule card de Spaghetti Code** (V): `((LongMethod ∩ NoParameter) ∩ (NoInheritance ∪ NoPolymorphism)) ∩
  (ProceduralName ∪ UseGlobalVariable)`, con `NoInheritance` = DIT 1, `ProceduralName` = nombre de clase con Make,
  Create, Exec, y `LongMethod`, `NoParameter` como métricas "very high".
- **Rule card de Functional Decomposition** (R): una clase principal sin herencia ni polimorfismo y con nombre de
  función (Make, Create, Exec, Init…), **asociada a muchas** clases de un solo método con campos privados.
- Lectura: las reglas están calibradas para recall total y la mitad de lo que marcan es falso. Lo reutilizable no es
  la regla compuesta sino sus **átomos**, que son chequeos de ausencia de OO ya definidos: `NoInheritance`,
  `NoPolymorphism`, `ProceduralName`, `ClassOneMethod`, `UseGlobalVariable`, `NoParameter` (método largo sin
  parámetros: trabaja sobre estado global o campos).
- Efecto en un agente: renombrar la clase apaga `ProceduralName`; por eso el nombre nunca debe ser condición
  necesaria, solo agravante.

### 4.3 Detección de patrones para verificar presencia

| Herramienta | Técnica | Validación | Límite |
|---|---|---|---|
| DPD (Tsantalis et al., IEEE TSE 32(11), 2006) | Similarity scoring entre el grafo del sistema y el del patrón; tolera variantes | JHotDraw, JRefactory, JUnit: sin falsos positivos reportados y pocos falsos negativos (fragmento, S) | State y Strategy tienen la misma estructura y se reportan juntos (R). Trabaja sobre bytecode |
| Detectores con aprendizaje (Nazar et al.) | Features + clasificador | ~74–80 % de precisión, 71–79 % de recall (fragmento, S) | No determinista |

**Para cerco no hace falta un detector general.** Verificar que un Visitor existe es estructural y exacto (P): una
interfaz `V` con 2+ métodos de un parámetro cuyos tipos son subtipos de una misma raíz `R` del proyecto; `R` declara
`accept(V)`; cada subtipo concreto lo implementa llamando a un método de `V` con `this`. Todo con el índice de
nombres (N). Lo mismo para Composite (un subtipo de `R` con un campo colección de `R`), State/Strategy (campo de tipo
interfaz del proyecto con 2+ implementaciones, usado por delegación) y Template Method (el micro pattern Outline).
La pregunta útil no es "¿hay un Visitor en el proyecto?" sino **"esta jerarquía, que se interroga desde afuera,
¿tiene el suyo?"**: presencia condicionada a una necesidad detectada. La presencia incondicional ("todo módulo debe
tener N visitors") se cumple con un Visitor decorativo.

### 4.4 Visitor contra sealed types con pattern matching: qué postura toma un gate OOP

Evidencia nueva: Emir, Odersky y Williams, "Matching Objects with Patterns" (ECOOP 2007; [informe técnico](https://infoscience.epfl.ch/record/98468/files/MatchingObjectsWithPatterns-TR.pdf), V)
comparan seis técnicas con nueve criterios. Tabla 1 del paper (+ bueno, o intermedio, – malo):

| Criterio | Descomposición OO (método virtual) | Visitor | Type test + cast | Typecase | Case classes |
|---|---|---|---|---|---|
| Código de armado | – | – | + | + | + |
| Matches simples | o | – | – | + | + |
| Matches profundos | – | – | – | o | + |
| Independencia de la representación | + | o | – | – | – |
| Extensible en variantes | – | – | + | + | + |
| Extensible en operaciones | + | – | – | – | – |

Los autores aclaran que es "more a snapshot than a definitive judgment", en un solo lenguaje. Dos lecturas: el Visitor
sale mal en concisión y en extensibilidad; y el pattern matching sobre clases de datos **pierde independencia de la
representación**, que es el argumento de encapsulamiento. Goetz (1ª vuelta) y JEP 441 (R: un `switch` sobre un tipo
sellado sin `default` no compila si falta un caso) completan el cuadro.

**Postura propuesta (P; es decisión de diseño, no resultado de la literatura).** Lo que un gate puede exigir sin
tomar partido es que toda decisión por tipo sobre una jerarquía del proyecto sea **exhaustiva por construcción**:

| Situación | Forma aceptada | Forma rechazada |
|---|---|---|
| La operación es del concepto del subtipo | Método polimórfico | Cualquier test de tipo |
| La operación es del cliente; la jerarquía tiene comportamiento o estado encapsulado | Visitor / double dispatch | `instanceof`, cast, `switch` de patrones |
| Jerarquía `sealed` de `record`s sin comportamiento (datos cerrados) | `switch` de patrones **sin `default`**, en un solo lugar por operación | Cadena `instanceof`; `switch` con `default`; el mismo `switch` en 2+ tipos |
| Jerarquía de librería o no sellable | Adaptador único en el borde | Tests dispersos |

Chequeo: `switch` con patrones de tipo sobre una jerarquía del proyecto que tiene `default`, o cuya raíz no es
`sealed`, o cuyos casos son clases con métodos no accesores (N). Deja al agente dos caminos legítimos y cierra el
tercero, que es el que toma por defecto. Esquive previsible: declarar `sealed` + `record` todo el dominio para
habilitar `switch` en todos lados; lo frena la condición "un solo lugar por operación" (`EnumDecidedAcross` y
`ConditionRepeated` extendidas a patrones de tipo) y `DataWithoutBehaviour`.

## 5. (d) Duplicación más allá del texto

### 5.1 Qué cuenta y hasta dónde llega la detección sintáctica

Tipos según BigCloneBench, tal como los usa el paper de SourcererCC ([arXiv 1512.06448](https://arxiv.org/abs/1512.06448), V): T1 idéntico salvo formato; T2
con identificadores y literales renombrados; T3 con sentencias agregadas o quitadas, partido por similitud sintáctica
en VST3 (90–100 %), ST3 (70–90 %), MT3 (50–70 %) y WT3/T4 (0–50 %: la "zona" semántica). Recall en BigCloneBench:

| Herramienta (configuración) | T1 | T2 | VST3 | ST3 | MT3 | WT3/T4 | Precisión |
|---|---|---|---|---|---|---|---|
| NiCad (≥ 6 líneas, renombrado ciego, 70 %) | 100 | 100 | 100 | 95 | 1 | 0 | 89–96 % con clones artificiales (citado) |
| SourcererCC (≥ 6 líneas, bolsa de tokens, 70 %, por función) | 100 | 98 | 93 | 61 | 5 | 0 | 91 % (muestra de 390 pares) |
| CCFinderX (≥ 50 tokens) | 100 | 93 | 62 | 15 | 1 | 0 | 60–72 % (citado) |
| Deckard (≥ 50 tokens, 85 %) | 60 | 58 | 62 | 31 | 12 | 1 | hasta 93 % (citado) |
| iClones | 100 | 82 | 82 | 24 | 0 | 0 | baja |

- **Techo de lo sintáctico.** En código de igual comportamiento escrito por separado ("simions"), el mejor detector
  logró menos de 1 % de recall completo y menos de 10 % parcial (ConQAT 0,1 % y 3,2 %; Deckard 0,8 % y 9,7 %)
  (Juergens, Deissenboeck y Hummel, CSMR 2010, [PDF](https://teamscale.com/hubfs/26978363/Publications/2010-code-similarities-beyond-copy-paste.pdf), V). Wagner et al. (PeerJ CS 2016) confirman que la mayoría
  de las diferencias entre clones funcionales están fuera del alcance de los detectores (S).
- **Consecuencia.** Un agente que reescribe en vez de copiar produce MT3 y WT3: lo que los detectores no ven. La
  duplicación típica de LLM hay que buscarla en **firma, forma y uso**, no en tokens.

### 5.2 Duplicación de estructura, interfaz y concepto

| Criterio | Definición operativa | Detección (Tipos) | Validación | Efecto en un agente | Clase |
|---|---|---|---|---|---|
| Interfaces similares: **IIS / IIC** (Abdeen et al., [arXiv 1302.2657](https://arxiv.org/abs/1302.2657), V) | Firma idéntica = mismo retorno, nombre y lista de tipos de parámetros. IIS mide el solapamiento de firmas entre interfaces; IIC, firmas clonadas. Ejemplo: 3 firmas idénticas repetidas en 4 interfaces de Vuze | Conjuntos de firmas (N) | JBoss, Vuze, Hibernate: hay interfaces con más de la mitad de sus métodos compartidos con otra; sin precisión | Bien: interfaz común o subinterfaz. Esquive: renombrar métodos | Proh |
| **Alternative Classes with Different Interfaces** (Fowler) | Dos clases del proyecto sin supertipo común con k+ métodos de igual firma **salvo el nombre**, o de igual nombre salvo los tipos | Firmas normalizadas (N); backlog `parallel-interfaces` | Sin detector publicado con precisión (búsqueda sin resultado) | Bien: Extract Interface o unificar. Es el clon que deja un agente al recrear un tipo que ya existía | Proh |
| **Duplicate Abstraction** (Suryanarayana et al.) | Dos tipos con el mismo nombre simple en paquetes distintos, o con el mismo conjunto de campos (nombre y tipo) | Índice de tipos (N); `KeptTogether` cubre los campos | Sin cifras | Igual | Proh |
| **Estructuras paralelas** | Para cada subtipo `XFoo` de una raíz hay un `XBar` de otra; o dos `switch`/mapas con el mismo conjunto de claves | Pares de prefijos entre jerarquías; conjuntos de `case` (N). `MapsKeyedAlike` y `EnumDecidedAcross` cubren parte | HIST detecta Parallel Inheritance solo con historial (1ª vuelta) | Bien: fusionar jerarquías o Visitor. Riesgo: Abstract Factory legítima | Proh |
| **Clon de uso de API** (P; idea del "action filter" de Oreo, Saini et al., FSE 2018, R) | Dos métodos con la misma bolsa (o secuencia) de nombres de métodos llamados y campos accedidos, con 4+ acciones y Jaccard ≥ 0,7, aunque el resto del texto difiera | Nombres de llamadas (N; sin receptor hay homónimos) | Oreo usa el filtro como primera etapa, no como veredicto; sin precisión propia | Bien: es el único proxy barato de MT3. Señala Extract Method con parámetro, Template Method o Strategy según la diferencia (tabla de TSE 2015, 1ª vuelta) | Proh |

### 5.3 Técnicas deterministas

| Técnica | Qué ve | Costo con JavaParser | Notas |
|---|---|---|---|
| Hash de subárbol AST (CloneDR, Baxter et al. 1998, R) | T1, T2 con normalización de hojas | Bajo (N) | Un hash por método y por bloque de 3+ sentencias. Es lo que hace `ClonedMethod` según su nombre; r1 lo confirma |
| Shingles de tokens normalizados (CPD, NiCad, SourcererCC) | T1 a ST3 | Bajo (N) | Umbral publicado y medido: 70 % de solapamiento, mínimo 6 líneas, por función (V). Renombrado ciego sube recall y baja precisión |
| Ventanas de sentencias normalizadas | T3 por huecos | Bajo (N) | `RepeatedStatements`. En oozx **no separó** módulos (2,82 contra 2,57): por sí sola no distingue modelo |
| PDG / slicing (Komondoor y Horwitz 2001; Krinke 2001, R) | Sentencias reordenadas o intercaladas | Alto: flujo de datos y de control; JavaParser no lo trae | No recomendable para un hook que corre en cada edición |
| Bolsa de llamadas (uso de API) | MT3 parcial | Bajo (N) | Fila "clon de uso de API" |
| Conjuntos de firmas | Clases e interfaces duplicadas | Muy bajo (N) | IIS / IIC |
| Frequent itemsets de "tokens de concepto" (Clone Miner) | Clones estructurales | Medio | 1ª vuelta |

Regla práctica que sale de TSE 2015 (1ª vuelta) y de este cuadro: el valor no está en encontrar más clones sino en
**clasificar la diferencia** para que el mensaje nombre la abstracción. Solo el 14 % de los clones T2/T3 se arregla
con Extract Method simple; el resto pide Template Method, Strategy o un supertipo.

## 6. Los 15 criterios que más prometen para cerco

Orden por (empuja a una abstracción real) × (difícil de esquivar) × (barato sin resolución de tipos). Todos son N.

| # | Criterio | Clase | Base | Por qué primero / riesgo |
|---|---|---|---|---|
| 1 | **Despacho exhaustivo por construcción**: toda decisión por tipo sobre una jerarquía del proyecto es método virtual, Visitor o `switch` sellado sin `default` y en un solo lugar | Pres + Proh | 4.4; Emir et al. (V); JSS 2010 | Cierra la reescritura `instanceof` → `switch` → mapa. Es postura, no hallazgo: la tiene que firmar una persona |
| 2 | **Visitor (o método polimórfico) presente donde la jerarquía se interroga desde afuera** en 2+ archivos; la presencia se verifica por estructura (`accept` + interfaz visitante) | Pres condicionada | 4.3; medición oozx 37,59 contra 0–2 | Une `HierarchyAskedFromOutside` con `WalkedByTheVisitor`. Presencia atada a necesidad: no admite Visitor decorativo |
| 3 | **Roles declarados con obligaciones** (value, entity, service) en la propuesta de superficie | Pres | jMolecules (V) | Convierte la firma humana en contrato verificable. Costo: una declaración más por tipo |
| 4 | **Clases degeneradas** como prohibición por tipo nuevo: Cobol Like, Pool, Common State, Record, Data Manager, Function Pointer sin interfaz, y marcadores vacíos (Designator, Taxonomy, Joiner) | Proh | Gil y Maman vía Singer (V) | Definiciones binarias publicadas; cerco cubre cuatro. Los marcadores vacíos son el anti-esquive de 5 y 12 |
| 5 | **Interfaz de un solo implementador** que no aparece en ninguna firma pública | Proh | P | Sin esto, toda regla de proporción se gana con interfaces espejo |
| 6 | **Override que rehúsa** (vacío, constante neutra o `throw` unsupported), también en implementadores de interfaz | Proh | Riel 51; ISP y LSP (3.2) | Ampliación chica de `OverriddenToNothing`; señala la interfaz gorda sin calcular IUC |
| 7 | **Herencia de implementación**: `extends` de clase concreta del proyecto, y `extends` sin override ni uso como subtipo | Proh | Riel 42; Elegant Objects (V); Tempero 2013 (V) | Empuja a interfaz + composición o a Template Method. Excepción necesaria: frameworks |
| 8 | **La base no conoce a sus derivadas** | Proh | Riel 37 (S) | Barato y exacto; saca del padre el despacho por subtipo |
| 9 | **Command-Query Separation sintáctica**: método no `void` que asigna campos | Proh | Meyer (R); PureMethod (V) | Ya está en el backlog; transformación local y difícil de falsear. Excepciones: fluidos, iteradores, cachés |
| 10 | **Clases e interfaces paralelas por firma** (IIS/IIC; alternative classes) | Proh | Abdeen (V); Fowler | Es la duplicación que produce un agente que no buscó el tipo existente; muy barata |
| 11 | **Clon de uso de API** entre métodos, con la diferencia clasificada en el mensaje | Proh | Oreo (R); TSE 2015; simions (V) | Único proxy determinista de MT3. Precisión desconocida: medir antes de bloquear |
| 12 | **Proporciones con trinquete por paquete**: A de Martin, MOA (campos de tipo del proyecto contra primitivos y `String`), PF adaptado, perfil de micro patterns | Prop | 2.1, 2.2, 2.4 | No bloquea por umbral: bloquea si empeora. Solo vale junto a 4 y 5 |
| 13 | **Extract Class con propuesta**: en clases sobre un tamaño, componentes de LCOM4 > 1 listados como clases candidatas | Proh | Fokaefs et al. (S); Liu et al. | El backlog ya tiene `low-cohesion`; lo nuevo es que el mensaje traiga los grupos |
| 14 | **Inmutabilidad y constructores sin código** en tipos de valor | Proh / Prop | Elegant Objects (V); micro pattern Immutable | Barato. Como proporción en general; como obligación solo bajo el rol value del criterio 3 |
| 15 | **Quien contiene, usa; y no conoce a su contenedor** (campo del proyecto al que nunca se le envía un mensaje; ciclos de campos) | Proh | Riel 26 y 34 (S) | Detecta portadores de datos y referencias de vuelta. Precisión sin medir |

Fuera de la lista y por qué: Law of Demeter en forma de clase (necesita tipos; la aproximación ya existe y su
esquive es Middle Man); Refused Bequest por métricas y Functional Decomposition compuesta (precisión de 41–61 %);
PDG (costo); Methodbook y detectores con aprendizaje (no deterministas); umbrales absolutos de MOOD o QMOOD (sin fuente).

## 7. Sin verificar y preguntas abiertas

- **R, verificar antes de citar afuera:** ecuación de Extendibility de QMOOD y su validación con evaluadores; rangos
  de Martin y la falta de validación empírica; SIX de Lorenz y Kidd; rule card de Functional Decomposition;
  algoritmo exacto de Tsantalis 2009; Oreo; definiciones de GRASP, Tell-Don't-Ask, Meyer y Parnas (canónicas, no
  abiertas); JEP 441.
- **No abiertos por acceso:** el paper original de Gil y Maman (las definiciones vienen de Singer SCAM 2008);
  Bansiya y Davis 2002; el texto completo de DECOR (la tabla viene de las diapositivas de los autores); Romano y
  Pinzger; Ligu et al.; las cifras de evaluación de Fokaefs et al. y de Methodbook.
- **Milojković et al.:** no se verificó cuál columna de las diapositivas corresponde a Java.
- **Sin literatura:** no hay índice validado de "cuán OO es un programa"; no hay detector validado de anemic domain
  model, de first-class collection ni de alternative classes; no hay estudio de cómo un agente esquiva estas reglas.
  La columna "qué empuja en un agente" de todo el documento es inferencia (P), no dato.
- **Ninguno de los 15 criterios tiene precisión medida.** Paso obligado antes de bloquear: correrlos sobre oozx y
  sobre el propio cerco y muestrear a mano, como hizo la 1ª vuelta.
- **Reglas de cerco citadas "por nombre":** se asumió su alcance por el nombre del archivo en
  `src/main/java/com/fpetrola/cerco/rules/`; r1 es la fuente para confirmarlo.
