# cerco: resolución de tipos real para las reglas candidatas — plan por fases

- **Base**: `main` en `d24e9b1` (cerco **0.40.0**), árbol limpio. La calibración cerró sin adopción
  (`cerco-gramatica-calibracion-status.md`): las tres reglas de conceptos no llegan a 8 de 10 en muestra fresca
  (4/10, 4/9, 2/10; juez ciego 1/10, 0/9, 2/10). El 2026-12-07 Fernando aceptó que la palanca es **resolver tipos**,
  no otra vuelta de ajustes léxicos.
- **Insumos**: `cerco-gramatica-calibracion-f10-resultados.md` (§3 muestra fresca, §7), `cerco-gramatica-paso2-f3-resultados.md`
  (§5 `method-ignores-its-object`), `cerco-gramatica-paso2-complete.md`, `cerco-gramatica-calibracion-plan.md`
  (C2 criterio de ajuste, C4 muestra fresca, C7 juez ciego), `cerco-gramatica-paso2-plan.md` (D1: 3+ casos reales,
  8 de 10, deuda reconocida), fichas `doc/reglas/{method-ignores-its-object,concept-as-primitive,parameters-travel-together,primitive-where-type-exists,state-asked-through-queries}.md`,
  `doc/CERCO.md` §5.3 y §8 (memoria y tiempos) y línea 540 (la decisión vieja "sin symbol solver", que este plan revisa).
- **Rutas**: relativas a `src/main/java/com/fpetrola/cerco/` salvo que empiecen con `src/`, `doc/` o `wiki/`.
  `T/` = `src/test/java/com/fpetrola/cerco/`, `G/` = `src/test/resources/golden/`.
  `S/` = `/tmp/claude-1000/s/813170221273/scratchpad/` (se puede borrar: nada que haya que conservar va ahí).
  `K/` = `/home/fernando/detodo/cerco-sondas/` (copias de chuin `9c8012f`, guia `a2408ac` y oozx `0d03449ad`, esta
  última con `git archive`; salidas de la calibración en `K/calibracion/`). Las salidas de este plan van a `K/tipos/fN/`.
- **Ejecución**: una fase por sesión de mad-hatter (TDD: test primero, código mínimo), revisada por
  queen-of-hearts, un commit por fase. Cada fase deja `cerco-resolucion-tipos-phase-N-complete.md`; el estado va en
  `cerco-resolucion-tipos-status.md`; los informes de medición, en `cerco-resolucion-tipos-fN-resultados.md`.
- **Máquina**: 6 GB. **Una sola corrida de Maven a la vez**, nunca en paralelo ni en segundo plano junto a otra.
  En la fase, solo las clases tocadas (`mvn -q test -Dtest='A,B'`); la suite entera una vez, al cerrar la fase.
- **Restricciones**: no se toca guia, chuin, oozx ni cerco-demo-2: solo copias en `S/` o `K/`, o `git archive`, y
  en las copias solo se lee (el `survey` escribe en su `target/`). En oozx nunca `mvn install`. **Sin push.**
  **Nunca se escribe una firma a nombre de Fernando**: `SelfCheckTest.SIGNED` y `.cerco/sealed/` no se tocan.
  `src/test/resources/selfcheck/frozen.txt` **solo pierde líneas**.
- **Estilo**: el de cerco. Código, Javadoc, `RuleCard` y detalles en inglés; docs, fichas y commits en castellano.
  `T/rules/SelfCheckTest` y `T/ArchitectureTest` verdes en cada commit; el código nuevo entra en los techos activos
  (sentencias 15, parámetros 4, decisiones 5, anidamiento 3, `type-fields` 8, archivo ≤ 300 líneas).
  Los nombres de clases nuevas que da este plan son **tentativos**: los elige quien implementa.

---

## TL;DR

Se agrega a cerco un **servicio de resolución** sobre el symbol solver de JavaParser, **apagado por defecto** y
encendido solo en `survey` (donde corren las candidatas). Con el servicio apagado cerco hace byte por byte lo
mismo que 0.40.0: ninguna regla activa cambia, ningún baseline se mueve, `quick`, `check` y `audit` no cargan el
solver. Las cinco candidatas pasan una por una a usar identidad resuelta; cada una se vuelve a medir con el arnés
y con muestra fresca y juez ciego. El plan termina en una **pausa de adopción**.

Hay **dos pausas**: F0 (factibilidad medida y techo por regla, antes de escribir código de producción) y F11.

| Fase | Qué | Regla | Toca | Depende de | Riesgo |
|---|---|---|---|---|---|
| F0 | Spike medido en cerco, chuin, guia, oozx + techo en papel por regla. **Pausa** | — | nada de `src/main` | — | bajo |
| F1 | Dependencia y servicio de resolución, apagado; goldens idénticos | — | `pom.xml`, `engine/Parser`, paquete nuevo | F0 | medio |
| F2 | Classpath: `survey` lo pide a Maven con tolerancia; el arnés lo recibe por archivo | — | `maven/`, `T/golden/CalibrationMetricTest` | F1 | medio |
| F3 | Identidad de tipos declarados (nivel 1) e informe de cobertura | — | paquete nuevo, `project/` (sin tocar `Declared`) | F2 | medio |
| F4 | `primitive-where-type-exists` sobre identidad resuelta; medir, muestra, juez | PWT | `rules/` | F3 | bajo |
| F5 | `concept-as-primitive`; ídem | CAP | `rules/`, `project/Fitting` | F3 | medio |
| F6 | `parameters-travel-together`; ídem | PTT | `rules/Carrier*` | F3 | bajo |
| F7 | Expresiones (nivel 2): a qué se liga un nombre, tipo del receptor, a qué se liga una llamada | — | paquete nuevo | F3 | alto |
| F8 | `method-ignores-its-object`; medir, muestra, juez | MIO | `measure/`, `rules/` | F7 | medio |
| F9 | `state-asked-through-queries`; ídem | SAQ | `rules/` | F7 | medio |
| F10 | Activas **en sombra**: qué cambiaría con identidad resuelta. Solo informe | activas | solo test `metrics` | F3, F7 | bajo |
| F11 | Versión 0.41.0, sondeo, fichas, informe. **Pausa de adopción** | todas | `pom.xml`, `doc/` | todas | bajo |

**Orden**: F0 → pausa → F1 → F2 → F3 → F4 → F5 → F6 → F7 → F8 → F9 → F10 → F11. F4–F6 solo necesitan el nivel 1
(barato); F8–F9 necesitan el nivel 2 (caro), por eso van después aunque `method-ignores-its-object` encabece la
lista del pedido (pregunta abierta 1). Una fase de regla cuyo techo de F0 quede por debajo de 8 de 10 **se achica**
(D6).

---

## Lo que se verificó (0.40.0)

### En el código

- **Parseo** (`engine/Parser`): una `ParserConfiguration` (`JAVA_21`, sin comentarios), un `JavaParser` nuevo por
  archivo, sin symbol resolver. `engine/Feed` parsea de a 16 archivos o 768 KB en paralelo y los entrega de a uno.
- **Los árboles no se guardan**: `Pass.visit` llama `project.learn(file)`, después a cada `Inspection.visit(file)`
  y suelta el árbol. Es la razón de que 52 MB de fuentes entren en 768 MB (`doc/CERCO.md` §5.3). Un solver que
  retiene unidades parseadas va contra eso: hay que medirlo y acotarlo.
