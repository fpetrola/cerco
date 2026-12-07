# Ficha: `method-parameters` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

## 1. Definición

Techo de la gramática OOP (pieza 1): 4 parámetros (3 al medirla como candidata), con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 23 |
| chuin | 12 |
| guia | 3 |

Espejo: p99 cerco 4, chuin-text 4, guia ≤ 3 salvo guia-swing 6. s2: p99 3.

## 3. Muestra, juzgada por Claude

Muestra sin juzgar sitio por sitio (la medida es exacta). guia: 3 sitios, muestra chica.

## 4. Propuesta (decide Fernando)

**Ajustar y volver a medir** con 3 y con 4.
