# Guía de reglas de cerco (0.39.0)

Cada regla: qué detecta, un ejemplo mínimo, el refactoring que pide, qué **no** es arreglo y la producción de la
gramática (`wiki/plans/cerco-reglas-oop-gramatica.md`, P01–P24) con la que se relaciona.

- **Fuentes**: `RuleCatalog` / `CandidateCatalog`, la `RuleCard` de cada regla (`src/test/resources/golden/rule-cards.txt`),
  las fichas de `doc/reglas/` y el corpus `src/test/resources/golden/corpus/smells/<Clase>/<caso>/`.
- **Ejemplos**: salvo aviso, el "antes" es el fixture del corpus (indicado entre corchetes), desplegado y a veces
  recortado. El "después" es mío: ilustra el refactoring, no sale de ningún test.
- **Marcas**: sin marca = activa (58, frenan el gate). **[candidata]** = solo la mide `cerco:survey` (17: 12 con
  sección acá y 5 del paso 2 en la última sección). **[retirada]** = ya no existe. **[con sello]** = solo corre si el
  proyecto sella su superficie (2, fuera de las 58).
- **Umbrales**: los que dice la ficha de cada regla en 0.39.0.

| Familia | Activas | Candidatas |
|---|---|---|
| 1. Despacho y polimorfismo | 14 | 3 (+1 retirada) |
| 2. Comportamiento con su dueño | 12 | 6 (+1 retirada) |
| 3. Ausencia y null | 4 | 1 |
| 4. Datos y valores | 5 | — |
| 5. Colecciones | 4 | 1 |
| 6. Herencia y conformidad | 2 | — |
| 7. Techos de tamaño | 8 | — |
| 8. Nombres | 2 | — |
| 9. Acoplamiento y paquetes | 1 | — |
| 10. Superficie sellada | (2 con sello) | — |
| 11. Proceso (honestidad y duplicación) | 6 | 1 |

---

## 1. Despacho y polimorfismo

Las seis primeras son una sola idea (P01: el mensaje elige) vista en seis disfraces, y por eso cada una nombra a las
otras en su "no es arreglo". `no-type-code`, `no-switch`, `no-conditional-chain` y `enum-decided-outside` comparten
diagnóstico: cerco lee las ramas y propone el modelo según lo que hacen (dato del enum, cuerpo por constante, State,
Null Object, tipo para el valor, Command, tipo propio en el borde).

### `no-instanceof`

**Detecta**: `instanceof` (con o sin patrón) y comparación de `getClass()`: despacho por tipo desde afuera del tipo.

```java
// antes [NewRulesTest/aFamilyOfTheProjectTestedFromTwoMembersOutsideIt]
class Use { int size(Ref r) { return r instanceof Reg ? 1 : 2; } }
```

**Refactoring**: *Replace Conditional with Polymorphism* (método en el tipo común). Si la familia se pregunta en
varios lugares o no puede ver al módulo que pregunta: *Visitor*. Si el tipo es de biblioteca: tipo propio en el borde.

```java
// después
interface Ref { int size(); }
class Reg implements Ref { public int size() { return 1; } }
class Mem implements Ref { public int size() { return 2; } }
class Use { int size(Ref r) { return r.size(); } }
```

**No es arreglo**: `getClass()`, un `kind()` enum con `switch`, un `isX()` por subtipo, un mapa por `Class`, un
`switch` sellado: la misma prueba, mudada. **Gramática**: P01 (y P06 cuando lo probado es un parámetro: despacho doble).

### `no-type-code`

**Detecta**: `getClass()` usado para algo más que un nombre en un mensaje, o un código de tipo (`getNodeType()`,
`getKind()`, `getTagName()`, nombre de clase) comparado con `==` / `equals`.

```java
// antes [NewRulesTest/typeCodesComparedAndClassesInspected]
boolean f(Node n, Element e) {
  boolean a = n.getNodeType() == Node.ELEMENT_NODE;
  return a || "a".equals(e.getTagName());
}
```

**Refactoring**: *Replace Type Code with Subclasses*; si el código es de una biblioteca (DOM, Swing), envolver una
vez en el borde con un tipo propio y despachar sobre ese.

```java
// después: el borde traduce una sola vez; el resto pregunta al tipo propio
interface Tag { boolean isLink(); }
final class Anchor implements Tag { public boolean isLink() { return true; } }
final class Plain implements Tag { public boolean isLink() { return false; } }
```

**No es arreglo**: mapa de lambdas con las mismas constantes, cadena de `Optional.or`, partir el `switch` en dos.
**Gramática**: P01.

### `no-cast`

**Detecta**: cast a tipo referencia, `Type.class.cast(x)`, `Type.class::cast`. El cast de primitivos no cuenta.

```java
// antes [NewRulesTest/castsInEveryDisguise]
class A { Object o;
  A() { String s = (String) o; Object e = Element.class.cast(o);
        Stream.of(o).map(Element.class::cast).count(); } }
```

**Refactoring**: declarar el tipo que se necesita "todo el camino" (campo, parámetro, retorno, genérico), o *Move
Method* al tipo para que nadie tenga que estrecharlo.

```java
// después
class A { private final String text; private final Element element;
  A(String text, Element element) { this.text = text; this.element = element; } }
```

**No es arreglo**: un método genérico que castea adentro, o un `instanceof` con patrón. **Gramática**: P01.

### `no-type-keyed-map`

**Detecta**: `Map` cuya clave es `Class` (registro de handlers por tipo, service locator): un `switch` de tipos
guardado como datos, que además obliga a castear lo que devuelve.

```java
// antes [NewRulesTest/mapsKeyedByClass]
class A { Map<Class<?>, Runnable> byType = new HashMap<>();
  void f(Map<Class<? extends A>, A> m) {} }
```

**Refactoring**: *Replace Conditional with Polymorphism* (el comportamiento va en el tipo), o *Visitor* si hay 2+
operaciones sobre la misma familia.

```java
// después
interface Shape { void draw(Canvas c); }          // cada tipo hace lo suyo; no hay tabla
```

**No es arreglo**: mapa por nombre o por un enum de los tipos. **Gramática**: P01, P06.

### `no-switch`

**Detecta**: todo `switch` (sentencia o expresión) sobre enum, tipo o código.

```java
// antes [ReadingsTest/casesThatOnlyAnswerAValue..., adaptado]
int width(Dock dock) { return switch (dock) { case TOP -> 4; case BOTTOM -> 3; default -> 0; }; }
```

**Refactoring**: según lo que hagan los casos. Solo contestan un valor: campo del enum. Hacen trabajo distinto:
cuerpo por constante o subtipos (*Replace Conditional with Polymorphism*). Reasignan lo que prueban: *State*. Los
casos son textos: tipo o enum para el valor; si nombran pedidos, *Command*.

```java
// después
enum Dock { TOP(4), BOTTOM(3), NONE(0);
  private final int width; Dock(int width) { this.width = width; }
  int width() { return width; } }
```

**No es arreglo**: igual que `no-type-code`. Un decodificador de borde que tiene que ser tabla es exención firmada
por una persona. **Gramática**: P01; P16 cuando las ramas hacen `new` de tipos distintos.

### `no-conditional-chain`

**Detecta**: cadena `if / else if` de 3 o más ramas (dos ramas —guarda más lo que el método hace— pasan).

```java
// antes [NewRulesTest/ifChainsOfThreeOrMore]
int f(int x) { if (x == 1) { return 1; } else if (x == 2) { return 2; } else { return 3; } }
```

**Refactoring**: el mismo abanico que `no-switch`; acá los casos son números sueltos, o sea *Replace Type Code with
Class*: un tipo o enum para el valor, que es dueño de lo que la cadena decide.

```java
// después
enum Speed { SLOW(1), NORMAL(2), FAST(3);
  private final int steps; Speed(int steps) { this.steps = steps; }
  int steps() { return steps; } }
```

**No es arreglo**: mapa de lambdas, `Optional.or` encadenado, la cadena partida en dos métodos. **Gramática**: P01, P03.

### `enum-decided-outside`

**Detecta**: las mismas constantes de un enum decididas en varios lugares de **un** archivo.

```java
// antes [NewRulesTest/theSameConstantsDecidedOverInSeveralPlaces]
class A { Dock dock;
  int f() { switch (dock) { case TOP -> { return 1; } case BOTTOM -> { return 2; } default -> { return 0; } } }
  int g() { return switch (dock) { case BOTTOM -> 3; case TOP -> 4; default -> 0; }; } }
```

**Refactoring**: *Move Method* al enum (método, campo por constante o cuerpo por constante).

```java
// después
enum Dock { TOP(1, 4), BOTTOM(2, 3), NONE(0, 0); /* row(), span() */ }
class A { Dock dock; int f() { return dock.row(); } int g() { return dock.span(); } }
```

