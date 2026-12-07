package com.fpetrola.cerco.golden;

import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.UnaryExpr;
import com.github.javaparser.ast.stmt.DoStmt;
import com.github.javaparser.ast.stmt.ForStmt;
import com.github.javaparser.ast.stmt.IfStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.WhileStmt;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Probe (a) of the second grammar step (F0): the questions a class asks in its conditions, read two ways. By
 * discriminator as D5 writes it (`mode.isRaw()`, `shape.kind()`, `kind()`; the bare field is left to
 * state-asked-across-methods) and by subject, the field the question is about, where a query of the class whose
 * whole body is a test of one field (`isPaid()` returning `status == PAID`) stands for that field and different
 * questions about one field add up. Test code: it measures, it is no rule.
 */
final class DiscriminatorProbe {
  static final Set<String> JDK_QUERIES = Set.of("isEmpty", "isPresent", "isBlank", "hasNext", "hasMoreElements",
      "isNaN", "isInfinite", "isDone", "isCancelled", "isAlive", "isInterrupted", "isDirectory", "isRegularFile",
      "isFile", "isAbsolute", "hasRemaining", "isArray", "isInterface", "isPrimitive", "isEnum", "isRecord",
      "isNull", "canRead", "canWrite", "canExecute", "isHidden", "isOpen");
  private static final int METHODS = 3;

  int types;
  int twoByDiscriminator;
  int twoBySubject;
  final List<String> byDiscriminator = new ArrayList<>();
  final List<String> bySubject = new ArrayList<>();
  final List<String> bySubjectNew = new ArrayList<>();
  final Set<String> typesByDiscriminator = new TreeSet<>();
  final Set<String> typesBySubject = new TreeSet<>();
  final Set<String> typesBySubjectNew = new TreeSet<>();

  void probe(TypeDeclaration<?> type) {
    if (type.isClassOrInterfaceDeclaration() && type.asClassOrInterfaceDeclaration().isInterface()) {
      return;
    }
    types++;
    Set<String> fields = fields(type);
    Map<String, String> resolvers = resolvers(type, fields);
    Map<String, Set<String>> discriminators = new TreeMap<>();
    Map<String, Set<String>> subjects = new TreeMap<>();
    Map<String, Set<String>> bare = new TreeMap<>();
    for (MethodDeclaration method : type.getMethods()) {
      if (method.isStatic() || resolvers.containsKey(method.getNameAsString()) && method.getParameters().isEmpty()
          || method.getNameAsString().equals("equals") || method.getNameAsString().equals("hashCode")) {
        continue;
      }
      String name = method.getNameAsString() + "()";
      Set<String> own = own(method);
      for (Expression atom : atoms(method)) {
        Optional<Asked> asked = asked(atom, fields, own, resolvers);
        asked.ifPresent(one -> {
          one.discriminator().ifPresent(d -> discriminators.computeIfAbsent(d, k -> new TreeSet<>()).add(name));
          subjects.computeIfAbsent(one.subject(), k -> new TreeSet<>()).add(name);
          if (one.bare()) {
            bare.computeIfAbsent(one.subject(), k -> new TreeSet<>()).add(name);
          }
        });
      }
    }
    String where = type.getFullyQualifiedName().orElse(type.getNameAsString());
    twoByDiscriminator += (int) discriminators.values().stream().filter(methods -> methods.size() == 2).count();
    twoBySubject += (int) subjects.values().stream().filter(methods -> methods.size() == 2).count();
    discriminators.forEach((d, methods) -> {
      if (methods.size() >= METHODS) {
        byDiscriminator.add(where + " `" + d + "` in " + methods.size() + " " + methods);
        typesByDiscriminator.add(where);
      }
    });
    subjects.forEach((field, methods) -> {
      if (methods.size() >= METHODS) {
        boolean already = bare.getOrDefault(field, Set.of()).size() >= METHODS;
        String line = where + " `" + field + "` in " + methods.size() + (already ? " (state-asked has it) " : " ")
            + methods;
        bySubject.add(line);
        typesBySubject.add(where);
        if (!already) {
          bySubjectNew.add(line);
          typesBySubjectNew.add(where);
        }
      }
    });
  }

