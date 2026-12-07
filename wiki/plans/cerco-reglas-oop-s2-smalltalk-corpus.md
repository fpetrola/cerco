# cerco — reglas OOP, s2: medición sobre un corpus Smalltalk

Estado: COMPLETO (2026-12-06). Parte s2 de la investigación de la "gramática de construcción OOP".
Pregunta: ¿qué huella estructural deja el código Smalltalk bueno, con cifras, para calibrar reglas de cerco sin tomar como vara proyectos Java mediocres?

## 1. Corpus y método

Corpus en `/home/fernando/detodo/smalltalk-corpus/` (clones `--depth 1`; tratado como datos, no se ejecutó nada de ahí):

| repo | formato | observación |
|---|---|---|
| `pharo` (pharo-project/pharo) | tonel | 7.669 clases, 93.713 métodos leídos (25 cabeceras no reconocidas) |
| `Seaside` (SeasideSt/Seaside) | **filetree, no tonel** | se leyó igual (un `.st` por método + `properties.json`) |
| `Magritte` (magritte-metamodel/Magritte) | tonel | |
| `PetitParser` (moosetechnology/PetitParser) | tonel | se usó PetitParser 1, no PetitParser2 |

Sondas en `/home/fernando/detodo/smalltalk-corpus/sondas/`: `modelo.py` (lector tonel/filetree), `analisis.py` (tokenizador y análisis de envíos por método), `sonda.py` (métricas por subsistema), `grandes.py`, `informe_tablas.py`. Salida en `sondas/out/`: `resultados.json` (todo), `tablas.md` (12 tablas completas), `infractores.json`, `muestras.json`. Se corre con `python3 -I sondas/sonda.py <corpus> <salida>` (7 s).

Qué mide y con qué precisión:

- Es un análisis léxico con pila de paréntesis/bloques, no un parser. Reconstruye selectores de palabra clave completos, clasifica el receptor de cada envío (self, super, variable de instancia, argumento, temporal, global, resultado de expresión) y resuelve variables de instancia heredadas dentro del repo. Variables sin clasificar: < 0,1 %.
- Solo paquetes de producción (se excluyen Tests, Examples, Mocks, Deprecated, GemStone, Squeak, Baseline/Configuration). Los métodos son los de instancia definidos en el paquete de su clase; las extensiones se cuentan aparte.
- "loc" = líneas del cuerpo sin comentarios ni blancos (sin la línea del selector); depende del formateo, por eso también se cuentan sentencias. "dec" = condicionales + `and:`/`or:` + bucles.
- "Abstracta" = tiene al menos un `subclassResponsibility` (SR). Subestima: en Smalltalk muchas clases abstractas dan ganchos con implementación por defecto.
- "Decisión por tipo" = `isKindOf:`/`isMemberOf:`/`inheritsFrom:`/`respondsTo:`/`x class == Literal`; se excluyen las que están dentro de `=`/`hash` (idioma de igualdad).
- Despacho doble (DD) = método de una sentencia que reenvía al argumento pasándose `self`; revisado a mano sobre muestras: exacto para `accept:`/`dispatchTo:`/`adaptTo…`, con ~20 % de falsos positivos en Kernel (`putOn:`, `ifNil:ifNotNil:`).

Agrupé los subsistemas en dos bolsas **antes** de mirar los números, por reputación de autores y diseño:

- **REFERENCIA** (1.318 clases, 14.002 métodos): Collections, Streams (+ codificadores Zinc, Files), AST, OpalCompiler, Refactoring (Roberts/Brant), Regex (Bykov), Zinc-HTTP, FileSystem, Announcements+SUnit, Seaside núcleo (Core, Canvas, Component, Session, RenderLoop, Flow, Widgets), Magritte-Model, PetitParser núcleo.
- **DUDOSO** (817 clases, 15.307 métodos): Morphic, Graphics/FreeType, Text, System-*.

El resto (Kernel, Strings, CodeModel, Calypso, Monticello, Metacello, STON+Fuel, Seaside-JS, Seaside resto, Magritte-UI, gramáticas PetitParser) se informa sin bolsa.

## 2. Resultados

**T1. Tamaño (métodos de instancia propios; líneas sin comentarios ni blancos)**

