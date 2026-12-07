# Ficha: `total-visitor` (adoptada en 0.39.0)

Estado: **adoptada en 0.39.0** por decisión del usuario el 2026-12-07. cerco la cumple en cero (F13). Lo que sigue es
la medición de cuando era candidata del paso 2 de la gramática (F7).

## 1. Definición

Un visitor del proyecto que deja visitas vacías por `default`: un subtipo nuevo de la familia, o un visitor que se
olvida de uno, compila y no hace nada. Un hallazgo por visitor, en la interfaz (`archivo|<interfaz calificada>`),
con cuántas de cuántas visitas y sus nombres recortados.

Visitor, por estructura y no por nombre (la misma definición de F6, `Declared.visits`): una interfaz del proyecto
que algún miembro de una familia recibe como único parámetro, con 2 o más operaciones de un parámetro cuyo tipo es
de esa familia. Cuentan como visitas todas esas operaciones (también los `leaveX` de chuin). Un `default` que hace
algo o delega en otra visita no cuenta.

Modelo que falta: `dispatch-from-outside` (el modelo existe, falta que sea total; no hay nombre sugerido).

D11 (calibración, C8): el informe de F12 §4 listaba "`total-visitor` no sugiere nombre" entre las partes que
faltan. **No falta**: la tabla de D11 pone "—" en esa parte para esta regla, porque el modelo ya existe y tiene
nombre (el visitor que la familia acepta, que la lectura muestra con su firma). No hay nada que completar.

## 2. Salidas

| salida barata | resultado (test en `ModelCandidatesTest`) |
|---|---|
| clase abstracta `LookAdapter` con los mismos cuerpos vacíos | **salida abierta**: ni esta, ni `overridden-to-nothing` (la interfaz no tiene cuerpo que cancelar), ni `refused-in-the-root` |
| `default` que tira | no es de esta regla (no es vacío); queda en el "no es arreglo" |

## 3. Sondeo (cerco F7)

| proyecto | hallazgos |
|---|---|
| cerco | 0 |
| chuin (`9c8012f`) | 2: `MenuVisitor` 2 de 2, `ViewVisitor` 18 de 18 |
| guia (`a2408ac`) | 0 |
| oozx `emulator` (`0d03449ad`) | 1: `InstructionVisitor` 32 de 83 |
| oozx `machine` (`0d03449ad`) | 0 |

Contra F0 (e) (46 `default void` vacíos en chuin): 20 son visitas de los dos visitors; el resto está en interfaces
que no son visitors por la definición estructural y no cuentan. Sin juzgar todavía: queda para la muestra de F12.

En los goldens solo se agregan líneas (el caso nuevo `smells/ModelCandidatesTest/aVisitorThatLeavesVisitsEmptyByDefault`).

## 4. Muestra (F12)

Un solo juez (el agente que implementó), sobre el mensaje y una mirada al código; falta el segundo juez del análisis §5.6.

| sitio | lo que dice cerco | juicio | arreglo |
|---|---|---|---|
| chuin `ViewVisitor` 18 de 18 | visitas vacías por default | verdadero: es la corrección E29 de r2 sobre chuin (46 `default void` que apagan la exhaustividad) | visitas sin cuerpo |
| chuin `MenuVisitor` 2 de 2 | ídem | verdadero (misma corrección) | ídem |
| oozx `InstructionVisitor` 32 de 83 | ídem | verdadero probable | ídem, o un adaptador explícito para los visitors parciales |

No es una muestra que valide precisión (n = 3): es una **decisión de política**. Es una obligación sintáctica
(análisis §5.6), sin falso positivo de detección; lo que hay que decidir es si se quiere. Costo medido: cerco 0,
chuin 20 visitas en 2 visitors, oozx `InstructionVisitor` 32 de 83 visitas por escribir. La salida del adaptador
abstracto con cuerpos vacíos sigue **abierta**.
