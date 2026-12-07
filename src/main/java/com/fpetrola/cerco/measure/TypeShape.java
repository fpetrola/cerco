package com.fpetrola.cerco.measure;

import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** What one type measures: its own methods and their shapes, and the fields its instances hold. */
public final class TypeShape {
  private static final Pattern ACCESSOR = Pattern.compile("(get|set|is)[A-Z].*");
  private final TypeDeclaration<?> type;

  public TypeShape(TypeDeclaration<?> type) {
    this.type = type;
  }

  /** The methods the type declares itself: no constructor, nothing of a type nested in it. */
  public int methods() {
    return type.getMethods().size();
  }

  /** Instance fields, and a record's components; static fields are not the instance's. */
  public int fields() {
    int declared = type.getFields().stream().filter(field -> !field.isStatic())
        .mapToInt(field -> field.getVariables().size()).sum();
    return declared + type.toRecordDeclaration().map(RecordDeclaration::getParameters).map(List::size).orElse(0);
  }

  /**
   * Whether the type only holds data: it has an instance field, and its methods (if any) are all trivial accessors
   * (named as an accessor or as a field, whose one statement, if any, answers or stores a bare name or a field of
   * this) or the object protocol. No exemption is made
   * here: a rule about such types says which it lets go.
   */
  public boolean onlyData() {
    Set<String> fields = type.getFields().stream().filter(field -> !field.isStatic())
        .flatMap(field -> field.getVariables().stream()).map(VariableDeclarator::getNameAsString)
        .collect(Collectors.toSet());
    type.toRecordDeclaration().ifPresent(record -> record.getParameters()
        .forEach(part -> fields.add(part.getNameAsString())));
    return fields() > 0 && type.getMethods().stream().filter(method -> !method.isStatic())
        .allMatch(method -> protocol(method) || trivial(method, fields));
  }

  private boolean protocol(MethodDeclaration method) {
    return Stream.of(ObjectProtocol.values()).anyMatch(one -> one.covers(method));
  }

  /** A statement that answers a name, or stores a name: what an accessor does, and nothing computed. */
  private boolean reachesAField(Statement statement) {
    boolean answers = statement.toReturnStmt().flatMap(ReturnStmt::getExpression).filter(this::named).isPresent();
    boolean stores = statement.toExpressionStmt().map(ExpressionStmt::getExpression)
        .flatMap(Expression::toAssignExpr).filter(assign -> named(assign.getValue())).isPresent();
    return answers || stores;
  }

  private boolean named(Expression expression) {
    return expression.isNameExpr() || expression.toFieldAccessExpr()
        .filter(access -> access.getScope().isThisExpr()).isPresent();
  }

  private boolean trivial(MethodDeclaration method, Set<String> fields) {
    String name = method.getNameAsString();
    boolean accessor = fields.contains(name) || ACCESSOR.matcher(name).matches();
    return accessor && method.getBody().filter(body -> body.getStatements().size() <= 1
        && body.getStatements().stream().allMatch(this::reachesAField)).isPresent();
  }

  /** The shape of each method the type declares itself. */
  public List<MethodShape> shapes() {
    return type.getMethods().stream().map(MethodShape::new).toList();
  }
}
