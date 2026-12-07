# Ficha: `method-nesting` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Techo de la gramática OOP (pieza 1): 2 niveles, con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 18 |
| chuin | 1 |
| guia | 0 |

Espejo: p99 cerco 3, chuin-text 2, guia ≤ 2.

## 3. Muestra, juzgada por Claude

Verdaderos: bucles con `if` dentro de lambdas de reglas.

## 4. Propuesta (decide Fernando)

**Adoptar** después de F11 (18 sitios, arreglo mecánico: extraer el paso de adentro).
