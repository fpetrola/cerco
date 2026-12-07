# cerco: segunda vuelta de calibración de las reglas de conceptos — plan por fases

- **Base**: `main` en `d192ba3` (cerco **0.39.0**), árbol limpio. El paso 2 de la gramática está cerrado
  (`cerco-gramatica-paso2-complete.md`). El 2026-12-07 Fernando decidió **ajustar y volver a medir** tres candidatas:
  `concept-as-primitive` (5 de 10), `parameters-travel-together` (8 de 12 grupos) y `primitive-where-type-exists`
  (7 V / 3 D / 8 F de 18 según la ficha; rehecha en F0 sitio por sitio: 6 V / 2 D / 11 F de 19).
- **Insumos**: `cerco-gramatica-paso2-f12-resultados.md` (§2 propuestas, §3 mensajes aprobados, §4 partes de D11 que
  faltan), fichas `doc/reglas/{concept-as-primitive,parameters-travel-together,primitive-where-type-exists}.md`
  (§ Muestra), `cerco-gramatica-paso2-plan.md` (D1 protocolo y 8 de 10, D2, D3, D6, D7, D11, etapa B),
  `cerco-reglas-oop-analisis.md` §5.6.
- **Rutas**: relativas a `src/main/java/com/fpetrola/cerco/` salvo que empiecen con `src/`, `doc/` o `wiki/`.
  `T/` = `src/test/java/com/fpetrola/cerco/`, `G/` = `src/test/resources/golden/`.
  `S/` = `/tmp/claude-1000/s/813170221273/scratchpad/` (copias de chuin `9c8012f` y guia `a2408ac`).
  `K/` = `/home/fernando/detodo/cerco-sondas/` (salidas del sondeo de F12 y copia de oozx `0d03449ad` hecha con
  `git archive`; también hay ahí una copia de chuin y de guia, que sirve si el scratchpad se limpió).
- **Ejecución**: una fase por sesión de mad-hatter (TDD: test primero, código mínimo), revisada por
  queen-of-hearts, un commit por fase. Cada fase deja `cerco-gramatica-calibracion-phase-N-complete.md`; el estado
  va en `cerco-gramatica-calibracion-status.md`.
- **Máquina**: 6 GB. **Una sola corrida de Maven a la vez**, nunca en paralelo ni en segundo plano junto a otra.
  En la fase, solo las clases tocadas (`mvn -q test -Dtest='A,B'`); la suite entera una vez, al cerrar la fase.
- **Restricciones**: no se toca guia, chuin, oozx ni cerco-demo-2: solo sus copias, y en las copias solo se lee
  (el `survey` escribe en su `target/`). **Sin push.** **Nunca se escribe una firma a nombre de Fernando**:
  `SelfCheckTest.SIGNED` y `.cerco/sealed/` no se tocan en este plan.
- **Estilo**: el de cerco. Código, Javadoc, `RuleCard` y detalles en inglés; docs, fichas y commits en castellano.
  `T/rules/SelfCheckTest` y `T/ArchitectureTest` verdes en cada commit; el código nuevo entra en los techos activos
  (sentencias 15, parámetros 4, decisiones 5, anidamiento 3, `type-fields` 8, archivo ≤ 300 líneas) y **no agrega
  líneas a `src/test/resources/selfcheck/frozen.txt`**.

---

## TL;DR

Las tres reglas siguen siendo **candidatas** durante todo el plan: ninguna regla activa cambia de comportamiento.
Cada ajuste es una fase chica: tests de los sitios de la muestra de F12 (los que tienen que desaparecer y los que
no se pueden perder), cambio mínimo, y **medición antes/después sobre los cinco proyectos** con un arnés que lista
los hallazgos uno por uno, para que el efecto se lea con `diff` y no con una cuenta.

Un ajuste **se queda solo si pasa el criterio de aceptación de ajustes** (abajo); si no, se revierte y queda
anotado. El plan termina en una **pausa de sondeo** (F10), como F12: versión instalada, `survey`, muestra nueva más
la muestra vieja como regresión, fichas e informe. Adoptar o no es decisión de Fernando y no es parte de este plan;
la etapa posterior queda solo esbozada.

| Fase | Qué | Regla | Toca | Depende de | Riesgo |
|---|---|---|---|---|---|
| F0 | Arnés de medición, línea de base y muestra fijada (sin código de producción) | las tres | `T/golden/`, `wiki/plans/` | — | bajo |
| F1 | Fuera la forma (a) sobre campos | `primitive-where-type-exists` | `rules/` | F0 | bajo (pierde un verdadero a sabiendas) |
| F2 | Fuera los métodos que construyen el tipo | `primitive-where-type-exists` | `rules/` | F1 | bajo |
| F3 | Desempate del tipo que ya guarda las partes: récord, después tipo sin operaciones | `Fitting` (las dos que lo usan) | `project/` | F0 | medio (orden de D7, goldens) |
| F4 | Cobertura de la corrida: variante **medida**, se adopta solo si pasa | `primitive-where-type-exists` | `T/golden/`, quizá `rules/` | F1–F3 | medio |
| F5 | Nombres numerados (`value1`) como genéricos | `ConceptName` (las tres) | `rules/` | F0 | bajo |
| F6 | El "ya existe" por palabra pelada: tipo valor contra tipo pariente; nombre que choca | `concept-as-primitive` | `rules/`, `project/` | F5 | medio (cambia un mensaje aprobado) |
| F7 | Tipos que ya guardan la parte (parte 5 de D11): se adopta solo si pasa | `concept-as-primitive` | `rules/` | F3, F6 | medio (ruido) |
| F8 | Rúbrica de juicio y cableado de constructores; cadena a `super` solo medida | `parameters-travel-together` | `rules/`, ficha | F0 | medio (juicio, no código) |
| F9 | Partes de D11 que faltan, las baratas | `state-asked-through-queries` | `rules/` | — | bajo |
| F10 | Versión, sondeo, muestra, segundo juez barato, fichas, informe. **Pausa** | las tres | `doc/`, `wiki/plans/`, `pom.xml` | F1–F9 | medio |
| — | (después de la pausa, fuera de este plan) cerco frente a las reglas elegidas y adopción | — | — | decisión | — |

**Orden**: en serie, como está. F1–F4 son de una regla, F5–F7 de otra, F8 de la tercera; F3 y F5 tocan código
compartido y por eso van antes de las fases que dependen de su efecto. Si hay que cortar: F1, F2, F5, F6 son las de
más efecto por línea; F4, F7 y F9 se pueden dejar afuera sin romper F10.

---

## Lo que se verificó en el código (0.39.0)

