# Ficha: `no-static-method` (activa)

## Cambio 0.36.0: afloja

Además de "devuelve su propio tipo", pasan por forma la fábrica que devuelve `Optional<Propio>` y la que escribe su
tipo calificado por los tipos que lo contienen (`Outer.Propio`). Un calificador que no es un tipo contenedor
(`Map.Entry` dentro de una clase `Entry`, un paquete) es otro tipo y no pasa. Los prefijos de fábrica y
`Settings.factoryPrefixes` no cambian.

Afloja una regla adoptada: en un proyecto con baseline, lo congelado que deja de ser hallazgo pasa a `loosened` en
la siguiente corrida completa, y una persona lo acepta con `mvn cerco:approve`.
