# cerco-oop-refactor — backlog de reglas

Las reglas candidatas que salieron de las autopsias del refactor (`cerco-oop-refactor-autopsias.md`, F0–F14),
deduplicadas y priorizadas. Ninguna entra al catálogo desde acá: cada una se mide con `mvn cerco:survey` según el
proceso de `doc/reglas` (casos reales más allá del que le dio origen, falsos positivos a la vista) antes de ser
candidata en `CandidateCatalog`, y antes de gatear. Este trabajo es **posterior** al refactor.

"Casos en cerco antes" es la medición que hizo la fase, sobre el commit que nombra, antes de quitar el olor; después
de la fase todos quedaron en 0 o en el único dueño legítimo, salvo que se diga otra cosa.

Prioridad: **alta** = varios casos reales medidos, falso positivo acotable y es un rodeo que un agente encuentra
solo; **media** = casos reales pero pocos, o el falso positivo pide diseño; **baja** = un solo caso, o la detección
es cara (sin tipos resueltos) o es de proceso.

## Candidatas nuevas

| Candidata | Qué detecta | De qué fase | Casos en cerco antes | Falso positivo probable | Prioridad sugerida |
|---|---|---|---|---|---|
| `text-built-format` (incluye `hand-built-key`) | Un separador literal corto (`"\|"`, `":"`, `"/"`, `"\t"`) usado como operando de `+` entre no-literales en 5+ miembros **y** pasado a `split`/`indexOf` en otro: un formato de texto sin tipo. Variante F14: la misma concatenación `a + "<sep>" + b` sobre el mismo par de nombres (`name`, `arity`) en 3+ lugares | F2, F14 | `"\|"`: 49 archivos lo concatenaban, 4 lo partían (antes de F2); 7 `name/arity` (F14) | Mensajes (`a + ": " + b`) y rutas (`dir + "/" + name`); contar solo literales que son exactamente el separador, sin letras al lado | Alta |
| `ambient-dependency` | Llamada a `System.console/getenv/getProperty/in/out/err`, `X.now()` sin `Clock`, `Clock.systemDefaultZone()`, `currentTimeMillis` en un método que además hace 3+ llamadas a tipos del proyecto, o fuera de paquetes de borde configurados | F1, F12 | 10 archivos con llamadas ambientales (F1); 8 en `maven`, 2 de ellas (`LocalDate.now()`) en el guion de dominio de `ApproveMojo.run` (F12) | Raíces de composición (`HookMain.main`, `MojoContext`) que arman con lo ambiental y no deciden; `System.nanoTime()` para medir | Alta |
| `repeated-catch` | El mismo tipo atrapado con el mismo cuerpo de traducción (`throw new X(<texto>, e)`, ignorando el texto) en 5+ miembros de 3+ tipos; contar por tipo resuelto, no por texto (un FQN lo esquiva) | F3 | 41 `catch (IOException` en 22 archivos (`c1215cc`), más uno con FQN | `catch (InterruptedException)` que restaura el interrupt: excluirlos | Alta |
| `layer-order` (incluye `forbidden-import`) | Un orden de paquetes (o pares paquete ↛ prefijo) declarado en la configuración; una dependencia contra el orden es hallazgo aunque no cierre ciclo, mirando imports **y** nombres calificados en el cuerpo. Variante F12: un mojo con 4+ tipos de dominio en un método es orquestación en el borde | F5, F8, F12 | `baseline → rules` (F4); `rules → io`/`java.nio.file` por FQN (F8); `maven → hooks` 1 import (F12) | Tipos de valor (`Path`) en firmas de modelo: se resuelve con la lista por paquete; la raíz de composición (`MojoContext`) construye sin llamar | Alta |
| `constructed-everywhere` | El mismo tipo del proyecto instanciado con los mismos argumentos (por texto) en 4+ clases: falta una raíz de composición | F3 | `new Layout(root)` / FQN: 15 en 7 archivos (`c1215cc`); `new Layout(` en 3 clases de `main` aún en F8 | Valores (`new Finding`, `new Key`, records chicos); limitar a argumentos idénticos no literales o a tipos con estado | Alta |
| `constant-overrides` | Un tipo cuyas 3+ sobrescrituras de una misma interfaz devuelven cada una un literal o una constante, repetido en 3+ implementaciones: la interfaz pide datos, no comportamiento | F7 | 292 sobrescrituras de metadata en 62 reglas (`3905c82`) | Enum o jerarquía sellada chica con `name()`/`symbol()` por caso; excluir tipos con menos de M implementaciones | Alta |
| `stateless-instance` | Clase sin campos de instancia cuyos métodos usan solo parámetros, instanciada con `new` en 2+ clases: un helper estático con otra ropa | F14 | `Enclosing` 3, `SourceLine` 2, `IntType` 2, `ObjectProtocol` 6, `Clues` 4, `Compared` 3 (`dd1d41d`) | Visitors sin estado (`GenericVisitorAdapter`) pasados a `accept`; excluir subtipos de tipos de biblioteca | Media |
| `flag-travels` | Un parámetro o componente `boolean` reenviado (argumento o campo) a 2+ tipos del proyecto distintos del que lo recibe, si alguno ramifica sobre él | F6 | `Scope.full` llegaba a `Signed`, `Retention`, `Witness`, `Exempting` (4); 13 ramas en 6 clases (`35a56ea`) | Opciones pasadas tal cual a librerías (`new Parser(lenient)`); contar solo tipos del proyecto | Media |
| `boolean-crowd` | Constructor, record o método con 2+ parámetros `boolean` | F11 | 1 record con 3 (`Member`) y 6 firmas con 2+ en `main` (`8876ae8`) | Records de configuración que espejan opciones independientes (`Settings`); excluir los que solo construye una fábrica | Media |
| `query-with-effects` | Un método que devuelve algo y en su cuerpo (o en un privado que llama) escribe disco o llama `write*`/`adopt*`/`shrink*`/`keep*` del proyecto; umbral 1 dentro de un `Harvest`/getter | F8 | 1 regla con 2 escrituras (`SealedSurface`: adopción y achique), 1 regla leyendo la baseline (`2ad92e8`) | Caches perezosos; `BaselineStore.read` que resuelve conflictos de git al leer | Media |
| `untyped-collector` | Un `List<String>`/`StringBuilder` recibido y llenado con `add`/`append` en 3+ métodos de la misma clase que lo reciben y lo pasan | F9 | `notes`/`problems` en 7 firmas de `Engine`/`Scope` (`eb5152d`) | Builders de texto de renderizadores donde la lista es la salida | Media |
| `parallel-overloads` | Dos sobrecargas (o privados de nombre igual salvo sufijo) cuyos cuerpos hacen la misma secuencia de 4+ llamadas salvo los tipos de los argumentos | F5 | 2 pares en `Engine` (`reconcile`, `freeze`), el par de 4 del `Keeper`, 2 pares read/write en `BaselineStore` (`3905c82`) | Sobrecargas de conveniencia que delegan una en otra: excluir cuando una llama a la otra | Media |
| `repeated-pattern` | El mismo literal de regex (`Pattern.compile`, `replaceAll`, `matches`, `split`) en 2+ tipos; variante F14 por similitud (mismo prefijo literal aplicado a un nombre de método) | F10, F14 | 3 regex de comentarios idénticas en 3 paquetes (`e3c7ec0`); 8 lugares con regex de setter (4 escrituras) y 7 de getter (`dd1d41d`) | Regex triviales (`"\\s+"`, `"\n"`): excluir las de menos de 8 caracteres o sin grupos | Media |
| `prefix-probe` | El mismo literal pasado a `startsWith`/`substring(literal.length())` en 3+ miembros o 2 tipos: un formato leído en varios lugares | F10 | 10 literales de prefijo de candidata en 3 clases (`e3c7ec0`) | Prefijos de protocolo distintos que coinciden por texto (`"- "` markdown en dos formatos) | Media |
| `sentinel-value` | El mismo literal (`""`, `-1`, `0`) comparado como caso especial sobre parámetros/campos del mismo nombre en 3+ miembros o 2 tipos | F11 | 4 lugares con el centinela de la raíz (`"the project"`/`_root` por `isEmpty()`) (`8876ae8`); sigue `""` en `Survey`/`Location` | `isEmpty()` legítimo sobre texto libre; exigir que el valor viaje con el mismo nombre | Media |
| `guard-chain` (ampliar `conditional-chain`) | 3+ `if` consecutivos que terminan en `return` y preguntan por el mismo receptor, contados como ramas de una cadena | F13 | 1 cadena de 3 guardas en `HookMain` (`quick`) | Validaciones de entrada al principio de un método; excluir guardas cuyo `return` es la misma constante | Media |
| `text-dispatch-in-expression` (ampliar `named-by-text`) | 3+ `equals` con literal sobre el mismo receptor en un tipo, aunque estén en miembros distintos o dentro de `\|\|`/`&&` | F13 | 6 `head().equals(<literal>)` en 5 métodos de `SimpleCommand` | Parsers de tokens y lectores de opciones, donde el texto es el dominio | Media |
| `repeated-literal` (ampliar `named-by-text`) | El mismo literal de ruta o texto largo (con `/`, o 20+ caracteres) en N+ miembros, aunque no se compare | F3 | 3 `"target"`; `.cerco/surface/pending/proposal.md` en 4 mensajes de 3 clases (sigue) | Mensajes que repiten una ruta a propósito para la persona | Media |
| `long-parameter-list` | 8+ parámetros en un método o constructor, también privados | F9 | Constructor de `Engine` con 12 (F8) | Records de valor (`Settings`, `Outcome` con 11 componentes): excluir u otro umbral | Media |
| `lent-collaborator` (ampliar `handed-out-whole`) | Un getter público que devuelve un colaborador con estado o disco usado por un solo cliente que llama un solo método suyo | F8, F12 | `Workspace.store()` (ExplainMojo), `Workspace.seal()` (ApproveMojo, `dropped`) | Getters que usan los tests para inspeccionar | Media |
| `downcast-by-method` | Un método que devuelve `Optional<S>` con `S` subtipo del propio tipo, con un llamador que ramifica por presencia | F4 | 4 llamadores de `asBudget()` (`e3c7ec0`) | Navegación de árboles (`getParentNode()`): el retorno es el mismo tipo, no un subtipo | Media |
| `exclusive-optionals` | Record o clase con 2+ `Optional` que en todos sus sitios de construcción (2+) recibe exactamente uno presente | F4 | 1 record (`e3c7ec0`) | Opciones independientes construidas de a una por casualidad | Baja |
| `parallel-interfaces` | Dos interfaces del proyecto con los mismos métodos y aridades que difieren solo en el tipo del elemento devuelto | F4 | `Measuring`/`Inspection` (1 par) | Puertos simétricos a propósito (`Reader`/`Writer`); pedir que alguien elija entre las dos por tipo | Baja |
| `id-compared` | `equals` entre un texto y una constante `ID` de otra clase del proyecto | F5 | 1 (`SealedSurface.ID` en `engine`) | Registros que buscan por id que viene de afuera: excluir si el valor es parámetro | Baja |
| `boolean-kind` | Un método sin parámetros que devuelve `boolean`, sobrescrito con una constante en 1+ subtipos, usado para elegir camino en 2+ sitios | F5 | 5 usos de `baselined()` en `Engine` (`3905c82`) | Preguntas de estado (`isEmpty()`) que no se sobrescriben por tipo | Baja |
| `fabricated-argument` | Un objeto del proyecto construido en la expresión que lo pasa, con 2+ argumentos de relleno (`0`, `""`, `-1`, `null`, `List.of()`) | F6 | 1 (`Key.of(file).finding(ruleId, 0, "")`) | Tests y defaults legítimos con un solo relleno: excluir `src/test` | Baja |
| `literal-flags-at-call` | Una llamada con 2+ literales `true`/`false` como argumentos | F9 | 1 (`false, false`, `Witness.fixed`) | Constructores de records de configuración | Baja |
| `buffered-between-calls` (incluye `flag-between-calls`) | Un campo colección que un método público llena y otro vacía, o un `boolean` no final que uno prende y otro apaga: acoplamiento temporal entre llamadas | F9, F11 | `SealUpkeep.told` (F8); `Seal.adopting` (F11) | Colas, caches y un `closed` de recurso; exigir que el que vacía también recorra | Baja |
| `low-cohesion` | Grupos disjuntos de campos/métodos (con `Cohesion`) en una clase de 150+ líneas aunque no pase el techo | plan, F9 | `Engine` en F8: 12 campos, `freeze` usaba 5 | Raíces de composición, que guardan muchos colaboradores a propósito | Baja (pide diseño de la medida; ver §11.3 de `doc/CERCO.md`) |
| `copied-script` | Un método de test cuyas sentencias normalizadas coinciden en 10+ con un método de `main` | F12 | 1 (golden de aprobación contra `ApproveMojo.run`) | Tests que arman el mismo escenario que un ejemplo de `main` | Baja (solo con `includeTests`) |
| `golden-per-rule` (de proceso) | Una regla del catálogo sin hallazgo en los golden `findings-*.txt`; el protocolo de regla nueva exige su caso en el corpus `smells` | F0 | 0 tests fijaban hallazgos de las 60 reglas antes de F0 | Reglas que solo disparan en multi-módulo o con baseline: se resuelve con un caso, no con excepción | Baja (ya existe como `GoldenCoverageTest`; falta escribirlo en `doc/reglas`) |