- `rules/ConceptAsPrimitive` (`RepeatedRule`): lee el tipo existente con `Fitting.named(nombre)`, que busca por
  **nombre de tipo** (`rule` → `Rule`) sin mirar qué guarda ese tipo. De ahí `Rule` para un id de regla. El nombre
  sugerido sale de `SuggestedName.concept` (`ConceptWord.typeName`): el nombre capitalizado, sin chequear que no
  exista ya (del proyecto: `Rule`; de librería: `Path`).
- `rules/ConceptName`: lista cerrada de 19 genéricos, comparación exacta. `value1` no está. La usan las tres reglas
  (`ConceptAsPrimitive.gather`, `Carrier.Part.generic`, `PrimitiveWhereTypeExists.whole`).
- `rules/PrimitiveWhereTypeExists` (`PlacesRule<Loose>`): `gather` junta dos clases de lugar, parámetros de método
  (sin fábricas estáticas del propio tipo) y **campos de cada tipo**; `whole` no distingue entre ellos. La forma (b)
  (`ruleId`) también cuenta campos como lugar. `Loose.mayTake` solo excluye los tipos donde el lugar está anidado y
  los homónimos de librería: un método que hace `new CountedLedger(rule, narrowing)` no está excluido.
- `project/Fitting.holding`: ordena por cantidad de campos, nombre simple y nombre calificado. Con dos tipos de dos
  campos gana el alfabético (`MoveWindow` antes que `TextSize`). `Declared` ya sabe `isRecord()` y trae
  `operations()` con `Operation.accessor()`: el desempate no pide nada nuevo al índice.
- `rules/ParametersTravelTogether` / `Carrier` / `CarrierIndex`: los constructores cuentan cada uno; la raíz de la
  familia del método no se sugiere. No hay ninguna noción de "cableado".
- Copias: en `K/oozx` los 16 constructores del grupo `OpcodeReference, ImmutableOpcodeReference, Register`
  (`Adc`, `Add`…) **pasan el grupo entero a `super(...)`**, igual que `FullScope` / `PartialScope` a `Scope` en
  cerco. La muestra de F12 juzgó la primera "verdadero" y la segunda "discutible": **la misma forma con dos
  juicios**. Es la pregunta abierta 1 y condiciona F8.
- `Toolkit.point(int column, int row)` de chuin es un método de interfaz que devuelve `Point` (no `TextPoint`): el
  ajuste de F2 no lo toca y el verdadero se conserva.
- La tabla de muestra de `doc/reglas/primitive-where-type-exists.md` §5 **no cierra** con su resumen (7 / 3 / 8 de
  18): contando filas salen otros totales según cómo se cuenten los pares de tipos hermanos. F0 la rehace sitio por
  sitio antes de medir nada.
- D11: `StateAskedAcrossMethods` y `StateAskedThroughQueries` son `FoundInPlaceRule`, cuyo `reader(sites, project)`
  devuelve vacío; la lectura se arma en el archivo, sin el proyecto. `HollowAbstraction` es `TypeLineRule` y lee
  solo el índice (firmas): no ve quién llama a los accesores. `TotalVisitor` no sugiere nombre y la tabla de D11
  dice "—" para esa parte: no falta nada.
- No hay un test de métricas que liste los hallazgos de una candidata sobre un proyecto externo: los que hay
  (`ModelProbesMetricTest`, `GrammarVariantsMetricTest`) cuentan sondas. Los dos recorren `Files.walk(root, 5)`
  buscando `src/main/java`, que en cerco alcanza `.claude/worktrees/*` (el error de cuenta que F12 corrigió a mano).

---

## Decisiones (el plan las aplica; las marcadas ⚠ las confirma Fernando en la pausa de F10)

### C1. Todo sigue candidata; ninguna activa cambia

Las tres reglas no están en `RuleCatalog` ni en `HELD_CANDIDATES`. Lo compartido que se toca (`Fitting.holding`,
`ConceptName`) lo usan solo candidatas: cada fase que lo toca lo afirma con un test o con el diff de goldens (ningún
golden de regla activa cambia). Si aparece un uso desde una activa, la fase se detiene y se anota.

### C2. Criterio de aceptación de un ajuste (vale para F1–F8)

Un ajuste se commitea como cambio de la regla solo si, medido con el arnés de F0 sobre los cinco proyectos:

1. **Saca lo que venía a sacar**: cada sitio de la muestra fijada marcado "sale" en esa fase ya no aparece.
2. **No pierde verdaderos sin decirlo**: cada sitio marcado "queda" sigue apareciendo, con la misma clave. Un
   verdadero que el ajuste pierde **a sabiendas** va declarado en la fase, con nombre, antes de escribir código.
3. **Lo que sale fuera de la muestra también es ruido**: de las líneas que el `diff` pierde y que no son de la
   muestra, se juzgan hasta 10 (las primeras del diff ordenado, sin elegir); 8 de 10 tienen que ser falsas o
   discutibles. Con 3 verdaderos perdidos se corta (muestreo secuencial, análisis §5.6).
4. **El diff es el declarado**: solo pierde líneas, o solo cambia lecturas, según diga la fase.

Si no pasa: se revierte el código de producción, **se dejan los tests que documentan el intento** solo si siguen
verdes sin el cambio (si no, se van con él), y el cierre de fase dice qué se midió y por qué no quedó.

### C3. La medición es por hallazgo, no por cuenta

Cada fase guarda la lista de hallazgos de las tres reglas, por proyecto, antes y después. La cuenta sale de la
lista. Los archivos van a `K/calibracion/<fase>/<proyecto>/<regla>.txt` (durables; el scratchpad se puede limpiar).

### C4. La precisión final se mide sobre sitios **nuevos** ⚠

Ajustar contra una muestra y volver a juzgar esa misma muestra es circular. En F10 la muestra vieja se usa como
**regresión** (qué pasó con cada sitio) y la precisión que se informa contra el 8 de 10 sale de **sitios que nunca
se juzgaron**, elegidos sin mirar (los que da `-Dcerco.sample=10` y, donde no alcance, uno de cada k de la lista
ordenada, salteando los ya juzgados). Se informan las dos cifras por separado.

### C5. Mensajes aprobados que cambian

Los mensajes del §3 del informe de F12 están aprobados "tal como están". Cualquier fase que cambie
`G/messages/<id>.txt` lo declara y F10 junta en el informe **el antes y el después** de cada uno, para que Fernando
lo apruebe de nuevo. Se esperan cambios en `primitive-where-type-exists` (F1: la ficha deja de decir "fields" /
"keep") y en `concept-as-primitive` (F6, y F7 si queda).

### C6. Claves

No cambia ninguna clave (D3 del paso 2). Los ajustes sacan hallazgos o cambian lecturas.

