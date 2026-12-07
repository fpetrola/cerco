# Ficha: `method-statements` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

## 1. Definición

Techo de la gramática OOP (pieza 1): 15 sentencias, con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 8 |
| chuin | 9 (`chuin-demo` 6, `chuin-text` 3) |
| guia | 5 |

Espejo: p99 de cerco 14, de chuin-text 13, de guia 6–15: **compatible con 15**. Es circular (un p99 deja afuera ~1 % por construcción), cerco vive bajo `method-length` 35 (sesgo) y los tres proyectos son del mismo autor.

## 3. Muestra, juzgada por Claude

Muestra sin juzgar sitio por sitio: la medida es exacta; si cada sitio es deuda no lo leí. Nombres vistos: `RepeatedStatements`, `AbsenceAsState.inspect` (cerco), los `main` de `chuin-demo`.

## 4. Propuesta (decide Fernando)

**Ajustar y volver a medir** fuera de los proyectos del autor; 15 es compatible.