## Ajustes a reglas existentes

| Regla | Ajuste | De qué fase | Casos en cerco antes | Falso positivo probable | Prioridad sugerida |
|---|---|---|---|---|---|
| `unpromised-member` | **Falso positivo**: cuenta métodos abstractos de una clase abstracta (que su propio tipo promete a sus subtipos) y métodos de test (`@Test`, con `includeTests`) como miembros no prometidos | F9 (+13 por `Scope` abstracto), F2–F14 (cada fase sumó sus métodos de test) | En la métrica final, 435 de 1.394 son de `src/test` | — (es el arreglo del falso positivo) | Alta |
| `walked-from-outside` | Cuenta un accesor de record recién cuando otro tipo del proyecto declara un método del mismo nombre: el hallazgo depende de un nombre ajeno. Decidir si los accesores de record cuentan siempre o nunca | F9, F12 | 5 paseos de `Outcome.notes()` aparecieron al declarar `RunLog.notes()` | Records de valor recorridos legítimamente | Media |
| `kept-together` | Bajar a 2 tipos cuando comparten 4+ componentes con el mismo nombre y tipo | F2 | `Finding`/`Measure` | Records de entrada/salida de una misma operación | Media |
| `reached-through` | Ampliar a cadenas de getters sobre tipos del proyecto (`a.b().c()`, `b()` sin argumentos y del proyecto) usadas así desde 2+ clases | F8 | `engine.store()/rules()/autopsies()/witness()` desde 6 clases de `maven` | Builders/fluidos y valores (`finding.key().text()`): exigir estado mutable en el intermedio | Media |
| `flag-argument` y `state-asked-across-methods` | Contar todo uso del flag como operando de `&&`, `\|\|`, `!` o `return`, no solo condiciones de `if`/`while`/ternario; `flag-argument` también sobre componentes de record | F6 | `Retention.full` en 3 métodos, solo 1 contaba | `return open && !empty` sobre estado real (el umbral de 3 métodos lo filtra) | Media |
| `cloned-methods` | Contar clases anónimas (y lambdas de 3+ sentencias) como tipos, con cuerpos casi iguales (misma secuencia de llamadas salvo argumentos) | F4 | 7 clases anónimas de `Inspection`/`Measuring` | Adaptadores de una línea que una librería exige | Media |
| `conditional-chain` | Ver `guard-chain`: guardas con `return` temprano cuentan como ramas | F13 | 1 | Validaciones de entrada | Media |
| `named-by-text` | Ver `repeated-literal`, `prefix-probe` y `text-dispatch-in-expression`: hoy solo mira comparaciones `equals`/`case` en 2+ miembros | F3, F10, F13 | — | — | Media |
| `Accessor` (detección de setter/getter) | Unificar las variantes con nombre (decisión (a): hoy siguen distintas a propósito para no cambiar hallazgos); unificar también `DecisionReader.same` y `AbsenceAsState.arrival` (comparan `this.` por texto) y la noción de accessor de `surface/Offered` | F14 | 6 regex de setter, 3 escrituras de getter | Cambia hallazgos: es una regla nueva a efectos del baseline (re-adopción) | Baja |