### C7. Segundo juez (análisis §5.6): qué entra y qué no ⚠

- **Qodana / IntelliJ como oráculo: fuera.** No hay inspección equivalente para ninguna de las tres (las de §5.6
  son `FeatureEnvy`, `MethodMayBeStatic`, `ClassReferencesSubclass`, `InstanceofChain`: despacho y envidia, no
  conceptos como primitivos ni grupos de parámetros), y correrlo pide Docker y más memoria de la que hay.
- **Verdad escrita de chuin y guia: fuera como recall.** F12 ya lo intentó: la copia de chuin no trae las
  correcciones con ids y las 13 reglas de guia son prohibiciones que guia cumple. No se repite.
- **Verdad conocida barata: entra.** Dos listas que ya existen y no piden juicio nuevo: (i) las deudas que el plan
  del paso 2 daba por reconocidas en cerco (`String rule`, `ruleId` con `Rule`; `CompilationUnit unit, ParsedFile
  file, List<Site> sites`): F10 dice si cada regla las sigue marcando y con qué lectura; (ii) los sitios que la
  muestra de F12 juzgó falsos: recall negativo, tienen que haber salido.
- **Juez ciego automático: entra, es barato** (un subagente, sin Maven). Recibe el código del sitio y una rúbrica
  fija, **sin** el mensaje de cerco ni el nombre de la regla, y contesta verdadero / discutible / falso. Fernando
  ve solo los desacuerdos. Límite sabido (§5.6): sirve para descartar, no para aprobar solo. Es la pregunta
  abierta 4: se puede sacar sin tocar el resto de F10.

### C8. D11: qué se completa y qué no

- `total-visitor` sin nombre sugerido: **no falta** (D11 dice "—": el modelo existe). Se corrige la frase del
  informe en la ficha, sin código.
- `state-asked-*` no nombra la familia existente del tipo del campo: **se hace solo en la candidata**
  `state-asked-through-queries` (F9), con corte si deja de ser barato. La activa `state-asked-across-methods` corre
  en el hook con un mensaje aprobado: no se toca acá (pregunta abierta 5).
- `hollow-abstraction` no nombra al miembro de afuera que lee los accesores: **fuera, no es barato**. Pide juntar
  llamadas a `isPaid()` en todo el proyecto sin resolución de tipos (un nombre de accesor no dice de quién es), en
  una regla que hoy lee solo el índice y que dio 0 verdaderos en su muestra. Queda anotado en su ficha.

---

## F0 — Arnés de medición, línea de base y muestra fijada

**Objetivo**: poder decir, para cada ajuste, qué hallazgos salieron y cuáles quedaron, en los cinco proyectos, con
una sola corrida de Maven. Sin código de producción.

**Archivos**: `T/golden/CalibrationMetricTest.java` (nuevo, `@Tag("metrics")`),
`wiki/plans/cerco-gramatica-calibracion-muestra.md` (nuevo), `doc/reglas/primitive-where-type-exists.md` (§5: la
cuenta).

**Pasos**:
1. Copias. Verificar que `S/chuin` y `S/guia` existen y son las de F12 (si tienen `.git`, `rev-parse HEAD` da
   `9c8012f` y `a2408ac`; si no, `diff -rq` contra `K/chuin` y `K/guia` sin diferencias en `src/`). Si el scratchpad
   se limpió, usar `K/chuin` y `K/guia`. oozx: `K/oozx` (`0d03449ad`); si falta, rehacerla con
   `git archive 0d03449ad` desde el repositorio de oozx hacia un directorio vacío bajo `S/` (`git archive` solo lee
   el repositorio). En las copias no se corre nada que no sea `survey` (F10).
2. `CalibrationMetricTest`: para cerco y para cada directorio de `-Dcerco.variants=dir,dir`, arma el proyecto con
   las fuentes de `src/main/java` y pasa las tres reglas por `WholeProjectTrial`. Escribe, por proyecto y regla, un
   archivo de texto con una línea por hallazgo, ordenadas: `clave <TAB> detalle <TAB> lectura`. Directorio de salida
   por `-Dcerco.calibration.out=`. No afirma nada. Al buscar `src/main/java` **saltea los directorios ocultos**
   (`.claude/worktrees`, `.git`): es el error de cuenta de F8–F10. oozx entra como dos proyectos,
   `K/oozx/emulator` y `K/oozx/machine`. Un proyecto por vez dentro de la misma JVM, sin retener el anterior.
   Comando único de medición, que cada fase repite:
   `mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups= -Dtest=CalibrationMetricTest
   -Dcerco.variants=S/chuin,S/guia,K/oozx/emulator,K/oozx/machine -Dcerco.calibration.out=K/calibracion/<fase>`
3. Línea de base en `K/calibracion/f0/`. Las cuentas tienen que dar las del sondeo de F12:

   | regla | cerco | chuin | guia | oozx emulator | oozx machine |
   |---|---|---|---|---|---|
   | `concept-as-primitive` | 109 | 45 | 35 | 225 | 246 |
   | `parameters-travel-together` | 3 | 0 | 9 | 66 | 11 |
   | `primitive-where-type-exists` | 51 | 48 | 41 | 68 | 82 |

   La de cerco puede diferir por lo que entró después de 0.38.0 (F13, F14): la diferencia se explica hallazgo por
   hallazgo en el cierre de fase. En los otros cuatro tiene que ser exacta; si no lo es, el arnés no mide lo mismo
   que `survey` y se arregla antes de seguir.
4. **Muestra fijada** (`cerco-gramatica-calibracion-muestra.md`): una fila por sitio de las tres muestras de F12
   (10 de `concept-as-primitive`; los 12 grupos de `parameters-travel-together` con sus sitios; los de
   `primitive-where-type-exists`), con: la clave tal como sale en la línea de base, el juicio de F12, si el tipo
   sugerido era correcto, y **qué se espera de cada fase** ("queda", "sale en F1", "cambia la lectura en F6").
   Además, por sitio de `concept-as-primitive`, cuántas operaciones informa el detalle (aritmética, comparación,
   concatenación): sirve a la pregunta abierta 6 sin costo.
5. Rehacer la cuenta de `primitive-where-type-exists` §5 sitio por sitio (cada tipo de un par de hermanos es un
   sitio) y corregir el resumen de la ficha y la cifra de este plan. Solo aritmética: no se cambia ningún juicio.

**Aceptación**: el test de métricas corre y deja 15 archivos; cuentas iguales a la tabla (o diferencia de cerco
explicada); muestra fijada completa, sin sitio sin clave; ficha con la cuenta corregida; suite verde.

**Commit**: `test: arnés de medición y muestra fijada de la calibración`

---

