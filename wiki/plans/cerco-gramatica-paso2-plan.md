# cerco: segundo paso de la gramática OOP — reglas que piden modelo — plan por fases

- **Base**: `main` en `46b4896` (cerco **0.37.0**), árbol limpio. El primer paso está cerrado: 0.37.0 adoptó once
  reglas de la gramática (`c48e1a7`, `adbaff3`, `46b4896`), entre ellas `state-without-behaviour`. Este paso sale
  como **0.38.0** (candidatas) y la adopción como la versión siguiente.
- **Autochequeo**: `T/rules/SelfCheckTest` ya no exige cero. Usa un trinquete: `src/test/resources/selfcheck/
  frozen.txt` (49 sitios; un hallazgo no listado falla, una línea que ya no se encuentra también: el archivo **solo
  pierde líneas**), `SIGNED` (sitios que se quedan, con quién y por qué) y `HELD_CANDIDATES` (hoy `dispatch-by-key`).
- **Insumos**: `cerco-reglas-oop-gramatica.md` (P01, P03, P05, P08, P09; §3.1, §3.2, §3.3; §7),
  `cerco-reglas-oop-analisis.md` (§3.2, §3.3, §3.4, §4 postura B, §5.6, §7), `cerco-gramatica-paso1-plan.md`,
  `cerco-gramatica-paso1-f10-resultados.md`, `cerco-reglas-oop-r6-ideas.md` (#2, #5, #6, #11, #13, #17),
  `doc/plan-smells-de-modelo.md` §8 (protocolo), `doc/CERCO.md` §12 (agregar una regla).
- **Rutas**: relativas a `src/main/java/com/fpetrola/cerco/` salvo que empiecen con `src/`, `doc/` o `wiki/`.
  `T/` = `src/test/java/com/fpetrola/cerco/`, `G/` = `src/test/resources/golden/`.
  `S/` = `/tmp/claude-1000/s/813170221273/scratchpad/` (copias de `chuin` y `guia`; si el scratchpad se limpió,
  volver a copiar el árbol versionado: chuin `9c8012f`, guia `a2408ac`, los mismos de F10 del primer paso).
- **Ejecución**: una fase por sesión de mad-hatter (TDD: test primero, código mínimo), revisada por
  queen-of-hearts, un commit por fase. Cada fase deja `cerco-gramatica-paso2-phase-N-complete.md`; el estado va en
  `cerco-gramatica-paso2-status.md`.
- **Máquina**: 6 GB. **Una sola corrida de Maven a la vez**, nunca en paralelo ni en segundo plano junto a otra.
  En la fase, solo las clases tocadas (`mvn -q test -Dtest='A,B'`); la suite entera una vez, al cerrar.
- **Medición**: en cerco (su checkout; solo escribe `target/`) y en `S/chuin`, `S/guia`. **Nunca correr cerco dentro
  de los proyectos chuin o guia.** Antes de instalar versión se mide con tests `@Tag("metrics")` desde el checkout de
  cerco (`mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups= -Dtest=<Clase> -Dcerco.variants=S/chuin,S/guia`);
  el sondeo formal (F12) es `mvn com.github.fpetrola:cerco:<versión>:survey -Dcerco.sample=10` dentro de las copias.
- **Estilo**: el de cerco. Código, Javadoc, `RuleCard` y detalles en inglés; docs, fichas y commits en castellano.
  `T/rules/SelfCheckTest` y `T/ArchitectureTest` verdes en cada commit (sin `instanceof`, casts, `switch`, cadenas
  `if / else if` de 3+, `static` no privado que no sea fábrica, `return null`, `boolean` que ramifica, `*Util/*Helper`;
  archivo ≤ 300 líneas, método ≤ 35).

---

## TL;DR

El primer paso puso techos: se cumplen partiendo métodos. Este paso agrega **presencia condicionada**: reglas cuya
condición es un hecho del código (un método que no usa su objeto y trabaja sobre otro; la misma pregunta en 3
métodos; una familia interrogada desde afuera; un primitivo con nombre que viaja por las firmas) y cuyo único
arreglo barato y legítimo es **un tipo o un mensaje polimórfico**. Cada mensaje **nombra el refactoring y el lugar**
(r5: 8 % → 70 %) y, cuando el índice lo tiene, **muestra hasta 3 tipos existentes que encajan**, por firma.

**El mensaje no es una fase: es criterio de aceptación de cada regla** (D11). Cada hallazgo, en el reporte completo
que recibe el agente, dice el patrón con sus datos, el modelo que falta con nombre sugerido, la transformación, qué
no es arreglo y, si hay, lo que ya existe en el índice. Cada regla lleva un golden de su mensaje.

Cada regla nueva va en par con su contrapeso: la salida barata (record mudo, interfaz hueca, visitor de `default`
vacíos, método de adorno) tiene que caer en otra regla, y eso se prueba con un test de salida en la misma fase.

Dos etapas, como el primer paso:

- **Etapa A (F0–F12): construir y medir.** Todo entra o se corrige como **candidata**. Cierra con 0.38.0, sondeo en
  cerco / chuin / guia, muestra juzgada sitio por sitio y fichas. **Pausa: decide Fernando regla por regla.**
- **Etapa B (F13–F14): adoptar.** cerco arregla lo que el mensaje resuelve y congela el resto en su trinquete
  (`selfcheck/frozen.txt`); después la regla pasa al catálogo activo.

| Fase | Qué | Toca | Depende de | Riesgo |
|---|---|---|---|---|
| F0 | Línea de base y sondas previas (sin código de producción) | `T/golden/` (metrics) | — | bajo |
| F1 | Índice: nombres de parámetros, `abstract` / `default`, `sealed` / `permits` | `project/` | F0 | medio (JSON recordado) |
| F2 | Infraestructura de mensajes: `Fitting`, nombres sugeridos, golden de mensajes (D11) | `project/`, `rules/` | F1 | bajo |
| F3 | `method-ignores-its-object` con tipos resueltos; variantes medidas | `rules/`, `measure/` | F0 (F2 para el mensaje) | medio (precisión) |
| F4 | `method-ignores-its-object`: variante elegida, mensaje "mové X a Y" | `rules/`, goldens, ficha | F3 + muestra | medio |
| F5 | P03 `question-asked-across-methods` (alternativas guardadas) | `rules/` | F0 | medio (solape con reglas activas) |
| F6 | `family-asked-has-operation` (postura B) | `rules/` | F1, F2 | medio |
| F7 | `total-visitor` | `rules/` | F1 | bajo |
| F8 | `concept-as-primitive` | `rules/` | F1, F2 | medio (lista de genéricos) |
| F9 | `parameters-travel-together` | `rules/` | F1, F2 | medio |
| F10 | `primitive-where-type-exists` | `rules/` | F1, F2 | medio |
| F11 | Contrapeso: `hollow-abstraction` + cierre de salidas de `state-without-behaviour` | `rules/` | F1 | medio |
| F12 | Versión, sondeo, muestra juzgada, fichas. **Pausa** | `doc/reglas/`, `wiki/plans/` | F4–F11 | medio |
| F13 | cerco frente a las reglas a adoptar: arreglar lo barato, congelar el resto | `src/main` | F12 + decisión | **alto** |
| F14 | Adopción y versión | catálogos, goldens, README, CERCO.md | F13 | medio |

**Paralelo**: F3 y F5 no dependen de F1. F6–F11 son independientes entre sí en código. Todas las fases de regla
escriben los mismos cuatro goldens (`G/rule-cards.txt`, `G/findings-default.txt`, `G/findings-strict.txt`,
`G/reports/survey-corpus.txt`) y hay un solo checkout y un solo Maven: **se integra y se commitea en serie**, en el
orden de la tabla. Orden por valor si hay que cortar: F3–F4, F5, F6–F7, F11, F8–F10.

---

## Contexto (verificado en el código, 0.37.0)

- **Catálogos**: `rules/RuleCatalog` (activas; `fromTheGrammar()` tiene las once de 0.37.0) y
  `rules/CandidateCatalog` (13 candidatas). Una candidata no tiene
  bandera: solo está en la otra lista, corre en `cerco:survey`, no frena, no se congela, no se exceptúa.
- **Bases de regla**: `FoundInPlaceRule` (por archivo, `sites(ParsedFile, CompilationUnit)`); `ProjectRule` →
  `PlacesRule` → `RepeatedRule<S>` (junta sitios por archivo y concluye con el `Project` entero: `what`, `counts`,
  `found(place, Shared, project)`). Clave: `Key.of(file, spot...)`, sin línea.
- **Índice** `project/Project`, por nombre simple (con homónimos gana el primero): `family(String)`,
  `visitorsOf(Family)`, `directlyBelow`, `below`, `inherited`, `declaring`, `everything()`.
  `Declared(name, qualified, Kind, supertypes, fields, operations, constants, top, file)`;
  `Operation(name, parameters [tipos simples], returns, Body, inheritable)`.
  **Faltan**: nombres de parámetros, `abstract` (tipo y método), `default`, `sealed` / `permits`.
- **`project/ImportTable`** (por unidad): `name(ClassOrInterfaceType)`, `named(String)` → `TypeName(simple,
  Optional qualified, Reach)`; la resolución es `TypeName.means(Declared)` (calificado igual o `endsWith`; si no,
  `Reach.sees`: anidado, mismo paquete, paquete importado con comodín). No ve imports estáticos, `java.lang`
  implícito ni anidados heredados.
- **Mensajes**: `RuleCard(id, principle, description, remedy, Diagnosis(notAFix, Hypothesis...))`;
  `Hypothesis(MissingModel, when, then)`: `then` nombra la transformación. Por hallazgo, `finding.read(
  hypothesis.because(evidencia))`: la lectura es consejo y **no entra en la clave**. Antecedente de "ya existe":
  `HierarchyAskedFromOutside` con `project.visitorsOf`. Límites: `GatheringRule.clipped` 70, `ConsoleReport`
  PER_RULE 25, `report/Summary.LIMIT` 300, `hooks/Excerpt.LIMIT` 9.500.
- **Lo que ya existe del alcance**: `rules/MethodIgnoresItsObject` (sigue **candidata**: F10 del primer paso pidió
  ajustar y volver a medir), `rules/StateWithoutBehaviour` (**activa desde 0.37.0**: cambiarla es cambiar una regla
  adoptada), `rules/HierarchyAskedFromOutside` (candidata, `RepeatedRule`, un hallazgo por sitio). **Sin código**: `concept-as-primitive`,
  `parameters-travel-together`, `primitive-where-type-exists`, `hollow-abstraction`, `total-visitor`,
  `family-asked-has-operation`, y nada que mire un discriminador que no sea un campo.
- **P03 ya tiene mitad**: `state-asked-across-methods` (activa) cuenta un **campo** testeado en 3+ métodos de su
  clase; `enum-decided-outside`, `enum-decided-across`, `condition-repeated`, `flag-argument` cubren otros bordes.
  Lo nuevo es el discriminador que es una **consulta** (`isX()`, `hasX()`, `x.kind() == K`).
- **Tests**: `T/rules/Snippets`, `T/rules/WholeProjectTrial`; afirman `detail` y `key().text()` exactos.
  `GoldenCoverageTest` exige un hallazgo por regla y candidata en `G/corpus/smells/<Clase>/<test>/...`.
  Métricas que imprimen sin afirmar: `T/golden/GrammarSelfMetricTest`, `GrammarVariantsMetricTest`.
- **Lo que F10 dejó dicho de `method-ignores-its-object`**: 99 / 0 / 15; ninguna variante se sostiene; con nombre
  simple confunde `Node` de JavaParser con `PackageGraph.Node` (3 falsos de 8), pierde `OwedLedger.Entry` escrito
  calificado (`AutopsyDesk.withSymptom`) y el piso 2 pierde `CellTable.among` (guia).

---

## Decisiones (el plan las aplica; las marcadas ⚠ las confirma Fernando en la pausa de F12)

| # | Decisión | Motivo |
|---|---|---|
| U1 | Interfaces selladas y `unpromised-member` se mantienen. **Ninguna regla ni cuenta de este paso toma la interfaz de un solo implementador como abstracción hueca** (gramática §7). | Decisión del usuario |
| U2 | Postura de despacho **B**: toda decisión por tipo sobre una familia del proyecto es método virtual o visitor total; el `switch` de patrones sobre `sealed` sigue cerrado. | Análisis §4; gramática §4.1 |
| U3 | Lo generado (`target/generated-sources`) cuenta solo para **sumar** presencia (primer paso, §5.2-5). | Ver D8 |

### D1. Todo es candidata hasta la pausa

Protocolo `doc/plan-smells-de-modelo.md` §8.1: candidata → `survey` → muestra juzgada **sitio por sitio** (hasta 10
por regla y proyecto; se puede parar en 5 de 5 verdaderos o en 3 falsos, análisis §5.6) → ficha → decisión.
Condiciones para proponer "adoptar": 3+ casos reales, 8 de 10 verdaderos, y deuda que el dueño reconoce (no hay
corpus Java de referencia: no se aplica "separa 3 veces"; se compara contra s2 donde s2 tiene cifra).
`total-visitor` es obligación sintáctica: se mide tasa y deuda, no precisión de detección.

### D2. Presencia condicionada sin bookkeeping nuevo ⚠

Las reglas de conceptos (F8–F10) podrían pedir el "techo por hallazgo congelado" (Tc). **No se construye**: cada
regla da **un hallazgo por sitio que lleva el concepto** (la firma, el campo), con `Counted` y clave
`archivo|<miembro>|<concepto>`. Efecto con baseline: lo viejo queda congelado, **una firma nueva que lleve el
concepto es rojo**, arreglar una baja la cuenta. Es más estricto que Tc y no cambia formatos en disco.
Costo: muchos hallazgos por proyecto (r6: ~100 firmas en cerco); el reporte ya recorta a 25 por regla.
Alternativa descartada por ahora: Tc con una columna más en los ledgers (análisis §6).

### D3. Claves (estables: nunca una línea, nunca un nombre que el arreglo parcial cambie)

| regla | un hallazgo por | clave |
|---|---|---|
| `method-ignores-its-object` | la que elija F4: método (recomendado) o tipo (actual) | `archivo\|<Method.member()>` o `archivo\|<tipo calificado>` |
| `question-asked-across-methods` | (clase, discriminador) | `archivo\|<tipo calificado>\|<discriminador normalizado>` |
| `family-asked-has-operation` | familia | `archivo de la raíz\|<raíz calificada>` |
| `total-visitor` | interfaz visitante | `archivo\|<tipo calificado>` (los métodos van en el detalle) |
| `concept-as-primitive` | firma | `archivo\|<miembro>\|<tipo> <nombre>` |
| `parameters-travel-together` | método | `archivo\|<miembro>\|<grupo: nombres ordenados>` |
| `primitive-where-type-exists` | firma o campo | `archivo\|<miembro>\|<Tipo existente>` |
| `hollow-abstraction` | tipo | `archivo\|<tipo calificado>` |

Una candidata puede cambiar de id o de clave hasta F12; después de adoptada, no. Si F4 cambia la clave de
`method-ignores-its-object` (tipo → método) no rompe nada: nunca se congeló.

### D4. `hierarchy-asked-from-outside` y `family-asked-has-operation` conviven hasta la pausa ⚠

La primera sigue igual (un hallazgo por sitio, sirve de evidencia). La segunda es **la presencia**: un hallazgo por
familia, con umbral de s2 (3+ variantes, 2+ miembros de afuera) y la condición "no hay operación ni `accept` que
responda eso". En la pausa se adopta **una** de las dos (recomendado: la de familia; los sitios pasan al detalle).

### D5. Qué es "interrogar" en P03

Se cuenta la **condición**, no la construcción (gramática §3.1 P03): `if`, ternario, guarda con `return`, operando
de `&&` / `||`, condición de bucle. Discriminador normalizado, tres formas:
(a) consulta sin argumentos `is*` / `has*` / `can*` sobre `this` o sobre **un campo** de la clase (`mode.isRaw()`);
(b) comparación (`==`, `!=`, `equals`) de un campo o de una consulta sin argumentos de un campo con una constante
de enum o constante con nombre (`shape.kind() == Kind.ROUND`); (c) lo mismo sobre `this.kind()`.
No cuenta: el campo pelado (es de `state-asked-across-methods`: el test de la fase fija que **no hay doble
hallazgo**), parámetros y locales, `isEmpty()` / `isPresent()` / `hasNext()` y afines de la JDK (lista cerrada en
una constante), `equals` y `hashCode`. Umbral: **3+ métodos de la clase** (s2: 1,3 % de las clases de referencia,
4,2 % de las dudosas).

### D6. Nombres genéricos ⚠

Una sola lista, `rules/GenericNames` (constante, fijada en un test de vocabulario), usada por F8, F9 y F10:
`value, text, name, index, id, key, count, size, length, line, message, s, i, n, x, y, offset, start, end`
(la lista de 19 de r6 no quedó escrita; esta es la propuesta y la muestra de F12 la corrige). La decisión de fondo
(`int value`, `String text`: ¿ruido o el concepto que más falta?) es la pregunta 7 del análisis: se excluyen y la
ficha informa cuántas firmas quedaron afuera.

### D7. "Ya existe": firmas, nunca cuerpos, como mucho 3

`project/Fitting` (F2) responde tres preguntas sobre el índice: tipos cuyos componentes o campos contienen un
conjunto de nombres; tipos cuyo nombre es el concepto (`rule` → `Rule`, `ruleId` → `Rule`); visitantes que una
familia ya acepta (envuelve `visitorsOf`). Devuelve como mucho 3, ordenados (coincidencia exacta de componentes,
después contención, después nombre; desempate alfabético por calificado, para que los goldens sean deterministas).
La sugerencia va en la **lectura** (`because(...)`), no en la clave. Si no hay candidato, el mensaje dice el
refactoring y cuántos sitios usarían el tipo nuevo.

### D8. Lo generado

Ninguna regla de este paso da "falta" por un mecanismo generado sin mirar antes: F6 y F7 anotan en la ficha si la
familia tiene fuentes bajo los globs de generado. Leer `target/generated-sources` para sumar presencia **queda
fuera** salvo que F12 muestre un falso por eso (ni cerco, ni chuin, ni guia generan `accept`).

### D9. Vocabulario de refactorings en los mensajes

`Hypothesis.then` y el `remedy` de cada ficha usan un nombre de catálogo, en inglés, seguido del lugar:

| regla | nombre | forma del mensaje (detalle + lectura) |
|---|---|---|
| `method-ignores-its-object` | Move Method | "`among(List, Row, K)` uses nothing of `CellTable` and works on `Row`: move it to `Row`" |
| `question-asked-across-methods` | Replace Conditional with State / Strategy | "`mode.isRaw()` decides in 4 methods of `Reader` (a, b, c, d): keep the alternative as an object in a field and send it the message" + familia existente si el campo ya es de una |
| `family-asked-has-operation` | Replace Type Test with Polymorphism / visitor | "`Shape` (5 subtypes) is asked its type in 3 members outside it: declare the operation in `Shape`" o "the family already accepts `ShapeVisitor`: add the case there" |
| `total-visitor` | (obligación) | "`ViewVisitor` answers 26 of its 30 cases with an empty default: a new subtype is silently ignored" |
| `concept-as-primitive` | Introduce Value Object | "`String rule` travels in 28 signatures of 9 types" + "`Rule` already exists: take it in …" |
| `parameters-travel-together` | Introduce Parameter Object | grupo maximal + métodos + tipo que ya guarda esos campos |
| `primitive-where-type-exists` | Preserve Whole Object | "`int column, int row` are the parts of `Point(int column, int row)`: receive the `Point`" |
| `hollow-abstraction` | Move the behaviour behind the protocol | "`Shape` has 3 implementations and promises only getters: who reads them decides for it" |

`MissingModel` es un enum cerrado de 12: **no se agregan valores** si alguno existente sirve
(`behaviour-not-on-owner`, `state-without-an-object`, `variation-as-data`, `dispatch-from-outside`); para F8–F10,
si ninguno nombra "concepto sin tipo", se agrega **uno** (`concept-without-a-type`) en F2 y se regeneran los goldens
que listan el vocabulario. Verificar antes de agregar.

### D11. El mensaje es criterio de aceptación de cada regla, no una fase

Pedido del usuario. Cada hallazgo de una regla de presencia, **en el reporte completo que recibe el agente**
(`additionalContext` del hook, o sea lo que sale por `hooks/Excerpt`, no la línea corta de `report/Summary`), dice
cinco cosas, en este orden:

1. **El patrón y dónde, con los datos concretos.** No "se repite una pregunta" sino los tres métodos que preguntan
   `status == PAID`; no "primitivo repetido" sino las 28 firmas y las 12 aritméticas sobre `int address`.
2. **El modelo que falta, con nombre sugerido** (`OrderState`, `Address`). El nombre sale de una heurística escrita
   en la ficha de cada regla (tabla de abajo) y va marcado como sugerencia.
3. **La transformación**, con nombre de catálogo y el lugar (D9): una implementación por estado y delegación;
   mover el método a su dueño.
4. **Qué NO es arreglo**: la evasión obvia de **esa** regla (un `isPaid()` que esconde la pregunta; un tipo que
   solo guarda el `int`). Es el `notAFix` de la `Diagnosis`, y tiene que nombrar la evasión que F11 prueba.
5. **Cuando se pueda, tipos o métodos existentes del índice que encajan** (D7: hasta 3, por firma). Si no hay, la
   parte se omite; no se inventa.

| regla | (1) datos concretos | (2) nombre sugerido | (4) no es arreglo |
|---|---|---|---|
| `method-ignores-its-object` | el método, lo que usa del parámetro (`row.cells()`, `row.width()`) y que no usa nada propio | el dueño ya existe: es Y | leer un campo sin usarlo; volverlo `static` privado; pasar las partes de Y sueltas |
| `question-asked-across-methods` | la pregunta literal y los métodos que la hacen | `<Clase><Campo en singular>` + `State` si alguien lo asigna, `Strategy` / subclase si se fija al construir (`Order.status` → `OrderState`); si el campo ya es de una familia, esa familia | un `isPaid()` que esconde la misma pregunta; un `Map` de lambdas por valor; un `enum` con el mismo `if` adentro de cada cliente |
| `family-asked-has-operation` | la familia, cuántos subtipos, los miembros de afuera y qué tipos preguntan | la operación: el nombre del miembro que más pregunta (`area()` si preguntan en `areaOf`); o el visitor que ya acepta | `isCircle()` / `kind()` por subtipo; `switch` de patrones; un `accept` por parte |
| `total-visitor` | los `visit` con `default` vacío, N de M | — (el modelo existe; falta que sea total) | una clase base con los mismos cuerpos vacíos; un `default` que tira |
| `concept-as-primitive` | las firmas (cuántas, en cuántos tipos, las 3 primeras) y **cuántas operaciones** (aritmética, comparación, concatenación) se hacen sobre ese nombre en esos cuerpos | el nombre capitalizado (`address` → `Address`; `rule` → `Rule`) | un tipo que solo guarda el primitivo y lo devuelve; crear el tipo y seguir pasando el primitivo; renombrar el parámetro |
| `parameters-travel-together` | el grupo maximal y los métodos que lo llevan | el tipo que ya guarda esos campos; si no hay, el sustantivo común de los nombres o el del parámetro de tipo del proyecto + `Context` (marcado como sugerencia débil) | un record que se desarma en cada método; reordenar o renombrar |
| `primitive-where-type-exists` | las partes sueltas y la firma donde viajan | el tipo existente (siempre hay) | construir el tipo y desarmarlo en la línea siguiente |
| `hollow-abstraction` | la interfaz, sus implementaciones y quién lee los getters y decide | la operación que falta: el nombre del miembro de afuera que decide | un método de adorno que nadie manda |

**Un golden por regla.** `T/golden/ModelMessagesGoldenTest` (nuevo en F2) pasa un fixture mínimo de cada regla por
el **mismo camino que usa el hook** (reporte completo → `Excerpt`) y compara byte a byte contra
`G/messages/<id>.txt`. Cada fase de regla agrega su caso. Un test acompañante afirma, sobre ese texto, que las
partes 1–4 están (y la 5 cuando el fixture trae un tipo que encaja), para que el golden no se apruebe vacío.
El golden lo aprueba Fernando en la pausa de F12: es el texto que va a leer el agente.

Como la candidata no corre en el hook, el test arma la corrida con la candidata en el catálogo (como hace
`SelfCheckTest` al sumar `HELD_CANDIDATES` a las activas). Si el reporte completo hoy no imprime `notAFix` o la lectura por hallazgo
para alguna forma de regla, **arreglarlo es parte de F2**, con su propio golden antes y después.

### D10. Qué no entra

Tc, pisos (`Floored`), reglas de proyecto en `quick`, bajar el recorte a 3–5 hallazgos por ronda (pregunta abierta
3), `present-in-all-subtypes`, `family-without-operation`, `threaded-parameter`, `collection-without-a-type`,
`feature-envy-count`, `same-part-of-two`, "envolvé el tipo de librería" (solo se mide en F3), symbol solver y
lectura de `target/classes`.

---

## F0 — Línea de base y sondas previas

**Objetivo**: saber de dónde se parte y dimensionar cada regla antes de escribirla.

**Pasos**:
1. `mvn -q test` verde en `46b4896`; anotar cantidad de tests y duración. `git diff --stat G/` vacío.
2. Confirmar que `S/chuin` y `S/guia` existen y corresponden a `9c8012f` y `a2408ac`; si no, recrearlas copiando el
   árbol versionado (`git archive` desde los repos, sin correr nada adentro).
3. Un test de métricas nuevo, `T/golden/ModelProbesMetricTest` (`@Tag("metrics")`, imprime y no afirma, lee
   `-Dcerco.variants`), con sondas baratas sobre AST: (a) discriminadores D5 por clase y cuántos llegan a 3+
   métodos, separando los que ya da `state-asked-across-methods`; (b) grupos (tipo, nombre) en 4+ firmas no
   privadas de 3+ tipos, con y sin `GenericNames`; (c) tríos en 3+ métodos de 2+ tipos; (d) interfaces vacías o de
   solo getters con 2+ implementadores, y cuántas quedan afuera por U1; (e) interfaces con métodos `default` de
   cuerpo vacío. Correrlo sobre cerco, `S/chuin`, `S/guia` (una corrida).
4. Comparar (b) y (c) con r6 (cerco 12 conceptos / 100 firmas; 10 tríos / 43 firmas; chuin 7 / 87 y 9 / 32; guia
   10 / 98 y 40 / 264). Una diferencia grande es un error de la sonda o de la lista: resolver antes de F8.

**Aceptación**: `wiki/plans/cerco-gramatica-paso2-f0-resultados.md` con los números por proyecto y, por regla, si
hay al menos 3 casos donde mirar. Una regla con cero en los tres proyectos **se construye igual solo si es
contrapeso** (F7, F11); si no, se anota y se propone saltearla. Suite verde.

**Commit**: `test: sondas previas del segundo paso de la gramática`

## F1 — Índice: lo que las reglas de presencia necesitan saber

**Objetivo**: `Declared` y `Operation` saben lo que hoy no (análisis §6, "`Declared` ampliado").

**Archivos**: `project/Operation.java`, `project/Declared.java`, `project/Declarations.java`, `project/Recall.java`,
`T/project/...` (tests del índice), `T/.../RecallToleranceTest`.

**Pasos (TDD)**:
1. `Operation` gana los **nombres de los parámetros** (paralelos a los tipos) y el modificador de despacho
   (`abstract`, `default`, concreto) como un tipo pequeño, no como booleanos sueltos. Constructor compacto que
   tolera el JSON viejo (como hizo F1 del primer paso con `Body`).
2. `Declared` gana `abstract` del tipo y `permits` (lista vacía si no es `sealed`).
3. Consultas en `Project`: implementadores con nombre de una interfaz (para U1: "2+ implementaciones") y
   `signatures()` (toda operación no privada con su tipo y archivo) para F8–F10. Reusar `directlyBelow` / `below`.
4. `RecallToleranceTest`: un `project.json` de 0.37.0 se lee; los campos nuevos llegan con su valor neutro, nunca
   `null`.

**Aceptación**: suite verde; goldens sin cambio (ninguna regla usa todavía lo nuevo); `SelfCheckTest` verde; el
tamaño de `target/cerco/project.json` de cerco anotado antes y después.

**Commit**: `feature: el índice recuerda nombres de parámetros, abstract, default y permits`

## F2 — Tipos existentes que encajan y vocabulario de mensajes

**Objetivo**: D7 y D9, una sola vez, antes de las reglas que los usan.

**Archivos**: `project/Fitting.java` (nuevo), `rules/GenericNames.java` (nuevo), `project/MissingModel` (solo si
D9 lo pide), `T/project/FittingTest.java`, `T/rules/AstVocabularyTest.java`.

**Pasos (TDD)**:
1. `Fitting.holding(Set<String> nombres)`: `Point(int column, int row)` encaja con `{column, row}`; un tipo de 9
   campos que los contiene va después; como mucho 3; orden determinista.
2. `Fitting.named(String concepto)`: `rule` y `ruleId` → `Rule`; sufijos `Id|Name|Key|Code|Type|Path|Size`;
   un tipo de librería importado no cuenta (no está en el índice).
3. `Fitting.visitors(Family)`: lo que hoy arma `HierarchyAskedFromOutside`; esa regla pasa a usarlo **solo si sus
   goldens quedan idénticos**.
4. Render de una sugerencia: nombre calificado corto + firma de componentes o de operaciones, sin cuerpos, recortado
   con `clipped`.
5. `GenericNames` fijado en `AstVocabularyTest`.
6. `T/golden/ModelMessagesGoldenTest` y `G/messages/` (D11), con un primer caso sobre una regla que ya existe
   (`hierarchy-asked-from-outside`) para fijar el camino reporte completo → `Excerpt` y ver qué partes imprime hoy.
   Si `notAFix` o la lectura no llegan al `additionalContext`, se corrige acá.
7. Nombre sugerido: un componente chico (`rules/SuggestedName` o similar) con las heurísticas de la tabla de D11,
   probado por separado; las reglas lo usan, no arman nombres a mano.

**Aceptación**: suite verde; goldens sin cambio, salvo el del vocabulario si se agregó un `MissingModel` (solo
agrega una línea).

**Commit**: `feature: tipos del índice que encajan con un grupo de nombres`

## F3 — `method-ignores-its-object`: tipos resueltos y variantes medidas

**Objetivo**: reemplazar "nombre simple" por resolución con imports y medir, sin tocar todavía la candidata.

**Archivos**: `measure/` (el predicado nuevo junto a `MethodShape`), `T/golden/GrammarVariantsMetricTest.java`,
`T/measure/...`.

**Pasos (TDD)**:
1. Predicado "este parámetro es de un tipo del proyecto": `ImportTable.name(tipo)` + `TypeName.means(Declared)`
   contra el índice. Tests con los tres casos de F10: `Node` importado de JavaParser con un `Node` homónimo en el
   proyecto → **no**; `OwedLedger.Entry` escrito calificado → **sí**; tipo del mismo paquete sin import → sí;
   `List<Row>` → sí por el argumento genérico (variante separada, se mide aparte).
2. "Trabaja sobre": el parámetro del proyecto al que el cuerpo le manda al menos un mensaje (receptor dominante:
   el de más envíos; desempate por orden de parámetro). Es el **Y** de "mové X a Y".
3. Variantes en `GrammarVariantsMetricTest`, sobre cerco, `S/chuin`, `S/guia`, cruzando:
   unidad (por método / por tipo) × piso (1, 2 métodos) × denominador (contados / todos / sin proporción) ×
   condición (parámetro del proyecto resuelto / además le manda mensajes / incluye argumento genérico).
   Imprime cuenta y la lista de sitios de cada variante.
4. Medir aparte, sin regla: métodos que ignoran su objeto y trabajan sobre un tipo **de librería** (el caso
   "envolvé `Node`"); solo el número, para la pregunta abierta 4.

**Aceptación**: tabla de variantes en `wiki/plans/cerco-gramatica-paso2-f3-resultados.md`; los tres falsos por
homónimo de F10 (`NameScope`, `Names`, `TypeTestReader`) **no** aparecen en ninguna variante resuelta;
`AutopsyDesk.withSymptom` y guia `CellTable.among` aparecen en al menos una. Goldens sin cambio. Suite verde.

**Commit**: `test: variantes de method-ignores-its-object con tipos resueltos por imports`

## F4 — `method-ignores-its-object`: variante elegida y "mové X a Y"

**Depende de**: F3 y de una **muestra juzgada sitio por sitio** de la variante candidata (todos los sitios si son
≤ 15 por proyecto; si no, 10 por proyecto), escrita en el archivo de resultados de F3 antes de tocar la regla.

**Regla de elección (fijada antes de mirar)**: gana la variante con más verdaderos que (1) da ≥ 8 de 10 en la
muestra, (2) conserva `CellTable.among` y `AutopsyDesk.withSymptom`, (3) no depende de una proporción si una
variante sin proporción cumple (1) y (2) (riesgo del primer paso: sumar un método limpio "arregla" el hallazgo).
*Esperado*: por método, sin piso, "ignora su objeto **y** le manda mensajes a un parámetro de un tipo del proyecto
resuelto". Si ninguna cumple, la fase termina en ficha ("no rinde") y no cambia la regla.

**Archivos**: `rules/MethodIgnoresItsObject.java`, `T/rules/GrammarCandidatesTest.java`, corpus, los cuatro
goldens, `doc/reglas/method-ignores-its-object.md`.

**Pasos (TDD)**:
1. Tests: el método que solo usa un parámetro del proyecto → hallazgo que nombra el destino; el homónimo importado
   → no; el calificado → sí; `@Override`, estático, cuerpo vacío / `throw` / constante → no; dos parámetros del
   proyecto → destino el dominante.
2. Detalle y lectura según D9 (Move Method a Y, con la firma de Y vía `Fitting`). "No es arreglo": leer un campo
   sin usarlo; volverlo `static` privado; pasar las partes sueltas de Y (`unpacked-at-the-call` lo ve).
3. Test de salida: el mismo método vuelto `static` privado que recibe Y sigue siendo hallazgo, **o** queda anotado
   en la ficha como salida abierta con su número medido.
4. Ficha: definición nueva, tabla de variantes, muestra, propuesta.

**Aceptación**: suite verde; en goldens solo cambian las líneas de este id; precisión de la muestra escrita;
cuenta en cerco anotada (tamaño de F13).

**Mensaje (D11, bloquea el cierre)**: el hallazgo del fixture, en el reporte completo, trae las cinco partes
(la 5 cuando hay tipo que encaja); caso agregado a `ModelMessagesGoldenTest` y `G/messages/method-ignores-its-object.txt` escrito.

**Commit**: `feature: method-ignores-its-object resuelve tipos por imports y nombra el destino`

## F5 — P03: `question-asked-across-methods`

**Objetivo**: la misma consulta decide en 3+ métodos de la clase → falta State / Strategy (D5).

**Archivos**: `rules/QuestionAskedAcrossMethods.java` (por archivo, `FoundInPlaceRule`), `rules/CandidateCatalog`,
`T/rules/GrammarCandidatesTest`, corpus, goldens, ficha nueva. Reusar `DecisionReader` / lo que
`StateAskedAcrossMethods` y `ConditionRepeated` ya leen de una condición: **no escribir un tercer lector**.

**Pasos (TDD)**:
1. `mode.isRaw()` en `if` de 3 métodos → un hallazgo, detalle con los métodos; en 2 → no.
2. Cuenta la condición en ternario, guarda con `return`, `&&` / `||`, `while`.
3. `shape.kind() == Kind.ROUND` y `kind() == Kind.ROUND` en 3 métodos → hallazgo, discriminador `shape.kind()`.
4. No cuenta: campo pelado (lo da `state-asked-across-methods`; test con ambas reglas: un solo hallazgo en total),
   parámetro, local, consultas de la JDK de la lista cerrada, `equals` / `hashCode`.
5. Lectura (D9): si alguien asigna el campo → `state-without-an-object` (State); si solo se fija al construir →
   `variation-as-data` (Strategy / subclase). Si el tipo del campo es raíz de una familia del proyecto, el mensaje
   lo dice: "`Mode` already has N subtypes: the question is an operation of `Mode`".
6. Test de salida: reemplazar los `if` por ternarios o por un `Map` de lambdas → sigue rojo (esta regla o
   `dispatch-by-key`).

**Aceptación**: suite verde; goldens solo agregan; conteo en cerco / chuin / guia contra F0 (a); porcentaje de
clases con hallazgo al lado del 1,3 % de s2.

**Mensaje (D11, bloquea el cierre)**: el hallazgo del fixture, en el reporte completo, trae las cinco partes
(la 5 cuando hay tipo que encaja); caso agregado a `ModelMessagesGoldenTest` y `G/messages/question-asked-across-methods.txt` escrito.

**Commit**: `feature: candidata para la misma pregunta hecha en tres métodos`

## F6 — `family-asked-has-operation`

**Objetivo**: postura B como presencia: si una familia se interroga desde afuera, tiene que existir la operación
(método virtual) o el visitor para eso (D4).

**Archivos**: `rules/FamilyAskedHasOperation.java` (`RepeatedRule`, reusando lo que junta
`HierarchyAskedFromOutside`: extraer el recolector común, sin duplicarlo), catálogo, tests en `T/rules/CandidatesTest`
o `GrammarCandidatesTest`, corpus, goldens, ficha nueva.

**Pasos (TDD)**:
1. Familia de 3 subtipos testeada (`instanceof`, cast) en 2 miembros de afuera, sin `accept` → un hallazgo en la
   raíz: "declare the operation in `Shape`", con los miembros que preguntan.
2. La familia ya acepta un visitor → el mensaje nombra el visitor y su firma (`Fitting.visitors`): "add the case
   there". La presencia del visitor se decide **por estructura** (interfaz con 2+ métodos de un parámetro cuyos
   tipos son subtipos de la raíz, y `accept` en la raíz), no por el sufijo `Visitor`.