## Promociones

Medidas en F15 sobre `src/main` de cerco (`144853c` + F15), con los defaults:

| Candidata | Hallazgos en cerco | Decisión F15 | Próximo paso |
|---|---|---|---|
| `dispatch-by-key` | 0 (los mapas de lambdas se fueron en F10 y F13) | **Adoptada en `SelfCheckTest`** (cerco la cumple y no puede volver a escribir `Map<String, Function>`) | Medir en zx-lift/oozx con `survey` y promover al catálogo si el falso positivo (registros abiertos a plugins) no aparece |
| `unused-member` | 11: 8 setters de beans de SnakeYAML (`ExemptionEntry` ×7, `ExemptionsDocument.setExemptions`), usados por reflexión → falso positivo; 3 reales: `BaselineStore.dir()`, `MissingModel.transformation()`, `Operation.takesNothing()` | Propuesta, no adoptada (exige cambiar código y excluir beans) | Excluir beans de deserialización (setters de una clase sin otro llamador, o anotación); borrar los 3 reales; entonces adoptar en `SelfCheckTest` |
| `constant-argument`, `static-filled-by-instance`, `hierarchy-asked-from-outside`, `set-from-outside`, `said-in-two-calls`, `one-and-many`, `told-one-by-one` | 0 cada una | Propuesta: sumarlas a `SelfCheckTest` como trinquete barato | Decisión del usuario (una candidata sin medir puede frenar el build de cerco por un falso positivo propio) |
| `unpacked-at-the-call` (1), `overridden-to-nothing` (4: ganchos vacíos de `FullScope`/`PartialScope`, `Pass.Made.visit`), `middle-man` (1: `LogVoice`), `walked-by-the-visitor` (4: `Declarations`) | 10 | No adoptables sin cambiar código; los de `overridden-to-nothing` son ganchos vacíos documentados de F6 (falso positivo probable de un patrón plantilla) | Medir el falso positivo de `overridden-to-nothing` con ganchos de clase abstracta sellada |

