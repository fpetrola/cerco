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

Antes (F10 del primer paso, nombre simple, por tipo): "solo métodos con un parámetro de un tipo del proyecto" daba
26 / 0 / 7 tipos; resuelto por imports da **21** / 0 / 7 (contados, piso 1). La diferencia son los homónimos.

## 3. Criterios de aceptación

- Los tres falsos por homónimo de F10 (`NameScope`, `Names`, `TypeTestReader`, que entraban por `Node` de
  JavaParser) **no aparecen en ninguna variante**.
- `AutopsyDesk.withSymptom(String, OwedLedger.Entry)` aparece en resolved, messaged y generic (destino `Entry`).
- guia `CellTable.among(List<Row>, Row, K)` aparece en **resolved** y **generic** (piso 1, cualquier denominador),
  pero **no en messaged**: el cuerpo no le manda mensajes a `before` (solo lo pasa a `siblings.indexOf`). Lo mismo
  `Outline.among`. Si F4 elige messaged, se pierde: a tener en cuenta en la muestra.

## 4. Sitios (piso 1, sin denominador; unión de las tres condiciones, 40 métodos)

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

## 6. Para F4

La muestra juzgada sitio por sitio va acá antes de tocar la regla (F4). La variante esperada por el plan ("por
método, sin piso, messaged") da 20 / 1 / 4 métodos; con la regla de elección, conservar `CellTable.among` pide
resolved o generic (26 / 1 / 7 y 30 / 1 / 9).
