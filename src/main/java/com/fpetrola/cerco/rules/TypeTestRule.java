package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Reading;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.visitor.GenericVisitor;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * A rule that catches a value being asked its type, whatever the construct (instanceof, a cast): what such a test
 * hides is the same, so the family says it once, and reads each test against the project when the run ends.
 */
public abstract class TypeTestRule extends SiteRule<TypeTest> {
  // Members' CARDs leave the diagnosis empty: the family fills it in, with the disguises each member passes.
  private final TypeTestDiagnosis suspected;

  /** The file a test is in, and who reads what surrounds it. */
  protected record In(ParsedFile file, TypeTestReader reader) {
  }

  /**
   * A rule of the family, saying what it catches and the known ways of keeping the test while satisfying it by the
   * letter; what the test hides is the family's to say.
   */
  protected TypeTestRule(RuleCard said, String disguises) {
    this(said, disguises, new TypeTestDiagnosis());
  }

  private TypeTestRule(RuleCard said, String disguises, TypeTestDiagnosis suspected) {
    super(said.diagnosed(new Diagnosis(suspected.hypotheses(), disguises)));
    this.suspected = suspected;
  }

  /** The nodes of a file this rule takes for type tests. */
  protected abstract List<Node> suspects(CompilationUnit unit);

  /** Each kind of suspect says in its own way what it tests and on what. */
  protected abstract GenericVisitor<TypeTest, In> asked();

  @Override
  protected final List<TypeTest> sites(ParsedFile file, CompilationUnit unit) {
    In in = new In(file, new TypeTestReader(unit, this::clipped));
    GenericVisitor<TypeTest, In> asked = asked();
    return suspects(unit).stream().sorted(Node.NODE_BY_BEGIN_POSITION).map(node -> node.accept(asked, in)).toList();
  }

  @Override
  protected final Finding found(TypeTest test) {
    return test.finding();
  }

  @Override
  protected final Function<TypeTest, Optional<Reading>> reader(List<TypeTest> tests, Project project) {
    Map<String, Set<String>> askers = suspected.askers(tests, project);
    return test -> suspected.read(test, project, askers);
  }
}
