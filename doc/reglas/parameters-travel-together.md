# Ficha: `parameters-travel-together` (candidata)

Estado: **candidata** del paso 2 de la gramática (F9).

## 1. Definición

Tres o más parámetros que viajan juntos, en cualquier orden, en 3 o más métodos (o constructores) de 2 o más tipos.
Un hallazgo por método que los lleva, con el **grupo maximal** que comparte (si viajan 4, se informa el de 4), con
clave `archivo|<miembro>|<grupo>`.

- Un parámetro de tipo del proyecto se compara por su tipo, no por su nombre (cierra "renombrar"); los demás por
  tipo y nombre.
- Sobrecargas del mismo nombre en el mismo tipo cuentan una vez; constructores de una jerarquía sí cuentan.
- Un grupo cuyos nombres son todos genéricos (`ConceptName`) no cuenta.
- Métodos de 3 a 9 parámetros, privados incluidos, como la sonda F0 (c).
- **Desvío conservador**: un `@Override` no cuenta (cuenta una vez, donde se declara la firma), como en F8. Sin eso,
  cerco daba 76 hallazgos, casi todos los ganchos de `GatheringRule`/`RepeatedRule` repetidos en cada regla.
- Grupos: las intersecciones de a pares de los métodos, y las de esas entre sí hasta que no aparece nada nuevo
  (`CarrierIndex`). Es `PlacesRule`, no `RepeatedRule`: el grupo de cada método depende de los demás.

Modelo que falta: `concept-without-a-class`. Lectura: el tipo que ya guarda esas partes (`Fitting.holding`, que
ahora acepta las partes de tipo del proyecto por su tipo, cualquiera sea el nombre del campo), con su firma; si no,
Introduce Parameter Object con un nombre débil (`SuggestedName.group`).

## 2. Salidas

| salida barata | resultado (test en `ModelCandidatesTest`) |
|---|---|
| record mudo de parámetros, desarmado en cada método | no lo ven `unpacked-at-the-call` ni `data-without-behaviour`; lo ve `method-ignores-its-object` (candidata) cuando esos métodos no usan su objeto. Si no: **salida abierta** |
| reordenar | no sirve: el orden no importa |
| renombrar | no sirve para partes de tipo del proyecto; sí para primitivos (salida abierta para esos) |

## 3. Sondeo (cerco F9)

| proyecto | grupos | hallazgos | con tipo que ya los guarda | primeros |
|---|---|---|---|---|
| cerco | 1 | 3 | 3 | `List<SourceFile> files, List<SourceFile> tests, String label` 3 (corregido en F12: en F9 la cuenta leía también un worktree viejo y daba 3/11) |
| chuin (`9c8012f`) | 0 | 0 | 0 | |
| guia (`a2408ac`) | 2 | 9 | 6 | `GroupView, Life, Lifetime, Name, Nodes, Patch, String where` 6 |
| oozx `emulator` (`0d03449ad`) | 23 | 96 | 20 | `ImmutableOpcodeReference, OpcodeReference, Register` 14, `int carry, int value1, int value2` 12 |
| oozx `machine` (`0d03449ad`) | 4 | 17 | 4 | `BufferedImage picture, ScreenContext, int height, int width` 9 |

Contra F0 (c) (tríos / firmas: cerco 10/44, chuin 9/14, guia 39/22): mucho menos, por dos motivos medidos. Sin
descartar `@Override` la regla daba cerco 76, chuin 14, guia 22, emulator 101, machine 18; el resto de la baja es
el grupo maximal (varios tríos de F0 son un solo grupo). Chuin queda en 0: sus grupos (`String text, int column,
int row`) viajan en implementaciones de una misma interfaz. Sin juzgar todavía: queda para la muestra de F12.

En los goldens solo se agregan líneas (el caso nuevo; el corpus de `cerco` no da hallazgos de esta regla).

## 4. Muestra (F12)

Un solo juez (el agente que implementó), sobre el mensaje y una mirada al código; falta el segundo juez del análisis §5.6.

| sitio | lo que dice cerco | juicio | ¿tipo sugerido correcto? |
|---|---|---|---|
| cerco `FullScope`, `PartialScope`, `Scope` (constructores) | `files, tests, label` en 3 constructores; `Scope` ya los guarda | discutible | no: es la cadena de constructores de la familia de `Scope` |
| guia `OfferedAction`, `ShownCollection`, `ShownGroup`, `ShownTree`, `ShownValue`, `Unshown` (6 constructores) | 7 partes juntas | verdadero (6 sitios) | — (sugerencia débil `GroupViewContext`) |
| vigia `Crew.busy`, `Farm.pass`, `Farm.fail` | `Instant at, String key, String work` | verdadero (3 sitios) | — |

9 de 12 verdaderos; los 3 discutibles son una familia de constructores. r6 los contaba verdaderos; acá se dejan
discutibles porque el tipo sugerido es el mismo `Scope`.
