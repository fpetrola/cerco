# Estado: gramática OOP, calibración de las reglas de conceptos

- **Current Phase**: Implementation
- **Plan Phases**: 5 of 11 (F0–F10)
- **Last Action**: F0–F4 hechas (2026-12-07). `primitive-where-type-exists` (forma a + b) pasó de 51 / 48 / 41 / 68 / 84 a 17 / 30 / 9 / 5 / 40 (cerco / chuin / guia / oozx emulator / machine); las otras dos reglas sin diff. Desvíos: línea de base de oozx machine 84 (F12 decía 82); F2 no informa otro tipo cuando el método construye uno que guarda sus partes; F4 adoptó v2 (campos de instancia, corridas más cortas cuando la larga no cubre) sin tocar los discutibles de la muestra
- **Next Action**: F5 (nombres numerados)

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| F0 | Arnés de medición y línea de base | ✅ Completa (`ae29cbb`) |
| F1 | `primitive-where-type-exists`: fuera la forma de campos | ✅ Completa (`0dae2ef`): −97 |
| F2 | `primitive-where-type-exists`: fuera los métodos que construyen el tipo | ✅ Completa (`b51421e`): −36 |
| F3 | `primitive-where-type-exists`: desempate récord / tipo sin operaciones | ✅ Completa (`c9c6304`): 6 lecturas a `TextSize` |
| F4 | `primitive-where-type-exists`: cobertura de la corrida (medida) | ✅ Completa (`7a620c5`, `0f245bf`): v2 adoptada; revisión corregida: −58 y 6 re-clavadas |
| F5 | Nombres numerados (las tres reglas) | 🔄 Siguiente |
| F6 | `concept-as-primitive`: tipo valor contra tipo pariente | ⬜ Pendiente |
| F7 | Tipos que ya guardan la parte (solo si llega a 8/10) | ⬜ Pendiente |
| F8 | `parameters-travel-together`: rúbrica y cableado de constructores | ⬜ Pendiente |
| F9 | Mensajes: familia existente en `state-asked-through-queries` | ⬜ Pendiente |
| F10 | Versión, sondeo, muestra nueva e informe (pausa) | ⬜ Pendiente |

## Para la pausa de F10 (de la revisión de F4, aprobada)

- Deuda: `Declared.constants` guarda también los estáticos de clases y récords (forzado por el techo de 9 componentes de `Declared`); fijar con un test que `enumsWith` y `DecisionDiagnosis.owner` solo miran enums, o separarlos cuando `Declared` pueda crecer. `instanceFields()` de un enum sigue contando sus estáticos.
- v2 de F4 no saca `Desktop.bind` ni `Template.text`, los dos discutibles que motivaron la fase: decide Fernando.
- `builds` sin alcance escrito compara por nombre simple.
