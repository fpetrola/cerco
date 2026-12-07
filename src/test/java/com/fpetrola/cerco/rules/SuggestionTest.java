package com.fpetrola.cerco.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fpetrola.cerco.engine.Parser;
import com.fpetrola.cerco.model.SourceFile;
import com.fpetrola.cerco.project.Project;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** How the messages of the model rules show a type that fits and a name they suggest. */
class SuggestionTest {
  private final Path root = Path.of("/project");

  private Project of(String source) {
    Project project = new Project();
    project.learn(new Parser().parse(new SourceFile(root, root.resolve("src/main/java/p/F.java")), source));
    project.markWhole();
    return project;
  }

  @Test
  void aRecordShowsItsShortNameAndItsComponents() {
    Project project = of("package p; class Ledger { record Entry(String rule, int count) {} }");
    assertEquals("`Ledger.Entry(String rule, int count)`",
        new Suggestion(project.declared("Entry").orElseThrow()).text());
  }

  @Test
  void anyOtherTypeShowsWhatItOffersWithoutBodiesAndClipped() {
    Project project = of("package p; interface Rule { RuleCard card(); java.util.List<Finding> run(Project project,"
        + " Settings settings, int limit); private void hidden() {} String aMuchLongerNameForAnOperation(); }");
    String text = new Suggestion(project.declared("Rule").orElseThrow()).text();
    assertTrue(text.startsWith("`Rule { RuleCard card(); List run(Project project, Settings settings"), text);
    assertTrue(text.endsWith("...`") && text.length() == 72 && !text.contains("hidden"), text);
  }

  @Test
  void aClassWithNothingToOfferShowsItsFields() {
    Project project = of("package p; class Point { int column; int row; }");
    assertEquals("`Point(int column, int row)`", new Suggestion(project.declared("Point").orElseThrow()).text());
  }

  @Test
  void aSuggestedNameIsMarkedAsOne() {
    assertEquals("`OrderState` (a suggested name)", SuggestedName.state("Order", "status").said());
    assertEquals("`ReaderPolicyStrategy` (a suggested name)", SuggestedName.strategy("Reader", "policies").said());
    assertEquals("`Address` (a suggested name)", SuggestedName.concept("address").said());
    assertEquals("`Rule` (a suggested name)", SuggestedName.concept("ruleId").said());
    assertEquals(Optional.of("`CellContext` (a weak suggestion)"), SuggestedName.group(List.of("cellColumn",
        "cellRow", "cellTint"), Optional.of("Screen")).map(SuggestedName::said));
    assertEquals(Optional.of("`ScreenContext` (a weak suggestion)"), SuggestedName.group(List.of("screen", "column",
        "row"), Optional.of("Screen")).map(SuggestedName::said));
    assertEquals(Optional.empty(), SuggestedName.group(List.of("column", "row", "tint"), Optional.empty()));
    assertEquals(Optional.of("`ScreenContext` (a weak suggestion)"), SuggestedName.group(List.of(),
        Optional.of("Screen")).map(SuggestedName::said));
    assertEquals(Optional.empty(), SuggestedName.group(List.of(), Optional.empty()));
    assertEquals("`area()` (a suggested name)", SuggestedName.operation("areaOf").said());
    assertEquals("`price()` (a suggested name)", SuggestedName.operation("priceFor").said());
  }
}