| subsistema | clases | mét. | mét/cl med | p90 | máx | cl >30 % | ivars p90 | ivars máx | loc ≤1 % | ≤5 % | ≤10 % | >20 % | loc p99 | loc máx | args>3 % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **REFERENCIA** | 1318 | 14002 | 5 | 25 | 227 | 7.7 | 4 | 24 | 57.6 | 85.1 | 95.5 | 0.6 | 18 | 53 | 0.7 |
| **DUDOSO** | 817 | 15307 | 8 | 40 | 670 | 15.3 | 7 | 36 | 57.7 | 83.4 | 93.1 | 2.2 | 29 | 106 | 2.2 |
| Ph-Collections | 72 | 1185 | 6 | 44 | 184 | 13.9 | 2 | 4 | 44.5 | 76.7 | 94.1 | 0.8 | 18 | 38 | 1.4 |
| Ph-Strings | 11 | 346 | 17 | 43 | 183 | 18.2 | 2 | 2 | 46.8 | 76.9 | 90.5 | 3.5 | 27 | 47 | 2.6 |
| Ph-Streams | 62 | 801 | 9 | 33 | 79 | 11.3 | 4 | 7 | 57.7 | 86.9 | 95.4 | 0.1 | 16 | 35 | 1.6 |
| Ph-Kernel | 90 | 1398 | 5 | 40 | 176 | 13.3 | 3 | 10 | 66.0 | 86.2 | 95.1 | 1.3 | 24 | 91 | 0.6 |
| Ph-CodeModel | 83 | 1788 | 7 | 50 | 207 | 19.3 | 3 | 7 | 63.8 | 88.8 | 97.4 | 0.3 | 15 | 45 | 0.4 |
| Ph-AST | 83 | 1346 | 8 | 38 | 185 | 15.7 | 5 | 10 | 57.9 | 84.1 | 94.0 | 1.4 | 22 | 47 | 0.5 |
| Ph-Opal | 94 | 1094 | 4 | 40 | 76 | 14.9 | 4 | 24 | 66.1 | 90.0 | 96.7 | 0.5 | 17 | 35 | 0.1 |
| Ph-Refactoring | 279 | 2523 | 5 | 19 | 110 | 4.3 | 5 | 11 | 43.4 | 76.4 | 91.6 | 1.1 | 21 | 36 | 0.9 |
| Ph-Regex | 29 | 257 | 5 | 23 | 65 | 3.4 | 3 | 10 | 46.7 | 76.7 | 92.2 | 1.2 | 23 | 53 | 0.0 |
| Ph-Zinc | 108 | 1307 | 6 | 33 | 163 | 10.2 | 4 | 8 | 53.9 | 85.5 | 96.4 | 0.6 | 16 | 33 | 0.0 |
| Ph-FileSystem | 54 | 940 | 8 | 54 | 139 | 16.7 | 2 | 3 | 68.5 | 91.6 | 97.7 | 0.2 | 14 | 25 | 1.4 |
| Ph-Announc+SUnit | 46 | 507 | 4 | 37 | 64 | 15.2 | 4 | 7 | 64.3 | 88.2 | 98.2 | 0.2 | 12 | 41 | 1.0 |
| Ph-STON+Fuel | 113 | 724 | 3 | 17 | 53 | 1.8 | 4 | 10 | 37.7 | 75.8 | 93.5 | 0.6 | 17 | 21 | 0.3 |
| Ph-Calypso | 523 | 3511 | 4 | 15 | 101 | 3.4 | 2 | 12 | 62.9 | 90.2 | 97.5 | 0.1 | 13 | 54 | 0.2 |
| Ph-Monticello | 67 | 738 | 8 | 23 | 81 | 6.0 | 5 | 10 | 63.1 | 88.8 | 95.5 | 1.2 | 21 | 49 | 0.4 |
| Ph-Metacello | 80 | 1026 | 8 | 37 | 60 | 12.5 | 6 | 19 | 62.6 | 86.5 | 94.3 | 1.8 | 28 | 66 | 1.9 |
| Ph-System | 213 | 2431 | 5 | 33 | 129 | 10.3 | 4 | 13 | 67.2 | 88.0 | 96.1 | 0.7 | 19 | 93 | 0.9 |
| Ph-Text | 39 | 464 | 7 | 35 | 69 | 10.3 | 9 | 19 | 53.7 | 78.4 | 91.2 | 4.1 | 33 | 40 | 3.4 |
| Ph-Morphic | 451 | 10460 | 8 | 45 | 670 | 18.4 | 7 | 36 | 55.6 | 83.7 | 93.4 | 1.9 | 28 | 106 | 1.6 |
| Ph-Graphics | 114 | 1952 | 10 | 38 | 182 | 14.0 | 13 | 25 | 58.5 | 77.0 | 87.8 | 5.7 | 46 | 103 | 6.2 |
| Sea-Core | 341 | 2871 | 4 | 19 | 227 | 3.5 | 3 | 10 | 65.2 | 90.9 | 97.6 | 0.4 | 16 | 51 | 0.3 |
| Sea-JS | 155 | 1567 | 3 | 27 | 214 | 7.1 | 2 | 4 | 86.3 | 97.0 | 99.5 | 0.1 | 8 | 23 | 0.1 |
| Sea-Resto | 206 | 1570 | 5 | 17 | 97 | 2.9 | 3 | 9 | 62.0 | 84.4 | 93.1 | 1.8 | 24 | 52 | 0.6 |
| Mag-Model | 93 | 812 | 4 | 18 | 121 | 3.2 | 2 | 9 | 70.8 | 88.9 | 98.9 | 0.0 | 11 | 17 | 0.4 |
| Mag-UI | 106 | 922 | 5 | 16 | 119 | 3.8 | 3 | 9 | 57.9 | 83.4 | 94.1 | 1.1 | 21 | 48 | 0.1 |
| PP-Core | 57 | 359 | 3 | 13 | 86 | 3.5 | 3 | 5 | 64.3 | 88.0 | 96.4 | 0.3 | 14 | 25 | 1.4 |
| PP-Gramaticas | 61 | 660 | 5 | 20 | 123 | 6.6 | 9 | 120 | 57.1 | 84.7 | 95.9 | 0.5 | 15 | 25 | 0.0 |

**T2. Decisiones (por 1000 métodos salvo %)**

