# F0: línea de base de la gramática, primer paso

1. **Suite**: `mvn -q test` verde en `a293585` (código igual a `3746c78`): 482 tests, ~12 s de reloj.
2. **Goldens**: `git diff --stat src/test/resources/golden` vacío.
3. **`middle-man` en autopsias**: ninguna. Se buscó en `.cerco/sealed/autopsies` de guia, chuin, cerco-demo-2,
   `~/detodo/spectrum/oozx` (worktree `emulador-alu`), `~/detodo/spectrum/zx-lift` y `~/oozx-corrida`: ningún
   proyecto tiene autopsias archivadas, así que retirar `middle-man` (F8) no reabre deuda. El worktree
   `oozx-cerco` que cita el plan no existe en la máquina.
4. **`GoldenCorpus`**: toma todo directorio de profundidad 2 bajo `G/corpus/smells/` (`<Clase>/<test>/`), en orden
   de nombre. Una clase de tests nueva (F3: `GrammarBudgetsTest`) entra sin tocar código.
