# Ficha: `method-ignores-its-object` (candidata)

Estado: **candidata, sin decidir**.

## 1. Definición

Un hallazgo por tipo (clase, enum o record; no interfaces ni anotaciones) cuando más del 10 % de sus métodos ignora
su objeto. Cuenta un método de instancia, con cuerpo, sin `@Override`, cuyo cuerpo no es vacío, ni solo un `throw`,
ni solo un `return` de literal. "Ignora su objeto" es lo contrario de `MethodShape.usesItsObject()`: no nombra
`this` ni `super`, no llama a un método sin receptor, no usa un nombre que no sea local, parámetro, tipo o
constante ajena. Clave `archivo|<tipo calificado>`; los métodos van en el detalle, no en la clave.

Modelo que falta: `behaviour-not-on-owner`. Arreglo: llevar el método al tipo de lo que trabaja. No es arreglo:
leer un campo sin usarlo, o volver el método `static` privado.

Origen: gramática OOP, primer paso, pieza 2 (P08). En s2 el 90,3 % de los métodos usa su objeto.

## 2. Sondeo

Pendiente de F10. En cerco: 100 tipos. Riesgo conocido: con umbral de proporción, sumar un método limpio saca el
hallazgo; F10 evalúa un piso absoluto.

## 3. Muestra

Pendiente de F10.

## 4. Decisión

Pendiente.