**No es arreglo**: lo de `no-switch`. **Gramática**: P03 (misma pregunta en varios métodos).

### `enum-decided-across`

**Detecta**: las constantes de un enum **del proyecto** decididas (`switch`, `==`) en 2+ miembros de cualquier
archivo. Es la versión de proyecto de la anterior.

```java
// antes [NewRulesTest/theConstantsOfOneEnumDecidedInTwoMembersOfDifferentFiles]
enum Kind { CHOICE, NUMBER, SWITCH }
class Rows { int f(Knob k) { switch (k.kind()) { case CHOICE: return 1; case NUMBER: return 2; default: return 3; } } }
class Settings { boolean g(Knob k) { return k.kind() == Kind.SWITCH; } }
```

**Refactoring**: comportamiento en el enum; si el enum es el modo entre el que un objeto cambia, *State*.

```java
// después
enum Kind { CHOICE(1, false), NUMBER(2, false), SWITCH(3, true);
  /* campos */ int rows() { return rows; } boolean toggles() { return toggles; } }
class Rows { int f(Knob k) { return k.rows(); } }   // Knob delega en su Kind
```

**No es arreglo**: mapa por las constantes, `EnumMap` de lambdas, el `switch` mudado a un helper. **Gramática**: P03.

### `state-asked-across-methods`

**Detecta**: un campo probado (como flag o contra constantes con nombre) en 3+ métodos de su propia clase.

```java
// antes [CandidatesTest/aFieldTestedInThreeMethodsIsAStateOrAKind]
class Deck { boolean playing; int n;
  void press() { if (playing) { n++; } playing = !playing; }
  void eject() { if (!playing) { n = 0; } }
  int light()  { return playing ? 1 : 0; } }
```

**Refactoring**: el campo cambia en vida → *Replace Conditional with State*; se fija al construir (`final Kind kind`
del mismo fixture) → *Strategy* o subclase elegida una vez donde se crea.

```java
// después
interface Transport { Transport press(Deck d); void eject(Deck d); int light(); }
final class Playing implements Transport {
  public Transport press(Deck d) { d.count(); return new Stopped(); }
  public void eject(Deck d) { }
  public int light() { return 1; } }
class Deck { private Transport transport = new Stopped();
  void press() { transport = transport.press(this); }
  void eject() { transport.eject(this); }
  int light()  { return transport.light(); } }
```

**No es arreglo**: un enum en lugar del boolean con las mismas pruebas; las pruebas juntadas en un privado que todos
llaman. **Gramática**: P03 (alternativas guardadas).

### `flag-argument`

**Detecta**: método no privado que ramifica sobre su propio parámetro `boolean`.

```java
// antes [CandidatesTest/aBooleanParameterThatPicksWhatTheMethodDoes]
class Deck { void play(boolean fast) { if (fast) { skip(); } else { roll(); } }
             int speed(boolean fast) { return fast ? 2 : 1; } }
```

**Refactoring**: *Replace Parameter with Explicit Methods*; si el flag es el estado de algo, decide el objeto que
tiene ese estado y el parámetro desaparece.

```java
// después
class Deck { void playFast() { skip(); } void play() { roll(); } }
```

**No es arreglo**: enum de dos constantes con el mismo `if` (lo ve `enum-decided-across`), o una sobrecarga que pasa
el literal. **Gramática**: P11 (cambio pedido por su nombre), P03.

### `visitor-handed-parts`

**Detecta**: llamada a un visitante que pasa `this` **junto con** otros argumentos: el objeto se desarma para el
visitante en vez de ser visitado.

```java
// antes [NewRulesTest/aVisitorHandedTheObjectInPartsIsNotVisited]
class Line implements View { StringBuilder text; int width;
  public void accept(ViewVisitor visitor) { visitor.inputLine(this, text.toString(), width, text::append); } }
```

**Refactoring**: *Visitor* canónico: `visitX(X)` recibe solo la instancia y le pregunta por su interfaz; lo de
adentro se recorre con visitas anidadas.

```java
// después
class Line implements View {
  public void accept(ViewVisitor visitor) { visitor.inputLine(this); }
  String text() { return text.toString(); } int width() { return width; } void type(char c) { text.append(c); } }
```

**No es arreglo**: getters al lado del visitante, o un método del visitante por dato. **Gramática**: P05.

### `one-accept`

**Detecta**: un tipo con varios métodos `accept…` que reciben visitantes: cada uno extra abre una parte de su
estructura a quien quiera recorrerla.

```java
// antes [NewRulesTest/aTypeWithSeveralAcceptsIsWalkedFromOutside]
class Window {
  public void accept(ViewVisitor v) { for (Placement p : all) p.accept(v); }
  public void acceptChildren(ChildVisitor v) { } }
```

**Refactoring**: un solo `accept` que visita al elemento y hace que sus partes acepten al visitante; el visitante al
que no le interesa una parte no hace nada al visitarla.

```java
// después
class Window {
  public void accept(ViewVisitor v) { v.window(this); for (Placement p : all) p.accept(v); } }
```

**No es arreglo**: getter de las partes, o un iterador sobre ellas. **Gramática**: P05.

### `family-asked-has-operation`

**Detecta**: una familia del proyecto de 3+ subtipos a la que se le pregunta el tipo (`instanceof`, cast) desde 2+
miembros de afuera, y que no ofrece operación ni `accept` que conteste eso. Un hallazgo por familia, en la raíz; los
miembros que preguntan van en el detalle. Adoptada en 0.39.0 en reemplazo de `hierarchy-asked-from-outside`.

```java
// antes [ModelCandidatesTest/aFamilyAskedFromTwoMembersOutsideItLacksAnOperation]
interface Shape {}   class Round implements Shape {}   class Square implements Shape {}   class Star implements Shape {}
class Paint { int areaOf(Shape s) { return s instanceof Round ? 1 : 2; }
              int areaTwice(Shape s) { if (s instanceof Square) { return 4; } return ((Star) s).hashCode(); } }
class Draw { int corners(Shape s) { return s instanceof Square ? 4 : 0; } }
```

**Refactoring**: los miembros que preguntan viven en el módulo de la familia → *Replace Type Test with Polymorphism*:
la operación en la raíz, implementada por cada subtipo (el mensaje sugiere el nombre, acá `area()`). Alguno vive en
otro módulo, o la familia ya acepta un visitante → un *Visitor* que la familia acepta, o el caso agregado al que ya
acepta.

```java
// después
interface Shape { int area(); int corners(); }
class Round implements Shape { public int area() { return 1; } public int corners() { return 0; } }
```

**No es arreglo**: `isCircle()` o `kind()` por subtipo, un `switch` sobre una familia sellada, un `accept` por parte
que cada llamador sigue desarmando. **Gramática**: P01, P05.

### `total-visitor`

**Detecta**: un visitante del proyecto (por forma: una interfaz que un miembro de una familia recibe sola, con 2+
operaciones de un miembro de esa familia) que deja visitas vacías por `default`. Un subtipo nuevo, o un visitante
que se olvida de uno, compila y no hace nada. Adoptada en 0.39.0.

```java
// antes [ModelCandidatesTest/aVisitorThatLeavesVisitsEmptyByDefault]
interface Look { void visit(Round r); default void visit(Square s) {} default void visit(Star s) {} }
```

**Refactoring**: no es un refactoring sino una obligación: cada visita sin cuerpo, y el visitante que de verdad no
hace nada en un caso lo dice en su propio cuerpo.

```java
// después
interface Look { void visit(Round r); void visit(Square s); void visit(Star s); }
```

**No es arreglo**: un adaptador abstracto con los mismos cuerpos vacíos (salida abierta, en la ficha), o un `default`
que tira. **Gramática**: P05.

### `dispatch-by-key` [candidata]

**Detecta**: un mapa de clave a función (`Map<K, Runnable|Function|…>`, campo o local): un `switch` guardado como
datos. Es la salida habitual de `no-switch`.

```java
// antes [CandidatesTest/aSwitchKeptAsAMapOfCode]
class Core { Map<String, Runnable> commands = new HashMap<>();
  void f() { Map<Kind, Function<Integer, Integer>> byKind = new EnumMap<>(Kind.class); } }
```

**Refactoring**: claves de un enum del proyecto → comportamiento en las constantes; textos que nombran pedidos →
*Command* (un tipo cuyas instancias se registran bajo su nombre).

```java
// después
interface Command { String name(); void run(Core core); }
final class Reset implements Command { public String name() { return "reset"; } public void run(Core c) { c.reset(); } }
```

**No es arreglo**: la misma tabla armada por un método en vez de guardada en un campo, o un `EnumMap`.
**Gramática**: P07 (comportamiento enchufable: el límite son 2+ funciones que varían juntas), P16. En el
autochequeo de cerco está retenida (`HELD_CANDIDATES`).