3. 2 subtipos, o 1 miembro de afuera → no. Tests dentro de la familia y `equals` → no. Familia de librería → no.
4. Quién elige método o visitor: todos los que preguntan están en el módulo de la familia → método; alguno en otro
   módulo → visitor (análisis §4, tabla).
5. Test de salida: agregar `isCircle()` constante por subtipo y preguntar eso → rojo en `enum-decided-across` o en
   F5; si no, anotarlo en la ficha como salida abierta.

**Aceptación**: suite verde; goldens solo agregan; `hierarchy-asked-from-outside` da lo mismo que antes.

**Mensaje (D11, bloquea el cierre)**: el hallazgo del fixture, en el reporte completo, trae las cinco partes
(la 5 cuando hay tipo que encaja); caso agregado a `ModelMessagesGoldenTest` y `G/messages/family-asked-has-operation.txt` escrito.

**Commit**: `feature: candidata para la familia interrogada desde afuera sin operación`

## F7 — `total-visitor`

**Objetivo**: un visitante del proyecto no apaga la exhaustividad con `default` vacíos.

**Archivos**: `rules/TotalVisitor.java` (`ProjectRule`: necesita saber que la interfaz es un visitante, misma
definición estructural de F6), catálogo, tests, corpus, goldens, ficha nueva.

