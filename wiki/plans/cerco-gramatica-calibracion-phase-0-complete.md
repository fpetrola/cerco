# Calibración — F0 completa: arnés de medición, línea de base y muestra fijada

Sin código de producción.

## Arnés

`src/test/java/com/fpetrola/cerco/golden/CalibrationMetricTest.java` (`@Tag("metrics")`, fuera de la corrida por
defecto). Para cerco y cada directorio de `-Dcerco.variants`, arma los módulos como `survey` (un módulo por
`src/main/java`, los `src/test/java` oídos) y pasa las tres reglas por `engine.Survey`, el mismo camino que el
goal `survey`. Escribe `<salida>/<proyecto>/<regla>.txt`: una línea por hallazgo, ordenadas,
`clave TAB detalle TAB lectura`. Al buscar fuentes saltea directorios ocultos (`.claude/worktrees`, `.git`),
`target` y `resources` (proyectos de prueba de guia y del corpus de cerco). oozx entra como `oozx-emulator` y
`oozx-machine`. Comando:

```
mvn -q test -Dgroups=metrics -Dsurefire.excludedGroups= -Dtest=CalibrationMetricTest \
  -Dcerco.variants=S/chuin,S/guia,K/oozx/emulator,K/oozx/machine -Dcerco.calibration.out=K/calibracion/<fase>
```

Copias: `S/chuin` y `S/guia` no tienen `.git`; `diff -rq` contra `K/chuin` y `K/guia` (sin `target` ni `.cerco`):
sin diferencias. oozx: `K/oozx`.

## Línea de base (`K/calibracion/f0/`)

| regla | cerco | chuin | guia | oozx emulator | oozx machine |
|---|---|---|---|---|---|
| `concept-as-primitive` | 109 | 45 | 35 | 225 | 246 |
| `parameters-travel-together` | 3 | 0 | 9 | 66 | 11 |
| `primitive-where-type-exists` | 51 | 48 | 41 | 68 | **84** (F12: 82) |

14 de 15 iguales a F12, cerco incluido (F13 y F14 no movieron estas reglas). **Desvío**: oozx `machine` da 84 en
`primitive-where-type-exists` contra 82. La forma (a) da 73, igual que la ficha; la (b) da 11 contra 9: las dos de
más son `frameSize` → `MachineTimings.Frame` (campos de `Sound` y `JavaSoundDevice`). oozx no tiene `survey`: su
cifra de F12 salió de una medición suelta ("la regla sola"), escrita en F10 del paso 2. Se probó sin tests oídos y
con la regla sola: sigue en 84. El código de la regla, `Fitting`, `ConceptWord` y `Loose` no cambiaron desde
entonces. Como cerco, chuin y guia, que sí tienen `survey`, dan exacto, el arnés mide lo mismo que `survey`; la
diferencia de oozx se atribuye a aquella medición y la línea de base es 84. **Para F10**: el 82 de F12 no se puede
reproducir (no quedó el comando ni la salida de aquella medición); la cifra de oozx `machine` que vale como
"antes" es 84.

## Muestra fijada

`wiki/plans/cerco-gramatica-calibracion-muestra.md`: 10 sitios de `concept-as-primitive` (con operaciones: los 10
dan 0), 12 grupos de `parameters-travel-together`, 19 sitios de `primitive-where-type-exists`, cada uno con su
clave de f0 y lo esperado por fase. Todas las claves están en la línea de base.

## Cuenta de `primitive-where-type-exists` §5

Rehecha sitio por sitio: 19 sitios, 6 V / 2 D / 11 F (antes "7 / 3 / 8 de 18"). Corregidas la ficha y la cifra
del plan.

## Tests

Suite: 649 tests, verde.
