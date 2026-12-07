# cerco, gramática paso 2 — F3: `method-ignores-its-object` con tipos resueltos

> **Fecha**: 2026-12-07. **Base**: `f1502a1`. Sin cambio en la candidata ni en los goldens.
> Predicado nuevo: `measure/Handed` (tipo de cada parámetro resuelto con `ImportTable` + `TypeName.means` contra el
> índice; `Project.declared(TypeName)`). Corrida: `mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups=
> -Dtest='GrammarVariantsMetricTest#resolvedVariantsOverEachProject' -Dcerco.variants=<chuin>,<guia>`, con las
> copias en `/home/fernando/detodo/cerco-sondas/` (chuin `9c8012f`, guia `a2408ac`, por `git archive`).

## 1. Definiciones

- **Contados**: métodos de instancia, sin `@Override`, cuerpo `OTHER`, de clases, enums y records (como la regla).
  **Ignora su objeto**: `MethodShape.usesItsObject()` falso.
- Condición: **resolved** = algún parámetro es de un tipo del proyecto resuelto por imports (lo no resuelto no es
  del proyecto); **messaged** = además el cuerpo le manda al menos un mensaje (el destino Y es el que recibe más
  mensajes, desempate por orden); **generic** = como resolved, pero también vale un argumento de tipo (`List<Row>`).
- **used** (pedido de la revisión): algún parámetro del proyecto recibe un mensaje, se le lee un campo o se pasa
  como argumento de una llamada o creación, y hay un dueño: el que recibe más mensajes o, si ninguno, el único
  parámetro de tipo del proyecto. `CellTable.among` entra por esta (pasa `before` a `indexOf` y lee `before.key`).
- Denominador por tipo: **counted** (elegidos × 10 > contados), **all** (× 10 > todos los métodos), **none**.
  Piso: el tipo tiene al menos 1 o 2 métodos elegidos. Unidad: métodos (primera cifra) o tipos (segunda).

## 2. Variantes (métodos / tipos)

| condición | denominador | piso | cerco | chuin | guia |
|---|---|---|---|---|---|
| resolved | counted | 1 | 26 / 21 | 0 / 0 | 7 / 7 |
| resolved | counted | 2 | 9 / 4 | 0 / 0 | 0 / 0 |
| resolved | all | 1 | 25 / 20 | 0 / 0 | 5 / 5 |
| resolved | all | 2 | 9 / 4 | 0 / 0 | 0 / 0 |
| resolved | none | 1 | 26 / 21 | 1 / 1 | 7 / 7 |
| resolved | none | 2 | 9 / 4 | 0 / 0 | 0 / 0 |
| messaged | counted | 1 | 20 / 17 | 0 / 0 | 4 / 4 |
| messaged | counted | 2 | 5 / 2 | 0 / 0 | 0 / 0 |
| messaged | all | 1 | 19 / 16 | 0 / 0 | 3 / 3 |
| messaged | all | 2 | 5 / 2 | 0 / 0 | 0 / 0 |
| messaged | none | 1 | 20 / 17 | 1 / 1 | 4 / 4 |
| messaged | none | 2 | 5 / 2 | 0 / 0 | 0 / 0 |
| generic | counted | 1 | 29 / 23 | 0 / 0 | 9 / 8 |
| generic | counted | 2 | 10 / 4 | 0 / 0 | 2 / 1 |
| generic | all | 1 | 28 / 22 | 0 / 0 | 8 / 7 |
| generic | all | 2 | 10 / 4 | 0 / 0 | 2 / 1 |
| generic | none | 1 | 30 / 24 | 1 / 1 | 9 / 8 |
| generic | none | 2 | 10 / 4 | 0 / 0 | 2 / 1 |
| used | counted | 1 | 21 / 18 | 0 / 0 | 6 / 6 |
| used | counted | 2 | 5 / 2 | 0 / 0 | 0 / 0 |
| used | all | 1 | 20 / 17 | 0 / 0 | 4 / 4 |
| used | all | 2 | 5 / 2 | 0 / 0 | 0 / 0 |
| used | none | 1 | 21 / 18 | 1 / 1 | 6 / 6 |
| used | none | 2 | 5 / 2 | 0 / 0 | 0 / 0 |

