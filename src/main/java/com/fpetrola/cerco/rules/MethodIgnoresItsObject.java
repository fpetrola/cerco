package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.MethodShape;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.fpetrola.cerco.project.Body;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * A type more than a tenth of whose own methods use nothing of their object: that behaviour is about what they are
 * handed, and belongs to it. Counted are instance methods with a body that does something, without @Override; an
 * interface or an annotation is not looked at. Candidate of the OOP grammar (P08).
 */
public final class MethodIgnoresItsObject extends FoundInPlaceRule {
  private static final int TENTHS = 10;

  public MethodIgnoresItsObject() {
    super(new RuleCard("method-ignores-its-object",
        "behaviour lives with the data it uses: a method works on its object",
        "more than a tenth of the methods of a type use nothing of their object (no field, no this, no other "
            + "method of it): they work on what they are handed, and the type is only where they were written",
        "move each such method to the type of what it works on, or make that a type of its own",
        new Diagnosis("a field read and not used, or the method made a private static one",
            new Hypothesis(MissingModel.BEHAVIOUR_NOT_ON_OWNER, "the method works on what it is handed",
                "the method on the object it works on"))));
  }

  @Override
  protected List<Finding> sites(ParsedFile file, CompilationUnit unit) {
    return unit.findAll(TypeDeclaration.class).stream().map(type -> ignoring(file, type)).flatMap(Optional::stream)
        .toList();
  }

  private Optional<Finding> ignoring(ParsedFile file, TypeDeclaration<?> type) {
    List<MethodDeclaration> counted = type.getMethods().stream().filter(this::counted).toList();
    List<MethodDeclaration> ignoring = counted.stream()
        .filter(method -> !new MethodShape(method).usesItsObject()).toList();
    String name = type.getFullyQualifiedName().orElse(type.getNameAsString());
    return Optional.of(ignoring).filter(found -> !found.isEmpty() && found.size() * TENTHS > counted.size())
        .filter(found -> looked(type)).map(found -> finding(file, type, found.size() + " of the " + counted.size()
            + " methods of " + name + " use nothing of its object (" + found.size() * 100 / counted.size() + "%): "
            + found.stream().map(method -> method.getSignature().asString()).collect(Collectors.joining(", ")),
            name));
  }

  /** Classes, enums and records; not interfaces nor annotations. */
  private boolean looked(TypeDeclaration<?> type) {
    return !type.isAnnotationDeclaration()
        && type.toClassOrInterfaceDeclaration().filter(declared -> declared.isInterface()).isEmpty();
  }

  /** An instance method of its own with a body that does something. */
  private boolean counted(MethodDeclaration method) {
    return !method.isStatic() && !new Method(method).overrides() && Body.of(method) == Body.OTHER;
  }
}