| subsistema | cond/mét | sin cond % | ≥3 dec % | ≥5 dec % | nil | ifAbsent… | ^nil | isKindOf | respondsTo | class==Lit | mét c/tipo % | ==#sym | perform | discr≥3 %cl | redef/dec.tipo |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **REFERENCIA** | 0.342 | 78.3 | 4.9 | 1.3 | 78 | 66 | 1.6 | 2.4 | 1.0 | 1.1 | 0.4 | 6.1 | 4.3 | 1.3 | 52.4 |
| **DUDOSO** | 0.515 | 73.7 | 7.3 | 3.0 | 154 | 43 | 2.7 | 4.8 | 1.4 | 0.7 | 0.6 | 25.7 | 14.5 | 4.2 | 27.4 |
| Ph-Collections | 0.529 | 66.3 | 8.9 | 2.6 | 83 | 108 | 0.8 | 5.9 | 0.0 | 5.9 | 1.1 | 5.1 | 1.7 | 0.0 | 25.7 |
| Ph-Strings | 0.772 | 62.7 | 14.7 | 6.9 | 40 | 78 | 0.0 | 0.0 | 0.0 | 5.8 | 0.6 | 28.9 | 11.6 | 0.0 | 50.5 |
| Ph-Streams | 0.407 | 75.4 | 6.9 | 2.2 | 79 | 11 | 1.2 | 0.0 | 2.5 | 5.0 | 0.6 | 5.0 | 1.2 | 1.6 | 27.8 |
| Ph-Kernel | 0.479 | 76.5 | 7.8 | 3.1 | 55 | 23 | 5.7 | 4.3 | 0.7 | 4.3 | 0.9 | 42.2 | 30.0 | 4.4 | 24.5 |
| Ph-CodeModel | 0.361 | 75.7 | 4.6 | 1.2 | 97 | 87 | 4.5 | 8.4 | 0.0 | 2.8 | 0.8 | 6.7 | 2.2 | 4.8 | 18.2 |
| Ph-AST | 0.482 | 75.9 | 8.6 | 2.7 | 71 | 67 | 0.7 | 2.2 | 0.0 | 2.2 | 0.4 | 25.3 | 0.0 | 4.8 | 75.2 |
| Ph-Opal | 0.265 | 82.5 | 3.4 | 1.1 | 87 | 67 | 0.0 | 0.0 | 1.8 | 0.0 | 0.2 | 13.7 | 0.9 | 0.0 | 149.5 |
| Ph-Refactoring | 0.416 | 73.8 | 5.9 | 1.1 | 142 | 78 | 1.2 | 2.4 | 0.0 | 0.4 | 0.2 | 3.2 | 3.2 | 1.4 | 116.7 |
| Ph-Regex | 0.564 | 72.0 | 11.3 | 4.7 | 47 | 4 | 0.0 | 0.0 | 0.0 | 0.0 | 0.0 | 31.1 | 42.8 | 0.0 | 16.0 |
| Ph-Zinc | 0.408 | 71.8 | 4.7 | 1.3 | 132 | 94 | 0.0 | 2.3 | 1.5 | 0.0 | 0.3 | 5.4 | 2.3 | 4.6 | 23.2 |
| Ph-FileSystem | 0.273 | 81.2 | 3.0 | 0.9 | 54 | 53 | 0.0 | 0.0 | 1.1 | 0.0 | 0.1 | 1.1 | 2.1 | 1.9 | 274.0 |
| Ph-Announc+SUnit | 0.172 | 87.6 | 1.4 | 0.0 | 47 | 41 | 0.0 | 7.9 | 0.0 | 0.0 | 0.8 | 0.0 | 5.9 | 0.0 | 13.0 |
| Ph-STON+Fuel | 0.367 | 78.2 | 5.8 | 1.5 | 36 | 115 | 0.0 | 2.8 | 1.4 | 8.3 | 1.0 | 5.5 | 1.4 | 0.0 | 21.9 |
| Ph-Calypso | 0.273 | 81.3 | 2.6 | 0.3 | 62 | 44 | 2.3 | 12.0 | 1.1 | 0.9 | 1.3 | 1.1 | 2.3 | 1.3 | 25.8 |
| Ph-Monticello | 0.313 | 79.1 | 2.6 | 0.9 | 123 | 75 | 5.4 | 2.7 | 1.4 | 0.0 | 0.4 | 37.9 | 4.1 | 1.5 | 47.7 |
| Ph-Metacello | 0.344 | 80.5 | 4.0 | 1.8 | 85 | 150 | 1.9 | 0.0 | 0.0 | 0.0 | 0.0 | 10.7 | 1.9 | 0.0 | 92.0 |
| Ph-System | 0.311 | 82.1 | 4.6 | 1.4 | 73 | 44 | 2.5 | 4.5 | 0.8 | 1.6 | 0.7 | 6.6 | 7.8 | 0.5 | 10.2 |
| Ph-Text | 0.53 | 74.6 | 11.4 | 4.3 | 88 | 39 | 2.2 | 12.9 | 0.0 | 4.3 | 1.7 | 4.3 | 4.3 | 0.0 | 14.9 |
| Ph-Morphic | 0.556 | 71.3 | 7.2 | 3.0 | 184 | 44 | 3.2 | 4.9 | 1.9 | 0.1 | 0.6 | 34.6 | 18.8 | 6.4 | 31.9 |
| Ph-Graphics | 0.549 | 76.2 | 9.8 | 4.8 | 110 | 38 | 1.0 | 2.6 | 0.0 | 2.0 | 0.5 | 6.7 | 2.0 | 3.5 | 35.2 |
| Sea-Core | 0.199 | 85.6 | 2.4 | 0.4 | 25 | 42 | 2.8 | 1.4 | 1.7 | 0.0 | 0.3 | 0.7 | 6.6 | 0.6 | 61.6 |
| Sea-JS | 0.052 | 96.0 | 0.5 | 0.1 | 11 | 13 | 1.9 | 1.3 | 0.0 | 0.0 | 0.1 | 0.0 | 0.0 | 0.0 | 107.0 |
| Sea-Resto | 0.226 | 85.9 | 2.4 | 0.8 | 24 | 35 | 3.2 | 7.6 | 0.0 | 0.6 | 0.8 | 3.8 | 2.5 | 0.5 | 32.2 |
| Mag-Model | 0.156 | 88.4 | 2.1 | 0.5 | 47 | 106 | 8.6 | 8.6 | 2.5 | 0.0 | 1.1 | 0.0 | 11.1 | 0.0 | 20.3 |
| Mag-UI | 0.245 | 80.3 | 1.1 | 0.2 | 64 | 60 | 9.8 | 1.1 | 8.7 | 1.1 | 1.0 | 0.0 | 5.4 | 0.9 | 18.2 |
| PP-Core | 0.337 | 78.0 | 3.9 | 1.7 | 31 | 75 | 2.8 | 0.0 | 0.0 | 2.8 | 0.3 | 0.0 | 2.8 | 0.0 | 66.0 |
| PP-Gramaticas | 0.218 | 86.5 | 3.5 | 0.8 | 36 | 24 | 0.0 | 15.2 | 3.0 | 7.6 | 1.5 | 47.0 | 1.5 | 0.0 | 9.9 |

**T3. Jerarquía, despacho y estado propio**

