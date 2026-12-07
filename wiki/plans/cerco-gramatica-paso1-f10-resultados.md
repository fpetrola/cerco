# F10: sondeo de la gramática, primer paso (cerco 0.36.0)

Sondeo con `mvn com.github.fpetrola:cerco:0.36.0:survey -Dcerco.sample=10`, una corrida por vez: cerco en su
checkout (solo escribe `target/`), chuin (`9c8012f`) y guia (`a2408ac`) en copias del árbol versionado bajo el
scratchpad (nunca dentro de los proyectos). La comparación es contra la fila de **REFERENCIA de s2** (status, punto 1),
no contra otros proyectos Java. Variantes pedidas por la revisión: `GrammarVariantsMetricTest` (`@Tag("metrics")`).

## 1. Espejo contra s2

| medida | s2 | cerco | chuin-text | guia (rango por módulo) |
|---|---|---|---|---|
| sentencias p95 / p99 | 8 / 15 | 8 / 14 | 6 / 13 | 3–11 / 5–15 |
| decisiones p95 / p99 | 2 / 5 | 3 / 6 | 2 / 6 | 0–7 / 0–7 |
| parámetros p99 | 3 | 4 | 4 | 1–6 |
| métodos por tipo p50/p90/p95/p99 | 5/25/39/84 | 2/7/10/15 | 3/13/15/25 | ≤ 4/11/12/26 |
| campos por tipo p95 / p99 | 5 / 8 | 5 / 8 | 6 / 8 | 1–8 / 1–14 |
| profundidad de `extends` (máx) | 6 | 5 | 1 | 1 |
| sin condicional % | 78,3 | 79,8 | 83,4 | 74–100 |
| redefine % | 24,0 | 20,0 | 85,7 | 33–100 |
| decisiones de tipo % | 0,4 | 0,0 | 0,0 | 0,0 |
| en familias % | 45,8 | 32,2 | 62,1 | 0–45 |
| reenvío a campo / a sí mismo % | 5,7 / 8,9 | 6,7 / 2,3 | 24,8 / 13,0 | 2–27 / 0–12 |
| iteración interna % | 72,7 | 82,7 | 41,3 | 54–100 |
| usa su objeto % | 90,3 | 79,0 | 92,8 | 64–96 |
| tipos solo datos % | 2,0 | 11,2 | 2,9 | 0–10 |

Lectura: los tamaños de método de los tres proyectos caen en la cola de s2 (sentencias 15 y parámetros 3 están en
su p99); Java tiene tipos más chicos (métodos por tipo muy por debajo de s2) y casi nada de decisión de tipo (las
reglas activas ya la cierran). Lo que más se aparta en cerco es **usa su objeto** (79 % contra 90 %) y **solo datos**
(11 %, sin exenciones: records e inmutables), que es lo que miden las dos candidatas de P08.

## 2. Por regla

| regla | cerco | chuin | guia | precisión de la muestra | propuesta |
|---|---|---|---|---|---|
| `method-statements` (15) | 8 | 9 | 5 | alta | adoptar con 15 |
| `method-parameters` (3) | 23 | 12 | 3 | alta | ajustar (4) o adoptar tras F11 |
| `method-decisions` (4) | 27 | 10 | 8 | media | ajustar: decidir 4 o 5 (s2 p99 5) |
| `method-nesting` (2) | 18 | 1 | 0 | alta | adoptar |
| `type-fields` (8) | 4 | 1 | 2 | alta salvo `AbstractCercoMojo` | adoptar con salvedad firmada |
| `type-methods` (60) | 0 | 0 | 0 | — | no adoptar todavía |
| `overridden-to-nothing` | 0 | 0 | 1 | 1/1 probable | adoptar |
| `refused-in-the-root` | 0 | 0 | 0 | — | no adoptar todavía |
| `optional-asked` | 11 | 1 | 0 | 11/12 | adoptar (ajuste menor: alcance por método) |
| `optional-to-null` | 4 | 0 | 0 | 4/4 | adoptar |
| `sentinel-returned` | 3 | 1 | 1 | 2/5 (los `""` son texto) | ajustar: solo negativos, sin `compare*` ni overrides |
| `method-ignores-its-object` | 99 tipos | 0 | 15 | ~3/10 | ajustar: parámetro del proyecto + piso 2 |
| `state-without-behaviour` | 0 | 0 | 0 | — | no adoptar todavía |

Puntos que pidió la revisión:

- **`method-ignores-its-object`**: tal cual 96 / 0 / 15; piso ≥ 2 → 46 / 0 / 2; denominador sobre todos los métodos
  → 95 / 0 / 13; solo métodos con un parámetro de un tipo del proyecto → 26 / 0 / 7; esa variante con piso 2 y
  denominador total → **8 / 0 / 0**. Los falsos de la forma actual son métodos sin parámetros (constantes armadas)
  o sobre tipos de la JDK, que no tienen a dónde ir. El piso absoluto además cierra el riesgo de la proporción
  (sumar un método limpio sacaba el hallazgo).
- **`sentinel-returned`**: ningún hallazgo es `compare*` ni override en los tres proyectos; igual conviene
  exceptuarlos por nombre (un `compareTo` que devuelve `-1` es contrato, no centinela). Los tres de cerco son `""`
  de texto concatenado: falsos.
- **`optional-asked`**: el conjunto de nombres `Optional` (para `isEmpty()`) es por archivo; ningún hallazgo
  dependió de eso, pero un homónimo en otro método del archivo lo sumaría. Ajuste: tomar los nombres del método.
- **`optional-to-null`**: dos `orElse(null)` en un método comparten clave (`ConditionalChain.branches`); el
  baseline contado los cuenta por multiplicidad: arreglar uno baja la cuenta, no hay pérdida.
- **Deuda `ObjectProtocol`**: el protocolo de objeto sigue escrito tres veces (`ClonedMethod.OBJECT_METHODS`,
  `UnpromisedMember.OBJECT`, `measure/ObjectProtocol`). Migrar las dos reglas viejas a `ObjectProtocol` va en F11,
  con la condición de goldens idénticos.

## 3. Umbrales

- Sentencias **15**: confirmado (p99 14 / 13 / ≤ 15 en los tres; s2 p99 15).
- Decisiones: 4 deja 27 en cerco; s2 p99 es 5. Recomendación: medir con 5 antes de adoptar.
- Parámetros 3: es el p99 de s2, pero en Java da 23 en cerco; adoptar después de F11 o empezar en 4.
- `method-ignores-its-object`: piso absoluto 2 y solo métodos que reciben un tipo del proyecto.

## 4. Tamaño estimado de F11 (cerco, para las que se proponen adoptar)

| regla | sitios | costo |
|---|---|---|
| `optional-to-null` | 4 | bajo |
| `optional-asked` | 11 | bajo |
| `method-statements` | 8 | medio |
| `method-nesting` | 18 | medio |
| `type-fields` | 3 + salvedad | medio (`Outcome`, `Settings`, `Declared`) |
| `method-parameters` (3) | 23 | alto |
| `method-decisions` (4) | 27 | alto |
| `overridden-to-nothing` | 0 | ya en cero |

Unos 64 sitios para las cinco baratas y medias; con parámetros y decisiones, unos 115.

**Pausa**: Fernando decide regla por regla (adoptar, ajustar y volver a medir, o descartar).
