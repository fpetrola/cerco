# Estado: gramática OOP, paso 2 (presencia condicionada)

- **Current Phase**: paso 2 completo (0.39.0 aprobada); sigue la segunda vuelta de calibración
- **Plan Phases**: F0–F14 hechas, de 15
- **Last Action**: F13 (cf9caf7) y F14 (aadd084, 42fc9b5, 16d52fb); 0.39.0 instalada en ~/.m2, sin push
- **Next Action**: plan de la segunda vuelta de calibración de `concept-as-primitive`, `parameters-travel-together` y `primitive-where-type-exists`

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
| F13 | cerco cumple las reglas elegidas | ✅ Hecha: 0 sitios en las dos, nada arreglado ni congelado; sostenidas en `HELD_CANDIDATES` (cf9caf7) |
| F14 | Adopción | ✅ Hecha: `family-asked-has-operation` y `total-visitor` activas (`fromTheModel()`), `hierarchy-asked-from-outside` retirada, 58 activas / 17 candidatas, `frozen.txt` sin cambios, 648 tests, 0.39.0 |