| subsistema | self o estado % | ajeno real % | con SR %cl | hijos/abstr med | prof máx | redef % | en familias % | super sin SR % | DD n | visitX: | deleg ivar % | deleg self % | cadena≥3 % | ext % |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **REFERENCIA** | 90.3 | 3.4 | 6.1 | 3 | 6 | 24.0 | 45.8 | 72.1 | 160 | 353 | 5.7 | 8.9 | 0.5 | 3.5 |
| **DUDOSO** | 89.2 | 4.7 | 5.3 | 2 | 9 | 19.0 | 36.2 | 79.2 | 36 | 19 | 6.3 | 9.0 | 0.5 | 5.3 |
| Ph-Collections | 95.6 | 1.2 | 4.2 | 6 | 4 | 30.4 | 43.8 | 76.9 | 9 | 0 | 4.3 | 12.3 | 0.0 | 6.8 |
| Ph-Strings | 90.5 | 2.3 | 9.1 | 3 | 5 | 29.2 | 27.5 | 45.5 | 8 | 0 | 0.9 | 12.4 | 0.3 | 0.5 |
| Ph-Streams | 89.0 | 4.0 | 8.1 | 2 | 4 | 20.8 | 55.8 | 68.9 | 7 | 0 | 8.6 | 11.0 | 0.2 | 1.9 |
| Ph-Kernel | 85.1 | 3.7 | 11.1 | 2 | 4 | 22.8 | 30.4 | 71.6 | 26 | 0 | 2.1 | 16.7 | 0.0 | 0.2 |
| Ph-CodeModel | 86.7 | 3.0 | 9.6 | 2 | 5 | 20.4 | 30.8 | 62.1 | 16 | 0 | 2.2 | 9.7 | 0.2 | 0.3 |
| Ph-AST | 83.1 | 1.0 | 7.2 | 3 | 5 | 33.5 | 41.8 | 65.8 | 24 | 92 | 5.3 | 4.7 | 1.0 | 0.7 |
| Ph-Opal | 85.7 | 2.9 | 2.1 | 10 | 4 | 27.3 | 33.8 | 80.0 | 32 | 142 | 12.2 | 2.5 | 1.5 | 9.9 |
| Ph-Refactoring | 93.5 | 3.4 | 5.7 | 5 | 5 | 32.4 | 45.5 | 71.9 | 1 | 4 | 5.0 | 4.9 | 0.7 | 0.3 |
| Ph-Regex | 88.7 | 7.0 | 0.0 | 0 | 3 | 6.2 | 18.3 | 100.0 | 8 | 0 | 6.2 | 1.9 | 0.0 | 4.3 |
| Ph-Zinc | 94.6 | 3.5 | 3.7 | 3 | 4 | 8.9 | 29.5 | 85.3 | 4 | 0 | 5.2 | 8.5 | 0.3 | 1.2 |
| Ph-FileSystem | 91.4 | 4.0 | 14.8 | 2 | 3 | 29.1 | 52.1 | 47.5 | 10 | 13 | 9.3 | 10.0 | 0.2 | 2.5 |
| Ph-Announc+SUnit | 90.5 | 4.1 | 6.5 | 2 | 4 | 10.3 | 13.6 | 75.9 | 5 | 0 | 5.5 | 6.1 | 0.0 | 4.2 |
| Ph-STON+Fuel | 84.0 | 11.9 | 6.2 | 2 | 5 | 27.2 | 30.4 | 73.0 | 6 | 33 | 7.0 | 5.8 | 0.4 | 17.0 |
| Ph-Calypso | 82.2 | 6.5 | 7.5 | 2 | 8 | 36.1 | 45.7 | 62.4 | 6 | 0 | 7.2 | 5.4 | 0.8 | 8.1 |
| Ph-Monticello | 90.9 | 2.0 | 10.4 | 3 | 3 | 19.4 | 24.7 | 46.5 | 4 | 7 | 6.4 | 8.0 | 1.8 | 3.6 |
| Ph-Metacello | 89.3 | 4.8 | 8.8 | 3 | 4 | 9.0 | 32.4 | 60.4 | 16 | 26 | 5.0 | 5.1 | 1.3 | 3.4 |
| Ph-System | 88.6 | 5.6 | 5.2 | 2 | 4 | 7.1 | 18.8 | 74.4 | 11 | 19 | 8.2 | 12.9 | 0.2 | 8.8 |
| Ph-Text | 92.7 | 1.9 | 5.1 | 3 | 3 | 25.6 | 13.6 | 84.4 | 1 | 0 | 9.3 | 3.2 | 0.2 | 6.0 |
| Ph-Morphic | 88.6 | 4.9 | 4.9 | 2 | 9 | 22.0 | 39.8 | 82.1 | 13 | 0 | 4.7 | 8.8 | 0.5 | 4.8 |
| Ph-Graphics | 92.1 | 3.4 | 7.0 | 3 | 5 | 16.2 | 21.9 | 71.4 | 11 | 0 | 11.4 | 6.2 | 0.5 | 2.5 |
| Sea-Core | 88.2 | 4.4 | 7.0 | 3 | 6 | 19.3 | 34.1 | 65.2 | 24 | 27 | 3.8 | 12.8 | 0.5 | 3.3 |
| Sea-JS | 92.3 | 0.9 | 4.5 | 4 | 6 | 13.7 | 30.1 | 72.3 | 0 | 0 | 2.2 | 46.0 | 0.2 | 5.6 |
| Sea-Resto | 79.7 | 9.5 | 8.3 | 2 | 6 | 26.7 | 29.7 | 69.8 | 0 | 14 | 2.9 | 18.2 | 1.1 | 7.7 |
| Mag-Model | 91.1 | 3.9 | 5.4 | 2 | 6 | 22.5 | 23.8 | 89.5 | 35 | 75 | 1.4 | 19.2 | 0.4 | 5.0 |
| Mag-UI | 91.1 | 3.6 | 9.4 | 2 | 7 | 19.7 | 39.6 | 76.8 | 2 | 37 | 3.8 | 10.1 | 0.4 | 15.5 |
| PP-Core | 92.2 | 4.5 | 7.0 | 22 | 4 | 18.4 | 27.9 | 61.7 | 1 | 0 | 6.7 | 7.5 | 0.3 | 13.5 |
| PP-Gramaticas | 82.7 | 12.7 | 6.6 | 3 | 5 | 25.5 | 19.8 | 48.0 | 0 | 0 | 6.5 | 2.7 | 5.2 | 16.0 |

**T4. Colecciones, accessors, bloques, construcción**

