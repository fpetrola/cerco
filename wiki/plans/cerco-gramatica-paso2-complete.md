## Plan Complete: gramática OOP, paso 2 (presencia condicionada con mensajes que nombran el modelo)

El índice de cerco ahora conoce nombres de parámetros, despacho, clases abstractas y `permits`, y busca tipos
existentes que encajan con cada hallazgo. Se construyeron siete reglas que piden un modelo, cada una con un mensaje de
cinco partes (patrón, modelo con nombre sugerido, transformación, qué no es arreglo, tipos que ya existen) y un golden
por regla. El sondeo sobre cerco, chuin, guia y oozx separó las precisas de las ruidosas; por decisión del usuario
(2026-12-07) se adoptaron las dos de despacho en 0.39.0 y las tres de conceptos van a una segunda vuelta.

**Phases Completed:** 15 of 15
1. ✅ F0: sondas previas
2. ✅ F1: índice con parámetros, despacho, abstract y permits
3. ✅ F2: tipos que encajan y golden de mensajes
4. ✅ F3–F4: variantes de `method-ignores-its-object` (ninguna llega a 8/10; sigue candidata)
5. ✅ F5: `state-asked-through-queries` (envoltorios como `isPaid()`), candidata
6. ✅ F6: `family-asked-has-operation`
7. ✅ F7: `total-visitor`
8. ✅ F8: `concept-as-primitive`
9. ✅ F9: `parameters-travel-together`
10. ✅ F10: `primitive-where-type-exists`
11. ✅ F11: `hollow-abstraction` y tabla de salidas
12. ✅ F12: sondeo, fichas e informe (pausa: decisiones del usuario)
13. ✅ F13: cerco cumple las dos reglas elegidas (0 sitios)
14. ✅ F14: adopción en 0.39.0; `hierarchy-asked-from-outside` retirada

**All Files Created/Modified (principales):**
- `src/main/java/com/fpetrola/cerco/project/` (`Operation`, `Declared`, `Project`, `Fitting`)
- `src/main/java/com/fpetrola/cerco/rules/` (las siete reglas, `Suggestion`, `SuggestedName`, `GenericNames`, `Clipped`, `RuleCatalog.fromTheModel()`, `CandidateCatalog`)
- `src/main/java/com/fpetrola/cerco/report/ConsoleReport.java`
- `src/test/java/com/fpetrola/cerco/golden/ModelMessagesGoldenTest.java`, `src/test/resources/golden/messages/`
- `doc/reglas/` (fichas), `doc/guia-de-reglas.md`, `doc/CERCO.md`, `README.md`, `pom.xml`
- `wiki/plans/cerco-gramatica-paso2-*` (plan, estado, resultados de F0, F3, F11, F12)

**Key Functions/Classes Added:**
- `Fitting` (tipos existentes que encajan con un hallazgo)
- `Suggestion`, `SuggestedName` (nombre sugerido, marcado como sugerencia)
- `FamilyAskedHasOperation`, `TotalVisitor` (activas)
- `ConceptAsPrimitive`, `ParametersTravelTogether`, `PrimitiveWhereTypeExists`, `HollowAbstraction`, `StateAskedThroughQueries` (candidatas)

**Test Coverage:**
- Total tests: 648
- All tests passing: ✅ (`mvn -q verify`; revisión de 0.39.0 APPROVED)

**Recommendations for Next Steps:**
- Segunda vuelta de calibración de `concept-as-primitive` (5/10), `parameters-travel-together` (8/12) y `primitive-where-type-exists` (7/18) con los ajustes del informe de F12.
- Completar las partes de D11 que faltan en los mensajes (`hollow-abstraction` no nombra al lector, `state-asked-*` no nombra la familia existente, `total-visitor` sin nombre).
- Firma pendiente del usuario: `AbstractCercoMojo` en `SelfCheckTest.SIGNED`.
- Push pendiente de decisión (los documentos de análisis citan código de guia).