Antes (F10 del primer paso, nombre simple, por tipo): "solo métodos con un parámetro de un tipo del proyecto" daba
26 / 0 / 7 tipos; resuelto por imports da **21** / 0 / 7 (contados, piso 1). La diferencia son los homónimos.

## 3. Criterios de aceptación

- Los tres falsos por homónimo de F10 (`NameScope`, `Names`, `TypeTestReader`, que entraban por `Node` de
  JavaParser) **no aparecen en ninguna variante**.
- `AutopsyDesk.withSymptom(String, OwedLedger.Entry)` aparece en resolved, messaged y generic (destino `Entry`).
- guia `CellTable.among(List<Row>, Row, K)` aparece en **resolved** y **generic** (piso 1, cualquier denominador),
  pero **no en messaged**: el cuerpo no le manda mensajes a `before` (solo lo pasa a `siblings.indexOf`). Lo mismo
  `Outline.among`. Si F4 elige messaged, se pierde: a tener en cuenta en la muestra.

## 4. Sitios (piso 1, sin denominador; unión de las cuatro condiciones, 40 métodos)

- com.fpetrola.cerco.autopsy.AutopsyDesk.withSymptom(String, OwedLedger.Entry) -> Entry
- com.fpetrola.cerco.engine.Feed.sizeOf(SourceFile) -> SourceFile
- com.fpetrola.cerco.exemptions.EntryCheck.dateProblem(ExemptionEntry) -> ExemptionEntry
- com.fpetrola.cerco.io.Attempt.getOr(Action<T>, Function<IOException,T>) -> Action
- com.fpetrola.cerco.io.Attempt.getOrThrow(Action<T>, Function<IOException,X>) -> Action
- com.fpetrola.cerco.maven.ClaudeSettings.replaced(ArrayNode, HookSpec) -> HookSpec
- com.fpetrola.cerco.report.BacklogText.render(Catalog) -> Catalog
- com.fpetrola.cerco.report.ConsoleReport.autopsies(List<Owed>) -> ?
- com.fpetrola.cerco.report.ConsoleReport.diagnosis(Known, List<Finding>) -> Known
- com.fpetrola.cerco.report.ConsoleReport.headline(Outcome) -> Outcome
- com.fpetrola.cerco.report.ConsoleReport.reading(Finding) -> Finding
- com.fpetrola.cerco.report.JsonReport.document(Finding) -> Finding
- com.fpetrola.cerco.report.MirrorText.said(Profile, Measured) -> Profile
- com.fpetrola.cerco.report.SurveyReport.line(Surveyed, Finding) -> Finding
- com.fpetrola.cerco.rules.ClonedMethod.other(List<Site>, Site) -> ?
- com.fpetrola.cerco.rules.Compared.guarded(List<Term>) -> ?
- com.fpetrola.cerco.rules.ConditionRepeated.asked(Expression, Names) -> ?
- com.fpetrola.cerco.rules.DecisionDiagnosis.read(Decision, Project) -> ?
- com.fpetrola.cerco.rules.DecisionReader.common(List<Compared.Term>) -> ?
- com.fpetrola.cerco.rules.EnumDecidedOutside.keep(Map<String,List<Place>>, String, Place) -> ?
- com.fpetrola.cerco.rules.GatheringRule.where(ParsedFile, Node, String) -> ParsedFile
- com.fpetrola.cerco.rules.KeptTogether.shared(List<String>, Project) -> ?
- com.fpetrola.cerco.rules.KeptTogether.strangers(String, String, Project) -> Project
- com.fpetrola.cerco.rules.TypeTestDiagnosis.askers(List<TypeTest>, Project) -> ?
- com.fpetrola.cerco.rules.TypeTestDiagnosis.read(TypeTest, Project, Map<String,Set<String>>) -> TypeTest
- com.fpetrola.cerco.rules.UnpackedAtTheCall.holds(Declared, String) -> Declared
- com.fpetrola.cerco.rules.UnusedMember.readByReflection(Seen, Project) -> Seen
- com.fpetrola.cerco.rules.WalkedFromOutside.owner(Site, Project) -> Site
- com.fpetrola.cerco.surface.Proposal.byModule(List<Finding>) -> ?
- com.fpetrola.cerco.surface.SealUpkeep.adopt(Adoption, Map<ModulePath,List<Member>>) -> Adoption
- com.fpetrola.chuin.text.desktop.TextDesktop.clear(Screen) -> Screen
- com.fpetrola.guia.cells.Text.same(List<Ink>, List<Ink>) -> ?
- com.fpetrola.guia.cells.view.CellTable.among(List<Row>, Row, K) -> ?
- com.fpetrola.guia.cells.view.CellTable.drawnOf(Map<K,Cell>, Map<K,Cell>) -> ?
- com.fpetrola.guia.runtime.DeclaredOnly.told(Name, T) -> Name
- com.fpetrola.guia.runtime.KeyedGrove.Heard.level(Object, Tree<K>) -> Tree
- com.fpetrola.guia.swing.Outline.among(List<Node>, Node, K) -> ?
- com.fpetrola.guia.testkit.JavaSource.next(List<Lexeme>, Cursor, Hearing) -> ?
- com.fpetrola.guia.testkit.JavaSource.Quoted.unicode(Cursor) -> Cursor
- com.fpetrola.vigia.app.VigiaApp.described(MemoryScreen) -> MemoryScreen

