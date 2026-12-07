# Ficha: `method-statements` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Techo de la gramática OOP (pieza 1): 15 sentencias, con la medida de `measure/` (la misma del espejo). Constante de la
regla, no de `Settings`; un id nuevo, así que `method-length` y `file-length` no cambian.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 8 |
| chuin | 9 (`chuin-demo` 6, `chuin-text` 3) |
| guia | 5 |

Espejo: p99 de cerco 14, de chuin-text 13, de guia 6–15: el techo 15 de s2 cae justo en la cola de los tres. **Confirma 15.**

## 3. Muestra, juzgada por Claude

Los 8 de cerco son métodos de reglas que narran pasos (`RepeatedStatements`, `AbsenceAsState.inspect`): verdaderos. chuin-demo son `main` de demostración.

## 4. Propuesta (decide Fernando)

**Adoptar con 15** después de F11 (8 sitios).
