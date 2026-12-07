package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.Key;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.Family;
import com.fpetrola.cerco.project.Fitting;
import com.fpetrola.cerco.project.Location;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * A family of the project, of three or more subtypes, whose type is asked (instanceof, casts) in two or more members
 * outside it: the family lacks the operation those members compute, or the visitor they would be (postura B of the
 * OOP analysis). One finding per family, at its root. Measured as a candidate of the second step of the grammar in
 * 0.38.0 and adopted in 0.39.0 in place of hierarchy-asked-from-outside, which reported each place and is retired: an
 * autopsy that asked for that one is answered by this one.
 */
public final class FamilyAskedHasOperation extends ProjectRule<FamilyAskedHasOperation.Seen> {
  private static final int MEMBERS = 2;
  private static final int SUBTYPES = 3;
  private final TypeTestCollector collector = new TypeTestCollector();

  /** The type tests seen, and the line each type is declared at. */
  public record Seen(List<TypeTestCollector.Test> tests, Map<String, Integer> lines) {
  }

  private static final Hypothesis METHOD = new Hypothesis(MissingModel.DISPATCH_FROM_OUTSIDE,
      "every member that asks lives in the module of the family",
      "Replace Type Test with Polymorphism: declare the operation in the root and implement it in each subtype");
  private static final Hypothesis VISITOR = new Hypothesis(MissingModel.DISPATCH_FROM_OUTSIDE,
      "some member that asks lives in another module, or the family already accepts a visitor",
      "a visitor the family accepts, one visit per subtype; each asking member becomes one visitor");

  private static final RuleCard CARD = new RuleCard("family-asked-has-operation",
      "polymorphism: a family asked about its members from outside lacks an operation or a visitor",
      "a family of the project with " + SUBTYPES + " or more subtypes is asked its type (instanceof, casts) in "
          + MEMBERS + " or more members outside it, and offers nothing that answers them",
      "declare the operation in the root when the members asking live in its module; a visitor the family "
          + "accepts when some do not, or add the case to the visitor it already accepts",
      new Diagnosis("an isCircle() or a kind() per subtype asked instead, a switch over a sealed family, or an "
          + "accept per subtype that each caller still takes apart", METHOD, VISITOR),
      Set.of("hierarchy-asked-from-outside"));

  public FamilyAskedHasOperation() {
    super(CARD);
  }

  @Override
  protected Seen start() {
    return new Seen(new ArrayList<>(), new HashMap<>());
  }

  @Override
  protected void gather(ParsedFile file, CompilationUnit unit, Seen seen) {
    collector.gather(file, unit, seen.tests());
    unit.findAll(TypeDeclaration.class).forEach(type -> seen.lines().put(new DeclaredType(type).name(),
        new Spot(type).line()));
  }

  @Override
  protected List<Finding> conclude(Seen seen, Project project) {
    Map<String, List<TypeTestCollector.Test>> byRoot = new LinkedHashMap<>();
    seen.tests().stream().filter(test -> collector.counts(test, project))
        .forEach(test -> byRoot.computeIfAbsent(project.family(test.tested()).root(), k -> new ArrayList<>())
            .add(test));
    List<Finding> findings = new ArrayList<>();
    byRoot.forEach((root, tests) -> project.declared(root)
        .filter(declared -> project.family(root).subtypes() >= SUBTYPES)
        .filter(declared -> members(tests).size() >= MEMBERS)
        .ifPresent(declared -> findings.add(found(declared, tests, seen, project))));
    return findings;
  }

  private Finding found(Declared root, List<TypeTestCollector.Test> tests, Seen seen, Project project) {
    Family family = project.family(root.name());
    List<String> members = members(tests);
    String detail = "`" + root.name() + "` (" + family.subtypes() + " subtypes) is asked its type in "
        + members.size() + " members outside it: " + clipped(String.join(", ", members));
    return Key.of(root.file(), root.qualified()).finding(id(), seen.lines().getOrDefault(root.qualified(), 1),
        detail).read(read(root, tests, new Fitting(project).accepted(family)));
  }

  /** The visitor it accepts; else a method when every asker shares the root's module, else a visitor. */
  private Reading read(Declared root, List<TypeTestCollector.Test> tests, List<Declared> visitors) {
    String asked = "`" + root.name() + "` is asked in " + members(tests).size() + " members";
    Optional<String> away = tests.stream().map(test -> new Location(test.file()).module()).distinct()
        .filter(module -> !module.equals(root.module())).findFirst();
    if (!visitors.isEmpty()) {
      return VISITOR.because(asked + "; it already accepts " + visitors.stream()
          .map(visitor -> new Suggestion(visitor).text()).collect(Collectors.joining(", ")) + ": add the case there");
    }
    return away.map(module -> VISITOR.because(asked + ", some from module `" + module + "`"))
        .orElseGet(() -> METHOD.because(asked + ", all in its module; " + SuggestedName.operation(mostAsking(tests))
            .said()));
  }

  /** The members that ask, each once, in order. */
  private List<String> members(List<TypeTestCollector.Test> tests) {
    return new ArrayList<>(tests.stream().map(Place::member).collect(Collectors.toCollection(TreeSet::new)));
  }

  /**
   * The word most asking members start their name with (`areaOf` and `areaTwice` ask for `area`), then the one whose
   * members test most, then the first by name: what the members compute, short of how each says it.
   */
  private String mostAsking(List<TypeTestCollector.Test> tests) {
    Map<String, List<String>> byWord = tests.stream().map(Place::member).map(this::methodName)
        .collect(Collectors.groupingBy(this::firstWord));
    return byWord.entrySet().stream().max(Comparator.comparingLong((Map.Entry<String, List<String>> entry) ->
        entry.getValue().stream().distinct().count()).thenComparingInt(entry -> entry.getValue().size())
        .thenComparing(Map.Entry::getKey, Comparator.reverseOrder())).map(Map.Entry::getKey).orElse("");
  }

  private String methodName(String member) {
    String name = member.contains("(") ? member.substring(0, member.indexOf('(')) : member;
    return name.substring(name.lastIndexOf('.') + 1);
  }

  private String firstWord(String method) {
    return method.split("(?=[A-Z])")[0];
  }
}
