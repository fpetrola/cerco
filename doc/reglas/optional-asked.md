# Ficha: `optional-asked` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

En un mismo método, un `Optional` preguntado con `isPresent()` (o `isEmpty()` sobre algo declarado `Optional`) y tomado con `get()` u `orElseThrow()` sobre el mismo receptor. Clave `archivo|miembro|<receptor>`. Regla por archivo: corre en `quick` el día que se adopte.

Modelo que falta: `variation-as-data` (el mismo de `no-null-return`): si hay respuesta lo decide quien la recibe.
Arreglo: decidir la ausencia donde nace (`map`, `orElseGet`, `ifPresentOrElse`, o un objeto para el caso sin
respuesta). No es arreglo: cambiarla por otra de las tres (`optional-asked`, `optional-to-null`,
`sentinel-returned`) ni por un `boolean found` que viaja junto al valor.

Origen: gramática OOP, primer paso, pieza 4 (ausencia con alternativa).

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 11 |
| chuin | 1 (`chuin-text`) |
| guia | 0 |

## 3. Muestra, juzgada por Claude

| sitio | juicio |
|---|---|
| `Parser.parse` (`unit.isPresent()` + `unit.get()`) | verdadero: `map(...).orElseGet(...)` lo dice |
| `NameScope.packaged`, `Declarations.top` (`above` en un bucle) | verdadero, aunque el arreglo es `Stream.iterate` |
| `AbstractCercoMojo.gate` (`refusal`) | falso arreglable: `MojoFailureException` es chequeada y no sale de un lambda; `orElseThrow` con proveedor sí sirve |
| `QuickMojo.run`, `AskThenTell.setters`, `DecisionReader.ofChain`, `EnumDecidedOutside.constants`, `ToldOneByOne.run` | verdaderos |
| `MenuDesktop.click` (chuin) | verdadero |

Precisión de la muestra: 11/12 verdaderos. Alcance: la detección de `isEmpty()` mira nombres declarados `Optional` en
todo el archivo, no en el método; un homónimo en otro método del archivo puede sumar un falso (no apareció).

## 4. Propuesta (decide Fernando)

**Adoptar** después de F11 (cerco: 11 sitios). Ajuste menor recomendado: limitar los nombres `Optional` al método.