**Pasos (TDD)**:
1. Interfaz visitante con un `default void visitX(X x) {}` → hallazgo; detalle con cuántos de cuántos y los nombres
   (recortados).
2. `default` con cuerpo que hace algo, o que delega en otro `visit` → no. Interfaz que no es visitante → no.
3. Test de salida: clase base abstracta `XVisitorAdapter` con cuerpos vacíos → queda dicho en "no es arreglo" y el
   test fija qué regla lo ve (`overridden-to-nothing` / `refused-in-the-root`); si ninguna, salida abierta en la
   ficha.

**Aceptación**: suite verde; goldens solo agregan; conteo contra F0 (e) (r2: 46 `default void` en chuin).

**Mensaje (D11, bloquea el cierre)**: el hallazgo del fixture, en el reporte completo, trae las cinco partes
(la 5 cuando hay tipo que encaja); caso agregado a `ModelMessagesGoldenTest` y `G/messages/total-visitor.txt` escrito.

**Commit**: `feature: candidata para el visitor que no es total`

## F8 — `concept-as-primitive`

**Objetivo**: mismo (tipo, nombre) `String` / `int` / `long` en 4+ firmas no privadas de 3+ tipos → es un tipo.

**Archivos**: `rules/ConceptAsPrimitive.java` (`RepeatedRule`), catálogo, tests (`WholeProjectTrial`), corpus,
goldens, ficha nueva.

