# Ficha: `optional-to-null` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Toda llamada `.orElse(null)`: el `Optional` vuelve a ser una referencia que puede ser nula. Clave `archivo|miembro|orElse(null)`. Regla por archivo: corre en `quick` el día que se adopte.

Modelo que falta: `variation-as-data` (el mismo de `no-null-return`): si hay respuesta lo decide quien la recibe.
Arreglo: decidir la ausencia donde nace (`map`, `orElseGet`, `ifPresentOrElse`, o un objeto para el caso sin
respuesta). No es arreglo: cambiarla por otra de las tres (`optional-asked`, `optional-to-null`,
`sentinel-returned`) ni por un `boolean found` que viaja junto al valor.

Origen: gramática OOP, primer paso, pieza 4 (ausencia con alternativa).

## 2. Sondeo

Pendiente de F10. En cerco: 4 sitios (`ConditionalChain` ×2, `EnumDecidedOutside`, `SetFromOutside`).

## 3. Muestra

Pendiente de F10.

## 4. Decisión

Pendiente.
