# Calibración — F7: tipos que ya guardan la parte. **Revertida** (4 de 10)

## Intento (TDD)

- Test: con `record TextSize(int columns, int rows)` e `int columns` en 5 firmas de 3 tipos, la lectura agrega
  "`TextSize(int columns, int rows)` already keeps a `columns`" al lado de `Columns` (a suggested name); un campo
  homónimo de otro tipo (`String columns`) no cuenta; sin tipo que lo guarde, la lectura de F6.
- Código: `ConceptAsPrimitive.keeper` — `Fitting.holding({nombre}, {primitivo})`, filtrado por campo de ese nombre
  y tipo, sin el tipo de la firma, el primero en el orden de F3. Se mostró solo el primero (el plan permitía hasta
  3): es el que se juzga.

## Medición (`K/calibracion/f7/`, contra f6)

Cuentas y claves iguales en las tres reglas; cambian 423 lecturas de `concept-as-primitive` (cerco 58, chuin 35,
guia 22, oozx emulator 103, oozx machine 205).

## Juicio (primer tipo mostrado: la muestra primero, después en orden)

| sitio | tipo mostrado | ¿es el del concepto? |
|---|---|---|
| chuin `Toolkit.scrollPanel(View, int columns, int)` | `TextSize` | sí |
| chuin `Screen.paint(int, int, int columns, char)` | `TextSize` | sí |
| chuin `Toolkit.window(String title)` | `Frame` | no |
| guia `DeclaredAction(String path)` | `DeclaredName` | no |
| guia `KeyedGrove(String where, …)` | `PaperStage.PaperGroup` | no |
| guia `KnowledgeReport.word(String file, …)` | `JavaSource` | no |
| cerco `int arguments` | `SaidInTwoCalls.Said` | no |
| cerco `int ceiling` | `Ceilinged(int ceiling)` | sí |
| cerco `String detail` | `Finding` | no |
| cerco `String file` | `Location(String file)` | sí |

**4 de 10**, bajo el 8 de 10: según C2 se revirtió el código de producción. El test se fue con él (no queda verde
sin el cambio). Fuera de la muestra el ruido es el previsto: en oozx, `WritePortCommand` para `int port`,
`EmptyIcon` para `int width` / `height`, `ReadMemoryCommand` para `int address`.

## Estado

Sin commit de código. La ficha de `concept-as-primitive` §5 anota la cifra. Suite sin cambios (673 tests, verde).
