# Estado: análisis de chequeos OOP nuevos para cerco

Pedido (2026-12-06): con Fable, analizar qué se le puede agregar a cerco para frenar código sin modelado, típico de
LLM: carencias de OOP, duplicación, malas prácticas. Traer lo que sirva de herramientas, papers y estudios, y
proponer formas nuevas de detección, en particular chequeos de **presencia** (lo que tiene que existir para que el
diseño sea OOP, como visitor o double dispatch) además de prohibiciones.

Segunda vuelta sobre la investigación del 2026-11-10 (`doc/reports/Smells que delatan modelos ausentes.md`,
`doc/plan-smells-de-modelo.md`).

- **Current Phase**: Planning: segunda ronda (gramática OOP desde Smalltalk); el análisis actual queda PROVISIONAL: sus referencias de "código con modelo" (chuin, guia, emulator) no son buen OOP según el usuario
- **Plan Phases**: 4 of 4
- **Last Action**: decisiones de §5.2 tomadas (gramática §7 y pedido del 2026-12-07); plan del primer paso escrito en `cerco-gramatica-paso1-plan.md`
- **Next Action**: el usuario revisa `cerco-gramatica-paso1-plan.md` (primer paso de la gramática) y contesta sus preguntas abiertas; después Dodo lo ejecuta

Archivos de la investigación:

- `cerco-reglas-oop-r1-estado.md`: reglas actuales, motor y pendientes
- `cerco-reglas-oop-r2-evidencia.md`: lo que hicieron los agentes bajo cerco
- `cerco-reglas-oop-r3-herramientas.md`: herramientas existentes
- `cerco-reglas-oop-r4-literatura.md`: diseño OO, catálogos y métricas
- `cerco-reglas-oop-r5-llm.md`: estudios de código generado por LLM
- `cerco-reglas-oop-r6-ideas.md`: chequeos nuevos propuestos
- `cerco-reglas-oop-analisis.md`: síntesis

## Tabla de estado

| Fase | Objetivo | Estado |
|---|---|---|
| 1 | Estado de cerco y evidencia propia (r1, r2) | ✅ Hecho |
| 2 | Herramientas, literatura y estudios LLM (r3, r4, r5) | ✅ Hecho |
| 3 | Chequeos nuevos de presencia y modelado (r6) | ✅ Hecho |
| 4 | Síntesis: análisis priorizado | ✅ Hecho (provisional) |
| 5 | Técnica Smalltalk (s1) | ✅ Hecho |
| 6 | Medición sobre corpus Smalltalk (s2) | ✅ Hecho |
| 7 | Gramática, traducción a Java y reevaluación | ✅ Hecho: esperando decisiones (gramática §5.2) |
