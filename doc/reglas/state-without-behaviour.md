# Ficha: `state-without-behaviour` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Una clase con al menos un campo de instancia cuyos métodos son todos accesores triviales (nombre de accesor o de
campo, con a lo sumo una sentencia que devuelve o guarda un nombre o un campo de `this`) o protocolo de objeto
(`equals/1`, `hashCode/0`, `toString/0`), o que no tiene métodos. Un getter que calcula cuenta como comportamiento.
Exentos por forma: la que extiende `*Exception` / `*Error` / `Throwable`, el `record`, y la clase con todos los
campos `final` y sin setters (el valor inmutable interrogado desde afuera es de `data-without-behaviour`). Lo que
queda es el bean mutable. Clave `archivo|<tipo calificado>`.

Modelo que falta: `behaviour-not-on-owner`. No es arreglo: un `describe()` que nadie llama.

Origen: gramática OOP, primer paso, pieza 2 (P08). En s2, 2,0 % de los tipos son solo datos.

## 2. Sondeo

Pendiente de F10. En cerco da cero (sumada a `SelfCheckTest`).

## 3. Muestra

Pendiente de F10.

## 4. Decisión

Pendiente.