## F1 — `primitive-where-type-exists`: fuera la forma (a) sobre campos

**Objetivo**: dos tipos hermanos que comparten colaboradores no son "las partes" uno del otro. Es la fuente de casi
todos los falsos de la muestra.

**Archivos**: `rules/PrimitiveWhereTypeExists.java`, `rules/Loose.java` (si hace falta distinguir el lugar),
`T/rules/CalibratedCandidatesTest.java` (nuevo: los tests de esta vuelta; `ModelCandidatesTest` ya tiene 349
líneas), `T/rules/ModelCandidatesTest.java`, goldens, ficha.

**Alcance**: sale la forma **(a)** sobre campos. La forma **(b)** (`String ruleId` como campo) **sigue contando
campos**: ningún falso de la muestra viene de ahí.

**Pasos (TDD)**:
1. Tests de lo que sale, uno por par de la muestra, reducidos a su forma: dos clases con los mismos dos campos de
   tipo del proyecto (chuin `ChooseFromOpenList` ↔ `ClickFocused`; guia `KeyedGrove` ↔ `KeyedRoster`, `Word` ↔
   `Plain`, `Unshown` ↔ `OfferedAction`; cerco `Evidence` ↔ `FormCheck`) → ningún hallazgo.
2. **Verdadero que se pierde a sabiendas**: chuin `MoveWindow` (campos `columns, rows`, partes de `TextSize`). Test
   que lo fija como "ya no es hallazgo", con el nombre del sitio en el nombre del test.
3. Tests de lo que queda: `Toolkit.area(int column, int row, int columns, int rows)`, `Toolkit.point(int column,
   int row)` (método de interfaz), `Screen.write(int column, int row, String)`, `Text.add(String text, Ink ink)` →
   siguen dando un hallazgo con el mismo tipo. `String ruleId` en un parámetro y en un campo → sigue siendo (b).
4. `ModelCandidatesTest.adjacentFieldsCountAndTheTypeItselfItsNestedConstructorsAndFactoriesDoNot` cambia: se
   parte en el caso de campos (ahora cero) y el resto, sin perder ninguna de sus afirmaciones.
5. `RuleCard`, Javadoc y `Hypothesis` dejan de decir "fields" y "keep" para la forma (a).
6. Medir (comando de F0, salida `K/calibracion/f1/`) y `diff` contra `f0`.

**Aceptación**: C2. El diff de `primitive-where-type-exists` **solo pierde líneas** y todas son de lugares que son
un tipo (no un método); las otras dos reglas, sin diff. Goldens: `G/rule-cards.txt` y
`G/messages/primitive-where-type-exists.txt` cambian en el texto de la ficha (C5); los de hallazgos y
`G/reports/survey-corpus.txt` solo pierden líneas de esta regla, con las cuentas de módulo reescritas; se lista
cuántas. Suite verde.

**Commit**: `fix: primitive-where-type-exists ya no toma campos como partes de otro tipo`

## F2 — `primitive-where-type-exists`: fuera los métodos que construyen el tipo

**Objetivo**: el método donde las partes se vuelven el todo no puede "recibir el todo". Generaliza la exclusión de
fábricas, que hoy solo ve estáticos que devuelven su propio tipo.

**Definición**: un método **construye** el tipo `T` cuando devuelve `T` o cuando su cuerpo tiene `new T(...)`. Para
ese método, `T` no es un tipo que el lugar pueda tomar (como hoy no lo es el tipo donde está anidado), y si `T`
guarda una corrida de sus parámetros, la forma (a) **no informa nada** para ese método (corregido en F2: informar
otro tipo que guardara las partes cambiaba 4 lugares a tipos peores). Un método que construye un tipo ajeno a sus
partes sigue informando el que las guarda.

**Archivos**: `rules/PrimitiveWhereTypeExists.java`, `rules/Loose.java` (los tipos que el lugar construye, junto
a `owners`), `T/rules/CalibratedCandidatesTest.java`, goldens, ficha.

**Pasos (TDD)**:
1. Antes de escribir: leer `BaselineStore.counted(String rule, Narrowing)` en cerco y anotar cuál de las dos
   formas es (devuelve `CountedLedger` / hace `new CountedLedger`).
2. Test de lo que sale: un método de **otro** tipo que arma el tipo con esas partes (la forma de
   `BaselineStore.counted` → `CountedLedger`) → ningún hallazgo. Las dos formas de la definición, una afirmación
   cada una.
3. Tests de lo que queda: `Toolkit.point(int column, int row)` (interfaz, devuelve `Point`, las partes son de
   `TextPoint`) sigue; `Screen.write(int column, int row, String)` sigue; un método que construye **otro** tipo
   sigue informando el tipo que guarda las partes.
4. Las fábricas estáticas del propio tipo siguen afuera (el test existente no cambia).
5. Medir (`K/calibracion/f2/`) y `diff` contra `f1`.

**Aceptación**: C2. El diff solo pierde líneas de esta regla; cada línea perdida es de un método que cumple la
definición (se revisan todas si son 20 o menos; si no, las 10 de C2-3). Goldens de hallazgos: solo pierden. Suite
verde.

**Commit**: `fix: primitive-where-type-exists deja afuera al método que construye el tipo`

## F3 — `Fitting.holding`: récord primero, después tipo sin operaciones

**Objetivo**: entre dos tipos que guardan las mismas partes con la misma cantidad de campos, el que es un valor
(`TextSize`) gana al que hace algo con ellas (`MoveWindow`). Hoy decide el alfabeto.

**Orden nuevo** (D7 del paso 2, con dos escalones agregados antes del nombre): menos campos de más → **récord** →
**tipo cuyas operaciones heredables son todas accesores o no tiene** → nombre simple → nombre calificado. Sigue
siendo determinista.

**Archivos**: `project/Fitting.java`, `T/project/FittingTest.java`, `T/rules/CalibratedCandidatesTest.java`,
goldens (solo si algún caso del corpus cambia de tipo sugerido).

**Pasos (TDD)**:
1. `FittingTest`: `class MoveWindow { int columns; int rows; void run() {} }` y `record TextSize(int columns, int
   rows)` → `TextSize` primero. Una clase sin operaciones gana a una con operaciones y pierde con un récord. Los
   tests existentes de orden no cambian (el exacto sigue antes que el de nueve campos; el orden de tres sigue fijo).
2. Test de regla, la forma de chuin `Toolkit.screen(int columns, int rows)`: el hallazgo nombra `TextSize`.
3. Test de que `parameters-travel-together` (`aTypeThatAlreadyHoldsThemIsNamed`) sigue nombrando `Cell`.
4. Afirmar C1: los únicos que llaman a `Fitting.holding` son las dos candidatas (y F7 después).
5. Medir (`K/calibracion/f3/`) y `diff` contra `f2`.