## Trinquete de `SelfCheckTest` (decisión (d))

Medido sobre `src/main` en F15:

| Configuración | Hallazgos | Decisión |
|---|---|---|
| `fileCeiling` 300 | 0 (el mayor es `Project.java`, 220) | **Adoptada** |
| `methodCeiling` 30 | 3: `Reconciler.reconcile` 35, `Template.text` 32, `RuleCatalog.first` 32 | Propuesta: partir esos tres métodos y bajar a 30 |
| `methodCeiling` 35 | 0 | **Adoptada** (el escalón verde entre 40 y 30) |
| `fileCeiling` 200 / `methodCeiling` 20 (los de la métrica estricta) | 1 archivo + 22 métodos | Propuesta a largo plazo |
| `includeTests` (techos por defecto) | 30, con los tests juzgados (sin ellos, `main` da 0): `walked-from-outside` 16, `kept-together` 5, `method-length` 3, `file-length` 1, `plural-name` 1, `no-package-cycles`, `no-cast`, `no-static-method`, `borrowed-mode` 1 cada una) | Propuesta: limpiar tests o decidir reglas de test aparte |
| `sealedSurface` (`interfaces` / `promises` / `public` / `all`) | `unpromised-member` 1.096 / 959 / 959 / 959 | Propuesta, lejana: depende de arreglar el falso positivo de abstractos y de un diseño por interfaces que cerco no tiene |
| candidata `dispatch-by-key` | 0 | **Adoptada** |
| candidata `unused-member` | 11 | Propuesta (ver promociones) |