  /** One question: the discriminator as D5 writes it (none for a bare field), the field it is about, and whether
   *  it is the bare field. */
  record Asked(Optional<String> discriminator, String subject, boolean bare) {
  }

  private Optional<Asked> asked(Expression atom, Set<String> fields, Set<String> own, Map<String, String> resolvers) {
    Expression plain = unwrap(atom);
    Optional<String> field = field(plain, fields, own);
    if (field.isPresent()) {
      return Optional.of(new Asked(Optional.empty(), field.get(), true));
    }
    if (plain.isMethodCallExpr() && plain.asMethodCallExpr().getArguments().isEmpty()) {
      MethodCallExpr call = plain.asMethodCallExpr();
      String n = call.getNameAsString();
      if (n.matches("(is|has|can)[A-Z].*") && !JDK_QUERIES.contains(n)) {
        return query(call, fields, own, resolvers);
      }
      return Optional.empty();
    }
    return compared(plain).flatMap(subject -> {
      Optional<String> bareField = field(subject, fields, own);
      if (bareField.isPresent()) {
        return Optional.of(new Asked(Optional.empty(), bareField.get(), true));
      }
      return subject.isMethodCallExpr() && subject.asMethodCallExpr().getArguments().isEmpty()
          ? query(subject.asMethodCallExpr(), fields, own, resolvers) : Optional.empty();
    });
  }

  /** A query without arguments on the object or on one of its fields. */
  private Optional<Asked> query(MethodCallExpr call, Set<String> fields, Set<String> own,
      Map<String, String> resolvers) {
    if (call.getScope().isEmpty() || call.getScope().get().isThisExpr()) {
      String d = call.getNameAsString() + "()";
      String subject = resolvers.getOrDefault(call.getNameAsString(), "this." + d);
      return Optional.of(new Asked(Optional.of(d), subject, false));
    }
    return field(call.getScope().get(), fields, own)
        .map(f -> new Asked(Optional.of(f + "." + call.getNameAsString() + "()"), f, false));
  }

  /** What `x == K`, `x != K`, `x.equals(K)` or `K.equals(x)` compares against a named constant. */
  private Optional<Expression> compared(Expression plain) {
    if (plain.isBinaryExpr() && (plain.asBinaryExpr().getOperator() == BinaryExpr.Operator.EQUALS
        || plain.asBinaryExpr().getOperator() == BinaryExpr.Operator.NOT_EQUALS)) {
      return against(plain.asBinaryExpr().getLeft(), plain.asBinaryExpr().getRight());
    }
    if (plain.isMethodCallExpr() && plain.asMethodCallExpr().getNameAsString().equals("equals")
        && plain.asMethodCallExpr().getArguments().size() == 1 && plain.asMethodCallExpr().getScope().isPresent()) {
      return against(plain.asMethodCallExpr().getScope().get(), plain.asMethodCallExpr().getArgument(0));
    }
    return Optional.empty();
  }

  private Optional<Expression> against(Expression left, Expression right) {
    return named(right) ? Optional.of(unwrap(left)) : named(left) ? Optional.of(unwrap(right)) : Optional.empty();
  }

  private static boolean named(Expression constant) {
    Expression plain = unwrap(constant);
    String name = plain.isNameExpr() ? plain.asNameExpr().getNameAsString()
        : plain.isFieldAccessExpr() ? plain.asFieldAccessExpr().getNameAsString() : "";
    return !name.isEmpty() && Character.isUpperCase(name.charAt(0));
  }

  private static Optional<String> field(Expression expression, Set<String> fields, Set<String> own) {
    Expression plain = unwrap(expression);
    if (plain.isNameExpr() && fields.contains(plain.asNameExpr().getNameAsString())
        && !own.contains(plain.asNameExpr().getNameAsString())) {
      return Optional.of(plain.asNameExpr().getNameAsString());
    }
    if (plain.isFieldAccessExpr() && plain.asFieldAccessExpr().getScope().isThisExpr()
        && fields.contains(plain.asFieldAccessExpr().getNameAsString())) {
      return Optional.of(plain.asFieldAccessExpr().getNameAsString());
    }
    return Optional.empty();
  }