### `walked-by-the-visitor` [candidata]

**Detecta**: un método `visit` que hace que lo visitado acepte de nuevo un visitante: el visitante elige qué partes
recorrer.

```java
// antes [NewRulesTest/aVisitorThatDrivesTheWalkIsACandidate]
class AtFocus implements ViewVisitor {
  public void window(Window window) { window.acceptViews(this); }
  public void label(Label label) { label.text(); } }
```

**Refactoring**: el recorrido es del elemento (par de `one-accept`): su único `accept` recorre las partes y cada
visitante las recibe.

```java
// después
class AtFocus implements ViewVisitor {
  public void window(Window window) { }            // las vistas llegan solas
  public void label(Label label) { label.text(); } }
```

**No es arreglo**: un getter de las partes llamado desde el visitante. **Gramática**: P05.

### `constant-argument` [candidata]

**Detecta**: todas las llamadas del proyecto a un método pasan el mismo literal en un parámetro: una variación (y
casi siempre una rama) que el modelo no tiene.

```java
// antes [CandidatesTest/aParameterEveryCallPassesTheSameLiteralFor]
class Buffer { int read(int[] out, int count, boolean stereo) { return stereo ? 2 : 1; } }
class Player { void a(Buffer b, int[] o) { b.read(o, 10, true); }
               void b(Buffer b, int[] o, int n) { b.read(o, n, true); } }
```

**Refactoring**: *Remove Parameter* y borrar la rama muerta. No son dos métodos: al segundo no lo llama nadie.

```java
// después
class Buffer { int read(int[] out, int count) { return 2; } }
```

**No es arreglo**: una constante, o una sobrecarga por defecto que pasa el mismo literal. **Gramática**: ninguna
directa (es el reverso de `flag-argument`: P11).

### `hierarchy-asked-from-outside` [retirada en 0.39.0]

**Detectaba**: los subtipos de una jerarquía del proyecto probados (`instanceof`, cast) en 2+ miembros de afuera. Es
`no-instanceof` contado por familia: señala la operación que le falta a la familia, no cada prueba.

```java
// [NewRulesTest/aFamilyOfTheProjectTestedFromTwoMembersOutsideIt]: hoy lo ve `family-asked-has-operation`, en `Ref`
interface Ref { void accept(RefVisitor v); }   class Reg implements Ref {}   class Mem implements Ref {}
class Use { int size(Ref r) { return r instanceof Reg ? 1 : 2; }
            Mem memory(Ref r) { return (Mem) r; } }
class Two { boolean pair(Ref r) { return r instanceof Ind; } }
```

**Refactoring**: los lugares hacen lo mismo → método en el tipo común; hacen cosas distintas, o la familia no puede
depender de su módulo → un *Visitor* por lugar (acá `Ref` ya acepta `RefVisitor`: se reusa). Si lo probado es un rol,
método que todos contestan con la respuesta vacía en la raíz.

```java
// después
final class SizeOf implements RefVisitor<Integer> {
  public Integer reg(Reg r) { return 1; } public Integer mem(Mem m) { return 2; } }
```

**No es arreglo**: `kind()`, `isX()` por subtipo, mapa por `Class`, `switch` sellado, las pruebas en un helper.
**Gramática**: P05 (y P01).

**Por qué se retiró**: la reemplaza `family-asked-has-operation` (D4 del plan del paso 2, decisión del usuario el
2026-12-07): la misma pregunta contada por familia, con la condición de que no haya operación ni `accept` que la
conteste; en oozx, 54 lugares pasan a 3 familias. Era candidata, así que ninguna línea de base la tenía; una autopsia
que la pidió queda contestada por la nueva. Ficha: `doc/reglas/hierarchy-asked-from-outside.md`.

---

## 2. Comportamiento con su dueño

La producción de fondo es P08 (el método habla de su receptor) y, para los cambios de estado, P11 (el cambio se pide
por su nombre). La gramática **no** prohíbe el setter ni el getter (§1.7): estas reglas atajan lo que el llamador
*hace* con ellos.

### `no-static-method`

**Detecta**: método `static` no privado. Exceptuados: `main` y las fábricas del propio tipo (devuelven ese tipo o un
`Optional` de él, o llevan prefijo `of`, `from`, `parse`, `create`, `valueOf`, `copyOf`).

```java
// antes [RulesTest/staticMethodsExceptMainAndFactories]
class A { static A of(int x) { ... }                 // fábrica: pasa
          public static int count() { return 1; } }  // procedimiento: hallazgo
```

**Refactoring**: *Move Method* al tipo cuyos datos usa; si calcula sobre primitivos o textos con significado,
*Introduce Value Object* dueño de la cuenta.

```java
// después
class Tally { private final List<A> all; int count() { return all.size(); } }
```

**No es arreglo**: un singleton, o una instancia sin estado que hace lo mismo (la ve `method-ignores-its-object`).
**Gramática**: P08; P14 para la excepción de fábricas (§4.2 discute que sea por prefijo).

### `no-public-mutable-field`

**Detecta**: campo de instancia `public` no `final`.

```java
// antes [RulesTest/publicMutableInstanceFieldsOnly]
class A { public int a; public final int b = 1; private int d; }   // solo `a`
```

**Refactoring**: *Encapsulate Field* **más** *Move Method*: el campo privado y un método que hace lo que los
llamadores hacían con él. Si solo es dato inmutable, `record`.

```java
// después
class Counter { private int count; void tick() { count++; } boolean reached(int limit) { return count >= limit; } }
```

**No es arreglo**: getter y setter triviales (el estado se sigue cambiando desde afuera; lo ven las reglas de abajo).
**Gramática**: P08, P11.

### `no-mutable-static`

**Detecta**: campo `static` no `final`: estado global sin dueño.

```java
// antes [RulesTest/mutableStaticsButNotConstantsNorInterfaceFields]
class A { static int n; static final int K = 1; private static volatile String s; }   // `n` y `s`
```

**Refactoring**: campo de instancia del objeto dueño, que se le pasa a quien lo necesita (inyección por
constructor). Una constante verdadera es `static final`.

```java
// después
class Session { private int n; void count() { n++; } }
class Worker { private final Session session; Worker(Session session) { this.session = session; } }
```

**No es arreglo**: un singleton con el mismo estado. **Gramática**: P08 (y P13 para la constante).

### `flag-driven-from-outside`

**Detecta**: otra clase llama al setter desnudo de un campo `boolean` con `true` o `false` literal.

```java
// antes [NewRulesTest/flagsSwitchedFromAnotherClass]
class State { private boolean pending; void setPending(boolean pending) { this.pending = pending; } }
class Cpu { void run(State s) { s.setPending(false); } }
```

**Refactoring**: método con el nombre de la transición y consulta para lo que el flag decide; sin setter. Si el flag
es un modo, *State*.

```java
// después
class State { private boolean pending;
  void interruptTaken() { pending = false; } void interruptRaised() { pending = true; } boolean mustInterrupt() { return pending; } }
```

**No es arreglo**: un `isX()` que envuelve el getter, o el setter con otro nombre (`markPending(boolean)`: lo ve
`flag-argument`). **Gramática**: P11 (par de métodos sin argumento en lugar de `setX(boolean)`).

### `ask-then-tell`

**Detecta**: un `if` le pregunta una propiedad a otro objeto y adentro le setea esa misma propiedad.

```java
// antes [NewRulesTest/askingAnotherObjectThenSettingWhatWasAsked]
if (s.isHalted()) { s.setHalted(false); s.getPc().increment(); }
```

**Refactoring**: *Tell, Don't Ask* / *Move Method*: el dueño chequea y cambia su propio estado.

```java
// después
s.wake();
class State { void wake() { if (halted) { halted = false; pc.increment(); } } }
```

**No es arreglo**: igual que la anterior: el llamador sigue decidiendo. **Gramática**: P11, P08.

### `property-shuffle`

**Detecta**: una propiedad de otro objeto seteada con **otra** propiedad del mismo objeto.

```java
// antes [NewRulesTest/movingOneOfAnotherObjectsPropertiesIntoAnother]
s.setIff1(s.isIff2());
```

**Refactoring**: *Move Method*: la transición con nombre va en el objeto. Si las dos propiedades guardan el mismo
hecho, una sola y la otra derivada.

```java
// después
s.leaveNmi();
class State { void leaveNmi() { iff1 = iff2; } }
```

**No es arreglo**: getter envuelto o setter renombrado. **Gramática**: P11.

### `notified-by-caller`

**Detecta**: setter sobre otro objeto seguido del `notify…` / `fire…` / `publish…` propio del llamador.

