package com.fpetrola.cerco.rules;

import com.fpetrola.cerco.project.ImportTable;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import com.github.javaparser.ast.type.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The questions a class asks about its own fields in the conditions of its methods, each taken to the field it is
 * about whatever its form: the field as a flag or against a named constant, a yes-or-no query of the field
 * (`mode.isRaw()`), a query of the field against a named constant (`shape.kind() == Kind.ROUND`), or a query of the
 * class whose whole body is one of those (`isPaid()` answering `status == PAID`), which is said as the way through.
 * What any object answers in the JDK (`isEmpty()`, `size()`...) is no question about a state, and neither is a query
 * of a field whose type is the JDK's (`socket.isClosed()`, `items.size() == MAX`): only the class's own wrappers and
 * fields of other types are followed.
 */
final class QuestionReader {
  private static final Set<String> JDK = Set.of("isEmpty", "isPresent", "isBlank", "hasNext", "hasMoreElements",
      "isNaN", "isInfinite", "isDone", "isCancelled", "isAlive", "isInterrupted", "isDirectory", "isRegularFile",
      "isFile", "isAbsolute", "hasRemaining", "isArray", "isInterface", "isPrimitive", "isEnum", "isRecord",
      "canRead", "canWrite", "canExecute", "isHidden", "isOpen", "size", "length", "get", "ordinal", "name",
      "count", "hashCode", "getClass", "intValue", "longValue", "doubleValue", "toString", "getAsInt", "getAsLong");
  private static final Set<String> LANG = Set.of("String", "Object", "Integer", "Long", "Short", "Byte", "Double",
      "Float", "Boolean", "Character", "Number", "CharSequence", "StringBuilder", "Thread", "Class", "Enum",
      "Iterable", "Runnable", "Process", "Throwable", "Exception", "RuntimeException");
  private final Set<String> fields;
  private final Set<String> ofTheJdk;
  private final Map<String, String> wrappers = new TreeMap<>();
  private final Atoms atoms = new Atoms();

  /**
   * One question: the field it is about, the query of the class it was asked through, if any, and whether it is
   * plain, the form state-asked-across-methods reads: the field itself as a flag or with `==`/`!=` against a named
   * constant, not hidden by a local of its name.
   */
  record Asked(String field, Optional<String> through, boolean plain) {
  }

  QuestionReader(TypeDeclaration<?> type) {
    this.fields = type.getFields().stream().filter(field -> !field.isStatic())
        .flatMap(field -> field.getVariables().stream()).map(VariableDeclarator::getNameAsString)
        .collect(Collectors.toSet());
    ImportTable imports = new ImportTable(type.findCompilationUnit().orElseGet(CompilationUnit::new));
    this.ofTheJdk = type.getFields().stream().filter(field -> jdk(field.getElementType(), imports))
        .flatMap(field -> field.getVariables().stream()).map(VariableDeclarator::getNameAsString)
        .collect(Collectors.toSet());
    type.getMethods().forEach(method -> wrapped(method).ifPresent(field -> wrappers.put(method.getNameAsString(),
        field)));
  }

  /** The questions a method asks in its conditions, its own parameters and locals left out. */
  List<Asked> asked(MethodDeclaration method) {
    Set<String> own = Stream.concat(method.getParameters().stream().map(Parameter::getNameAsString),
        method.findAll(VariableDeclarator.class).stream().map(VariableDeclarator::getNameAsString))
        .collect(Collectors.toSet());
    List<Asked> asked = new ArrayList<>();
    conditions(method).forEach(condition -> {
      condition.accept(atoms, null).forEach(atom -> flag(atom, own).ifPresent(asked::add));
      comparisons(condition.findAll(BinaryExpr.class).stream().map(Compared::new))
          .forEach(subject -> compared(subject, own, true).ifPresent(asked::add));
      comparisons(condition.findAll(MethodCallExpr.class, call -> new Call(call).compares()).stream()
          .map(Compared::new)).forEach(subject -> compared(subject, own, false).ifPresent(asked::add));
    });
    return asked;
  }

  private Stream<Expression> conditions(MethodDeclaration method) {
    return Stream.of(method.findAll(IfStmt.class).stream().map(IfStmt::getCondition),
        method.findAll(WhileStmt.class).stream().map(WhileStmt::getCondition),
        method.findAll(ConditionalExpr.class).stream().map(ConditionalExpr::getCondition)).flatMap(found -> found);
  }

  /** What comparisons, with `==`, `!=` or `equals`, compare against a named constant. */
  private Stream<Expression> comparisons(Stream<Compared> found) {
    return found.flatMap(compared -> compared.terms().stream()).filter(term -> term.what() == Decision.Case.NAMED)
        .map(Compared.Term::subject).flatMap(Optional::stream);
  }

