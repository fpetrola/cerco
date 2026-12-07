# Ficha: `sentinel-returned` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Un método que devuelve `int`, `long` o `String` con un `return` de un literal negativo o `""` y otro `return` que no es ese literal. `orElse("")` no cuenta: ahí la ausencia se decide donde nace. Clave `archivo|miembro|<literal>`. Regla por archivo: corre en `quick` el día que se adopte.

Modelo que falta: `variation-as-data` (el mismo de `no-null-return`): si hay respuesta lo decide quien la recibe.
Arreglo: decidir la ausencia donde nace (`map`, `orElseGet`, `ifPresentOrElse`, o un objeto para el caso sin
respuesta). No es arreglo: cambiarla por otra de las tres (`optional-asked`, `optional-to-null`,
`sentinel-returned`) ni por un `boolean found` que viaja junto al valor.

Origen: gramática OOP, primer paso, pieza 4 (ausencia con alternativa).

## 2. Sondeo

Pendiente de F10. En cerco: 2 sitios (`ConsoleReport.diagnosis`, `SealFile.generics`).

## 3. Muestra

Pendiente de F10.

## 4. Decisión

Pendiente.
