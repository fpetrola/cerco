# Ficha: `type-fields` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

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

Los 7 sitios, juzgados por el tipo: `Outcome` 12, `Settings` 11, `Declared` 9 (cerco), `Painter` 16 (chuin), `KeyedTable` 9, `Vigia` 14 (guia): deuda (6). `AbstractCercoMojo` 16: formato público (los `@Parameter` son la configuración del `pom.xml`; D8.3). 6/7; muestra chica.

## 4. Propuesta (decide Fernando)

**Adoptar** con la salvedad firmada de `AbstractCercoMojo`.
