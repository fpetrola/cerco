# Ficha: `sentinel-returned` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Un método que devuelve `int`, `long` o `String` con un `return` de un literal negativo o `""` y otro `return` que no es ese literal. `orElse("")` no cuenta: ahí la ausencia se decide donde nace. Clave `archivo|miembro|<literal>`. Regla por archivo: corre en `quick` el día que se adopte.

Modelo que falta: `variation-as-data` (el mismo de `no-null-return`): si hay respuesta lo decide quien la recibe.
Arreglo: decidir la ausencia donde nace (`map`, `orElseGet`, `ifPresentOrElse`, o un objeto para el caso sin
respuesta). No es arreglo: cambiarla por otra de las tres (`optional-asked`, `optional-to-null`,
`sentinel-returned`) ni por un `boolean found` que viaja junto al valor.

Origen: gramática OOP, primer paso, pieza 4 (ausencia con alternativa).

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 3 (`""`) |
| chuin | 1 (`-1`) |
| guia | 1 (`-1`) |

## 3. Muestra, juzgada por Claude

| sitio | juicio |
|---|---|
| `ConsoleReport.listed`, `ConsoleReport.diagnosis`, `Signature.generics` (`""`) | **falsos**: es texto que se concatena, vacío cuando no hay nada que decir; nadie lo compara |
| `TextDesktop.windowUnder` (chuin, `-1`) | verdadero: el llamador pregunta `< 0` |
| `PaperStage.Line.at` (guia, `-1`) | verdadero |

Ninguno es un `compare*` ni un override (los dos casos que la revisión pidió mirar): no aparecieron; un `compareTo` que
devuelve `-1` sería falso y conviene exceptuarlo por nombre.

## 4. Propuesta (decide Fernando)

**Evidencia escasa (n≤2 por proyecto).** **Ajustar y volver a medir**: quitar `""` (o exigir que el llamador compare con él), exceptuar `compare*` y `@Override`. Con eso queda solo `-1`.
