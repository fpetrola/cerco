# Calibración — F9 completa: partes de D11 que faltan (las baratas)

## `state-asked-through-queries` nombra la familia del campo (TDD)

- Tests (`CalibratedCandidatesTest`): `aFieldOfAFamilyOfTheProjectNamesTheFamily` (`Mode mode` con `Mode`
  interfaz de 2 implementaciones, preguntado en 3 métodos → la lectura nombra `Mode { … }` con su firma y "(2
  subtypes)", sin nombre nuevo); `aFieldOfAnEnumOrOfOneImplementationReadsAsBefore` (enum, o interfaz de una
  implementación → `ReaderStrategy` como antes).
- Gancho: la candidata pasa de `FoundInPlaceRule` a `SiteRule<Asked>` (la base existente para hallazgos por archivo
  con lectura que pide el proyecto). El sitio guarda la clave y lectura del archivo, el tipo declarado del campo y el
  comienzo de la lectura; `reader(sites, project)` cambia la lectura solo si el tipo es abstracto con 2 o más
  subtipos. **Corte no alcanzado**: `FoundInPlaceRule`, `SiteRule`, el camino de `quick` y la activa
  `state-asked-across-methods` no cambian.
- El primer intento sumaba a cerco un grupo `String field, TypeDeclaration type, int methods` (tres métodos de dos
  tipos con el método nuevo `opening`): se cambió la firma para no agregar deuda.
- Suite: 677 tests, verde. Goldens: ninguno cambia (el fixture D11 no tiene familia; el de
  `state-asked-across-methods` intacto).

## Fichas, sin código

- `state-asked-through-queries`: sección F9.
- `total-visitor`: la parte 2 de D11 no aplica ("—"): el informe de F12 §4 la contaba como faltante por error.
- `hollow-abstraction`: por qué no nombra al lector de los accesores (C8: pide resolver receptores en todo el
  proyecto; la regla lee solo el índice y dio 0 verdaderos).

## Medición

`K/calibracion/f9/`: las tres reglas de conceptos sin diff contra f8. La candidata de esta fase no está en el arnés;
su sondeo va en F10.
