package com.fpetrola.cerco.maven;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.Scope;
import com.fpetrola.cerco.model.Settings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Which sources a goal reads: the whole reactor, one module, or the files an edit touched. */
class ScopeChoiceTest {
  private final Settings withTests = new Settings(400, 40, Settings.DEFAULTS.utilitySuffixes(),
      Settings.DEFAULTS.factoryPrefixes(), Settings.DEFAULTS.generatedGlobs(), 10, true, List.of(), true, List.of(),
      Optional.empty());

  private ModuleRoots module(Path root, String name) throws IOException {
    Path base = root.resolve(name);
    Files.createDirectories(base.resolve("src/main/java/p"));
    Files.createDirectories(base.resolve("src/test/java/p"));
    Files.writeString(base.resolve("src/main/java/p/" + name.toUpperCase() + ".java"), "package p; class X {}");
    Files.writeString(base.resolve("src/test/java/p/" + name.toUpperCase() + "Test.java"), "package p; class T {}");
    return new ModuleRoots(name, base, List.of(base.resolve("src/main/java")), List.of(base.resolve("src/test/java")));
  }

  @Test
  void theWholeReactorJudgesEveryModuleAndHearsEveryTest(@TempDir Path root) throws IOException {
    ScopeChoice choice = new ScopeChoice(root, Settings.DEFAULTS, List.of(module(root, "a"), module(root, "b")));
    Scope whole = choice.whole();
    assertEquals("reactor", whole.label());
    assertEquals(List.of("a/src/main/java/p/A.java", "b/src/main/java/p/B.java"), names(whole.files()));
    assertEquals(List.of("a/src/test/java/p/ATest.java", "b/src/test/java/p/BTest.java"), names(whole.tests()));
  }

  @Test
  void aModuleIsAPartOfTheReactorUnlessItIsTheOnlyOneAtTheRoot(@TempDir Path root) throws IOException {
    ModuleRoots a = module(root, "a");
    assertEquals("a", new ScopeChoice(root, Settings.DEFAULTS, List.of(a, module(root, "b"))).forModule(a).label());
    ModuleRoots alone = new ModuleRoots("alone", root, a.sources(), a.tests());
    assertEquals("reactor", new ScopeChoice(root, Settings.DEFAULTS, List.of(alone)).forModule(alone).label());
  }

  @Test
  void testsAreJudgedWithTheirModuleWhenTheSettingsSaySo(@TempDir Path root) throws IOException {
    ModuleRoots a = module(root, "a");
    assertEquals(List.of("a/src/main/java/p/A.java", "a/src/test/java/p/ATest.java"),
        names(new ScopeChoice(root, withTests, List.of(a)).sourcesOf(a)));
  }

  @Test
  void anEditTouchesOnlyTheReactorFilesItNames(@TempDir Path root) throws IOException {
    ScopeChoice choice = new ScopeChoice(root, Settings.DEFAULTS, List.of(module(root, "a"), module(root, "b")));
    Scope touched = choice.touched(List.of(root.resolve("b/src/main/java/p/../p/B.java"), root.resolve("nowhere.java")))
        .orElseThrow();
    assertEquals("quick", touched.label());
    assertEquals(List.of("b/src/main/java/p/B.java"), names(touched.files()));
    assertTrue(choice.touched(List.of(root.resolve("nowhere.java"))).isEmpty());
  }

  @Test
  void eachModuleIsNamedByWhereItIsUnderTheRoot(@TempDir Path root) throws IOException {
    ScopeChoice choice = new ScopeChoice(root, Settings.DEFAULTS, List.of(module(root, "a"), module(root, "b")));
    assertEquals(List.of("a", "b"), List.copyOf(choice.byModule().keySet()));
    assertEquals(List.of("a/src/test/java/p/ATest.java", "b/src/test/java/p/BTest.java"), names(choice.tests()));
  }

  private List<String> names(List<com.fpetrola.cerco.model.SourceFile> files) {
    return files.stream().map(com.fpetrola.cerco.model.SourceFile::name).toList();
  }
}