- **Identidad de tipos**: `Declarations.simple(Type)` reduce todo a nombre simple sin argumentos. `Declared` es un
  record de **9 componentes** (`qualified, kind, supertypes, permits, fields, operations, constants, top, file`),
  congelado en 9 por `type-fields` en `src/test/resources/selfcheck/frozen.txt:21`: **no admite un décimo**.
  `Project.names` va por nombre simple; `declared(String)` devuelve el **primer** homónimo y solo el primero
  registra sus supertipos. El único camino que distingue homónimos es `Project.declared(TypeName)` con
  `TypeName.means` (calificado si el archivo lo escribió o lo importó; si no, mismo paquete, import con `*` o anidado).
- **Tipos de expresiones**: `project/Names` (`typeOf`, `chainOf`, `isField`) solo ve el archivo; campos heredados y
  resultados de llamadas quedan para `Project.typeOf(Chain)`, que salta por nombre simple. Unas 15 reglas arman
  `new Names(new ImportTable(unit))`.
- **Lo desconocido ya calla**: `Optional.empty()` en `WhenKnown`, `Names`, `Project.typeOf(Chain)`. "No resolvió"
  entra en ese mismo molde.
- **`project.json`** (`target/cerco/project.json`, `project/Recall`): lista de `Declared`, la escribe una corrida
  completa y la lee una parcial; sin invalidación; "only feeds the readings, which are advice".
- **Mojos**: ninguno declara `requiresDependencyResolution`; `audit`, `quick` y `survey` son agregadores;
  inyectan `MavenSession` y `MavenProject`. El hook corre `mvn -q -o` con `MAVEN_OPTS=-Xmx1g` fijo
  (`hooks/MavenRun.OPTIONS`); `quick` desde el hook tarda 1,7 s en zx-lift, Maven incluido.
- **Activa o candidata es una lista**: `rules/RuleCatalog.every()` contra `rules/CandidateCatalog.all()` (17). Las
  candidatas **solo corren con `mvn cerco:survey`**: sin baseline, sin veredicto, nunca en `quick`, `check` ni `audit`.
- **Baseline**: clave `archivo|sitio` sin línea. Un hallazgo congelado que desaparece con el digest del archivo
  igual es `loosened` (lo limpia solo una persona con `approve`); uno nuevo es rojo. Las lecturas no entran en la clave.
- **Lo que fija a cerco sobre sí mismo**: `T/golden/RuleFindingsGoldenTest` (activas **y candidatas**, byte por
  byte, sobre `G/corpus/` leído como texto bajo la raíz ficticia `/project`, **sin classpath**) y `T/rules/SelfCheckTest`
  (fuentes vivas contra `frozen.txt`). `T/rules/CalibratedCandidatesTest.onlyCandidatesAskWhichTypesHoldAGroup`
  falla si otra clase de `src/main/java` llama a algo que se llame `holding`.
- **Arnés**: `T/golden/CalibrationMetricTest` (`@Tag("metrics")`), con `-Dcerco.variants`, `-Dcerco.calibration.out`
  y `-Dcerco.calibration.rules`. La muestra para el juez ciego **no la saca el código**: se hizo a mano y quedó en
  `S/f10/`, que no es durable.

### Dónde adivina cada regla y qué le contestaría un resolver

| Regla | Hoy | Pregunta al resolver | Nivel |
|---|---|---|---|
| `primitive-where-type-exists` | compara el texto del tipo del parámetro con el tipo simple del campo del portador; `mayTake` descarta homónimos de librería solo con imports de un tipo; `builds` por `endsWith` | tipo calificado del parámetro y del campo del portador; si el candidato es **el** tipo visible desde este archivo; qué tipo construye o devuelve el método | 1 |
| `concept-as-primitive` | primitivo por texto (`String`, `int`, `long`); concepto → tipo por capitalizar el identificador contra nombres simples (`Fitting.named`); homónimo de librería por imports de un tipo | tipo resuelto del parámetro; si `Rule` es del proyecto o de una librería visible acá; si la firma redefine otra | 1 (+2 para la evidencia de uso) |
| `parameters-travel-together` | `project.declares(texto)`: `List<Rule>`, `Rule[]` y `pkg.Rule` no cuentan como del proyecto, y un tipo de librería con el mismo nombre simple sí; redefinición por nombre y aridad; familia por nombre simple | tipo calificado de cada parámetro y de su elemento; si es del proyecto; qué método redefine | 1 |
| `method-ignores-its-object` | un nombre suelto es "del objeto" si es campo de este tipo o **empieza en minúscula**; toda llamada sin receptor cuenta como uso del objeto; redefinición solo por `@Override` | a qué se liga el nombre (campo propio o heredado, import estático, miembro de la clase de afuera); si la llamada sin receptor es de instancia de este tipo; si redefine sin anotación | 2 |
| `state-asked-through-queries` | JDK por import, prefijo `java.` o una lista fija de nombres; una lista fija de métodos (`isEmpty`, `size`...) excluida sea quien sea el receptor; solo campos propios; familia por nombre simple | tipo del campo receptor y si es JDK, librería o proyecto; a qué declaración se liga `campo.isX()`; tipo calificado para buscar la familia | 2 |

### Lo que se midió para este plan (prueba descartable)

Se escribió **una** clase descartable, `/tmp/claude-1000/s/813170221273/scratchpad/tipos-spike/Spike.java` (no es
código de cerco y no se conserva), que arma `CombinedTypeSolver` = `ReflectionTypeSolver` + un
`JavaParserTypeSolver` por raíz `src/main/java` y `src/test/java` + `JarTypeSolver` por jar, y sobre los archivos
de `src/main/java` intenta resolver cada tipo escrito, cada llamada y el tipo de cada receptor. Corrió con
`java -Xmx1g`, sin Maven, sobre el checkout de cerco (solo lectura), `S/chuin`, `S/guia` y `K/oozx`.
Solo cerco tuvo jars (los 46 de su classpath); los otros tres corrieron **solo con fuentes y JDK**.

| Proyecto | Archivos | Tipos escritos | Llamadas | Receptores | Tiempo tipos | Tiempo llamadas | Pico heap | Retenido | RSS |
|---|---|---|---|---|---|---|---|---|---|
| cerco (con jars) | 596 (incluye fixtures) | 97,3 % de 13 153 | 91,6 % de 19 724 | 94,1 % | 1,0 s | 8,7 s | 506 MB | 169 MB | 756 MB |
| chuin (sin jars) | 138 | 98,4 % de 1 518 | 97,8 % de 1 865 | 98,7 % | 0,6 s | 0,8 s | 143 MB | 38 MB | 366 MB |
| guia (sin jars) | 253 | 98,8 % de 3 447 | 93,3 % de 2 524 | 95,5 % | 1,4 s | 1,8 s | 167 MB | 72 MB | 403 MB |
| oozx (sin jars) | 467 | 89,4 % de 9 294 | 82,6 % de 13 285 | 79,1 % | 2,4 s | 6,1 s | 755 MB | 241 MB | — |

Lo que eso dice, con sus límites:

- **Resolver tipos declarados es barato** (1 a 3 s por proyecto entero) y resuelve 97–99 % con las fuentes y los
  jars a mano. **Resolver llamadas es caro** (unas 5 a 8 veces más) y resuelve menos.
