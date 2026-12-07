# Estado: gramática OOP, paso 2 (presencia condicionada)

- **Current Phase**: F13 (cerco cumple las reglas elegidas)
- **Plan Phases**: F0–F12 hechas, de 15
- **Last Action**: revisiones de queen-of-hearts aplicadas (e10d0f9); 0.38.0 instalada en ~/.m2, sin push
- **Next Action**: F13 y F14 con las dos reglas de despacho; después segunda vuelta de calibración de las tres de conceptos

Informe para decidir: `cerco-gramatica-paso2-f12-resultados.md`. Mensajes: `src/test/resources/golden/messages/`.

## Decisiones del usuario (2026-12-07, pausa de F12)

Aceptó las recomendaciones:
- **Adoptar** `family-asked-has-operation`, en reemplazo de `hierarchy-asked-from-outside` (D4), y `total-visitor`.
- **Ajustar y volver a medir** `concept-as-primitive`, `parameters-travel-together` y `primitive-where-type-exists`.
- **Siguen candidatas** `state-asked-through-queries` y `hollow-abstraction` (esta última queda en `HELD_CANDIDATES`).
- Mensajes del §3 del informe de F12 aprobados tal como están.

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| F0 | Sondas previas | ✅ Aprobada |
| F1 | Índice: parámetros, dispatch, abstract, permits | ✅ Aprobada |
| F2 | Tipos que encajan y golden de mensajes | ✅ Aprobada |
| F3 | Variantes de `method-ignores-its-object` | ✅ Aprobada |
| F4 | `method-ignores-its-object`: ninguna variante llega a 8/10 | ✅ Aprobada (queda candidata) |
| F5 | Envoltorios: candidata `state-asked-through-queries` | ✅ Aprobada (la activa quedó como en 0.37.0) |
| F6 | `family-asked-has-operation` | ✅ Hecha |
| F7 | `total-visitor` | ✅ Hecha |
| F8 | `concept-as-primitive` | ✅ Hecha |
| F9 | `parameters-travel-together` | ✅ Hecha |
| F10 | `primitive-where-type-exists` | ✅ Hecha |
| F11 | `hollow-abstraction` y tabla de salidas | ✅ Hecha |
| F12 | Sondeo, fichas e informe | ✅ Hecha: decisiones tomadas |
| F13 | cerco cumple las reglas elegidas | 🔄 En curso |
| F14 | Adopción | ⬜ Pendiente |