**Pasos (TDD)**:
1. 4 firmas en 3 tipos con `String rule` → 4 hallazgos (uno por firma, D2), mismo concepto en el detalle.
   La evidencia cuenta además las operaciones sobre ese nombre en los cuerpos (aritmética, comparación,
   concatenación): "`int address` travels in 50 signatures; 12 arithmetic operations are done on it outside a type".
   3 firmas, o 2 tipos → nada.
2. Privados no cuentan; `GenericNames` no cuenta; la firma heredada (`@Override` de una operación del proyecto)
   cuenta una vez, en quien la declara.
3. "Ya existe" (D7): con `Rule` en el índice, la lectura dice "`Rule` already exists: take it in …"; sin tipo:
   "Introduce Value Object; N signatures would take it".
4. Test de salida: crear el tipo y seguir pasando el primitivo → sigue rojo. Record envoltorio mudo → queda dicho
   qué regla lo ve (`data-without-behaviour` si lo interrogan; ver F11).
5. Salida "renombrar" (`addr`, `address`, `a`): **no se cierra en esta fase**; la ficha la nombra y F12 mide cuántos
   grupos se juntarían por raíz común.

**Aceptación**: suite verde; goldens solo agregan; conteos contra F0 (b) y r6.

**Mensaje (D11, bloquea el cierre)**: el hallazgo del fixture, en el reporte completo, trae las cinco partes
(la 5 cuando hay tipo que encaja); caso agregado a `ModelMessagesGoldenTest` y `G/messages/concept-as-primitive.txt` escrito.