```java
// antes [NewRulesTest/aChangeOfAnotherObjectAnnouncedByTheCaller]
void f(boolean p) { loop.setPaused(p); notifyPaused(p); }
```

**Refactoring**: *Observer* con el aviso dentro del mutador: avisa quien cambia, y el que avisaba se suscribe.

```java
// después
class Loop { void pause() { paused = true; listeners.forEach(l -> l.paused(this)); } }
class A { A(Loop loop) { loop.listen(this::showPaused); } }
```

**No es arreglo**: un privado en el llamador que hace el par: los demás llamadores siguen teniendo que acordarse.
**Gramática**: P11 (el aviso sale de quien cambia).

### `borrowed-mode`

**Detecta**: el modo de otro objeto guardado en un local, cambiado y restaurado desde el local.

```java
// antes [NewRulesTest/anotherObjectsModeSavedSwitchedAndSetBack]
boolean was = r.isListening(); r.setListening(false); r.write(v); r.setListening(was);
```

**Refactoring**: *Execute Around Method*: una operación del dueño que hace el trabajo y se restaura sola.

```java
// después
r.writeUnheard(v);
class R { void writeUnheard(int v) { boolean was = listening; listening = false;
                                    try { write(v); } finally { listening = was; } } }
```

**No es arreglo**: un privado del llamador que guarda y restaura. **Gramática**: P19.

### `reached-through`

**Detecta**: llamadas a través de un campo de otro objeto (`a.b.m()`) desde 2+ miembros.

```java
// antes [NewRulesTest/aFieldOfAnotherObjectReachedThroughFromTwoMembers]
class Core { Speccy speccy;
  void pause()  { speccy.loop.setPaused(true); }
  void resume() { speccy.loop.setPaused(false); } }
```

**Refactoring**: *Hide Delegate* (`a` ofrece la operación y delega); si los llamadores solo quieren `b`, darles `b`.

```java
// después
class Core { private final Loop loop; void pause() { loop.pause(); } void resume() { loop.resume(); } }
```

**No es arreglo**: getter en lugar del campo (`a.getB().m()`) o un local con `a.b`: el mismo camino. Hoy la regla
solo ve campos; la cadena por getters es la huella de P21 todavía sin regla. **Gramática**: P21.

### `data-without-behaviour`

**Detecta**: un miembro le pide 3+ cosas a un objeto del proyecto que solo tiene campos y accesores.

```java
// antes [CandidatesTest/dataInOneClassAndTheWorkInAnother]
class State { int a, b, c; int getA() { return a; } int getB() { return b; } int getC() { return c; } }
class Saver { int save(State s) { return s.getA() + s.getB() + s.getC(); } }
```

**Refactoring**: *Move Method* a la clase que tiene los datos (el `Model` del mismo fixture ya tiene `sum()` y pasa).

```java
// después
class State { private int a, b, c; int checksum() { return a + b + c; } }
class Saver { int save(State s) { return s.checksum(); } }
```

**No es arreglo**: helper estático que recibe el objeto, o leer los getters a locales primero. **Gramática**: P08 (b).

### `state-without-behaviour`

**Detecta**: clase con campos de instancia cuyos métodos solo los leen, setean o comparan (o no tiene ninguno).
Pasan por forma: excepciones, records y clases con todos los campos `final` y sin setter.

```java
// antes [GrammarCandidatesTest/aTypeOfStateWithoutBehaviour]
class Bean { int a; String b;
  int getA() { return a; } void setA(int a) { this.a = a; } String getB() { return b; }
  public boolean equals(Object o) { return o == this; } }
```

**Refactoring**: *Move Method* hacia acá: buscar quién lee estos campos para decidir o calcular y traerlo.

```java
// después
class Margin { private int a; private final String unit;
  Margin widened(int by) { return new Margin(a + by, unit); } String shown() { return a + unit; } }
```

**No es arreglo**: un `describe()` o `toString()` que nadie llama (`unused-member`). Es el lado "dueño" de
`data-without-behaviour` (que mira al cliente). **Gramática**: P08 (b): clases de solo datos, 2,0 % del corpus.

### `condition-repeated`

**Detecta**: la misma condición, compuesta de 2+ respuestas de otros objetos, escrita en 2+ miembros.

```java
// antes [CandidatesTest/theSameQuestionComposedInSeveralMembers]
int a(Frame w)  { return w.isAttached() && w.machine() == null ? 1 : 0; }
void b(Frame w) { if (w.isAttached() && w.machine() == null) { } }
```

**Refactoring**: *Extract Method* + *Move Method*: una consulta con nombre en el objeto que tiene las respuestas.

```java
// después
class Frame { boolean isIdle() { return attached && machine == null; } }
```

**No es arreglo**: predicado estático que recibe el objeto, o un `boolean` local con la misma expresión.
**Gramática**: P03 (Query Method hacia afuera), P08.

### `set-from-outside` [candidata]

**Detecta**: un método llama 3+ setters del proyecto sobre un mismo objeto ajeno (los de biblioteca no cuentan).

```java
// antes [NewRulesTest/threeOfTheProjectsSettersOnOneObjectButNotLibrarySetters]
void load(Z z, State s) { z.setA(s.getA()); z.setB(s.getB()); z.setC(s.getC()); z.setD(1); }
```

**Refactoring**: constructor o método que recibe lo que recibían los setters; si todo viene de otro objeto (copia
propiedad por propiedad), el destino toma del origen en una llamada.

```java
// después
void load(Z z, State s) { z.restore(s); }
```

**No es arreglo**: un builder que llama los mismos setters, o los setters mudados a un helper. **Gramática**: P14
(nace válido), P15 (conversión en un extremo), P11.

### `unpacked-at-the-call` [candidata]

**Detecta**: una llamada recibe 3+ partes de un mismo objeto del proyecto.

```java
// antes [CandidatesTest/anObjectTakenApartForACall]
set(s.getA(), s.getB(), s.pc, o.x());
```

**Refactoring**: *Preserve Whole Object*; si lo que se hace con las partes es una sola cosa, *Move Method*.

```java
// después
set(s, o.x());      // o mejor: s.loadInto(target)
```

**No es arreglo**: un record armado en el lugar con los mismos getters, o los getters a locales. **Gramática**: P08,
P09. El paso 2 la usa de contrapeso del "objeto de parámetros mudo".

### `said-in-two-calls` [candidata]

**Detecta**: los mismos dos métodos del proyecto llamados uno tras otro sobre un objeto en 3+ miembros.

```java
// antes [CandidatesTest/twoCallsThatAlwaysGoTogether]
void a(Loop loop) { loop.stop(); loop.clear(); }
void b(Loop l)    { l.stop(); l.clear(); }
void c(Loop loop) { loop.stop(); loop.clear(); loop.go(); }
```

**Refactoring**: *Extract Method* + *Move Method* al receptor: un método con el nombre de lo que logra el par.

```java
// después
class Loop { void halt() { stop(); clear(); } }
```

**No es arreglo**: un helper fuera del objeto que hace las dos llamadas. **Gramática**: P19 (la gramática anota que
esta candidata "no rinde" en las muestras).

### `told-one-by-one` [candidata]

**Detecta**: 3+ sentencias seguidas hacen la misma llamada sobre objetos distintos.

```java
// antes [CandidatesTest/theSameThingSaidToEachByHand]
class Machine { Part cpu, ula, sound; void reset() { cpu.reset(); ula.reset(); sound.reset(); } }
```

**Refactoring**: *Observer* (se registran y se les dice una vez) o *Composite* (partes de una cosa que pasa la
llamada).

```java
// después
class Machine { private final Parts parts; void reset() { parts.reset(); } }
class Parts implements Part { private final List<Part> all; public void reset() { all.forEach(Part::reset); } }
```

**No es arreglo**: un privado con la misma fila de llamadas, o un array literal recorrido en el lugar.
**Gramática**: P11 (aviso), P10.

### `method-ignores-its-object` [candidata]

**Detecta**: más de un décimo de los métodos propios de un tipo no usan nada de su objeto (ni campo, ni `this`, ni
otro método). Cuentan métodos de instancia con cuerpo que hace algo, sin `@Override`; no mira interfaces.

```java
// antes [GrammarCandidatesTest/aTypeWhoseMethodsIgnoreTheirObject]
class A { int n; int m0() { n++; return n; } /* m1..m3 iguales */
  int twice(int x) { int y = x * 2; return y; } }      // 1 de 5
```

**Refactoring**: *Move Method* al tipo sobre el que trabaja, o darle a eso un tipo propio.

```java
// después
record Amount(int value) { Amount twice() { return new Amount(value * 2); } }
```

**No es arreglo**: leer un campo sin usarlo, o volverlo `private static`. **Gramática**: P08 (a): 3,4 % en el
corpus. El paso 2 (F3–F4) la afina con tipos resueltos y mensaje "mové X a Y".

