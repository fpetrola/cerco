# Ficha: `kept-by-index` (activa)

## Cambio 0.36.0: afloja

Un tipo que **es** una estructura de datos no es hallazgo: su supertipo directo (clase, interfaz, enum o record) es
`Iterator`, `Collection`, `List`, `Set`, `Queue`, `Deque`, `Map`, `AbstractList`, `AbstractCollection` o
`RandomAccess` de `java.util`, o `Iterable` / `CharSequence` de `java.lang`, y el archivo lo dice importándolo por
nombre o escribiendo el nombre completo. Un nombre suelto (import `java.util.*`, o `Iterable` sin calificar) no
exime: la regla mira un solo archivo y no puede descartar un homónimo del proyecto.

Afloja una regla adoptada: en un proyecto con baseline, lo congelado que deja de ser hallazgo pasa a `loosened` en
la siguiente corrida completa, y una persona lo acepta con `mvn cerco:approve`.