**Commit**: `feature: candidata para el concepto que viaja como primitivo`

## F9 — `parameters-travel-together`

**Objetivo**: tres (tipo, nombre) juntos en 3+ métodos de 2+ tipos → Introduce Parameter Object.

**Archivos**: `rules/ParametersTravelTogether.java` (`RepeatedRule`), catálogo, tests, corpus, goldens, ficha.

**Pasos (TDD)**:
1. Trío en 3 métodos de 2 tipos → un hallazgo por método con el **grupo maximal** (si viajan 4, se informa el de 4,
   no cuatro tríos).
2. Sobrecargas del mismo nombre en el mismo tipo cuentan una vez. Familias de constructores de una jerarquía **sí**
   cuentan (r6: es verdadero).
3. El orden no importa; un parámetro de tipo del proyecto se compara por tipo y no por nombre (cierra "renombrar").
   `GenericNames` solo descarta un trío si los **tres** nombres son genéricos.
4. "Ya existe": `Fitting.holding(nombres)`; si un tipo ya guarda esos campos, nombrarlo con su firma.
5. Test de salida: envolver en un record sin comportamiento y desarmarlo en cada método → rojo en
   `unpacked-at-the-call` / `data-without-behaviour`; si no, salida abierta en la ficha.

**Aceptación**: suite verde; goldens solo agregan; conteos contra F0 (c) y r6.