`?` = ningún parámetro del proyecto recibe mensajes (está en resolved o generic, no en messaged).

## 5. Receptor de librería (pregunta abierta 4, solo el número)

Métodos que ignoran su objeto, sin parámetro del proyecto, cuyo parámetro con más mensajes es de una clase de
afuera: cerco **83 de librería** (JavaParser, sobre todo) y 28 de la JDK; chuin 0; guia 0 de librería y 7 de la JDK.

## 6. Muestra juzgada sitio por sitio (para F4)

Juzgué **todos** los sitios de las cuatro condiciones (piso 1, sin denominador; 40 métodos): más que la muestra de
10 por proyecto que pide F4, para poder comparar variantes sobre los mismos juicios. Un juez (Claude), proyectos del
mismo autor. V = verdadero (el comportamiento es del destino), D = discutible, F = falso.

| sitio | destino | juicio | motivo |
|---|---|---|---|
| cerco `AutopsyDesk.withSymptom(String, OwedLedger.Entry)` | Entry | V | arma el síntoma con `ruleId()` y `keys()` de la entrada |
| cerco `Feed.sizeOf(SourceFile)` | SourceFile | V | el tamaño es del archivo |
| cerco `EntryCheck.dateProblem(ExemptionEntry)` | ExemptionEntry | V | valida la fecha de la entrada |
| cerco `Attempt.getOr(Action, Function)` | Action | D | es el protocolo de `Attempt`; cabría como `default` de `Action` |
| cerco `Attempt.getOrThrow(Action, Function)` | Action | D | ídem |
| cerco `ClaudeSettings.replaced(ArrayNode, HookSpec)` | HookSpec | D | recorre JSON de librería; el hook decide qué reemplazar |
| cerco `BacklogText.render(Catalog)` | Catalog | F | presentación: el texto es del reporte, no del catálogo |
| cerco `ConsoleReport.diagnosis(Known, List<Finding>)` | Known | F | presentación |
| cerco `ConsoleReport.headline(Outcome)` | Outcome | F | presentación |
| cerco `ConsoleReport.reading(Finding)` | Finding | F | presentación |
| cerco `JsonReport.document(Finding)` | Finding | F | serialización del reporte |
| cerco `MirrorText.said(Profile, Measured)` | Profile | D | delegación de una línea (`profile.spread(m).said()`) |
| cerco `SurveyReport.line(Surveyed, Finding)` | Finding | F | presentación |
| cerco `EnumDecidedOutside.keep(Map, String, Place)` | Place (único) | F | trabaja sobre el `Map`; `Place` solo se guarda |
| cerco `GatheringRule.where(ParsedFile, Node, String)` | ParsedFile | F | fábrica de `Where` del ayudante base; el archivo es incidental |
| cerco `KeptTogether.strangers(String, String, Project)` | Project | V | pregunta al `Project` (ya juzgado así en F10) |
| cerco `KeptTogether.shared(List<String>, Project)` | Project (único) | V | ídem |
| cerco `TypeTestDiagnosis.read(TypeTest, Project, Map)` | TypeTest | V | comportamiento de `TypeTest` (F10) |
| cerco `TypeTestDiagnosis.askers(List<TypeTest>, Project)` | — | V | ídem (F10) |
| cerco `UnpackedAtTheCall.holds(Declared, String)` | Declared | V | `Declared` sabe si tiene esa parte |
| cerco `UnusedMember.readByReflection(Seen, Project)` | Seen | V | recorre lo que guarda `Seen` |
| cerco `WalkedFromOutside.owner(Site, Project)` | Site | V | `Site` puede decir el tipo de su dueño |
| cerco `SealUpkeep.adopt(Adoption, Map)` | Adoption | V | "adoptá todo, o la raíz vacía" es de `Adoption` |
| cerco `ConsoleReport.autopsies(List<Owed>)` | — | F | presentación |
| cerco `ClonedMethod.other(List<Site>, Site)` | Site (único) | F | trabaja sobre la lista |
| cerco `Compared.guarded(List<Term>)` | — | F | lista de términos, ayudante del propio `Compared` |
| cerco `ConditionRepeated.asked(Expression, Names)` | Names (único) | D | usa `names::chainOf` por referencia; el trabajo es sobre la expresión |
| cerco `DecisionDiagnosis.read(Decision, Project)` | — | D | delega en un `At` propio |
| cerco `DecisionReader.common(List<Term>)` | — | F | lista de términos |
| cerco `Proposal.byModule(List<Finding>)` | — | F | agrupa hallazgos para el texto de la propuesta |
| chuin `TextDesktop.clear(Screen)` | Screen | V | limpiar la pantalla es de `Screen` |
| guia `CellTable.among(List<Row>, Row, K)` | Row (único) | V | dónde está la fila entre sus hermanas (F10) |
| guia `Outline.among(List<Node>, Node, K)` | Node (único) | V | ídem |
| guia `KeyedGrove.Heard.level(Object, Tree)` | Tree | V | `tree.tell(...)` (F10) |
| guia `JavaSource.Quoted.unicode(Cursor)` | Cursor | V | lee del cursor (F10) |
| guia `DeclaredOnly.told(Name, T)` | Name | D | valida el valor, usa `name` solo para el mensaje |
| guia `VigiaApp.described(MemoryScreen)` | MemoryScreen | D | describe la pantalla para la app (F10) |
| guia `JavaSource.next(List<Lexeme>, Cursor, Hearing)` | — | D | recorre los lexemas (F10) |
| guia `Text.same(List<Ink>, List<Ink>)` | — | D | compara listas de tintas |
| guia `CellTable.drawnOf(Map, Map)` | — | F | trabaja sobre mapas |

