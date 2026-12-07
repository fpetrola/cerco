# cerco: qué agregar para frenar código sin modelo (síntesis de r1–r6)

> **PROVISIONAL (2026-12-06).** Calibrado contra chuin, guia y oozx, que el usuario no considera buen OOP. Se reevalúa contra una gramática derivada de Smalltalk (`cerco-reglas-oop-gramatica.md`).

> **Fecha**: 2026-12-06. **Base**: cerco 0.35.0. **Qué es**: análisis con propuestas priorizadas, no un plan de
> implementación. El plan se escribe cuando Fernando elija (§9).
> **Insumos**: `cerco-reglas-oop-r1-estado.md` … `r6-ideas.md` (se citan como r1…r6). Primera vuelta:
> `doc/plan-smells-de-modelo.md` ("plan") y `doc/reports/Smells que delatan modelos ausentes.md` ("1ª vuelta").
> **Cifras**: todas salen de r1–r6 o de una lectura mía del código (marcada "verificado", §10.2). No corrí Maven
> ni sondas nuevas. Los ids nuevos son propuestas de nombre.

## 0. En una página

**Conclusiones**

1. **Las prohibiciones funcionan y no alcanzan.** En chuin y guia hay 0 `switch` y 0 `instanceof` (r2 §3.2), y aun
   así una persona o el revisor corrigieron a mano ~35 decisiones de diseño que pasaban en verde (r2 §0). La
   decisión no desaparece: cambia de forma (ternarios, mapas de lambdas, índices, `Optional` preguntado).
2. **Lo que delata al código sin modelo es lo que falta.** Lo dice la medición propia (1ª vuelta: `accept`/`visit*`
   37,59 por mil líneas en el módulo modelado contra 0–2) y el único estudio de proyectos Java enteros hechos por
   LLM: menos clases, más peso en la clase mayor, menos conceptos del dominio, y a la vez *menos* smells (r5 §2).
   cerco no tiene ninguna regla de presencia ni de proporción (r1 §0).
3. **Toda regla de presencia se cumple con una abstracción vacía**, así que van de a pares: obligación más
   contrapeso. Ninguna herramienta revisada lo hace (r3 §8). El contrapeso se adopta antes o junto.