  /** The leaves of every condition of the method: `!`, parentheses, `&&` and `||` taken apart. */
  private static List<Expression> atoms(MethodDeclaration method) {
    Map<Node, Boolean> seen = new IdentityHashMap<>();
    List<Expression> roots = new ArrayList<>();
    Stream.of(method.findAll(IfStmt.class).stream().map(IfStmt::getCondition),
        method.findAll(WhileStmt.class).stream().map(WhileStmt::getCondition),
        method.findAll(DoStmt.class).stream().map(DoStmt::getCondition),
        method.findAll(ForStmt.class).stream().flatMap(loop -> loop.getCompare().stream()),
        method.findAll(ConditionalExpr.class).stream().map(ConditionalExpr::getCondition),
        method.findAll(BinaryExpr.class).stream().filter(DiscriminatorProbe::logical).map(Expression.class::cast))
        .flatMap(found -> found).forEach(roots::add);
    List<Expression> atoms = new ArrayList<>();
    roots.forEach(root -> split(root, atoms, seen));
    return atoms;
  }

  private static void split(Expression expression, List<Expression> atoms, Map<Node, Boolean> seen) {
    Expression plain = unwrap(expression);
    if (plain.isUnaryExpr() && plain.asUnaryExpr().getOperator() == UnaryExpr.Operator.LOGICAL_COMPLEMENT) {
      split(plain.asUnaryExpr().getExpression(), atoms, seen);
    } else if (plain.isBinaryExpr() && logical(plain.asBinaryExpr())) {
      split(plain.asBinaryExpr().getLeft(), atoms, seen);
      split(plain.asBinaryExpr().getRight(), atoms, seen);
    } else if (seen.put(plain, true) == null) {
      atoms.add(plain);
    }
  }

  private static boolean logical(BinaryExpr binary) {
    return binary.getOperator() == BinaryExpr.Operator.AND || binary.getOperator() == BinaryExpr.Operator.OR;
  }

  private static Expression unwrap(Expression expression) {
    Expression plain = expression;
    while (plain.isEnclosedExpr()) {
      plain = ((EnclosedExpr) plain).getInner();
    }
    return plain;
  }

  private static Set<String> fields(TypeDeclaration<?> type) {
    Set<String> fields = type.getFields().stream().filter(field -> !field.isStatic())
        .flatMap(field -> field.getVariables().stream()).map(VariableDeclarator::getNameAsString)
        .collect(Collectors.toCollection(TreeSet::new));
    if (type.isRecordDeclaration()) {
      type.asRecordDeclaration().getParameters().forEach(component -> fields.add(component.getNameAsString()));
    }
    return fields;
  }

  private static Set<String> own(MethodDeclaration method) {
    return Stream.concat(method.getParameters().stream().map(Parameter::getNameAsString),
        method.findAll(VariableDeclarator.class).stream().map(VariableDeclarator::getNameAsString))
        .collect(Collectors.toSet());
  }

  /** The queries without arguments whose whole body returns an expression about exactly one field: no calls, no
   *  conditional expression. */
  private static Map<String, String> resolvers(TypeDeclaration<?> type, Set<String> fields) {
    Map<String, String> resolvers = new TreeMap<>();
    for (MethodDeclaration method : type.getMethods()) {
      if (method.isStatic() || !method.getParameters().isEmpty() || method.getBody().isEmpty()
          || method.getBody().get().getStatements().size() != 1) {
        continue;
      }
      method.getBody().get().getStatement(0).toReturnStmt().flatMap(ReturnStmt::getExpression)
          .filter(returned -> returned.findAll(MethodCallExpr.class).isEmpty()
              && returned.findAll(ConditionalExpr.class).isEmpty()).ifPresent(returned -> {
            Set<String> about = returned.findAll(Expression.class).stream()
                .map(part -> field(part, fields, Set.of())).flatMap(Optional::stream).collect(Collectors.toSet());
            if (about.size() == 1) {
              resolvers.put(method.getNameAsString(), about.iterator().next());
            }
          });
    }
    if (type.isRecordDeclaration()) {
      fields.forEach(component -> resolvers.putIfAbsent(component, component));
    }
    return resolvers;
  }
}