**Aceptación**: el diff **no pierde ni gana hallazgos**: cambian lecturas y, en `primitive-where-type-exists`, la
clave cuando cambia el tipo sugerido (la clave lleva el tipo existente: se cuenta como par "sale / entra" del mismo
lugar y se lista). Se juzgan hasta 10 cambios de tipo sugerido: 8 de 10 tienen que ser mejores o iguales. El sitio
`Toolkit.screen` pasa a sugerir `TextSize`. Suite verde.

**Commit**: `fix: entre tipos que guardan las mismas partes gana el récord`

## F4 — `primitive-where-type-exists`: cobertura de la corrida (variante medida)

**Objetivo**: decidir con números la pregunta que la ficha dejó abierta: si dos parámetros que son 2 campos de un
tipo de 5 son "sus partes". Sitios de la muestra en juego: `Desktop.bind(Key key, Runnable command)` →
`TextStatusItem` (discutible), `Template.text(String id, String ruleId)` → `OwedLedger.Entry` (discutible), y los
de la ficha §3 (`Decision decision, Project project` → `At`; `Register flag, Register r, Memory memory` →
`DefaultInstructionFactory`).

**Archivos**: `T/golden/CalibrationMetricTest.java` (o una clase hermana de variantes), y recién después, si pasa,
`rules/PrimitiveWhereTypeExists.java` y tests.

**Pasos**:
1. Medir sin tocar la regla, sobre los hallazgos de la forma (a) que quedan después de F3, tres variantes: (v1) la
   corrida cubre **todos** los campos del tipo; (v2) todos menos uno; (v3) el tipo es un récord o no tiene
   operaciones que no sean accesores. Por variante y proyecto: cuántos quedan, y qué pasa con cada sitio de la
   muestra fijada.
2. Elegir **como mucho una** variante: la que saca más discutibles y falsos sin perder ningún "queda" de la
   muestra. Si ninguna cumple C2, la fase termina acá: se escribe la tabla en la ficha y no hay cambio de regla.
3. Si una cumple: TDD como en F1 (test de cada sitio que sale y de cada verdadero que queda: `Toolkit.area`,
   `Toolkit.point`, `Screen.write`, `Text.add`), cambio mínimo, medir (`K/calibracion/f4/`).

**Aceptación**: tabla de variantes escrita en la ficha; si hay cambio de regla, C2 completo y goldens que solo
pierden; si no lo hay, ningún archivo de producción tocado. Suite verde.

**Commit**: `test: variantes de cobertura de primitive-where-type-exists` y, si corresponde,
`fix: primitive-where-type-exists pide <la variante elegida>`

---

## F5 — `ConceptName`: los nombres numerados son genéricos

**Objetivo**: `value1`, `value2` son `value` con un número: no nombran un concepto. En oozx `emulator` son 51 de
los 225 hallazgos de `concept-as-primitive`.

**Definición**: un nombre es genérico si lo es **sin sus dígitos finales**. `address1` no lo es (`address` no está
en la lista). No se juntan conceptos por raíz (`address1` y `address2` siguen siendo dos nombres): eso es la salida
"renombrar", que sigue abierta (D10 del paso 2).

**Archivos**: `rules/ConceptName.java`, `T/rules/AstVocabularyTest.java` (el test que fija la lista),
`T/rules/CalibratedCandidatesTest.java`.

**Pasos (TDD)**:
1. `ConceptName`: `value1`, `text2`, `x1` genéricos; `address1`, `port2`, `row` no.
2. `concept-as-primitive`: `int value1` en 4 firmas de 3 tipos → nada; `int address1` → hallazgos.
3. `parameters-travel-together`, lo que **no** se puede perder (verdaderos de la muestra de oozx): el grupo
   `Register, int value1, int value2` sigue (hay un tipo del proyecto); `int carry, int value1, int value2` sigue
   (`carry` no es genérico). Un grupo de solo `value1, value2, x` deja de serlo.
4. `primitive-where-type-exists`: una corrida `int value1, int value2` con un tipo que tiene esos campos deja de
   ser hallazgo (todos genéricos); `int column, int row` sigue.
5. Medir (`K/calibracion/f5/`) y `diff` contra la fase anterior, **las tres reglas**.

**Aceptación**: C2. En `concept-as-primitive` el diff solo pierde líneas y todas tienen un nombre con dígito final
y raíz genérica. En las otras dos se lista cada línea perdida; ningún grupo verdadero de la muestra de oozx sale.
Goldens de hallazgos: solo pierden (si el corpus tiene alguno). Suite verde.

**Commit**: `fix: un nombre genérico con un número sigue siendo genérico`

## F6 — `concept-as-primitive`: el tipo que "ya existe" y el nombre que choca

**Objetivo**: que el mensaje no mande a usar el tipo equivocado. Hoy, si hay un tipo con el nombre del concepto,
dice "`Rule` already exists: take it there", aunque `String rule` sea el **id** de una regla. Tres de los cinco
discutibles de la muestra son esto: el concepto es verdadero y la sugerencia no.

**Definición** (sobre firmas del índice, nunca cuerpos, D7):
- **Tipo valor**: el tipo con el nombre del concepto guarda **un solo campo, del tipo del primitivo**
  (`record Chord(String text)`). La lectura queda como hoy: "already exists: take it there".
- **Tipo pariente**: existe pero es más que ese primitivo (`Rule` con `id()`, `card()`…). La lectura **no** dice
  que el tipo es el concepto: nombra al tipo con su firma, dice que el primitivo es una parte suya, y da las dos
  transformaciones (tomar el tipo entero donde se usa más que esa parte; darle a la parte su tipo). Nombre
  sugerido: `<Tipo><Parte>` (`RuleId`) **solo si** el tipo tiene exactamente un campo o una consulta sin argumentos
  del tipo del primitivo cuyo nombre es uno de los sufijos de `ConceptWord` (`id`, `name`, `key`, `code`, `type`,
  `path`, `size`); si no, no se sugiere nombre (D11-5: no se inventa).
- **Nombre que choca con librería**: si ningún tipo del proyecto lleva el nombre y algún archivo que lleva el
  concepto importa un tipo de librería con ese nombre simple (`java.nio.file.Path` para `String path`), el nombre
  no se sugiere y la lectura lo dice.

**Archivos**: `rules/ConceptAsPrimitive.java`, `project/Fitting.java` (distinguir valor de pariente; `named` no
cambia para `primitive-where-type-exists`), `rules/SuggestedName.java`, `T/rules/CalibratedCandidatesTest.java`,
`T/project/FittingTest.java`, `T/golden/ModelMessagesGoldenTest.java`, goldens, ficha.

