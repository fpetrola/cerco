package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.measure.TypeShape;
import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.MissingModel;
import com.fpetrola.cerco.model.ParsedFile;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A mutable bean: a class with instance fields whose methods only get, set or compare them, or that has none. What
 * the data is for is done elsewhere. Let go by shape: an exception, a record, and a class whose fields are all final
 * with no setter (an immutable value asked from outside is data-without-behaviour's). Candidate of the OOP grammar.
 */
public final class StateWithoutBehaviour extends FoundInPlaceRule {
  private static final Pattern THROWN = Pattern.compile(".*(Exception|Error)|Throwable");
  private static final Pattern SETTER = Pattern.compile("set[A-Z].*");

  public StateWithoutBehaviour() {
    super(new RuleCard("state-without-behaviour",
        "behaviour lives with the data it uses: an object does something with what it keeps",
        "a class keeps instance fields and its methods only get, set or compare them: what the data is for is "
            + "done by others, who take it out and put it back",
        "find who reads these fields to decide or compute, and move that here as a method named for what it does",
        new Diagnosis("a describe() or toString() that nobody calls",
            new Hypothesis(MissingModel.BEHAVIOUR_NOT_ON_OWNER, "others get its fields to work on them",
                "the work as methods of this class"))));
  }

  @Override
  protected List<Finding> sites(ParsedFile file, CompilationUnit unit) {
    return unit.findAll(ClassOrInterfaceDeclaration.class, this::bean).stream().map(type -> {
      String name = type.getFullyQualifiedName().orElse(type.getNameAsString());
      return finding(file, type, name + " keeps " + new TypeShape(type).fields() + " fields and does nothing with "
          + "them: its methods only get, set or compare", name);
    }).toList();
  }

  /** A class that only holds data, and that no shape lets go. */
  private boolean bean(ClassOrInterfaceDeclaration type) {
    return !type.isInterface() && new TypeShape(type).onlyData() && !thrown(type) && !immutable(type);
  }

  private boolean thrown(ClassOrInterfaceDeclaration type) {
    return type.getExtendedTypes().stream().map(ClassOrInterfaceType::getNameAsString)
        .anyMatch(parent -> THROWN.matcher(parent).matches());
  }

  /** Every instance field final, and no setter. */
  private boolean immutable(ClassOrInterfaceDeclaration type) {
    return type.getFields().stream().filter(field -> !field.isStatic()).allMatch(FieldDeclaration::isFinal)
        && type.getMethods().stream().noneMatch(method -> SETTER.matcher(method.getNameAsString()).matches());
  }
}