  /** An atom of a condition: the field as a flag, a yes-or-no query of a field, or a query of the class. */
  private Optional<Asked> flag(Expression atom, Set<String> own) {
    return field(atom, own).map(field -> new Asked(field, Optional.empty(), unshadowed(atom, own)))
        .or(() -> atom.toMethodCallExpr().filter(call -> call.getNameAsString().matches("(is|has|can)[A-Z].*"))
            .flatMap(call -> query(call, own)));
  }

  /** What is compared: the field, a query of a field, or a query of the class. */
  private Optional<Asked> compared(Expression subject, Set<String> own, boolean operator) {
    return field(subject, own).map(field -> new Asked(field, Optional.empty(), operator && unshadowed(subject, own)))
        .or(() -> subject.toMethodCallExpr().flatMap(call -> query(call, own)));
  }

  /** A query without arguments of a field, or of the class when its whole body tests a field. */
  private Optional<Asked> query(MethodCallExpr call, Set<String> own) {
    if (!call.getArguments().isEmpty()) {
      return Optional.empty();
    }
    if (new Call(call).onItself()) {
      return Optional.ofNullable(wrappers.get(call.getNameAsString()))
          .map(field -> new Asked(field, Optional.of(call.getNameAsString() + "()"), false));
    }
    return call.getScope().filter(scope -> !JDK.contains(call.getNameAsString())).flatMap(scope -> field(scope, own))
        .filter(field -> !ofTheJdk.contains(field)).map(field -> new Asked(field, Optional.empty(), false));
  }

  /** A type the JDK declares: imported or written from java or javax, or one of java.lang's named bare. */
  private static boolean jdk(Type type, ImportTable imports) {
    return type.toClassOrInterfaceType().map(written -> imports.name(written).qualified()
        .map(full -> full.startsWith("java.") || full.startsWith("javax."))
        .orElseGet(() -> LANG.contains(written.getNameAsString()))).orElse(false);
  }

  /** Whether the name is no local or parameter of the method: `this.x` beside a local `x` is not plain. */
  private boolean unshadowed(Expression expression, Set<String> own) {
    return new FieldRef(expression).anyName().filter(name -> !own.contains(name)).isPresent();
  }

  private Optional<String> field(Expression expression, Set<String> own) {
    return new FieldRef(expression).nameNotShadowedBy(own).filter(fields::contains);
  }

  /** The field a method without arguments is about, when its only statement returns a test of that one field. */
  private Optional<String> wrapped(MethodDeclaration method) {
    Optional<Expression> returned = method.getBody().filter(body -> body.getStatements().size() == 1)
        .flatMap(body -> body.getStatement(0).toReturnStmt()).flatMap(ReturnStmt::getExpression)
        .filter(answer -> method.getParameters().isEmpty() && !method.isStatic())
        .filter(answer -> answer.findAll(ConditionalExpr.class).isEmpty() && answer.findAll(MethodCallExpr.class,
            call -> !new Call(call).compares()).isEmpty());
    Set<String> about = returned.stream().flatMap(answer -> answer.findAll(Expression.class).stream())
        .map(part -> field(part, Set.of())).flatMap(Optional::stream).collect(Collectors.toSet());
    return about.size() == 1 ? about.stream().findFirst() : Optional.empty();
  }

  /** The leaves of a condition: through `!`, `&&`, `||` and parentheses. */
  private static final class Atoms extends ThroughParentheses<List<Expression>> {

    @Override
    public List<Expression> defaultAction(Node node, Void none) {
      return List.of();
    }

    @Override
    public List<Expression> visit(NameExpr name, Void none) {
      return List.of(name);
    }

    @Override
    public List<Expression> visit(FieldAccessExpr access, Void none) {
      return List.of(access);
    }

    @Override
    public List<Expression> visit(MethodCallExpr call, Void none) {
      return List.of(call);
    }

    @Override
    public List<Expression> visit(UnaryExpr negated, Void none) {
      return negated.getOperator() == UnaryExpr.Operator.LOGICAL_COMPLEMENT
          ? negated.getExpression().accept(this, none) : List.of();
    }

    @Override
    public List<Expression> visit(BinaryExpr joined, Void none) {
      boolean logical = joined.getOperator() == BinaryExpr.Operator.AND
          || joined.getOperator() == BinaryExpr.Operator.OR;
      List<Expression> both = new ArrayList<>(logical ? joined.getLeft().accept(this, none) : List.of());
      both.addAll(logical ? joined.getRight().accept(this, none) : List.of());
      return both;
    }
  }
}
