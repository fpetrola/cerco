# Ficha: `state-asked-across-methods`

Estado: **adoptada en 0.15.0** por decisión de Fernando (2026-11-11), después de medirla en un segundo proyecto.

## 1. Definición

Un campo de instancia que su propia clase testea en 3 o más métodos, como bandera (solo, negado, unido con `&&` o
`||`) o comparado con una constante con nombre. No cuentan los nombres que el método declara como parámetro o local.
Un hallazgo por campo.

Modelo que falta, según quién lo cambia: si algún método lo asigna, `state-without-an-object` (un objeto por estado);
si solo se fija al construir, `variation-as-data` (una subclase o una estrategia por valor: la *tag class*).

Origen: el plan (§7.2, regla 12). Es el *state checking* de JDeodorant extendido a booleanos.

## 2. Sondeo (oozx `87e376742`, cerco 0.15.0)

| grupo | hallazgos |
|---|---|
| `emulator` | 1 |
| `machine/*` | 2 |
| `translation/*` | 6 |

No separa por tasa.

## 3. Muestra: los 3 de `emulator` y `machine`, juzgados por Claude

| sitio | lectura de cerco | juicio |
|---|---|---|
| `ObservableRegister.listening` (4 métodos) | estado | verdadero: el registro espiado escucha o no, y cada operación pregunta |
| `AttachedFrame.compact` (3 métodos) | estado | verdadero |
| `Edge.flat` (5 métodos: `across`, `along`, `laid`, `run`, `thickness`) | un tipo fijo al construir | **verdadero**, y es deuda que dejó Claude al crear `Edge`: horizontal y vertical son dos clases de borde |

3 verdaderos de 3.

## 4. Decisión

No cumple la condición de separar, y la muestra es chica. Dos salidas: bajar el umbral a 2 métodos y volver a
sondear, o dejarla como evidencia de `enum-decided-across` y `absence-as-state`.

## 5. Segundo proyecto: oozx-plugins (0.15.0)

En oozx-plugins (74 módulos, 64 mil líneas, casi todo escrito por el agente) da **35**: 0,54 por mil líneas, contra
0,06 en `emulator`. Muestra de 7, juzgada por Claude: `WdFdc.direction` e `idMark`, `SetPiece.kind`,
`MultifacePeripheral.model`, `SensibleScheme.dead` (6 métodos) y `throwIn`, `GolpeScheme.dead`: los 7 verdaderos.

Cambia la decisión de §4: **propuesta para adoptar**. Con dos proyectos separa 9 veces y pasa de 3 casos reales.

## Paso 2 de la gramática (F5)

En 0.38.0 esta regla activa se comporta como en 0.37.0: el campo como bandera o con `==`/`!=` contra una constante
con nombre. Las formas que F5 agregó (consulta del campo, envoltorio de la clase, `equals`, `this.x` con un local
homónimo, preguntas distintas que suman) corrían activas sin haber pasado el protocolo (muestra de 3); se devolvieron
a una candidata aparte, `state-asked-through-queries` (ficha propia), que solo informa un campo cuando las formas
llanas no llegan solas a 3 métodos. Medida de esta regla con 0.38.0: cerco, chuin y guia 0; oozx `emulator` 1
(`ObservableRegister.listening`), `machine` 1 (`AttachedFrame.compact`), como antes de F5.
