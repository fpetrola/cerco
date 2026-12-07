# cerco, gramática paso 2 — F0: línea de base y sondas previas

> **Fecha**: 2026-12-07. **Base**: `29f239e` (0.37.0 más los menores de la revisión). Sin código de producción.
> Sonda: `T/golden/ModelProbesMetricTest` (`@Tag("metrics")`, imprime y no afirma) con `T/golden/DiscriminatorProbe`.
> Corrida: `mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups= -Dtest=ModelProbesMetricTest
> -Dcerco.variants=S/chuin,S/guia`. Solo `src/main/java`, sin generado.

## 1. Línea de base

- `mvn -q verify` verde: **570 tests**, 0 fallas, ~13 s de pared. `git diff --stat src/test/resources/golden/` vacío.
- `S/chuin` coincide con `9c8012f` (solo difiere `.cerco/`, que no se lee). `S/guia` **no** coincidía con `a2408ac`:
  era una copia del árbol de trabajo de guia con cambios sin commitear (20 archivos, entre ellos `Fields`, `Guia`,
  `Kernel`, `Kinds`). Se recreó con `git archive a2408ac`; la vieja quedó en `S/guia.old`. Todas las cifras de guia
  de abajo son de `a2408ac`.

## 2. Cifras por sonda

| sonda | cerco | chuin | guia |
|---|---|---|---|
| tipos no interfaz | 427 | 93 | 210 |
| (a) discriminador D5 en 3+ métodos | 0 | 0 | 0 |
| (a) sujeto (campo) en 3+ métodos | 0 | 0 | 1 (ya lo da `state-asked-across-methods`) |
| (a) sujeto nuevo, % de clases | 0 % | 0 % | 0 % |
| (a) cerca: en exactamente 2 métodos, discriminador / sujeto | 3 / 6 | 0 / 2 | 0 / 1 |
| (b) conceptos (tipo, nombre) 4+ firmas 3+ tipos, con genéricos | 22 / 232 firmas | 9 / 107 | 14 / 149 |
| (b) sin `GenericNames` (D6) | **15 / 131** | **8 / 91** | **10 / 92** |
| (c) tríos en 3+ métodos de 2+ tipos | 10 | 9 | 39 |
| (c) firmas distintas / pares trío-firma | 44 / 44 | 14 / 32 | 22 / 226 |
| (d) interfaz vacía o de solo getters, 2+ implementadores | 0 | 0 | 1 (`Kit`) |
| (d) afuera por U1 (un implementador) | 0 | 4 | 24 |
| (e) `default` de cuerpo vacío | 1 (`Inspection.hear`) | 46 en 4 interfaces (`KeyVisitor`) | 0 |

Primeros de (b) sin genéricos: cerco `String rule` 28 firmas / 24 tipos, `String type` 19/10, `String file` 10/9,
`String ruleId` 8/6; chuin `int column` 20/15, `int row` 19/14, `int columns` 13/8; guia `String word` 21/20,
`int width` 17/9, `String where` 10/10. Primeros de (c): cerco `CompilationUnit unit, List<Site> sites, ParsedFile
file` (9); chuin `Screen screen, int column, int row` (5); guia `GroupView view, Life owned, Lifetime within` (6).

### Cómo lee (a) la sonda

Dos lecturas, para servir a F5 con el requisito de P03 (la regla sigue al **sujeto**, no a la forma):

- **por discriminador**, como lo escribe D5: `f.isX()`, `isX()` / `this.isX()`, `f.q() == K`, `q() == K` (también
  `!=` y `equals`), en condición de `if`, `while`, `do`, `for`, ternario y operando de `&&` / `||`. Fuera: campo
  pelado, parámetros y locales, la lista cerrada de consultas de la JDK, `equals` / `hashCode`, métodos `static`.
- **por sujeto**: todo lo anterior más el campo pelado (contra constante con nombre o como bandera), agrupado por el
  campo; una consulta sin argumentos cuyo cuerpo entero es `return <expresión sobre un solo campo>` (sin llamadas ni
  ternario: `isPaid()` → `status == PAID`) se resuelve a ese campo y deja de contarse como método que pregunta.
  Preguntas distintas sobre un mismo campo suman. Se marca aparte cuando el campo pelado ya llega a 3 (lo da
  `state-asked-across-methods`).

Verificada sobre un fixture a mano (en el scratchpad, no versionado): `isPaid()` en 2 métodos más `status ==
NEW` en otro dan `status` en 3 por sujeto y nada por discriminador.

## 3. Comparación con r6 (orden de r6: chuin / guia / cerco)

| | r6 | F0 | lectura |
|---|---|---|---|
| (b) conceptos / firmas | 7/87, 10/98, 12/100 | 8/91, 10/92, 15/131 | cerca. cerco creció de 313 a 346 archivos desde 0.35.0; las 19 palabras de D6 no son las de r6 (que no quedaron escritas) |
| (c) tríos / firmas | 9/32, 40/264, 10/43 | 9/32, 39/226, 10/44 | r6 contaba **pares trío-firma**, no firmas distintas: con esa cuenta, chuin y cerco coinciden; guia baja 15 % (otro árbol: r6 no fijó el commit) |

Ninguna diferencia grande que señale un error de la sonda o de la lista; lo de guia en (c) se vuelve a mirar en F9.

## 4. ¿Hay al menos 3 casos donde mirar?

| fase | regla | casos | propuesta |
|---|---|---|---|
| F3–F4 | `method-ignores-its-object` | ya medida en F10 del primer paso (99 / 0 / 15) | seguir |
| F5 | `question-asked-across-methods` | **0 / 0 / 0** por discriminador y por sujeto nuevo | **proponer saltearla** (regla de cero, no es contrapeso). Decide Fernando; si se construye igual, no hay muestra que juzgar en estos tres proyectos |
| F6 | `family-asked-has-operation` | sin sonda en F0 (el plan no la pide); `hierarchy-asked-from-outside` ya tiene cifras | seguir |
| F7 | `total-visitor` | 1 / 46 / 0 | seguir (además es contrapeso) |
| F8 | `concept-as-primitive` | 15 / 8 / 10 conceptos | seguir |
| F9 | `parameters-travel-together` | 10 / 9 / 39 tríos | seguir |
| F10 | `primitive-where-type-exists` | sin sonda en F0; r6 #13 y (b) (`String ruleId` 8 firmas con `Rule` en el índice) | seguir |
| F11 | `hollow-abstraction` | 0 / 0 / 1 | contrapeso: se construye igual |

Nota para F5: con la lectura por sujeto también da cero (solo `SchemaDraft.Declaration.found` en guia, que ya da la
regla activa). Lo más cercano son 6 sujetos en 2 métodos en cerco.