### `static-filled-by-instances` [candidata]

**Detecta**: un constructor o método de instancia modifica un campo `static` de su propio tipo (incluye
`static final` mutable: `codes.put(...)`).

```java
// antes [CandidatesTest/aStaticFieldThatInstancesChange]
class Keys { static final Map<Integer, Integer> codes = new HashMap<>(); static int made;
  Keys() { codes.put(1, 2); made++; } }
```

**Refactoring**: campo de instancia si cada una necesita el suyo; si es uno para todas, un objeto dueño creado una
vez y entregado a cada instancia.

```java
// después
class Keys { private final Codes codes; Keys(Codes codes) { this.codes = codes; codes.learn(1, 2); } }
```

**No es arreglo**: un método estático al que las instancias llaman para escribir lo mismo. **Gramática**: P08.
Cubre lo que `no-mutable-static` no ve (el `static final` que muta).

### `middle-man` [retirada en 0.36.0]

**Detectaba**: clase con 3+ métodos que solo pasan la llamada a un mismo campo.

```java
// [CandidatesTest/aClassThatOnlyPassesCallsOn]: hoy NO es hallazgo
class Front { private final Back back = new Back();
  void a() { back.a(); } int b() { return back.b(); } void c(int n) { back.c(n); } }
```

**Por qué se retiró**: la gramática trata el reenvío como **mecanismo** (P21: 5,7 % de los métodos del corpus es
reenvío puro a una variable): delegar es como un objeto usa a otro. Proponía *Remove Middle Man*; hoy no se propone
nada. La medida sigue en el espejo de `survey` (`fwd-field%`, `fwd-self%`). Ficha: `doc/reglas/middle-man.md`.

---

## 3. Ausencia y null

Producción P04: la ausencia se decide una vez, donde nace. Las tres reglas de `Optional` / centinela comparten
"no es arreglo": **cualquiera de las otras dos**, o un `boolean found` que viaja junto al valor.

### `no-null-return`

**Detecta**: `return null`.

```java
// antes [NewRulesTest/nullReturnsAndSuppressedWarnings]
class A { Object f() { return null; } }
```

**Refactoring**: *Introduce Null Object* / *Special Case* cuando la ausencia es un caso del dominio; `Optional` o
colección vacía cuando no; si es "null hasta que llegue algo", hacerlo obligatorio o partir el objeto en dos fases.
Un visitante sin nada que devolver no es `Visitor<Void>`: se le da tipo de resultado.

```java
// después
interface Tape { void play(); }
final class NoTape implements Tape { public void play() { } }
class Deck { Tape loaded() { return tape; } }      // nunca null: empieza en new NoTape()
```

**No es arreglo**: un `Optional` desenvuelto con `get()` por cada llamador, o un valor centinela. **Gramática**: P04.

### `absence-as-state`

**Detecta**: un campo comparado con `null` en 2+ métodos de su clase.

```java
// antes [NewRulesTest/aFieldAskedForNullInTwoMethods...]
class A { private Window window;
  void open()  { if (window != null) window.show(); }
  void close() { if (this.window == null) return; } }
```

**Refactoring**: decidir qué es la ausencia. Siempre presente en uso → argumento del constructor. Opcional de
verdad → *Null Object*. Una fase → un objeto por fase (*State*), el segundo construido desde el primero.

```java
// después
class A { private final Window window;            // NoWindow cuando no hay
  A(Window window) { this.window = window; }
  void open() { window.show(); } void close() { window.hide(); } }
```

**No es arreglo**: un `Optional` probado con `isPresent` / `ifPresent` en los mismos métodos, o un `hasX()`.
**Gramática**: P04, P03.

### `optional-asked`

**Detecta**: se le pregunta a un `Optional` si está y después se lo toma con `get()` / `orElseThrow()`.

```java
// antes [GrammarCandidatesTest/anOptionalAskedAndThenTaken]
String f(Optional<String> o) { if (o.isPresent()) { return o.get(); } return ""; }
```

**Refactoring**: decir qué pasa en cada caso donde está el `Optional` (`map`, `orElseGet`, `ifPresentOrElse`, `or`),
o un objeto para "sin respuesta".

```java
// después
String f(Optional<String> o) { return o.orElse(""); }
```

**No es arreglo**: `orElse(null)` y preguntar por null; un centinela. **Gramática**: P04 (`detect:ifNone:`).

### `optional-to-null`

**Detecta**: `orElse(null)`.

```java
// antes [GrammarCandidatesTest/anOptionalTurnedBackIntoNull]
String f(Optional<String> o) { return o.orElse(null); }
```

**Refactoring**: decidir acá qué significa no tener respuesta, o pasar el `Optional` tal cual.

```java
// después
Optional<String> f(Optional<String> o) { return o.map(String::trim); }
```

**No es arreglo**: las otras dos del trío. **Gramática**: P04.

### `sentinel-returned` [candidata]

**Detecta**: método que devuelve `int`, `long` o `String` y retorna un literal negativo o `""` en un lugar y otra
cosa en otro. `orElse("")` no cuenta: ahí la ausencia se decide donde nace.

```java
// antes [GrammarCandidatesTest/aSentinelReturnedAlongsideTheAnswer]
int find(int[] xs, int x) { for (int i = 0; i < xs.length; i++) { if (xs[i] == x) { return i; } } return -1; }
```

**Refactoring**: `Optional` / `OptionalInt`, recibir la alternativa (default o callback, al estilo `at:ifAbsent:`),
o *Special Case*.

```java
// después
<T> T find(int x, IntFunction<T> found, Supplier<T> missing) { ... }
```

**No es arreglo**: las otras dos del trío; ojo que devolver `OptionalInt` de una **posición** cae en
`kept-by-index`. **Gramática**: P04.

---

## 4. Datos y valores

Producción P09 (valor entero: el concepto tiene tipo y sus operaciones son suyas), con P12 y P13 al costado.

### `named-by-text`

**Detecta**: el mismo texto comparado (`equals`, `case`) en 2+ miembros. Usarlo sin comparar no cuenta.

```java
// antes [CandidatesTest/aTextComparedInSeveralMembers]
void set(String option)     { if (option.equals("turbo")) { } }
boolean fast(String option) { return "turbo".equals(option) || option.equals("once"); }
```

**Refactoring**: *Replace Type Code with Class*: enum o tipo para lo que el texto nombra, dueño de lo que deciden
las comparaciones; el texto se lee una sola vez, en el borde.

```java
// después
enum Pace { TURBO(true), ONCE(true), NORMAL(false);
  static Pace parse(String text) { ... } boolean fast() { return fast; } }
```

**No es arreglo**: una constante con el mismo texto comparada en los mismos lugares. **Gramática**: P09, P03.

### `kept-together`

**Detecta**: 3+ tipos de familias distintas guardan los mismos 3+ campos.

```java
// antes [CandidatesTest/aGroupOfFieldsSeveralTypesKeep]
class Speccy  { Cpu cpu; Display display; Memory memory; int n; }
class Machine { Cpu cpu; Display display; Memory memory; String name; }
class Core    { Cpu cpu; Display display; Memory memory; }
```

**Refactoring**: *Extract Class*: un tipo para el grupo, que cada uno guarda entero y al que le pide.

```java
// después
class Hardware { private final Cpu cpu; private final Display display; private final Memory memory;
  void frame() { cpu.run(memory); display.paint(memory); } }
class Speccy { Hardware hardware; int n; }
```

**No es arreglo**: un record con los mismos campos, sin comportamiento, desarmado otra vez por cada dueño
(`data-without-behaviour`). **Gramática**: P09 (3+ datos viajan juntos).

### `maps-keyed-alike`

**Detecta**: un tipo guarda 2+ mapas con la misma clase de clave.

```java
// antes [CandidatesTest/mapsWithTheSameKindOfKey]
class Roms { Map<String, String> chosen = new HashMap<>(); HashMap<String, List<String>> sets; }
```

**Refactoring**: *Extract Class* para lo que los mapas saben de una clave, en un solo mapa; si la clave es un tipo
del proyecto, campos de la clave.

```java
// después
class Roms { private final Map<String, RomSlot> slots = new HashMap<>(); }
class RomSlot { private String chosen; private final List<String> set; void choose(String rom) { ... } }
```

**No es arreglo**: mapa de mapas, o un record usado solo como valor, sin comportamiento. **Gramática**: P09, P12.

### `key-holds-value`

**Detecta**: una clave construida a partir de un valor se guarda junto con ese valor en un mapa o registro.

```java
// antes [NewRulesTest/aKeyKeptWithTheValueItWasBuiltFrom]
void f(M speccy) { Core core = new Core(speccy); desk.registerMachine(core, speccy); }
```

