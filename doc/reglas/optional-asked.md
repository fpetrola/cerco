# Ficha: `optional-asked` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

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

Leí los 11 sitios de la muestra (10 de cerco, 1 de chuin).

| sitio | juicio |
|---|---|
| `Parser.parse` | verdadero: `map(...).orElseGet(...)` lo dice |
| `NameScope.packaged`, `Declarations.top`, `Names.field`, `DecisionReader.ofChain` (bucles sobre un `Optional`) | verdaderos; el arreglo es `Stream.iterate` |
| `AskThenTell.setters`, `EnumDecidedOutside.constants`, `ToldOneByOne.run` | verdaderos |
| `MenuDesktop.click` (chuin) | verdadero |
| `AbstractCercoMojo.gate`, `QuickMojo.run` | falsos arreglables: lanzan `MojoFailureException`, chequeada, que no sale de un lambda |

Precisión de la muestra: 9/11. Alcance: la detección de `isEmpty()` mira nombres declarados `Optional` en
todo el archivo, no en el método; un homónimo en otro método del archivo puede sumar un falso (no apareció).

## 4. Propuesta (decide Fernando)

**Adoptar** después de F11 (cerco: 11 sitios). Ajuste menor recomendado: limitar los nombres `Optional` al método.