**Mensaje (D11, bloquea el cierre)**: el hallazgo del fixture, en el reporte completo, trae las cinco partes
(la 5 cuando hay tipo que encaja); caso agregado a `ModelMessagesGoldenTest` y `G/messages/parameters-travel-together.txt` escrito.

**Commit**: `feature: candidata para los parámetros que viajan juntos`

## F10 — `primitive-where-type-exists`

**Objetivo**: no pasar sueltas las partes de un tipo que ya existe (el caso donde el arreglo es más barato: el
modelo está, falta usarlo).

**Archivos**: `rules/PrimitiveWhereTypeExists.java` (`RepeatedRule`), catálogo, tests, corpus, goldens, ficha.

**Pasos (TDD)**:
1. (a) Parámetros o campos **adyacentes** cuyos nombres son 2+ componentes de un record o clase del proyecto
   (`int column, int row` con `Point(int column, int row)`), con tipos iguales → hallazgo que nombra `Point`.
2. (b) `String ruleId` / `gameName` con `Rule` / `Game` declarado en el proyecto, en 2+ lugares → hallazgo.
3. No cuenta: constructores, fábricas y métodos del propio tipo (ni de sus anidados); tipos de un solo componente;
   nombres todos genéricos; sustantivo que es un tipo de librería importado (`File`).