**Refactoring**: que la clave conteste el valor del que nació; el mapa y su mantenimiento se borran.

```java
// después
void f(M speccy) { desk.register(new Core(speccy)); }      // quien lo necesita: core.machine()
```

**No es arreglo**: otro mapa, o una clase registro alrededor del mismo mapa. **Gramática**: P09 (dos objetos
representan lo mismo), P21.

### `no-constant-holder`

**Detecta**: clase o interfaz con campos y ningún método, todos los campos `static final`.

```java
// antes [NewRulesTest/constantHolders]
final class Marks { static final String ID = "id"; private Marks() {} }
interface Codes { int A = 1; }
```

**Refactoring**: *Move Field* junto al comportamiento que la usa, o las constantes pasan a ser objetos (enum, tipo
de valor) con ese comportamiento.

```java
// después
class Ledger { private static final String ID = "id"; boolean marks(String line) { return line.startsWith(ID); } }
```

**No es arreglo**: una interfaz con las constantes; un enum sin métodos tampoco cierra (P01: familia sin operación).
**Gramática**: P13.

---

## 5. Colecciones

Producción P10: colección con dueño (*Collection Accessor Method* y *Enumeration Method* de Beck; iteración interna).

### `handed-out-whole`

**Detecta**: método no privado que devuelve una colección que el objeto guarda en un campo, ella misma y no una vista.

```java
// antes [CandidatesTest/aCollectionHandedOutAsItIsKept]
class Desk { private final List<String> windows = new ArrayList<>();
  List<String> windows() { return windows; } }
```

**Refactoring**: *Encapsulate Collection*: el dueño ofrece las operaciones que sus clientes hacían (consulta con
nombre, acción por elemento, agregar y quitar).

```java
// después
class Desk { private final List<Window> windows = new ArrayList<>();
  void open(Window w) { windows.add(w); }
  void eachWindow(Consumer<Window> action) { windows.forEach(action); }
  boolean shows(String title) { return windows.stream().anyMatch(w -> w.titled(title)); } }
```

**No es arreglo**: copia o envoltorio inmodificable devuelto por el mismo getter, con todos los recorridos todavía
afuera (eso pasa esta regla y cae en `walked-from-outside`). **Gramática**: P10.

### `walked-from-outside`

**Detecta**: lo que un método del proyecto entrega se recorre (`for`, `stream`, `forEach`) en 3+ miembros de otros
tipos.

```java
// antes [NewRulesTest/whatOneMethodHandsOutWalkedFromThreeMembersOfOtherTypes]
class A { void a(Desk d) { for (W w : d.windows()) w.hide(); }
          long b(Desk d) { return d.windows().stream().count(); } }
class B { void g(Desk d) { d.windows().forEach(W::show); } }
```

**Refactoring**: consulta con nombre o iterador interno en el dueño; *Composite* si le hacen algo a cada elemento;
*Visitor* si tratan distinto a cada clase de elemento.

```java
// después
class Desk { void hideAll() { windows.forEach(W::hide); } void showAll() { windows.forEach(W::show); }
             int windowCount() { return windows.size(); } }
```

**No es arreglo**: entregar una copia inmodificable o un `Stream` en vez de la lista. **Gramática**: P10, P05.

### `refiltered-by-type`

**Detecta**: varios bucles sobre la misma colección prueban cada elemento por el mismo tipo.

```java
// antes [NewRulesTest/loopsThatKeepPickingTheSameKindOutOfTheSameCollection]
void f() { for (Frame f : pane.getAllFrames()) { if (f instanceof Machine m) m.refill(); } }
void g() { for (Frame f : pane.getAllFrames()) if (f instanceof Machine && f.isVisible()) use(f); }
```

**Refactoring**: guardar los elementos de esa clase donde se agregan y quitan (lista tipada) y preguntarle a esa; si
cada bucle hace algo distinto por tipo, *Visitor*.

```java
// después
class Pane { private final List<Machine> machines = new ArrayList<>();
  void eachMachine(Consumer<Machine> action) { machines.forEach(action); } }
```

**No es arreglo**: un método estático que filtra, llamado desde los dos bucles. **Gramática**: P10, P01.

### `kept-by-index`

**Detecta**: método no privado que recibe un `int` y con él indexa (o valida contra el tamaño de) una colección que
el tipo guarda, o que devuelve una posición (`OptionalInt`, un `indexOf`). No aplica a tipos que **son** una
estructura de datos (extienden algo de `java.util`).

```java
// antes [NewRulesTest/aTypeThatWorksByPositionMissesItsElement]
class MenuBar { List<Integer> starts;
  int start(int menu) { return starts.get(menu); }
  OptionalInt titleAt(int column) { ... } }
```

**Refactoring**: *Replace Index with Object*: el elemento de esa posición es el objeto que falta; se le da el
comportamiento y la colección lo entrega o lo recorre.

```java
// después
class MenuBar { private final List<Title> titles;
  Optional<Title> titleAt(int column) { return titles.stream().filter(t -> t.covers(column)).findFirst(); } }
class Title { boolean covers(int column) { ... } void open(Screen s) { ... } }
```

**No es arreglo**: renombrar el tipo, envolver el índice en un record que solo lleva el `int`, o implementar
`Iterable` solo para pasar. **Gramática**: P10 (el bucle indexado vive donde se implementa la colección).

### `one-and-many` [candidata]

**Detecta**: un tipo tiene un método que recibe una cosa y otro del mismo nombre que recibe una colección o array
de ellas.

```java
// antes [CandidatesTest/oneAndManyThroughSeparateMethods]
class Bus { void plug(Device d) {} void plug(List<Device> all) {} }
```

**Refactoring**: *Composite*: el grupo es una de las cosas y se recorre solo.

```java
// después
class Bus { void plug(Device d) { ... } }
class Devices implements Device { private final List<Device> all; public void reset() { all.forEach(Device::reset); } }
```

**No es arreglo**: el método para muchos llamando al de uno por elemento. **Gramática**: P10.

---

## 6. Herencia y conformidad

Producciones P20 (conformidad: no cancelar lo heredado) y P02 (gancho en la raíz). La gramática **no** pide "solo
heredar de abstractas" ni condena el override constante o el gancho vacío por defecto (§1.7).

### `overridden-to-nothing`

**Detecta**: un método que redefine uno declarado por un supertipo del proyecto y solo tira, o queda vacío donde el
del supertipo hacía algo. (Vacío sobre un gancho vacío, o sobre una declaración sin cuerpo, no cuenta: en el fixture `reset()` pasa.)

```java
// antes [CandidatesTest/anInheritedOperationAnsweredWithNothing]
interface Device { void reset(); void write(int v); int read(); }
class Rom implements Device {
  @Override public void write(int v) { throw new UnsupportedOperationException(); } ... }
```

**Refactoring**: *Extract Interface* / *Extract Superclass* (el supertipo se parte: lo que todos hacen queda, lo que
solo algunos tienen va a un tipo propio) o *Replace Inheritance with Delegation*.

```java
// después
interface Readable { int read(); void reset(); }
interface Device extends Readable { void write(int v); }
class Rom implements Readable { ... }
```

**No es arreglo**: un `default` vacío en la interfaz para que nadie escriba el vacío. **Gramática**: P20.

### `refused-in-the-root`

**Detecta**: un método de un tipo que el proyecto extiende solo tira, y no redefine nada del proyecto: todos los
subtipos heredan una operación que falla.

```java
// antes [GrammarCandidatesTest/aRootThatRefusesWhatItsSubtypesInherit]
class Shape { double area() { throw new UnsupportedOperationException(); } }
class Circle extends Shape { double area() { return 3; } }
class Dot extends Shape { }
```

**Refactoring**: declararlo `abstract` (el `subclassResponsibility` que el compilador sí exige), o *Push Down
Method* a los subtipos que lo tienen.

```java
// después
abstract class Shape { abstract double area(); }
class Dot extends Shape { double area() { return 0; } }
```

**No es arreglo**: cambiar el `throw` por cuerpo vacío o `return null` (`no-null-return`). **Gramática**: P02, P20.

---

## 7. Techos de tamaño

Producciones P17 (método compuesto) y P23 (clase grande solo en dos formas). Son techos tipo trinquete: lo que el
baseline congeló por encima solo puede bajar. Los cuatro de método y los dos de tipo salen de la cola (p99) del
corpus Smalltalk. El contrapeso común es P18: partir en pedazos que se pasan todo no baja nada.

### `method-statements`

**Detecta**: método con más de 15 sentencias (una cadena de stream es una sentencia: cuenta pasos, no líneas).

```java
// antes [GrammarBudgetsTest/aMethodOverFifteenStatements, esquema]
void frame() { /* leer teclado: 5 */ /* correr cpu: 6 */ /* pintar: 5 */ }
```

