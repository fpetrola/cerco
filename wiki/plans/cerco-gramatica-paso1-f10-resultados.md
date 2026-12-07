# F10: sondeo de la gramática, primer paso (cerco 0.36.0)

Sondeo con `mvn com.github.fpetrola:cerco:0.36.0:survey -Dcerco.sample=10`, una corrida por vez: cerco en su
checkout (solo escribe `target/`), chuin (`9c8012f`) y guia (`a2408ac`) en copias del árbol versionado bajo el
scratchpad (nunca dentro de los proyectos). La comparación es contra la fila de **REFERENCIA de s2** (status, punto 1),
no contra otros proyectos Java. Variantes pedidas por la revisión: `GrammarVariantsMetricTest` (`@Tag("metrics")`).

## 1. Espejo contra s2

| medida | s2 | cerco | chuin-text | guia (rango por módulo) |
|---|---|---|---|---|
| sentencias p95 / p99 | 8 / 15 | 8 / 14 | 6 / 13 | 3–11 / 5–15 |
| decisiones p95 / p99 | 2 / 5 | 3 / 6 | 2 / 6 | 0–7 / 0–7 |
| parámetros p99 | 3 | 4 | 4 | 1–6 |
| métodos por tipo p50/p90/p95/p99 | 5/25/39/84 | 2/7/10/15 | 3/13/15/25 | ≤ 4/11/12/26 |
| campos por tipo p95 / p99 | 5 / 8 | 5 / 8 | 6 / 8 | 1–8 / 1–14 |
| profundidad de `extends` (máx) | 6 | 5 | 1 | 1 |
| sin condicional % | 78,3 | 79,8 | 83,4 | 74–100 |
| redefine % | 24,0 | 20,0 | 85,7 | 33–100 |
| decisiones de tipo % | 0,4 | 0,0 | 0,0 | 0,0 |
| en familias % | 45,8 | 32,2 | 62,1 | 0–45 |
| reenvío a campo / a sí mismo % | 5,7 / 8,9 | 6,7 / 2,3 | 24,8 / 13,0 | 2–27 / 0–12 |
| iteración interna % | 72,7 | 82,7 | 41,3 | 54–100 |
| usa su objeto % | 90,3 | 79,0 | 92,8 | 64–96 |
| tipos solo datos % | 2,0 | 11,2 | 2,9 | 0–10 |

Lectura: los tamaños de método de los tres proyectos caen en la cola de s2 (sentencias 15 y parámetros 3 están en
su p99); Java tiene tipos más chicos (métodos por tipo muy por debajo de s2) y casi nada de decisión de tipo (las
reglas activas ya la cierran). Lo que más se aparta en cerco es **usa su objeto** (79 % contra 90 %) y **solo datos**
(11 %, sin exenciones: records e inmutables), que es lo que miden las dos candidatas de P08.

## 2. Por regla

"Juzgados" cuenta los sitios que leí en el código; en los techos la medida es exacta por construcción y lo que se
juzga es si el sitio es deuda real.

| regla | cerco | chuin | guia | muestra juzgada | propuesta |
|---|---|---|---|---|---|
| `method-statements` (15) | 8 | 9 | 5 | sin juzgar sitio por sitio | compatible con 15; ajustar y volver a medir fuera del autor |
| `method-parameters` (3) | 23 | 12 | 3 | sin juzgar sitio por sitio | ajustar y volver a medir (3 o 4) |
| `method-decisions` (4) | 27 | 10 | 8 | sin juzgar sitio por sitio | ajustar y volver a medir (4 o 5; s2 p99 5) |
| `method-nesting` (2) | 18 | 1 | 0 | sin juzgar sitio por sitio | ajustar y volver a medir |
| `type-fields` (8) | 4 | 1 | 2 | 7 de 7 leídos por nombre: 6 deuda, 1 formato (`AbstractCercoMojo`) | adoptar con salvedad firmada |
| `type-methods` (60) | 0 | 0 | 0 | — | no adoptar todavía |
| `overridden-to-nothing` | 0 | 0 | 1 | 1/1 probable; **evidencia escasa (n=1)** | adoptar con la letra de la gramática, o volver a medir con oozx |
| `refused-in-the-root` | 0 | 0 | 0 | — | no adoptar todavía |
| `optional-asked` | 11 | 1 | 0 | 9/11 leídos verdaderos | adoptar (ajuste menor: alcance por método) |
| `optional-to-null` | 4 | 0 | 0 | 4/4; **evidencia escasa (un proyecto)** | adoptar |
| `sentinel-returned` | 3 | 1 | 1 | 2/5 (los `""` son texto); **evidencia escasa (n≤2 por proyecto)** | ajustar y volver a medir |
| `method-ignores-its-object` | 99 tipos | 0 | 15 | ver abajo | ajustar y volver a medir, sin variante elegida |
| `state-without-behaviour` | 0 | 0 | 0 | — | no adoptar todavía |

Puntos que pidió la revisión:

- **`optional-asked`**: leí los 11 sitios de la muestra (10 de cerco, 1 de chuin). Verdaderos (9): `Parser.parse`,
  `NameScope.packaged`, `Declarations.top`, `Names.field`, `DecisionReader.ofChain`, `ToldOneByOne.run`,
  `AskThenTell.setters`, `EnumDecidedOutside.constants`, `MenuDesktop.click` (chuin). Falsos arreglables (2):
  `AbstractCercoMojo.gate` y `QuickMojo.run`, que lanzan `MojoFailureException` (chequeada, no sale de un lambda).
  El conjunto de nombres `Optional` para `isEmpty()` es por archivo; ningún sitio dependió de eso.
- **`method-ignores-its-object`**:
  - 99 (survey) contra 96 (`GrammarVariantsMetricTest`): la regla mira clases, enums y records; el test de variantes
    solo clases. La diferencia son 3 enums o records.
  - Variantes: tal cual 96 / 0 / 15; piso ≥ 2 → 46 / 0 / 2; sobre todos los métodos → 95 / 0 / 13; solo métodos con
    un parámetro de un tipo del proyecto → 26 / 0 / 7; esa con piso 2 y sobre todos → 8 / 0 / 0.
  - Los 8 de cerco (piso 2), juzgados por la firma de los métodos que ignoran su objeto:
    verdaderos 2 (`KeptTogether`: `strangers(..., Project)`, `shared(..., Project)` son preguntas al `Project`;
    `TypeTestDiagnosis`: `askers` y `read` son comportamiento de `TypeTest`); discutibles 3 (`ConsoleReport`: el
    formato de `Outcome`/`Finding` es del reporte; `EnumDecidedOutside.keep(Map, String, Place)`; `Attempt.getOr*`,
    que reciben una `Action`); falsos 3 (`NameScope`, `Names`, `TypeTestReader`: entran por `Node`, que es de
    JavaParser pero coincide por nombre simple con `PackageGraph.Node`: la variante compara nombres simples y se
    confunde con homónimos). 2/8.
  - Los 7 de guia (sin piso): verdaderos probables 4 (`CellTable.among(List<Row>, Row, K)` y `Outline.among`, que
    son de `Row`/`Node`; `Quoted.unicode(Cursor)`, de `Cursor`; `Heard.level(Object, Tree)`, de `Tree`); discutibles
    3 (`VigiaApp.described(MemoryScreen)`, `DeclaredOnly.told(Name, T)`, `JavaSource.next(List, Cursor, Hearing)`).
  - `CellTable.among` está en la variante sin piso y **se pierde con piso 2** (CellTable tiene un solo método que
    recibe un tipo del proyecto). `AutopsyDesk.withSymptom(String, OwedLedger.Entry)` **no está entre los 8**: el
    tipo escrito calificado (`OwedLedger.Entry`) no coincide por nombre simple, así que la variante lo pierde.
  - Conclusión: ninguna variante se sostiene con esta muestra (2/8 en cerco, pierde verdaderos claros y cuenta
    homónimos). Ajustar y volver a medir: resolver los tipos de los parámetros con `ImportTable` antes de elegir piso.
- **`sentinel-returned`**: ningún hallazgo es `compare*` ni override; conviene exceptuarlos igual (un `compareTo`
  que devuelve `-1` es contrato). Los tres de cerco son `""` de texto concatenado: falsos.
- **`optional-to-null`**: dos `orElse(null)` en un método comparten clave; el baseline contado los cuenta por
  multiplicidad: arreglar uno baja la cuenta, no hay pérdida.
- **Deuda `ObjectProtocol`**: el protocolo de objeto sigue escrito tres veces (`ClonedMethod.OBJECT_METHODS`,
  `UnpromisedMember.OBJECT`, `measure/ObjectProtocol`). Migrar las dos reglas viejas va en F11, con goldens idénticos.

## 3. Umbrales

- Sentencias 15: **compatible con 15** (p99 14 / 13 / ≤ 15). Es circular: un p99 deja afuera alrededor del 1 % por
  construcción, así que "el techo cae en el p99" dice poco. Además cerco vive bajo `method-length` 35 desde 0.35.0
  (sesgo hacia métodos cortos), y los tres proyectos son del mismo autor.
- Decisiones: 4 deja 27 en cerco; s2 p99 es 5. Medir con 5 antes de decidir.
- Parámetros 3: es el p99 de s2, pero en Java da 23 en cerco; empezar en 4 o adoptar después de F11.
- `method-ignores-its-object`: sin umbral elegido (ver arriba).

## 4. Tamaño estimado de F11 (cerco)

| regla | sitios | costo |
|---|---|---|
| `optional-to-null` | 4 | bajo |
| `optional-asked` | 11 | bajo |
| `method-statements` | 8 | medio |
| `method-nesting` | 18 | medio |
| `type-fields` | 3 + salvedad | medio (`Outcome`, `Settings`, `Declared`) |
| `method-parameters` (3) | 23 | alto |
| `method-decisions` (4) | 27 | alto |
| `overridden-to-nothing` | 0 | ya en cero |

4 + 11 + 8 + 18 + 3 = **44** sitios para las cinco baratas y medias; con parámetros y decisiones, **94**.

**Pausa**: Fernando decide regla por regla (adoptar, ajustar y volver a medir, o descartar).
