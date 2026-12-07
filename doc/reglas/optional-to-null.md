# Ficha: `optional-to-null` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

## 1. Definición

Toda llamada `.orElse(null)`: el `Optional` vuelve a ser una referencia que puede ser nula. Clave `archivo|miembro|orElse(null)`. Regla por archivo: corre en `quick` el día que se adopte.

Modelo que falta: `variation-as-data` (el mismo de `no-null-return`): si hay respuesta lo decide quien la recibe.
Arreglo: decidir la ausencia donde nace (`map`, `orElseGet`, `ifPresentOrElse`, o un objeto para el caso sin
respuesta). No es arreglo: cambiarla por otra de las tres (`optional-asked`, `optional-to-null`,
`sentinel-returned`) ni por un `boolean found` que viaja junto al valor.

Origen: gramática OOP, primer paso, pieza 4 (ausencia con alternativa).

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 4 (2 en `ConditionalChain.branches`, misma clave) |
| chuin | 0 |
| guia | 0 |

## 3. Muestra, juzgada por Claude

Los cuatro son verdaderos: JavaParser devuelve `Optional` y el código lo vuelve `null` para comparar o recorrer.
Clave repetida: dos `orElse(null)` en un mismo método comparten `archivo|miembro|orElse(null)`; el baseline contado
los cuenta por multiplicidad, así que arreglar uno baja la cuenta y no se pierde nada.

## 4. Propuesta (decide Fernando)

**Evidencia escasa: un solo proyecto.** Adoptar después de F11 (4 sitios en cerco, arreglo barato).
