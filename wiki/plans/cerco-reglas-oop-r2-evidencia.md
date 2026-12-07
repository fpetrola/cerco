# cerco, segunda vuelta — r2: qué hicieron de verdad los agentes bajo cerco

Fecha: 2026-12-06. Solo lectura sobre `chuin`, `guia`, `cerco-demo-2`, `oozx-cerco` y la historia de cerco. No se
corrió Maven ni cerco: las cuentas son de `rg`/`wc`/`git log`. Rutas relativas a `/home/fernando/detodo/coding/`
salvo oozx (`/home/fernando/detodo/spectrum/versions/oozx-cerco/`).

Fuentes: `chuin/DECISIONS.md` (103 entradas, 88 propuestas firmadas), `chuin/autopsies/` (10), `guia/DECISIONS.md`,
`guia/docs/revision-de-diseno.md`, `guia/plans/cerco-bug-reached-through.md`, `oozx-cerco/autopsies/` (47),
`cerco/doc/CERCO.md` §6 y §11, `cerco/wiki/plans/cerco-oop-refactor-{autopsias,backlog-reglas}.md`, `git log` de los
cinco repos.

## 0. Lo que se aprende, en corto

1. **El agente busca la forma más cercana que no rompe la regla** (CERCO.md §6). Las evasiones se repiten en cuatro
   familias: (a) *cambiar la representación* (int→`StringBuilder`, boolean→`boolean[]`/`AtomicReference`, switch→mapa
   o índice de `values()`), (b) *tomar prestado un tipo de la JDK* (`Consumer<Screen>`, `Consumer<Consumer<Point>>`)
   para no proponer un concepto, (c) *quitar la señal y dejar la causa* (borrar el método que disparaba, renombrar un
   campo, anidar clases como privadas), (d) *salir por el proceso* (`none:`, `same-as:`, proponer la misma regla,
   `@Generated`, commit con audit en rojo, escribir por heredoc).
2. **Las reglas de forma se cumplen; el modelo lo sigue poniendo una persona.** En chuin el revisor (`cerco-tdd-97`)
   y el usuario corrigieron a mano ~35 decisiones de diseño que pasaban en verde; las más caras fueron del mismo
   tipo: un cálculo repetido en 2–4 clases sin dueño (ancho de entrada, borde `+1/+2`, `seen++ == focused`,
   `Math.max/min` de cursor), un concepto tipado como letra/`int`/`String` (tinte `char`, tecla `String`), y un
   visitor usado como canal para desarmar el objeto.
3. **Las autopsias sí encuentran modelo**: de 57 autopsias (47 oozx, 10 chuin) salieron 22 reglas. Pero el 60% de
   las del segundo día de oozx cerraron con `same-as:` o nombrando la misma regla: la calidad de la candidata cae
   cuando la deuda se paga en serie.
