package com.fpetrola.cerco.measure;

import com.fpetrola.cerco.project.Declared;
import com.fpetrola.cerco.project.ImportTable;
import com.fpetrola.cerco.project.Project;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.CallableDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * What a method is handed, its parameters' types resolved against the project through the imports of its file: a
 * type the file imports from a library is not the project's homonym, one written with its outer type is the
 * project's, one of the same package needs no import. What cannot be told is not the project's. The parameter it
 * works on is the one it sends most messages to, the first of a tie; the owner of "move it to" (OOP grammar, P08).
 */
public final class Handed {
  /** Where a type outside the project comes from. */
  public enum Origin { JDK, LIBRARY }

  private final CallableDeclaration<?> callable;
  private final ImportTable imports;
  private final Project project;

  public Handed(CallableDeclaration<?> callable, CompilationUnit unit, Project project) {
    this.callable = callable;
    this.imports = new ImportTable(unit);
    this.project = project;
  }

  /** The parameters whose type is one of the project's. */
  public List<Parameter> ofTheProject() {
    return callable.getParameters().stream().filter(parameter -> declared(parameter.getType()).isPresent()).toList();
  }

  /** The parameters whose type, or a type argument of it (`List<Row>`), is one of the project's. */
  public List<Parameter> holdingTheProject() {
    return callable.getParameters().stream().filter(parameter -> types(parameter.getType())
        .anyMatch(type -> declared(type).isPresent())).toList();
  }

  /** The project type of the parameter, among those, sent most messages; nothing when none is sent one. */
  public Optional<Declared> workedOn(List<Parameter> among) {
    return dominant(among).flatMap(parameter -> declared(parameter.getType()));
  }

  /** The parameters of a project type the method sends a message to, reads a field of, or passes on. */
  public List<Parameter> used() {
    return ofTheProject().stream().filter(parameter -> uses(parameter.getNameAsString())).toList();
  }

  /** A name as the receiver or an argument of a call, an argument of a creation, or before a field it reads. */
  private boolean uses(String name) {
    return callable.findFirst(MethodCallExpr.class, call -> call.getScope().filter(scope -> is(scope, name))
        .isPresent() || call.getArguments().stream().anyMatch(argument -> is(argument, name))).isPresent()
        || callable.findFirst(ObjectCreationExpr.class, created -> created.getArguments().stream()
            .anyMatch(argument -> is(argument, name))).isPresent()
        || callable.findFirst(FieldAccessExpr.class, read -> is(read.getScope(), name)).isPresent();
  }

  private static boolean is(Expression expression, String name) {
    return expression.toNameExpr().map(NameExpr::getNameAsString).filter(name::equals).isPresent();
  }

  /** The owner of a move: the project parameter sent most messages, or else the only one of a project type. */
  public Optional<Declared> target() {
    List<Parameter> ours = ofTheProject();
    return workedOn(ours).or(() -> Optional.of(ours).filter(only -> only.size() == 1)
        .flatMap(only -> declared(only.get(0).getType())));
  }

  /** Where the type of the parameter sent most messages comes from, when it is a class outside the project. */
  public Optional<Origin> outside() {
    return dominant(callable.getParameters()).map(Parameter::getType).flatMap(Type::toClassOrInterfaceType)
        .filter(type -> declared(type).isEmpty()).map(this::origin);
  }

  private Origin origin(ClassOrInterfaceType type) {
    String full = imports.name(type).qualified().orElse("java.lang." + type.getNameAsString());
    return full.startsWith("java.") || full.startsWith("javax.") ? Origin.JDK : Origin.LIBRARY;
  }

  private Optional<Parameter> dominant(List<Parameter> among) {
    return among.stream().filter(parameter -> messages(parameter) > 0)
        .max(Comparator.comparingLong(this::messages).thenComparing(parameter -> -among.indexOf(parameter)));
  }

  private long messages(Parameter parameter) {
    return callable.findAll(MethodCallExpr.class, call -> call.getScope().flatMap(Expression::toNameExpr)
        .map(NameExpr::getNameAsString).filter(parameter.getNameAsString()::equals).isPresent()).size();
  }

  private Optional<Declared> declared(Type type) {
    return type.toClassOrInterfaceType().flatMap(this::declared);
  }

  private Optional<Declared> declared(ClassOrInterfaceType type) {
    return project.declared(imports.name(type));
  }

  /** A type and the type arguments written in it, at any depth. */
  private Stream<ClassOrInterfaceType> types(Type type) {
    return type.findAll(ClassOrInterfaceType.class).stream();
  }
}
