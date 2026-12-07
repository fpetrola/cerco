package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.model.Where;
import com.fpetrola.cerco.project.Family;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.InstanceOfExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import java.util.List;
import java.util.Optional;

/**
 * The tests of a type a file makes (instanceof, casts), outside `equals`, and which of them ask a family of the
 * project from outside it: what hierarchy-asked-from-outside reports place by place and family-asked-has-operation
 * reports family by family.
 */
final class TypeTestCollector {
  private static final int SUBTYPES = 2;

  /** A test of a type: where, in which member of which type, and how. */
  record Test(Where where, String enclosingType, String tested, String how) implements Place {

    /** The test as written: how, and for what type. */
    String asked() {
      return how + " " + tested;
    }
  }

  void gather(ParsedFile file, CompilationUnit unit, List<Test> tests) {
    unit.findAll(InstanceOfExpr.class).forEach(test -> test(file, test, test.getType(), "instanceof")
        .ifPresent(tests::add));
    unit.findAll(CastExpr.class).forEach(test -> test(file, test, test.getType(), "cast").ifPresent(tests::add));
  }

  private Optional<Test> test(ParsedFile file, Node test, Type type, String how) {
    Spot spot = new Spot(test);
    return type.toClassOrInterfaceType().map(ClassOrInterfaceType::getNameAsString).filter(tested -> !spot
        .insideEquals()).map(tested -> new Test(new Where(file.name(), spot.line(), spot.member()), test
        .findAncestor(TypeDeclaration.class).map(TypeDeclaration::getNameAsString).orElse(""), tested, how));
  }

  /** A test counts when what it tests belongs to a family of the project and is asked from outside that family. */
  boolean counts(Test test, Project project) {
    Family family = project.family(test.tested());
    return project.declares(test.tested()) && family.members().size() > SUBTYPES
        && !family.holds(test.enclosingType());
  }
}
