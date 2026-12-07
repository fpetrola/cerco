package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.model.Finding;
import com.fpetrola.cerco.model.ParsedFile;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * In one method, an Optional asked whether it is there (isPresent, or isEmpty on something declared Optional) and
 * taken with get or orElseThrow: the absence is asked about instead of decided where it is born. Adopted from the
 * OOP grammar in 0.37.0 (absence with an alternative).
 */
public final class OptionalAsked extends FoundInPlaceRule {
  private static final Set<String> TAKEN = Set.of("get", "orElseThrow");

  public OptionalAsked() {
    super(new RuleCard("optional-asked",
        "an absence is decided where it is born, not asked about by whoever receives it",
        "a method asks an Optional whether it is there and then takes it with get() or orElseThrow(): the "
            + "Optional is used as a nullable reference with extra steps",
        "say what happens in each case where the Optional is: map, orElseGet, ifPresentOrElse, or or",
        new AbsenceDodged().diagnosis()));
  }

  @Override
  protected List<Finding> sites(ParsedFile file, CompilationUnit unit) {
    Map<String, MethodCallExpr> taken = new LinkedHashMap<>();
    unit.findAll(MethodCallExpr.class, call -> TAKEN.contains(call.getNameAsString()) && call.getArguments().isEmpty())
        .forEach(call -> receiver(call).filter(of -> asked(call, of))
            .ifPresent(of -> taken.putIfAbsent(new Spot(call).member() + "|" + of, call)));
    return taken.values().stream().map(call -> {
      String of = receiver(call).orElse("");
      String member = new Spot(call).member();
      return finding(file, call, "`" + of + "` is asked whether it is there and then taken, in " + member, member,
          of);
    }).toList();
  }

  /** Whether the method a take sits in also asks the same receiver whether it is there. */
  private boolean asked(MethodCallExpr take, String of) {
    Optional<CallableDeclaration> owner = take.findAncestor(CallableDeclaration.class);
    Set<String> optionals = owner.map(this::optionals).orElse(Set.of());
    return owner.stream().flatMap(method -> method.findAll(MethodCallExpr.class).stream())
        .filter(call -> call.getArguments().isEmpty() && receiver(call).filter(of::equals).isPresent())
        .filter(call -> sameOwner(call, owner))
        .anyMatch(call -> call.getNameAsString().equals("isPresent")
            || (call.getNameAsString().equals("isEmpty") && optionals.contains(of)));
  }

  private boolean sameOwner(Node node, Optional<CallableDeclaration> owner) {
    return node.findAncestor(CallableDeclaration.class).filter(found -> owner.filter(one -> one == found).isPresent())
        .isPresent();
  }

  private Optional<String> receiver(MethodCallExpr call) {
    return call.getScope().map(Expression::toString);
  }

  /**
   * The names declared with type Optional where a method sees them: its parameters and locals, and the fields of the
   * type it is declared in. Another method's local of the same name is not one.
   */
  private Set<String> optionals(Node method) {
    Stream<String> fields = method.getParentNode().stream().flatMap(type -> type.findAll(FieldDeclaration.class,
            field -> field.getParentNode().filter(up -> up == type).isPresent()).stream())
        .flatMap(field -> field.getVariables().stream()).filter(one -> optional(one.getTypeAsString()))
        .map(VariableDeclarator::getNameAsString);
    return Stream.of(
            method.findAll(Parameter.class, one -> optional(one.getTypeAsString())).stream()
                .map(Parameter::getNameAsString),
            method.findAll(VariableDeclarator.class, one -> optional(one.getTypeAsString())).stream()
                .map(VariableDeclarator::getNameAsString), fields)
        .flatMap(names -> names).collect(Collectors.toSet());
  }

  private boolean optional(String type) {
    return type.equals("Optional") || type.startsWith("Optional<") || type.startsWith("java.util.Optional");
  }
}
