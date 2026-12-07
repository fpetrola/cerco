# Estado: gramática OOP, calibración de las reglas de conceptos

- **Current Phase**: Complete (calibración cerrada sin adopción)
- **Plan Phases**: 11 of 11 (F0–F10)
- **Last Action**: F10 (2026-12-07): 0.40.0 instalada, sondeo de los cinco proyectos, muestra nueva con juez ciego (acuerdo 13 de 29), informe `cerco-gramatica-calibracion-f10-resultados.md`. Ninguna de las tres llega al 8 de 10 de verdaderos; nada adoptado
- **Next Action**: plan de resolución de tipos (`cerco-resolucion-tipos-plan.md`)

## Decisiones del usuario tras F10 (2026-12-07)

- `concept-as-primitive` y `parameters-travel-together` siguen candidatas (solo `survey`).
- `primitive-where-type-exists` no se adopta: queda como lectura en `survey`; se reevalúa con resolución de tipos.
- Siguiente paso: resolución de tipos real (symbol solver), con plan propio.
- Siguen sin decidir: `Desktop.bind`/`Template.text`, `TextListBox.Row` como valor, la cadena de `Scope`, la deuda de `Declared.constants`.

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| F0 | Arnés de medición y línea de base | ✅ Completa (`ae29cbb`) |
| F1 | `primitive-where-type-exists`: fuera la forma de campos | ✅ Completa (`0dae2ef`): −97 |
| F2 | `primitive-where-type-exists`: fuera los métodos que construyen el tipo | ✅ Completa (`b51421e`): −36 |
| F3 | `primitive-where-type-exists`: desempate récord / tipo sin operaciones | ✅ Completa (`c9c6304`): 6 lecturas a `TextSize` |
| F4 | `primitive-where-type-exists`: cobertura de la corrida (medida) | ✅ Completa (`7a620c5`, `0f245bf`): v2 adoptada; revisión corregida: −58 y 6 re-clavadas |
| F5 | Nombres numerados (las tres reglas) | ✅ Completa (`ddf5b43`): concept −55, ptt −1 (oozx emulator) |
| F6 | `concept-as-primitive`: tipo valor contra tipo pariente | ✅ Completa (`cd42b54`): mismas claves, 89 lecturas; mensaje aprobado cambia |
| F7 | Tipos que ya guardan la parte (solo si llega a 8/10) | ↩️ Revertida (`8e86706`): 4 de 10 |
| F8 | `parameters-travel-together`: rúbrica y cableado de constructores | ✅ Completa (`ecb1262`, `6ca6529`): −7; variante de la cadena medida |
| F9 | Mensajes: familia existente en `state-asked-through-queries` | ✅ Completa (`9233346`, `7a36fc7`) |
| F10 | Versión, sondeo, muestra nueva e informe (pausa) | ✅ Hecha (`9ba1a06` y siguientes): pausa |

## Para la pausa de F10 (de la revisión de F4, aprobada)

- Deuda: `Declared.constants` guarda también los estáticos de clases y récords (forzado por el techo de 9 componentes de `Declared`); fijar con un test que `enumsWith` y `DecisionDiagnosis.owner` solo miran enums, o separarlos cuando `Declared` pueda crecer. `instanceFields()` de un enum sigue contando sus estáticos.
- v2 de F4 no saca `Desktop.bind` ni `Template.text`, los dos discutibles que motivaron la fase: decide Fernando.
- `builds` sin alcance escrito compara por nombre simple.
