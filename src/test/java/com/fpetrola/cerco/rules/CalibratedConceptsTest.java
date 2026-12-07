package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Reading;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The second calibration of concept-as-primitive (plan of the calibration, F6-F7), on the sites of its sample. */
class CalibratedConceptsTest {
  private final Snippets snippets = new Snippets();

  private List<Finding> found(String... sources) {
    List<ParsedFile> files = new ArrayList<>();
    for (String source : sources) {
      files.add(snippets.parse("src/main/java/p/F" + files.size() + ".java", source));
    }
    return new WholeProjectTrial().of(new ConceptAsPrimitive(), files);
  }

  private Reading reading(String... sources) {
    List<Finding> found = found(sources);
    assertEquals(5, found.size(), found.toString());
    return found.get(0).reading().orElseThrow();
  }

  /** cerco's `String rule` and its Rule: the id of a rule is a part of Rule, not a Rule. */
  @Test
  void aTypeThatKeepsMoreThanThePrimitiveIsNamedAsTheWholeItIsAPartOf() {
    Reading read = reading(ModelCandidatesTest.RULES, "package p; class RuleCard {} interface Rule { String id();"
        + " RuleCard card(); }");
    assertEquals("`String rule` travels in 5 signatures; `Rule { String id(); RuleCard card(); }` keeps more than"
        + " it: it is a part of that type; `RuleId` (a suggested name)", read.because());
    assertEquals("take the whole type where more than that part is used, and give the part a type of its own",
        read.then());
    assertEquals("`String rule` travels in 5 signatures; `Rule { String id(); String name(); }` keeps more than it:"
        + " it is a part of that type", reading(ModelCandidatesTest.RULES, "package p; interface Rule { String id();"
        + " String name(); }").because());
  }

  private static final String CHORDS = "package p; class Keys { void key(String chord) { } void play(String chord) { } }"
      + " class Sheet { void put(String chord) { } } class Staff { void add(String chord) { } void drop(String chord)"
      + " { } }";

  @Test
  void aTypeThatKeepsOnlyThePrimitiveIsTheConceptAsBefore() {
    assertEquals("`String chord` travels in 5 signatures; `Chord(String text)` already exists: take it there",
        reading(CHORDS, "package p; record Chord(String text) {}").because());
    assertEquals("`String chord` travels in 5 signatures; `Chord` (a suggested name)", reading(CHORDS).because());
  }

  /** guia's `String path`: `Path` would be read as the library's. */
  @Test
  void aNameALibraryTypeTakesIsNotSuggested() {
    assertEquals("`String path` travels in 5 signatures; `Path` is the name of `java.nio.file.Path`, which a file"
        + " that carries it imports: no name is suggested", reading(CHORDS.replace("chord", "path").replace("class"
        + " Keys", "import java.nio.file.Path; class Keys")).because());
  }
}
