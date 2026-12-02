package com.fpetrola.cerco.maven;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.Workspace;
import com.fpetrola.cerco.model.Layout;
import com.fpetrola.cerco.model.Settings;
import com.fpetrola.cerco.report.Voice;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.apache.maven.plugin.MojoFailureException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A baseline is frozen when there is none, and a deleted one stops the gate instead of being frozen again. */
class BaselineGuardTest {
  private final Clock clock = Clock.fixed(Instant.parse("2026-11-13T00:00:00Z"), ZoneOffset.UTC);

  /** Only the warnings. */
  private static final class Warned implements Voice {
    private final List<String> lines = new ArrayList<>();

    @Override
    public void info(String text) {
    }

    @Override
    public void warn(String text) {
      lines.add(text);
    }

    @Override
    public void error(String text) {
    }
  }

  private BaselineGuard guard(Path root) {
    Layout layout = new Layout(root);
    return new BaselineGuard(new Workspace(layout, Settings.DEFAULTS, "1.0", clock), layout, new GitTree(root));
  }

  private ScopeChoice scopes(Path root) throws IOException {
    Path sources = root.resolve("src/main/java/p");
    Files.createDirectories(sources);
    Files.writeString(sources.resolve("A.java"), "package p;\nclass A {\n  int f(int x) {\n    switch (x) { default: "
        + "return 1; }\n  }\n}\n");
    return new ScopeChoice(root, Settings.DEFAULTS, List.of(new ModuleRoots("p", root,
        List.of(root.resolve("src/main/java")), List.of())));
  }

  @Test
  void noBaselineIsFrozenAsTheProjectStandsAndSaysSo(@TempDir Path root) throws Exception {
    Warned warned = new Warned();
    guard(root).requirePresent();
    guard(root).freezeIfAbsent(scopes(root), warned);
    assertTrue(Files.isRegularFile(root.resolve(".cerco/sealed/baseline/frozen")));
    assertEquals(1, warned.lines.size());
    assertTrue(warned.lines.get(0).startsWith("cerco: no baseline existed, so the project was frozen as it stands: "));
    guard(root).freezeIfAbsent(scopes(root), warned);
    assertEquals(1, warned.lines.size());
  }

  @Test
  void aBaselineGitKnowsAndTheDiskLacksWasDeleted(@TempDir Path root) throws Exception {
    guard(root).freezeIfAbsent(scopes(root), new Warned());
    git(root, "init", "-q");
    git(root, "add", ".");
    git(root, "commit", "-q", "-m", "frozen");
    assertDoesNotThrow(() -> guard(root).requirePresent());
    Files.delete(root.resolve(".cerco/sealed/baseline/frozen"));
    MojoFailureException deleted = assertThrows(MojoFailureException.class, () -> guard(root).requirePresent());
    assertEquals("cerco: the baseline under .cerco/sealed/baseline is in git's HEAD but not on disk. It was deleted, "
        + "and a fresh freeze would silently accept everything that is wrong today. Restore it with `git checkout -- "
        + ".cerco/sealed/baseline` and fix the findings instead.", deleted.getMessage());
  }

  private static void git(Path where, String... arguments) throws IOException, InterruptedException {
    List<String> command = new ArrayList<>(List.of("git", "-c", "user.name=t", "-c", "user.email=t@t", "-C",
        where.toString()));
    command.addAll(List.of(arguments));
    assertEquals(0, new ProcessBuilder(command).inheritIO().start().waitFor());
  }
}