| subsistema | iter int. | to:do: | while | interna % | getter % | setter % | ivars c/get % | c/set % | sin acc % | cl datos % | cl sin estado % | blq ench./1000 | param blq % | ctor nomb. %cl | X new | X kw: |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| **REFERENCIA** | 115 | 21 | 22 | 72.7 | 6.5 | 5.6 | 58.7 | 43.2 | 32.8 | 2.0 | 5.7 | 120 | 7.0 | 29.7 | 77 | 129 |
| **DUDOSO** | 69 | 23 | 15 | 64.7 | 7.3 | 6.2 | 66.5 | 45.5 | 27.0 | 4.7 | 7.2 | 76 | 2.4 | 28.2 | 64 | 101 |
| Ph-Collections | 179 | 139 | 65 | 46.7 | 3.3 | 1.9 | 70.9 | 40.0 | 27.3 | 0.0 | 16.7 | 122 | 27.2 | 41.7 | 48 | 42 |
| Ph-Strings | 118 | 84 | 95 | 39.8 | 0.6 | 0.0 | 60.0 | 0.0 | 40.0 | 0.0 | 54.5 | 191 | 5.8 | 63.6 | 78 | 142 |
| Ph-Streams | 9 | 49 | 70 | 6.9 | 4.2 | 3.9 | 47.1 | 36.5 | 44.7 | 0.0 | 4.8 | 72 | 2.4 | 41.9 | 21 | 91 |
| Ph-Kernel | 21 | 23 | 32 | 28.0 | 3.6 | 2.6 | 62.2 | 40.0 | 36.7 | 2.2 | 30.0 | 37 | 6.4 | 28.9 | 31 | 107 |
| Ph-CodeModel | 131 | 39 | 25 | 67.3 | 4.9 | 4.4 | 94.7 | 75.8 | 5.3 | 6.0 | 6.0 | 111 | 6.2 | 34.9 | 63 | 57 |
| Ph-AST | 183 | 8 | 27 | 83.7 | 8.4 | 4.5 | 78.1 | 43.8 | 20.4 | 2.4 | 3.6 | 69 | 3.8 | 37.3 | 64 | 73 |
| Ph-Opal | 94 | 12 | 5 | 84.4 | 9.7 | 9.5 | 69.3 | 57.0 | 24.6 | 2.1 | 2.1 | 58 | 2.3 | 14.9 | 89 | 55 |
| Ph-Refactoring | 244 | 3 | 15 | 93.2 | 5.3 | 5.8 | 35.5 | 27.4 | 54.4 | 1.4 | 0.4 | 176 | 2.6 | 35.5 | 127 | 233 |
| Ph-Regex | 86 | 27 | 51 | 52.4 | 7.0 | 2.7 | 34.6 | 13.5 | 61.5 | 3.4 | 10.3 | 62 | 3.9 | 27.6 | 249 | 125 |
| Ph-Zinc | 35 | 10 | 17 | 56.8 | 9.8 | 8.4 | 76.2 | 58.2 | 16.4 | 6.5 | 0.0 | 167 | 3.4 | 36.1 | 60 | 218 |
| Ph-FileSystem | 34 | 14 | 9 | 60.4 | 2.6 | 1.2 | 67.6 | 27.0 | 27.0 | 1.9 | 13.0 | 131 | 7.1 | 37.0 | 16 | 227 |
| Ph-Announc+SUnit | 148 | 6 | 6 | 92.6 | 8.9 | 7.9 | 79.4 | 58.8 | 13.2 | 2.2 | 8.7 | 118 | 8.3 | 23.9 | 89 | 55 |
| Ph-STON+Fuel | 102 | 33 | 26 | 63.2 | 4.3 | 2.3 | 30.4 | 14.8 | 57.4 | 0.9 | 0.9 | 198 | 7.5 | 20.4 | 116 | 124 |
| Ph-Calypso | 126 | 0 | 3 | 97.6 | 9.0 | 6.9 | 76.2 | 57.2 | 22.1 | 1.9 | 9.8 | 99 | 3.8 | 24.5 | 60 | 91 |
| Ph-Monticello | 165 | 0 | 4 | 97.6 | 8.9 | 4.6 | 73.5 | 28.3 | 24.8 | 3.0 | 3.0 | 146 | 3.5 | 37.3 | 99 | 187 |
| Ph-Metacello | 206 | 8 | 6 | 93.8 | 9.4 | 6.6 | 63.2 | 36.8 | 28.6 | 3.8 | 6.2 | 174 | 5.4 | 31.2 | 128 | 166 |
| Ph-System | 60 | 21 | 20 | 59.7 | 7.4 | 7.0 | 66.6 | 51.7 | 23.4 | 5.6 | 13.6 | 84 | 4.4 | 29.6 | 69 | 112 |
| Ph-Text | 73 | 39 | 62 | 42.0 | 11.4 | 8.6 | 44.4 | 34.2 | 49.6 | 2.6 | 2.6 | 121 | 10.3 | 53.8 | 52 | 50 |
| Ph-Morphic | 71 | 9 | 10 | 78.3 | 6.7 | 5.8 | 72.1 | 48.2 | 22.1 | 4.9 | 2.9 | 74 | 1.7 | 24.4 | 56 | 76 |
| Ph-Graphics | 74 | 94 | 24 | 38.8 | 9.4 | 7.2 | 55.1 | 34.8 | 39.3 | 2.6 | 14.0 | 66 | 2.2 | 31.6 | 101 | 235 |
| Sea-Core | 54 | 4 | 11 | 78.2 | 6.8 | 6.3 | 63.5 | 49.2 | 23.9 | 0.9 | 9.7 | 111 | 8.7 | 19.1 | 70 | 96 |
| Sea-JS | 12 | 1 | 0 | 95.0 | 1.7 | 2.9 | 51.9 | 55.7 | 36.7 | 1.9 | 23.2 | 48 | 3.1 | 16.1 | 34 | 73 |
| Sea-Resto | 83 | 4 | 10 | 85.0 | 6.2 | 3.4 | 57.1 | 26.1 | 38.4 | 1.0 | 7.3 | 300 | 4.6 | 28.2 | 87 | 146 |
| Mag-Model | 90 | 5 | 5 | 90.1 | 5.3 | 6.2 | 83.6 | 74.6 | 11.9 | 4.3 | 7.5 | 132 | 4.2 | 25.8 | 85 | 60 |
| Mag-UI | 75 | 0 | 4 | 94.5 | 4.6 | 6.8 | 67.0 | 55.3 | 22.3 | 0.9 | 7.5 | 275 | 2.5 | 12.3 | 141 | 86 |
| PP-Core | 56 | 22 | 33 | 50.0 | 10.3 | 7.5 | 63.2 | 47.4 | 19.3 | 1.8 | 0.0 | 106 | 13.6 | 42.1 | 92 | 173 |
| PP-Gramaticas | 117 | 0 | 12 | 90.6 | 7.4 | 3.5 | 15.1 | 6.8 | 83.7 | 1.6 | 3.3 | 191 | 2.1 | 27.9 | 62 | 244 |

Cifras de REFERENCIA que no entran en las tablas:

- Distribuciones: métodos por clase med 5, p75 11, p90 25, p95 39, p99 84. Líneas por método med 1, p75 3, p90 7, p95 10, p99 18, máx 53. Sentencias med 1, p90 6, p95 8, p99 15. Variables de instancia por clase med 1, p75 2, p95 5, p99 8. Argumentos p99 3. Decisiones por método p90 1, p95 2, p99 5. Profundidad de herencia (sin contar Object) med 2, p95 4, máx 6. Clases ajenas nombradas por clase med 1, p90 4, p95 8.
- Receptores de todos los envíos: self 24,9 %, resultado de expresión 25,5 %, variable de instancia 12,0 %, argumento 11,5 %, temporal 7,7 %, global (clase) 6,3 %, argumento de bloque 4,1 %, cascada 3,9 %, super 1,5 %.
- Bloques: 0,83 por método; 64,7 % son control de flujo, 14,4 % iteración de colecciones, 14,5 % comportamiento enchufable (argumento de un selector que no es control ni iteración), 1,6 % manejo de excepciones. En DUDOSO: 80,1 / 8,1 / 8,1 / 0,6. El 8,6 % de las variables de instancia guarda comportamiento (`…Block`, `action`, `selector`, `handler`…); Magritte-Model 19 %, PP-Core 16 %, Collections 13 %.
- Redefiniciones (24,0 % de los métodos redefinen un selector de un ancestro que no es Object): 26,4 % implementa un SR, 15,9 % extiende con `super`, 57,7 % reemplaza.
- Clases con SR: 80; métodos SR por clase abstracta med 1, p75 3, p90 7; subclases directas med 3, p75 5, p90 10, máx 43.
- Uso de accessors: los getters triviales se envían a `self` el 36 % de las veces (3.066 de 8.411); los setters triviales, 17 % a `self`, 18 % dentro de una cascada (configuración tras crear) y 65 % a otro objeto.
- Métodos "ajenos" (no tocan self ni estado): 9,7 % en total; 6,3 % son triviales (constante, vacío, SR, primitiva) y 3,4 % hacen trabajo real sin usar el receptor.
- Métodos de lado de clase: 15,2 % del total; 35,3 % de ellos son de creación de instancias. Clases solo con lado de clase (utilitarias): 4,0 %.
- Extensiones: 594 métodos (3,5 %) sobre 128 clases ajenas; 6,1 % son respuestas constantes (`Object>>isFoo ^ false`).
- Protocolo de objeto: 8,2 % de las clases redefine `=`, 8,9 % `printOn:`. Uso de rasgos (traits): 0,1 % (Morphic 16,9 %).

## 3. Qué caracteriza al código bueno

**3.1 Las medianas no distinguen; las colas sí.** REFERENCIA y DUDOSO tienen la misma mediana de líneas (1) y casi el mismo % de métodos ≤ 5 líneas (85 vs 83). Lo que cambia es la cola: p99 18 vs 29 líneas, máximo 53 vs 106; métodos > 20 líneas 0,6 % vs 2,2 %; clases > 30 métodos 7,7 % vs 15,3 %; variables de instancia p90 4 vs 7; métodos con ≥ 5 decisiones 1,3 % vs 3,0 %. Un umbral sirve si corta la cola, no si persigue el promedio.

**3.2 Método corto de verdad.** 58 % de los métodos es una sola línea; 95,5 % ≤ 10; el más largo de 14.002 tiene 53 (`RxParser>>atom`, un parser a mano). Más de 3 argumentos: 0,7 %. Más de 3 temporales: 0,8 %. Bloques anidados a profundidad ≥ 3: 2,7 %.

**3.3 El método habla de su receptor.** 90,3 % usa `self` o estado propio; solo 3,4 % hace trabajo real sin tocarlo. El rango entre subsistemas buenos es 83–96 %. Es el rasgo más estable de todo el corpus (DUDOSO da 89 %): no separa bueno de malo dentro de Smalltalk, pero es la línea de base contra la que un `static` utilitario Java se ve como anomalía.

**3.4 Casi no se decide por tipo.** 0,4 % de los métodos contiene una decisión por tipo; 4,5 por cada 1000 métodos (isKindOf 2,4 + respondsTo 1,0 + class==Literal 1,1). Por cada decisión por tipo hay 52 redefiniciones polimórficas. Opal, Regex, FileSystem, Metacello: prácticamente cero. Donde aparecen están concentradas en pocas clases (KeyedTree 6, Behavior 11, SystemWindow 9, PPSea 8).

**3.5 Pocos condicionales, y la ausencia se resuelve sin nil.** 78 % de los métodos no tiene ningún condicional; 0,34 condicionales por método (Magritte-Model 0,16, SUnit+Announcements 0,17, Seaside núcleo 0,20, Opal 0,27). Los `ifAbsent:`/`ifNone:`/`ifEmpty:`/`ifPresent:` (66 por 1000) superan 40 a 1 a los `^ nil` explícitos (1,6 por 1000): quien puede no tener respuesta recibe la alternativa como bloque. Las pruebas de nil son 78 por 1000 en REFERENCIA, 154 en DUDOSO, 184 en Morphic, 25 en Seaside núcleo.

**3.6 El mismo discriminador no se repite.** Clases donde una misma consulta booleana sobre self o una variable propia (`isX`, `hasX`) acompaña condicionales en ≥ 3 métodos: 1,3 % (REFERENCIA) vs 4,2 % (DUDOSO) y 6,4 % en Morphic. En ≥ 5 métodos: 6 clases contra 14 (`SystemWindow isCollapsed` ×10, `ScrollPane hasSubmorphs` ×10, `PluggableListMorph isMultipleSelection` ×9). Comparaciones contra símbolo literal (códigos de tipo): 6 por 1000 vs 26.

**3.7 Polimorfismo denso.** 24 % de los métodos redefine un selector heredado y 46 % pertenece a una familia de ≥ 3 implementadores del mismo selector dentro del subsistema. Las jerarquías son anchas y bajas: 3 subclases directas de mediana por clase abstracta, profundidad p95 4 y máximo 6 (Morphic 9, Calypso 8).

