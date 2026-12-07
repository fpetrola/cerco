# Ficha: `state-without-behaviour` (adoptada en 0.37.0)

Estado: **adoptada en 0.37.0**, por decisión del usuario el 2026-12-07. Lo que sigue es la medición de cuando era candidata.

## 1. Definición

Una clase con al menos un campo de instancia cuyos métodos son todos accesores triviales (nombre de accesor o de
campo, con a lo sumo una sentencia que devuelve o guarda un nombre o un campo de `this`) o protocolo de objeto
(`equals/1`, `hashCode/0`, `toString/0`), o que no tiene métodos. Un getter que calcula cuenta como comportamiento.
Exentos por forma: la que extiende `*Exception` / `*Error` / `Throwable`, el `record`, y la clase con todos los
campos `final` y sin setters (el valor inmutable interrogado desde afuera es de `data-without-behaviour`). Lo que
queda es el bean mutable. Clave `archivo|<tipo calificado>`.

Modelo que falta: `behaviour-not-on-owner`. No es arreglo: un `describe()` que nadie llama.

Origen: gramática OOP, primer paso, pieza 2 (P08). En s2, 2,0 % de los tipos son solo datos.

## 2. Sondeo (cerco 0.36.0 sobre cerco, chuin y guia)

| proyecto | hallazgos |
|---|---|
| cerco | 0 |
| chuin | 0 |
| guia | 0 |

## 3. Muestra, juzgada por Claude

Sin hallazgos. El espejo da 2,9–11 % de tipos solo datos sin exenciones (s2: 2,0 %): los exentos son records, excepciones e inmutables.

## 4. Propuesta (decide Fernando)

**No adoptar todavía** (cero en tres proyectos; ya está en `HELD_CANDIDATES`, cerco no puede empeorar).