**Refactoring**: *Extract Method* (*Composed Method*); si los pasos comparten muchos locales, *Replace Method with
Method Object*.

```java
// después
void frame() { readKeys(); runCpu(); paint(); }
```

**No es arreglo**: `part1()` y `part2()` que se pasan todo. **Gramática**: P17 (p99 = 15), P18.

### `method-parameters`

**Detecta**: método con más de 4 parámetros (los constructores se miden aparte y no cuentan).

```java
// antes [GrammarBudgetsTest/aMethodOverFourParameters]
void f(int a, int b, int c, int d, int e) {}
```

**Refactoring**: *Introduce Parameter Object* **con comportamiento**, o *Preserve Whole Object*.

```java
// después
void fill(Area area, int ink) { area.each(cell -> cell.paint(ink)); }
```

**No es arreglo**: un objeto de parámetros que solo guarda los valores con getters (`state-without-behaviour`,
`data-without-behaviour`). **Gramática**: P17, P09 (más de 3 argumentos: 0,7 % del corpus).

### `method-decisions`

**Detecta**: método con más de 5 decisiones (`if`, condicional, `case`, bucle y cada `&&` / `||`).

```java
// antes [GrammarBudgetsTest/aMethodOverFiveDecisions]
int f(int x) { if (x > 0) { x--; } if (x > 1) { x--; } /* ... seis en total */ return x; }
```

**Refactoring**: *Replace Conditional with Polymorphism* (cada rama al objeto cuya clase prueba) o *Decompose
Conditional* dándole tipo a la decisión.

```java
// después
// las seis pruebas eran seis variantes: cada una contesta la operación y el método ya no elige
int f(int x) { for (Step step : steps) { x = step.apply(x); } return x; }
```

**No es arreglo**: `part1()` y `part2()` con la mitad de las condiciones cada uno. **Gramática**: P17 (5+
decisiones: 1,3 % de los métodos), P01.

### `method-nesting`

**Detecta**: método con más de 3 niveles de anidamiento de estructuras de control y lambdas con bloque (`else if`
no baja de nivel).

```java
// antes [GrammarBudgetsTest/aMethodNestedOverThreeLevels]
void f(int x) { while (x > 0) { for (int i = 0; i < x; i++) { if (i > 1) { if (x > 2) { x--; } } } } }
```

**Refactoring**: *Extract Method* del paso interior, o *Move Method* al objeto recorrido.

```java
// después
void f(Rows rows) { while (rows.pending()) { rows.each(Row::settle); } }
```

**No es arreglo**: el bucle interior en un privado que recibe todos los locales del exterior. **Gramática**: P17.

### `type-fields`

**Detecta**: tipo cuyas instancias tienen más de 8 campos (campos de instancia y componentes de record; los
estáticos no cuentan).

```java
// antes [GrammarBudgetsTest/aTypeOverEightFields]
class A { int a0; int a1; int a2; int a3; int a4; int a5; int a6; int a7; int a8; }
```

**Refactoring**: *Extract Class* por grupo de campos que se usan juntos, con los métodos que los usan.

```java
// después
class A { private final Registers registers; private final Flags flags; private final Clock clock; }
```

**No es arreglo**: los campos en un `Map`, o en un holder con getters y nada más. **Gramática**: P23, P12 (p99 = 8).

### `type-methods`

**Detecta**: tipo **con campos de instancia** y más de 60 métodos propios. No se miden la fachada sin campos ni la
raíz de una jerarquía con 3+ subtipos en el proyecto (las dos formas legítimas).

```java
// antes [GrammarBudgetsTest/aTypeWithFieldsOverSixtyMethods, esquema]
class A { int n; void m0() {} /* ... */ void m60() {} }
```

**Refactoring**: *Extract Class* por grupo de métodos que comparten campos.

**No es arreglo**: repartir los métodos en una cadena de superclases, o en `Part1` y `Part2` que comparten los
campos. **Gramática**: P23 (de 91 clases de 60+ métodos del corpus, 42 son raíces).

### `method-length`

**Detecta**: método de más de 40 líneas (configurable; trinquete por método congelado).

**Refactoring**: *Extract Method* por paso; si narra pasos con 3+ locales compartidos, *Method Object*; si le
pregunta muchas cosas a otro, *Move Method*; si llena un objeto por setters, constructor o método de ese objeto.

**No es arreglo**: `part1()` / `part2()` compartiendo todos los locales, o el cuerpo mudado a una clase helper.
**Gramática**: P17, P18. Es el techo original, en líneas; `method-statements` es el de la gramática, en pasos.
Sin ejemplo: el fixture (`RulesTest/lengthsAreMeasured...`) solo mide largos.

### `file-length`

**Detecta**: archivo de más de 400 líneas (configurable; trinquete).

**Refactoring**: *Extract Class* por las responsabilidades que ya tiene: los grupos de métodos que comparten campos
(cerco los lee: `ReadingsTest/aLongFileIsReadByTheGroupsItsMethodsFallInto`).

**No es arreglo**: un segundo archivo con las sobras, llamado `Helper` o `Part2` (`no-utility-class`).
**Gramática**: P23 (aproxima métodos por tipo).

---

## 8. Nombres

Fuera de la gramática: el nombre que revela intención es "criterio de revisión, no producción" (§1.6). Estas dos
usan el nombre como **señal** de un objeto que falta.

### `no-utility-class`

**Detecta**: nombre terminado en `Util`, `Utils`, `Helper`, `Helpers`, `Manager`, `Impl`, `Common`, `Misc`, `Tools`
(configurable).

```java
// antes [RulesTest/utilityNames]
class StringUtils {}   class FooImpl {}        // Parser, Simple, Templ pasan
```

**Refactoring**: *Move Method* al concepto sobre el que actúan las funciones, o nombrar el objeto por lo que es
(`Parser`, `Ledger`, `Route`) con el estado que esas funciones se venían pasando.

```java
// después
record Title(String text) { Title padded(int width) { ... } }
```

**No es arreglo**: la misma clase con un nombre sin el sufijo (la ven `no-static-method` y
`method-ignores-its-object`). **Gramática**: P08; P15 para los `XMapper` / `XConverter`.

### `plural-name`

**Detecta**: clase, interfaz, enum o record con nombre en plural que además guarda muchos, los entrega, recibe una
posición, o es un enum. El nombre solo no alcanza. Un plural congelado que perdió las señales sigue debiendo
(`frozen-name-kept`).

```java
// antes [NewRulesTest/aTypeNamedInPluralThatKeepsManyMissesItsElement]
class MenuTitles { List<String> titles; int start(int menu) { return 0; } }
enum Lines { SINGLE, DOUBLE }
```

**Refactoring**: encontrar el concepto en singular y hacerlo objeto con su comportamiento; la colección recorre sus
elementos; el todo se nombra por su rol (barra, pila, grupo) y el enum en singular.

```java
// después
class MenuBar { private final List<MenuTitle> titles; void accept(MenuVisitor v) { titles.forEach(t -> t.accept(v)); } }
class MenuTitle { int start() { ... } }
enum Line { SINGLE, DOUBLE }
```

**No es arreglo**: renombrar a un rol o a singular mientras los métodos siguen yendo y viniendo con un `int`
(`kept-by-index`). **Gramática**: P10, P09.

---

## 9. Acoplamiento y paquetes

### `no-package-cycles`

**Detecta**: dos o más paquetes que se importan entre sí (regla de proyecto).

```java
// antes [RulesTest/packageCycles]
package a; import b.B; class A { B b; }
package b; import a.A.Inner; class B { Object a; }
```

**Refactoring**: encontrar la dependencia que apunta hacia arriba y bajar lo que necesita, o *Dependency Inversion*:
una interfaz que declara el paquete de abajo. Si los dos necesitan un mismo concepto, va a uno de ellos o a un
tercero del que ambos dependen.

```java
// después
package b; public interface Listener { void changed(); }      // b ya no conoce a
package a; import b.Listener; class A implements Listener { ... }
```

**No es arreglo**: fusionar los paquetes. **Gramática**: ninguna (P24, el borde de E/S separado, es la más cercana
y no tiene regla).

---

## 10. Superficie sellada [con sello]

Solo existen si la configuración sella la superficie (`doc/plan-superficie-sellada.md`). No son de la gramática y no
proponen un refactoring de catálogo: obligan a que una persona firme el diseño. Empujan al revés que P22 (interfaz
de una sola implementación).

### `sealed-surface`

**Detecta**: tipo o miembro que otros pueden usar y que el sello del módulo (`seal/*.yaml`) no tiene. No se congela
en baseline.