**3.8 Donde hay un árbol cerrado con varias operaciones, hay visitante.** 353 definiciones `visitX:` y 19 clases visitantes en REFERENCIA contra 19 y 2 en DUDOSO. AST (92 `visit`, 21 `accept`), Opal IR (142/32), Magritte (75/32), Seaside (27/21), Regex (`dispatchTo:` sobre 8 tipos de nodo), aritmética de Kernel (`adaptToFloat:andSend:`). Despacho doble: 1,1 % de los métodos vs 0,2 %.

**3.9 Iteración interna en el código de dominio.** 115 iteraciones internas por 1000 métodos contra 21 `to:do:` y 22 `while`. En código que usa colecciones: Calypso y Monticello 98 %, Magritte-UI 95 %, Refactoring y SUnit 93 %, Opal y AST 84 %. El bucle indexado vive donde se implementa el protocolo o se manejan bytes: Streams 7 %, Graphics 39 %, Strings 40 %, Text 42 %, Collections 47 %.

**3.10 Hay accessors, y muchos; lo que no hay son clases de datos.** 59 % de las variables de instancia tiene getter trivial, 43 % setter, 35 % ambos, 33 % ninguno; getters + setters son 12 % de los métodos. No es un rasgo que separe bueno de malo (DUDOSO: 67/46/39/27). Sí separa por tipo de clase: Refactoring, Regex y STON+Fuel dejan 54–62 % de las variables sin ningún accessor; CodeModel y Magritte-Model (metamodelos, cuyo trabajo es exponer propiedades) llegan a 84–95 % con getter. Las clases sin más comportamiento que accessors y protocolo de objeto son 2,0 %, y son casi todas excepciones, anuncios y value holders (`ZnLineTooLong`, `TestAnnouncement`, `WAValueHolder`).

**3.11 Delegar es barato y frecuente.** 5,7 % de los métodos es un reenvío puro a una variable de instancia (Opal 12 %, FileSystem 9 %, Streams 9 %) y 8,9 % un reenvío a `self` con un valor por defecto (Seaside-JS 46 %, Magritte 19 %). Cadenas de ≥ 3 envíos unarios sobre un objeto ajeno: 0,5 % de los métodos.

**3.12 Construcción con nombre.** 30 % de las clases tiene un método de creación en el lado de clase y los sitios de instanciación usan un selector de palabra clave 1,7 veces más que `new` pelado (129 vs 77 por 1000; FileSystem 227 vs 16, Zinc 218 vs 60).

**3.13 Comportamiento enchufable.** 7 % de los métodos recibe un bloque como parámetro (Collections 27 %, PP-Core 14 %) y 14,5 % de los bloques literales se pasa como comportamiento, no como control (DUDOSO 2,4 % y 8,1 %).

**3.14 Herencia desde clases no abstractas: normal.** 83 % de las clases tiene superclase distinta de Object y en 72 % de esos casos la superclase no declara ningún SR. Con la salvedad de que SR subestima lo abstracto, la regla "solo se hereda de abstractas" no describe a este corpus. Sí lo describe "se hereda para variar ganchos": 58 % de las redefiniciones reemplaza y 16 % extiende con `super`.

**3.15 Clases grandes: solo en dos formas.** De las 91 clases con > 60 métodos en el alcance, 42 son raíces con ≥ 3 descendientes (Collection 88, SequenceableCollection 50, PPParser 94, WATagBrush 87, OCProgramNode 39, MADescription 32): protocolo ancho que heredan muchas. Otro grupo son fachadas fluidas de una línea por método y sin estado (`WAHtmlCanvas` 227 métodos y 0 variables, `JQueryInstance` 214 y 1). Las que no encajan son las malas: `Morph` 670 métodos + 212 de extensión, `UITheme` 532, `SystemWindow` 262 con 19 variables, `PluggableListMorph` 163 con 36 variables.

## 4. Zonas no tan buenas dentro del corpus

| zona | evidencia |
|---|---|
| Morphic | `Morph` 670 + 212 ext; `UITheme` 532; `TableLayout` 10,1 condicionales por método con métodos de 106, 93 y 83 líneas; nil 184/1000; `perform:` 19/1000; discriminador repetido en 6,4 % de las clases; profundidad 9 |
| Graphics/FreeType | `WarpBlt>>warpBitsSmoothing:sourceMap:` 103 líneas, tablas Huffman de JPEG 79 y 74; 5,7 % de métodos > 20 líneas; 6,2 % con > 3 argumentos; `PNGReadWriter` 2,5 cond/método; ivars p90 13 |
| Text | `CharacterBlockScanner` 2,2 cond/método; isKindOf 15/1000; ivars p90 9 |
| System-* | `InstructionStream>>interpretNextSistaV1InstructionFor:` 93 líneas (un switch de bytecodes), `VirtualMachine>>parameterLabels` 85, `SmalltalkImage` 129 métodos |
| Kernel | `Integer>>digitDiv:neg:` 91 líneas; `Object` 176 métodos + 249 de extensión; comparaciones con símbolo 42/1000; `perform:` 30/1000; consultas `isString` y afines 45/1000 |
| Strings | `String` 183 métodos + 94 ext; 1,07 cond/método; 6,9 % de métodos con ≥ 5 decisiones |
| CodeModel | `Behavior` 207 métodos y 11 decisiones por tipo; `Context` 138 |
| Calypso | isKindOf 12/1000; profundidad 8; constructores de menú de 54 y 46 líneas (las clases, en cambio, son chicas) |
| Metacello | `MetacelloMVSResolver>>require:by:` 66 líneas; una clase con 19 variables |
| Dentro de REFERENCIA | `RBAbstractClass isDefined` como discriminador en 14 métodos; `RBRefactoryTyper` 1,4 cond/método; `RxParser>>atom` 53 líneas; `ZnClient` 163 métodos con `hasEntity` ×7; `WAUrl>>initializeFromString:` 51 líneas |
| Gramáticas PetitParser | `PPSea` 8 decisiones por tipo; `PPYAMLGrammar` 123 métodos y 120 variables (artefacto del DSL: una variable por producción) |

Patrón: los condicionales y métodos largos se concentran en parsers/scanners/codecs hechos a mano, algoritmos numéricos o de bits traducidos de C, y layout de UI. Las clases de modelo casi no tienen condicionales.

## 5. Gramática: condición → mecanismo → huella medida