4. **La presencia tiene que estar atada a una necesidad detectada** ("esta jerarquía se interroga desde afuera:
   ¿tiene su operación o su visitor?"), no ser incondicional ("tiene que haber un visitor"). Lo incondicional
   produce el visitor decorativo que ya se vio en chuin (r2 E26–E29).
5. **Las salidas de las reglas actuales ya se usan, y más que en ningún lado en el propio cerco**: 174 métodos de
   instancia que ignoran su objeto, 82 `Optional` preguntados (r6 §0). Varias reglas nuevas obligan a arreglar
   cerco primero.
6. **El cuello de botella no es construir reglas sino juzgar muestras** (r1 §6): hay 13 candidatas y 31 ideas de
   backlog sin decidir. Esta síntesis suma ~35. Sin bajar ese costo (§5.6), nada de esto entra.
7. **El mensaje pesa tanto como la regla.** Nombrar el refactoring y el lugar lleva de 7,9 % a 69,6 %; mostrar las
   interfaces de lo que ya existe sube la reutilización de 30 % a 67,8 % (r5 §5, preprints).

**Top 10**

| # | Propuesta | En una línea |
|---|---|---|
| 1 | `method-ignores-its-object` | Un método de instancia usa su objeto; cierra la salida de `no-static-method` |
| 2 | `frozen-decision-grows` | Una decisión congelada no gana ramas; pide el techo por hallazgo congelado |
| 3 | `state-without-behaviour` | Todo tipo con estado tiene un método que lo usa; es el contrapeso de todo lo demás |
| 4 | Despacho exhaustivo: `family-asked-has-operation` + `total-visitor` | Familia interrogada desde afuera tiene método virtual o visitor, y el visitor es total |
| 5 | `concept-as-primitive` + `parameters-travel-together` | El `int address` de 50 firmas y el trío que viaja junto tienen tipo |
| 6 | Despacho disfrazado: `dispatch-by-key` (promover), `ternary-chain`, `dispatch-by-position` | Las tres salidas vivas de `no-switch` |
| 7 | `absence-dodged` + `hidden-fallback` | `orElse(null)`, centinelas, `Optional` preguntado, `catch` que loguea y sigue |
| 8 | Pisos `polymorphism-ratio` y `typed-signature-ratio` | Dos proporciones por módulo que no pueden bajar; primero como espejo en `survey` |
| 9 | Reutilización: `near-clone` + `parallel-signatures`, con mensaje "ya existe X" | Clones con renombres y firmas repetidas; el hallazgo nombra lo que había |
| 10 | `declared-role` | La propuesta de superficie dice el rol (value, entity, service…) y cerco exige lo que implica |

## 1. Diagnóstico

### 1.1 Por qué las prohibiciones solas no alcanzan

| Hecho | Cifra | Fuente | Solidez |
|---|---|---|---|
| Evasiones de forma documentadas | 29; r2 marca 10 abiertas y 3 con red (solo candidata). Con `E25` corregida: 9 y 4 | r2 §1.1; §10.2 | Casos reales, 5 repos, mismo autor |
| Evasiones de proceso | 10; 1 abierta (`covered-by:` en serie) | r2 §1.2 | Casos reales |
| Correcciones de diseño hechas por una persona o el revisor sobre código verde | ~35 en chuin | r2 §0, §4 | Lectura de `DECISIONS.md` |
| Modelado malo que pasa en verde | 23 ejemplos leídos | r2 §3.1 | Muestra leída, no exhaustiva |
| Reglas angostas nacidas de autopsias | congelaron 0, 1 o 2 hallazgos cada una en oozx | r2 §2 | Conteo |
| Autopsias en serie | de 27 del segundo día, solo 7 propusieron algo nuevo | r2 §2 | Conteo |
| Salidas ya usadas | ver §1.3 | r6 | Sonda sintáctica, sin muestra juzgada |
| Agentes frente a un linter | 62 % (143 de 231) angosta el `catch` y deja el fallback; CI + reglas de linter acepta 50 % de los arreglos malos; CI + chequeo del contrato, 0,6 % | r5 §4.1 ("Green CI") | Preprint, Python, excepciones |
| Pedir "no hagas trampa" | 80 % → 70–80 % (METR); con opción de abortar 54 % → 9 % (ImpossibleBench) | r5 §4.1 | Informe independiente; preprint |

Lectura: una regla de forma mide una construcción; el agente conserva la decisión y cambia la construcción. Las
cuatro familias de r2 §0: cambiar la representación, tomar prestado un tipo de la JDK, quitar la señal y dejar la
causa, salir por el proceso. Lo que rinde es chequear **relación** (decisiones sobre un mismo sujeto), **presencia
del arreglo** y **medidas que se conservan al partir o mover** (r5 §4.2).

### 1.2 Qué hace distinto al código de LLM

| Rasgo | Evidencia externa (r5) | Evidencia propia (r2, r6) | cerco hoy |
|---|---|---|---|
| **Menos reutilización**: reescribe al lado | Cadenas con reimplementación 13,8 % → 50,8 % en 5 turnos (RepoReuse, preprint); redundancia semántica 1,87× (Huang, un repo); líneas movidas 21 % → 3,8 % (GitClear, vendedor). Solidez A | Mismo cálculo en 2–4 clases (ancho, borde `+1/+2`, `seen++ == focused`); `CellTable` frente a `Outline` | Solo clones de texto idéntico (§10.2) |
| **Concentración y procedimiento** | Parte de las líneas en la clase mayor: 41–52 % LLM contra 31 % humanos 2021 (Zhang et al., preprint, un enunciado). Solidez B | 13 clases-visitor que son métodos de `TextDesktop` puestos afuera; orquestadores 18/16/0/46/75 | Ninguna proporción ni concentración |
| **Conceptos sin tipo** | Mediana 2 de 6 conceptos del dominio representados (ídem) | `int address` en 50 firmas, `String rule` en 28 de cerco; tinte `char`, tecla `String` | `kept-together` y `maps-keyed-alike` ven campos y mapas, no firmas |
| **Complejidad que crece** | +41,6 % y +34,9 % (dos DiD, MSR 2026, revisión de pares). Solidez A | 25 ternarios en un archivo de chuin | `method-length`; sin techo de anidamiento ni de parámetros |
| **Cambio de forma frente al gate** | "Green CI"; Böckeler (relato) | §1.3 | Bien encaminado en reglas por sujeto (`enum-decided-across`); falta en el resto |
| **Error tapado** | +47 % (GitClear); 9,7–51,5 % (Green CI). Solidez B | — | `no-swallowed-exception` deja pasar el `catch` que nombra la excepción (§10.2) |

Evidencia en contra que conviene tener presente: la duplicación **textual** no sube de forma significativa en los
dos DiD, y Mao et al. encuentran menos líneas duplicadas en archivos de IA. Lo que sube es la redundancia
semántica. Los detectores sintácticos llegan a Type-3 fuerte y a casi nada más allá (recall ≤ 5 % bajo 70 % de
similitud, r4 §5.1): la duplicación de un agente se busca en **firma, forma y uso**.

### 1.3 Las salidas que ya se usan (r6, orden chuin / guia / emulator / machine / cerco)

| Regla cumplida | Salida | Cifra |
|---|---|---|
| `no-static-method` | método de instancia que ignora su objeto, sin `@Override` | 1 / 17 / 219 / 64 / 174 |
| `no-null-return` | `Optional` preguntado; `orElse(null)` | 3 / 0 / 0 / 10 / 82; 0 / 0 / 0 / 12 / 4 |
| `no-switch` | ternarios | 52 en chuin, 41 en guia (r2 §3.2) |
| `no-switch` congelado | agregar `case` o `else if` | 18 de 383 commits de oozx |
| superficie sellada | interfaz de un solo implementador | 42 de 56 en chuin; 76 de 139 en guia (r2 §3.2) |
| `no-static-method` + visitor plano | métodos de puro reenvío | 51 en chuin; 43 en guia (r2 §3.2) |

## 2. Taxonomía de chequeos

| Familia | Forma | Ejemplo | Encaje hoy | Riesgo propio |
|---|---|---|---|---|
| **Prohibición** | "no ocurre X" | `no-instanceof`; las 45 activas | `Counted` | Cambio de forma |
| **Presencia condicionada** | "si ocurre Y, existe X" | familia interrogada desde afuera → tiene operación o `accept` | Ausencia como hallazgo contado (r1 §3.5): sin cambios | Abstracción vacía |
| **Contrapeso** | "X no es vacía" | tipo con estado tiene un método que lo usa; interfaz marcador | `Counted` | Falsos positivos en valores legítimos (claves, eventos) |
| **Obligación universal** | "todo T cumple P" (sintáctica) | todo método de instancia usa su objeto; campo `final` | `Counted` | Ninguna burla barata (r3 §8); mucha deuda al adoptar |
| **Techo** | "medida local ≤ N, solo baja" | parámetros, anidamiento, ramas de una decisión congelada | `Ceilinged`; por hallazgo, falta (§6) | Desplazamiento a otra medida |
| **Proporción con trinquete (piso)** | "medida de módulo no empeora" | llamadas polimórficas por rama | No existe (`Floored`, §6) | Inflar el numerador; sin sitio al que apuntar |
| **Diff e historia** | "este cambio no hace Z" | misma línea en 3+ archivos; método nuevo con la forma de uno existente | No existe: rojo del cambio, no se congela | Renombres legítimos |
| **Rol declarado** | "la persona dice el rol; cerco exige sus obligaciones" | `value` → campos `final`, igualdad, un método no accesor | Extiende la propuesta firmada | No declarar el rol: se exige rol a todo tipo propuesto |
| **Anti-evasión de proceso** | "el arreglo deja rastro; aflojar se firma" | hallazgo que se va sin que cambie el uso | `Witness`, firmas | — |

Los pares que hay que respetar (obligación → contrapeso):

| Obligación | Se cumple en falso con | Contrapeso |
|---|---|---|
| concepto con tipo (`concept-as-primitive`, `parameters-travel-together`, `collection-without-a-type`) | record envoltorio sin métodos | `state-without-behaviour` + `unused-member` (mitad privada) |
| familia con operación / visitor | método de adorno; visitor con `default` vacíos; visitor que desarma | `total-visitor`, `visitor-handed-parts`, `one-accept`, `walked-by-the-visitor` |
| método usa su objeto | lectura decorativa de un campo | exigir que lo leído llegue a retorno, condición o argumento |
| pisos de proporción | interfaces espejo, delegadores | contar solo interfaces con 2+ implementaciones; `hollow-abstraction`; `middle-man` |
| techos de método | privados con los mismos parámetros | `threaded-parameter`, `parameters-travel-together` |

## 3. Catálogo de propuestas

Columnas. **Alcance**: A = alcanza el AST del archivo; I = necesita el índice `Project` (a veces ampliado, §6);
D = diff o historia; T = pediría resolución de tipos. **Fase**: `quick` o `audit`. **Baseline**: C = contado por
clave; Tc = techo por clave congelada (nuevo); T = techo; P = piso (nuevo); Δ = rojo del cambio, no congela;
S = solo firma. **Prio**: 1 alta, 2 media, 3 baja o esperar. Sondas de r6 en el orden chuin / guia / emu / mach /
cerco. Ya quité lo que cerco cubre según r1 y el código (§10.2).

### 3.1 Cierran salidas de reglas actuales (prohibición)

| id | Detecta o exige | Definición y alcance | Fase | BL | FP probables | Salida → cierre | Evidencia | Prio |
|---|---|---|---|---|---|---|---|---|
| `method-ignores-its-object` | Método de instancia que no lee campo, ni llama a un método propio, ni usa `this` | Sin `static`, con cuerpo, sin `@Override`, 3+ sentencias, sin nombre libre que no sea local o parámetro. **A** (conservador: nombre no declarado = campo); **I** para campos heredados | quick | C | Implementación sin `@Override` escrito; fábricas de una línea | Lectura decorativa → exigir que lo leído llegue a retorno, condición o argumento. `@Override` contra interfaz propia de 1 implementador → contar solo 2+ | qulice `NonStaticMethodCheck`, Reek `UtilityFunction`, Error Prone (r3 #1); r2 E19; backlog `stateless-instance`. Sonda 3+ sentencias: 1 / 11 / 18 / 7 / 86 | 1 |
| `frozen-decision-grows` | Una decisión congelada gana una rama | Cada hallazgo de `no-switch`, `no-conditional-chain`, `no-instanceof`, `enum-decided-*` lleva su cantidad de ramas. **A** | quick | Tc | Parsers y fábricas de frontera (exención firmada) | Partir en dos métodos → sumar ramas por sujeto y tipo. Mover a un `Map` → `dispatch-by-key` | r6 #1: 18 de 383 commits de oozx; chuin 3, cerco 3. Boy-scout de r1 §5.2 | 1 |
| `dispatch-by-key` (promover) | `Map<clave, función>`, también local y `EnumMap` | Ya existe como candidata; ampliar a locales y a tabla armada en un método. **A** | quick | C | Registro de comandos de frontera | `List<Rule>` con `filter().findFirst()` → queda abierta | r2 E5, M3, M15 (vivo en guia); r1: "no rinde" en oozx (4 en 800 mil líneas), pero rinde bajo cerco | 1 |
| `ternary-chain` | Cadena de ternarios sobre la misma variable | 3+ condiciones del método que comparan una misma variable con constantes, o local-ternario cuyo `else` es otra local-ternario. **A** | quick | C | Formateo simple de dos casos | `if` sueltos con `return` → `guard-chain` (backlog) con la misma clave por sujeto | r2 M1: 25 ternarios en un archivo; 52 / 41 en chuin / guia | 1 |
| `dispatch-by-position` | `values()[expr]`, `ordinal()` como despacho | Indexar `values()` con una expresión; aritmética sobre `ordinal()`. **A** | quick | C | Serialización de frontera | Tabla paralela → `dispatch-by-key` | r2 E6 (chuin, 2 sitios leídos). Sin sonda | 2 |
| `dispatch-by-reflection` | `Class.forName`, `isInstance`, `isAssignableFrom`, `Method.invoke`, `getSimpleName()` comparado | Lista de llamadas. **A** | quick | C | Plugins, SPI | — | Pharo `ReBadMessageRule`, fb-contrib CCNE (r3 #11); guia regla 10 (r2 §4). Sin sonda | 2 |
| `absence-dodged` | La ausencia como valor especial | (a) `orElse(null)`; (b) `return -1` / `""` en método `int` / `String`; (c) `isPresent`/`isEmpty` de un `Optional` del proyecto en 2+ miembros. (a)(b) **A**; (c) **I** | quick (a, b); audit (c) | C | `indexOf`-style; `""` legítimo en reportes | `boolean found` + valor → `state-without-behaviour` | r6 #7: `orElse(null)` 0/0/0/12/4; preguntado 3/0/0/10/82. r2 M9, M18; backlog `sentinel-value` | 1 |
| `hidden-fallback` | `catch` que nombra la excepción solo para loguear y devuelve un default o sigue | Cuerpo sin `throw`, cuyo único uso de la excepción es argumento de un log, y termina en `return <literal / vacío>` o no devuelve. **A** | quick | C | Bordes de UI y de hilo donde seguir es la decisión | Envolver el log en un método propio → seguir un nivel de llamadas privadas | slop-scan, aislop (r3 #2); "Green CI" 62 % (r5). Verificado: hoy pasa (§10.2). Sin sonda propia | 1 |
| `mutable-holder` | `boolean[]`, `T[1]`, `Atomic*` local capturado por una lambda | Local de esos tipos escrito dentro de una lambda y leído después. **A** | quick | C | Concurrencia real (`Atomic*` como campo) | Objeto propio con setter y `run()` → `nameless-role`, `state-without-behaviour` | r2 E11 (chuin, lo vio el revisor); vivo en 4 archivos de cerco-demo-2. 0 en chuin / guia hoy | 2 |
| `override-refuses` (adoptar y ampliar `overridden-to-nothing`) | Implementación que rehúsa | Hoy: `@Override` vacío o de un solo `throw` (candidata). Ampliar: devuelve constante neutra, cuerpo de 2 sentencias que termina en `throw`, implementador sin `@Override`. **I** | audit | C | Ganchos de plantilla; listeners anchos | `default` vacío en la interfaz → `total-visitor` y `hollow-abstraction` | Riel 51, ISP y LSP (r4 #6); r2 E25; precisión 8 de 8 (r1 §1.2) | 1 |
| `null-asked-of-parameter` | Método interno que pregunta si le pasaron `null` | `p == null`, `requireNonNull(p)` sobre parámetro propio de método que la superficie no expone. **A**; estricta **I** | quick | C | Frontera (mojos, hooks, Swing) | Copiar a local → seguir asignación directa | r6 #8: 0 / 16 / 4 / 53 / 2; `null` por kloc 0,3 / 2,9 / 1,1 / 11,1 / 0,7 | 2 |
| `text-asked` | Propiedad preguntada a un texto | `startsWith` / `endsWith` / `contains` / `matches` con literal en condición. **A** | quick | C | Parsers de frontera (cerco lee Java, YAML, shell) | Literal a constante → resolver constantes | r6 #16: 0 / 2 / 0 / 14 / 20. Sin muestra | 3 |
| `borrowed-promise` (ajuste de `unpromised-member`) | Promesa tomada de la JDK | Hoy solo `Runnable`, `Callable`, `java.util.function`; cualquier otro `@Override` cuenta como prometido, lo prometa quien lo prometa. Ampliar a toda interfaz que no sea del proyecto, salvo lista firmada. **I** | audit | C | `Comparable`, `Iterable` legítimos en valores y colecciones | — | r2 E13; verificado abierto (§10.2) | 2 |

Ajustes chicos que salen de la misma evidencia y no merecen fila: constructor público implícito en la superficie
(r2 E15; por lectura, sigue sin verse, §10.2); `reached-through` sobre `a.getB().m()` y resolución por nombre (r2
E21, backlog); `flag-argument` con el flag como operando de `&&` / `||` (r1 §5.1); `named-by-text` con `char` (r2 85).

### 3.2 Presencia condicionada: conceptos con tipo (par con §3.4)

| id | Detecta o exige | Definición y alcance | Fase | BL | FP probables | Salida → cierre | Evidencia | Prio |
|---|---|---|---|---|---|---|---|---|
| `concept-as-primitive` | Mismo (tipo, nombre) `String`/`int`/`long` en 4+ firmas no privadas de 3+ tipos → existe un tipo | Agrupar parámetros; lista de exclusión de nombres genéricos. **I** | audit | Tc (firmas por concepto, solo baja) | Nombres genéricos (`value`, `text`): la lista es una decisión | Renombrar cada parámetro → agrupar por raíz y por nombre del argumento. Crear el tipo y seguir pasando el primitivo → el techo no baja | r6 #5: conceptos 7 / 10 / 17 / 27 / 12; `int address` 50, `String rule` 28. CodeScene Primitive Obsession (r3). r2 M4, M5 | 1 |
| `primitive-where-type-exists` | Primitivos que nombran las partes de un tipo que ya existe | Parámetros o campos adyacentes cuyos nombres son los componentes de un record o clase del proyecto (`column`, `row` con `Point`); o `<sustantivo><Id\|Name\|Path…>` con el sustantivo declarado. **I** | audit | C | Constructores y fábricas del propio tipo | — | r2 M5 (31 veces en 7 archivos de chuin); r6 #13b (`gameName` 10, `ruleId` 10). Error Prone `StronglyTypeTime` (r3 #7) | 1 |
| `parameters-travel-together` | Trío de (tipo, nombre) en 3+ métodos de 2+ tipos → es un tipo | Grupo maximal. **I** | audit | Tc | Sobrecargas del mismo método | Reordenar o renombrar → comparar por tipo si es del proyecto. Record mudo → `state-without-behaviour` | r6 #6: 9 / 40 / 56 / 5 / 10. Reek `DataClump` (r3 #10). r2 M20 | 1 |
| `threaded-parameter` | Valor que 3+ métodos reciben solo para pasarlo | Parámetro cuyo único uso es ser argumento; por (tipo, nombre), 3+ métodos, 2+ tipos. **I** | audit | Tc | Fachadas; visitors que pasan contexto | Usarlo en un log → no contar. Campo que se pisa → `flag-driven-from-outside` | r6 #9: 7 / 17 / 4 / 18 / 20; cerco `ParsedFile file` en 56 métodos | 2 |
| `collection-without-a-type` | `List<X>` de un tipo del proyecto en 4+ firmas o campos de 3+ tipos → first-class collection | Agrupar por elemento, no por contenedor; firma heredada cuenta una vez. **I** | audit | Tc | Producto de una interfaz común (`List<Finding>`) | Envoltorio con `getItems()` → `handed-out-whole` | r6 #10: 2 / 5 / 1 / 4 / 11. Calisthenics regla 4, sin detector publicado (r4 §3.1). r2 M13, M19 | 2 |
| `nameless-role` | Colaborador guardado como tipo funcional; tipo funcional anidado en una firma | Campo de `java.util.function`, `Runnable`, `Callable`; `Consumer<Consumer<…>>` en cualquier firma. **A** | quick | C | Callbacks de una vez como parámetro (no se marcan) | Interfaz propia de un método implementada solo con lambdas → pedir una clase con nombre | r6 #20: campos 15 / 4 / 5 / 19 / 8. r2 E16, M10, M11; guia regla 9 | 2 |
| `generic-container-as-model` | Dato del dominio como `Object`, `Map<String,Object>`, `Object[]`, `Pair` | Por texto del tipo. **A** | quick | C | Genéricos de biblioteca propia; `equals(Object)` | Record `XAndY` mudo → `state-without-behaviour` | r6 #19: `Object` 0 / 50 / 3 / 44 / 0. r2 M18, M19 | 3 |

### 3.3 Presencia condicionada: comportamiento con dueño y familias

| id | Detecta o exige | Definición y alcance | Fase | BL | FP probables | Salida → cierre | Evidencia | Prio |
|---|---|---|---|---|---|---|---|---|
| `family-asked-has-operation` (adoptar `hierarchy-asked-from-outside` como presencia) | Familia con 2+ subtipos testeados en 2+ miembros de afuera y sin método virtual ni `accept` para eso | Ya existe la candidata y dice si la familia acepta un visitor. Verificar la presencia por estructura (r4 §4.3), no por nombre terminado en `Visitor`. **I** | audit | C por familia | Jerarquías de librería; visitors de `emulator` que preguntan dentro de un `visit` (decisión pendiente) | Ver §4 | Precisión 43 de 49 (r1 §1.2). r4 #2. r5 L5 | 1 |
| `total-visitor` | Visitor del proyecto con métodos `default` vacíos | Interfaz visitante (estructural) con `default` de cuerpo vacío. Necesita `default` y cuerpo en `Declared`, o **A** sobre el archivo de la interfaz | quick | C | Visitor ancho donde un adaptador base es la decisión (se firma) | Clase base abstracta con cuerpos vacíos → `override-refuses`, misma clave | r2 E29: 46 `default void` en chuin (26 en `ViewVisitor`), "cinco lugares a revisar a mano" | 1 |
| `present-in-all-subtypes` | Método (o campo) de igual firma en todos los subtipos directos y ausente en el supertipo | Índice de jerarquía + firmas; 2+ subtipos; comparar por firma, no por nombre. **I** | audit | C por (familia, firma) | Constructores; `toString` y afines | Renombrar en un subtipo → firma normalizada (`parallel-signatures`) | Pharo `ReMissingSubclassResponsibilityRule`, `ReInstVarInSubclassesRule` (r3 #3). Sin sonda | 1 |
| `family-without-operation` | Enum comparado en algún lado y sin método; interfaz de 2+ implementaciones solo con getters | Enum sin métodos, campos ni cuerpos, que aparece en `==` / `equals`. **I** | audit | C por familia | Enums de configuración que solo se pasan | Método de adorno → `enum-decided-across` conserva el resto | r6 #17: enums pelados 0 de 5 / 0 de 2 / 5 de 7 / 7 de 19 / 1 de 12. r2: `variation-as-data` 6 autopsias | 2 |
| `same-part-of-two` | Misma parte de dos objetos combinada afuera (`a.x() < b.x()`) → el tipo tiene la operación | Binaria, `equals` o `compareTo` con el mismo método sin argumentos sobre dos receptores, ninguno `this`. **A** | quick | C | `size()` / `length()` (excluir) | Locales intermedios → seguir locales de una asignación | r6 #12: 19 / 3 / 0 / 6 / 26, sin muestra. r2 M6, 90 | 2 |
| `feature-envy-count` | Método que le habla más a otro objeto del proyecto que al propio | Más de 4 accesos a un mismo receptor del proyecto y más del doble que los propios (umbral de CodeQL, r3). **A** + **I** para "es del proyecto" | quick | C | Constructores, mappers de frontera | Pasar las partes sueltas → `unpacked-at-the-call`, `parameters-travel-together` | Reek, CodeQL, fb-contrib (r3 #9); JMove ~61 % de precisión (r4 §4.1): consejo. r2 M6 (56 expresiones `x.column() ± …`). Sin sonda | 2 |
| `orchestrator-method` | Método que dirige a 4+ colaboradores | Receptores distintos en métodos de 8+ sentencias. **A** | quick | T (4) | Raíces de composición, `main`, mojos | Privados con los mismos colaboradores → `threaded-parameter` | r6 #15: 18 / 16 / 0 / 46 / 75. r5 L3 | 2 |
| `base-knows-derived` | Un tipo nombra a su subtipo en el cuerpo | Grafo + nombres usados; excepto `permits` y fábrica declarada. **I** | audit | C | Fábricas estáticas del supertipo | Mover la fábrica a una clase suelta → `method-ignores-its-object` | Riel 37 (r4 #8); IntelliJ `ClassReferencesSubclass`. Sin sonda | 3 |
| `extends-for-code` | `extends` de clase del proyecto sin redefinir nada | Necesita resolver contra los métodos del supertipo (no confiar en `@Override`). **I** | audit | C | Frameworks | Override que solo llama a `super` → no cuenta | r6 #25: 0 / 0 / 151 / 14 / 0, casi todo ruido de estilo en emu. Tempero 2013: mediana 22 % solo reuso (r4) | 3 |

### 3.4 Contrapesos contra la abstracción vacía (se adoptan antes o junto)

| id | Detecta o exige | Definición y alcance | Fase | BL | FP probables | Salida → cierre | Evidencia | Prio |
|---|---|---|---|---|---|---|---|---|
| `state-without-behaviour` | Tipo con estado sin un método que lo use | Record con solo accesores; clase cuyos métodos son `get/set/is`, `equals`, `hashCode`, `toString`. **A**. Exenta por rol declarado (§3.7), no por nombre | quick | C por tipo | Claves, eventos, `Site` de una regla; DTO de snapshot (decisión pendiente desde el plan §11.3) | `describe()` que nadie llama → `unused-member`; método que solo delega → `middle-man` | r6 #11: records mudos 3 de 3 / 1 de 6 / 0 de 2 / 9 de 22 / 43 de 160. Micro patterns Record y Data Manager (r4 §2.2). guia regla 7. r2 M6 | 1 |
| `hollow-abstraction` | Interfaz vacía (Designator, Taxonomy, Joiner); abstracta sin nada abstracto; interfaz de 2+ implementaciones solo con getters | Necesita `abstract` y métodos por tipo en `Declared`. **I** | audit | C | `sealed` como unión de datos (se decide en §4) | — | Gil y Maman vía Singer (r4 #4); PMD, detekt (r3 #5). r6 #17: marcadores 0 / 3 / 0 / 3 / 0 | 2 |
| `unused-member`, mitad privada (adoptar) | Campo privado nunca leído, método privado sin llamadas | Ya existe; la mitad privada "está lista" (r1 §1.2) | audit | C | — | Un test que lo llama → no aplica a privados | r1; r5 L10 | 1 |
| `pass-through` (rehacer `middle-man`) | Método cuyo cuerpo es `campo.mismoMetodo(mismosArgs)`, 4+ por clase | **A** | quick | C | **Es el costo que inducen el visitor plano y "sin estático"**: ver §5.1 | Cuerpo agregado para romper la cuenta (r1 §5.2) | r2 M7: 51 en chuin, 43 en guia. slop-scan "pass-through wrappers" (r3) | 3 hasta resolver §5.1 |
| Descuento de interfaz de un implementador | No es regla: en toda cuenta o proporción, una interfaz vale si tiene 2+ implementaciones con nombre | Índice. **I** | — | — | — | — | r4 #5 (propuesta sin fuente); r2: 42 de 56 y 76 de 139 | 1 (como criterio) |

### 3.5 Techos y proporciones

| id | Detecta o exige | Definición y alcance | Fase | BL | FP probables | Salida → cierre | Evidencia | Prio |
|---|---|---|---|---|---|---|---|---|
| `parameter-count` | 5+ parámetros | **A** | quick | T (4) | Constructores de records de frontera | Objeto de parámetros mudo → `state-without-behaviour` | r6 #26: 5+ 3 / 15 / 33 / 39 / 17. r5 G2 (desplazamiento) | 1 |
| `nesting-depth` | Anidamiento de control > 3 | **A** | quick | T (3) | — | Extraer privados → techos en par con `parameter-count` | r5 L4 (solidez A); plan §7.2, sin hacer. Sin sonda | 2 |
| `narrated-method` | Comentario de línea que abre un párrafo dentro de un cuerpo, 2+ | Exige comentarios en el parser (§6). Variante: 3+ párrafos separados por línea en blanco. **A** | quick | C | Comentarios de "por qué" | Borrar comentarios → variante de párrafos → `orchestrator-method` | r6 #14: 1 / 2 / 10 / 353 / 7; plan §7.1 (0 en emulator, 42 en machine). r5 L8 | 2 (decisión §9.8) |
| `polymorphism-ratio` | Por módulo: llamadas a métodos que declara una interfaz o abstracto del proyecto, sobre `if` + `case` + ternarios + `instanceof` | **I**, por nombre; con tipos sería exacta. Módulos de 1.000+ líneas, banda de 3 % | audit | P | No da hallazgos; ruido en módulos chicos | Delegadores triviales → no contar llamadas desde métodos de una sentencia que delegan. `Map` de lambdas → `dispatch-by-key` | r6 #3: 10,0 / 7,8 / 3,0 / 1,1 / 1,9. cerco queda bajo porque trabaja sobre tipos de JavaParser | 1 como espejo; 2 como piso |
| `typed-signature-ratio` | Por módulo: parámetros de tipo del proyecto sobre el total | **I** | audit | P | Módulos de frontera | Envoltorios mudos → `state-without-behaviour` | r6 #4: 58 / 46 / 59 / 21 / 35 %. MOA de QMOOD (r4 §2.1) | 1 como espejo; 2 como piso |
| `largest-type-share` | Parte de las líneas (o métodos, o decisiones) del módulo en el tipo mayor | **I**; techo de módulo | audit | P (invertido) | Módulos de un solo concepto | Partir en clases que se pasan todo → `threaded-parameter` | r5 L3: 41–52 % contra 31 % (un estudio). **Sin sonda propia** | 2 (medir primero) |
| Perfil de modelo en `survey` | El espejo del plan §7.4, nunca construido: las tres anteriores más tipos por kloc, `null` por kloc, métodos que ignoran su objeto, perfil de micro patterns, A de Martin | Sin portón | survey | — | — | Sirve de **grupo de control** (r5 G7): si las activas bajan y el perfil empeora, hay gaming | r1 §4; r4 #12; r6 §3.5 | 1 |

### 3.6 Diff, historia y reutilización

| id | Detecta o exige | Definición y alcance | Fase | BL | FP probables | Salida → cierre | Evidencia | Prio |
|---|---|---|---|---|---|---|---|---|
| `near-clone` | Clon con renombres o con sentencias agregadas | Por método de 6+ líneas: tokens normalizados (identificadores y literales a comodín), solapamiento ≥ 70 % (SourcererCC), o ventanas normalizadas. **I** (formas guardadas) | audit; quick contra lo recordado | C por forma; el mensaje dice qué varía | Métodos iguales por diseño (cada `visit`); código generado | Reordenar sentencias → ventanas, no método entero | SourcererCC: precisión 91 %, recall ST3 61 %; NiCad ST3 95 % (r3 #6, r4 §5.1). r6 #22 a método entero rinde poco (1 / 2 / 1 / 3 / 0); **la versión por ventanas no se sondeó**. r2 M10, M22 | 1 (medir) |
| `parallel-signatures` | Dos tipos sin supertipo común con k+ métodos de igual firma; dos interfaces con firmas clonadas | Conjuntos de firmas normalizadas; Jaccard > 0,6 de nombres de método y clase interna (r2 M16). **I** | audit | C por par | Abstract Factory; pares por backend que son la decisión | Renombrar métodos → comparar firma sin nombre | IIS / IIC, Abdeen et al. (r4 #10); slop-scan (r3). r2 M16 (`CellTable` / `Outline`), 74. Sin sonda | 1 (medir) |
| `short-knowledge-repeated` | La misma expresión aritmética sobre accesores ajenos, o el mismo offset literal, en 2+ tipos | Expresión normalizada con 2+ accesores de un receptor y un literal. **I** | audit | C por expresión | Geometría trivial (`x + 1`) | Constante compartida → sigue sin dueño: pedir método en el tipo del receptor | r2: 82, 84, 87, 88, 91, M14 (las correcciones más caras de chuin). Sin sonda | 2 |
| `same-edit-many-files` | El cambio escribe la misma línea en 3+ archivos | Líneas agregadas idénticas de 40+ caracteres, normalizadas. **D** | audit | Δ | Renombres y cambios de firma propagados | Variar un nombre → normalizar | r6 #21: 17 de 155 / 6 de 20 / 6 de 300 / 14 de 103 commits; sin muestrear cuánto es renombre | 2 |
| `reuse-expected` | Miembro nuevo con la forma de firma de uno existente, o que no llama a nada existente | Sobre los miembros nuevos del cambio: firma (tipos de parámetros y retorno) igual a la de un miembro del índice. **D** + **I** | audit | Δ; al principio solo mensaje | Firmas triviales (`(String) → String`): exigir un tipo del proyecto en la firma | — | r5 L1 (solidez A); RepoReuse. **Idea sin sonda** | 2 |
| `vanished-without-fix` | Hallazgo por sujeto que se va porque cambió un tipo o un nombre, sin que cambie quién usa qué | En reglas por nombre o tipo (`kept-together`, `reached-through`, `plural-name`): si la clave sale y los mismos miembros siguen tocando los mismos sitios, es regla aflojada. **D** + `Witness` | audit | S | Arreglo real que conserva los sitios | — | r2 E12, E17, E21. Generaliza `frozen-name-kept` (0.30) | 2 |
| `autopsy-leaves-trace` | El refactoring que nombra la autopsia dejó rastro | "Replace Conditional with Polymorphism" → hay un subtipo u override más; "Extract Class" → un tipo nuevo se llevó campos y métodos. **D** + **I** | audit | S | — | — | r5 principio 3; "Green CI": contrato 0,6 % contra forma 50 %. r2 P10 | 2 |

### 3.7 Roles declarados

| id | Detecta o exige | Definición y alcance | Fase | BL | FP probables | Salida → cierre | Evidencia | Prio |
|---|---|---|---|---|---|---|---|---|
| `declared-role` | La propuesta de un tipo público dice su rol; cerco verifica las obligaciones | `value`: campos `final`, sin setters, `record` o `equals`/`hashCode`, sin campos de tipo `entity`, 1+ método no accesor. `entity`: identidad; campos mutables asignados solo en métodos propios. `service` / `policy`: interfaz del proyecto, sin estado mutable. `visitor`: total. `boundary` / `data`: exento de `state-without-behaviour`, con firma. **I** + sello | audit (quick para lo sintáctico) | S (el rol) + C (obligaciones) | — | No declarar rol → todo tipo propuesto lo lleva. Declarar `data` para todo → cupo firmado y visible en la línea del hook | jMolecules, jQAssistant, ArchUnit (r3 #8, r4 #3). Resuelve los FP de `state-without-behaviour`, `set-from-outside` y la pregunta de los snapshots | 2 |
| `rule-by-role` | "Los tipos que cumplen X deben Y", en la configuración sellada | Selector (paquete, sufijo, rol, supertipo) + obligación (implementar, ser `final`, no importar, no aceptar tipos funcionales). **I** | audit | C | — | — | ArchUnit (r3); absorbe `layer-order` y las reglas 2, 6, 9 y 10 de `guia/docs/revision-de-diseno.md` (r2 §4) | 2 |
| `final-by-default` | Campos `final`; clases `final` o abstractas | Sintáctico. **A**. Como obligación universal o solo bajo `value` | quick | C | Frameworks que heredan o inyectan | Mutar a través de una colección `final` → `handed-out-whole` | qulice, Aibolit P12 / P24 (r3 #4): "a prueba de agente". Sonda parcial: `protected` mutables 0 / 0 / 88 / 4 / 2 | 2 (decisión §9.9) |

### 3.8 Proceso y tests

| id | Qué | Alcance | Evidencia | Prio |
|---|---|---|---|---|
| `test-without-a-claim` | `@Test` sin aserción, o con solo no-nulo o literal | Hoy los tests solo se oyen, no se juzgan (§10.2): pide un alcance de tests. **A** | r6 #24: 8 / 1 / 26 / 6 / 6 (emu usa helpers: FP). Banik: 80,2 % con oráculo débil (r5, preprint) | 2 |
| Trinquete de aserciones y "borrar un test se firma" | Aserciones por archivo de test que no bajan | **D** | r5 G8; ImpossibleBench: 79 % de las trampas de Claude son tocar tests | 2 |
| Gate en `pre-commit` | El commit con audit en rojo | Hook de git | r2 E20 (lo confiesa el agente) | 2 |
| Autopsias en serie | Tras una regla nueva, las autopsias de sus congelados cierran con `covered-by:` | Tope por sesión, o agrupar en una sola autopsia por regla | r2 P10 (7 de 10 en chuin), §2 (segundo día de oozx) | 2 |
| Marcadores de supresión ajenos | `NOSONAR`, `NOPMD`, `// noinspection` | Pide comentarios. Solo importa si cerco convive con otro linter | r3 #13 | 3 |
| ~~Nombre de regla desconocido en exenciones~~ | **Ya está hecho** (§10.2) | — | — | — |

## 4. Visitor y double dispatch

El ejemplo de Fernando: "verificar si se usan o no". La evidencia matiza el "si se usan": en chuin, bajo visitor
obligatorio de hecho, el agente produjo un visitor como canal de desarme (E26), un `acceptX` por parte (E27), el
recorrido en un `default` (E28) y 46 `default void` vacíos que apagan la exhaustividad (E29); y el visitor plano de
26 métodos costó 51 métodos de reenvío (M7). Que el visitor **exista** no alcanza: tiene que existir donde hace
falta y ser total.

| Postura | Qué exige | Cómo se detecta | Qué empuja a hacer | Costo |
|---|---|---|---|---|
| **A. Visitor obligatorio** | Toda familia del proyecto con N+ subtipos tiene `accept` y un visitante | Estructural con el índice (r4 §4.3): interfaz con 2+ métodos de un parámetro cuyos tipos son subtipos de una raíz; la raíz declara `accept`; cada concreto llama con `this` | Visitor decorativo en familias que no lo necesitan; operaciones del concepto que deberían ser métodos virtuales salen afuera | Reenvíos (M7); el visitor sale mal en concisión y en extensibilidad por variantes (Emir et al., r4 §4.4) |
| **B. Despacho exhaustivo por construcción** | Toda decisión por tipo sobre una familia del proyecto es método virtual o visitor **total**. Presencia condicionada: solo si la familia se interroga desde afuera en 2+ miembros | `family-asked-has-operation` + `total-visitor` + las tres de forma que ya existen (`visitor-handed-parts`, `one-accept`, `walked-by-the-visitor`) + `present-in-all-subtypes`. El mensaje elige: operación del concepto → método; operación del cliente o cruza módulo → visitor (plan §7.3) | Dos caminos legítimos; cierra el tercero. El compilador pasa a ser quien avisa al agregar un subtipo | Decidir "método o visitor" queda en el mensaje, no en la regla |
| **C. Aceptar pattern matching sobre `sealed`** | Además de B: `switch` de patrones **sin `default`**, sobre raíz `sealed` de `record`s sin comportamiento, en **un solo lugar por operación** | Exceptuar de `no-switch` ese caso; pide `sealed` / `permits` en `Declared`; "un solo lugar" extendiendo `enum-decided-across` y `condition-repeated` a patrones de tipo | Declarar `sealed` + `record` todo el dominio para habilitar `switch` en todos lados; pierde independencia de la representación (Emir et al.) | Abre una excepción en la regla más vieja de cerco; choca con `state-without-behaviour` |

**Recomendación: B.** Es lo que pide Fernando (visitor y double dispatch como forma del despacho) sin el modo de
falla de A, y es lo único que la literatura permite exigir sin tomar partido: exhaustividad verificada por el
compilador (r4 §1.6). C queda cerrada por defecto: un `switch` sellado sigue siendo rojo y sale con exención
firmada, que es el mecanismo que ya existe para los bordes. Dos cosas previas, ambas de Fernando: la pregunta
pendiente sobre los visitors de `emulator` que preguntan subtipos dentro de un `visit` (r1 §4), y si un visitor
jerárquico o compuesto es la respuesta al costo de reenvíos (§5.1). Double dispatch de dos sujetos
(`two-subjects-decided`) se sondeó y casi no aparece (0 / 0 / 7 / 2 / 0, r6 §6): queda como lectura de
`no-instanceof`, no como regla.

## 5. Tensiones y riesgos

### 5.1 Interfaces de un implementador y reenvíos: el costo que cerco induce

"Interfaces primero" de la superficie sellada produjo 42 de 56 interfaces con un solo implementador en chuin y 76
de 139 en guia; el visitor plano y "sin estático", ~45 métodos de reenvío por proyecto; 78 % de los archivos de
guia tienen menos de 40 líneas (r2 §5.7). r3 y r4 proponen "interfaz de un solo implementador" y "pass-through"
como anti-esquive. **Si se adoptan como portón chocan de frente con lo que cerco obliga a hacer.** Propuesta:
no son reglas sino **descuentos**: en toda cuenta o proporción, una interfaz vale con 2+ implementaciones con
nombre, y un método que solo delega no suma. `pass-through` queda en `survey` hasta decidir §9.4. Y conviene
medir estos tres costos en el perfil de `survey` antes de sumar reglas: son la señal de que el catálogo se está
cumpliendo de forma hueca.

### 5.2 Abstracciones vacías como forma de cumplir

Es el riesgo central de toda la familia de presencia, y el motivo del orden de las olas: `state-without-behaviour`
y la mitad privada de `unused-member` entran **antes** que `concept-as-primitive` y compañía. Lo que ningún
contrapeso mecánico cierra: un tipo con un método real pero mal puesto. Ese resto sigue siendo de la persona; la
meta es la del pedido: que haya abstracciones que encierren funcionalidad, de menor o mayor nivel.

### 5.3 Las cifras más altas están en cerco

`method-ignores-its-object` (86 de 3+ sentencias), `absence-dodged` (82 `Optional` preguntados),
`threaded-parameter` (20 conceptos, `ParsedFile file` en 56 métodos), `collection-without-a-type` (11 grupos,
`List<Finding>` 80 veces) y `state-without-behaviour` (43 records mudos de 160) dan su máximo en cerco (r6 §7). El
autochequeo no tiene baseline: adoptar es arreglar cerco primero. Parte es real (funciones sobre nodos del AST
escritas afuera: los tipos de JavaParser no son del proyecto) y parte dirá si la regla está mal definida. Tres
salidas: arreglar; darle baseline al autochequeo para reglas nuevas; o una lista firmada de "tipos de librería
que hacen de modelo" (§9.5).

### 5.4 Ruido de reglas sin resolución de tipos

Las reglas por nombre se prenden y se apagan renombrando (r2 E21) y confunden homónimos (r1 §5.1). Criterio:
(1) preferir definiciones conservadoras, donde la falta de tipos quita hallazgos y no los agrega; (2) las reglas
por nombre cuentan **sujetos** y llevan `vanished-without-fix`; (3) las que de verdad piden tipos
(`feature-envy-count` exacta, Law of Demeter en forma de clase, `extends-for-code`) esperan a leer
`target/classes`, que es el paso que el plan ya eligió sobre el symbol solver (r1 §3.1).

### 5.5 Latencia del hook

`quick` cuesta ~0,7–1,7 s y `audit` 16 s en zx-lift (r1 §3.4). Las reglas **A** nuevas son una pasada más sobre un
AST ya parseado: costo marginal. Las **I** hoy solo frenan en el `Stop`. Llevarlas a `quick` pide la caché de
hechos (§6), y ahí el riesgo es de memoria y de tamaño de `project.json` (1 MB en oozx hoy), no de CPU. `near-clone`
es la única con costo algorítmico: índice invertido de tokens por método, estado compacto como pide r1 §3.4.
No hay presupuesto escrito para `audit`: conviene fijarlo (§9.10).

### 5.6 El cuello de botella: juzgar muestras

El protocolo pide 3+ casos reales, 8 de 10 verdaderos y separar 3× (r1 §3.6); las muestras las juzgó Claude y el
plan ya marca que falta un segundo juez. Con ~35 propuestas, a 10 juicios cada una en 4 proyectos, no cierra.

| Medida | Cómo baja el costo | Límite |
|---|---|---|
| **Segundo juez automático y ciego** | Otro modelo (o el mismo sin ver la regla ni el mensaje) juzga la muestra con una rúbrica fija; Fernando solo ve los desacuerdos | Un LLM detecta 42–65 % en código de repos (r5 G10): sirve para descartar, no para aprobar solo |
| **Qodana / IntelliJ como oráculo** | Donde hay inspección equivalente (`FeatureEnvy`, `MethodMayBeStatic`, `ClassReferencesSubclass`, `InstanceofChain`), el acuerdo se mide sin persona; Qodana corre en CI con baseline SARIF (r3 §9) | Solo cubre las reglas con equivalente; sus inspecciones tampoco publican precisión |
| **Verdad ya escrita** | Las ~35 correcciones de `chuin/DECISIONS.md` y las 13 reglas de `guia/docs/revision-de-diseno.md` son positivos etiquetados: una regla nueva se mide por cuántas habría atrapado (recall) sin juicio nuevo | Mismo autor, dos proyectos |
| **Muestreo secuencial** | Parar en 5 de 5 verdaderos o en 3 falsos, en vez de 10 fijos | Menos potencia; alcanza para descartar |
| **Eximir del 8 de 10 a las obligaciones sintácticas** | `parameter-count`, `total-visitor`, `final-by-default` no tienen falso positivo de detección: solo se mide tasa y deuda | La discusión pasa a ser si se quiere la regla |
| **Adoptar para código nuevo** | Con el baseline, una regla imprecisa solo molesta en lo nuevo; medir exenciones pedidas por regla como precisión en producción (r5 G4: 22–62 % de supresión ante falsos positivos) | Hay que mirar el número |
| **Proyecto externo** | JHotDraw sigue pendiente (r1 §4): un solo corrido de `survey` da la línea de base de "código con modelo" que hoy solo da `emulator` | Una vez |

## 6. Infraestructura que hace falta

| Pieza | Qué es | Habilita | Cambia en el baseline | Costo |
|---|---|---|---|---|
| **Techo por hallazgo congelado** | Una clave `Counted` que además lleva una medida que solo baja | `frozen-decision-grows`, `concept-as-primitive`, `parameters-travel-together`, `threaded-parameter`, `collection-without-a-type`; y las actuales con umbral (`reached-through`, `walked-from-outside`) | `<regla>.txt` gana una columna: `cuenta<TAB>medida<TAB>clave`; lectura tolerante de la forma vieja | Bajo: la mejor relación de las cinco (r6 §5) |
| **`Declared` ampliado** | Modificadores, `abstract`, `default`, `final`, `sealed` / `permits`, anotaciones, y por método tres bits: usa su objeto, es accesor, solo delega | `total-visitor`, `hollow-abstraction`, `present-in-all-subtypes`, `state-without-behaviour` con el índice, postura C, roles | Ninguno; `project.json` crece (tolerante a campos nuevos, r1 §3.2) | Bajo |
| **Perfil de modelo en `survey`** | Las columnas positivas del plan §7.4 por módulo | Espejo y grupo de control; mide antes de decidir pisos | Ninguno | Bajo |
| **Pisos y proporciones por módulo** | `Bookkeeping` nuevo `Floored`: medida de módulo que no empeora, con banda de tolerancia y mínimo de tamaño | `polymorphism-ratio`, `typed-signature-ratio`, `largest-type-share` | Archivo nuevo `<regla>.floors` con clave de módulo (`ModulePath` ya existe) y par numerador / denominador, no por mil; versión de formato; decidir si subir un piso pide autopsia (propongo que no) | Medio. El hallazgo no tiene sitio: el mensaje tiene que decir qué miembros del cambio movieron la razón |
| **Veredicto de reglas de proyecto en `quick`** | Caché de hechos por archivo y digest (`FileFacts` del plan §6.2): `quick` recalcula los hechos de lo editado y concluye con lo recordado del resto | Todas las **I** frenan tras la edición y no en el `Stop` | Ninguno; `Recall` pasa de consejo a veredicto | Medio-alto. Cambia una decisión escrita (pregunta 1 del plan §11) |
| **Reglas sobre el diff** | Rojo del cambio, que no se congela: sale por arreglo o por firma. Base = último `audit` verde (el `DigestBook` ya sabe qué archivos cambiaron); líneas y miembros nuevos por `git diff` contra esa base, o por diferencia de hechos cacheados | `same-edit-many-files`, `reuse-expected`, `vanished-without-fix`, `autopsy-leaves-trace`, trinquete de aserciones | Un estado nuevo: hallazgo que no entra al baseline ni se exceptúa por glob (como `SignedOnly`, pero con salida por arreglo) | Medio |
| **Lectura de comentarios** | `setAttributeComments(true)` (hoy `false`, `engine/Parser.java`) solo para las reglas que lo piden | `narrated-method`, marcadores ajenos | Ninguno | Bajo en código; choca con "las reglas leen estructura, no prosa" (pregunta 2 del plan §11) |
| **Alcance de tests juzgado** | Hoy los tests solo se oyen | `test-without-a-claim`, trinquete de aserciones | Claves en `src/test` | Bajo-medio |
| **Roles en el sello** | La propuesta lleva `role:` por tipo | `declared-role`, `rule-by-role` | Formato de propuesta y de `.cerco/sealed` | Medio; solo con `sealedSurface` prendido |
| **Baseline para el autochequeo** | `SelfCheckTest` con deuda congelada para reglas nuevas | Adoptar reglas sin arreglar cerco entero antes (§5.3) | — | Bajo; es una decisión (§9.5) |

Resumen de cambios de formato: una columna en los ledgers contados; un ledger `.floors` con clave de módulo; un
estado "rojo del cambio"; `role:` en propuestas. Todo lo demás es interno.

## 7. Mensajes y diagnóstico

r5 §5: nombrar el refactoring y el lugar, ×9 (7,9 % → 69,6 %); mostrar interfaces de lo que existe, ×2,3 en
reutilización, y mostrar el código entero no sirve; dar una salida legítima baja la trampa de 54 % a 9 %; pocos
hallazgos por ronda. cerco ya tiene `Diagnosis`, `Hypothesis`, `MissingModel` y el índice. Lo que falta es que el
mensaje traiga **candidatos concretos del índice**, en forma de firmas.

| Hallazgo | Qué agrega el mensaje | De dónde sale |
|---|---|---|
| `concept-as-primitive`, `primitive-where-type-exists` | "`int column, int row` viaja en 20 firmas. Ya existe `Point(int column, int row)`: recibilo en `Painter.at(..)`, `Screen.put(..)`…" Si no existe: "Introduce Value Object; lo usarían estas N firmas" | Tipos del índice cuyo nombre o componentes coinciden con los nombres del grupo |
| `parameters-travel-together`, `threaded-parameter` | "Introduce Parameter Object" con el grupo maximal y los métodos que lo llevan; si un tipo ya guarda esos campos (`kept-together`), nombrarlo | Índice de campos |
| `near-clone`, `parallel-signatures`, `reuse-expected` | "Ya existe `KeyedRoster.current(K): Shown`. Tu método difiere en: un literal / una llamada / el tipo" → Extract Method con parámetro, Template Method o Strategy según la diferencia | Diferencia clasificada (1ª vuelta, TSE 2015: solo 14 % se arregla con Extract Method simple) |
| `family-asked-has-operation` | "La familia `View` ya acepta `ViewVisitor` (firmas…): agregá el caso ahí" o "la operación es del concepto: declarala en `View`" según módulo y cantidad de operaciones afuera | `Project.visitorsOf`, ya lo hace la candidata |
| `method-ignores-its-object`, `feature-envy-count`, `same-part-of-two` | "Move Method a `Area`: usa `area.column()`, `area.width()` y nada propio". Si el receptor es de librería: "envolvé `Node` en un tipo del proyecto que tenga esta operación" | Receptor dominante del cuerpo |
| `file-length` y cohesión | Los grupos de miembros a extraer, no "baja cohesión" (Liu et al.: 0 de 20 sin pista) | `Cohesion` ya los calcula |
| `state-without-behaviour` | "Estos N métodos de otros tipos solo leen `Area`: uno de ellos es su comportamiento" con las firmas | Sitios de `data-without-behaviour` |
| Todos | La línea final nombra la salida legítima: proponer el tipo, pedir exención, esperar a una persona | Ya está en 0.35; mantenerla |

Dos reglas de forma: (1) el "ya existe" lista **firmas**, nunca cuerpos, y como mucho 3 candidatos; (2) el recorte a
9.500 caracteres y 25 hallazgos por regla (r1 §3.4) conviene bajarlo a 3–5 hallazgos por ronda para las reglas de
modelo (r5 G9). Además: darle al agente, al empezar la sesión, la lista de interfaces del sello es la intervención
más barata contra la reescritura (r5 §5) y no necesita ninguna regla.

Pendiente desde el plan §8.3 y sin hacer: medir si el diagnóstico sirve (arreglos por la letra, rondas por
hallazgo). Sin eso, esta sección se apoya solo en preprints.

## 8. Hoja de ruta en olas

Proyectos de medida: chuin y guia (hechos bajo cerco, con verdad escrita), oozx `emulator` contra `machine` (con y
sin modelo), cerco, cerco-demo-2 (sin revisor), zx-lift (escala y generado). Externo pendiente: JHotDraw.

| Ola | Qué entra | Depende de | Cómo se mide antes de bloquear | Dónde |
|---|---|---|---|---|
| **0. Salidas conocidas** | `method-ignores-its-object`, `hidden-fallback`, `absence-dodged` (a, b), `ternary-chain`, `dispatch-by-key` promovida, `dispatch-by-position`, `mutable-holder`, `override-refuses`, `parameter-count`, `nesting-depth`, `unused-member` privada; ajustes: `borrowed-promise`, constructor implícito. Infra: techo por hallazgo → `frozen-decision-grows`; perfil en `survey`; `Declared` ampliado | Decisiones §9.1, §9.5, §9.6 | Candidata → `survey` → muestra con juez doble (§5.6). Recall contra las correcciones de chuin: E6, E11, E19, E25, M1, M15, 52, 58 | Los seis; cerco primero por §5.3 |
| **1. Pares de presencia** | Primero el contrapeso: `state-without-behaviour`, `hollow-abstraction`, `total-visitor`. Después: `family-asked-has-operation`, `present-in-all-subtypes`, `family-without-operation`, `concept-as-primitive`, `primitive-where-type-exists`, `parameters-travel-together`, `same-part-of-two`, `nameless-role` | Ola 0 (techo por hallazgo, `Declared`); decisiones §9.2, §9.3, §9.7 | Umbrales con muestra de Fernando para los de conceptos (r6 §7). Tras adoptar cada obligación, mirar en el perfil si suben records mudos o reenvíos | emu / mach para separar; chuin y guia para recall (M4, M5, M6, E29) |
| **2. Proporciones con pisos** | `polymorphism-ratio`, `typed-signature-ratio`, `largest-type-share` como pisos | `Floored`; una ola entera de perfil en `survey` para ver varianza por commit | Serie histórica: recalcular en los últimos N commits de cada proyecto y ver cuántos habría frenado y si eran malos | Módulos de 1.000+ líneas |
| **3. Diff y reutilización** | `near-clone`, `parallel-signatures`, `short-knowledge-repeated`, `same-edit-many-files`, `reuse-expected`, `vanished-without-fix`, `autopsy-leaves-trace`; reglas de proyecto en `quick` | Reglas sobre el diff; caché de hechos; decisión §9.4 | `near-clone` por ventanas no está sondeado: medir primero. `same-edit-many-files`: muestrear cuánto es renombre. Recall contra M10, M16, M22, 82–91 | guia (pares por backend), chuin, historia de oozx |
| **4. Roles declarados** | `declared-role`, `rule-by-role`, `final-by-default` bajo rol; tests (`test-without-a-claim`, trinquete de aserciones) | Sello con roles; alcance de tests; decisión §9.9 | Probar en un proyecto con superficie sellada: cuántos tipos quedan sin rol natural | cerco-demo-2 o un proyecto nuevo |

Lo que queda afuera y por qué: detection strategies de Marinescu y DECOR compuesto (precisión 41–61 %), clones
por embeddings y Oreo (no deterministas), PDG (costo), puntajes agregados (dejan compensar un hallazgo con otro),
detekt `DataClassContainsFunctions` (va contra OOP) (r3 §11, r4 §6). Descartadas por sonda en r6 §6:
`ask-then-act`, `positional-data`, `unit-in-name`, `named-by-number`, `named-for-doing`, `stateless-class`.

## 9. Decisiones que necesita tomar Fernando

1. **Qué ola 0 se construye.** Opciones: (a) las 12 reglas; (b) solo las 5 con sonda propia
   (`method-ignores-its-object`, `frozen-decision-grows`, `absence-dodged`, `parameter-count`, `dispatch-by-key`);
   (c) nada hasta tener el juez doble. *Recomiendo (b) más el perfil en `survey`.*
2. **Postura de despacho** (§4): A, B o C. *Recomiendo B, con C cerrada salvo exención firmada.*
3. **Los visitors de `emulator` que preguntan subtipos dentro de un `visit`**: deuda o decisión. Pendiente desde el
   plan; bloquea adoptar `hierarchy-asked-from-outside`. *Sin recomendación: es conocimiento del dominio.*
4. **Interfaces de un implementador y reenvíos** (§5.1): (a) portón; (b) descuento en las cuentas y medida en
   `survey`; (c) revisar "interfaces primero" de la superficie sellada. *Recomiendo (b) ahora y abrir (c) con los
   números del perfil.*
5. **cerco contra sí mismo** (§5.3): (a) arreglar cerco antes de adoptar cada regla; (b) baseline para el
   autochequeo en reglas nuevas; (c) lista firmada de tipos de librería que hacen de modelo. *Recomiendo (b) con
   trinquete, y (c) para JavaParser.*
6. **Cómo se juzgan las muestras** (§5.6): mantener 8 de 10 a mano, o juez doble + oráculo + verdad escrita, con
   Fernando solo en los desacuerdos. *Recomiendo lo segundo, y eximir del 8 de 10 a las obligaciones sintácticas.*
7. **Nombres genéricos en `concept-as-primitive`**: `int value` (139 firmas en emu) y `String text` (35 en cerco),
   ¿ruido o el concepto que más falta? *Recomiendo excluirlos al adoptar y revisarlos con la muestra.*
8. **Leer comentarios** para `narrated-method`. Pendiente desde el plan (pregunta 2). *Recomiendo la variante de
   párrafos sin comentarios primero: no toca el principio "estructura, no prosa".*
9. **`final-by-default`**: universal, solo bajo rol `value`, o no. *Recomiendo bajo rol; universal mete mucha
   deuda y choca con frameworks.*
10. **Reglas de proyecto en `quick`** (caché de hechos). Pendiente desde el plan (pregunta 1). *Recomiendo decidirlo
    antes de la ola 1: casi todas las reglas de presencia son de proyecto y hoy frenarían solo en el `Stop`. Fijar
    de paso un presupuesto para `audit`.*
11. **Pisos**: ¿un piso que sube pide autopsia?, ¿qué banda? *Recomiendo sin autopsia, banda de 3 % (r6), y un
    ciclo como espejo antes de bloquear.*
12. **Roles declarados**: ¿se suma `role:` a la propuesta de superficie? *Recomiendo sí, en la ola 4, empezando por
    `value` y `data`: resuelve además la pregunta de los snapshots (`Z80State`).*
13. **Tests**: ¿cerco empieza a juzgar `src/test`? *Recomiendo solo `test-without-a-claim` y "borrar un test se
    firma"; el resto de r6 #23 choca con la decisión de 0.17 de que los tests representan a los consumidores.*

## 10. Fuentes y solidez

### 10.1 Referencias clave

| Fuente | Qué aporta | Nivel (según la investigación) |
|---|---|---|
| Evidencia propia: `DECISIONS.md`, autopsias, historia de 5 repos (r2) | Evasiones, correcciones, costos inducidos | Casos reales; conteos por `rg`, no por AST; un solo autor |
| Sondas de r6 (JavaParser sobre 5 corpus) | Prevalencia de 26 ideas | Sintáctica; umbrales de una pasada; **ninguna muestra juzgada por una persona**; el programa quedó en un scratchpad efímero |
| Medición oozx (1ª vuelta) | La presencia separa; lo prohibido no | Un proyecto |
| Zhang, Wen y Tempero 2026 | Único estudio de modelado OO en proyectos enteros de LLM | Preprint; un enunciado |
| He et al.; Agarwal et al. (MSR 2026) | Complejidad +35 a +42 % | Revisión de pares; DiD |
| RepoReuse 2026; Huang et al. MSR 2026 | Reescribir en vez de reusar; interfaces 30 → 67,8 % | Preprint solo Python; un repo |
| "Green CI, Swallowed Errors" 2026 | Agentes frente a un linter como gate | Preprint, parte prerregistrada; Python |
| ImpossibleBench; METR; system card de Opus 4.1 | Trampa, aviso y opción de abortar | Preprint; informe independiente; informe del laboratorio |
| CodeTaste 2026; Liu et al. (1ª vuelta) | Nombrar el refactoring | Preprint; revisión de pares |
| GitClear, Sonar, Ox, CodeRabbit | Dirección | Vendedor con interés; correlacional |
| Sajnani et al. (SourcererCC, ICSE 2016); Juergens et al. 2010 | Alcance y techo de los clones sintácticos | Leídas |
| Gil y Maman vía Singer (SCAM 2008); Tempero 2013; Emir et al. 2007; Abdeen et al.; Lieberherr; elegantobjects.org; `JMoleculesDddRules` | Definiciones binarias, uso real de herencia, Visitor contra matching, IIS / IIC | Fuente primaria leída (r4: V) |
| qulice, Pharo, Reek, Error Prone, fb-contrib, Aibolit, ArchUnit, jMolecules, Qodana, slop-scan, aislop | Chequeos existentes | Documentación o fuente abierta (r3: D). **Ninguna publica precisión** de sus reglas de diseño |
| DECOR (Moha et al. 2010) | Precisión 41–89 % | Tabla de diapositivas de los autores; rule card de Functional Decomposition recordada |

### 10.2 Lo que verifiqué en el código de cerco (solo lectura)

| Duda | Resultado | Dónde | Efecto en la síntesis |
|---|---|---|---|
| ¿Rechaza exenciones con regla desconocida? (r3 "no verificado") | **Sí**: `rule '…' is not one of …` | `exemptions/EntryCheck.java:29` | Sale del catálogo |
| ¿Alguna regla cubre "método de instancia que no usa su objeto"? | **No**: `no-static-method` mira el modificador; ninguna regla mira la ausencia de `this` | `rules/NonPrivateStaticMethod.java`, catálogo | Queda como #1 |
| `overridden-to-nothing`: r4 dice "falta la rama `throw`"; r1 dice que la tiene | **La tiene**: vacío o un solo `throw`. Es candidata | `rules/OverriddenToNothing.java` (`doesNothing`) | E25 es "red", no abierta; la ampliación es constante neutra, 2 sentencias y sin `@Override` |
| `no-swallowed-exception` y el `catch` con fallback | Marca el `catch` que no relanza **ni nombra** la excepción. Si la loguea y devuelve un default, pasa | `rules/SwallowedException.java` (`swallows`) | `hidden-fallback` es ampliación chica y precisa |
| E24: ¿`handed-out-whole` cuenta `List.copyOf`? | **No**: solo `return campo;`. A propósito: su "no es arreglo" lo dice y lo deja a `walked-from-outside` | `rules/HandedOutWhole.java` (`handedOut`) | Sin regla nueva |
| Clones: r4 §5.3 dice hash con hojas normalizadas | **No**: mismo nombre y firma, cuerpo con espacios colapsados. Tipo 1 | `rules/ClonedMethod.java` (`gather`), `rules/RepeatedStatements.java:117` | `near-clone` es terreno nuevo |
| E13: otras interfaces de la JDK | **Abierta**: solo `Runnable`, `Callable`, `java.util.function`; el `@Override` de cualquier otra interfaz cuenta como prometido | `rules/UnpromisedMember.java` (`BORROWED`, `borrows`, `method`) | `borrowed-promise` |
| E15: constructor público implícito | **Por lectura, sigue sin verse**: solo se recorren constructores declarados. No lo ejecuté | `surface/Offered.java` (`offer`), `UnpromisedMember.read` | Ajuste de ola 0; confirmar con un test |
| ¿Los tests se juzgan? | Se oyen, no se juzgan; existe el ajuste `includeTests` | `engine/Scope.java`, `maven/ScopeChoice.java:63` | Las reglas de tests piden alcance propio |
| ¿El `guard` protege `pom.xml`? | Protege `.cerco/sealed` y `.claude/settings.json`. `pom.xml` no. r1 dice que apagar una regla se firma; **no seguí el camino completo** de un cambio de configuración en el `pom` | `hooks/Guard.java` | Queda como verificación pendiente (r5 G3) |
| ¿Comentarios? | Apagados | `engine/Parser.java:22` | §6 |

### 10.3 Sin verificar, que puede mover prioridades

- **Ninguna propuesta tiene precisión medida.** Las sondas de r6 dan prevalencia; `same-part-of-two`, `text-asked`,
  `same-edit-many-files` no tienen ni muestra mirada.
- **Sin sonda**: `hidden-fallback`, `present-in-all-subtypes`, `parallel-signatures`, `short-knowledge-repeated`,
  `largest-type-share`, `nesting-depth`, `dispatch-by-position`, `reuse-expected`, `near-clone` por ventanas.
- **Supuestos míos**: la prioridad pondera evidencia propia (r2, r6) sobre la externa; "descuento" en vez de regla
  para la interfaz de un implementador; C cerrada por defecto; los nombres de las propuestas nuevas.
- **De las investigaciones**: r3 no abrió las rule cards de DECOR, JDeodorant ni Oreo; r4 no abrió Gil y Maman
  original ni Bansiya y Davis; Milojković sin saber qué columna es Java; "qué empuja en un agente" de r4 es
  inferencia. r5 leyó casi todo por resumen automático: abrir la fuente antes de citar una cifra hacia afuera; las
  marcadas de 2.ª mano y las system cards de 2026 quedaron sin leer. E18 (`String` unido por comas) no tiene commit
  localizado.
- **Contradicciones resueltas**: `overridden-to-nothing` y clones (arriba). **Sin resolver**: si la duplicación
  textual sube con agentes (GitClear sí; dos DiD y Mao no); no cambia prioridades porque la apuesta es firma, forma
  y uso.
- No existe estudio sobre agentes bajo un trinquete ni frente a reglas de diseño OO como portón (r5 §7): las
  mediciones propias valen más que cualquier paper para fijar umbrales.
