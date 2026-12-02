## Phase 14 Complete: Vocabulario AST de las reglas

Las reglas hablan con objetos que envuelven nodos del árbol (`Spot`, `Method`, `Call`, `FieldRef`, `DeclaredType`, `Overload`) en lugar de helpers sin estado y regex repetidas; cada variante de detección de setter/getter es un valor con nombre de `Accessor` (sin unificar, decisión a).

**Files created/changed:**
- rules: Spot, Method, Call, FieldRef, DeclaredType, Overload, Accessor, Inquiry (nuevos); ObjectProtocol (enum), Compared (record), Place.forOutsiders(); renombres Decisions→DecisionReader, TypeTests→TypeTestReader; borrados Enclosing, SourceLine, IntType, Clues; ~40 reglas adaptadas
- project: Imports→ImportTable; doc/CERCO.md

**Functions created/changed:**
- Call.receiver/onItself/sets/overload; Method.overrides/sets/overload; FieldRef.anyName/nameNotShadowedBy; Accessor.property/setterFor; Overload.key

**Tests created/changed:**
- AstVocabularyTest (8); goldens de hallazgos sin cambios; PLURAL_FROZEN = {"Digests"}; métrica 1.330 → 1.357

**Diferido:** surface/Offered mantiene su literal "Override" y su noción de accessor; DecisionReader.same y AbsenceAsState.arrival comparan "this." por texto (unificar cambiaría hallazgos); EnumDecidedOutside quita un solo par de paréntesis a propósito.

**Review Status:** APPROVED with minor recommendations (aplicadas)

**Git Commit Message:**
cerco refactor: vocabulario AST de las reglas

- Spot, Method, Call y FieldRef reemplazan los helpers sin estado
- las regex de setter y getter son variantes con nombre de Accessor
- Overload es el único que arma nombre/aridad