- **Sin jars se cae**: en oozx casi todo lo no resuelto son tipos de JavaParser (`Statement`, `Expression`,
  `NameExpr`...) y un `Desk` que no encontró en ninguna raíz (a investigar en F0). Con classpath debería subir; no
  se midió.
- **Un archivo solo, JVM nueva** (lo que costaría en `quick`): `project/Declarations.java` con jars, 2,3 s de
  pared (1,6 s en llamadas); `project/Fitting.java` sin jars, 0,9 s. Los tipos declarados solos: 0,2–0,3 s. El
  presupuesto de hoy es 1,7 s **en total**.
- **Piso de memoria**: con `-Xmx128m` los tipos de cerco no terminaron en 100 s (el recolector no da abasto); con
  `-Xmx256m` un archivo solo anda. El pico de oozx (755 MB con `-Xmx1g`) queda cerca del `-Xmx1g` del hook.
- **El solver falla de más formas que "no resuelto"**: además de `UnsolvedSymbolException` tiró
  `UnsupportedOperationException` (463 en cerco), `MethodAmbiguityException` (125) e `IllegalStateException`.
  Toda consulta tiene que pasar por un solo punto que convierta cualquier falla en "no se sabe".
- **Dos trampas encontradas**: (1) si el `JavaParserTypeSolver` no comparte la configuración que lleva el symbol
  resolver, 1 699 consultas fallan con "Symbol resolution not configured" (las llamadas de cerco pasan de 91,6 % a
  81,9 %); (2) una búsqueda ingenua de `src/main/java` encuentra 266 raíces en cerco por los fixtures bajo
  `src/test/resources`: las raíces tienen que salir de Maven, no de caminar el disco.
- **No se midió**: oozx con jars, zx-lift, el costo con caché acotado, ni cuántos hallazgos cambian. Es el trabajo de F0.

---

## Opciones de resolución

| | A. JavaParser symbol solver | B. javac (`JavacTask` + `Trees`) | C. Eclipse JDT (`ASTParser` con bindings) | D. Sin solver: extender `ImportTable`/`TypeName` |
|---|---|---|---|---|
| Árbol | **el mismo** que usan las reglas (`node.resolve()`) | otro árbol: hay que casar nodos por posición | otro árbol: ídem | el mismo |
| Tipos declarados | 97–99 % medido | exacto si compila (estimado) | exacto, el más tolerante (estimado) | solo del proyecto, por imports y paquete; nada de heredados |
| Llamadas y receptores | 83–98 % medido; flojo en genéricos y lambdas | exacto si compila | exacto | no |
| Código que no compila o jar que falta | degrada nodo por nodo | atribuye con tipos de error; un procesador de anotaciones o un `module-info` roto lo puede frenar | recuperación buena | no depende |
| Tiempo | tipos 1–3 s; llamadas 6–9 s por proyecto (medido) | segundos para todo el proyecto, pero **todo o nada**: no hay "solo este archivo" barato (estimado) | parecido a javac, más arranque (estimado) | nulo |
| Memoria | 170–240 MB retenidos, pico 500–750 MB (medido, caché sin tope) | cientos de MB mientras vive la tarea (estimado) | la más pesada (estimado) | nula |
| Dependencias | `javaparser-symbol-solver-core` 0,5 MB + javassist 0,8 MB + guava 3 MB | ninguna, pero exige JDK y no JRE | `org.eclipse.jdt.core` y su runtime, 10 MB o más | ninguna |
| Costo de integrarlo | bajo | alto (puente de posiciones para cada pregunta) | alto | bajo, pero no contesta las preguntas del nivel 2 |

**Recomendado: A**, por ser el único que contesta sobre el mismo árbol y degrada por nodo. **B queda como plan
de reserva** si F0 muestra que A no alcanza en llamadas (D7). **D no alcanza solo**: es lo que ya se hizo en el
paso 2 (F3, `measure/Handed`) y no llega a tipos heredados ni a ligaduras; sí vale como **respaldo** cuando A no
resuelve un tipo declarado del propio proyecto.

---

## Decisiones (el plan las aplica; las marcadas ⚠ las confirma Fernando en la pausa de F0)

### R1. Todo sigue candidata; ninguna activa cambia; apagado es 0.40.0

La resolución se enciende **solo en `survey`** y en el arnés. `quick`, `check` y `audit` no cargan el solver, no
piden el classpath y no cambian de tiempo ni de memoria. **Invariante del plan**: con la resolución apagada, todo
hallazgo de toda regla (activa o candidata) es byte por byte el de 0.40.0. Por eso `G/findings-default.txt` y
`G/findings-strict.txt` **no se regeneran en ninguna fase**: un diff ahí es un error, no un cambio a aprobar.
Ningún proyecto con baseline puede ver rojo ni `loosened` por este plan, porque nada de lo que su baseline
congela corre con resolución.

### R2. Quién contesta: una pregunta, dos respondedores

