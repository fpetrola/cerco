# Estado: gramática OOP, paso 2 (presencia condicionada)

- **Current Phase**: pausa de F12 (el usuario decide regla por regla)
- **Plan Phases**: F0–F12 hechas, de 15
- **Last Action**: revisiones de queen-of-hearts aplicadas (e10d0f9); 0.38.0 instalada en ~/.m2, sin push
- **Next Action**: decisiones del usuario; después F13 (cerco cumple) y F14 (adopción)

Informe para decidir: `cerco-gramatica-paso2-f12-resultados.md`. Mensajes: `src/test/resources/golden/messages/`.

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
| F12 | Sondeo, fichas e informe | ✅ Hecha: ⏸️ esperando decisiones del usuario |
| F13 | cerco cumple las reglas elegidas | ⬜ Pendiente |
| F14 | Adopción | ⬜ Pendiente |
