# Ficha: `method-decisions` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

## 1. Definición

Techo de la gramática OOP (pieza 1): 5 decisiones (4 al medirla como candidata), con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 27 |
| chuin | 10 |
| guia | 8 |

Espejo: p95 de cerco 3, p99 6; chuin-text p99 6; guia ≤ 5 salvo casciian 7. s2: p95 2, p99 5.

## 3. Muestra, juzgada por Claude

Muestra sin juzgar sitio por sitio (la medida es exacta). Nombres vistos en cerco: `PluralName.signals`, `UnusedMember.gather`.

## 4. Propuesta (decide Fernando)

**Ajustar y volver a medir**: s2 da p99 5; con techo 5 la cuenta en cerco bajaría a la mitad. Decidir 4 o 5.