4. Si F8 y F10 marcan la misma firma por el mismo concepto, **gana F10** (el tipo existe) y F8 no la repite: test
   con las dos reglas.

**Aceptación**: suite verde; goldens solo agregan; conteo en los tres proyectos (r2: 31 veces en 7 archivos de
chuin; r6: `ruleId` 10 en cerco).

**Mensaje (D11, bloquea el cierre)**: el hallazgo del fixture, en el reporte completo, trae las cinco partes
(la 5 cuando hay tipo que encaja); caso agregado a `ModelMessagesGoldenTest` y `G/messages/primitive-where-type-exists.txt` escrito.

**Commit**: `feature: candidata para el primitivo donde ya existe el tipo`

## F11 — Contrapeso: `hollow-abstraction` y cierre de salidas

**Objetivo**: que crear un tipo vacío no sea la forma de cumplir F5–F10.

**Archivos**: `rules/HollowAbstraction.java` (`ProjectRule`), `rules/StateWithoutBehaviour.java` (solo si el paso 3
lo pide), catálogo, tests, corpus, goldens, fichas.

**Pasos (TDD)**:
1. `hollow-abstraction` (a): interfaz sin operaciones con **2+ implementadores** → hallazgo.
   (b): interfaz con 2+ implementadores cuyas operaciones son todas accesores sin argumentos → hallazgo.
2. **U1, con test propio**: interfaz (sellada o no) de **un** implementador → nunca; interfaz `sealed` cuyo único
   `permits` es un tipo → nunca. "Abstracta sin nada abstracto" **no** es hallazgo (gramática §4.1).
3. Tabla de salidas, un test por fila (el fixture de la salida barata tiene que dar rojo en la regla nombrada):

   | Salida barata | La ve |
   |---|---|
   | record envoltorio de un primitivo, leído afuera | `data-without-behaviour` |
   | objeto de parámetros mudo, desarmado en cada método | `unpacked-at-the-call` / `data-without-behaviour` |
   | bean mutable con setters | `state-without-behaviour` |
   | interfaz State de 2 implementaciones con solo `isX()` | `hollow-abstraction` (b) |
   | visitor con `default` vacíos | `total-visitor` |
   | método de adorno que nadie manda | `unused-member` |

   La fila que no dé rojo es una **salida abierta**: se escribe en `cerco-gramatica-paso2-f11-resultados.md` con
   una propuesta. `state-without-behaviour` solo se toca si la fila del bean falla; su exención de records e
   inmutables se mantiene.

**Aceptación**: suite verde; goldens solo agregan; `state-without-behaviour` (activa) no cambia de definición salvo
que la fila del bean falle, y en ese caso el cambio solo **agrega** hallazgos y se avisa en la nota de versión;
`hollow-abstraction` se suma a `HELD_CANDIDATES` si cerco da cero.

**Mensaje (D11, bloquea el cierre)**: el hallazgo del fixture, en el reporte completo, trae las cinco partes
(la 5 cuando hay tipo que encaja); caso agregado a `ModelMessagesGoldenTest` y `G/messages/hollow-abstraction.txt` escrito.

**Commit**: `feature: candidata para la abstracción hueca y pruebas de salida de las reglas de modelo`

## F12 — Versión, sondeo, muestra y fichas. Pausa

**Pasos**:
1. Versión **0.38.0**. `pom.xml`,
   `README.md` (snippet, cuenta de candidatas), `doc/CERCO.md` §7 y §5.1, Javadoc de `SelfCheckTest`.
   `mvn -q install` (uno solo).
2. Sondeo, **una corrida por vez**: en cerco; después dentro de `S/chuin`; después dentro de `S/guia`.
   Guardar las salidas en `S/survey-paso2-<proyecto>.txt`.
3. Juntar los 8 goldens de `G/messages/` en el archivo de resultados, tal cual los lee el agente, para que Fernando
   los apruebe o corrija (D11).
3b. Por cada candidata nueva o cambiada (8): ficha con §2 (tabla por proyecto y módulo) y §3 **muestra juzgada sitio
   por sitio** (sitio, lo que dice cerco, juicio: verdadero / discutible / falso, y qué tipo o mensaje sería el
   arreglo). Para las reglas con "ya existe", juzgar también **si el tipo sugerido es el correcto**.
4. Recall contra verdad escrita (análisis §5.6): cuántas de las correcciones M4, M5, M6, M20, E29 de
   `S/chuin/DECISIONS.md` y de las reglas de `S/guia/docs/revision-de-diseno.md` habría marcado cada regla.
5. `wiki/plans/cerco-gramatica-paso2-f12-resultados.md`: por regla, hallazgos, precisión, recall, deuda en cerco,
   salidas abiertas, propuesta (adoptar / ajustar y volver a medir / descartar) y tamaño de F13.

**Aceptación**: versión instalada; 8 fichas completas; resultados escritos; suite verde.

**Commits**: `chore: cerco <versión>, candidatas de modelo` y `docs: sondeo de las candidatas de modelo`

**Pausa obligatoria.** Fernando decide regla por regla, y las decisiones ⚠ (D2, D4, D6).

## F13 — cerco frente a las reglas a adoptar (solo las que Fernando elija)

Con el trinquete de 0.37.0 ya no hace falta llegar a cero antes de adoptar. Una sub-fase y un commit por regla:

1. **Arreglar primero lo que el propio mensaje resuelve barato**: es la prueba de que el mensaje sirve. Conocido de
   antemano: `String rule` (28 firmas) y `ruleId` (10) con `Rule` existente; `CompilationUnit unit, ParsedFile
   file, List<Site> sites` (8 métodos). Se arregla el **diseño**, no la letra (cada ficha dice qué no es arreglo).
   Anotar, por sitio arreglado, si se siguió la transformación del mensaje y si el nombre o el tipo sugerido sirvió.
