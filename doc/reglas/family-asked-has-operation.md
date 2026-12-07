# Ficha: `family-asked-has-operation` (adoptada en 0.39.0)

Estado: **adoptada en 0.39.0** por decisión del usuario el 2026-12-07, en reemplazo de `hierarchy-asked-from-outside`
(D4 del plan), que se retira; esta contesta por aquella (`alsoAnswers`) cuando una autopsia la pidió. cerco la cumple
en cero (F13). Lo que sigue es la medición de cuando era candidata del paso 2 de la gramática (F6).

## 1. Definición

Una familia del proyecto con 3 o más subtipos a la que se le pregunta el tipo (`instanceof`, casts) en 2 o más
miembros de afuera. Un hallazgo por familia, en la raíz (`archivo de la raíz|<raíz calificada>`). Tests dentro de
la familia, dentro de `equals` y sobre tipos que el proyecto no declara no cuentan. El recolector de los tests es el
mismo de `hierarchy-asked-from-outside` (`TypeTestCollector`, extraído sin cambiar lo que esa regla encuentra).

Modelo que falta: `dispatch-from-outside`. Lectura:

- la familia ya acepta un visitor → se lo nombra con su firma recortada: "add the case there";
- alguno de los que preguntan está en otro módulo → visitor;
- si no → la operación en la raíz, con un nombre sugerido: la primera palabra que comparten más miembros que
  preguntan (`areaOf` y `areaTwice` piden `area()`), después la de más pruebas, después la primera por nombre.

El visitor se reconoce **por estructura**, no por el sufijo: una interfaz del proyecto que algún miembro de la
familia recibe como único parámetro y que tiene 2 o más operaciones de un parámetro cuyos tipos son de la familia
(`Fitting.accepted`). Desvío conservador del plan: se pide el `accept` en cualquier miembro, no solo en la raíz.
Desvío respecto del plan: es `ProjectRule`, no `RepeatedRule`, porque el hallazgo es uno por familia.

## 2. Salidas

| salida barata | resultado (test en `ModelCandidatesTest`) |
|---|---|
| un `isRound()` / `isSquare()` constante por subtipo, preguntado desde afuera | no la ven esta, `hierarchy-asked-from-outside` ni `state-asked-across-methods` (pregunta a un parámetro, no a un campo); desde F11 la ve `hollow-abstraction` (b) cuando la raíz solo ofrece esos accesores. Si la raíz además tiene una operación, sigue **abierta** |

## 3. Sondeo (cerco F6)

| proyecto | `family-asked-has-operation` | `hierarchy-asked-from-outside` |
|---|---|---|
| cerco | 0 | 0 |
| chuin (`9c8012f`) | 0 | 0 |
| guia (`a2408ac`) | 0 | 0 |
| oozx `emulator` (`0d03449ad`) | 2 | 47 |
| oozx `machine` (`0d03449ad`) | 1 | 7 |

Los 54 lugares de oozx se juntan en 3 familias: `Instruction` (91 subtipos, 8 miembros) y `OpcodeReferenceBase`
(62 subtipos, 21 miembros), las dos leídas como "ya acepta `InstructionVisitor`: agregá el caso ahí"; y
`MemoryPart` (4 subtipos, 2 miembros, uno desde el módulo `bridge`) leída como visitor. Sin juzgar todavía: queda
para la muestra de F12.

En los goldens solo se agregan líneas: el caso nuevo `smells/ModelCandidatesTest/...` y tres hallazgos de esta regla
sobre casos que ya estaban (`NewRulesTest`, dos de `ReadingsTest`).

## 4. Muestra (F12)

Un solo juez (el agente que implementó), sobre el mensaje y una mirada al código; falta el segundo juez del análisis §5.6.

| sitio | lo que dice cerco | juicio | ¿tipo sugerido correcto? |
|---|---|---|---|
| oozx `Instruction` (91 subtipos, 8 miembros) | ya acepta `InstructionVisitor`: agregá el caso ahí | verdadero | sí |
| oozx `OpcodeReferenceBase` (62 subtipos, 21 miembros) | ya acepta `InstructionVisitor` | verdadero | dudoso: es el visitor de las instrucciones, aceptado por alguna referencia; el que haría falta es uno de referencias |
| oozx `MemoryPart` (4 subtipos, 2 miembros, uno en `bridge`) | visitor, porque pregunta otro módulo | verdadero probable | — (no hay visitor) |