### Precisión por variante (piso 1, sin denominador; V / D / F)

| condición | cerco | chuin | guia | V del total |
|---|---|---|---|---|
| resolved | 11 / 6 / 9 (26) | 1 / 0 / 0 | 4 / 3 / 0 (7) | 16 / 34 = 47 % |
| messaged | 9 / 4 / 7 (20) | 1 / 0 / 0 | 2 / 2 / 0 (4) | 12 / 25 = 48 % |
| generic | 11 / 6 / 13 (30) | 1 / 0 / 0 | 4 / 4 / 1 (9) | 16 / 40 = 40 % |
| used | 9 / 4 / 8 (21) | 1 / 0 / 0 | 4 / 2 / 0 (6) | 14 / 28 = 50 % |

Los denominadores y el piso 2 no cambian el cuadro: sacan sitios de los dos lados, y el piso 2 pierde `among`.

## 7. Elección (regla fijada en el plan, F4)

Ninguna variante cumple (1) ≥ 8 de 10 verdaderos: la mejor, **used**, da 14 de 28 (50 %); en cerco 9 de 21. La
condición (2) la cumplen resolved, generic y used. Por la regla del plan, **F4 no cambia la regla**: queda candidata
con "ajustar y volver a medir".

Lo que la muestra enseña para el ajuste: 8 de los 14 falsos de la unión (y 6 de los 8 falsos de used en cerco) son
**presentación o serialización**: un reporte que arma texto o JSON de un objeto del modelo (`ConsoleReport`,
`BacklogText`, `SurveyReport`, `JsonReport`, `Proposal`). Mover eso al modelo es lo contrario de separar el reporte.
Ajuste a medir: no contar métodos que solo devuelven texto armado con lo que leen del parámetro (o tipos cuyo rol es
escribir un reporte), y exigir "used". Sin esos 6, used daría 9 de 15 en cerco y 14 de 22 en total (64 %): todavía
bajo el 8 de 10.
