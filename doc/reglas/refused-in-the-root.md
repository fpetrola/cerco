# Ficha: `refused-in-the-root` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

## 1. Definición

Un método heredable (ni `static` ni `private`) cuyo cuerpo es un solo `throw`, en un tipo que tiene subtipos en el
proyecto, y que no redefine nada de un supertipo del proyecto (eso es de `overridden-to-nothing`). Incluye el
`default` que tira en una interfaz con implementadores. Un hallazgo por método; regla de proyecto.

Modelo que falta: `hierarchy-without-is-a`. Arreglo: declarar el método `abstract`, para que cada subtipo diga qué
hace, o bajarlo a los subtipos que lo tienen. No es arreglo: cambiar el `throw` por un cuerpo vacío o por
`return null`.

Origen: gramática OOP, primer paso, pieza 3 (conformidad, §3.1 P20 y §4.2). Es la otra mitad de la conformidad: el
supertipo que promete lo que no tiene, en vez del subtipo que rechaza lo que heredó.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 0 |
| chuin | 0 |
| guia | 0 |

## 3. Muestra, juzgada por Claude

Sin hallazgos que juzgar. El caso de prueba y el de anónimas (fix 00212e5) fijan la forma.

## 4. Propuesta (decide Fernando)

**No adoptar todavía**: cero en tres proyectos no muestra que encuentre casos reales; volver a medir con oozx.