Sin baseline `.cerco/` en el repo: lo que no está en verde no se congela.

## Bugs y huecos encontrados

Hallados durante el refactor, fijados por tests o goldens y **no arreglados** salvo que se indique (cambiar cualquiera es decisión
explícita y va en un commit propio):

1. ~~**Guard: `sed -i.bak` pasa** (F13).~~ **Arreglado.** `sed -i.bak s/a/b/ .cerco/sealed/approved` (sufijo pegado
   a `-i`) no se leía como edición en el lugar. `InPlaceWriter` ahora toma todo lo que sigue a la `i` de un grupo de
   opciones cortas como sufijo (`sed -i.bak`, `sed -ni.bak`, `perl -pi.bak`; `--in-place=SUF` ya se leía). Cubierto
   por `GuardTest.sedWithABackupSuffixStillEditsInPlace` (mismo rechazo que `sed -i`; `sed` sin `-i` sigue pasando) y
   `GuardTest.eachWayOfWritingIsToldApart`.
2. **`approve` en un proyecto nunca congelado revienta** (F12): `Witness.accept()` llega a `BaselineStore.unfreeze`,
   que hace `frozenLines().get(0)` sobre una lista vacía. Debería decir que no hay nada que aprobar o congelar primero.
3. **`absence-as-state` lanza `IllegalStateException: Duplicate key`** con dos campos del mismo nombre en un tipo
   (F0): `Collectors.toMap` sin función de fusión en `AbsenceAsState`. Solo con código que no compila, pero en el
   motor tumbaría la corrida entera. El golden lo registra como línea `!`.