**Pasos (TDD)**:
1. La forma de cerco: `interface Rule { String id(); RuleCard card(); }` y `String rule` en 5 firmas de 3 tipos →
   la lectura no contiene "already exists: take it there", nombra `Rule` con su firma y sugiere `RuleId` marcado
   como sugerencia. Con dos consultas `String` de sufijo (`id()`, `name()`): sin nombre sugerido.
2. Tipo valor: `record Chord(String text)` y `String chord` → lectura como hoy.
3. Sin tipo: `String chord` → `Chord` (a suggested name), como hoy (verdadero de guia que no cambia).
4. Librería: `String path` con `import java.nio.file.Path` en un archivo que lo lleva → no sugiere `Path`.
5. Lo que no cambia: la cantidad de hallazgos y sus claves; `primitive-where-type-exists` sigue ganando el nombre
   con sufijo (`whenTheTypeExistsASuffixedNameIsTheSecondRulesAndNotTheFirsts` intacto).
6. `ModelMessagesGoldenTest`: el fixture tiene `Rule(String id, int weight)`, que pasa a ser **pariente**: el golden
   `G/messages/concept-as-primitive.txt` cambia (C5). El test acompañante sigue afirmando las cinco partes.
7. Medir (`K/calibracion/f6/`) y `diff`.

**Aceptación**: el diff de `concept-as-primitive` tiene **las mismas claves** que antes; solo cambia la tercera
columna (lectura). Los tres sitios de cerco de la muestra (`BaselineStore.enlists`, `CeilingLedger`,
`Exemption.covers`) ya no dicen que tomen `Rule`. Se cuentan, por proyecto, cuántas lecturas eran "already exists"
y cuántas quedan como valor / pariente / sin tipo, y se juzgan hasta 10 parientes: en 8 de 10 la lectura nueva
tiene que ser correcta. Goldens: `G/messages/concept-as-primitive.txt` y las lecturas de la regla donde se
impriman; `G/rule-cards.txt` solo si se agrega una hipótesis. Suite verde.

**Commit**: `fix: concept-as-primitive no manda a tomar un tipo que solo comparte el nombre`

## F7 — `concept-as-primitive`: los tipos que ya guardan esa parte (se adopta solo si pasa)

**Objetivo**: cuando ningún tipo lleva el nombre, mostrar el que ya guarda una parte con ese nombre y ese tipo. En
chuin `int columns` sugiere `Columns` y el concepto es el tamaño: `TextSize(int columns, int rows)` existe.