| condición | mecanismo que existe en el corpus | huella medida (REFERENCIA) | lo que NO aparece |
|---|---|---|---|
| Un comportamiento varía entre variantes de un concepto | Selector común redefinido en cada variante | 24 % de métodos redefine; 46 % en familias ≥ 3; 52 redefiniciones por decisión de tipo | `isKindOf:` 2,4/1000; discriminador repetido en 1,3 % de las clases |
| La variante debe aportar un paso | SR o gancho con implementación por defecto en la raíz | 6 % de clases con SR, 1–3 SR por clase; 5,9 % métodos constantes + 0,9 % vacíos | raíces con > 10 SR (p95 = 10) |
| El comportamiento depende del tipo del argumento | Despacho doble: reenvío al argumento con `self` | 160 métodos (1,1 %), todos de una sentencia | `class ==` contra literal: 1,1/1000 |
| Árbol cerrado con varias operaciones | Visitante: `accept:` por nodo + `visitX:` por operación | 353 `visitX:`, 19 visitantes; presentes en AST, IR, Magritte, Seaside, Regex | operaciones como cascadas de tipo sobre el nodo |
| Una consulta puede no tener respuesta | El llamador pasa la alternativa (`ifAbsent:`, `ifNone:`) | 66/1000 | `^ nil` 1,6/1000 |
| Recorrer elementos | Iteración interna con bloque | 73 % global; 84–98 % en código de dominio | índices fuera de la implementación de colecciones/streams |
| Un paso es configurable por el cliente | Bloque como parámetro o variable de instancia | 7 % de métodos con parámetro bloque; 8,6 % de variables guardan comportamiento | subclase solo para cambiar un paso |
| Un objeto ofrece lo que hace un colaborador | Reenvío de una sentencia | 5,7 % de métodos | cadenas ≥ 3 sobre ajenos: 0,5 % |
| Variantes de un mismo mensaje con valores por defecto | Reenvío a `self` con el valor | 8,9 % de métodos | |
| Crear un objeto válido | Método de creación con nombre en el lado de clase | 30 % de clases; 129 vs 77 sitios por 1000 | `new` + cascada de setters como única vía |
| Agregar comportamiento a un tipo ajeno | Extensión (`*Paquete`) | 3,5 % de métodos; STON+Fuel 17 %, Opal 9,9 % (sobre nodos AST), Magritte-UI 15,5 % (sobre descripciones) | sin equivalente Java: ahí la huella debe ser visitante, adaptador o método en la interfaz |
| Clase con estado | Métodos que usan ese estado | 90 % de métodos usa self/estado; 2,0 % de clases de datos | utilitarios: 3,4 % de métodos, 4,0 % de clases solo lado de clase |

## 6. Umbrales razonables

Derivados de la cola de REFERENCIA (p95–p99) y de la brecha con DUDOSO. Para Java conviene contar sentencias, no líneas: una línea Smalltalk no equivale a una línea Java con tipos, llaves y firma.

| rasgo | corpus bueno | umbral sugerido | nota |
|---|---|---|---|
| Sentencias por método | p90 6, p95 8, p99 15 | aviso > 8, error > 15 | exentos razonables: parsers y codecs declarados |
| Líneas por método | p95 10, p99 18, máx 53 | aviso > 10, error > 20 | 0,6 % supera 20 |
| Argumentos | p99 3 | error > 3 | 0,7 % |
| Decisiones por método | p95 2, p99 5 | aviso ≥ 3, error ≥ 5 | 4,9 % y 1,3 % |
| Anidamiento | 2,7 % llega a 3 | error ≥ 3 | |
| Métodos por clase | p90 25, p95 39, p99 84 | aviso > 30, error > 60 | salvo raíz con ≥ 3 subclases o fachada sin estado |
| Variables de instancia | p95 5, p99 8 | aviso > 5, error > 8 | DUDOSO p95 11 |
| Decisiones por tipo (`instanceof`, `getClass() ==`, cast) | 0,4 % de métodos | cero fuera de `equals`; exención nominal | es el rasgo con mayor distancia relativa |
| Mismo discriminador en varios métodos de una clase | 1,3 % de clases con ≥ 3 | error en ≥ 3 métodos | incluye `switch` sobre el mismo enum o campo |
| Comparación contra código de tipo (enum, string literal) | 6/1000 métodos | aviso por clase > 1 | DUDOSO 26/1000 |
| Retorno de ausente (`null`) | 1,6/1000 métodos | cero en API pública | mecanismo exigible: variante con alternativa u `Optional` |
| Pruebas de nulo | 78/1000 métodos | aviso si la clase supera 1 cada 5 métodos | Seaside núcleo: 1 cada 40 |
| Métodos que no usan `this` ni estado | 3,4 % (reales) | error si > 10 % de la clase; `static` no trivial, exención nominal | |
| Clases de datos | 2,0 % | permitidas solo como evento/excepción/valor inmutable | |
| Variables con getter y setter | 35 % | no regular la existencia de accessors; regular el setter público sobre estado que el constructor ya fija | la cifra no separa bueno de malo |
| Bucles indexados | 27 % global, 2–16 % en dominio | aviso fuera de paquetes de estructuras de datos | |
| Cadenas sobre objetos ajenos | 0,5 % con ≥ 3 | error ≥ 3 | las fluidas sobre `this`/builder no cuentan |
| Profundidad de herencia | p95 4, máx 6 | error > 5 | |
| Abstractos por raíz | p90 7, p95 10 | aviso > 7 | |
| Jerarquía con ≥ 3 variantes y ≥ 2 operaciones externas que deciden por tipo | visitante presente | exigir `accept` + visitante | |

## 7. Límites

- Las dos bolsas son un juicio previo mío; los datos lo confirman en las colas, no en las medianas. Varios subsistemas "buenos" tienen zonas flojas (sección 4).
- Lector aproximado: sin tipos, "variable de instancia" es por nombre; SR subestima lo abstracto; "clase sin estado" (5,7 %) incluye clases indexadas como `Array` o `String`, que sí tienen estado.
- Smalltalk permite cosas que Java no (extensiones, bloques baratos, `nil` como objeto, herencia de implementación sin costo de tipos): las proporciones de accessors, herencia desde concretas y extensiones no se trasladan como regla.
- No medí cohesión (qué métodos usan qué variables), mutabilidad por clase ni quién llama a quién entre paquetes; `muestras.json` y `resultados.json` permiten seguir.