2. Lo que quede se **congela** en `src/test/resources/selfcheck/frozen.txt` (`-Dselfcheck.freeze=true`, una sola
   vez por regla, al adoptarla en F14); un sitio que se decide dejar va a `SIGNED` con quién y por qué, y lo firma
   Fernando. El diff de `frozen.txt` en F13 **solo pierde líneas**.
3. Una candidata que cerco ya cumple en cero se suma a `HELD_CANDIDATES` hasta su adopción.

**Aceptación** (cada sub-fase): suite verde; `SelfCheckTest` verde; `frozen.txt` sin líneas nuevas; goldens de
formatos sin cambio; cuántos sitios se arreglaron y cuántos quedan para congelar, escrito en el cierre de fase.

## F14 — Adopción y versión

`rules/RuleCatalog` (lista nueva `fromTheModel()` junto a `fromTheGrammar()`), `rules/CandidateCatalog`,
`SelfCheckTest` (las adoptadas salen de `HELD_CANDIDATES`; `frozen.txt` gana, **en este único commit**, los sitios
que F13 dejó, y el cierre de fase los lista), `RulesTest`
(la cuenta), README, `doc/CERCO.md`, fichas (`Estado: **adoptada en <versión>**`), goldens (los que imprimen la
lista `frozen`; `formats/fingerprint.txt` no cambia). Versión siguiente a 0.38.0, con la nota de 0.37.0: cada
proyecto congela las reglas nuevas en su primera corrida completa. Si se adopta `family-asked-has-operation`,
`hierarchy-asked-from-outside` se retira en el mismo commit (D4).

**Aceptación**: suite verde; en los goldens de árbol el único cambio es la lista `frozen`; `mvn -q install`.

---

## Dependencias con el primer paso (cerrado en 0.37.0)

- F4 reemplaza la definición de `method-ignores-its-object`, que quedó candidata en 0.37.0 con "ajustar y volver a
  medir": se decide acá.
- `state-without-behaviour` es activa: F11 la usa como contrapeso tal cual; solo se toca si una prueba de salida
  falla, y solo para agregar.
- Las reglas activas de 0.37.0 valen para el código nuevo de este plan: techos de método (sentencias 15,
  parámetros 4, decisiones 5, anidamiento 3) y `type-fields` 8. Una regla nueva que no entre en eso se parte en
  colaboradores; **no se agregan líneas a `frozen.txt`** por código de este paso.
- `sentinel-returned` y las demás candidatas que quedaron no se tocan.

## Riesgos

| Riesgo | Prob. | Impacto | Mitigación |
|---|---|---|---|
| Las reglas de conceptos (F8–F10) son por nombre: se apagan renombrando | alta | medio | Comparar por tipo cuando es del proyecto; F10 y F8 se tapan la salida una a otra; la ficha mide la raíz común |
| El agente cumple con tipos vacíos | alta | alto | F11: una prueba por salida; lo que no cierre se escribe antes de la pausa |
| El nombre sugerido (D11-2) es malo y el agente lo copia | media | medio | Va marcado como sugerencia; heurística escrita en la ficha; F12 juzga el nombre en cada sitio de la muestra |
| El tipo sugerido no es el correcto y el agente lo usa igual | media | alto | Máximo 3, por firma; F12 juzga la sugerencia además del hallazgo; sin candidato claro, solo el refactoring |
| `ImportTable` no ve `java.lang`, imports estáticos ni anidados heredados | media | bajo | Definición conservadora: lo no resuelto **no** es del proyecto (quita hallazgos, no agrega) |
| Homónimos en el índice (gana el primero) | media | medio | F3 resuelve por calificado; F6–F10 anotan en la ficha los casos con homónimos |
| P03 duplica hallazgos de reglas activas | media | medio | D5 y el test de "un solo hallazgo" en F5 |
| Un hallazgo por firma inunda el reporte (D2) | media | medio | Recorte a 25 por regla ya existe; F12 informa la cuenta; alternativa Tc anotada |
| `project.json` crece o uno viejo rompe `quick` | baja | medio | F1: constructor compacto, test de tolerancia, tamaño medido |
| Muestra juzgada por un solo juez, proyectos del mismo autor | alta | medio | Recall contra `DECISIONS.md`; Fernando ve los discutibles; se dice en cada ficha |
| Regenerar goldens tapa un cambio no querido | media | alto | Cada fase declara "solo agrega" o qué ids cambian; queen-of-hearts revisa el diff contra eso |
| Dos Maven a la vez con 6 GB | media | alto | Regla del encabezado; sondeo de a un proyecto |

## Preguntas abiertas (con recomendación)

1. **Id de P03**: `question-asked-across-methods`. *Recomendado*; se puede cambiar hasta F12.
2. **Visitors que preguntan subtipos dentro de un `visit`** (análisis §9.3, pendiente): ¿deuda o decisión? No hay
   casos en cerco, chuin ni guia; solo importa si se sondea oozx. *Recomendado*: no bloquear; F6 los cuenta como
   "de afuera" y la ficha los separa.
3. **Bajar a 3–5 hallazgos por ronda** en reglas de modelo (r5 G9). Cambia `ConsoleReport` para todos.
   *Recomendado*: fuera de este paso; decidir con los números de F12.
4. **Receptor de librería** ("envolvé `Node`"): F3 solo lo mide. *Recomendado*: no es regla hasta leer
   `target/classes`.
5. **Sondear también oozx** (`emulator` contra `machine`) para F6 y F8, que es donde r6 tenía más casos.
   *Recomendado*: sí en F12 si Fernando lo pide, en el worktree de la prueba, con `mvn -o` y sin `install`.
6. **Congelar o arreglar en F13**: con el trinquete se puede adoptar congelando todo. *Recomendado*: arreglar al
   menos los casos donde el índice ya tiene el tipo (`Rule`), porque miden si el mensaje sirve.

## Referencias

- `wiki/plans/cerco-reglas-oop-gramatica.md` §1.1 (P01, P03, P05), §1.2 (P08), §3.1, §3.2, §3.3, §4.1, §7
- `wiki/plans/cerco-reglas-oop-analisis.md` §3.2, §3.3, §3.4, §4, §5.4, §5.6, §6, §7, §9
- `wiki/plans/cerco-reglas-oop-r6-ideas.md` #2, #5, #6, #11, #13, #17
- `wiki/plans/cerco-gramatica-paso1-plan.md` (D1, D7, D8, D9; F7, F10–F12), `cerco-gramatica-paso1-f10-resultados.md` §2
- `doc/plan-smells-de-modelo.md` §8; `doc/CERCO.md` §3.5, §12; fichas `doc/reglas/method-ignores-its-object.md`,
  `state-without-behaviour.md`, `hierarchy-asked-from-outside.md`, `state-asked-across-methods.md`
- Código: `rules/MethodIgnoresItsObject`, `rules/StateWithoutBehaviour`, `rules/HierarchyAskedFromOutside`,
  `rules/StateAskedAcrossMethods`, `rules/RepeatedRule`, `rules/CandidateCatalog`, `rules/RuleCatalog`,
  `project/ImportTable`, `project/TypeName`, `project/Project`, `project/Declared`, `project/Operation`,
  `project/Recall`, `measure/MethodShape`, `engine/Survey`, `T/rules/SelfCheckTest`,
  `T/golden/GrammarVariantsMetricTest`, `T/rules/GrammarCandidatesTest`, `T/rules/WholeProjectTrial`
