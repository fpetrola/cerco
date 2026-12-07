# Estado: resolución de tipos

- **Current Phase**: Implementation
- **Plan Phases**: 0 of 12 (F0–F11)
- **Last Action**: plan escrito en `cerco-resolucion-tipos-plan.md`, con un spike descartable medido
- **Next Action**: F0 (spike completo) y su pausa

## Decisiones del usuario (2026-12-07)

Plan aprobado con todas las recomendaciones de sus preguntas abiertas (orden empezando por `primitive-where-type-exists`; umbrales 95 % tipos declarados, 90 % nombres y receptores, `survey` de oozx en 1 GB y a lo sumo el doble de tiempo; sitio no resuelto calla y se cuenta; copia de cerco-demo-2 como corpus fresco; fase achicada si el techo queda bajo 8/10; sin evidencia de uso por defecto; JavaParser sin subir; classpath del arnés con `dependency:build-classpath` en las copias).

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| F0 | Spike completo con classpath y techo por regla (pausa) | 🔄 En curso |
| F1 | Servicio de resolución, apagado por defecto | ⬜ Pendiente |
| F2 | Classpath en `survey` y en el arnés | ⬜ Pendiente |
| F3 | Identidad de los tipos declarados | ⬜ Pendiente |
| F4 | `primitive-where-type-exists` | ⬜ Pendiente |
| F5 | `concept-as-primitive` | ⬜ Pendiente |
| F6 | `parameters-travel-together` | ⬜ Pendiente |
| F7 | Nombres, receptores y llamadas | ⬜ Pendiente |
| F8 | `method-ignores-its-object` | ⬜ Pendiente |
| F9 | `state-asked-through-queries` | ⬜ Pendiente |
| F10 | Reglas activas en sombra (solo informe) | ⬜ Pendiente |
| F11 | 0.41.0 y pausa de adopción | ⬜ Pendiente |