**Definición**: `Fitting.holding({nombre})` filtrado por tipo de campo igual al del primitivo, en el orden de F3,
como mucho 3, excluido el tipo donde está la firma. Va en la lectura como parte 5 ("`TextSize(int columns, int
rows)` already keeps a `columns`"), al lado del nombre sugerido, no en su lugar.

**Archivos**: `rules/ConceptAsPrimitive.java`, `T/rules/CalibratedCandidatesTest.java`, goldens.

**Pasos (TDD)**:
1. La forma de chuin: `record TextSize(int columns, int rows)` e `int columns` en 4 firmas de 3 tipos → la lectura
   nombra `TextSize` con su firma.
2. Un campo del mismo nombre y otro tipo (`String columns`) no cuenta. Sin ningún tipo que la guarde, la lectura
   queda como en F6.
3. Medir (`K/calibracion/f7/`) y `diff`: solo lecturas.
4. **Juicio**: de los conceptos a los que ahora se les muestra un tipo, se toman hasta 10 (los de la muestra fijada
   primero, después en orden) y se dice si el primer tipo mostrado es el del concepto.

**Aceptación**: mismas claves; el sitio de chuin muestra `TextSize`; **8 de 10 tipos mostrados correctos**. Si no
llega (ruido previsible: un récord cualquiera con un campo `String rule`), se revierte según C2 y la ficha anota la
cifra. Suite verde.

**Commit**: `feature: concept-as-primitive nombra el tipo que ya guarda esa parte` (o ninguno, y el cierre de fase
lo dice)

---

## F8 — `parameters-travel-together`: rúbrica y cableado

**Objetivo**: la muestra da 8 de 12 grupos, sin ningún falso: los 4 que faltan son discutibles, y dos de ellos son
la misma forma que un verdadero. Antes que código, esta regla necesita un criterio de juicio escrito.

| grupo discutible | forma | qué se hace |
|---|---|---|
| cerco, cadena de `Scope` (3 constructores) | subclases que pasan el grupo entero a `super(...)`; igual que los 16 de `Adc`/`Add` de oozx, juzgados verdaderos | rúbrica (paso 1); variante solo medida (paso 4) |
| oozx `machine`, `ContendedWiring(MemoryBus, Ula, Display, SpectrumZ80Clock)` | constructores que reciben colaboradores | ajuste "cableado" (pasos 2–3) |
| oozx `emulator`, `CachedInstructionFetcher(State, OpcodeConditions, InstructionFactory, boolean)` | configuración de una familia de fetchers | queda; se rejuzga con la rúbrica |
| oozx `machine`, `Scaler.scale(BufferedImage, int, int, ScreenContext)` | firma de un rol | queda; se rejuzga con la rúbrica |

**Archivos**: `doc/reglas/parameters-travel-together.md` (rúbrica), `rules/ParametersTravelTogether.java`,
`rules/CarrierIndex.java` o `rules/Carrier.java`, `T/rules/CalibratedCandidatesTest.java`,
`T/golden/CalibrationMetricTest.java` (variante), goldens.

**Pasos**:
1. **Rúbrica** en la ficha, tres preguntas que se contestan mirando el código, sin el mensaje: (i) ¿las partes se
   usan juntas en los cuerpos, o cada una va a un lugar distinto?; (ii) ¿un tipo con esas partes tendría alguna
   operación propia?; (iii) ¿la misma forma en otro proyecto se juzgó igual? **Misma forma, mismo juicio**: con la
   recomendación de la pregunta abierta 1 (los constructores de una familia cuentan, como dice r6), la cadena de
   `Scope` se rejuzga con la misma vara que la de `Adc`. El rejuicio de los 12 grupos va en la ficha, al lado del
   de F12, sin borrar el anterior.
2. **Cableado** (TDD). Definición: un grupo cuyas partes son **todas** de tipos del proyecto y que llevan **solo
   constructores** de tipos que **no** son de una misma familia no es un concepto: son colaboradores que se
   inyectan. Test de lo que sale: la forma de `ContendedWiring` (tres constructores de tipos sin relación que
   reciben los mismos tres colaboradores) → nada.
3. Tests de lo que queda, uno por verdadero de la muestra: 16 constructores de una familia con tres partes de tipo
   del proyecto (`Adc`) → siguen; constructores de una familia de instrucciones de bloque (`Cpd`) → siguen; un
   grupo con un primitivo entre colaboradores (guia: `GroupView, Life, Lifetime, Name, Nodes, Patch, String where`;
   oozx `BIT`: `OpcodeReference, Register, int n`) → sigue; un grupo de colaboradores que también llevan **métodos**
   → sigue; `String iconFile, String text, String tooltip` y `Instant at, String key, String work` → siguen.
4. **Variante solo medida** (sin cambio de regla): la cadena de constructores que pasa el grupo entero a
   `super(...)` cuenta una vez, en la raíz. Por proyecto: qué grupos saldrían. Es el número que Fernando necesita
   para contestar la pregunta 1 en el otro sentido; se sabe de antemano que se llevaría los 16 de `Adc`.
5. Antes de escribir el paso 2: mirar en `K/oozx` quiénes llevan `MemoryBus, SpectrumZ80Clock, Ula`. Si entre ellos
   hay métodos o los tipos son de una familia, la definición no saca el sitio: la fase lo anota y **no** se estira
   la definición para que lo saque.
6. Medir (`K/calibracion/f8/`) y `diff`.

**Aceptación**: rúbrica y rejuicio escritos; C2 para el cableado (el diff solo pierde líneas, todas de grupos de
puros colaboradores en constructores de tipos sin familia común; ningún grupo verdadero de la muestra sale); tabla
de la variante del paso 4 en la ficha. Goldens: solo pierden, si pierden. Suite verde.

**Commit**: `fix: parameters-travel-together deja afuera el cableado de constructores` y
`docs: rúbrica de juicio de parameters-travel-together`

---

## F9 — Partes de D11 que faltan (solo las baratas, C8)

**Objetivo**: que `state-asked-through-queries` (candidata) diga, cuando el campo que se pregunta **ya es de una
familia del proyecto**, cuál es: el modelo que falta puede existir.

**Archivos**: `rules/StateAskedThroughQueries.java`, `T/rules/StateAskedExitsTest.java` (o
`CalibratedCandidatesTest`), `T/golden/ModelMessagesGoldenTest.java`, `G/messages/state-asked-through-queries.txt`
solo si el fixture trae familia (se prefiere **no** cambiar el fixture: el caso nuevo se afirma en un test de
regla), fichas de `state-asked-through-queries`, `total-visitor` y `hollow-abstraction`.

**Pasos (TDD)**:
1. Test: una clase con un campo `Status status` donde `Status` es una interfaz del proyecto con 2 o más
   implementaciones, preguntada en 3 métodos → la lectura agrega la familia con su firma (`Suggestion`), y no
   sugiere un nombre nuevo. Con un campo `boolean` o un enum sin subtipos, la lectura queda como hoy.
2. Implementar por el gancho que ya existe (`reader(sites, project)` de `SiteRule`) o el equivalente más chico.
   **Corte**: si pide cambiar `FoundInPlaceRule`, `SiteRule` o el camino de `quick`, o si toca la activa
   `state-asked-across-methods`, la fase se detiene, no se commitea código y la ficha anota por qué no era barato.
3. Fichas, sin código: `total-visitor` (la parte 2 de D11 no aplica: "—"); `hollow-abstraction` (por qué no nombra
   al lector, C8).

**Aceptación**: el golden de `state-asked-across-methods` y todos los de reglas activas **sin cambio**; el test
nuevo verde; fichas actualizadas. Suite verde.

**Commit**: `feature: state-asked-through-queries nombra la familia que el campo ya tiene` y
`docs: partes de D11 que no se completan y por qué`

---

## F10 — Versión, sondeo, muestra, fichas e informe. Pausa

**Pasos**:
1. Versión **0.40.0** (pregunta abierta 3): `pom.xml`, `README.md` (snippet), `doc/CERCO.md` donde nombre la
   versión. La cuenta de activas y candidatas no cambia (58 / 17). `mvn -q install`, una vez. Sin push.
2. Sondeo formal, **una corrida por vez**: en cerco; después dentro de `S/chuin`; después dentro de `S/guia`
   (`mvn com.github.fpetrola:cerco:0.40.0:survey -Dcerco.sample=10`). Salidas en
   `K/survey-calibracion-<proyecto>.txt`. oozx no tiene corrida de Maven: se mide con el arnés de F0
   (`K/calibracion/f10/`), que además tiene que coincidir con el `survey` en los otros tres proyectos.
3. Tabla antes / después por regla y proyecto (F12 contra F10), y por fase cuántos hallazgos salieron (de
   `K/calibracion/`).
4. **Regresión**: la muestra fijada de F0, sitio por sitio: salió / queda / cambió la lectura, y si eso era lo
   esperado.
5. **Muestra nueva** (C4): hasta 10 sitios por regla que nunca se juzgaron (`parameters-travel-together`: por
   grupo, con la rúbrica de F8), repartidos entre los cinco proyectos; se puede parar en 5 de 5 o en 3 falsos.
   Para cada uno: lo que dice cerco, juicio, y si el tipo o el nombre sugerido es el correcto.
6. **Segundo juez barato** (C7): el juez ciego sobre la muestra nueva; la lista de deudas reconocidas de cerco; los
   falsos de F12 como recall negativo. En el informe: acuerdos, y cada desacuerdo con los dos juicios.
7. Fichas de las tres reglas: definición al día, sondeo nuevo, las dos muestras, salidas abiertas (siguen:
   "renombrar" los primitivos; "construir y desarmar").
8. `wiki/plans/cerco-gramatica-calibracion-f10-resultados.md`: por regla, hallazgos antes y después, precisión
   sobre la muestra nueva (la cifra que vale contra el 8 de 10) y regresión, deuda en cerco, ajustes que quedaron y
   los que se revirtieron, mensajes que cambiaron con su antes y después (C5), propuesta (adoptar / seguir
   candidata / descartar) y tamaño de la etapa siguiente.

**Aceptación**: versión instalada; tres fichas completas; informe escrito; mensajes cambiados listados; suite
verde; `git status` limpio y nada empujado.

**Commits**: `chore: cerco 0.40.0, candidatas de conceptos recalibradas` y
`docs: segundo sondeo de las candidatas de conceptos`

**Pausa obligatoria.** Fernando decide regla por regla (adoptar, seguir candidata, descartar), aprueba o corrige los
mensajes que cambiaron, y contesta las decisiones ⚠ (C4, C7) y las preguntas abiertas.

---

## Después de la pausa (fuera de este plan; solo el esquema)

Igual que la etapa B del paso 2 (F13–F14 de `cerco-gramatica-paso2-plan.md`), y solo para las reglas que Fernando
elija: (1) cerco arregla primero lo que el mensaje resuelve barato (`String rule` y `ruleId` con `Rule`, que miden
si el mensaje sirve) y congela el resto en `selfcheck/frozen.txt` en el commit de adopción; lo que se decida dejar
lo firma Fernando; (2) la regla pasa a `RuleCatalog.fromTheModel()`, sale de `CandidateCatalog`, versión
siguiente. Con D2 (un hallazgo por firma) la deuda de cerco es grande (109 y 51 en F12): ese tamaño se informa en
F10 y es parte de la decisión. Se planifica aparte, con las cifras de F10.

---

## Riesgos

| Riesgo | Prob. | Impacto | Mitigación |
|---|---|---|---|
| Sobreajuste: los ajustes se diseñan contra la muestra que después los juzga | alta | alto | C4: la precisión se informa sobre sitios nuevos; la muestra vieja es regresión. C2-3: lo que sale fuera de la muestra también se juzga |
| Un solo juez, el mismo agente que ajusta | alta | medio | Rúbrica escrita (F8), juez ciego (C7), Fernando ve los desacuerdos y los discutibles |
| La misma forma juzgada distinto en dos proyectos (`Scope` / `Adc`) | cierta | medio | Pregunta abierta 1; "misma forma, mismo juicio"; la variante contraria queda medida |
| F1 pierde un verdadero (`MoveWindow` → `TextSize`) | cierta | bajo | Declarado antes de escribir; el informe lo cuenta; alternativa en la pregunta abierta 2 |
| Cambiar `Fitting.holding` o `ConceptName` mueve otra regla | media | medio | C1; F3 y F5 miden las tres reglas y listan cada línea que cambia |
| Un mensaje aprobado cambia sin que Fernando lo vea | media | alto | C5: antes y después en el informe; queen-of-hearts revisa el diff de `G/messages/` contra lo declarado |
| Regenerar goldens tapa un cambio no querido | media | alto | Cada fase dice "solo pierde" o "solo lecturas"; el diff por hallazgo del arnés es la segunda mirada |
| El arnés no mide lo mismo que `survey` | media | medio | F0 exige las cuentas de F12 en cuatro proyectos; F10 las cruza otra vez |
| F7 agrega ruido (tipos que guardan un campo del mismo nombre por casualidad) | media | medio | Criterio de 8 de 10 y reversión; va al lado del nombre sugerido, no lo reemplaza |
| La definición de "cableado" no saca el sitio de la muestra | media | bajo | F8 paso 5: se anota, no se estira la definición |
| El scratchpad se limpia entre sesiones | media | bajo | Salidas en `K/`; copias de respaldo en `K/chuin`, `K/guia`, `K/oozx` |
| Dos Maven a la vez con 6 GB; oozx parseado junto con otro proyecto | media | alto | Regla del encabezado; el arnés procesa un proyecto por vez |
| Llegar al 8 de 10 sacando hallazgos hasta que la regla no encuentra nada | baja | alto | El informe da la cuenta antes y después y las deudas reconocidas de cerco que la regla sigue marcando (C7) |

## Preguntas abiertas (con recomendación)

1. **Cadena de constructores que pasa el grupo a `super(...)`**: ¿es deuda? F12 dijo que sí en oozx (`Adc`, 16
   constructores) y "discutible" en cerco (`Scope`, 3). *Recomendado*: mantener r6 (cuentan) y juzgar las dos igual;
   F8 mide igual cuánto saldría si se decide lo contrario, y cambiarlo después es una fase chica.
2. **Campos en `primitive-where-type-exists`**: sacar la forma entera (lo decidido) pierde `MoveWindow` →
   `TextSize`. La alternativa es dejarla solo cuando el tipo es un récord que la corrida cubre entera. *Recomendado*:
   sacarla; F4 mide la variante de cobertura y, si da bien para parámetros, se puede reabrir para campos con ese
   número.
3. **Versión para el sondeo final**: `survey` formal pide instalar. *Recomendado*: 0.40.0, como se hizo con 0.38.0
   (reinstalar 0.39.0 con otras candidatas confunde las corridas ya hechas). Sin push.
4. **Juez ciego automático** en F10 (C7). *Recomendado*: sí; cuesta un subagente y ninguna corrida de Maven, y es
   la única segunda mirada disponible. Si no se quiere, F10 lo saltea sin otro cambio.
5. **Familia existente en la activa `state-asked-across-methods`** (D11, parte 5): su mensaje está aprobado y corre
   en el hook. *Recomendado*: no ahora; F9 lo prueba en la candidata y, si sale barato y bien, se propone en la
   pausa con el texto a la vista.
6. **Umbral de operaciones en `concept-as-primitive`** (un `String title` que solo viaja, sin ninguna operación):
   no es un ajuste de este plan. *Recomendado*: F0 anota las operaciones de cada sitio de la muestra y F10 las de
   la muestra nueva; si separan verdaderos de discutibles, se decide en la pausa.
7. **Push**: sigue pendiente del paso 2. *Recomendado*: no cambia acá; el plan no empuja nada.

## Referencias

- `wiki/plans/cerco-gramatica-paso2-f12-resultados.md` §1, §2, §3, §4
- `wiki/plans/cerco-gramatica-paso2-plan.md` D1, D2, D3, D6, D7, D9, D10, D11; F8, F9, F10, F12, F13, F14
- `wiki/plans/cerco-gramatica-paso2-complete.md`, `cerco-gramatica-paso2-status.md`
- `wiki/plans/cerco-reglas-oop-analisis.md` §5.6
- Fichas: `doc/reglas/concept-as-primitive.md`, `parameters-travel-together.md`, `primitive-where-type-exists.md`,
  `state-asked-through-queries.md`, `total-visitor.md`, `hollow-abstraction.md`
- Código: `rules/ConceptAsPrimitive`, `rules/ParametersTravelTogether`, `rules/PrimitiveWhereTypeExists`,
  `rules/Carrier`, `rules/CarrierIndex`, `rules/Loose`, `rules/ConceptName`, `rules/SuggestedName`,
  `rules/StateAskedThroughQueries`, `rules/FoundInPlaceRule`, `project/Fitting`, `project/ConceptWord`,
  `project/Declared`, `T/rules/ModelCandidatesTest`, `T/rules/WholeProjectTrial`, `T/project/FittingTest`,
  `T/rules/AstVocabularyTest`, `T/golden/ModelMessagesGoldenTest`, `T/golden/ModelProbesMetricTest`
- Sondeo de F12: `/home/fernando/detodo/cerco-sondas/survey-paso2-{cerco,chuin,guia}.txt`
