# Ficha: `method-parameters` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Techo de la gramática OOP (pieza 1): 3 parámetros, con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 23 |
| chuin | 12 |
| guia | 3 |

Espejo: p99 cerco 4, chuin-text 4, guia ≤ 3 salvo guia-swing 6. s2: p99 3.

## 3. Muestra, juzgada por Claude

Los de cerco son en su mayoría `finding(file, node, detail, spot...)` y lecturas de reglas que pasan cuatro cosas que viajan juntas: verdaderos (falta un `Where`/contexto).

## 4. Propuesta (decide Fernando)

**Ajustar**: medir con 4 primero (cerco bajaría a pocos) o adoptar 3 tras F11 (23 sitios, el más caro).
