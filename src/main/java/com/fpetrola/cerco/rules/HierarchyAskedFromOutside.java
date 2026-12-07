package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Family;
import com.fpetrola.cerco.project.Fitting;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import java.util.List;
import java.util.Set;

/**
 * A hierarchy of the project whose types are tested with instanceof or casts from two or more members outside it:
 * the same family asked in several places is an operation the family lacks, and with two or more of them, a visitor.
 * One finding per testing site, under the largest family the tested type belongs to. Candidate born from the plan of
 * model smells: in oozx it finds OpcodeReference tested
 * from nine files of the emulator, which already has a visitor for its instructions.
 */
public final class HierarchyAskedFromOutside extends RepeatedRule<TypeTestCollector.Test> {
  private static final int MEMBERS = 2;

  private final TypeTestCollector collector = new TypeTestCollector();

  public HierarchyAskedFromOutside() {
    super(CARD, MEMBERS);
  }

  private static final Hypothesis METHOD = new Hypothesis(MissingModel.DISPATCH_FROM_OUTSIDE,
      "the places do the same one thing per subtype",
      "a method on the common type, implemented by each subtype");
  private static final Hypothesis VISITOR = new Hypothesis(MissingModel.DISPATCH_FROM_OUTSIDE,
      "the places do different things, or the family cannot depend on their module",
      "a visitor the family accepts; each place becomes one visitor (reuse it if the family has one)");
  private static final Hypothesis ROLE = new Hypothesis(MissingModel.VARIATION_AS_DATA,
      "the tested type is a role (an interface some members play)",
      "a method every member answers, with the empty answer in the common type");

  private static final RuleCard CARD = new RuleCard("hierarchy-asked-from-outside",
      "polymorphism: a family that is asked about its members from outside lacks an operation",
      "the subtypes of one hierarchy of the project are tested (instanceof, casts) in " + MEMBERS + " or more "
          + "members outside the hierarchy: each place keeps its own copy of what every member means",
      "give the family the operation (a method on the common type) when the places do one thing; when they do "
          + "several, or the hierarchy cannot see their module, a visitor the family accepts, one per place",
      new Diagnosis("a kind() enum, an isX() per subtype, a map keyed by Class, a sealed switch, or the "
          + "tests moved into one helper: the family is still asked from outside", METHOD, VISITOR, ROLE));

  @Override
  protected void gather(ParsedFile file, CompilationUnit unit, List<TypeTestCollector.Test> tests) {
    collector.gather(file, unit, tests);
  }

  /** A test counts when what it tests belongs to a family of the project and is asked from outside that family. */
  @Override
  protected boolean counts(TypeTestCollector.Test test, Project project) {
    return collector.counts(test, project);
  }

  @Override
  protected String what(TypeTestCollector.Test test, Project project) {
    return project.family(test.tested()).root();
  }

  @Override
  protected Finding found(TypeTestCollector.Test test, Shared<TypeTestCollector.Test> shared, Project project) {
    Family family = project.family(test.tested());
    long outside = shared.places().stream().map(TypeTestCollector.Test::enclosingType).distinct().count();
    Set<String> visitors = new Fitting(project).visitors(family);
    String evidence = family.root() + " (" + family.subtypes() + " subtypes) is tested in " + shared.members()
        + " members of " + outside + " types outside it"
        + (visitors.isEmpty() ? "" : "; the family already accepts " + String.join(", ", visitors));
    String kind = "`" + test.tested() + "` is one of `" + family.root() + "`, which " + shared.members()
        + " members ask";
    return finding(test, "`" + test.asked() + "` in " + test.member() + "; "
        + evidence, family.root(), test.asked()).read(visitors.stream().findFirst()
        .map(accepted -> VISITOR.because(kind + " though it already accepts `" + accepted + "`"))
        .orElseGet(() -> VISITOR.because(kind)));
  }
}
