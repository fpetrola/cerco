## Plan Complete: gramática OOP, primer paso (cerco 0.36.0 y 0.37.0)

Se construyeron y midieron como candidatas las reglas baratas de la gramática derivada de Smalltalk: techos de
método y de tipo, conformidad con lo heredado, ausencia esquivada, `method-ignores-its-object` y
`state-without-behaviour`, con un espejo en `survey` contra las cifras del corpus Smalltalk. Tras el sondeo, el
usuario adoptó once como bloqueantes en 0.37.0 con techos suavizados (parámetros 4, decisiones 5, anidamiento 3);
cerco se chequea con un trinquete propio en lugar de arreglar a mano su deuda.

**Phases Completed:** 13 of 13 (F0–F12), cada una revisada por queen-of-hearts.

**Key additions:**
- `project/Body`, `Project.inherited`; paquete `measure/` (`MethodShape`, `TypeShape`, `NameScope`, `Forwarding`,
  `StaticEntrance`, espejo `Profile`/`Spread`)
- Reglas activas nuevas: `method-statements` 15, `method-parameters` 4, `method-decisions` 5, `method-nesting` 3,
  `type-fields` 8, `type-methods` 60, `overridden-to-nothing` (contra el padre), `refused-in-the-root`,
  `optional-asked`, `optional-to-null`, `state-without-behaviour`
- Candidatas: `sentinel-returned`, `method-ignores-its-object` (se corrigen en el paso 2)
- `middle-man` retirada; `kept-by-index` y `no-static-method` aflojadas por forma (piden `cerco:approve`)
- `SelfCheckTest` con `selfcheck/frozen.txt` (50 líneas, medida en techos, multiconjunto, freeze que solo poda)

**Test Coverage:** 569+ tests, `mvn -q verify` verde.

**Pendiente del usuario:** firmar a mano el `PENDING SIGNATURE` de `AbstractCercoMojo` en `SelfCheckTest.SIGNED`.
Sin push (los documentos de análisis citan código de guia).

**Next:** paso 2, presencia condicionada con mensajes que nombran el modelo (`cerco-gramatica-paso2-plan.md`).
