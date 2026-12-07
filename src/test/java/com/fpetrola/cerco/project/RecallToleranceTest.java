package com.fpetrola.cerco.project;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.SourceFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecallToleranceTest {
  private static final String OLD = """
      [{"name":"A","qualified":"p.A","kind":"CLASS","supertypes":[],"fields":{},
        "operations":[{"name":"f","parameters":[],"returns":"int"},{"name":"g","parameters":["int"],"returns":"void"}],
        "constants":[],"top":"A","file":"src/main/java/p/A.java"}]
      """;

  private List<Body> bodies(Project project) {
    return project.everything().stream().flatMap(type -> type.operations().stream()).map(Operation::body).toList();
  }

  @Test
  void whatAnOlderRunKeptIsReadWithEveryBodyAsOther(@TempDir Path kept) throws IOException {
    Path file = kept.resolve("project.json");
    Files.writeString(file, OLD);
    Project project = new Project();
    assertEquals(Optional.empty(), new Recall(file).remind(project));
    assertEquals(List.of(Body.OTHER, Body.OTHER), bodies(project));
    assertEquals(List.of(false, false), project.everything().get(0).operations().stream()
        .map(Operation::inheritable).toList());
  }

  @Test
  void whatThisRunKeepsComesBackWithItsBodies(@TempDir Path kept) {
    Path root = Path.of("/project");
    Project whole = new Project();
    whole.learn(new Parser().parse(new SourceFile(root, root.resolve("src/main/java/p/A.java")),
        "package p; abstract class A { abstract void a(); void e() {} void t() { throw new Error(); }"
            + " int c() { return 1; } private int o() { return c(); } }"));
    whole.markWhole();
    Recall recall = new Recall(kept.resolve("project.json"));
    recall.keep(whole);
    Project again = new Project();
    recall.remind(again);
    assertEquals(List.of(Body.ABSENT, Body.EMPTY, Body.THROWS, Body.CONSTANT, Body.OTHER), bodies(again));
    assertEquals(List.of(true, true, true, true, false), again.everything().get(0).operations().stream()
        .map(Operation::inheritable).toList());
  }
}
