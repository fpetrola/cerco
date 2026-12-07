package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The candidates of the first step of the OOP grammar, each on the shape it is meant to catch. */
class GrammarCandidatesTest {
  private final Snippets snippets = new Snippets();

  private List<String> details(Rule rule, String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(rule, files).stream().map(Finding::detail).toList();
  }

  @Test
  void aRootThatRefusesWhatItsSubtypesInherit() {
    List<String> found = details(new RefusedInTheRoot(),
        "package p; class Shape { double area() { throw new UnsupportedOperationException(); } }",
        "package p; class Circle extends Shape { double area() { return 3; } } class Dot extends Shape { }");
    assertEquals(List.of("p.Shape.area() refuses what `Shape` hands down to Circle, Dot"), found);
  }

  @Test
  void aDefaultThatThrowsInAnInterfaceWithImplementors() {
    List<String> found = details(new RefusedInTheRoot(),
        "package p; interface Store { default void save() { throw new UnsupportedOperationException(); } }",
        "package p; class Disk implements Store { }");
    assertEquals(List.of("p.Store.save() refuses what `Store` hands down to Disk"), found);
  }

  @Test
  void aRefusalWithNoSubtypesOrThatOverridesIsNotARootsRefusal() {
    List<String> found = details(new RefusedInTheRoot(),
        "package p; class Alone { void go() { throw new IllegalStateException(); } }",
        "package p; class Base { void go() { } } class Middle extends Base { void go() { throw new Error(); } }"
            + " class Leaf extends Middle { }",
        "package p; class Tool { static void make() { throw new Error(); } private void hide() { throw new Error(); }"
            + " } class Hammer extends Tool { }");
    assertEquals(List.of(), found);
  }
}