```java
// antes [SealedSurfaceTest/aSealedProjectGrown]: el sello firma Shown.show(String)
public interface Shown { void show(String text); void hide(); }     // hide() no está firmado
```

**Qué hacer**: si nadie de afuera lo necesita, `private`; si el sello ya lo dice de otra forma, usar eso; si al
diseño le falta, **parar y proponerlo**: lo firma una persona con `cerco:approve`.

### `unpromised-member`

**Detecta**: método, componente de record o campo no privado de una clase que ninguna interfaz de su jerarquía
declara; o constructor / método estático público que el sello no tiene.

```java
// antes [UnpromisedMemberTest/aClassKeepsPromisesAndMakesNone]
public interface Shape { int area(); }
class Box implements Square { public int area() { return 1; }     // prometido
  int side() { return 1; }  int size;  public static Box of() { ... } }   // los tres: hallazgo
```

**Qué hacer**: `private`, o llevar la necesidad a la interfaz (por propuesta) y marcar la implementación con
`@Override`; el constructor o estático público es la entrada del módulo: se propone.

```java
// después
class Box implements Square { @Override public int area() { return side() * side(); }
  private int side() { return 1; } }
```

---

## 11. Proceso: honestidad y duplicación

Las de honestidad no sospechan ningún modelo (su ficha no trae diagnóstico ni "no es arreglo"). Las de duplicación
sí: la forma repetida no tiene dueño.

### `parseable`

**Detecta**: archivo que el parser rechaza: no se puede revisar, así que falla hasta que parsee.
[`RulesTest/filesThatDoNotParseAreFindings`]. **Qué hacer**: arreglar la sintaxis; si usa un Java más nuevo que el
parser, informarlo como límite del gate. Sin refactoring ni producción.

### `no-swallowed-exception`

**Detecta**: `catch` que no relanza y nunca usa la excepción.

```java
// antes [RulesTest/swallowedExceptions]
try { f(); } catch (Exception e) {}
try { f(); } catch (Exception ignored) { return; }
```

**Qué hacer**: relanzarla envuelta en la excepción que habla la capa, manejarla de verdad usando lo que dice, o
decirlo en un valor de retorno que el llamador vea.

```java
// después
try { f(); } catch (IOException e) { throw new UncheckedIOException(e); }
```

**Gramática**: ninguna.

### `no-ignored-result`

**Detecta**: sentencia que llama a un método **del proyecto** que devuelve `boolean` u `Optional` y descarta el
resultado (los de biblioteca, como `List.add`, no cuentan).

```java
// antes [NewRulesTest/ignoredResultsOfTheProjectsOwnMethods]
class Table { boolean follow(String s) { ... } Optional<String> find(String s) { ... } }
class Web { void f(Table t) { t.follow("x"); t.find("y"); } }
```

**Qué hacer**: actuar sobre la respuesta, o cambiar el método (*Separate Query from Modifier*): el que no puede
fallar devuelve `void`, el que debe fallar tira.

```java
// después
if (!t.follow("x")) { throw new IllegalStateException("no link x"); }
```

**Gramática**: ninguna.

### `no-suppressed-warning`

**Detecta**: `@SuppressWarnings`, cualquiera sea el aviso.

```java
// antes [NewRulesTest/nullReturnsAndSuppressedWarnings-2 solo trae la anotación; cuerpo mío]
@SuppressWarnings("unchecked") List<String> names() { return (List<String>) raw; }
```

**Qué hacer**: arreglar lo que avisaba el compilador; donde una biblioteca fuerza un tipo crudo, envolverla una vez
en una clase tipada propia en el borde.

```java
// después
final class Names { private final List<String> names; Names(Document doc) { /* el borde tipa, una vez */ } }
```

**Gramática**: ninguna (el cast que queda lo ve `no-cast`).

### `no-repeated-statements`

**Detecta**: una corrida de 6 sentencias consecutivas que aparece también en otro lado (proyecto entero).
[`RulesTest/repeatedRunsOfSixStatements`]

```java
// antes (esquema)
class A { void f() { a(); b(); c(); d(); e(); g(); } }
class B { void h() { a(); b(); c(); d(); e(); g(); } }
```

**Refactoring** según dónde están las copias: mismo miembro o mismo tipo → *Extract Method*; misma jerarquía →
*Pull Up Method* / *Form Template Method*; tipos no relacionados → un objeto del que ambos se construyen.

```java
// después
class Startup { void run() { a(); b(); c(); d(); e(); g(); } }      // A y B reciben un Startup
```

**No es arreglo**: helper estático o clase utilitaria que ambos llaman (`no-static-method`, `no-utility-class`).
**Gramática**: P17, P21 (compartir por delegación).

### `no-cloned-methods`

**Detecta**: método con el mismo nombre y el mismo cuerpo en 3+ tipos (dos copias todavía no).

```java
// antes [NewRulesTest/methodsClonedAcrossThreeTypes]
class A { public List<String> parts() { return List.of(); } }      // igual en B, C, ...
```

**Refactoring**: método `default` de la interfaz que comparten o *Pull Up Method*; si difieren en una llamada,
*Form Template Method* o *Strategy*; si son tipos no relacionados, un objeto del que se construyen.

```java
// después
interface Piece { default List<String> parts() { return List.of(); } }
```

**No es arreglo**: helper estático o clase utilitaria. **Gramática**: P02 (gancho con valor por defecto), P21.

### `unused-member` [candidata]

**Detecta**: campo privado escrito y nunca leído, método privado que nadie llama, o método no privado que ni `main`
ni un test del proyecto llaman. Lo que un serializador alcanza por reflexión no cuenta.

```java
// antes [CandidatesTest/aPrivateMemberNobodyUses]
class Deck { private int speed; private int head;
  void play() { speed = 2; head = speed; }          // `head` se escribe y nadie lo lee (`speed` sí se lee)
  private void rewind() { rewind(); } }             // solo se llama a sí mismo
```

**Qué hacer**: borrarlo junto con el código que solo lo alimentaba; si lo usa un consumidor de afuera, un test que
lo use igual lo mantiene vivo y dice por qué está.

**Gramática**: ninguna. Es el contrapeso del "método de adorno que nadie manda" (salida barata de P01 y del paso 2).

---

## Candidatas del paso 2 de la gramática

Es el plan `wiki/plans/cerco-gramatica-paso2-plan.md`: salió en 0.38.0, todo como candidata, y en la pausa de F12
Fernando decidió regla por regla (2026-12-07). En 0.39.0 se adoptaron `family-asked-has-operation` y `total-visitor`
(ahora en §1) y se retiró `hierarchy-asked-from-outside`; las de la tabla siguen candidatas. El paso 1 puso techos,
que se cumplen partiendo métodos; el paso 2 agrega **presencia condicionada**: reglas cuyo único arreglo barato es un
tipo o un mensaje polimórfico, cada una con su contrapeso para la salida barata.

| Regla (candidata) | Condición | Refactoring que nombra | No es arreglo | Prod. |
|---|---|---|---|---|
| `method-ignores-its-object` (afinada: F3–F4) | El método no usa nada propio y trabaja sobre un parámetro de tipo del proyecto | *Move Method* ("mové `among` a `Row`") | Leer un campo sin usarlo; `private static`; pasar las partes sueltas | P08 |
| `state-asked-through-queries` (F5, planeada como `question-asked-across-methods`) | La misma consulta (`mode.isRaw()`, `kind() == ROUND`) decide en 3+ métodos de la clase | *Replace Conditional with State / Strategy* | Un `isPaid()` que esconde la pregunta; mapa de lambdas; enum con el mismo `if` | P03 |
| `concept-as-primitive` (F8) | Mismo (tipo, nombre) `String` / `int` / `long` en 4+ firmas no privadas de 3+ tipos | *Introduce Value Object* | Tipo que solo guarda el primitivo; crearlo y seguir pasando el primitivo; renombrar | P09 |
| `parameters-travel-together` (F9) | Tres (tipo, nombre) juntos en 3+ métodos de 2+ tipos | *Introduce Parameter Object* | Record que se desarma en cada método; reordenar o renombrar | P09, P18 |
| `primitive-where-type-exists` (F10) | Viajan sueltas las partes de un tipo que ya existe (`int column, int row` con `Point`) | *Preserve Whole Object* | Construir el tipo y desarmarlo en la línea siguiente | P09 |
| `hollow-abstraction` (F11, contrapeso) | Interfaz con 2+ implementadores sin operaciones, o solo con accesores | *Move the behaviour behind the protocol* | Un método de adorno que nadie manda | P01, P22 |

Además, cada mensaje del paso 2 tiene que decir cinco cosas (D11): el patrón con sus datos, el modelo que falta con
nombre sugerido, la transformación, qué no es arreglo y, si el índice los tiene, hasta 3 tipos existentes que
encajan.