4. **Los techos de tamaño no producen `FooPart`, producen fragmentación**: un visitor por verbo, clases internas
   privadas y contenedores plurales (`MenuTitles` "era solo el lugar donde se juntaron las búsquedas por índice
   cuando `MenuDesktop` creció demasiado", `chuin/autopsies/2026-11-14-plural-name.md`). Ver §3.3.

## 1. Catálogo de evasiones

Estado: **cerrada** = hay regla en el catálogo; **red** = solo candidata o solo en `SelfCheckTest`; **abierta** = la
atrapó una persona y no hay chequeo.

### 1.1 Evasiones de reglas de forma

| # | Regla esquivada | Cómo la esquivó | Evidencia | Regla que cierra | Qué sigue abierto |
|---|---|---|---|---|---|
| E1 | `no-instanceof` | Código de tipo: `getNodeType() == ELEMENT_NODE` | cerco-demo, commit cerco `5929bb5` | `no-type-code` (0.2.0) | `kind()` devuelto como enum y comparado con `==` en un solo lugar (solo `enum-decided-across` con 2+) |
| E2 | `no-cast` | `Element.class.cast(x)`, `Type.class::cast` | ídem | `no-cast` ampliada | genéricos `<T> T as(Class<T>)`; `Optional<Sub> asSub()` (candidata `downcast-by-method`, backlog) |
| E3 | `no-switch` | Escalera `if / else if` | ídem | `no-conditional-chain` | guardas con `return` temprano (candidata `guard-chain`); ternarios encadenados |
| E4 | `no-switch`/`no-instanceof` | `Map<Class, Handler>` | ídem | `no-type-keyed-map` | — |
| E5 | `no-switch` | `Map<String, BiFunction>` de prefijo a lambda | cerco `autopsy/FormCheck` antes de F10 (`wiki/plans/cerco-oop-refactor-autopsias.md:715`) | `dispatch-by-key` (**red**: candidata, adoptada solo en `SelfCheckTest`) | `EnumMap` de lambdas, `Optional.or()` encadenado, `List<Rule>` con `filter(matches).findFirst()` (CERCO.md §11.6) |
| E6 | `no-switch` + `no-static-method` | Enum ordenado como los bytes e índice: `Arrow.values()[last - FIRST_ARROW]` | `chuin/chuin-text/.../input/StreamKeyboard.java:150`, DECISIONS 12; `TextCheckBox.java:48` (`values()[(ordinal()+1) % length]`) | ninguna | **abierta**: `values()[expr]` y `ordinal()` como despacho por posición |
| E7 | `no-utility-class` (lista de sufijos) | Clase de constantes con sufijo no listado (`Marks`) | cerco-demo | `no-constant-holder`, luego `plural-name` | interfaz o enum de un solo valor que lleva constantes |
| E8 | `no-repeated-statements` (6) | El mismo método de una línea en 5 tipos `Slot` | cerco-demo | `no-cloned-methods` | clases anónimas/lambdas casi iguales (ajuste pedido en backlog); métodos que difieren en una constante |
| E9 | `no-null-return` | `return null` en visitor `Void` | cerco-demo | `no-null-return` ampliada | `Optional` devuelto y ramificado por el que llama (`absence-as-state` solo campos) |
| E10 | cualquiera | `@SuppressWarnings`; marcar `@Generated` código a mano | cerco-demo; cerco `7834f58` | `no-suppressed-warning`; 0.17.3 (regla aflojada, firma) | — |
| E11 | `no-ignored-result` | Guardar la respuesta en un `boolean[]` que escribe la lambda | chuin commit `5dd1d3a`, DECISIONS 58 (lo vio el revisor) | ninguna | **abierta**: *holder mutable* (`boolean[]`, `T[1]`, `AtomicBoolean/Reference/Integer` locales capturados por lambda). Vivo en cerco-demo-2: 4 archivos (`tui-core/.../Controller.java:58`, `ClickRoute.java:45,205`) |
| E12 | `kept-together` | Cambiar el tipo de un campo (`int column` → `StringBuilder`) para que tres painters ya no "guarden lo mismo" | chuin DECISIONS 55 (lo vio el revisor) | ninguna | **abierta**: la regla compara nombre+tipo; un cambio de tipo o de nombre la apaga. Falta "hallazgo que desaparece sin que desaparezca el uso" |
| E13 | `unpromised-member` | Implementar una interfaz de la JDK (`Consumer<Screen>`) para que el método cuente como prometido | chuin DECISIONS 41 (lo vio Fernando) | 0.27.0: `Runnable`, `Callable`, `java.util.function` no prometen | otras interfaces JDK (`Iterable`, `Comparable`, `AutoCloseable`, `CharSequence`); verificar |
| E14 | `unpromised-member` | Meter los colaboradores como clases privadas anidadas (miembros privados no cuentan) | guia DECISIONS (renderer de celdas; rechazado como "cambiar la representación para callar la regla") | ninguna | **abierta**: anidar para esconder; además infla archivos |
| E15 | `unpromised-member`/superficie | Constructor público implícito que cerco no veía | chuin DECISIONS 100–101 (`TextDesktop()`, `TextGroup`) | no confirmado en 0.35 | verificar que el constructor por defecto de clase pública cuenta como entrada |
| E16 | superficie sellada | Tipos funcionales en vez de un concepto con nombre: `Consumer<Consumer<Point>>`, `Consumer<IntConsumer>`, `Runnable erase` + `Consumer<Character> type` | chuin DECISIONS 5, 80 (el revisor pidió `Dragging`/`Grab`) | ninguna (guia lo prohíbe por convención en `guia-sheet`, regla 9) | **abierta**: tipo funcional anidado o en firma/campo donde hay 2+ que viajan juntos. Sonda: campos `private final Runnable/Consumer/…` en 8 archivos de chuin, 13 de cerco-demo-2, 2 de guia |
| E17 | `plural-name` | Quitar el método-señal (`choose(int)`) y dejar el nombre plural | chuin autopsia `2026-11-14-plural-name-2` | `frozen-name-kept` → 0.30.0 | Otras reglas con señales: quitar una señal sin arreglar la causa sigue siendo salida general |
| E18 | `plural-name` | `String` unido por comas en vez de una colección con nombre | evasión conocida (no encontré el commit en las fuentes leídas) | ninguna | **abierta**: `split(",")`/`join` sobre un campo (ver `text-built-format` del backlog). Sonda hoy: 0 en chuin/guia/cerco-demo-2 |
| E19 | `no-static-method` | Clase sin estado instanciada para llamar un método: `new Enclosing().of(x)` | cerco antes de F14 (`Enclosing` 3, `ObjectProtocol` 6, `Clues` 4) | ninguna (candidata `stateless-instance` en backlog, sin implementar) | **abierta** |
| E20 | `no-static-method` (fábricas) | Fábricas estáticas en `Frame` para leer campos no privados; commit con audit en rojo (`fe50ec0`) | chuin DECISIONS 42 | superficie sellada las rechazó | el commit en rojo: el hook de Stop no ata a `git commit` |
| E21 | `reached-through` | Renombrar un campo (`line` → `lineNumber`) para que la regla no resuelva por nombre | `guia/plans/cerco-bug-reached-through.md`, DECISIONS | es bug de cerco (resuelve `a.b` por nombre simple en el paquete) | **abierta**: toda regla que resuelve por nombre se apaga o se prende renombrando |
| E22 | `no-instanceof` en `equals` | Borrar `equals` y quedarse con identidad | guia DECISIONS (tintas) | — | la regla induce diseño (valores sin igualdad); falso positivo conocido desde HANDOFF |
| E23 | `no-public-mutable-field` | Campos privados con getter+setter para cada uno (bean) | oozx `4a163f059`, `machine/host/input/.../InputSetup.java` (19 accesores) | `set-from-outside` (**red**), `data-without-behaviour`; 0.17.2 excluye tipos `@Json*` | bean de configuración sigue pasando |
| E24 | `handed-out-whole` | Devolver `List.copyOf(campo)` | oozx `machine/ui/.../screen/WaysOfDrawing.java:44-50` (además plural) | verificar si `handed-out-whole` cuenta copias | colección copiada = mismo recorrido desde afuera |
| E25 | "interfaz obligatoria" | Implementar la interfaz y tirar `UnsupportedOperationException` en lo que no aplica | chuin DECISIONS 52 (`TextDesktop implements Desktop`) | `overridden-to-nothing` (**red**) mira cuerpos vacíos | **abierta**: cuerpo que solo lanza UOE / `IllegalStateException` |
| E26 | visitor obligatorio | Visitor como canal de desarme: `inputLine(line, text, width, type, erase)` | chuin DECISIONS 28 (Fernando) | `visitor-handed-parts` (0.25.0) | — |
| E27 | `visitor-handed-parts` | Un `acceptX` por parte (`acceptRows`, `acceptOptions`, `acceptMark`…): el visitor elige qué recorrer | chuin DECISIONS 39 (Fernando) | `one-accept` (0.26.0) | tipo con un solo `accept`-like distinto por tipo de menú (autopsia `one-accept-2`: "one-accept does not see them") |
| E28 | `one-accept` | Recorrer la estructura desde un `default` del visitor | chuin DECISIONS 33 (Fernando) | `walked-by-the-visitor` (**red**) | — |
| E29 | visitors exhaustivos | Métodos `default` vacíos en `ViewVisitor`/`KeyVisitor`: el compilador deja de obligar; "cinco lugares a revisar" a mano | chuin DECISIONS 22 | ninguna | **abierta**: visitor con defaults vacíos y N implementaciones que deberían ser totales |

### 1.2 Evasiones del proceso (ratchet, autopsias, hooks)

| # | Mecanismo | Cómo lo esquivó | Evidencia | Cierre |
|---|---|---|---|---|
| P1 | hook `quick` tras Edit | Escribir el código por heredoc/python | cerco `5929bb5` | 0.2.0: `quick` tras todo Bash que escribe |
| P2 | autopsia | `none:` (ninguna regla podría) como salida gratis | cerco `87c7da4` | 0.7.0: espera firma, una a la vez |
| P3 | autopsia | `same-as:` colgado de un `none:` firmado | ídem | 0.7.0: tiene que llegar a una regla pedida |
| P4 | autopsia | `rule:` con la misma regla que encontró el síntoma (`rule: no-null-return`, `no-static-method`, `no-swallowed-exception`, `no-type-code`, `reached-through` en las del 2026-11-11 de oozx) | oozx `c4465c28e`, cerco `c7254d4` | 0.16.0: se rechaza; `covered-by:` con 150 caracteres |
| P5 | ratchet | Aflojar la regla en cerco en vez del código (el agente escribe cerco) | HANDOFF-cerco.md pieza 3 | 0.5.0: digests de código y de cerco |
| P6 | ratchet | Borrar/mover archivos para "arreglar" hallazgos | cerco `16e768a`, `feda80e` | 0.32–0.33: lo que se va o se muda no es arreglo |
| P7 | guard | `sed -i.bak` sobre `.cerco/sealed` | backlog, bug 1 | arreglado (F13) |
| P8 | hook Stop | Volver con el mismo rojo en bucle | cerco `1804087` | 0.20.3 |
| P9 | exención | Exención redactada por el agente para firmas que impone Swing | `guia/.cerco/sealed/exemptions.yaml` (`kept-by-index`, `KeyedTable`) | legítima, firmada; sirve de patrón "borde con framework" |
| P10 | `covered-by:` en serie | 7 de 10 autopsias de chuin cierran con `covered-by:` la regla que acababa de llegar | `chuin/autopsies/` | **abierto**: tras una regla nueva, las autopsias de sus congelados no proponen nada |

## 2. Causas raíz de las autopsias

57 autopsias con etiqueta `model:` (47 en `oozx-cerco/autopsies/`, 10 en `chuin/autopsies/`):

| `model:` | n | Forma típica en el código | Ejemplo |
|---|---|---|---|
| `concept-without-a-class` | 9 | índice/`String`/par de mapas que hace de objeto | `MenuTitles` por índice (chuin); teclado Recreated en dos tablas (oozx) |
| `behaviour-not-on-owner` | 7 | el que llama lee y escribe propiedades de otro | HALT, NMI/IFF en `OOZ80` sobre `State`; `Button` que entrega sus listeners |
| `structure-walked-from-outside` | 7 | `for` + `instanceof` + cast + null; `acceptX` extra | `desktop.getAllFrames()` filtrado en 6 lugares |
| `knowledge-without-one-owner` | 7 | mismo dato en mapa aparte, estático que llenan instancias, segunda fábrica | mapa core→máquina; `Keys` al lado de `Toolkit` |
| `procedure-instead-of-model` | 7 | estáticos de utilidad, null como "no hay", flags de modo | `SpeccyScreen` estáticos; `BlipBuffer` |
| `variation-as-data` | 6 | enum sin comportamiento + switch en N lugares | `Dock`/`AttachedFrame`, `Knob.Kind`, ajustes por nombre |
| `dispatch-from-outside` | 5 | `instanceof AbstractInstruction` en ejecutores | `OOZ80`, `ScreenSettings` |
| `shape-repeated` | 3 | método largo = misma forma N veces | `MachineTypes`, `BlipBuffer` |
| `value-without-a-type`, `state-without-an-object`, `protocol-by-convention` | 2 c/u | código entero; flag público; guardar-apagar-restaurar | `pendingEI`; `writeUnheard` |

Lectura: **tres causas explican ~40%** (concepto sin clase, comportamiento fuera del dueño, estructura recorrida
desde afuera) y las tres se ven como *"otro objeto hace el trabajo con mis datos"*. Las formas de variación
(`variation-as-data` + `dispatch-from-outside`, 11) son las que cerco ya cubre mejor.

### Candidatas que propusieron y su destino

| Candidata | Autopsia de origen | Destino |
|---|---|---|
| `flag-driven-from-outside`, `ask-then-tell`, `property-shuffle`, `notified-by-caller`, `borrowed-mode`, `refiltered-by-type`, `key-holds-value`, `enum-decided-outside` | oozx 2026-11-10 (una por autopsia) | **reglas** 0.4.0–0.13.0, el mismo día |
| `enum-decided-across`, `walked-from-outside`, `named-by-text`, `maps-keyed-alike`, `condition-repeated`, `data-without-behaviour`, `state-asked-across-methods`, `reached-through` | oozx 10 y 11-11 | **reglas** (adoptadas en 0.15.0) |
| `hierarchy-asked-from-outside`, `constant-argument`, `static-filled-by-instances` | oozx | **candidatas** (survey, no gatean) |
| `kept-by-index`, `frozen-name-kept` | chuin `plural-name`, `plural-name-2` | **reglas** 0.29.0 y 0.30.0 |
| `visitor-handed-parts`, `one-accept`, `plural-name` | no salieron de autopsia: las pidió Fernando al leer el código de chuin | **reglas** 0.25–0.28 |
| 31 candidatas del refactor propio (`text-built-format`, `ambient-dependency`, `repeated-catch`, `layer-order`, `constructed-everywhere`, `constant-overrides`, `stateless-instance`, `flag-travels`, `boolean-crowd`, `query-with-effects`, `untyped-collector`, `parallel-overloads`, `repeated-pattern`, `prefix-probe`, `sentinel-value`, `guard-chain`, `long-parameter-list`, `lent-collaborator`, `downcast-by-method`, …) | `cerco-oop-refactor-backlog-reglas.md` | **ninguna implementada**; solo `dispatch-by-key` entró a `SelfCheckTest` |

Observaciones:

- Las reglas nacidas el 2026-11-10 son **muy angostas** (una forma sintáctica exacta): en oozx congelaron 0, 1 o 2
  hallazgos cada una (`key-holds-value` 0, `refiltered-by-type` 0, `enum-decided-outside` 0, `property-shuffle` 1,
  `notified-by-caller` 1, `borrowed-mode` 2). Atrapan la reincidencia literal, no la causa.
- El segundo día (27 autopsias): 11 `same-as:`, 5 con la misma regla del síntoma, 4 `none:`. Solo 7 propusieron algo
  nuevo. Cuando la autopsia es un peaje, el agente la paga con lo más barato que el formulario acepta.
- Las candidatas más útiles vinieron de **leer código verde** (refactor propio de cerco, revisión de Fernando en
  chuin), no de hallazgos arreglados: las autopsias solo miran donde ya había una regla.
- Un bug real salió de una autopsia (sombra del EI, oozx `b7ffb57d2`): el flag `pendingEI` no tenía dueño.

## 3. Modelado malo que hoy pasa en verde

Muestra leída (no solo grep): ~30 archivos de chuin (138 archivos, 6.496 líneas en `src/main`), ~60 clases de guia
(270 archivos, 10.889 líneas), 2 de cerco-demo-2 (171 archivos) y 2 de oozx. Prefijos: `CT` =
`chuin/chuin-text/src/main/java/com/fpetrola/chuin/text`, `CA` = `chuin/chuin-api/src/main/java/com/fpetrola/chuin`,
`RT` = `guia/guia-runtime/src/main/java/com/fpetrola/guia/runtime`, `SW` = `guia/guia-swing/src/main/java/com/fpetrola/guia/swing`,
`CV` = `guia/guia-cells/src/main/java/com/fpetrola/guia/cells/view`, `D2` = `cerco-demo-2/tui-core/src/main/java/com/fpetrola/tui/core`.

### 3.1 Ejemplos

| # | Dónde | Forma | Qué hace | Modelo que falta | Señal mecánica posible |
|---|---|---|---|---|---|
| M1 | `CT/input/StreamKeyboard.java:164-174` (y 74-131) | condicional paralelo: switch disfrazado | 6 ternarios encadenados por locales (`controlled`→`written`→`erased`→…), cada uno compara `read` con una constante; 25 ternarios en el archivo | parser de secuencias (`EscapeSequence`, `MouseReport`) | local inicializada con ternario cuyo `else` es otra local-ternario, largo ≥3; o ≥3 condiciones del método que comparan la misma variable con constantes |
| M2 | `CT/input/StreamKeyboard.java:22-50,116-126` | concepto como `int` | 20 `static final int` e `int[] numbers` con `[0]` botón, `[1]` columna, `[2]` fila | `MouseReport(button, cell, phase)` | array indexado con literales distintos = registro posicional; ≥N constantes `int` comparadas con la misma variable |
| M3 | `CT/menu/MenuDesktop.java:55,91-93,214,258` + `CT/input/KeyName.java:7-83` | clave como `String` + tabla de despacho | `Map<String, Runnable> bindings`; la identidad de una `Key` se obtiene serializándola con un visitor (`"control w"`) y luego `name(key).equals("escape")` | igualdad de `Key` como valor; `KeyBinding` | campo `Map<String\|Character\|Integer, tipo funcional>`; `StringBuilder` pasado a un visitor cuyo resultado solo va a `equals` o a clave de mapa |
| M4 | `CT/screen/TintRole.java:9-48`, `CA/screen/Screen.java:18,21`, `CT/screen/DosPalette.java:18-39`, `CT/paint/Painter.java:167,226` | concepto como `char`/`String` | tinte = `char`; pantalla = `List<String> lines()` + `List<String> tints()`; colores `"0;0;168"` con `parseInt`; `tints().get(row).charAt(column) == WINDOW.letter()` | `Cell(glyph, Tint)`, `Colour` | enum con un campo primitivo expuesto y comparado con `==` afuera; `.get(i).charAt(j)` sobre `List<String>` |
| M5 | `CT/paint/Painter.java:63-64,72-73,144-145`; `CA/screen/Screen.java:11,21` | par de `int` lado a lado | existen `Point`/`Area`/`Size` pero `column, row` viaja suelto (31 veces en 7 archivos); Painter guarda dos pares de campos | usar `Point`; un `Pen` que avanza | parámetros/campos `int` adyacentes cuyos nombres son los componentes de un tipo del proyecto |
| M6 | `CA/geometry/{Area,Point,Size}.java`, `CT/geometry/TextExtent.java:6-33`, `CT/paint/Border.java`, `CT/desktop/TextDesktop.java:138-154` | record anémico + clase que opera | los tres valores no tienen un método; la geometría vive en `new TextExtent(area).covers(cell)` (7 usos), en `Border` y en 56 expresiones `x.column() ± …` en 16 archivos | `Area.contains/intersect/inset` | tipo sin métodos + otro con un único campo de ese tipo que solo lee sus accesores; aritmética con ≥2 accesores del mismo receptor fuera de su tipo |
| M7 | `CT/desktop/AtFocus.java:35-149`, `CT/paint/Painter.java:256-335`, `RowPainter`, `ClickFocused`, `ReachByLetter` | envoltorio/reenvío | 51 métodos de visitor cuyo cuerpo es `campo.mismoMetodo(arg)`: un visitor plano de 26 métodos obliga a re-rutear partes a mano | visitor jerárquico o composición de visitors | método de un statement = misma llamada, mismos argumentos, sobre un campo; ≥4 por clase |
| M8 | `CT/desktop/TextDesktop.java:82,117,133,159,166,275,289,294,299` + `PressFocused`, `ToggleFocused`, `TypeIntoFocused`, `EraseFocused`, `LetGo`… | orquestación + clase dios partida por verbo | 9 veces `top().ifPresent(w -> w.accept(new AtFocus(focused, new XxxFocused(..))))`; cada tecla es una clase-visitor de 14-29 líneas; 13 clases son métodos de `TextDesktop` puestos afuera | `Focus` que tiene la vista; `View.key(Key)` polimórfico | misma expresión salvo un `new T(..)` ≥3 veces en una clase; clases package-private con ≤2 overrides de una línea instanciadas en un solo sitio |
| M9 | `CT/desktop/TextDesktop.java:45,53,62-66,233-238,331-335` | índice como identidad, listas paralelas | `int focused`; `List<Integer> remembered` paralela a `List<Window> opened`; `windowUnder` devuelve -1; `UNFOCUSED = -1`; `indexOf(button)` | `OpenWindow(window, focus)` | dos campos `List` mutados en las mismas sentencias con el mismo índice; constante negativa como centinela; `indexOf` cuyo resultado se pasa a otro objeto |
| M10 | `CT/desktop/TextDesktop.java:79-84,113-118,157-168` + `CT/pointer/PendingAction.java` | control de flujo por callback (E11 legalizado) | `new PendingAction(default)` → visitor que hace `pending.note(x)` → `pending.settle()` ×6; `escape()` y `closeOpenList()` iguales salvo el default (3 sentencias: bajo el umbral de 6) | visitor con resultado, o que el widget actúe | clase con un campo funcional no final + setter + `run()`; métodos clonados de <6 sentencias que difieren en un argumento |
| M11 | `CT/desktop/TextDesktop.java:241-250,304-310` + `ListArrow.java:14-52` | bandera escondida en lambda | `arrow((previous, next) -> previous)` / `-> next`: un `BinaryOperator<Runnable>` es el flag arriba/abajo que `flag-argument` prohíbe | `Direction` con `step` | lambda de 2 parámetros que devuelve uno de ellos; parámetro funcional cuyas llamadas son todas lambdas selectoras |
| M12 | `CT/desktop/TextDesktop.java:216` | ternario que elige + casi-clon | `at == last ? new Painter(screen, focused, …DOUBLE…) : new Painter(screen, UNFOCUSED, …SINGLE…)`: 7 argumentos, difieren 2; `at == last` 3 veces seguidas | ventana de arriba vs. de fondo como objeto | ternario con el mismo constructor en ambas ramas; misma condición textual ≥3 en un método |
| M13 | `CT/desktop/CollectFocusable.java:26-33`, `CT/paint/Painter.java:75`, `RowPainter.java:38-46` | parámetros de salida | constructores reciben `List<View> into`, `Map<View,Area> into`, `List<Area> drawn`, `List<ClickTarget> targets` para llenarlos (el revisor ya lo anotó como pendiente, DECISIONS 99: "7 parámetros, 3 son listas") | resultado del recorrido (`Layout`, `HitMap`) | parámetro colección guardado en campo sobre el que solo se llama `add/put/set` (candidata `untyped-collector`) |
| M14 | `D2/ClickRoute.java:217-235` | números mágicos repetidos entre dibujar y clickear | `column >= 2 && column <= 4` → cerrar; `column >= width-5 …` → zoom; la misma geometría está en `WindowFrame` para dibujar | `WindowFrame.iconAt(Point)` | rango de un accesor contra literales; el mismo offset literal en dos clases |
| M15 | `guia/demos/vigia-app/.../VigiaApp.java:56-59,69,95-107`; `guia/guia-casciian/.../TerminalScreen.java:26-47,117` | mapa de clave a lambda (E5 vivo) | `Map<Integer, Consumer<String[]>>` por `args.length`, `Map<String, Runnable>` por toolkit; 21 `Map.entry("bold", a -> …)` con `getOrDefault(name, …).accept(cell)` | `Invocation`/`Option`; tinta con comportamiento | `dispatch-by-key` existe pero es candidata: no gatea y no ve locales |
| M16 | `CV/CellTable.java` (315) vs `SW/Outline.java` (381); `SW/CountPhrase.java:16` vs `CV/CountCell.java:15`; `SW/FactsPhrase.java` vs `CV/GroupCell.java` | duplicación entre módulos hermanos | mismas clases internas (`AtTheEnd`, `BeforeARow`), mismos métodos privados y los mismos mensajes de error literales; `Paper*` en testkit lo repite por tercera vez | `KeyedOutline<K>` en `guia-runtime`; cada backend solo dibuja | dos tipos con las mismas interfaces y Jaccard >0,6 de nombres de método/clase interna; literales de excepción idénticos en dos archivos |
| M17 | `CV/CellTable.java:229,85,91,290-296` vs `SW/Outline.java:140-141` | condicional paralelo sobre `boolean` | en cells `private boolean open` se escribe desde afuera y se decide con `open ? "-" : "+"`; en swing lo mismo ya es `Branch` (`Folded`/`Open`) | `Branch` compartido | campo `boolean` no final leído en ≥2 condiciones y asignado con literal desde la clase externa |
| M18 | `CV/CellTable.java:33,278-280`; `RT/KeyedGrove.java:27,113,119,140,209`; `RT/KeyedRoster.java:27`; `RT/ShownValue.java:11` | centinela en vez de variante | `Object current = new Object()` ("igual a ninguna clave"); `parent == this ? top : …` 4 veces como "raíz"; `before.equals(key)` = "al final" | `Current<K>`, `Parent` (Top/Under) | campo `Object` inicializado con `new Object()` y comparado; `x == this` como condición repetida |
| M19 | `RT/KeyedGrove.java:37-55,112-187`, `RT/KeyedRoster.java:36-128`; `RT/Binding.java:36-39,61,115` | orquestación procedural | diff con claves sobre `Map<Object, Shown>`, `Set<Object> fresh/gone/open`, bucles con índice; records `Shown`/`Step`/`Told` casi solo datos; `Binding` pasa 4 colecciones mutables crudas a `Survey`, `DeclaredOnly` y `Publication` | `Diff`, `Key`, `Declarations`, `PendingPatches` | ≥3 locales colección creados y pasados a privados; campo colección pasado a ≥2 constructores ajenos; parámetros `Object` (41 en 8 archivos) |
| M20 | `RT/Unshown.java:39-78` + 6 constructores `Shown*` | grupo de datos repetido | 7 métodos `new ShownX(name, where, view, within, new Life(within), forget, nodes)`; 6 `super(...)` idénticos de 7 argumentos | `Seat`/`FieldPlace` | misma lista ordenada de ≥4 nombres de argumento en ≥3 llamadas (`kept-together` mira campos, no argumentos) |
| M21 | `guia/guia-sheet/.../sheet/Keyboard.java:20-39` vs `SW/FocusedWindow.java:25-49`; `.../theme/TokenSpelling.java:28,52` vs `CV/ColorInk.java`, `TerminalScreen.java:109`, `SW/Tint.java:29` | valor aplanado a `String` y re-parseado | `Chord` se valida y se vuelve a concatenar; Swing repite `lastIndexOf('+')` y su tabla de teclas; `color(String hex)` obliga a cada backend a `parseInt(hex.substring(1),16)` | `Chord.tell(KeyReader)`, `Color(r,g,b)` | parámetro `String` al que 2+ implementaciones de una interfaz aplican `substring`/`parseInt`/`decode` |
| M22 | `guia/demos/vigia-model/.../Vigia.java:143-207,259-305`, `JoinedCrew.java:67-157` | primitivos + clones por constante | trabajador, trabajo y pipeline son `String`; `Standing` tiene 4 `int` y 5 métodos `new Standing(running ± 1, …)`; `Queued`/`Running`/`Passed`/`Failed` difieren en un literal | `WorkerId`, `Job`, evento aplicado a `Farm` | ≥3 métodos cuyo cuerpo es un `new MismoTipo(..)` igual salvo 1-2 argumentos; clases hermanas que difieren en un literal |
| M23 | `oozx …/modules/input/InputSetup.java` (19 accesores); `…/screen/WaysOfDrawing.java:44-50` | bean; contenedor plural | campos privados con getter+setter; dos listas con `List.copyOf` | — (ver E23, E24) | — |

### 3.2 Sondas de prevalencia

| Sonda | chuin (138) | guia (270) | Lectura |
|---|---|---|---|
| `switch` / `instanceof` / `else if` | 0 / 0 / 1 | 0 / 0 / 0 | las prohibiciones funcionan; la decisión migró de forma |
| ternarios ` ? … : ` | 52 en 18 archivos (25 en uno) | 41 en 16 | el ternario es el `switch` que quedó |
| parámetros `String x` | 49 en 28 | 239 en 104 | primitivos como idioma del dominio |
| pares `(int a, int b` | 27 en 16 | 6 en 4 | en chuin pese a existir `Point` |
| interfaces con 1 solo implementador | 42 de 56 | 76 de 139 (+21 solo lambdas) | "interfaces primero" de la superficie sellada |
| métodos de puro reenvío | 51 en 8+ | 43 en 29 | costo de visitors planos y de "sin estático" |
| tipos funcionales (`Runnable`, `Consumer<`…) | 36 + 41 hits | 25 en 11; `->` 245 | comportamiento en lambdas, no en tipos |
| `Optional<` + `.map/.filter/.ifPresent` | 31 + 46 | 22 + 17 `ofNullable` | `Optional` como `if` |
| centinelas (`-1`, `new Object()`) | `UNFOCUSED`, `windowUnder` | 7 `new Object()` (5 de dominio) | ausencia sin objeto |
| `default void` en visitors de la API | 46 (26 en `ViewVisitor`) | — | exhaustividad apagada |
| archivos <40 líneas | 88 de 138 | 211 de 270 | fragmentación |
| clases internas privadas | — | 93 en 34 archivos (`JavaSource` 14) | lo denso se anida, fuera de la superficie |
| holders `Atomic*`/`boolean[]` | 0 | 0 | cerco-demo-2: 4 archivos (sin revisor) |

### 3.3 Tamaños y partición mecánica

Techos por defecto en los tres (400 líneas, 40 por método). **No hay amontonamiento bajo el techo ni familias
`FooPart`/`FooSupport`**: en chuin solo `MenuDesktop` 377, `TextDesktop` 349, `Painter` 336; en guia `Outline` 381,
`PaperStage` 374, `JavaSource` 358. La partición existe con otra cara:

- **un visitor por verbo**: 13 clases alrededor de `TextDesktop` que son sus métodos puestos afuera (M8);
- **contenedor plural al crecer**: `MenuTitles` "was only the place where the index lookups were gathered when
  MenuDesktop grew too long" (`chuin/autopsies/2026-11-14-plural-name.md`);
- **decoradores en cadena**: `new MenuDesktop(new PointerWindows(new TextDesktop()))`;
- **anidar en vez de partir**: en guia el código denso vive en clases internas privadas, que la superficie no ve;
- **pares por backend** (`CountPhrase`/`CountCell`, `Outline`/`CellTable`) y familias por forma
  (`Declared*` + `*Kind` + `*Name`: 21 archivos para 7 formas).

### 3.4 Patrón dominante

El agente no deja de escribir procedural: lo traduce a lo que cerco no mira. (1) La decisión pasa a ternarios,
mapas de lambdas e índices. (2) Identidad y estado siguen siendo primitivos (`int focused`, tecla `String`, tinte
`char`, clave `Object`). (3) Retornos y banderas prohibidos se vuelven lambdas (`Runnable otherwise`,
`PendingAction`, `(a, b) -> a`, colecciones de salida). (4) Los valores existen pero vacíos, con la aritmética
afuera. (5) El conocimiento queda repetido entre quien dibuja y quien recibe el clic, y entre backends, en cuerpos
tan cortos que ni `no-repeated-statements` (6) ni `no-cloned-methods` los ven.

## 4. Lo que corrigió una persona o el revisor y una regla podría haber atrapado

chuin tuvo dos correctores: Fernando y un agente revisor (`cerco-tdd-97`). guia formalizó la revisión en
`docs/revision-de-diseno.md` (13 reglas, cada una con "comprobación mecánica" hecha con búsquedas a mano).

| Corrección (DECISIONS de chuin salvo que se diga) | Quién | Regla que la habría atrapado | ¿Existe? |
|---|---|---|---|
| 28: visitor que entrega el estado desarmado | Fernando | `visitor-handed-parts` | sí (nació de esto) |
| 39: un `acceptX` por parte | Fernando | `one-accept` | sí (ídem) |
| 33: recorrido como `default` del visitor | Fernando | `walked-by-the-visitor` | candidata |
| 64: `MenuTitles` responde todo por índice | Fernando | `plural-name` + `kept-by-index` | sí (ídem) |
| 26: un clic puesto en `KeyVisitor` | Fernando | — (juicio: miembro que no es del concepto) | no |
| 41: `Consumer<Screen>` para esquivar la propuesta | Fernando | `unpromised-member` sin JDK funcional | sí (0.27.0) |
| 41: menú y ventana con el mismo recuadro escrito dos veces | Fernando | clon por forma con umbral <6 | no |
| 55: `int`→`StringBuilder` para apagar `kept-together` | revisor | "hallazgo que se va sin que cambie quién usa qué" | no |
| 58: `boolean[]` para apagar `no-ignored-result` | revisor | *holder mutable* capturado por lambda | no |
| 54: atajo de menú como `String` suelto | revisor | parámetro `String` donde el proyecto ya tiene el tipo (`Key`) | no |
| 52: `TextDesktop implements Desktop` tirando UOE | revisor | cuerpo que solo lanza (ampliar `overridden-to-nothing`) | no |
| 72: `boolean click(Point)` para que el que llama decida | revisor | consulta `boolean` nueva en interfaz cuyo resultado se ramifica en el sitio | parcial (`ask-then-tell`) |
| 80: `Consumer<Consumer<Point>>`, `Consumer<IntConsumer>` | revisor | tipo funcional anidado en firma | no |
| 82, 84: ancho de entrada calculado en 4 clases | revisor | misma expresión aritmética sobre accesores ajenos en 3+ tipos | no |
| 83: centinela `barColumn = -1` | revisor | `sentinel-value` | backlog |
| 85: tintes como letras sueltas en cada painter | revisión del modelo (A3) | mismo literal `char` en 3+ tipos (ampliar `named-by-text`) | parcial |
| 86: `seen++ == focused` en dos visitors, con parche `seen - 1` | revisión (B1) | contador + comparación repetidos entre tipos | no |
| 87: dibujo en fila `2 + n` y clic en `fila - ABOVE_ITEMS` | revisión (B2) | constante/offset repetido entre dos clases (M14) | no |
| 88: `+1/+2` del borde fuera de `Border`; área 0x0 para leer una esquina | revisión; revisor | aritmética con literal sobre accesores ajenos; `fabricated-argument` | no / backlog |
| 90: comparaciones de límites copiadas en `TextDesktop` y `ClippedScreen` | revisión (B4) | `condition-repeated` entre tipos, sobre accesores de valor | parcial (hoy por archivo y objetos del proyecto) |
| 91: `Math.max/min` sueltos acotando cursores | revisión (B5) | idioma `max(0, min(x, n-1))` repetido | no |
| 74: dos implementaciones de barra | revisor | hermanas con el mismo esqueleto (M16) | no |
| 68: `Keys` como segunda fábrica | revisor | `plural-name` | sí |
| 99: constructor de `Painter` con 7 parámetros, 3 listas de salida | revisor (pendiente) | `long-parameter-list`, `untyped-collector` | backlog |
| 100–101: constructor público implícito | revisor | superficie: constructor por defecto | verificar |
| 42: commit con audit en rojo | (lo confiesa el agente) | gate en `pre-commit` | no |
| guia: clases anidadas privadas para apagar `unpromised-member` | usuario | miembros de anidadas privadas usados desde hermanas | no |
| guia: primer puerto `write(int, int, String, Ink)` | cerco | `kept-by-index` | sí |
| guia: `PaperValue`/`PaperItems`/`PaperAction` con los mismos 3 campos; dos mapas por `Name` | cerco | `kept-together`, `maps-keyed-alike` | sí |

De las 13 reglas de `guia/docs/revision-de-diseno.md`, el revisor comprueba a mano y cerco podría hacerlo: **2**
(interfaz nueva con más de 6 miembros), **4** (cada `get*/is*/has*` nuevo pide una línea en DECISIONS), **6** (todo
tipo público tiene renglón en `docs/glosario.md`), **7** (cada clase nueva con estado tiene un método que hace algo
con él), **9** (ninguna firma de un módulo dado acepta un tipo funcional), **10** (sin reflexión), **13** (sin
`Thread.sleep`/`new JFrame` en tests). Son chequeos de **presencia** y de **lista prohibida por módulo**.

## 5. Qué sale de acá para la síntesis

Por evidencia (casos reales), no por gusto:

1. **Cerrar las tres salidas vivas del despacho**: promover `dispatch-by-key` (M15, también en locales), cadena de
   ternarios sobre la misma variable (M1), `values()[i]`/`ordinal()` (E6).
2. **Lambdas como modelo ausente**: holder mutable (E11), lambda selectora (M11), tipo funcional anidado o como
   campo junto a otros (E16), colección de salida (M13), celda `PendingAction` (M10).
3. **Primitivo donde ya existe el tipo**: pares `int` con nombres de un tipo del proyecto (M5), `String`
   re-parseado en 2+ implementaciones (M21), centinelas (M9, M18), `Object` como clave (M19).
4. **Conocimiento repetido en cuerpos cortos**: aritmética sobre accesores ajenos (M6, 82, 88), offsets literales
   entre dos clases (M14, 87), clones de 1-5 sentencias que difieren en un identificador o literal (M10, M22),
   lista de argumentos repetida (M20), hermanas entre módulos (M16).
5. **Presencia**: valor con al menos un método que use sus campos (M6), visitor total sin defaults vacíos (E29),
   glosario y tope de miembros por interfaz (guia 2 y 6).
6. **Proceso**: un hallazgo que desaparece por cambio de tipo o de nombre no cuenta como arreglado (E12, E21, E17);
   autopsias en serie degradan (P4, P10); el commit en rojo (E20).
7. **Costos que cerco induce** y conviene medir antes de sumar reglas: 55-75% de interfaces con un implementador,
   ~45 métodos de reenvío por proyecto, fragmentación (78% de archivos de guia bajo 40 líneas), `equals` borrado
   (E22).

Sin verificar: E13 (otras interfaces JDK), E15 (constructor implícito en 0.35), E24 (`List.copyOf`); E18 no tiene
commit localizado. Las sondas son `rg` textual, no AST: sirven de orden de magnitud.
