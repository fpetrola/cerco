# Ficha: `method-decisions` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Techo de la gramática OOP (pieza 1): 4 decisiones, con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 27 |
| chuin | 10 |
| guia | 8 |

Espejo: p95 de cerco 3, p99 6; chuin-text p99 6; guia ≤ 5 salvo casciian 7. s2: p95 2, p99 5.

## 3. Muestra, juzgada por Claude

Los de cerco son reglas con filtros de forma (`PluralName.signals`, `UnusedMember.gather`): verdaderos en la cuenta, pero muchos `&&` de un solo filtro inflan; el arreglo es un predicado con nombre.

## 4. Propuesta (decide Fernando)

**Ajustar y volver a medir**: s2 da p99 5; con techo 5 la cuenta en cerco bajaría a la mitad. Decidir 4 o 5.
