# Ficha: `type-fields` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Techo de la gramática OOP (pieza 1): 8 campos, con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 4 (`Outcome` 12, `AbstractCercoMojo` 16, `Settings` 11, `Declared` 9) |
| chuin | 1 (`Painter` 16) |
| guia | 2 (`KeyedTable` 9, `Vigia` 14) |

Espejo: p99 cerco 8; s2 p99 8.

## 3. Muestra, juzgada por Claude

Verdaderos salvo `AbstractCercoMojo` (los `@Parameter` son la configuración pública del `pom.xml`; ver D8.3).

## 4. Propuesta (decide Fernando)

**Adoptar** con la salvedad firmada de `AbstractCercoMojo`.
