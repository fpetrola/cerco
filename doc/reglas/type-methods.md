# Ficha: `type-methods` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

## 1. Definición

Techo de la gramática OOP (pieza 1): 60 métodos, con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 0 |
| chuin | 0 |
| guia | 0 |

Espejo: máximo de cerco 25, chuin 29, guia 26; s2 p99 84.

## 3. Muestra, juzgada por Claude

Sin hallazgos.

## 4. Propuesta (decide Fernando)

**No adoptar todavía**: el techo no muerde en ningún proyecto; ya está en `HELD_CANDIDATES`.
