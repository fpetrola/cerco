# Ficha: `hollow-abstraction` (candidata)

Estado: **candidata** del paso 2 de la gramática (F11), contrapeso de F5–F10. Sostenida en el autochequeo
(`HELD_CANDIDATES`), porque cerco da cero.

## 1. Definición

Una interfaz del proyecto con 2 o más implementaciones (clases debajo, abstractas incluidas) que no les ofrece nada
que hacer: **(a)** ninguna operación heredable, o **(b)** solo accesores (sin argumentos, con respuesta, y nombre
`get`/`is`/`has` + mayúscula). Un hallazgo por interfaz, clave `archivo|<interfaz calificada>`.

- U1: una interfaz de una implementación, o sellada con un único `permits`, nunca. Una clase abstracta sin nada
  abstracto no es hallazgo (gramática §4.1).
- **Conservador**: un método sin argumentos con otro nombre (`area()`, `kind()`) no se toma como accesor; los
  estáticos no cuentan.
- Modelos: (a) `hierarchy-without-is-a`; (b) `behaviour-not-on-owner`.
- **Falta la parte 2 de D11** (el nombre del miembro de afuera que lee los accesores y decide): la regla no sigue las
  llamadas a la interfaz; se omite, no se inventa. **Calibración (C8): queda afuera, no es barato.** Nombrar al
  lector pide juntar en todo el proyecto las llamadas a los accesores (`isPaid()`), y sin resolución de tipos el
  nombre de un accesor no dice de qué tipo es: habría que resolver el receptor de cada llamada. La regla hoy lee
  solo el índice (firmas, `TypeLineRule`) y dio 0 verdaderos en su muestra; el costo no se justifica.

## 2. Sondeo (cerco F11)

| proyecto | hallazgos |
|---|---|
| cerco | 0 |
| chuin (`9c8012f`) | 0 |
| guia (`a2408ac`) | 0 |
| oozx `emulator` (`0d03449ad`) | 4: `FlagInstruction` (`getFlag()`, 46 tipos), `JumpInstruction` (`getNextPC()`, 18), `SourceInstruction` (`getSource()`, 20), `RegisterPair` (`getHigh()`, `getLow()`, 15) |
| oozx `machine` (`0d03449ad`) | 0 |

Contra F0 (d) (0 / 0 / 1): la de guia era de una sola implementación o de otro corte; con U1 no queda. Los 4 de
oozx son interfaces de rol (“tiene flag”, “tiene destino”) sobre una jerarquía de instrucciones con visitor: sin
juzgar, para la muestra de F12.

## 3. Salidas de las reglas de modelo

La tabla, test por fila en `HollowAbstractionTest`, está en `wiki/plans/cerco-gramatica-paso2-f11-resultados.md`.

En los goldens solo se agregan líneas: el caso nuevo y 24 hallazgos sobre fixtures existentes cuyas familias son
interfaces vacías (`interface Shape {}`), verdaderos por definición.

## 4. Muestra (F12)

Un solo juez (el agente que implementó), sobre el mensaje y una mirada al código; falta el segundo juez del análisis §5.6.

| sitio | lo que dice cerco | juicio | arreglo |
|---|---|---|---|
| oozx `FlagInstruction` (`getFlag()`, 46 tipos) | solo accesores | discutible | interfaz de rol leída por visitors |
| oozx `JumpInstruction` (`getNextPC()`, 18) | ídem | discutible | ídem |
| oozx `SourceInstruction` (`getSource()`, 20) | ídem | discutible | ídem |
| oozx `RegisterPair` (`getHigh()`, `getLow()`, 15) | ídem | falso | las mitades son la estructura del par; el comportamiento está en los registros |

0 verdaderos de 4. Como contrapeso su trabajo es la tabla de salidas (F11), no la deuda.

Que esté en `HELD_CANDIDATES` del autochequeo (cerco no puede crear una interfaz hueca de 2 implementaciones) con 0
verdaderos en su muestra es una **decisión pendiente del usuario**: se agregó porque el plan lo pedía si cerco daba
cero, no porque la regla haya pasado el protocolo.