Las reglas no eligen entre "camino léxico" y "camino resuelto". Preguntan a una interfaz chica (tentativo:
`project/Sight`, con preguntas del estilo "qué tipo es este tipo escrito", "de quién es este tipo: proyecto,
librería, JDK", y en F7 "a qué se liga este nombre", "qué tipo tiene este receptor", "a qué declaración se liga
esta llamada"). Hay dos respondedores:

- **el de hoy**: el código léxico actual de cada regla, **movido sin cambiarlo** detrás de la interfaz (es lo que
  mantiene R1);
- **el resuelto**: pregunta al solver y contesta con certeza o con `Optional.empty()`.

Así cada regla tiene un solo camino, y borrar el respondedor de hoy al adoptar es quitar una clase.

### R3. Dónde se resuelve: bajo demanda, con el árbol vivo, y se guarda solo texto

- Se resuelve **cuando la regla pregunta**, durante `gather`/`visit`, que es el único momento en que el árbol
  existe. Lo que la regla guarda en su estado es **texto** (nombre calificado), nunca un nodo ni un tipo del solver:
  se respeta "el estado de una regla no retiene árboles".
- **No se resuelve al construir el índice** y `Declared` **no cambia** (está en su techo de 9). `project.json` no
  cambia de formato y sigue siendo consejo.
- Lo que una regla necesita saber de **otro** archivo al concluir (el tipo calificado del campo de un portador,
  los supertipos calificados) va a un **índice lateral** (tentativo: `project/Resolved`) que aprende en la misma
  pasada que `Project.learn`, solo con la resolución encendida, y que tampoco guarda árboles. No se persiste.
- La resolución corre en la entrega secuencial de `Feed`, nunca en el parseo en paralelo: los cachés del solver no
  prometen ser seguros entre hilos.
- **Caché**: solo en memoria y por corrida (los del propio solver, con el tope que salga de F0). Sin caché en
  disco en este plan: sin invalidación confiable sería una fuente de hallazgos viejos.

### R4. Degradación: lo que no resuelve no afirma

1. **Apagado** → contesta el respondedor de hoy (R1).
2. **Encendido y el nodo no resuelve** (jar que falta, código que no compila, límite del solver) → la respuesta
   es `Optional.empty()` y la regla **no afirma nada con ese sitio**: no produce hallazgo y no suma evidencia a un
   grupo. Nunca cae al respondedor de hoy: mezclar adivinanza con certeza es lo que se quiere dejar atrás.
3. **Única excepción**: si el archivo escribió el nombre calificado o lo importó con un import de un tipo
   (`TypeName` con `qualified`), eso ya es certeza y vale aunque el solver no lo encuentre.
4. **Una sola puerta**: toda consulta al solver pasa por un punto que convierte `RuntimeException` y
   `StackOverflowError` en "no se sabe". Ninguna regla ve una excepción del solver.
5. **Se cuenta**: por regla y por proyecto, cuántos sitios quedaron mudos por no resolver y por qué (los diez
   motivos más frecuentes). Sale en el arnés y en una nota del `survey`. Un `survey` con cobertura por debajo del
   umbral de R8 lo dice arriba de todo: sus cuentas no son comparables.

### R5. Baselines: por qué no se mueven ahora y qué exige una adopción

En este plan no se mueven por R1. Para **después** (queda escrito para la pausa de F11, no se implementa):

- Una candidata adoptada entra como **regla nueva**: la primera corrida completa la alista y congela lo que
  encuentre, con nota y sin rojo (`FullScope.adopted`). Eso ya existe.
- Una regla con resolución **no puede depender de que el classpath esté**. Si un día falta un jar y la regla
  calla, sus entradas congeladas desaparecen con el digest igual: `loosened`. Hace falta que una corrida sin
  resolución (o con cobertura bajo el umbral) **saltee** la regla, como hoy se saltean en corridas parciales las
  reglas llegadas después del congelamiento, en vez de informar cero.
- Una **activa** que mejoraría con resolución no se cambia en el lugar: o entra como regla nueva con otro id, o
  con una migración que Fernando aprueba proyecto por proyecto. F10 da los números para decidirlo.

### R6. Medición, aceptación y muestra

- **Por hallazgo, no por cuenta** (C3 de la calibración): cada fase de regla corre el arnés dos veces con el mismo
  código, apagado y encendido, a `K/tipos/fN/{off,on}/`, y el efecto se lee con `diff`.
- **Aceptación de una fase de regla** (C2 adaptado): (a) `off` es idéntico a `K/calibracion/f10/`; (b) de las
  líneas que se pierden al encender, 8 de 10 son falsas o discutibles según la muestra ya juzgada, o juzgadas en
  el momento; (c) los sitios "queda" de `cerco-gramatica-calibracion-muestra.md` siguen, o se anota uno por uno que
  quedó mudo y por qué; (d) las líneas nuevas se juzgan todas (hasta 10). Si no pasa, se revierte y queda anotado.
- **Muestra fresca y juez ciego por regla** (C4 y C7 tal cual): sitios nunca juzgados, uno de cada k de la lista
  ordenada; Claude escribe su veredicto primero; el juez ciego es un subagente sin Maven, con el código, una
  pregunta por sitio y la rúbrica fija, sin el mensaje de cerco ni el nombre de la regla; Fernando ve solo los
  desacuerdos. El juez ciego **sirve para descartar, no para aprobar solo**.
- **La muestra queda en disco durable**: lista y consigna en `K/tipos/fN/muestra/`, resumen en
  `cerco-resolucion-tipos-muestra.md`. (La de F10 quedó en `S/f10/` y se puede perder.)
- ⚠ **Corpus fresco**: después de tres rondas quedan pocos sitios sin juzgar (los 9 grupos de
  `parameters-travel-together` ya se juzgaron todos). Se propone sumar una copia de cerco-demo-2 hecha con
  `git archive` a `K/cerco-demo-2`, que nunca se midió (pregunta abierta 4).

### R7. Techo por regla: no se invierte donde la resolución no alcanza

De los falsos y discutibles ya juzgados, no todos son de identidad. Según los informes: en
`primitive-where-type-exists` dominan los homónimos (`Frame`, `EmptyIcon`, `Call`, `Row`); en
`concept-as-primitive` pesa adivinar el concepto por el nombre (`rule` → `Rule`, `int v2`, `String detail`); en
`parameters-travel-together` el desacuerdo es de criterio (cadenas de constructores a `super(...)`); en
`method-ignores-its-object` 8 de 14 falsos son presentación o serialización (`ConsoleReport.headline(Outcome)`).
F0 clasifica **cada** sitio no verdadero ya juzgado en: (a) identidad, (b) concepto adivinado por nombre,
(c) tipo de expresión desconocido, (d) criterio que ningún resolver arregla. El **techo** de una regla es su
precisión si (a) y (c) desaparecieran. Si el techo queda por debajo de 8 de 10, su fase **se achica**: hace solo
la parte de identidad, mide con `diff`, y **no gasta muestra ni juez**; el informe dice que no alcanza y por qué.

### R8. ⚠ Umbrales de F0 para seguir

Tentativos; se fijan en la pausa con los números a la vista:

- **Nivel 1 sigue** si los tipos declarados resuelven ≥ 95 % en los cuatro proyectos con su classpath, y un
  `survey` completo de oozx con la resolución encendida termina con `-Xmx1g` y tarda a lo sumo el doble que hoy.
- **Nivel 2 sigue** (F7–F9) si nombres y receptores resuelven ≥ 90 % en los cuatro. Si no, F7–F9 se sacan de este
  plan y se evalúa la opción B (javac) en un plan aparte.
- **Umbral de cobertura de una corrida** (R4.5): tentativo 90 % de tipos declarados.

### R9. Classpath: se pide con tolerancia y nunca frena

- Solo `survey` lo pide. No se usa `requiresDependencyResolution` en el mojo: en un agregador hace fallar la
  corrida entera si un módulo hermano no está instalado, y en oozx **no se instala nunca**. Se resuelve por
  módulo, a pedido, tomando lo que se pudo y anotando lo que no.
- Los módulos del reactor se ven **por sus fuentes** (un `JavaParserTypeSolver` por raíz de compilación y de test
  que dé Maven), no por sus jars.
- Las fuentes generadas y las de test son **fuente de tipos** aunque no se juzguen.
- El arnés no corre Maven dentro de las copias: recibe el classpath de cada proyecto en un archivo de texto
  (`-Dcerco.calibration.classpath=<dir>` con un `<proyecto>.cp` por proyecto, hechos una vez en F0).

### R10. Dependencia y empaquetado

`javaparser-symbol-solver-core` en la misma `${javaparser.version}` (3.26.3; ya está en `~/.m2`, junto con
javassist 3.30.2-GA y guava). `hooks`, `json`, `io`, `model.Layout` y `model.HookNotice` siguen sin importar
librerías (`T/ArchitectureTest`): el paquete de resolución queda fuera de lo que alcanzan los hooks, y
`HookMain` sigue arrancando con el JDK solo.

---

## F0 — Prueba de factibilidad medida y techo por regla. Pausa

**Objetivo**: saber, con números, si la opción A alcanza en los cuatro proyectos y en qué reglas conviene
invertir, **antes** de tocar `src/main`.

**Alcance**: nada entra a `src/main` ni a `pom.xml`. El programa de medición vive fuera del repo
(`K/tipos/f0/spike/`), es descartable y parte del que se usó para este plan (si `S/tipos-spike/` sigue ahí; si
no, se reescribe: son 80 líneas).

**Pasos**

1. **Classpath de cada proyecto**, a `K/tipos/f0/<proyecto>.cp`. En las copias, `mvn -o -q dependency:build-classpath
   -Dmdep.outputFile=...` por módulo, de a una corrida. Si en oozx falla por módulos hermanos sin instalar
   (**no instalar**), listar las dependencias externas de los `pom.xml` y armar el archivo con los jars de `~/.m2`.
   Anotar qué quedó afuera.
2. **Raíces desde Maven, no desde el disco**: las de compilación y de test de cada módulo (incluida la de fuentes
   generadas de `oozx/machine/generated`). Averiguar por qué `Desk` no resolvió en oozx (336 fallas).
3. **Cobertura** en cerco, chuin, guia y oozx (`emulator` y `machine`), con jars: % resuelto de tipos escritos,
   de **nombres sueltos** (`NameExpr.resolve()`, que el primer spike no midió y es lo que pide
   `method-ignores-its-object`), de receptores y de llamadas; los veinte motivos de falla más frecuentes.
4. **Tiempo y memoria**, cada medición con `-Xmx1g` y con `-Xmx768m`: proyecto entero solo nivel 1; proyecto
   entero niveles 1 y 2; pico de heap, retenido después de recolectar, RSS. Repetir con el caché del
   `JavaParserTypeSolver` **acotado** (el constructor de tres argumentos con tope) en 100, 500 y sin tope: cuánto
   baja lo retenido y cuánto sube el tiempo.
5. **Un archivo solo en JVM nueva** (lo que costaría `quick` el día de una adopción): tres archivos por proyecto
   (chico, mediano, el más grande), nivel 1 solo y niveles 1 y 2. No decide nada de este plan; es un dato para F11.
6. **Estabilidad ante jars que faltan**: repetir la cobertura de cerco y de oozx **sin** jars y anotar cuántas
   respuestas cambian de "resuelto" a "no se sabe". Es el tamaño del riesgo de R5.
7. **Carga en Maven**: un `pom.xml` descartable en `K/tipos/f0/` con un plugin mínimo que solo instancie el
   solver, para ver que guava y javassist cargan en el classloader de un plugin de Maven 3.9.9 sin chocar. Si
   resulta caro, se pasa a F1 como primer test.
8. **Techo por regla en papel** (R7): tabla con cada sitio no verdadero de las muestras ya juzgadas (f10 §3,
   `cerco-gramatica-calibracion-muestra.md`, f3 §5 del paso 2, ficha de `state-asked-through-queries`), su causa
   (a)–(d) y el techo resultante. Para `method-ignores-its-object` y `state-asked-through-queries`, que no tienen
   muestra fresca ni juez ciego, decirlo: su techo sale de menos datos.
9. Escribir `cerco-resolucion-tipos-f0-resultados.md`: tablas, lo que no se pudo medir, y una recomendación por
   regla (invertir, achicar, sacar) y por nivel contra los umbrales de R8.

**Aceptación**: el informe tiene los cuatro proyectos con classpath, las dos memorias, el caché acotado, el techo
de las cinco reglas, y dice qué umbrales de R8 se cumplen. `git status` del repo muestra solo archivos de
`wiki/plans/`. guia, chuin, oozx y cerco-demo-2 sin tocar.

**Commit**: `docs: factibilidad medida de la resolución de tipos`

**Pausa obligatoria.** Fernando decide: seguir con A, cambiar los umbrales, sacar el nivel 2, qué reglas se
achican, el orden, y las preguntas abiertas.

---

## F1 — El servicio de resolución, apagado

**Objetivo**: que cerco pueda parsear con symbol resolver cuando se le pide, y que sin pedírselo sea 0.40.0.

**Archivos**: `pom.xml` (dependencia, R10); `engine/Parser` (acepta un resolver opcional en su configuración);
paquete nuevo (tentativo `resolve/`) con el armado del `CombinedTypeSolver` a partir de raíces y jars, y la puerta
única de R4.4; `T/ArchitectureTest` (el paquete nuevo fuera del alcance de los hooks).

**Pasos (TDD)**

1. Test: `ArchitectureTest` sigue verde y ahora además afirma que nada de `hooks`, `json`, `io` alcanza el
   paquete nuevo. Falla hasta que exista el paquete y la regla.
2. Test con `@TempDir`: dos archivos en dos paquetes con un tipo homónimo (`a.Node`, `b.Node`) y un tercero que
   importa uno; la puerta contesta el nombre calificado correcto para el tipo escrito.
3. Test: un tipo que no existe en ningún lado → `Optional.empty()`, sin excepción. Un archivo que no parsea en la
   raíz → los demás siguen resolviendo.
4. Test: la configuración del solver de fuentes es **la misma** que lleva el symbol resolver (la trampa medida:
   sin eso, un tipo declarado en otro archivo cuyo miembro se consulta falla con "Symbol resolution not configured").
5. Test: la puerta convierte en vacío una `UnsupportedOperationException`, una `IllegalStateException` y un
   `StackOverflowError` provocados con un resolver de prueba.
6. Código mínimo. `Parser` sin resolver se comporta como hoy (mismo nivel de lenguaje, mismos comentarios).
7. Suite entera: `RuleFindingsGoldenTest`, `SelfCheckTest`, `ArchitectureTest` verdes **sin regenerar nada**.

**Aceptación**: goldens sin diff; `frozen.txt` sin líneas nuevas; `mvn -q -o verify` verde; el jar del plugin
arranca `HookMain` con el JDK solo (correr `guard` a mano una vez).

**Commit**: `feature: servicio de resolución de tipos, apagado por defecto`

---

## F2 — El classpath llega al `survey` y al arnés

**Objetivo**: que `survey` y `CalibrationMetricTest` puedan encender la resolución con raíces y jars reales.

**Archivos**: `maven/` (el mojo de `survey` y lo que arma `ModuleRoots`; un colaborador nuevo que pide las
dependencias de cada módulo con tolerancia, R9); `T/golden/CalibrationMetricTest` (`-Dcerco.resolution=on|off`,
por defecto `off`; `-Dcerco.calibration.classpath`).

**Pasos (TDD)**

1. Test del colaborador con un `MavenProject` de prueba: dependencias resueltas → lista de jars; una que no
   resuelve → se devuelven las otras y una nota con la que faltó; un artefacto del reactor → no se pide, sale su
   raíz de fuentes.
2. Test: `survey` sin `-Dcerco.resolution=on` no llama al colaborador (ni una resolución de dependencias).
3. Test del arnés: con `off` las salidas son idénticas a las de hoy para un proyecto de prueba; con `on` y un
   archivo `.cp` que nombra un jar inexistente, corre igual y lo anota.
4. Código mínimo. `check`, `audit` y `quick` no se tocan.
5. Medir: arnés `off` sobre los cinco proyectos a `K/tipos/f2/off/` y `diff` contra `K/calibracion/f10/` → vacío.
6. A mano, una vez: `mvn -o com.github.fpetrola:cerco:survey -Dcerco.resolution=on` en la copia de guia (varios
   módulos) y en la de oozx (hermanos sin instalar): termina, y la nota dice qué jars faltaron.

**Aceptación**: paso 5 vacío; paso 6 termina en los dos; goldens sin diff; ningún mojo fuera de `survey` cambió.

**Commit**: `feature: survey y el arnés reciben el classpath para resolver tipos`

---

## F3 — Identidad de tipos declarados (nivel 1) y cobertura

**Objetivo**: contestar con certeza "qué tipo es este tipo escrito" y "de quién es" (proyecto, librería, JDK),
tener el índice lateral de R3, y ver la cobertura en cada corrida.

**Archivos**: `project/` (la interfaz de R2 con las preguntas de nivel 1; el respondedor de hoy, que envuelve
`ImportTable`/`TypeName` **sin cambiarlos**; el índice lateral); paquete de resolución (el respondedor resuelto);
`engine/Pass` (el índice lateral aprende junto con `Project.learn` cuando está encendido); el arnés (salida
`resolution.txt` por proyecto: totales, % y motivos). **`Declared`, `Declarations`, `Recall` y `Names` no se tocan.**

**Pasos (TDD)**

1. Tests del respondedor resuelto con `@TempDir`: homónimo en dos paquetes; tipo de un paquete importado con `*`;
   tipo anidado heredado de un supertipo; tipo del mismo paquete; tipo de un jar (uno chico de `~/.m2`, p. ej. el
   de `javaparser-core`, para el caso `Node` de JavaParser contra un `Node` propio); `java.nio.file.Path` contra un
   `Path` del proyecto; variable de tipo (`T`) → no es un tipo del proyecto; `List<Rule>` y `Rule[]` → elemento `Rule`.
2. Tests de R4: no resuelve → vacío; no resuelve pero el archivo lo importó con import de un tipo → vale (R4.3).
3. Tests del índice lateral: después de aprender dos archivos, contesta el tipo calificado del campo `x` del tipo
   calificado `p.A`; con dos `A` homónimos no los mezcla; olvidar un archivo borra lo suyo.
4. Test: el respondedor de hoy contesta exactamente lo que hoy contestan `ImportTable.name` y `Project.declares`
   para los mismos casos (incluidos los que adivina mal: es la referencia de R1).
5. Código mínimo. Cuidar `Project` (campos) y el techo de 8.
6. Medir: arnés `on` sobre los cinco a `K/tipos/f3/`; comparar `resolution.txt` con las cifras de F0.

**Aceptación**: cobertura de tipos declarados dentro de 1 punto de la de F0 en cada proyecto; arnés `off` sin
diff; goldens sin diff; el `survey` completo de oozx con `on` cumple el umbral de tiempo y memoria de R8.

**Commit**: `feature: identidad resuelta de los tipos declarados`

---

## F4 — `primitive-where-type-exists` sobre identidad resuelta

**Objetivo**: que el tipo que la regla propone sea **el** tipo, no un homónimo. Es la regla donde la calibración
dejó dicho "se reevalúa con resolución de tipos".

**Archivos**: `rules/PrimitiveWhereTypeExists`, `rules/Loose`, `project/Fitting` (solo si hace falta una pregunta
nueva; cuidado con `CalibratedCandidatesTest.onlyCandidatesAskWhichTypesHoldAGroup`: nada nuevo se llama `holding`).

**Pasos (TDD)**

1. Tests de lo que se va (con `@TempDir`, resolución encendida), tomados de la muestra: `frameSize` de audio no
   propone un `Frame` de video de otro paquete que el archivo no ve; `Scalers.fit(...)` no propone `EmptyIcon`;
   `Push.doPush` no propone `Call`; un `Row` anidado en otro tipo no se propone desde afuera; un candidato
   homónimo de un tipo de librería visible por import con `*` o por mismo paquete se descarta.
2. Tests de lo que queda: los sitios "queda" de la muestra fijada siguen (forma WHOLE con tipos que coinciden de
   verdad; forma NAMED con el tipo visible).
3. Tests de lo que hoy se pierde por texto: un parámetro `List<X>` contra un campo `List<X>` del portador ahora
   coincide (hoy `holdsAlike` compara con y sin genéricos).
4. Tests de R4: parámetro cuyo tipo no resuelve → ese lugar no produce hallazgo.
5. Mover la lógica actual detrás de la interfaz (respondedor de hoy) y agregar las preguntas resueltas.
6. Medir (`K/tipos/f4/{off,on}/`) y `diff`. Aplicar R6.
7. Muestra fresca (hasta 10) y juez ciego, salvo que F0 haya achicado la fase (R7).

**Aceptación**: R6 (a)–(d); goldens sin diff; `cerco-resolucion-tipos-phase-4-complete.md` trae la tabla de la
muestra con los dos veredictos.

**Commit**: `feature: primitive-where-type-exists propone el tipo resuelto`

---

## F5 — `concept-as-primitive`

**Objetivo**: sacar los falsos de identidad (`SaidName` homónimo de `SaidInTwoCalls.Said`; `String path` que
sugiere un `Path` propio cuando el visible es `java.nio.file.Path`; un tipo `String` que no es `java.lang.String`)
y medir cuánto queda de "concepto adivinado por nombre".

**Archivos**: `rules/ConceptAsPrimitive`, `rules/NamedType`, `rules/DeclaredType`, `project/Fitting.named` (por la
interfaz).

**Pasos (TDD)**

1. Tests de lo que se va: los tres casos de arriba; una firma que redefine a otra sin `@Override` no cuenta dos veces.
2. Tests de lo que queda: los "queda" de la muestra fijada.
3. Tests de R4: tipo del parámetro sin resolver → esa firma no suma al grupo (y el grupo puede quedar bajo el
   mínimo de 4 firmas en 3 tipos: eso es correcto y se cuenta como mudo).
4. Código mínimo; medir (`K/tipos/f5/`), `diff`, R6.
5. **Solo si F0 lo recomendó** (techo ≥ 8 de 10 contando la evidencia de uso): esta parte espera a F7 y se hace
   como F5b después de F9 — contar las operaciones sobre el concepto con ligaduras resueltas (hoy el detalle las
   cuenta y da 0 en los 10 sitios de la muestra). Si F0 no lo recomendó, no se hace.
6. Muestra fresca y juez ciego, o achicada (R7).

**Aceptación**: R6; goldens sin diff.

**Commit**: `feature: concept-as-primitive distingue el tipo visible del homónimo`

---

## F6 — `parameters-travel-together`

**Objetivo**: que la clave de cada parte sea el tipo de verdad y que "redefine" sea por firma.

**Archivos**: `rules/Carrier` (y `Part`), `rules/CarrierIndex`, `rules/ParametersTravelTogether`.

**Pasos (TDD)**

1. Tests: `List<Rule>`, `Rule[]` y `pkg.Rule` cuentan como partes de tipo del proyecto; un tipo de librería
   homónimo de uno del proyecto **no**; dos sobrecargas con la misma aridad y distintos tipos no son la misma
   identidad; la familia se arma por nombre calificado.
2. Tests de lo que queda: los grupos verdaderos de la muestra.
3. Tests de R4: una parte sin resolver deja a ese portador fuera del grupo.
4. Código mínimo; medir (`K/tipos/f6/`), `diff`, R6.
5. Muestra: son pocos grupos; se juzgan **todos los nuevos** y los que cambian. El desacuerdo conocido (cadenas de
   constructores a `super(...)`) es de criterio (d): si F0 lo confirma como dominante, la fase es achicada y el
   informe lo dice.

**Aceptación**: R6; goldens sin diff.

**Commit**: `feature: parameters-travel-together agrupa por tipo resuelto`

---

## F7 — Expresiones (nivel 2): nombres, receptores y llamadas

**Objetivo**: contestar "a qué se liga este nombre suelto", "qué tipo tiene este receptor" y "a qué declaración
se liga esta llamada (de quién es, si es estática, si es de instancia de este tipo)", con el costo a la vista.
**Solo si F0 pasó el umbral del nivel 2.**

**Archivos**: la interfaz de R2 (preguntas nuevas), el respondedor resuelto, el respondedor de hoy (envuelve
`measure/NameScope`, `Names`, `Call.onItself` sin cambiarlos); el arnés (`resolution.txt` suma nombres,
receptores, llamadas y tiempo por nivel).

**Pasos (TDD)**

1. Tests con `@TempDir`: nombre que es campo propio; campo heredado de un supertipo en otro archivo; constante
   por import estático; miembro de la clase de afuera desde una anidada; local y parámetro.
2. Tests de llamada sin receptor: de instancia propia, heredada, estática propia, por import estático, de la
   clase de afuera.
3. Tests de receptor: campo de tipo del proyecto, de librería, del JDK; resultado de otra llamada; `var`.
4. Tests de R4 con los modos de falla medidos: llamada ambigua, lambda cuyo tipo no infiere, tipo con comodín →
   vacío, sin excepción.
5. Test de redefinición: un método que redefine uno del supertipo sin `@Override` se reconoce.
6. Código mínimo. La regla pregunta **solo lo que necesita** (no se resuelve cada llamada del archivo).
7. Medir a `K/tipos/f7/`: cobertura y tiempo por proyecto con una regla de prueba del arnés que haga las
   preguntas de F8 y F9; comparar con F0.

**Aceptación**: cobertura de nombres y receptores dentro de 2 puntos de F0; `survey` completo de oozx con niveles
1 y 2 dentro del umbral de R8; goldens sin diff.

**Commit**: `feature: ligadura resuelta de nombres, receptores y llamadas`

---

## F8 — `method-ignores-its-object`

**Objetivo**: que "usa su objeto" sea un hecho y no "empieza en minúscula".

**Archivos**: `measure/MethodShape`, `measure/NameScope`, `rules/MethodIgnoresItsObject`, `rules/Method`.

**Pasos (TDD)**

1. Tests de lo que se va: un método que solo usa una constante por import estático o un campo estático de la
   clase de afuera **no** usa su objeto (hoy cuenta como que sí por la minúscula); una llamada sin receptor a un
   método estático propio o importado no es uso del objeto.
2. Tests de lo que entra en el otro sentido: un método que usa un campo **heredado** sí usa su objeto (hoy puede
   no verlo); un método que redefine sin `@Override` no se cuenta.
3. Tests de R4: si un nombre del cuerpo no resuelve, el método **no se cuenta como que ignora** (calla a favor
   del código).
4. Código mínimo; medir (`K/tipos/f8/`, con `-Dcerco.calibration.rules=method-ignores-its-object`), `diff`, R6.
   Atención: acá encender puede **sumar** hallazgos (paso 1); R6 (d) los juzga todos, hasta 10.
5. Muestra fresca y juez ciego (esta regla nunca los tuvo). Recordar el techo: 8 de 14 falsos eran presentación
   o serialización, causa (d); si F0 dejó el techo bajo 8 de 10, fase achicada.

**Aceptación**: R6; goldens sin diff.

**Commit**: `feature: method-ignores-its-object decide por ligadura resuelta`

---

## F9 — `state-asked-through-queries`

**Objetivo**: saber de quién es la pregunta: `campo.isX()` sobre un tipo del proyecto, no sobre uno del JDK o de
una librería, y la familia por nombre calificado.

**Archivos**: `rules/StateAskedThroughQueries`, `rules/QuestionReader`, `rules/FieldRef`, `rules/Call`.

**Pasos (TDD)**

1. Tests de lo que se va: receptor de librería con un `isX()` (hoy solo se excluye el JDK); un `Optional` o una
   colección propia con nombre de método de la lista fija; familia homónima en otro paquete que hoy presta sus
   subtipos (el caso de `af47074`).
2. Tests de lo que entra: un campo **heredado** preguntado en 3 métodos; un método del proyecto llamado `size()`
   o `isEmpty()` que la lista fija hoy excluye.
3. Tests de R4: receptor sin resolver → ese sitio no cuenta para el mínimo de 3.
4. Código mínimo; medir (`K/tipos/f9/`), `diff`, R6.
5. Muestra: hoy hay **1 sitio en 5 proyectos**. Si después de F9 siguen siendo menos de 5, no hay muestra que
   juzgar: se juzgan todos y el informe dice que la regla no tiene casos para D1 ("3+ casos reales").

**Aceptación**: R6; goldens sin diff.

**Commit**: `feature: state-asked-through-queries reconoce de quién es la pregunta`

---

## F10 — Las activas, en sombra

**Objetivo**: saber qué reglas **activas** cambiarían con identidad resuelta, sin cambiar ninguna.

**Alcance**: solo un test `metrics` nuevo (o un modo del arnés). **Nada de `rules/` de las activas se toca.**
Candidatas a mirar, por lo que usan hoy: las de las clases `FamilyAskedHasOperation`, `ConditionRepeated`,
`WalkedFromOutside`, `DataWithoutBehaviour`, `OverriddenToNothing`, `RefusedInTheRoot` (dependen de `project.family`,
`project.typeOf(Chain)`, `inherited` por nombre y aridad); en segundo lugar las de despacho por tipo
(`TypeTestRule`, `DecisionRule`), que ya distinguen homónimos por `TypeName`.

**Pasos**

1. En el arnés, con `on`: para cada consulta por nombre simple que hacen esas reglas (`declared(String)`, `family`,
   `below`, `inherited`), registrar si el respondedor resuelto habría contestado **otra cosa** (otro tipo, o
   ninguno). Es un contador en el índice lateral, no un cambio en la regla.
2. Salida `K/tipos/f10/shadow.txt` por proyecto: regla, sitio, respuesta de hoy, respuesta resuelta.
3. Juzgar hasta 10 discrepancias por regla: ¿el hallazgo de hoy es falso?, ¿falta uno?
4. Escribir `cerco-resolucion-tipos-f10-resultados.md`: por regla, cuántos hallazgos cambiarían en cada proyecto
   y qué significaría para un baseline congelado (cuántos `loosened`, cuántos rojos), con R5 como salida.

**Aceptación**: arnés `off` sin diff; goldens sin diff; ninguna clase de regla activa en el `git diff`.

**Commit**: `test: sombra de las reglas activas con identidad resuelta`

---

## F11 — Versión, sondeo, fichas e informe. Pausa de adopción

**Objetivo**: dejar todo para que Fernando decida.

**Pasos**

1. `pom.xml` a **0.41.0**; `mvn -q -o install` de cerco (solo cerco).
2. `mvn -o com.github.fpetrola:cerco:survey -Dcerco.resolution=on` en las copias de chuin, guia, oozx (y
   cerco-demo-2 si se aprobó), de a una; guardar en `K/tipos/f11/`. También con `off`, para el `diff`.
3. Tiempo y memoria finales de `survey` con `on` y `off` en los cuatro; y `quick`, `check` y `audit` de 0.41.0
   contra 0.40.0 en la copia de oozx: **tienen que dar lo mismo** (R1).
4. Fichas `doc/reglas/` de las cinco: qué pregunta al resolver, qué calla, muestra y veredictos nuevos.
   `doc/CERCO.md`: la decisión "sin symbol solver" pasa a "solo en `survey`", con los números.
5. `cerco-resolucion-tipos-f11-resultados.md`: por regla, antes y después (cuenta, precisión propia y del juez
   ciego, mudos por no resolver), costo, y para la adopción lo que pide R5 y el costo medido en `quick` (F0.5).
6. `cerco-resolucion-tipos-complete.md` y estado.

**Aceptación**: paso 3 sin diferencias fuera del ruido; goldens sin diff en todo el plan; `frozen.txt` sin líneas
nuevas; sin push.

**Commit**: `chore: cerco 0.41.0, resolución de tipos en survey`

**Pausa obligatoria.** Fernando decide, regla por regla: adoptar, dejar candidata o retirar; y si se hace el
trabajo de "Después de la pausa".

---

## Después de la pausa (fuera de este plan; solo el esquema)

- **Adoptar una regla con resolución** pide: mover su constructor a `RuleCatalog`; borrar su respondedor de hoy;
  el salteo de R5 cuando no hay resolución o la cobertura es baja; pedir el classpath en `audit` (y decidir
  `check`); y elegir qué pasa en `quick`.
- **`quick` con resolución**, tres caminos a comparar con los números de F0.5: (1) la regla no corre en `quick`
  y sí en `audit` al terminar el turno (cero costo; el aviso llega más tarde); (2) solo nivel 1 en `quick`
  (0,2–0,3 s medidos por archivo), nivel 2 en `audit`; (3) hechos resueltos guardados junto a `project.json`
  con invalidación por digest (el más rápido y el más frágil).
- **Activas que mejoran** (F10): regla nueva con otro id, o migración aprobada proyecto por proyecto.
- **`Declared.constants`** y el resto de la deuda de la calibración siguen donde están.

---

## Riesgos

| Riesgo | Prob. | Impacto | Mitigación |
|---|---|---|---|
| La resolución no alcanza para llegar a 8 de 10: los falsos que quedan son de criterio (d) o de concepto adivinado (b) | **alta** | alto | R7: techo en papel en F0 y pausa antes de invertir; fases achicadas; el informe lo dice sin maquillar |
| Memoria: el solver retiene unidades parseadas (170–240 MB medidos; pico 755 MB en oozx con `-Xmx1g`) | media | alto | F0.4 mide con caché acotado y con 768 MB; solo en `survey`; umbral R8 |
| Resolver llamadas es lento (6–9 s por proyecto) y resuelve 83–92 % | media | medio | nivel 2 separado (F7), solo lo que la regla pregunta, umbral propio; reserva: javac en plan aparte |
| El solver tira excepciones raras o desborda la pila | alta | bajo | puerta única (R4.4), tests con los modos medidos |
| Pedir dependencias rompe `survey` en reactores con hermanos sin instalar (oozx) | media | medio | R9: sin `requiresDependencyResolution`, por módulo y tolerante; F2.6 lo prueba en la copia |
| Guava o javassist chocan en el classloader del plugin | baja | alto | F0.7 |
| Un cambio se filtra a una activa o a un golden | baja | alto | R1: goldens nunca se regeneran; `off` por defecto; F2.5 y cada fase comparan `off` contra f10 |
| Dos respondedores por regla engordan el código y rozan los techos (`type-fields`, 300 líneas) | media | bajo | R2: el de hoy es código movido, no duplicado; se borra al adoptar; `frozen.txt` solo pierde líneas |
| Mudos por no resolver bajan el recall y lo esconden | media | medio | R4.5: se cuentan y se listan; R6 (c) los revisa uno por uno en la muestra fijada |
| Quedan pocos sitios sin juzgar para una muestra fresca | alta | medio | copia de cerco-demo-2 (pregunta 4); en reglas chicas se juzga todo |
| La versión 3.26.3 del solver tiene errores ya corregidos en 3.28 | baja | bajo | subir `javaparser.version` cambia el parser de **todas** las reglas: fuera de este plan salvo que F0 lo pida |
| Hallazgos distintos según haya o no jars, el día de la adopción | media | alto | F0.6 lo mide; R5 lo resuelve antes de adoptar |
| Tocar una copia equivocada o instalar oozx | baja | alto | solo `K/` y `S/`; nunca `install` fuera de cerco; una corrida de Maven por vez |

---

## Preguntas abiertas (con recomendación)

1. **¿Orden de las reglas?** El pedido nombra primero `method-ignores-its-object`, pero necesita el nivel 2
   (caro, 83–92 %), y `primitive-where-type-exists` es la única donde dominan los homónimos y solo necesita el
   nivel 1. *Recomendado*: el orden del plan (PWT, CAP, PTT, después nivel 2, MIO, SAQ), revisable con el techo de F0.
2. **¿Umbrales de R8?** *Recomendado*: 95 % de tipos declarados y 90 % de nombres y receptores, `survey` de oozx
   en `-Xmx1g` y a lo sumo el doble de tiempo; fijarlos en la pausa de F0 con los números.
3. **¿Qué hace una regla ante un sitio que no resuelve?** *Recomendado*: calla y se cuenta (R4), nunca vuelve a
   adivinar. Cuesta recall; a cambio un hallazgo con resolución es siempre un hecho.
4. **¿Se suma cerco-demo-2 como corpus fresco** (copia con `git archive` en `K/`, solo lectura)? *Recomendado*:
   sí; si no, varias reglas no tienen de dónde sacar 10 sitios nunca juzgados.
5. **¿Fases achicadas** cuando el techo en papel queda bajo 8 de 10 (R7)? *Recomendado*: sí; se arregla la
   identidad igual, pero sin gastar muestra ni juez en una regla que no puede llegar.
6. **¿Evidencia de uso en `concept-as-primitive`** (F5b: contar operaciones sobre el concepto con ligaduras
   resueltas)? Es regla nueva en parte, no solo identidad. *Recomendado*: decidirlo en F0 con el techo; por
   defecto no.
7. **¿Subir JavaParser a 3.28?** *Recomendado*: no en este plan; mueve el parser de todas las reglas activas.
8. **¿El classpath del arnés se arma con `dependency:build-classpath` en las copias?** Escribe en `target/` de la
   copia y nada más. *Recomendado*: sí, de a una corrida, y a mano desde `~/.m2` donde falle por hermanos.

## Referencias

- `wiki/plans/cerco-gramatica-calibracion-f10-resultados.md`, `-status.md`, `-plan.md` (C2, C3, C4, C7), `-muestra.md`
- `wiki/plans/cerco-gramatica-paso2-f3-resultados.md`, `-paso2-complete.md`, `-paso2-plan.md` (D1)
- `doc/reglas/method-ignores-its-object.md` y las otras cuatro fichas; `doc/CERCO.md` §5.3, §8, línea 540
- Código: `engine/{Parser,Feed,Pass}`, `project/{Project,Declared,Declarations,TypeName,ImportTable,Names,Fitting,Recall}`,
  `measure/{Handed,NameScope,MethodShape}`, `maven/`, `hooks/MavenRun`, `rules/{RuleCatalog,CandidateCatalog}`,
  `T/golden/{CalibrationMetricTest,RuleFindingsGoldenTest}`, `T/rules/{SelfCheckTest,CalibratedCandidatesTest}`
- JavaParser symbol solver 3.26.3: `JavaSymbolSolver`, `CombinedTypeSolver`, `ReflectionTypeSolver`,
  `JavaParserTypeSolver` (constructor con tope de caché), `JarTypeSolver`
- Prueba descartable de este plan: `/tmp/claude-1000/s/813170221273/scratchpad/tipos-spike/Spike.java`