4. **`Evidence.marked` ignora las reglas de techo** (F5): pregunta `counted(id, Narrowing.NEVER)`, que lee el `.txt`
   contado; una regla de presupuesto (`file-length`, `method-length`) nunca "marca" el código en el formulario de
   autopsia. Arreglarlo cambia el resultado de un formulario.
5. **Una corrida en que un archivo se muda de módulo informa `1 frozen` en vez de `3`** (F1, `golden/engine/scenario.txt`):
   los techos acompañados no cuentan como congelados esa corrida; la siguiente vuelve a 3.
6. **Formatos no deterministas por plataforma** (F1): `approved` depende del orden de `Properties.store` (alfabético
   desde JDK 18); `JsonReport` usa `Map.of` (orden de claves no fijo) y no incluye `awaitingSignature`;
   `SurveyReport` formatea con el `Locale` por defecto.
7. **`cerco:explain` cuenta siempre 0 congelados para `sealed-surface`** (F5): antes leía `sealed-surface.txt`, que nunca
   existe; la regla se lleva por firma, no por baseline. Cosmético.
8. **`plural-name.txt` con marcas de conflicto de git falla al leerlo desde la regla** (F8), antes de conciliar; la
   misma corrida ya fallaba al conciliar. Cambio de momento, no de resultado.

Deuda de diseño que quedó anotada y sigue (candidatos a un refactor chico):

- `Survey` calcula los digests del `Pass`, que no usa (F4/F5).
- Centinela `""` de módulo raíz en `Survey`/`Surveyed`/`Location` (F11; la superficie ya usa `ModulePath`).
- `Scope.retention(released, root)`: cada implementación ignora uno de los dos argumentos (F6).
- `Witness.fixed(…, false, false)`: dos booleanos privados de relleno en la corrida parcial (F6).
- `Ledgering.freeze` relee archivos por su cuenta (F9).
- `InstallHooksMojo` arma los `HookSpec` y el comando del lanzador (F12); `Workspace` mantiene 6 accesores.
- `perl` figura en `InPlaceWriter.EDITORS` y en los intérpretes de `SimpleCommand` (F13; redundante, preservado).
- `surface/Offered` conserva su literal `"Override"` y su noción de accessor (F14): un vocabulario AST compartido
  pediría un paquete propio.
- En la métrica estricta, `no-package-cycles` (autopsy, engine, rules, surface) viene de los tests: en `main` no hay
  ciclo (F12).
