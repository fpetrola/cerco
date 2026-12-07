# Ficha: `method-nesting` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

## 1. Definición

Techo de la gramática OOP (pieza 1): 3 niveles (2 al medirla como candidata), con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 18 |
| chuin | 1 |
| guia | 0 |

Espejo: p99 cerco 3, chuin-text 2, guia ≤ 2.

## 3. Muestra, juzgada por Claude

Muestra sin juzgar sitio por sitio (la medida es exacta). chuin 1 y guia 0: muestra chica.

## 4. Propuesta (decide Fernando)

**Ajustar y volver a medir**: la evidencia fuera de cerco es casi nula.
